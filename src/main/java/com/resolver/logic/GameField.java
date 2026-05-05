package com.resolver.logic;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

import com.resolver.config.ConfigManager;
import com.resolver.exception.StackInsertionException;
import com.resolver.output.CascadeRecorder;
import com.resolver.solver.State;

public class GameField {
    public static final int INGAME_ACTION_DURATION_SCANNING = ConfigManager.getInt(
            "field.ingame.duration.scanning", 2);
    public static final int INGAME_ACTION_DURATION_LINE_CLEAR = ConfigManager.getInt(
            "field.ingame.duration.line.clear", 44);
    // Blocks hanging in the air before the fall animation starts
    public static final int INGAME_ACTION_DURATION_IDLE_AFTER_LINE_CLEAR = ConfigManager.getInt(
            "field.ingame.duration.idle.after.line.clear", 6);
    // How much frames it takes for a hanging block to fall 1 row down
    public static final int INGAME_ACTION_DURATION_HANGING_BLOCKS_FALL_PER_ROW = ConfigManager.getInt(
            "field.ingame.duration.hanging.blocks.fall.speed.per.row", 2);
    public static final int INGAME_ACTION_DURATION_NEXT_STACK_PREPARATION = ConfigManager.getInt(
            "field.ingame.duration.next.stack.preparation", 30);
    public static final int INGAME_ACTION_DURATION_VERT_TRAVEL_PER_ROW = ConfigManager.getInt(
            "field.ingame.duration.vert.travel.per.row", 2);
    public static final int INGAME_ACTION_DURATION_HORIZ_SHIFT = ConfigManager.getInt(
            "field.ingame.duration.horiz.shift", 1);

    public static final int STACK_STARTING_COL_POS = ConfigManager.getInt(
            "field.stack.starting.column.pos", 3);
    public static final int MIN_FREE_ROWS_FOR_PASS_THROUGH = 1;

    // star block (XXX) conditions; Columns 1
    private static final int STAR_JEWEL_SCORE = 30;
    private static final int STAR_BOTTOM_BONUS = 10000;

    // field dimensions
    public static int COLS = 6;
    public static int ROWS_VISIBLE_AREA = 13;
    public static int TOTAL_ROWS = ROWS_VISIBLE_AREA + 2;

    private final Block[][] grid;
    private CascadeRecorder recorder;

    public GameField() {
        this.grid = new Block[COLS][TOTAL_ROWS];
        for (int c = 0; c < COLS; c++) {
            Arrays.fill(grid[c], Block.EMPTY);
        }
    }

    public GameField(GameField other) {
        this.grid = new Block[COLS][TOTAL_ROWS];
        for (int c = 0; c < COLS; c++) {
            System.arraycopy(other.grid[c], 0, this.grid[c], 0, TOTAL_ROWS);
        }
    }

    public Block getBlock(int col, int row) {
        return grid[col][row];
    }

    public void setBlock(int col, int row, Block block) {
        grid[col][row] = block;
    }

    public void setRecorder(CascadeRecorder recorder) {
        this.recorder = recorder;
    }

    public PlacementResult insertStack(int col, Stack stack) {
        validateStartingColumn();
        validatePassThroughPath(col);

        int highestEmpty = findHighestEmptyRow(col);
        if (highestEmpty > TOTAL_ROWS - 3) {
            throw new StackInsertionException("Cannot insert stack - target column is full");
        }

        placeStackBlocks(col, highestEmpty, stack);

        int starResultScore;
        if (stack.isStarStack()) {
            starResultScore = resolveNewStarStack(highestEmpty);
        } else {
            starResultScore = resolveDeferredStarBlocks();
        }

        PlacementResult comboRes = resolveCombos();
        validateInvisibleRowsEmpty();

        int totalScore = starResultScore + comboRes.score();
        int totalFrames = calculateTravelFrames(col, highestEmpty) + comboRes.frames();
        return new PlacementResult(totalScore, totalFrames,
                comboRes.multiLineComboStepCount(), comboRes.comboSteps(), comboRes.clearedJewels());
    }

    private void validateStartingColumn() {
        if (grid[STACK_STARTING_COL_POS][ROWS_VISIBLE_AREA - 1] != Block.EMPTY) {
            throw new StackInsertionException(
                    String.format("Column %d is fully occupied", STACK_STARTING_COL_POS));
        }
    }

    private void validatePassThroughPath(int col) {
        int step = Integer.compare(col, STACK_STARTING_COL_POS);
        if (step != 0) {
            int dynamicReq = MIN_FREE_ROWS_FOR_PASS_THROUGH;
            for (int colIndex = STACK_STARTING_COL_POS + step; colIndex != col + step; colIndex += step) {
                int prevCol = colIndex - step;
                int freePrev = getFreeVisibleRows(prevCol);
                int freeCurr = getFreeVisibleRows(colIndex);

                boolean supported = (freePrev == dynamicReq && freeCurr == freePrev)
                        || prevCol == STACK_STARTING_COL_POS;

                if (!supported) {
                    dynamicReq++;
                }

                if (freeCurr < dynamicReq) {
                    if (colIndex == col) {
                        throw new StackInsertionException("Cannot insert stack - target column is full or unreachable");
                    } else {
                        throw new StackInsertionException(String.format(
                                "Cannot pass through column %d - not enough free rows", colIndex));
                    }
                }
            }
        }
    }

    private int getFreeVisibleRows(int c) {
        return Math.max(0, ROWS_VISIBLE_AREA - findHighestEmptyRow(c));
    }

    private int findHighestEmptyRow(int col) {
        int highestEmpty = 0;
        while (highestEmpty < TOTAL_ROWS && grid[col][highestEmpty] != Block.EMPTY) {
            highestEmpty++;
        }
        return highestEmpty;
    }

    private int calculateTravelFrames(int col, int highestEmpty) {
        int rowsTraveled = Math.max(0, (ROWS_VISIBLE_AREA - 1) - highestEmpty);
        int verticalFrames = rowsTraveled * INGAME_ACTION_DURATION_VERT_TRAVEL_PER_ROW;
        int horizontalFrames = Math.abs(col - STACK_STARTING_COL_POS) * INGAME_ACTION_DURATION_HORIZ_SHIFT;
        return verticalFrames + horizontalFrames + INGAME_ACTION_DURATION_NEXT_STACK_PREPARATION;
    }

    private void placeStackBlocks(int col, int highestEmpty, Stack stack) {
        grid[col][highestEmpty] = stack.get(0); // bot
        grid[col][highestEmpty + 1] = stack.get(1); // mid
        grid[col][highestEmpty + 2] = stack.get(2); // top
    }

    private void validateInvisibleRowsEmpty() {
        for (int c = 0; c < COLS; c++) {
            for (int r = ROWS_VISIBLE_AREA; r < TOTAL_ROWS; r++) {
                if (grid[c][r] != Block.EMPTY) {
                    throw new StackInsertionException(
                            "Insertion invalid - blocks remain in invisible rows after combo resolution");
                }
            }
        }
    }

    // ── Star stack mechanics ──────────────────────────────────────────────

    /**
     * Handles a freshly placed star stack (XXX).
     *
     * If the stack lands on an empty column (touches the field bottom), all X
     * blocks
     * are removed and a flat {@value #STAR_BOTTOM_BONUS} bonus is awarded.
     *
     * Otherwise, the stack touches a jewel below — all jewels of that color are
     * cleared from the visible field (30 points each), and all visible X blocks are
     * removed. Gravity is applied, which may pull X blocks from invisible rows into
     * the visible area. Those fallen X blocks remain inert for the remainder of
     * this
     * combo chain and are handled by {@link #resolveDeferredStarBlocks()} on the
     * next stack placement.
     * 
     * Note: the impact of star stacks doesn't add up to the collected jewels
     * counter!
     * It's similar to what a real Columns 1 game does.
     */
    private int resolveNewStarStack(int highestEmpty) {
        if (highestEmpty == 0) {
            removeAllVisibleXBlocks();
            return STAR_BOTTOM_BONUS;
        }
        return resolveStarColorClearing();
    }

    /**
     * Handles the "deferred star mechanic" — the weird moment where X blocks that
     * fell from invisible rows during a previous star stack's combo remain on the
     * field as inert blocks.
     *
     * When the NEXT stack is placed (always a regular, non-star stack), any X block
     * sitting on top of a jewel activates: all jewels of the touched color(s) are
     * cleared (30 points each), and all visible X blocks are removed. After this,
     * regular combo resolution proceeds normally starting at depth 1.
     *
     * This method is only called for non-star stacks. A star stack always uses
     * {@link #resolveNewStarStack(int)} instead, which implicitly clears any
     * leftover X blocks as part of its own mechanic.
     */
    private int resolveDeferredStarBlocks() {
        return resolveStarColorClearing();
    }

    /**
     * Shared star resolution logic used by both {@link #resolveNewStarStack(int)}
     * and {@link #resolveDeferredStarBlocks()}.
     *
     * Finds all X blocks in the visible area that sit directly on top of a jewel,
     * collects the unique jewel colors being touched, then removes all jewels of
     * those colors and all visible X blocks from the field. Gravity is applied
     * afterwards.
     *
     * @return star score (30 per cleared jewel)
     */
    private int resolveStarColorClearing() {
        Set<Block> targetColors = findStarTargetColors();
        if (targetColors.isEmpty()) {
            return 0;
        }

        int clearedJewels = collectStarRemovalSetAndRemove(targetColors);
        return clearedJewels * STAR_JEWEL_SCORE;
    }

    /**
     * Scans the visible field for X blocks that have a jewel (non-EMPTY, non-X)
     * directly below them. Returns the set of unique jewel colors being touched.
     */
    private Set<Block> findStarTargetColors() {
        Set<Block> colors = new HashSet<>();
        for (int c = 0; c < COLS; c++) {
            for (int r = 1; r < ROWS_VISIBLE_AREA; r++) {
                if (grid[c][r] == Block.X) {
                    Block below = grid[c][r - 1];
                    if (below != Block.EMPTY && below != Block.X) {
                        colors.add(below);
                    }
                }
            }
        }
        return colors;
    }

    /**
     * Builds the removal set (all jewels of the given colors + all visible X
     * blocks),
     * records the state for report generation, then removes them from the field
     * and applies gravity.
     *
     * @return the number of cleared jewels (X blocks are excluded from this count)
     */
    private int collectStarRemovalSetAndRemove(Set<Block> targetColors) {
        Set<Point> jewelPositions = new HashSet<>();
        Set<Point> xPositions = new HashSet<>();

        for (int c = 0; c < COLS; c++) {
            for (int r = 0; r < ROWS_VISIBLE_AREA; r++) {
                Block block = grid[c][r];
                if (block == Block.X) {
                    xPositions.add(new Point(c, r));
                } else if (targetColors.contains(block)) {
                    jewelPositions.add(new Point(c, r));
                }
            }
        }

        int clearedJewels = jewelPositions.size();
        int starScore = clearedJewels * STAR_JEWEL_SCORE;

        if (recorder != null) {
            recorder.record(grid, List.of(jewelPositions, xPositions), starScore, 0);
        }

        Set<Point> toRemove = new HashSet<>(jewelPositions);
        toRemove.addAll(xPositions);
        removeBlocksAndApplyGravity(toRemove);
        return clearedJewels;
    }

    /**
     * Removes all X blocks from the visible area (rows 0 to
     * {@value #ROWS_VISIBLE_AREA}-1).
     * Used by the star bottom-touch mechanic where no color clearing is needed.
     */
    private void removeAllVisibleXBlocks() {
        for (int c = 0; c < COLS; c++) {
            for (int r = 0; r < ROWS_VISIBLE_AREA; r++) {
                if (grid[c][r] == Block.X) {
                    grid[c][r] = Block.EMPTY;
                }
            }
        }
    }

    public PlacementResult resolveCombos() {
        int comboScore = 0;
        int comboDepth = 1;
        int totalFrames = 0;
        int maxMatchedLinesInOneStep = 0;
        int totalClearedJewels = 0;

        while (true) {
            totalFrames += INGAME_ACTION_DURATION_SCANNING;
            List<Set<Point>> matchedLines = findMatchedLines();
            if (matchedLines.isEmpty()) {
                break;
            }
            if (matchedLines.size() > maxMatchedLinesInOneStep) {
                maxMatchedLinesInOneStep = matchedLines.size();
            }
            totalFrames += INGAME_ACTION_DURATION_LINE_CLEAR;

            int stepBaseScore = 0;
            Set<Point> blocksToRemove = new HashSet<>();
            for (Set<Point> line : matchedLines) {
                int lineLength = line.size();
                stepBaseScore = applyColumns3PointsFormula(stepBaseScore, lineLength, comboDepth);
                blocksToRemove.addAll(line);
            }

            int maxDrop = calculateMaxDrop(blocksToRemove);
            totalClearedJewels += blocksToRemove.size();
            totalFrames += INGAME_ACTION_DURATION_IDLE_AFTER_LINE_CLEAR
                    + (maxDrop * INGAME_ACTION_DURATION_HANGING_BLOCKS_FALL_PER_ROW);

            if (recorder != null) {
                recorder.record(grid, matchedLines, stepBaseScore, comboDepth);
            }

            comboScore = Math.min(State.MAX_POINTS_TO_CARRY, comboScore + stepBaseScore);

            removeBlocksAndApplyGravity(blocksToRemove);
            comboDepth++;
        }

        int multiLineComboCount = (maxMatchedLinesInOneStep > 1) ? maxMatchedLinesInOneStep : 0;
        return new PlacementResult(comboScore, totalFrames, multiLineComboCount, comboDepth - 1, totalClearedJewels);
    }

    private static int applyColumns3PointsFormula(int stepBaseScore, int lineLength, int comboDepth) {
        stepBaseScore += 3 * (lineLength - 2) + 4 * (comboDepth - 1);
        return stepBaseScore;
    }

    private int calculateMaxDrop(Set<Point> blocksToRemove) {
        int maxDrop = 0;
        for (int col = 0; col < COLS; col++) {
            int currentGap = 0;
            for (int row = 0; row < TOTAL_ROWS; row++) {
                if (blocksToRemove.contains(new Point(col, row))) {
                    currentGap++;
                } else if (grid[col][row] != Block.EMPTY) {
                    if (currentGap > maxDrop) {
                        maxDrop = currentGap;
                    }
                }
            }
        }
        return maxDrop;
    }

    private List<Set<Point>> findMatchedLines() {
        List<Set<Point>> lines = new ArrayList<>();
        int[][] dirs = { { 1, 0 }, { 0, 1 }, { 1, 1 }, { 1, -1 } };

        for (int[] dir : dirs) {
            int dx = dir[0];
            int dy = dir[1];

            for (int x = 0; x < COLS; x++) {
                for (int y = 0; y < ROWS_VISIBLE_AREA; y++) {
                    Block color = grid[x][y];
                    if (color == Block.EMPTY || color == Block.X)
                        continue;

                    int px = x - dx;
                    int py = y - dy;
                    if (isVisible(px, py) && grid[px][py] == color) {
                        continue;
                    }

                    int nx = x;
                    int ny = y;
                    int len = 0;
                    while (isVisible(nx, ny) && grid[nx][ny] == color) {
                        len++;
                        nx += dx;
                        ny += dy;
                    }

                    if (len >= 3) {
                        Set<Point> line = new HashSet<>();
                        nx = x;
                        ny = y;
                        for (int i = 0; i < len; i++) {
                            line.add(new Point(nx, ny));
                            nx += dx;
                            ny += dy;
                        }
                        lines.add(line);
                    }
                }
            }
        }
        return lines;
    }

    private boolean isVisible(int col, int row) {
        return col >= 0 && col < COLS && row >= 0 && row < ROWS_VISIBLE_AREA;
    }

    private boolean isValid(int col, int row) {
        return col >= 0 && col < COLS && row >= 0 && row < TOTAL_ROWS;
    }

    private void removeBlocksAndApplyGravity(Set<Point> toRemove) {
        for (int col = 0; col < COLS; col++) {
            List<Block> remaining = new ArrayList<>();
            for (int row = 0; row < TOTAL_ROWS; row++) {
                if (grid[col][row] != Block.EMPTY && !toRemove.contains(new Point(col, row))) {
                    remaining.add(grid[col][row]);
                }
            }
            for (int row = 0; row < TOTAL_ROWS; row++) {
                if (row < remaining.size()) {
                    grid[col][row] = remaining.get(row);
                } else {
                    grid[col][row] = Block.EMPTY;
                }
            }
        }
    }
}
