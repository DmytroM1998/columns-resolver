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
    public int totalCollectedPoints;
    public int totalCollectedJewels;
    public int totalFrames;
    public int maxMultiLineComboStep;
    public int maxComboSteps;
    public int totalComboEvents;
    public int totalSingleDepthMatches;
    public int totalSingleDepthMultiLineMatches;
    public int firstComboStep;
    public int xxxGroundPlacements;
    public int totalColumn0NotXxxPlacements;
    public int level;
    public int pendingStarStackIn;

    public static final boolean IS_LEVEL_PROGRESSION_ENABLED = Boolean.parseBoolean(ConfigManager.getString(
            "misc.is.level.progression.enabled", "false"));
    public static final int DEFAULT_LEVEL = 10;
    public static final int LEVEL_THRESHOLD_FIRST = 50;
    public static final int LEVEL_THRESHOLD_STEP = 25;

    public static final int STAR_REPLACEMENT_DELAY = 1;
    public static final int NO_PENDING_STAR = -1;

    // 13, 19, 27, 37, 49, 63, 79, 97, 117, 139, 163, 189, 217, 247, 279, 313, 349,
    // 387
    public static boolean isStarTriggerLevel(int level) {
        if (level < 13) {
            return false;
        }

        int d = 4 * level - 27;
        int root = (int) Math.round(Math.sqrt(d));
        if (root * root != d) {
            return false;
        }
        return (-5 + root) % 2 == 0;
    }

    public static int calculateLevel(int jewels) {
        if (!IS_LEVEL_PROGRESSION_ENABLED) {
            return DEFAULT_LEVEL;
        }
        if (jewels < LEVEL_THRESHOLD_FIRST) {
            return DEFAULT_LEVEL;
        }
        return DEFAULT_LEVEL + 1 + (jewels - LEVEL_THRESHOLD_FIRST) / LEVEL_THRESHOLD_STEP;
    }

    public record Move(Stack originalStack, int swaps, int col, int comboScore, int comboSteps, int frames, int level,
            int totalCollectedJewels) {
    }

    private State(GameField field, int carryPoints, int totalCollectedPoints, int totalCollectedJewels, int totalFrames,
            int maxMultiLineComboStep, int maxComboSteps, int totalComboEvents, int totalSingleDepthMatches,
            int totalSingleDepthMultiLineMatches,
            int firstComboStep, int xxxGroundPlacements, int totalColumn0NotXxxPlacements, int level,
            int pendingStarStackIn, List<Move> moves) {
        this.field = field;
        this.carryPoints = carryPoints;
        this.totalCollectedPoints = totalCollectedPoints;
        this.totalCollectedJewels = totalCollectedJewels;
        this.totalFrames = totalFrames;
        this.maxMultiLineComboStep = maxMultiLineComboStep;
        this.maxComboSteps = maxComboSteps;
        this.totalComboEvents = totalComboEvents;
        this.totalSingleDepthMatches = totalSingleDepthMatches;
        this.totalSingleDepthMultiLineMatches = totalSingleDepthMultiLineMatches;
        this.firstComboStep = firstComboStep;
        this.xxxGroundPlacements = xxxGroundPlacements;
        this.totalColumn0NotXxxPlacements = totalColumn0NotXxxPlacements;
        this.level = level;
        this.pendingStarStackIn = pendingStarStackIn;
        this.moves = moves;
    }

    public State(GameField field) {
        this(field, calculateLevel(0), 0);
    }

    public State(GameField field, int level, int totalCollectedJewels) {
        this.field = new GameField(field);
        this.carryPoints = 0;
        this.totalCollectedPoints = 0;
        this.totalCollectedJewels = totalCollectedJewels;
        this.totalFrames = 0;
        this.maxMultiLineComboStep = 0;
        this.maxComboSteps = 0;
        this.totalComboEvents = 0;
        this.totalSingleDepthMatches = 0;
        this.totalSingleDepthMultiLineMatches = 0;
        this.firstComboStep = 0;
        this.xxxGroundPlacements = 0;
        this.totalColumn0NotXxxPlacements = 0;
        this.level = level;
        this.pendingStarStackIn = NO_PENDING_STAR;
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
        int nextMaxComboSteps = Math.max(this.maxComboSteps, result.comboSteps());
        int nextComboEvents = this.totalComboEvents + (result.comboSteps() > 0 ? 1 : 0);
        int nextSingleDepth = this.totalSingleDepthMatches + (result.comboSteps() == 1 && result.score() > 0 ? 1 : 0);
        int nextSingleDepthMulti = this.totalSingleDepthMultiLineMatches
                + (result.comboSteps() == 1 && result.multiLineComboStepCount() > 1 ? 1 : 0);
        int nextFirstComboStep = this.firstComboStep == 0 && result.score() > 0 ? this.moves.size() + 1
                : this.firstComboStep;
        int nextXxxGroundPlacements = this.xxxGroundPlacements + (isXxxGroundPlacement ? 1 : 0);
        int nextColumn0NotXxxPlacements = this.totalColumn0NotXxxPlacements
                + (col == 0 && !swapped.isStarStack() ? 1 : 0);
        int nextLevel = calculateLevel(nextTotalCollectedJewels);

        // --- pendingStarStackIn countdown logic ---
        int nextPendingStarStackIn;
        if (isStarTriggerLevel(nextLevel) && nextLevel > this.level) {
            // A new star trigger level was just crossed.
            // This ALWAYS sets countdown to 1, even if a previous countdown was
            // already active (e.g., the player crossed two trigger levels in quick
            // succession). The most recent trigger overwrites because in the real
            // game, the newest level-up event is what determines the next XXX
            // replacement — the earlier pending one would have been "consumed"
            // by this very stack placement or the next one.
            nextPendingStarStackIn = STAR_REPLACEMENT_DELAY;
        } else if (this.pendingStarStackIn > 0) {
            // No new trigger, but a countdown is active — decrement it.
            nextPendingStarStackIn = this.pendingStarStackIn - 1;
        } else {
            // No trigger, no active countdown.
            nextPendingStarStackIn = NO_PENDING_STAR;
        }

        List<Move> nextMoves = new ArrayList<>(this.moves);
        nextMoves.add(new Move(originalStack, swaps, col, result.score(), result.comboSteps(), result.frames(),
                nextLevel, nextTotalCollectedJewels));

        return new State(nextField, nextCarry, nextTotalPoints, nextTotalCollectedJewels, nextTotalFrames,
                nextMaxMultiLine, nextMaxComboSteps, nextComboEvents, nextSingleDepth, nextSingleDepthMulti,
                nextFirstComboStep, nextXxxGroundPlacements, nextColumn0NotXxxPlacements, nextLevel,
                nextPendingStarStackIn, nextMoves);
    }

    public State setTotalCollectedPoints(int val) {
        this.totalCollectedPoints = val;
        return this;
    }

    public State setTotalCollectedJewels(int val) {
        this.totalCollectedJewels = val;
        return this;
    }

    public State setTotalFrames(int val) {
        this.totalFrames = val;
        return this;
    }

    public State setMaxMultiLineComboStep(int val) {
        this.maxMultiLineComboStep = val;
        return this;
    }

    public State setMaxComboSteps(int val) {
        this.maxComboSteps = val;
        return this;
    }

    public State setTotalSingleDepthMatches(int val) {
        this.totalSingleDepthMatches = val;
        return this;
    }

    public State setTotalSingleDepthMultiLineMatches(int val) {
        this.totalSingleDepthMultiLineMatches = val;
        return this;
    }

    public State setFirstComboStep(int val) {
        this.firstComboStep = val;
        return this;
    }

    public State setXxxGroundPlacements(int val) {
        this.xxxGroundPlacements = val;
        return this;
    }

    public State setTotalColumn0NotXxxPlacements(int val) {
        this.totalColumn0NotXxxPlacements = val;
        return this;
    }

    public State setLevel(int val) {
        this.level = val;
        return this;
    }

    public State setPendingStarStackIn(int val) {
        this.pendingStarStackIn = val;
        return this;
    }

    public State setTotalComboEvents(int val) {
        this.totalComboEvents = val;
        return this;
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
