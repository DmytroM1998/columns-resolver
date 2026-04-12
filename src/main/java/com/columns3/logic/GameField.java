package com.columns3.logic;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

import com.columns3.exception.StackInsertionException;
import com.columns3.output.CascadeRecorder;

public class GameField {
    public static final int INGAME_ACTION_DURATION_SCANNING = 6;
    public static final int INGAME_ACTION_DURATION_LINE_CLEAR = 44;
    // Blocks hanging in the air before the fall animation starts
    public static final int INGAME_ACTION_DURATION_IDLE_AFTER_LINE_CLEAR = 6;
    public static final int INGAME_ACTION_DURATION_PER_ROW_FALL = 2;
    // actually 30. Maybe scanning should be lower
    public static final int INGAME_ACTION_DURATION_NEXT_STACK_PREPARATION = 26;
    public static final int INGAME_ACTION_DURATION_VERT_TRAVEL_PER_ROW = 2;
    public static final int INGAME_ACTION_DURATION_HORIZ_SHIFT = 1;

    private static final int MAX_POINTS_TO_CARRY = 30;
    public static final int STACK_STARTING_COL_POS = 2;
    public static final int ROWS = 13;
    public static final int COLS = 6;
    private final Block[][] grid;

    public GameField() {
        this.grid = new Block[COLS][ROWS];
        for (int c = 0; c < COLS; c++) {
            Arrays.fill(grid[c], Block.EMPTY);
        }
    }

    public GameField(GameField other) {
        this.grid = new Block[COLS][ROWS];
        for (int c = 0; c < COLS; c++) {
            System.arraycopy(other.grid[c], 0, this.grid[c], 0, ROWS);
        }
    }

    public Block getBlock(int col, int row) {
        return grid[col][row];
    }

    public void setBlock(int col, int row, Block block) {
        grid[col][row] = block;
    }

    public boolean canInsert(int col) {
        return grid[col][ROWS - 1] == Block.EMPTY &&
                grid[col][ROWS - 2] == Block.EMPTY &&
                grid[col][ROWS - 3] == Block.EMPTY;
    }

    private CascadeRecorder recorder;

    public void setRecorder(CascadeRecorder recorder) {
        this.recorder = recorder;
    }

    public PlacementResult insertStack(int col, Stack stack) {
        // If the starting column is full, we cannot insert the stack
        if (grid[STACK_STARTING_COL_POS][ROWS - 1] != Block.EMPTY) {
            throw new StackInsertionException(
                    String.format("Column %d is fully occupied", STACK_STARTING_COL_POS));
        }

        // You cannot pass through a column if it has 1 or less empty rows
        int step = Integer.compare(col, STACK_STARTING_COL_POS); // where to move, left or right
        if (step != 0) {
            for (int colIndex = STACK_STARTING_COL_POS + step; colIndex != col; colIndex += step) {
                if (grid[colIndex][ROWS - 2] != Block.EMPTY) {
                    throw new StackInsertionException(String.format(
                            "Cannot pass through column %d - not enough free rows", colIndex));
                }
            }
        }

        int highestEmpty = 0;
        while (highestEmpty < ROWS && grid[col][highestEmpty] != Block.EMPTY) {
            highestEmpty++;
        }
        if (highestEmpty > ROWS - 3) {
            throw new StackInsertionException("Cannot insert stack - target column is full");
        }

        int rowsTraveled = (ROWS - 1) - highestEmpty;
        int verticalFrames = rowsTraveled * INGAME_ACTION_DURATION_VERT_TRAVEL_PER_ROW;
        int horizontalFrames = Math.abs(col - STACK_STARTING_COL_POS) * INGAME_ACTION_DURATION_HORIZ_SHIFT;
        int totalFrames = verticalFrames + horizontalFrames + INGAME_ACTION_DURATION_NEXT_STACK_PREPARATION;

        grid[col][highestEmpty] = stack.get(0); // bot
        grid[col][highestEmpty + 1] = stack.get(1); // mid
        grid[col][highestEmpty + 2] = stack.get(2); // top

        PlacementResult comboRes = resolveCombos();
        return new PlacementResult(comboRes.score(), totalFrames + comboRes.frames(),
                comboRes.multiLineComboStepCount(), comboRes.comboSteps());
    }

    public PlacementResult resolveCombos() {
        int comboScore = 0;
        int comboDepth = 1;
        int totalFrames = 0;
        int lastStepMatchedLinesCount = 0;

        while (true) {
            totalFrames += INGAME_ACTION_DURATION_SCANNING;
            List<Set<Point>> matchedLines = findMatchedLines();
            if (matchedLines.isEmpty()) {
                break;
            }
            lastStepMatchedLinesCount = matchedLines.size();
            totalFrames += INGAME_ACTION_DURATION_LINE_CLEAR;

            int stepBaseScore = 0;
            Set<Point> blocksToRemove = new HashSet<>();
            for (Set<Point> line : matchedLines) {
                int lineLen = line.size();
                // it's the columns 3 points formula!
                stepBaseScore += 3 * (lineLen - 2) + 4 * (comboDepth - 1);
                blocksToRemove.addAll(line);
            }

            int maxDrop = calculateMaxDrop(blocksToRemove);
            totalFrames += INGAME_ACTION_DURATION_IDLE_AFTER_LINE_CLEAR
                    + (maxDrop * INGAME_ACTION_DURATION_PER_ROW_FALL);

            if (recorder != null) {
                recorder.record(grid, matchedLines, stepBaseScore, comboDepth);
            }

            comboScore = Math.min(MAX_POINTS_TO_CARRY, comboScore + stepBaseScore);

            removeBlocksAndApplyGravity(blocksToRemove);
            comboDepth++;
        }

        int multiLineComboCount = (lastStepMatchedLinesCount > 1) ? lastStepMatchedLinesCount : 0;
        return new PlacementResult(comboScore, totalFrames, multiLineComboCount, comboDepth - 1);
    }

    private int calculateMaxDrop(Set<Point> blocksToRemove) {
        int maxDrop = 0;
        for (int col = 0; col < COLS; col++) {
            int currentGap = 0;
            for (int row = 0; row < ROWS; row++) {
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
                for (int y = 0; y < ROWS; y++) {
                    Block color = grid[x][y];
                    if (color == Block.EMPTY)
                        continue;

                    int px = x - dx;
                    int py = y - dy;
                    if (isValid(px, py) && grid[px][py] == color) {
                        continue;
                    }

                    int nx = x;
                    int ny = y;
                    int len = 0;
                    while (isValid(nx, ny) && grid[nx][ny] == color) {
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

    private boolean isValid(int col, int row) {
        return col >= 0 && col < COLS && row >= 0 && row < ROWS;
    }

    private void removeBlocksAndApplyGravity(Set<Point> toRemove) {
        for (int col = 0; col < COLS; col++) {
            List<Block> remaining = new ArrayList<>();
            for (int row = 0; row < ROWS; row++) {
                if (grid[col][row] != Block.EMPTY && !toRemove.contains(new Point(col, row))) {
                    remaining.add(grid[col][row]);
                }
            }
            for (int row = 0; row < ROWS; row++) {
                if (row < remaining.size()) {
                    grid[col][row] = remaining.get(row);
                } else {
                    grid[col][row] = Block.EMPTY;
                }
            }
        }
    }
}
