package com.resolver.reverser;

import com.resolver.logic.Block;
import com.resolver.logic.GameField;

import java.util.ArrayList;
import java.util.List;

/**
 * Scores how similar a {@link GameField} is to a designed target field.
 *
 * <p>Uses a "Longest Common Prefix" algorithm to model human gameplay:
 * <ul>
 *   <li>Strongly rewards building the exact sequence of target jewels from the bottom up.</li>
 *   <li>Allows temporary "garbage" jewels on top of the target structure, so the beam search
 *       can drop unwanted pieces and later clear them using cleaning combos.</li>
 *   <li>Penalizes garbage to encourage the algorithm to actively seek out cleaning combos.</li>
 *   <li>Applies a lighter penalty to garbage in "dump columns" (columns where the target is empty),
 *       encouraging the algorithm to keep target columns clean.</li>
 * </ul>
 */
public class FieldSimilarity {

    private FieldSimilarity() {}

    /**
     * Returns a similarity score between {@code current} and {@code target}.
     *
     * @param current the current game-field state
     * @param target  the designed target field
     * @return integer similarity score (higher = more similar)
     */
    public static int score(GameField current, GameField target) {
        int totalScore = 0;

        for (int col = 0; col < GameField.COLS; col++) {
            List<Block> tCol = getColumn(target, col);
            List<Block> cCol = getColumn(current, col);

            int matchLen = 0;
            for (int i = 0; i < Math.min(tCol.size(), cCol.size()); i++) {
                if (tCol.get(i) == cCol.get(i)) {
                    matchLen++;
                } else {
                    break;
                }
            }

            int garbageCount = cCol.size() - matchLen;
            boolean isTargetCol = tCol.size() > 0;

            totalScore += 100 * matchLen;

            if (isTargetCol) {
                totalScore -= 20 * garbageCount;
                if (garbageCount > 0) {
                    totalScore -= 10; // Flat penalty for having any garbage in a target column
                }
            } else {
                totalScore -= 5 * garbageCount;
                if (garbageCount > 0) {
                    totalScore -= 5; // Flat penalty for having any garbage in a dump column
                }
            }
        }

        return totalScore;
    }

    private static List<Block> getColumn(GameField f, int col) {
        List<Block> list = new ArrayList<>();
        for (int row = 0; row < GameField.ROWS_VISIBLE_AREA; row++) {
            Block b = f.getBlock(col, row);
            if (b == Block.EMPTY) {
                break;
            }
            list.add(b);
        }
        return list;
    }
}
