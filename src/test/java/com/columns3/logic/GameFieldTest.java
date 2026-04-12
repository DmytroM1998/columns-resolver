package com.columns3.logic;

import org.junit.jupiter.api.Test;

import com.columns3.exception.StackInsertionException;

import static org.junit.jupiter.api.Assertions.*;

public class GameFieldTest {

    @Test
    public void insertStack_fieldCellsHaveExpectedValues() {
        GameField field = new GameField();
        Stack s = Stack.fromString("ROG"); // R(bot), O(mid), G(top)

        PlacementResult res = field.insertStack(0, s);
        assertEquals(0, res.score());
        assertEquals(Block.R, field.getBlock(0, 0));
        assertEquals(Block.O, field.getBlock(0, 1));
        assertEquals(Block.G, field.getBlock(0, 2));
        assertEquals(Block.EMPTY, field.getBlock(0, 3));
    }

    @Test
    public void swap_returnsStacks() {
        Stack s = Stack.fromString("YBY"); // Y(bot), B(mid), Y(top)
        Stack swapped1 = s.swap(1);
        assertEquals("BYY", swapped1.toString());
        assertEquals(Block.B, swapped1.getBot());
        assertEquals(Block.Y, swapped1.getMid());
        assertEquals(Block.Y, swapped1.getTop());

        Stack s2 = Stack.fromString("OGY"); // O(bot), G(mid), Y(top)
        Stack swapped2 = s2.swap(2);
        assertEquals("YOG", swapped2.toString());
    }

    @Test
    public void insertStack_simpleHorizontalMatch_returnsPoints() {
        GameField field = new GameField();
        field.insertStack(0, Stack.fromString("RBB"));
        field.insertStack(1, Stack.fromString("RBB"));
        PlacementResult res = field.insertStack(2, Stack.fromString("RBB"));

        // Match 3 R's -> score 3
        // Match 3 B's (mid) -> score 3
        // Match 3 B's (top) -> score 3
        // Total BaseScore = 9. Total Score = 9.
        assertEquals(9, res.score());
    }

    @Test
    public void resolveCombos_returnsPoints() {
        // "3 + 3 + (3 + 3) = 3 -> 10 -> 30"
        GameField field = new GameField();

        // Initial state:
        // Col 0: G(0), G(1), G(2), Y(3), Y(4), P(5), Y(6)
        field.setBlock(0, 0, Block.G);
        field.setBlock(0, 1, Block.G);
        field.setBlock(0, 2, Block.G);
        field.setBlock(0, 3, Block.Y);
        field.setBlock(0, 4, Block.Y);
        field.setBlock(0, 5, Block.P);
        field.setBlock(0, 6, Block.Y);

        // Col 1: B(0), B(1), P(2), B(3)
        field.setBlock(1, 0, Block.B);
        field.setBlock(1, 1, Block.B);
        field.setBlock(1, 2, Block.P);
        field.setBlock(1, 3, Block.B);

        // Col 2: R(0), O(1), P(2)
        field.setBlock(2, 0, Block.R);
        field.setBlock(2, 1, Block.O);
        field.setBlock(2, 2, Block.P);

        PlacementResult res = field.resolveCombos();

        // Scan 1: GGG matches in Col 0. Score: 3.
        // Drops Y, Y, P, Y in Col 0 to row 0, 1, 2, 3.
        // Scan 2: PPP matches horizontally at row 2. Depth=2. Score: 3 + 4*1 = 7.
        // Total=10.
        // Removes P in Cols 0, 1, 2.
        // Drops Y in Col 0 to row 2, making YYY.
        // Drops B in Col 1 to row 2, making BBB.
        // Scan 3: YYY and BBB match vertically. Depth=3. Score for each = 3 + 4*2 = 11.
        // Sum=22. Total=32 -> capped at 30.
        assertEquals(30, res.score());
    }

    @Test
    public void insertSampleStacks_returnsPoints() {
        GameField field = new GameField();
        field.insertStack(0, Stack.fromString("GGP").swap(0));
        field.insertStack(1, Stack.fromString("YBY").swap(1)); // BYY
        field.insertStack(2, Stack.fromString("RRP").swap(0)); // RRP
        PlacementResult res = field.insertStack(1, Stack.fromString("YGP").swap(0)); // YGP

        assertEquals(10, res.score());
    }

    @Test
    public void putNewStack_startingColumnIsFull_throwsException() {
        GameField field = new GameField();
        for (int i = 0; i < GameField.ROWS; i++) {
            field.setBlock(GameField.STACK_STARTING_COL_POS, i, Block.R);
        }
        Stack s = Stack.fromString("BBB");

        Exception ex = assertThrows(StackInsertionException.class, () -> field.insertStack(0, s));
        assertTrue(ex.getMessage().contains("Column " + GameField.STACK_STARTING_COL_POS + " is fully occupied"));
    }

    @Test
    public void placeStackToTheRight_pathIsBlocked_throwsException() {
        GameField field = new GameField();
        // Occupy column 3 up to ROWS-1 (meaning it has no free row)
        for (int i = 0; i <= GameField.ROWS - 1; i++) {
            field.setBlock(3, i, Block.Y);
        }
        Stack s = Stack.fromString("BBB");

        // Target is col 4. Start is 2. Path passes through 3.
        Exception ex = assertThrows(StackInsertionException.class, () -> field.insertStack(4, s));
        assertTrue(ex.getMessage().contains("Cannot pass through column 3"));

        // Attempting to drop at 3 should fail because target column is full (needs 3
        // free rows, has only 1)
        Exception ex2 = assertThrows(StackInsertionException.class, () -> field.insertStack(3, s));
        assertTrue(ex2.getMessage().contains("target column is full"));

        // Dropping at 1 or 0 should be perfectly fine (path leftwards is clear)
        field.insertStack(1, s);
    }

    @Test
    public void placeStackToTheLeft_pathIsBlocked_throwsException() {
        GameField field = new GameField();
        // Occupy column 1 up to ROWS-1 (meaning it has 0 free row)
        for (int i = 0; i <= GameField.ROWS - 1; i++) {
            field.setBlock(1, i, Block.Y);
        }
        Stack s = Stack.fromString("BBB");

        // Target is col 0. Start is 2. Path passes through 1.
        Exception ex = assertThrows(StackInsertionException.class, () -> field.insertStack(0, s));
        assertTrue(ex.getMessage().contains("Cannot pass through column 1"));

        // Attempting to drop at 1 should fail because target column is full (needs 3
        // free rows, has only 1)
        Exception ex2 = assertThrows(StackInsertionException.class, () -> field.insertStack(1, s));
        assertTrue(ex2.getMessage().contains("target column is full"));

        // Dropping at 3, 4 or 5 should be perfectly fine (path rightwards is clear)
        field.insertStack(3, s);
        field.insertStack(4, s);
        field.insertStack(5, s);
    }

    @Test
    public void putAStack_twoLinesOverlap_resolvesComboInOneGoAndReturnsPoints() {
        // (5 + 3) = 12
        // 5 vertical and 3 horizontal overlap.
        GameField field = new GameField();
        // Col 1: 5 R's
        for (int i = 0; i < 5; i++) {
            field.setBlock(1, i, Block.R);
        }
        // At row 2, horizontal R's
        field.setBlock(0, 2, Block.R);
        field.setBlock(2, 2, Block.R);

        PlacementResult res = field.resolveCombos();
        // Vertical 5: 3*(5-2) = 9
        // Horizontal 3: 3*(3-2) = 3
        // sum = 12
        assertEquals(12, res.score());
    }

    // Source: https://tasvideos.org/UserFiles/Info/57035905288073668
    @Test
    public void resultPlacement_wesenManualSequence_assertsTotalScore() {
        GameField field = new GameField();

        // 1. Stack: PRR, Swaps: 2, Column: 2
        field.insertStack(2, Stack.fromString("PRR").swap(2));
        // 2. Stack: OYB, Swaps: 1, Column: 1
        field.insertStack(1, Stack.fromString("OYB").swap(1));
        // 3. Stack: PBP, Swaps: 2, Column: 3
        field.insertStack(3, Stack.fromString("PBP").swap(2));
        // 4. Stack: POY, Swaps: 2, Column: 0
        field.insertStack(0, Stack.fromString("POY").swap(2));
        // 5. Stack: RYB, Swaps: 0, Column: 2
        field.insertStack(2, Stack.fromString("RYB").swap(0));

        // 6. Stack: YPY, Swaps: 0, Column: 4, ComboScore: 30
        PlacementResult res6 = field.insertStack(4, Stack.fromString("YPY").swap(0));
        assertEquals(30, res6.score());

        // 7. Stack: YBG, Swaps: 2, Column: 4
        field.insertStack(4, Stack.fromString("YBG").swap(2));
        // 8. Stack: RGR, Swaps: 2, Column: 3
        field.insertStack(3, Stack.fromString("RGR").swap(2));
        // 9. Stack: OBO, Swaps: 0, Column: 2
        field.insertStack(2, Stack.fromString("OBO").swap(0));
        // 10. Stack: PRO, Swaps: 2, Column: 1
        field.insertStack(1, Stack.fromString("PRO").swap(2));
        // 11. Stack: RBG, Swaps: 0, Column: 3
        field.insertStack(3, Stack.fromString("RBG").swap(0));

        // 12. Stack: GOO, Swaps: 2, Column: 2, ComboScore: 24
        PlacementResult res12 = field.insertStack(2, Stack.fromString("GOO").swap(2));
        assertEquals(24, res12.score());

        // 13. Stack: OGP, Swaps: 0, Column: 2
        field.insertStack(2, Stack.fromString("OGP").swap(0));

        // 14. Stack: OBG, Swaps: 1, Column: 4, ComboScore: 30
        PlacementResult res14 = field.insertStack(4, Stack.fromString("OBG").swap(1));
        assertEquals(30, res14.score());
    }
}
