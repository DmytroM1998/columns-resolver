package com.columns3.solver;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.PriorityQueue;
import java.util.Properties;
import java.util.Set;

import com.columns3.logic.Block;
import com.columns3.logic.GameField;
import com.columns3.logic.Stack;

public class Solver {
  // Default heuristic coefficients and limits
  private static double REWARD_COLLECTED_POINTS = 1000.0;
  private static double REWARD_CARRY_POINTS = 10.0;
  private static double REWARD_POTENTIAL_MATCHES = 50.0;
  private static int DANGER_ZONE_HEIGHT = 11;
  private static double PENALTY_DANGER_ZONE = 2000.0;
  private static double PENALTY_MAX_HEIGHT = 2.0;
  private static double PENALTY_TOTAL_HEIGHT = 1.0;
  private static double REWARD_MULTI_LINE_COMBO_BASE = 5000.0;
  private static int MULTI_LINE_COMBO_EXPONENT = 3;
  private static double PENALTY_TOTAL_FRAMES = 10.0;
  private static double PENALTY_SINGLE_DEPTH_MATCH = 200000.0;
  private static double PENALTY_SINGLE_DEPTH_MULTILINE_MATCH = 200000.0;
  private static int MAX_BEST_SOLUTIONS = 100;
  private static int FIRST_COMBO_AT_STEP_MANDATORY = 0;
  private static double REWARD_FIRST_COMBO_AT_STEP = 50000.0;

  private static final int MAX_SWAPS_EXCLUSIVE = 3;

  static {
    try (java.io.InputStream is = Solver.class.getResourceAsStream("/columns3_config.properties")) {
      if (is != null) {
        Properties props = new Properties();
        props.load(is);

        REWARD_COLLECTED_POINTS = Double.parseDouble(
            props.getProperty("solver.reward.collected.points", String.valueOf(REWARD_COLLECTED_POINTS)));
        REWARD_CARRY_POINTS = Double.parseDouble(
            props.getProperty("solver.reward.carry.points", String.valueOf(REWARD_CARRY_POINTS)));
        REWARD_POTENTIAL_MATCHES = Double.parseDouble(
            props.getProperty("solver.reward.potential.matches", String.valueOf(REWARD_POTENTIAL_MATCHES)));
        DANGER_ZONE_HEIGHT = Integer.parseInt(
            props.getProperty("solver.danger.zone.height", String.valueOf(DANGER_ZONE_HEIGHT)));
        PENALTY_DANGER_ZONE = Double.parseDouble(
            props.getProperty("solver.penalty.danger.zone", String.valueOf(PENALTY_DANGER_ZONE)));
        PENALTY_MAX_HEIGHT = Double.parseDouble(
            props.getProperty("solver.penalty.max.height", String.valueOf(PENALTY_MAX_HEIGHT)));
        PENALTY_TOTAL_HEIGHT = Double.parseDouble(
            props.getProperty("solver.penalty.total.height", String.valueOf(PENALTY_TOTAL_HEIGHT)));
        REWARD_MULTI_LINE_COMBO_BASE = Double.parseDouble(
            props.getProperty("solver.reward.multi.line.combo.base", String.valueOf(REWARD_MULTI_LINE_COMBO_BASE)));
        MULTI_LINE_COMBO_EXPONENT = Integer.parseInt(
            props.getProperty("solver.multi.line.combo.exponent", String.valueOf(MULTI_LINE_COMBO_EXPONENT)));
        PENALTY_TOTAL_FRAMES = Double.parseDouble(
            props.getProperty("solver.penalty.total.frames", String.valueOf(PENALTY_TOTAL_FRAMES)));
        PENALTY_SINGLE_DEPTH_MATCH = Double.parseDouble(
            props.getProperty("solver.penalty.single.depth.match", String.valueOf(PENALTY_SINGLE_DEPTH_MATCH)));
        PENALTY_SINGLE_DEPTH_MULTILINE_MATCH = Double.parseDouble(
            props.getProperty("solver.penalty.single.depth.multiline.match",
                String.valueOf(PENALTY_SINGLE_DEPTH_MULTILINE_MATCH)));
        MAX_BEST_SOLUTIONS = Integer.parseInt(
            props.getProperty("app.max.best.solutions", String.valueOf(MAX_BEST_SOLUTIONS)));
        FIRST_COMBO_AT_STEP_MANDATORY = Integer.parseInt(
            props.getProperty("app.inputs.first.combo.at.step.required",
                String.valueOf(FIRST_COMBO_AT_STEP_MANDATORY)));
        REWARD_FIRST_COMBO_AT_STEP = Double.parseDouble(
            props.getProperty("solver.reward.first.combo.at.step", String.valueOf(REWARD_FIRST_COMBO_AT_STEP)));
      }
    } catch (Exception e) {
      System.err.println("Failed to load the config file, using fallback defaults. Error: " + e.getMessage());
    }
  }

  private final List<Stack> sequence;
  private final int beamWidth;
  private volatile boolean interrupted = false;
  private final List<State> bestSolutions = new ArrayList<>();

  public Solver(List<Stack> sequence, int beamWidth) {
    this.sequence = sequence;
    this.beamWidth = beamWidth;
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
   * of {@code beamWidth} entries. This keeps peak memory proportional to
   * {@code beamWidth} rather than {@code beamWidth × children-per-parent}.
   * Updates the {@code bestSolutions} list with the top-scoring unique move
   * histories.
   */
  public void solve() {
    List<State> beam = new ArrayList<>();
    beam.add(new State(new GameField()));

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

  private void expandParent(State parent, Stack stack, PriorityQueue<ScoredState> topStates) {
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
    if (heap.size() < beamWidth) {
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
    double score = state.totalCollectedPoints * REWARD_COLLECTED_POINTS + state.carryPoints * REWARD_CARRY_POINTS;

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

    int potentialLines = calculateLinesOf2(state.field);
    score += potentialLines * REWARD_POTENTIAL_MATCHES;

    score += Math.pow(state.maxMultiLineComboStep, MULTI_LINE_COMBO_EXPONENT) * REWARD_MULTI_LINE_COMBO_BASE;

    // Moderate penalty for slow cascades, optimizing for fast in-game time
    score -= state.totalFrames * PENALTY_TOTAL_FRAMES;

    // Discourage single-depth matches
    score -= state.totalSingleDepthMatches * PENALTY_SINGLE_DEPTH_MATCH;
    score -= state.totalSingleDepthMultiLineMatches * PENALTY_SINGLE_DEPTH_MULTILINE_MATCH;

    if (FIRST_COMBO_AT_STEP_MANDATORY > 0 && state.firstComboStep <= FIRST_COMBO_AT_STEP_MANDATORY) {
      score = 0;
    }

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
        for (int y = 0; y < GameField.ROWS; y++) {
          Block color = f.getBlock(x, y);
          if (color == Block.EMPTY) {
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
    return col >= 0 && col < GameField.COLS && row >= 0 && row < GameField.ROWS;
  }

  private int getColHeight(GameField f, int c) {
    int h = GameField.ROWS - 1;
    while (h >= 0 && f.getBlock(c, h) == Block.EMPTY) {
      h--;
    }
    return h + 1;
  }

}
