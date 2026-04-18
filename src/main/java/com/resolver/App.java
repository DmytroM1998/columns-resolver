package com.resolver;

import java.io.File;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Comparator;
import java.util.List;
import java.util.Scanner;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

import com.resolver.config.ConfigManager;
import com.resolver.logic.GameField;
import com.resolver.logic.Stack;
import com.resolver.output.HtmlReportGenerator;
import com.resolver.solver.Solver;
import com.resolver.solver.State;
import com.resolver.utils.InitialFieldParser;
import com.resolver.utils.SequenceFileProcessor;

public class App {
    private static final String INPUT_DIR = "src/main/resources/inputs";
    // private static final String SUMMARY_FILE = "summary_report.txt";
    
    private static volatile boolean interrupted = false;
    private static volatile Solver currentSolver = null;
    // private static final SummaryReporter summaryReporter = new SummaryReporter();
    private static final Set<String> processedFiles = ConcurrentHashMap.newKeySet();
    private static final int sequenceEnd = ConfigManager.getInt("app.inputs.stack.sequence.end", 0);
    private static final int sequenceBegin = ConfigManager.getInt("app.inputs.stack.sequence.begin", 1);

    private static volatile boolean finished = false;

    public static void main(String[] args) {
        File inputFolder = new File(INPUT_DIR);
        File[] stackSequenceFiles = inputFolder.listFiles((dir, name) -> name.endsWith(".txt") && !name.startsWith("init_field-"));

        if (stackSequenceFiles == null || stackSequenceFiles.length == 0) {
            System.err.println("No input files found in " + INPUT_DIR);
            return;
        }

        Arrays.sort(stackSequenceFiles, Comparator.comparing(File::getName));
        System.out.println("Processing " + stackSequenceFiles.length + " files from " + INPUT_DIR);

        Runtime.getRuntime().addShutdownHook(new Thread(() -> {
            if (!finished) {
                interrupted = true;
                if (currentSolver != null) {
                    System.out.println(
                            "\nKeyboardInterrupt detected. Stopping calculation and releasing current results...");
                    currentSolver.interrupt();
                    // Small sleep to allow the main thread/solver to wrap up if it can
                    try {
                        Thread.sleep(300);
                    } catch (InterruptedException ignored) {
                    }
                }
                // Final summary generation in case main thread is terminated
                // summaryReporter.generateSummary(SUMMARY_FILE);
            }
        }));

        for (File file : stackSequenceFiles) {
            if (interrupted) {
                break;
            }
            processFile(file);
        }

        if (!interrupted) {
            finished = true;
            // summaryReporter.generateSummary(SUMMARY_FILE);
            System.out.println("All files processed.");
        }
    }


    private static void processFile(File file) {
        List<Stack> sequence = new ArrayList<>();
        try (Scanner scanner = new Scanner(file)) {
            while (scanner.hasNextLine()) {
                String line = scanner.nextLine().trim();
                if (!line.isEmpty()) {
                    sequence.add(Stack.fromString(line));
                }
            }
        } catch (Exception e) {
            System.err.println("Failed to read " + file.getName() + ": " + e.getMessage());
            return;
        }

        if (sequence.isEmpty()) {
            System.out.println("Empty sequence in " + file.getName() + ". Skipping.");
            return;
        }

        int startIndex = sequenceBegin > 0 ? (sequenceBegin - 1) : 0;
        int endIndex = (sequenceEnd > 0) ? sequenceEnd : sequence.size();

        if (startIndex >= sequence.size()) {
            System.out.printf("%s has fewer stacks than expected begin line (%d). Skipping... (found %d)%n",
                    file.getName(), sequenceBegin, sequence.size());
            return;
        }

        if (endIndex > sequence.size()) {
            System.out.printf("%s has fewer stacks than expected end line (%d). Skipping... (found %d)%n",
                    file.getName(), sequenceEnd, sequence.size());
            return;
        }

        if (startIndex >= endIndex) {
            System.out.printf("%s has begin line (%d) >= end line (%d). Skipping...%n", file.getName(), sequenceBegin, sequenceEnd);
            return;
        }

        sequence = new ArrayList<>(sequence.subList(startIndex, endIndex));

        System.out.printf("Starting from line %d - %s.%n",
                startIndex + 1, sequence.getFirst().toString());
        System.out.printf("Finishing at line %d - %s%n",
                endIndex, sequence.getLast().toString());

        System.out.printf("%n--- Processing %s (%d stacks) ---%n", file.getName(), sequence.size());

        File initFieldFile = new File(file.getParent(), "init_field-" + file.getName());
        InitialFieldParser.ParsedInitialState initialState = null;
        if (initFieldFile.exists()) {
            initialState = InitialFieldParser.parse(initFieldFile);
            if (initialState != null && initialState.field() != null) {
                System.out.println("Loaded initial field from: " + initFieldFile.getName());
            }
        }

        currentSolver = new Solver(sequence, initialState);

        long start = System.currentTimeMillis();
        currentSolver.solve();
        long end = System.currentTimeMillis();

        if (!currentSolver.isInterrupted()) {
            System.out.println("Solver finished naturally in " + (end - start) + "ms.");
        }

        handleOutput(file.getName(), currentSolver, initialState);
        currentSolver = null;
    }

    private synchronized static void handleOutput(String filename, Solver solver, InitialFieldParser.ParsedInitialState initialState) {
        if (processedFiles.contains(filename)) {
            return;
        }
        processedFiles.add(filename);

        var best = solver.getBestSolutions();
        if (best.isEmpty()) {
            System.out.println("No solutions found for " + filename);
            return;
        }

        State top = best.getFirst();
        int fileId = SequenceFileProcessor.getFileId(filename);
        String htmlFile = SequenceFileProcessor.formatHtmlFilename(top, fileId);

        GameField field = initialState != null ? initialState.field() : null;
        HtmlReportGenerator.generateReport(best, htmlFile, field);
        System.out.println("HTML report generated at: " + htmlFile);

        // summaryReporter.addResult(htmlFile, best);

        System.out.println(
                "Top Solution Status: " + top.totalCollectedPoints + " points, " + top.totalFrames + " frames.");
    }
}
