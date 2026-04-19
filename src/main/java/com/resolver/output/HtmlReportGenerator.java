package com.resolver.output;

import com.resolver.config.ConfigManager;
import com.resolver.solver.State;
import com.resolver.logic.GameField;
import com.resolver.logic.Point;
import com.resolver.logic.Block;

import java.io.PrintWriter;
import java.io.IOException;
import java.util.ArrayList;
import java.util.List;
import java.util.Properties;
import java.util.Set;
import java.util.HashSet;
import java.util.TreeMap;

public class HtmlReportGenerator {

    public static void generateReport(List<State> bestSolutions, String filepath, GameField initialField) {
        try (PrintWriter out = new PrintWriter(filepath)) {
            out.println("<html><head><title>Columns Solutions</title>"
                    + "<style>body{font-family:sans-serif;}"
                    + "table{border-collapse:collapse;}th,td{padding:5px;border:1px solid #ccc;}"
                    + "details{margin-bottom:4px;}summary{cursor:pointer;font-weight:bold;}"
                    + "</style>"
                    + "<script>function toggleAll(){var d=document.querySelectorAll('details.move');var expand=!d[0]||!d[0].open;d.forEach(function(el){el.open=expand;});}</script>"
                    + "</head><body>");
            out.println("<h1>Columns Best Solutions</h1>");

            printBestSolutionsTable(bestSolutions, out);
            out.println("<button onclick='toggleAll()'>Toggle All Steps</button>");

            printConfigSection(out);
            printSolutionsWithDetails(bestSolutions, out, initialField);

            out.println("</body></html>");
        } catch (IOException e) {
            e.printStackTrace();
        }
    }

    private static void printBestSolutionsTable(List<State> bestSolutions, PrintWriter out) {
        out.println("<table>");
        out.println("<tr><th>ID</th><th>Total Points</th><th>Total Jewels</th><th>Total Frames</th></tr>");
        for (int i = 0; i < bestSolutions.size(); i++) {
            State s = bestSolutions.get(i);
            out.printf("<tr><td>Solution %d</td><td>%d</td><td>%d</td><td>%d</td></tr>%n",
                    (i + 1), s.totalCollectedPoints, s.totalCollectedJewels, s.totalFrames);
        }
        out.println("</table>");
    }

    private static void printConfigSection(PrintWriter out) {
        String filename = ConfigManager.getConfigFileName();
        Properties props = ConfigManager.getProperties();

        out.println("<details>");
        out.printf("<summary>Config used: %s</summary>%n", filename);
        out.println("<pre>");
        new TreeMap<>(props).forEach((key, value) ->
                out.printf("%s=%s%n", key, value));
        out.println("</pre>");
        out.println("</details>");
    }

    private static void printSolutionsWithDetails(List<State> bestSolutions, PrintWriter out, GameField initialField) {
        for (int i = 0; i < bestSolutions.size(); i++) {
            State s = bestSolutions.get(i);
            out.printf("<h2>Solution %d</h2>%n", (i + 1));

            GameField replayField = initialField != null ? new GameField(initialField) : new GameField();
            int[] scoreState = new int[] { 0, 0 }; // [carry, total]

            int sequenceBegin = ConfigManager.getInt("app.inputs.stack.sequence.begin", 1);
            out.printf("<ol start=\"%d\">%n", sequenceBegin);
            for (State.Move m : s.moves) {
                generateMoveHtml(out, m, replayField, scoreState);
            }
            out.println("</ol>");
        }
    }

    private static void generateMoveHtml(PrintWriter out, State.Move m, GameField replayField, int[] scoreState) {
        out.println("<li>");

        int[] oldCounts = getOldBlockCounts(replayField);
        int targetCol = m.col();

        List<String> comboParts = new ArrayList<>();
        StringBuilder cascadeHtml = new StringBuilder();

        replayField.setRecorder((gridBeforeGravity, matchedLines, stepScore, comboDepth) -> {
            recordComboPart(comboParts, matchedLines, comboDepth);
            appendCascadeHeader(cascadeHtml, stepScore, comboDepth);
            renderGrid(cascadeHtml, gridBeforeGravity, targetCol, oldCounts, matchedLines);
            updateOldBlockCounts(oldCounts, matchedLines);
        });

        var swapped = m.originalStack().swap(m.swaps());
        var result = replayField.insertStack(m.col(), swapped);
        int comboScore = result.score();

        appendMoveHeader(out, m, comboParts, comboScore);

        cascadeHtml.append("<h4>Final board state:</h4>");
        renderGrid(cascadeHtml, getGridCopy(replayField), targetCol, oldCounts, null);

        int withdrawn = updateScoreState(scoreState, comboScore);

        out.println(cascadeHtml.toString());
        appendMoveFooter(out, comboScore, withdrawn, scoreState, result.frames(), m);
    }

    private static int[] getOldBlockCounts(GameField field) {
        int[] counts = new int[GameField.COLS];
        for (int c = 0; c < GameField.COLS; c++) {
            int r = 0;
            while (r < GameField.TOTAL_ROWS && field.getBlock(c, r) != Block.EMPTY) {
                r++;
            }
            counts[c] = r;
        }
        return counts;
    }

    private static void updateOldBlockCounts(int[] oldCounts, List<Set<Point>> matchedLines) {
        Set<Point> allCleared = new HashSet<>();
        for (Set<Point> line : matchedLines) {
            allCleared.addAll(line);
        }
        int[] clearedInStep = new int[GameField.COLS];
        for (Point p : allCleared) {
            if (p.row() < oldCounts[p.col()]) {
                clearedInStep[p.col()]++;
            }
        }
        for (int c = 0; c < GameField.COLS; c++) {
            oldCounts[c] -= clearedInStep[c];
        }
    }

    private static void recordComboPart(List<String> comboParts, List<Set<Point>> matchedLines, int comboDepth) {
        if (comboDepth == 0) {
            int starJewelCount = matchedLines.getFirst().size();
            comboParts.add("X" + starJewelCount);
        } else if (matchedLines.size() == 1) {
            comboParts.add(String.valueOf(matchedLines.getFirst().size()));
        } else if (matchedLines.size() > 1) {
            StringBuilder part = new StringBuilder("(");
            for (int k = 0; k < matchedLines.size(); k++) {
                part.append(matchedLines.get(k).size());
                if (k < matchedLines.size() - 1) {
                    part.append(" + ");
                }
            }
            part.append(")");
            comboParts.add(part.toString());
        }
    }

    private static void appendCascadeHeader(StringBuilder cascadeHtml, int stepScore, int comboDepth) {
        if (comboDepth == 0) {
            cascadeHtml.append("<h4>Star Mechanic (Score gained: ").append(stepScore).append(")</h4>");
        } else {
            cascadeHtml.append("<h4>Cascade Depth ").append(comboDepth)
                    .append(" (Score gained: ").append(stepScore).append(")</h4>");
        }
    }

    private static void renderGrid(StringBuilder html, Block[][] grid, int targetCol, int[] oldCounts,
            List<Set<Point>> matchedLines) {
        html.append("<pre>");
        for (int row = GameField.ROWS_VISIBLE_AREA - 1; row >= 0; row--) {
            for (int col = 0; col < GameField.COLS; col++) {
                boolean isMatched = false;
                if (matchedLines != null) {
                    for (Set<Point> line : matchedLines) {
                        if (line.contains(new Point(col, row))) {
                            isMatched = true;
                            break;
                        }
                    }
                }

                Block b = grid[col][row];
                String ch = b == Block.EMPTY ? "." : b.name();
                boolean isNew = (col == targetCol && row >= oldCounts[col]);

                String piece = isNew ? "<b>" + ch + "</b>" : ch;
                if (isMatched) {
                    html.append(" <b>[").append(piece).append("]</b> ");
                } else {
                    html.append("  ").append(piece).append("  ");
                }
            }
            html.append("\n");
        }
        html.append("</pre>");
    }

    private static void appendMoveHeader(PrintWriter out, State.Move m, List<String> comboParts, int comboScore) {
        String summary = String.format("Stack: %s, Swaps: %d, Column: %d",
                m.originalStack(), m.swaps(), m.col());
        if (!comboParts.isEmpty() && comboScore > 0) {
            summary += ", Combo: " + String.join(" + ", comboParts) + " = " + comboScore;
        }
        out.printf("<details class='move'><summary>%s</summary>%n", summary);
    }

    private static void appendMoveFooter(PrintWriter out, int comboScore, int withdrawn, int[] scoreState,
            int moveFrames, State.Move m) {
        out.printf(
                "<p>Combo points gained: %d. Subtracted points: %d. New total point state: %d. Time taken: %d frames. Level = %d. Jewels = %d</p>%n",
                comboScore, withdrawn, scoreState[1], moveFrames, m.level(), m.totalCollectedJewels());
        out.println("</details></li>");
    }

    private static int updateScoreState(int[] scoreState, int comboScore) {
        scoreState[0] += comboScore;
        int withdrawn = (scoreState[0] / 10) * 10;
        if (withdrawn > State.MAX_POINTS_TO_CARRY) {
            withdrawn = State.MAX_POINTS_TO_CARRY;
        }
        scoreState[0] -= withdrawn;
        scoreState[1] += withdrawn;
        return withdrawn;
    }

    private static Block[][] getGridCopy(GameField field) {
        Block[][] grid = new Block[GameField.COLS][GameField.TOTAL_ROWS];
        for (int c = 0; c < GameField.COLS; c++) {
            for (int r = 0; r < GameField.TOTAL_ROWS; r++) {
                grid[c][r] = field.getBlock(c, r);
            }
        }
        return grid;
    }
}
