package com.resolver.output;

import com.resolver.solver.State;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardOpenOption;
import java.util.ArrayList;
import java.util.List;

public class SummaryReporter {
    private static final String SOLUTION_HEADER_FORMAT = "%s\n";
    private static final String TABLE_HEADER = "Solution - Points - Frames\n";
    private static final String ROW_FORMAT = "Solution %d - %d - %d\n";
    private static final int MAX_SOLUTIONS_PER_FILE = 10;

    private static class BatchResult {
        String htmlFilename;
        List<State> solutions;

        BatchResult(String htmlFilename, List<State> solutions) {
            this.htmlFilename = htmlFilename;
            this.solutions = solutions;
        }
    }

    private final List<BatchResult> batchResults = new ArrayList<>();

    public void addResult(String htmlFilename, List<State> solutions) {
        batchResults.add(new BatchResult(htmlFilename, new ArrayList<>(solutions)));
    }

    public void generateSummary(String summaryFilename) {
        StringBuilder sb = new StringBuilder();
        for (BatchResult res : batchResults) {
            sb.append(String.format(SOLUTION_HEADER_FORMAT, res.htmlFilename));
            sb.append(TABLE_HEADER);
            int limit = Math.min(MAX_SOLUTIONS_PER_FILE, res.solutions.size());
            for (int i = 0; i < limit; i++) {
                State s = res.solutions.get(i);
                sb.append(String.format(ROW_FORMAT,
                        i + 1, s.totalCollectedPoints, s.totalFrames));
            }
            sb.append("\n");
        }

        try {
            Files.writeString(Path.of(summaryFilename), sb.toString(),
                    StandardOpenOption.CREATE, StandardOpenOption.TRUNCATE_EXISTING);
            System.out.println("Summary report generated at: " + summaryFilename);
        } catch (IOException e) {
            System.err.println("Failed to write summary report: " + e.getMessage());
        }
    }
}
