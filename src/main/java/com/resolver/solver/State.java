package com.resolver.solver;

import com.resolver.config.ConfigManager;
import com.resolver.exception.StackInsertionException;
import com.resolver.logic.Block;
import com.resolver.logic.GameField;
import com.resolver.logic.PlacementResult;
import com.resolver.logic.Stack;

import java.util.ArrayList;
import java.util.List;

public class State implements Comparable<State> {
    public static int MAX_POINTS_TO_CARRY = ConfigManager.getInt("state.max.carry.points", 30);
    public final GameField field;
    public final int carryPoints;
    public final List<Move> moves;

    // heuristic-wise fields
    public final int totalCollectedPoints;
    public final int totalCollectedJewels;
    public final int totalFrames;
    public final int maxMultiLineComboStep;
    public final int totalSingleDepthMatches;
    public final int totalSingleDepthMultiLineMatches;
    public final int firstComboStep;
    public final int xxxGroundPlacements;
    public final int level;

    public static final boolean IS_LEVEL_PROGRESSION_ENABLED = Boolean.parseBoolean(ConfigManager.getString(
        "misc.is.level.progression.enabled", "false"));
    public static final int DEFAULT_LEVEL = 10;
    public static final int LEVEL_THRESHOLD_FIRST = 50;
    public static final int LEVEL_THRESHOLD_STEP = 25;

    public static int calculateLevel(int jewels) {
        if (!IS_LEVEL_PROGRESSION_ENABLED) {
            return DEFAULT_LEVEL;
        }
        if (jewels < LEVEL_THRESHOLD_FIRST) {
            return DEFAULT_LEVEL;
        }
        return DEFAULT_LEVEL + 1 + (jewels - LEVEL_THRESHOLD_FIRST) / LEVEL_THRESHOLD_STEP;
    }

    public record Move(Stack originalStack, int swaps, int col, int comboScore, int frames) {
    }

    private State(GameField field, int carryPoints, int totalCollectedPoints, int totalCollectedJewels, int totalFrames,
            int maxMultiLineComboStep, int totalSingleDepthMatches, int totalSingleDepthMultiLineMatches,
            int firstComboStep, int xxxGroundPlacements, int level, List<Move> moves) {
        this.field = field;
        this.carryPoints = carryPoints;
        this.totalCollectedPoints = totalCollectedPoints;
        this.totalCollectedJewels = totalCollectedJewels;
        this.totalFrames = totalFrames;
        this.maxMultiLineComboStep = maxMultiLineComboStep;
        this.totalSingleDepthMatches = totalSingleDepthMatches;
        this.totalSingleDepthMultiLineMatches = totalSingleDepthMultiLineMatches;
        this.firstComboStep = firstComboStep;
        this.xxxGroundPlacements = xxxGroundPlacements;
        this.level = level;
        this.moves = moves;
    }

    public State(GameField field) {
        this.field = new GameField(field);
        this.carryPoints = 0;
        this.totalCollectedPoints = 0;
        this.totalCollectedJewels = 0;
        this.totalFrames = 0;
        this.maxMultiLineComboStep = 0;
        this.totalSingleDepthMatches = 0;
        this.totalSingleDepthMultiLineMatches = 0;
        this.firstComboStep = 0;
        this.xxxGroundPlacements = 0;
        this.level = calculateLevel(0);
        this.moves = new ArrayList<>();
    }

    public State applyMove(Stack originalStack, int swaps, int col) {
        GameField nextField = new GameField(this.field);
        Stack swapped = originalStack.swap(swaps);
        PlacementResult result;
        try {
            result = nextField.insertStack(col, swapped);
        } catch (StackInsertionException e) {
            return null; // Invalid move (column full or path blocked)
        }

        boolean isXxxGroundPlacement = swapped.isStarStack() && this.field.getBlock(col, 0) == Block.EMPTY;

        int nextCarry = Math.min(this.carryPoints + result.score(), MAX_POINTS_TO_CARRY);
        int withdrawn = (nextCarry / 10) * 10; // 10, 20 or 30

        nextCarry -= withdrawn;
        int nextTotalPoints = this.totalCollectedPoints + withdrawn;
        int nextTotalCollectedJewels = this.totalCollectedJewels + result.clearedJewels();
        int nextTotalFrames = this.totalFrames + result.frames();
        int nextMaxMultiLine = Math.max(this.maxMultiLineComboStep, result.multiLineComboStepCount());
        int nextSingleDepth = this.totalSingleDepthMatches + (result.comboSteps() == 1 && result.score() > 0 ? 1 : 0);
        int nextSingleDepthMulti = this.totalSingleDepthMultiLineMatches + (result.comboSteps() == 1 && result.multiLineComboStepCount() > 1 ? 1 : 0);
        int nextFirstComboStep = this.firstComboStep == 0 && result.score() > 0 ? this.moves.size() + 1 : this.firstComboStep;
        int nextXxxGroundPlacements = this.xxxGroundPlacements + (isXxxGroundPlacement ? 1 : 0);
        int nextLevel = calculateLevel(nextTotalCollectedJewels);

        List<Move> nextMoves = new ArrayList<>(this.moves);
        nextMoves.add(new Move(originalStack, swaps, col, result.score(), result.frames()));

        return new State(nextField, nextCarry, nextTotalPoints, nextTotalCollectedJewels, nextTotalFrames, nextMaxMultiLine, nextSingleDepth, nextSingleDepthMulti, nextFirstComboStep, nextXxxGroundPlacements, nextLevel, nextMoves);
    }

    @Override
    public int compareTo(State other) {
        if (this.totalCollectedPoints != other.totalCollectedPoints) {
            return Integer.compare(other.totalCollectedPoints, this.totalCollectedPoints);
        }
        if (this.totalFrames != other.totalFrames) {
            return Integer.compare(this.totalFrames, other.totalFrames);
        }
        return Integer.compare(this.moves.size(), other.moves.size());
    }
}
