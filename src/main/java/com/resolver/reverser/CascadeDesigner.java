package com.resolver.reverser;

import com.resolver.logic.Block;
import com.resolver.logic.GameField;
import com.resolver.logic.PlacementResult;
import com.resolver.logic.Point;
import com.resolver.logic.Stack;

import java.security.SecureRandom;
import java.util.*;

/**
 * Reverse-constructs a target {@link GameField} that produces a cascade of exactly
 * {@code targetDepth} steps when {@link GameField#resolveCombos()} is called on it.
 *
 * <p>Uses a "Lift and Insert" algorithm: starting from an empty board, it un-clears
 * matches by inserting jewels into valid positions and lifting existing jewels up,
 * perfectly reverse-engineering game gravity.
 */
public class CascadeDesigner {

    private static final Block[] JEWEL_COLORS = { Block.R, Block.O, Block.Y, Block.G, Block.B, Block.P };
    private static final Random RANDOM = new SecureRandom();

    private final int maxAttempts;

    public CascadeDesigner(int maxAttempts) {
        this.maxAttempts = maxAttempts;
    }

    /**
     * Attempts to design a field achieving {@code targetDepth} cascade steps.
     *
     * @return the designed field, or {@code null} if the target depth could not
     *         be reached within {@code maxAttempts} tries.
     */
    public GameField design(int targetDepth, List<Stack> sequence, int sequenceStartIndex) {
        for (int attempt = 0; attempt < maxAttempts; attempt++) {
            GameField board = new GameField();
            if (buildLayers(board, targetDepth, sequence, sequenceStartIndex)) {
                return board;
            }
        }
        return null;
    }


    // ── Layer construction ────────────────────────────────────────────────────
    private boolean buildLayers(GameField board, int targetDepth, List<Stack> sequence, int sequenceStartIndex) {
        int windowSize = 3; // ~3 stacks needed per depth to provide sufficient pieces
        
        for (int layer = 0; layer < targetDepth; layer++) {
            int startIdx = sequenceStartIndex + layer * windowSize;
            int endIdx = Math.min(sequence.size(), startIdx + windowSize * 3);
            
            List<Block> preferredColors = getPreferredColors(sequence, startIdx, endIdx);
            
            if (!addLayer(board, layer + 1, preferredColors)) {
                return false;
            }
        }
        return verifyDepth(board) == targetDepth;
    }

    /**
     * Tries to "un-clear" one layer of jewels into {@code board} such that afterwards
     * {@code resolveCombos()} produces exactly {@code expectedDepth} steps.
     */
    private boolean addLayer(GameField board, int expectedDepth, List<Block> preferredColors) {
        int[] h = getColumnHeights(board);
        List<List<Point>> candidates = generateCandidates(h);
        Collections.shuffle(candidates, RANDOM);

        for (List<Point> candidate : candidates) {
            for (Block color : preferredColors) {
                GameField test = unclearMatch(board, candidate, color);
                if (verifyDepth(test) == expectedDepth) {
                    copyField(test, board);
                    return true;
                }
            }
        }
        return false;
    }

    private List<Block> getPreferredColors(List<Stack> sequence, int start, int end) {
        if (start >= sequence.size()) {
            List<Block> colors = new ArrayList<>(Arrays.asList(JEWEL_COLORS));
            Collections.shuffle(colors, RANDOM);
            return colors;
        }
        
        Map<Block, Integer> counts = new HashMap<>();
        for (int i = start; i < end; i++) {
            Stack s = sequence.get(i);
            counts.put(s.getBot(), counts.getOrDefault(s.getBot(), 0) + 1);
            counts.put(s.getMid(), counts.getOrDefault(s.getMid(), 0) + 1);
            counts.put(s.getTop(), counts.getOrDefault(s.getTop(), 0) + 1);
        }
        
        List<Block> colors = new ArrayList<>(Arrays.asList(JEWEL_COLORS));
        colors.sort((c1, c2) -> Integer.compare(counts.getOrDefault(c2, 0), counts.getOrDefault(c1, 0)));
        return colors;
    }

    /** Returns the actual combo depth produced by the given field (non-destructive). */
    public int verifyDepth(GameField field) {
        GameField copy = new GameField(field);
        PlacementResult result = copy.resolveCombos();
        return result.comboSteps();
    }

    private void copyField(GameField source, GameField dest) {
        for (int c = 0; c < GameField.COLS; c++) {
            for (int r = 0; r < GameField.ROWS_VISIBLE_AREA; r++) {
                dest.setBlock(c, r, source.getBlock(c, r));
            }
        }
    }

    private int[] getColumnHeights(GameField board) {
        int[] h = new int[GameField.COLS];
        for (int c = 0; c < GameField.COLS; c++) {
            int r = 0;
            while (r < GameField.ROWS_VISIBLE_AREA && board.getBlock(c, r) != Block.EMPTY) {
                r++;
            }
            h[c] = r;
        }
        return h;
    }

    // ── Lift and Insert ───────────────────────────────────────────────────────

    /**
     * Applies the inverse of gravity + clear: inserts jewels at the specified points
     * and shifts all existing jewels above them UP by one space.
     */
    private GameField unclearMatch(GameField board, List<Point> match, Block color) {
        GameField next = new GameField(board);

        // Group insertions by column
        Map<Integer, List<Integer>> colInsertions = new HashMap<>();
        for (Point p : match) {
            colInsertions.computeIfAbsent(p.col(), k -> new ArrayList<>()).add(p.row());
        }

        for (Map.Entry<Integer, List<Integer>> entry : colInsertions.entrySet()) {
            int col = entry.getKey();
            List<Integer> rows = entry.getValue();
            Collections.sort(rows);

            for (int row : rows) {
                // Shift all jewels from 'row' upwards by 1
                for (int r = GameField.ROWS_VISIBLE_AREA - 1; r > row; r--) {
                    next.setBlock(col, r, next.getBlock(col, r - 1));
                }
                // Insert the new jewel
                next.setBlock(col, row, color);
            }
        }
        return next;
    }

    // ── Candidate generation ──────────────────────────────────────────────────

    /**
     * Generates all valid un-clear shapes (lines of 3+).
     * A shape is valid if no insertion causes a floating jewel (inserted above current column height)
     * and no column's total height exceeds the visible area.
     */
    private List<List<Point>> generateCandidates(int[] h) {
        List<List<Point>> candidates = new ArrayList<>();
        int maxLen = 5;

        for (int len = 3; len <= maxLen; len++) {
            // Horizontal
            for (int row = 0; row < GameField.ROWS_VISIBLE_AREA; row++) {
                for (int col = 0; col <= GameField.COLS - len; col++) {
                    List<Point> m = new ArrayList<>();
                    for (int i = 0; i < len; i++) m.add(new Point(col + i, row));
                    if (isValidUnclear(m, h)) candidates.add(m);
                }
            }
            // Vertical matches disabled!
            // In a drop puzzle, vertical blocks are mathematically much harder to coordinate
            // across different heights, requiring surgical intra-column combos.
            // Horizontal and Diagonal matches are naturally formed by side-by-side stack drops.
            
            // Diagonal Up-Right
            for (int col = 0; col <= GameField.COLS - len; col++) {
                for (int row = 0; row <= GameField.ROWS_VISIBLE_AREA - len; row++) {
                    List<Point> m = new ArrayList<>();
                    for (int i = 0; i < len; i++) m.add(new Point(col + i, row + i));
                    if (isValidUnclear(m, h)) candidates.add(m);
                }
            }
            // Diagonal Down-Right
            for (int col = 0; col <= GameField.COLS - len; col++) {
                for (int row = len - 1; row < GameField.ROWS_VISIBLE_AREA; row++) {
                    List<Point> m = new ArrayList<>();
                    for (int i = 0; i < len; i++) m.add(new Point(col + i, row - i));
                    if (isValidUnclear(m, h)) candidates.add(m);
                }
            }
        }
        return candidates;
    }

    private boolean isValidUnclear(List<Point> m, int[] h) {
        int[] insertions = new int[GameField.COLS];
        for (Point p : m) {
            int col = p.col();
            int row = p.row();
            // A jewel cannot be inserted "floating" in empty space
            if (row > h[col] + insertions[col]) {
                return false;
            }
            insertions[col]++;
            // The column cannot exceed the visible board height
            if (h[col] + insertions[col] > GameField.ROWS_VISIBLE_AREA) {
                return false;
            }
        }
        return true;
    }
}
