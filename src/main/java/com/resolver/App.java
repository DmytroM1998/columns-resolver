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
import com.resolver.exception.SequenceFileProcessionException;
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
        initShutdownHookToCloseAppOnRequest();

        File[] stackSequenceFiles = readFilesInInputDir();
        System.out.printf("Processing %d files from %s %n", stackSequenceFiles.length, INPUT_DIR);
        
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

    private static void initShutdownHookToCloseAppOnRequest() {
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
    }

    private static File[] readFilesInInputDir() {
        File inputFolder = new File(INPUT_DIR);
        File[] stackSequenceFiles = inputFolder.listFiles(
            (dir, name) -> name.endsWith(".txt") && !name.startsWith("init_field-"));

        if (stackSequenceFiles == null || stackSequenceFiles.length == 0) {
            throw new RuntimeException("No input files found in " + INPUT_DIR);
        }
        
        Arrays.sort(stackSequenceFiles, Comparator.comparing(File::getName));
        return stackSequenceFiles;
    }


    private static void processFile(File sequenceFile) {
        List<Stack> sequence; 
        try {
            sequence = readSequence(sequenceFile);
        } catch (SequenceFileProcessionException e) {
            return;
        }
        
        int startIndex = sequenceBegin > 0 ? (sequenceBegin - 1) : 0;
        int endIndex = (sequenceEnd > 0) ? sequenceEnd : sequence.size();

        try {
            validateSequence(sequenceFile, sequence, startIndex, endIndex);
        } catch (SequenceFileProcessionException e) {
            System.out.println(e.getMessage());
            return;
        }

        sequence = new ArrayList<>(sequence.subList(startIndex, endIndex));
        printSequenceProcessingInfo(sequenceFile, startIndex, sequence, endIndex);
        
        InitialFieldParser.ParsedInitialState initialState = processInitFieldFileIfPresent(sequenceFile);
        currentSolver = new Solver(sequence, initialState);

        long start = System.currentTimeMillis();
        currentSolver.solve();
        long end = System.currentTimeMillis();

        if (!currentSolver.isInterrupted()) {
            System.out.println("Solver finished naturally in " + (end - start) + " ms.");
        }

        handleOutput(sequenceFile.getName(), currentSolver, initialState);
        currentSolver = null;
    }

    private static List<Stack> readSequence(File sequenceFile) throws SequenceFileProcessionException {
        List<Stack> sequence = new ArrayList<>();
        try (Scanner scanner = new Scanner(sequenceFile)) {
            while (scanner.hasNextLine()) {
                String line = scanner.nextLine().trim();
                if (!line.isEmpty()) {
                    sequence.add(Stack.fromString(line));
                }
            }
        } catch (Exception e) {
            throw new SequenceFileProcessionException("Failed to read " + sequenceFile.getName() + ": " + e.getMessage());
        }
        return sequence;
    }

    private static void validateSequence(File sequenceFile, List<Stack> sequence, int startIndex, int endIndex) throws SequenceFileProcessionException {
        String message = null;
        if (sequence.isEmpty()) {
            message = String.format("Empty sequence in " + sequenceFile.getName() + ". Skipping.");
        }
        if (startIndex >= sequence.size()) {
             message = String.format("%s has fewer stacks than expected begin line (%d). Skipping... (found %d)%n",
                sequenceFile.getName(), sequenceBegin, sequence.size());
        }
        if (endIndex > sequence.size()) {
            message = String.format("%s has fewer stacks than expected end line (%d). Skipping... (found %d)%n",
                sequenceFile.getName(), sequenceEnd, sequence.size());
        }
        if (startIndex >= endIndex) {
            message = String.format("%s has begin line (%d) >= end line (%d). Skipping...%n",
                sequenceFile.getName(), sequenceBegin, sequenceEnd);
        }
        
        if (message != null) {
            throw new SequenceFileProcessionException(message);
        }
    }

    private static void printSequenceProcessingInfo(File sequenceFile, int startIndex, List<Stack> sequence, int endIndex) {
        System.out.printf("Starting from line %d - %s %n",
                startIndex + 1, sequence.getFirst().toString());
        System.out.printf("Finishing at line %d - %s %n",
            endIndex, sequence.getLast().toString());
        System.out.printf("%n--- Processing %s (%d stacks) ---%n", sequenceFile.getName(), sequence.size());
    }

    private static InitialFieldParser.ParsedInitialState processInitFieldFileIfPresent(File file) {
        File initFieldFile = new File(file.getParent(), "init_field-" + file.getName());
        InitialFieldParser.ParsedInitialState initialState = null;
        if (initFieldFile.exists()) {
            initialState = InitialFieldParser.parse(initFieldFile);
            if (initialState != null && initialState.field() != null) {
                System.out.println("Loaded initial field from: " + initFieldFile.getName());
            }
        }
        return initialState;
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

        System.out.printf("Top Solution Status: %d points, %d frames.%n",
            top.totalCollectedPoints, top.totalFrames);
    }
}
