package com.resolver.reverser;

import com.resolver.config.ConfigManager;
import com.resolver.logic.GameField;
import com.resolver.logic.PlacementResult;
import com.resolver.logic.Stack;
import com.resolver.output.HtmlReportGenerator;
import com.resolver.reverser.TargetFieldPursuer.ConstructionMove;
import com.resolver.solver.State;
import java.io.File;

import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import java.util.Scanner;

/**
 * Entry point for the reverse-engineered cascade builder.
 *
 * <p>
 * Outer loop:
 * <ol>
 * <li>Phase 1 — {@link CascadeDesigner}: designs a target field producing the
 * configured cascade depth.</li>
 * <li>Phase 2 — {@link TargetFieldPursuer}: directed beam search over the real
 * stack sequence toward that target.</li>
 * <li>On improvement: writes an HTML report (same format as the forward
 * solver).</li>
 * </ol>
 *
 * <p>
 * Runs until the configured time limit is reached, the user presses Ctrl+C
 * (shutdown hook emits the best result), or the target depth is exceeded.
 */
public class ReverseEngineerMain {

    private static final int TARGET_DEPTH = ConfigManager.getInt("reverser.target.combo.depth", 20);
    private static final int DESIGN_MAX_ATTEMPTS = ConfigManager.getInt("reverser.design.max.attempts", 1000);
    private static final int PURSUIT_BEAM_WIDTH = ConfigManager.getInt("reverser.pursuit.beam.width", 5000);
    private static final long TIME_LIMIT_MS = ConfigManager.getInt("reverser.time.limit.hours", 5) * 3600_000L;

    private static final String STACK_FILE = "src/main/resources/inputs/super-columns-sequence.txt"; // "columns1_stack.txt";
    private static final int SEQUENCE_BEGIN = ConfigManager.getInt("app.inputs.stack.sequence.begin", 1);
    private static final int SEQUENCE_END = ConfigManager.getInt("app.inputs.stack.sequence.end", 20);
    private static final DateTimeFormatter TIME_FMT = DateTimeFormatter.ofPattern("HHmmss");

    private static volatile boolean interrupted = false;
    private static volatile TargetFieldPursuer currentPursuer = null;

    /** Guarded by {@code ReverseEngineerMain.class} monitor. */
    private static List<ConstructionMove> bestMoves = new ArrayList<>();
    private static int bestDepth = 0;

    public static void main(String[] args) {
        registerShutdownHook();

        List<Stack> sequence = loadSequence();
        if (sequence == null) {
            return;
        }

        int endIndex = Math.min(SEQUENCE_END, sequence.size() - 1);
        sequence = sequence.subList(0, endIndex);

        int startIndex = Math.max(0, SEQUENCE_BEGIN - 1);
        System.out.printf("Reverse-engineer cascade builder started.%n");
        System.out.printf("Sequence start: stack #%d | Target depth: %d | Time limit: %d h%n%n",
                SEQUENCE_BEGIN, TARGET_DEPTH, TIME_LIMIT_MS / 3600_000L);

        CascadeDesigner designer = new CascadeDesigner(DESIGN_MAX_ATTEMPTS);
        long startTime = System.currentTimeMillis();
        int iteration = 0;

        while (!interrupted && elapsed(startTime) < TIME_LIMIT_MS) {
            iteration++;
            System.out.printf("=== Iteration %d  (%.1f min elapsed) ===%n",
                    iteration, elapsed(startTime) / 60_000.0);

            GameField target = designTarget(designer, sequence, startIndex);
            if (target == null || interrupted) {
                continue;
            }

            int designedDepth = designer.verifyDepth(target);
            System.out.printf("[design] Designed field: cascade depth = %d%n", designedDepth);

            List<ConstructionMove> moves = runPursuit(target, sequence, startIndex);
            if (moves.isEmpty() || interrupted) {
                continue;
            }

            int actualDepth = evaluateDepth(moves);
            System.out.printf("[pursuit] Actual cascade depth of result: %d%n", actualDepth);

            if (actualDepth > bestDepth()) {
                updateBest(moves, actualDepth);
                emitReport();
                System.out.printf("[output] New best cascade depth: %d  → report written.%n%n", actualDepth);
            }
        }

        System.out.printf("%nDone. Best cascade depth achieved: %d%n", bestDepth());
    }

    // ── Phase 1 ───────────────────────────────────────────────────────────────

    private static GameField designTarget(CascadeDesigner designer, List<Stack> sequence, int sequenceStartIndex) {
        System.out.printf("[design] Targeting depth %d...%n", TARGET_DEPTH);
        GameField field = designer.design(TARGET_DEPTH, sequence, sequenceStartIndex);
        if (field != null) {
            return field;
        }

        System.out.println("[design] Target depth unreachable; trying best-effort...");
        for (int depth = TARGET_DEPTH - 1; depth >= 3 && !interrupted; depth--) {
            field = designer.design(depth, sequence, sequenceStartIndex);
            if (field != null) {
                System.out.printf("[design] Best-effort: depth %d achieved.%n", depth);
                return field;
            }
        }
        System.out.println("[design] Could not design any field — skipping iteration.");
        return null;
    }

    // ── Phase 2 ───────────────────────────────────────────────────────────────

    private static List<ConstructionMove> runPursuit(GameField target, List<Stack> sequence, int startIndex) {
        System.out.printf("[pursuit] Beam search (width=%d) starting at sequence index %d...%n",
                PURSUIT_BEAM_WIDTH, startIndex);
        TargetFieldPursuer pursuer = new TargetFieldPursuer(PURSUIT_BEAM_WIDTH);
        currentPursuer = pursuer;
        List<ConstructionMove> moves = pursuer.pursue(target, sequence, startIndex);
        currentPursuer = null;
        return moves;
    }

    // ── Evaluation & output ───────────────────────────────────────────────────

    private static int evaluateDepth(List<ConstructionMove> moves) {
        GameField field = new GameField();
        int maxDepth = 0;
        for (ConstructionMove m : moves) {
            try {
                PlacementResult res = field.insertStack(m.col(), m.originalStack().swap(m.swaps()));
                maxDepth = Math.max(maxDepth, res.comboSteps());
            } catch (Exception ignored) {
                break;
            }
        }
        return maxDepth;
    }

    /**
     * Replays moves through {@link State#applyMove} to produce a {@link State}
     * whose {@code moves} list is compatible with {@link HtmlReportGenerator}.
     */
    private static State replayToState(List<ConstructionMove> moves) {
        State state = new State(new GameField());
        for (ConstructionMove m : moves) {
            State next = state.applyMove(m.originalStack(), m.swaps(), m.col());
            if (next == null) {
                break;
            }
            state = next;
        }
        return state;
    }

    private static synchronized void updateBest(List<ConstructionMove> moves, int depth) {
        bestMoves = new ArrayList<>(moves);
        bestDepth = depth;
    }

    private static synchronized int bestDepth() {
        return bestDepth;
    }

    private static synchronized void emitReport() {
        if (bestMoves.isEmpty()) {
            System.out.println("No best moves found");
            return;
        }
        State state = replayToState(bestMoves);
        String filename = String.format("reverser_%d_depth%d_%s.html",
                SEQUENCE_BEGIN, bestDepth, LocalTime.now().format(TIME_FMT));
        HtmlReportGenerator.generateReport(List.of(state), filename, null);
        System.out.println("[output] HTML report: " + filename);
    }

    // ── Shutdown hook ─────────────────────────────────────────────────────────

    private static void registerShutdownHook() {
        Runtime.getRuntime().addShutdownHook(new Thread(() -> {
            interrupted = true;
            TargetFieldPursuer pursuer = currentPursuer;
            if (pursuer != null) {
                pursuer.interrupt();
                try {
                    Thread.sleep(200);
                } catch (InterruptedException ignored) {
                }
            }
            System.out.println("\n[shutdown] Emitting best result...");
            emitReport();
        }));
    }

    // ── Sequence loading ──────────────────────────────────────────────────────

    private static List<Stack> loadSequence() {
        List<Stack> sequence = new ArrayList<>();
        try (Scanner scanner = new Scanner(new File(STACK_FILE))) {
            while (scanner.hasNextLine()) {
                String line = scanner.nextLine().trim();
                if (!line.isEmpty()) {
                    sequence.add(Stack.fromString(line));
                }
            }
        } catch (Exception e) {
            System.err.println("Failed to read sequence file: " + e.getMessage());
            return null;
        }
        System.out.printf("Loaded %d stacks from %s.%n", sequence.size(), STACK_FILE);
        return sequence;
    }

    private static long elapsed(long startMs) {
        return System.currentTimeMillis() - startMs;
    }
}
