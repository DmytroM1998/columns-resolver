package com.resolver.logic;

import com.resolver.solver.State;
import org.junit.jupiter.api.Test;

import com.resolver.exception.StackInsertionException;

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
  public void swap_returnsSwappedStacks() {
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

  // Uncomment if columns3_config.properties is used in ConfigManager
//  @Test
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
    // Sum=22. Total=32 -> capped at 30 (if columns 3 rule is applied: State.MAX_POINTS_TO_CARRY = 30).
    assertEquals(State.MAX_POINTS_TO_CARRY, res.score());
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
    for (int i = 0; i < GameField.ROWS_VISIBLE_AREA; i++) {
      field.setBlock(GameField.STACK_STARTING_COL_POS, i, Block.R);
    }
    Stack s = Stack.fromString("BBB");

    Exception ex = assertThrows(StackInsertionException.class, () -> field.insertStack(0, s));
    assertTrue(ex.getMessage().contains("Column " + GameField.STACK_STARTING_COL_POS + " is fully occupied"));
  }
  
  @Test
  public void placeStackToTheRight_pathIsBlocked_throwsException() {
    GameField field = new GameField();
    int startingColumnPos = GameField.STACK_STARTING_COL_POS; //assumed to be 2 or 3
    // Occupy column "sCP + 1" up to ROWS-1 (meaning it has no free row)
    for (int i = 0; i <= GameField.ROWS_VISIBLE_AREA - 1; i++) {
      field.setBlock(startingColumnPos + 1, i, Block.Y);
    }
    Stack s = Stack.fromString("BBB");

    // Target is col "sCP + 2". Start is sCP. Path passes through "sCP + 1".
    Exception ex = assertThrows(StackInsertionException.class, () -> field.insertStack(startingColumnPos + 2, s));
    assertTrue(ex.getMessage().contains("Cannot pass through column " + (startingColumnPos + 1)));

    // Attempting to drop at "sCP + 1" should fail because target column is full (needs 3
    // free rows, has only 1)
    Exception ex2 = assertThrows(StackInsertionException.class, () -> field.insertStack(startingColumnPos + 1, s));
    assertTrue(ex2.getMessage().contains("target column is full"));

    // Dropping at 1 or 0 should be perfectly fine (path leftwards is clear)
    field.insertStack(startingColumnPos - 1, s);
  }

  @Test
  public void placeStackToTheLeft_pathIsBlocked_throwsException() {
    GameField field = new GameField();
    // Occupy the column to the left up to ROWS-1 (meaning it has 0 free row)
    for (int i = 0; i <= GameField.ROWS_VISIBLE_AREA - 1; i++) {
      field.setBlock(GameField.STACK_STARTING_COL_POS - 1, i, Block.Y);
    }
    Stack s = Stack.fromString("BBB");

    // Target is col x-2. Start is x. Path passes through x-1.
    Exception ex = assertThrows(StackInsertionException.class, 
        () -> field.insertStack(GameField.STACK_STARTING_COL_POS - 2, s));
    assertTrue(ex.getMessage().contains("Cannot pass through column "));

    // Attempting to drop at x-1 should fail because target column is full (needs more
    // free rows)
    Exception ex2 = assertThrows(StackInsertionException.class, 
        () -> field.insertStack(GameField.STACK_STARTING_COL_POS - 1, s));
    assertTrue(ex2.getMessage().contains("target column is full"));

    // Dropping at x, x+1 or x+2 should be perfectly fine (path rightwards is clear)
    field.insertStack(GameField.STACK_STARTING_COL_POS, s);
    field.insertStack(GameField.STACK_STARTING_COL_POS + 1, s);
    field.insertStack(GameField.STACK_STARTING_COL_POS + 2, s);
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
  // Uncomment if columns3_config.properties is used.
//  @Test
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
    assertEquals(State.MAX_POINTS_TO_CARRY, res6.score());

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
    assertEquals(State.MAX_POINTS_TO_CARRY, res14.score());
  }

  /**
   * Col 2 has 12 blocks (rows 0–11). Rows 8–9 = Y, Rows 10–11 = R.
   * Stack RYB: R at row 12 (visible), Y at 13 (invisible), B at 14 (invisible).
   * 1st combo: R vertical at rows 10–12. Clears 3.
   * Gravity pulls Y (row 13→10), B (row 14→11). Now Y at rows 8, 9, 10 → 2nd
   * combo.
   * After 2nd combo: B falls to row 8. 9 blocks total, all visible → valid
   * insertion.
   */
  @Test
  public void insertStack_overflowWithVerticalComboAndCascade_isValid() {
    GameField field = new GameField();
    fillColumnWithAlternatingBlocks(field, 2, 0, 7);
    field.setBlock(2, 8, Block.Y);
    field.setBlock(2, 9, Block.Y);
    field.setBlock(2, 10, Block.R);
    field.setBlock(2, 11, Block.R);

    PlacementResult result = field.insertStack(2, Stack.fromString("RYB"));

    assertTrue(result.score() > 0, "Should have scored from the combo cascade");
    assertTrue(result.comboSteps() >= 2, "Should have at least 2 cascade steps");
    assertEquals(Block.EMPTY, field.getBlock(2, GameField.ROWS_VISIBLE_AREA - 1),
        "Top visible row should be empty after cascade");
  }

  // Invisible area doesn't participate in combos.
  // Blocks must first fall down to the visible area
  @Test
  public void insertStack_overflowWithVerticalCombo_5BlocksMatchBut3BlocksCleared() {
    GameField field = new GameField();
    fillColumnWithAlternatingBlocks(field, GameField.STACK_STARTING_COL_POS - 1, 0, 7);
    field.setBlock(GameField.STACK_STARTING_COL_POS - 1, 8, Block.Y);
    field.setBlock(GameField.STACK_STARTING_COL_POS - 1, 9, Block.Y);
    field.setBlock(GameField.STACK_STARTING_COL_POS - 1, 10, Block.R);
    field.setBlock(GameField.STACK_STARTING_COL_POS - 1, 11, Block.R);

    PlacementResult result = field.insertStack(GameField.STACK_STARTING_COL_POS - 1, Stack.fromString("RRR"));

    assertEquals(3, result.clearedJewels(), "Should have cleared 3 jewels, not 5");
    assertEquals(Block.EMPTY, field.getBlock(GameField.STACK_STARTING_COL_POS - 1, GameField.ROWS_VISIBLE_AREA - 1),
        "Top visible row should be empty after cascade");
  }

  /**
   * Col 2 has 12 blocks (rows 0–11). Row 11 = B.
   * Stack GPO: G at row 12 (visible), P at 13, O at 14.
   * G doesn't match B at row 11 → no combo fires.
   * Blocks remain at rows 13–14 → invalid insertion (throws exception).
   */
  @Test
  public void insertStack_overflowWithNoMatch_isInvalid() {
    GameField field = new GameField();
    fillColumnWithAlternatingBlocks(field, 2, 0, 10);
    field.setBlock(2, 11, Block.B);

    assertThrows(StackInsertionException.class,
        () -> field.insertStack(2, Stack.fromString("GPO")),
        "Should throw because blocks remain in invisible rows");
  }

  /**
   * Cols 0, 1, 2 filled with 12, 13, 12 blocks respectively.
   * A diagonal of R's at (col 0, row 11), (col 1, row 12), (col 2, row 13)
   * would form a match — but row 13 is invisible and must not participate.
   * Only 2 visible R's on the diagonal → no match. Blocks remain in invisible
   * rows → invalid insertion.
   */
  @Test
  public void insertStack_diagonalMatchInInvisibleArea_isInvalid() {
    GameField field = new GameField();
    // Col 0: 12 blocks, top block (row 11) = R
    fillColumnWithAlternatingBlocks(field, 0, 0, 10);
    field.setBlock(0, 11, Block.R);

    // Col 1: 13 blocks (rows 0–12), top block (row 12) = R
    fillColumnWithAlternatingBlocks(field, 1, 0, 11);
    field.setBlock(1, 12, Block.R);

    // Col 2: 12 blocks, row 11 != R to avoid accidental vertical match
    fillColumnWithAlternatingBlocks(field, 2, 0, 10);
    field.setBlock(2, 11, Block.P);

    // Stack: mid = R goes to row 13 (invisible), completing the diagonal
    // Bot = G at row 12 (doesn't match P at 11), Top = Y at row 14
    assertThrows(StackInsertionException.class,
        () -> field.insertStack(2, Stack.fromString("GRY")),
        "Diagonal match must not count when one block is in the invisible area");
  }

  private void fillColumnWithAlternatingBlocks(GameField field, int col, int fromRow, int toRow) {
    for (int row = fromRow; row <= toRow; row++) {
      int ordinal = (row + col * 2) % 6; // 6 non-empty blocks (R, O, Y, G, B, P)
      field.setBlock(col, row, Block.values()[ordinal]);
    }
  }

  // ── Star stack tests ──────────────────────────────────────────────────

  @Test
  public void starStack_emptyColumn_returnsBottomBonus() {
    GameField field = new GameField();
    PlacementResult res = field.insertStack(0, Stack.fromString("XXX"));

    assertEquals(10000, res.score(), "Should award 10000 bottom-touch bonus");
    assertEquals(Block.EMPTY, field.getBlock(0, 0), "X blocks should be removed");
    assertEquals(Block.EMPTY, field.getBlock(0, 1));
    assertEquals(Block.EMPTY, field.getBlock(0, 2));
  }

  @Test
  public void starStack_touchesJewel_clearsColorAndScores() {
    GameField field = new GameField();
    // Place some R jewels across the field
    field.setBlock(0, 0, Block.R);
    field.setBlock(1, 0, Block.R);
    field.setBlock(2, 0, Block.R);
    field.setBlock(3, 0, Block.B);
    field.setBlock(4, 0, Block.R);
    // Col 5 empty — star stack goes here touching nothing below,
    // so place star on col 0 which has R at row 0

    PlacementResult res = field.insertStack(0, Stack.fromString("XXX"));

    // Star touches R below → clears all 4 R jewels (cols 0,1,2,4) → 4 * 30 = 120
    assertEquals(120, res.score(), "Should score 30 per cleared R jewel");
    // X blocks removed
    assertEquals(Block.EMPTY, field.getBlock(0, 0), "X and R should be removed from col 0");
    // R jewels in other cols cleared
    assertEquals(Block.EMPTY, field.getBlock(1, 0), "R in col 1 should be cleared");
    assertEquals(Block.EMPTY, field.getBlock(2, 0), "R in col 2 should be cleared");
    assertEquals(Block.EMPTY, field.getBlock(4, 0), "R in col 4 should be cleared");
    // B stays
    assertEquals(Block.B, field.getBlock(3, 0), "B should remain");
  }

  @Test
  public void starStack_xBlocksExcludedFromLineMatching() {
    GameField field = new GameField();
    // Place XXX on an empty column — bottom touch clears them, score = 10000
    // Then place another stack — no combo expected from X
    field.setBlock(0, 0, Block.G);

    PlacementResult res = field.insertStack(0, Stack.fromString("XXX"));

    // Star touches G → clears all G on field → 1 jewel * 30 = 30
    // XXX should NOT be matched as a line of 3 via the regular combo system
    assertEquals(30, res.score(), "Only star mechanic score, no line-match score");
    assertEquals(0, res.comboSteps(), "No combo steps from line matching");
  }

  /**
   * Col 0 has 12 blocks (rows 0–11). Star stack placed at col 0:
   * X at row 12 (visible), X at row 13 (invisible), X at row 14 (invisible).
   * Bottom X at row 12 touches the jewel at row 11.
   * Star mechanic clears that color + visible X (row 12).
   * Gravity pulls X from rows 13–14 into visible area.
   * These fallen X blocks remain inert during the combo chain.
   */
  @Test
  public void starStack_withOverflow_xBlocksFallAndRemainInert() {
    GameField field = new GameField();
    int targetCol = GameField.STACK_STARTING_COL_POS > 0 ? GameField.STACK_STARTING_COL_POS - 1 : 1;
    
    // Fill target column rows 0–10 with alternating blocks
    fillColumnWithAlternatingBlocks(field, targetCol, 0, 10);
    // Row 11: put R (the color that star will target)
    field.setBlock(targetCol, 11, Block.R);
    
    // Scatter some R jewels on the field so star clearing is meaningful
    int otherCol1 = (targetCol + 1) % GameField.COLS;
    int otherCol2 = (targetCol + 2) % GameField.COLS;
    field.setBlock(otherCol1, 0, Block.R);
    field.setBlock(otherCol2, 0, Block.R);
    
    PlacementResult res = field.insertStack(targetCol, Stack.fromString("XXX"));
    
    // Star at row 12 touches R at row 11 → clears all R's
    // R at (targetCol,11), (otherCol1,0), (otherCol2,0) = 3 R jewels cleared → 90 star points
    // After gravity, 2 X blocks fall from invisible rows 13,14 into visible area
    // They should remain on the field as inert blocks (no further star trigger)
    assertTrue(res.score() >= 90, "At least 90 star points from 3 R jewels");
    
    // Verify X blocks are somewhere in visible area (fell from invisible)
    boolean foundX = false;
    for (int r = 0; r < GameField.ROWS_VISIBLE_AREA; r++) {
      if (field.getBlock(targetCol, r) == Block.X) {
        foundX = true;
        break;
      }
    }
    assertTrue(foundX, "X blocks from invisible rows should have fallen into visible area");
  }

  /**
   * Deferred star mechanic: X blocks left on the field from a previous star stack
   * (overflow scenario) activate when the next regular stack is placed.
   * The X blocks touching jewels clear those colors, then regular combo resolution
   * proceeds.
   */
  @Test
  public void starStack_deferredXBlocks_activateOnNextStack() {
    GameField field = new GameField();
    // Manually place X blocks on the field (simulating leftovers from overflow)
    field.setBlock(0, 0, Block.B);
    field.setBlock(0, 1, Block.X);
    // Place B jewels elsewhere that should be cleared by the deferred mechanic
    field.setBlock(1, 0, Block.B);
    field.setBlock(2, 0, Block.B);

    // Place a regular (non-star) stack on col 3
    PlacementResult res = field.insertStack(3, Stack.fromString("RGP"));

    // Deferred X at (0,1) touches B at (0,0) → clears all B (3 jewels) = 90 star points
    // X block removed. Regular stack RGP placed on col 3 — no combo from it.
    assertEquals(90, res.score(), "Deferred X should clear B jewels: 3 * 30 = 90");
    // X block should be gone
    assertEquals(Block.EMPTY, field.getBlock(0, 1), "X block should be removed");
    assertEquals(Block.EMPTY, field.getBlock(0, 0), "B below X should be cleared");
  }
}
