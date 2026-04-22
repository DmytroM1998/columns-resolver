package com.resolver.solver;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.PriorityQueue;
import java.util.Set;

import com.resolver.config.ConfigManager;
import com.resolver.logic.Block;
import com.resolver.logic.GameField;
import com.resolver.logic.Stack;
import com.resolver.utils.InitialFieldParser;

public class Solver {
  private static final int MAX_SWAPS_EXCLUSIVE = 3;
  private static final int BEAM_WIDTH = ConfigManager.getInt("solver.beam.width", 100000);

  // Phase switching: 0 = disabled (single-phase), >0 = switch heuristic after this many moves
  private static final int PHASE_SWITCH_AT_STEP = ConfigManager.getInt("solver.phase.switch.at.step", 0);

  // Phase 1 (field clearing) heuristic coefficients
  private static final double P1_REWARD_COLLECTED_JEWELS = ConfigManager
      .getDouble("solver.phase1.reward.collected.jewels", 100.0);
  private static final double P1_PENALTY_TOTAL_HEIGHT = ConfigManager
      .getDouble("solver.phase1.penalty.total.height", 10.0);
  private static final double P1_PENALTY_MAX_HEIGHT = ConfigManager
      .getDouble("solver.phase1.penalty.max.height", 5.0);
  private static final int P1_DANGER_ZONE_HEIGHT = ConfigManager
      .getInt("solver.phase1.danger.zone.height", 11);
  private static final double P1_PENALTY_DANGER_ZONE = ConfigManager
      .getDouble("solver.phase1.penalty.danger.zone", 2000.0);
  private static final double P1_PENALTY_TOTAL_FRAMES = ConfigManager
      .getDouble("solver.phase1.penalty.total.frames", 10.0);

  // Phase 2 / single-phase heuristic coefficients
  private static final double REWARD_COLLECTED_POINTS = ConfigManager.getDouble("solver.reward.collected.points",
      1000.0);
  private static final double REWARD_COLLECTED_JEWELS = ConfigManager.getDouble("solver.reward.collected.jewels", 50.0);
  private static final double REWARD_XXX_GROUND_PLACEMENT = ConfigManager
      .getDouble("solver.reward.xxx.ground.placement", 0.0);
  private static final double REWARD_CARRY_POINTS = ConfigManager.getDouble("solver.reward.carry.points", 10.0);
  private static final double PENALTY_COLUMN0_NOT_XXX = ConfigManager.getDouble("solver.penalty.column0.not.empty",
      0.0);
  private static final double REWARD_POTENTIAL_MATCHES = ConfigManager.getDouble("solver.reward.potential.matches",
      50.0);
  private static final int DANGER_ZONE_HEIGHT = ConfigManager.getInt("solver.danger.zone.height", 11);
  private static final double PENALTY_DANGER_ZONE = ConfigManager.getDouble("solver.penalty.danger.zone", 2000.0);
  private static final double PENALTY_MAX_HEIGHT = ConfigManager.getDouble("solver.penalty.max.height", 2.0);
  private static final double PENALTY_TOTAL_HEIGHT = ConfigManager.getDouble("solver.penalty.total.height", 1.0);
  private static final double REWARD_MULTI_LINE_COMBO_BASE = ConfigManager
      .getDouble("solver.reward.multi.line.combo.base", 5000.0);
  private static final double REWARD_LONGEST_COMBO = ConfigManager.getDouble("solver.reward.longest.combo", 0.0);
  private static final int LONGEST_COMBO_EXPONENT = ConfigManager.getInt("solver.longest.combo.exponent", 1);
  private static final int MULTI_LINE_COMBO_EXPONENT = ConfigManager.getInt("solver.multi.line.combo.exponent", 3);
  private static final double PENALTY_TOTAL_FRAMES = ConfigManager.getDouble("solver.penalty.total.frames", 10.0);
  private static final double PENALTY_SINGLE_DEPTH_MATCH = ConfigManager.getDouble("solver.penalty.single.depth.match",
      200000.0);
  private static final double PENALTY_SINGLE_DEPTH_MULTILINE_MATCH = ConfigManager
      .getDouble("solver.penalty.single.depth.multiline.match", 200000.0);
  private static final double PENALTY_COMBO_EVENT = ConfigManager.getDouble("solver.penalty.combo.event", 0.0);
  private static final int MAX_BEST_SOLUTIONS = ConfigManager.getInt("app.max.best.solutions", 100);
  private static final int FIRST_COMBO_AT_STEP_MANDATORY = ConfigManager
      .getInt("app.inputs.first.combo.at.step.required", 0);
  private static final int MANDATORY_COMBO_STEPS_MINIMUM = ConfigManager
      .getInt("solver.mandatory.combo.steps.minimum", 0);

  private final List<Stack> sequence;
  private final InitialFieldParser.ParsedInitialState initialState;
  private volatile boolean interrupted = false;
  private final List<State> bestSolutions = new ArrayList<>();

  public Solver(List<Stack> sequence, InitialFieldParser.ParsedInitialState initialState) {
    this.sequence = sequence;
    this.initialState = initialState;
  }

  public void interrupt() {
    this.interrupted = true;
  }

  public boolean isInterrupted() {
    return interrupted;
  }

  public List<State> getBestSolutions() {
    return bestSolutions;
  }

  /**
   * Executes the Beam Search algorithm to find the optimal sequence of moves.
   * Uses a bounded min-heap to limit memory usage: instead of materializing all
   * child states, each child competes for a slot in a fixed-size priority queue
   * of {@code BEAM_WIDTH} entries. This keeps peak memory proportional to
   * {@code BEAM_WIDTH} rather than {@code BEAM_WIDTH × children-per-parent}.
   * Updates the {@code bestSolutions} list with the top-scoring unique move
   * histories.
   */
  public void solve() {
    List<State> beam = new ArrayList<>();
    if (initialState != null && initialState.field() != null) {
      beam.add(new State(initialState.field(), initialState.initialLevel(), initialState.initialJewels()));
    } else {
      beam.add(new State(new GameField()));
    }

    for (Stack stack : sequence) {
      if (interrupted || beam.isEmpty()) {
        break;
      }

      beam = expandBeam(beam, stack);

      if (beam.isEmpty()) {
        break;
      }

      updateBestSolutions(beam);
    }
  }

  private record ScoredState(State state, double score) {
  }

  private List<State> expandBeam(List<State> beam, Stack stack) {
    PriorityQueue<ScoredState> topStates = new PriorityQueue<>(
        Comparator.comparingDouble(ScoredState::score));

    for (State parent : beam) {
      if (interrupted) {
        break;
      }
      expandParent(parent, stack, topStates);
    }

    return extractStates(topStates);
  }

  private static final Stack STAR_STACK = Stack.fromString("XXX");

  private void expandParent(State parent, Stack stack, PriorityQueue<ScoredState> topStates) {
    if (parent.pendingStarStackIn == 0) {
      stack = STAR_STACK;
    }

    for (int col = 0; col < GameField.COLS; col++) {
      for (int swap = 0; swap < MAX_SWAPS_EXCLUSIVE; swap++) {
        State child = parent.applyMove(stack, swap, col);
        if (child != null) {
          offerToHeap(topStates, new ScoredState(child, heuristic(child)));
        }
      }
    }
  }

  private void offerToHeap(PriorityQueue<ScoredState> heap, ScoredState scored) {
    if (heap.size() < BEAM_WIDTH) {
      heap.offer(scored);
    } else if (scored.score() > heap.peek().score()) {
      heap.poll();
      heap.offer(scored);
    }
  }

  private List<State> extractStates(PriorityQueue<ScoredState> heap) {
    List<State> result = new ArrayList<>(heap.size());
    for (ScoredState s : heap) {
      result.add(s.state());
    }
    return result;
  }

  private void updateBestSolutions(List<State> beam) {
    List<State> candidates = new ArrayList<>(beam);
    candidates.sort(State::compareTo);

    Set<String> seen = new HashSet<>();
    bestSolutions.clear();
    for (State s : candidates) {
      String key = getHistoryKey(s);
      if (seen.add(key)) {
        bestSolutions.add(s);
        if (bestSolutions.size() == MAX_BEST_SOLUTIONS) {
          break;
        }
      }
    }
  }

  private String getHistoryKey(State state) {
    StringBuilder sb = new StringBuilder();
    for (State.Move m : state.moves) {
      sb.append(m.col()).append("-").append(m.swaps()).append(";");
    }
    return sb.toString();
  }

  private double heuristic(State state) {
    if (isInPhase1(state)) {
      return heuristicPhase1(state);
    }
    return heuristicPhase2(state);
  }

  private boolean isInPhase1(State state) {
    return PHASE_SWITCH_AT_STEP > 0 && state.moves.size() < PHASE_SWITCH_AT_STEP;
  }

  /**
   * Phase 1 heuristic: clear the messy initial field.
   * Rewards jewel collection and penalizes height to empty the board,
   * preparing a clean canvas for Phase 2 combo building.
   */
  private double heuristicPhase1(State state) {
    double score = 0;
    score += state.totalCollectedJewels * P1_REWARD_COLLECTED_JEWELS;

    int maxHeight = 0;
    int totalHeight = 0;
    for (int c = 0; c < GameField.COLS; c++) {
      int h = getColHeight(state.field, c);
      maxHeight = Math.max(maxHeight, h);
      totalHeight += h;
    }
    if (maxHeight > P1_DANGER_ZONE_HEIGHT) {
      score -= (maxHeight - P1_DANGER_ZONE_HEIGHT) * P1_PENALTY_DANGER_ZONE;
    }
    score -= maxHeight * P1_PENALTY_MAX_HEIGHT;
    score -= totalHeight * P1_PENALTY_TOTAL_HEIGHT;
    score -= state.totalFrames * P1_PENALTY_TOTAL_FRAMES;

    return score;
  }

  /**
   * Phase 2 heuristic: build one massive combo chain on the cleaned field.
   * Combo events and maxComboSteps from Phase 1 are excluded — only
   * Phase 2 activity is scored.
   */
  private double heuristicPhase2(State state) {
    double score = state.totalCollectedPoints * REWARD_COLLECTED_POINTS + state.carryPoints * REWARD_CARRY_POINTS;
    score += state.totalCollectedJewels * REWARD_COLLECTED_JEWELS;
    score += state.xxxGroundPlacements * REWARD_XXX_GROUND_PLACEMENT;
    score -= state.totalColumn0NotXxxPlacements * PENALTY_COLUMN0_NOT_XXX;

    score = calculateHeightAndApplyHeightPenalties(state, score);

    int potentialLines = calculateLinesOf2(state.field);
    score += potentialLines * REWARD_POTENTIAL_MATCHES;

    int phase2MaxComboSteps = getMaxComboStepsAfterStep(state, PHASE_SWITCH_AT_STEP);
    score += Math.pow(state.maxMultiLineComboStep, MULTI_LINE_COMBO_EXPONENT) * REWARD_MULTI_LINE_COMBO_BASE;
    score += Math.pow(phase2MaxComboSteps, LONGEST_COMBO_EXPONENT) * REWARD_LONGEST_COMBO;

    // Moderate penalty for slow cascades, optimizing for fast in-game time
    score -= state.totalFrames * PENALTY_TOTAL_FRAMES;

    // Discourage single-depth matches
    score -= state.totalSingleDepthMatches * PENALTY_SINGLE_DEPTH_MATCH;
    score -= state.totalSingleDepthMultiLineMatches * PENALTY_SINGLE_DEPTH_MULTILINE_MATCH;

    // Penalize only combo events that happened during Phase 2
    int phase2ComboEvents = countComboEventsAfterStep(state, PHASE_SWITCH_AT_STEP);
    score -= phase2ComboEvents * PENALTY_COMBO_EVENT;

    if (FIRST_COMBO_AT_STEP_MANDATORY > 0 && state.firstComboStep <= FIRST_COMBO_AT_STEP_MANDATORY) {
      score = 0;
    }

    if (MANDATORY_COMBO_STEPS_MINIMUM > 0 && state.maxComboSteps < MANDATORY_COMBO_STEPS_MINIMUM) {
      score = 0;
    }

    return score;
  }

  /**
   * Counts combo events (moves with score > 0) that occurred at or after
   * the given step index. Used to exclude Phase 1 clearing combos from
   * Phase 2 penalty calculations.
   */
  private int countComboEventsAfterStep(State state, int fromStep) {
    int count = 0;
    for (int i = fromStep; i < state.moves.size(); i++) {
      if (state.moves.get(i).comboScore() > 0) {
        count++;
      }
    }
    return count;
  }

  /**
   * Finds the maximum combo step count among moves that occurred at or after
   * the given step index. Used to evaluate only Phase 2 combo lengths.
   */
  private int getMaxComboStepsAfterStep(State state, int fromStep) {
    int max = 0;
    for (int i = fromStep; i < state.moves.size(); i++) {
      max = Math.max(max, state.moves.get(i).comboSteps());
    }
    return max;
  }

  private double calculateHeightAndApplyHeightPenalties(State state, double score) {
    int maxHeight = 0;
    int totalHeight = 0;
    for (int c = 0; c < GameField.COLS; c++) {
      int h = getColHeight(state.field, c);
      maxHeight = Math.max(maxHeight, h);
      totalHeight += h;
    }
    if (maxHeight > DANGER_ZONE_HEIGHT) {
      score -= (maxHeight - DANGER_ZONE_HEIGHT) * PENALTY_DANGER_ZONE;
    }
    score -= maxHeight * PENALTY_MAX_HEIGHT;
    score -= totalHeight * PENALTY_TOTAL_HEIGHT;
    return score;
  }

  /**
   * Scans the game field to identify and count potential match sequences of size
   * 2.
   * A potential match is defined as two adjoining blocks of the same color
   * (horizontally,
   * vertically, or diagonally) that have an empty adjacent cell on either end.
   * This count is utilized by the heuristic scoring function to reward states
   * that build strong combination potentials prior to an actual line break taking
   * place.
   *
   * @param f The GameField object to be evaluated.
   * @return The total number of viable two-block lines with surrounding empty
   *         spaces.
   */
  private int calculateLinesOf2(GameField f) {
    int count = 0;
    int[][] dirs = { { 1, 0 }, { 0, 1 }, { 1, 1 }, { 1, -1 } };
    for (int[] dir : dirs) {
      int dx = dir[0];
      int dy = dir[1];
      for (int x = 0; x < GameField.COLS; x++) {
        for (int y = 0; y < GameField.ROWS_VISIBLE_AREA; y++) {
          Block color = f.getBlock(x, y);
          if (color == Block.EMPTY || color == Block.X) {
            continue;
          }

          int nx = x + dx;
          int ny = y + dy;
          if (!isWithinGameField(nx, ny) || f.getBlock(nx, ny) != color) {
            continue;
          }

          int beforeX = x - dx;
          int beforeY = y - dy;
          boolean openBefore = isWithinGameField(beforeX, beforeY)
              && f.getBlock(beforeX, beforeY) == Block.EMPTY;

          int afterX = nx + dx;
          int afterY = ny + dy;
          boolean openAfter = isWithinGameField(afterX, afterY) && f.getBlock(afterX, afterY) == Block.EMPTY;

          if (openBefore)
            count++;
          if (openAfter)
            count++;
        }
      }
    }
    return count;
  }

  private boolean isWithinGameField(int col, int row) {
    return col >= 0 && col < GameField.COLS && row >= 0 && row < GameField.ROWS_VISIBLE_AREA;
  }

  private int getColHeight(GameField f, int c) {
    int h = GameField.ROWS_VISIBLE_AREA - 1;
    while (h >= 0 && f.getBlock(c, h) == Block.EMPTY) {
      h--;
    }
    return h + 1;
  }

}
