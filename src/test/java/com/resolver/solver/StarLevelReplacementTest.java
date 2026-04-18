package com.resolver.solver;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import com.resolver.logic.Block;
import com.resolver.logic.GameField;
import com.resolver.logic.Stack;
import java.lang.reflect.Constructor;
import java.util.Collections;

public class StarLevelReplacementTest {

    @Test
    public void testSimplifiedScenario() throws Exception {
        // We'll use reflection to instantiate State with custom initial values safely.
        GameField field = new GameField();

        // We need a vertical match to happen upon RRR placement.
        // It should match 3 jewels (so total cleared jewels goes to 100).
        // Let's set 2 'R' blocks in column 0.
        field.setBlock(2, 0, Block.R);
        field.setBlock(2, 1, Block.R);

        // Initialize state at level 12 and 97 jewels.
        Constructor<State> constructor = State.class.getDeclaredConstructor(
                GameField.class, int.class, int.class, int.class, int.class,
                int.class, int.class, int.class, int.class, int.class, int.class, int.class, java.util.List.class);
        constructor.setAccessible(true);
        State startState = constructor.newInstance(field, 0, 0, 97, 0, 0, 0, 0, 0, 0, 12, State.NO_PENDING_STAR,
                Collections.emptyList());

        // 1. Place RRR stack on col 2 -> combo clears 3 R's -> 100 total jewels ->
        // Level 13 -> star trigger crossed
        Stack s1 = Stack.fromString("RRR");
        State state1 = startState.applyMove(s1, 0, 2);

        assertEquals(102, state1.totalCollectedJewels);
        assertEquals(13, state1.level);
        assertEquals(1, state1.pendingStarStackIn);

        // 2. Place BGO stack anywhere -> countdown decrements to 0
        Stack s2 = Stack.fromString("BGO");
        State state2 = state1.applyMove(s2, 0, 3);

        assertEquals(0, state2.pendingStarStackIn);

        // 3. Place PGR stack -> countdown decrements to -1 (the stack replacement to
        // XXX is handled in Solver, not State)
        Stack s3 = Stack.fromString("PGR");
        State state3 = state2.applyMove(s3, 0, 4);

        assertEquals(State.NO_PENDING_STAR, state3.pendingStarStackIn);
    }

    @ParameterizedTest
    @ValueSource(ints = { 13, 19, 27, 37, 49, 63, 79, 97, 117, 139, 163, 189, 217, 247, 279, 313, 349, 387 })
    public void testIsStarTriggerLevel_validLevels_returnsTrue(int level) {
        assertTrue(State.isStarTriggerLevel(level), "Level " + level + " should be a star trigger");
    }

    @ParameterizedTest
    @ValueSource(ints = { 10, 11, 12, 14, 18, 20, 26, 28, 50, 100 })
    public void testIsStarTriggerLevel_invalidLevels_returnsFalse(int level) {
        assertFalse(State.isStarTriggerLevel(level), "Level " + level + " should NOT be a star trigger");
    }
}
