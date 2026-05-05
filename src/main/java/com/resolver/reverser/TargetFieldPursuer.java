package com.resolver.reverser;

import com.resolver.exception.StackInsertionException;
import com.resolver.logic.GameField;
import com.resolver.logic.PlacementResult;
import com.resolver.logic.Stack;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.PriorityQueue;

/**
 * Directed beam search that navigates the real stack sequence toward a designed
 * target field.
 *
 * <p>At each step, the next stack from the sequence is expanded over all valid
 * {@code (column, swaps)} combinations. States are scored by
 * {@link FieldSimilarity#score(GameField, GameField)} and the top
 * {@code beamWidth} states are kept for the next round.
 *
 * <p>Memory design: only one generation of {@link BeamState} objects is live at a
 * time. Move history is stored as a lightweight list of {@link ConstructionMove}
 * records; no intermediate {@link GameField} snapshots are kept.
 */
public class TargetFieldPursuer {

    private static final int MAX_SWAPS = 3;

    /** Represents a single stack placement during field construction. */
    public record ConstructionMove(Stack originalStack, int swaps, int col, int seqIndex) {}

    private record BeamState(GameField field, List<ConstructionMove> moves) {}

    private record ScoredCandidate(int parentIndex, int col, int swaps, int score, GameField nextField) {}

    private final int beamWidth;
    private volatile boolean interrupted = false;
    private List<ConstructionMove> bestMoves = new ArrayList<>();
    private int bestDepth = 0;

    public TargetFieldPursuer(int beamWidth) {
        this.beamWidth = beamWidth;
    }

    public void interrupt() {
        this.interrupted = true;
    }

    /**
     * Runs the directed beam search.
     *
     * @param target      the designed target field to pursue
     * @param sequence    the real stack sequence (full list, 0-indexed)
     * @param startIndex  index of the first stack to use (from {@code sequenceBegin - 1})
     * @return the move list of the best state found (highest actual cascade depth)
     */
    public List<ConstructionMove> pursue(GameField target, List<Stack> sequence, int startIndex) {
        List<BeamState> beam = List.of(new BeamState(new GameField(), new ArrayList<>()));

        bestMoves = new ArrayList<>();
        bestDepth = 0;

        for (int i = startIndex; i < sequence.size() && !interrupted; i++) {
            Stack stack = sequence.get(i);
            final int seqIdx = i;

            // Score all candidate children without copying move lists.
            // also checks if a child triggers the target combo.
            List<ScoredCandidate> scored = scoreAllCandidates(beam, stack, target, seqIdx);
            if (scored.isEmpty()) {
                break;
            }

            // Keep top beamWidth candidates
            List<ScoredCandidate> top = selectTop(scored, beamWidth);

            // Build next generation: copy move list only for surviving states
            List<BeamState> nextBeam = new ArrayList<>(top.size());
            for (ScoredCandidate c : top) {
                BeamState parent = beam.get(c.parentIndex());
                List<ConstructionMove> nextMoves = new ArrayList<>(parent.moves());
                nextMoves.add(new ConstructionMove(stack, c.swaps(), c.col(), seqIdx));
                nextBeam.add(new BeamState(c.nextField(), nextMoves));
            }
            beam = nextBeam;

            // The actual depth capture now happens inside scoreAllCandidates,
            // because the trigger state collapses the field and wouldn't survive the beam.
        }

        return bestMoves;
    }

    // ── Candidate expansion ───────────────────────────────────────────────────

    private List<ScoredCandidate> scoreAllCandidates(List<BeamState> beam, Stack stack, GameField target, int seqIdx) {
        List<ScoredCandidate> candidates = new ArrayList<>(beam.size() * GameField.COLS * MAX_SWAPS);

        for (int parentIdx = 0; parentIdx < beam.size(); parentIdx++) {
            GameField parentField = beam.get(parentIdx).field();
            expandParent(parentIdx, parentField, beam.get(parentIdx).moves(), stack, target, seqIdx, candidates);
        }
        return candidates;
    }

    private void expandParent(int parentIdx, GameField parentField, List<ConstructionMove> parentMoves, Stack stack,
                               GameField target, int seqIdx, List<ScoredCandidate> out) {
        for (int col = 0; col < GameField.COLS; col++) {
            for (int swaps = 0; swaps < MAX_SWAPS; swaps++) {
                GameField next = new GameField(parentField);
                PlacementResult result;
                try {
                    result = next.insertStack(col, stack.swap(swaps));
                } catch (StackInsertionException e) {
                    continue;
                }
                
                int depth = result.comboSteps();
                if (depth > bestDepth) {
                    bestDepth = depth;
                    bestMoves = new ArrayList<>(parentMoves);
                    bestMoves.add(new ConstructionMove(stack, swaps, col, seqIdx));
                    System.out.printf("  [pursuit] step=%d  cascade depth=%d%n", seqIdx + 1, depth);
                }

                int score = FieldSimilarity.score(next, target);
                out.add(new ScoredCandidate(parentIdx, col, swaps, score, next));
            }
        }
    }

    // ── Beam selection ────────────────────────────────────────────────────────

    /**
     * Selects the top {@code width} candidates by score using a min-heap,
     * avoiding a full sort of the entire candidate list.
     */
    private List<ScoredCandidate> selectTop(List<ScoredCandidate> all, int width) {
        PriorityQueue<ScoredCandidate> heap = new PriorityQueue<>(
                width + 1, Comparator.comparingInt(ScoredCandidate::score));

        for (ScoredCandidate c : all) {
            heap.offer(c);
            if (heap.size() > width) {
                heap.poll(); // evict the lowest-scored
            }
        }
        return new ArrayList<>(heap);
    }
}
