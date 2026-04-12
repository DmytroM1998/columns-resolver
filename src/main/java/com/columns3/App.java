package com.columns3;

import java.io.File;
import java.io.FileInputStream;
import java.io.InputStream;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Comparator;
import java.util.List;
import java.util.Properties;
import java.util.Scanner;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

import com.columns3.logic.Stack;
import com.columns3.output.HtmlReportGenerator;
import com.columns3.solver.Solver;
import com.columns3.solver.State;
import com.columns3.utils.FilenameProcessor;

public class App {
    private static final String INPUT_DIR = "src/main/resources/inputs";
    // private static final String SUMMARY_FILE = "summary_report.txt";
    private static final String CONFIG_FILE = "src/main/resources/columns3_config.properties";
    private static final String CONFIG_KEY_MANDATORY_SIZE = "app.inputs.stack.sequence.size.mandatory";

    private static int SOLVER_BEAM_WIDTH = 100000;

    private static volatile boolean interrupted = false;
    private static volatile Solver currentSolver = null;
    // private static final SummaryReporter summaryReporter = new SummaryReporter();
    private static final Set<String> processedFiles = ConcurrentHashMap.newKeySet();
    private static int mandatoryStackCount = 0;

    private static volatile boolean finished = false;

    public static void main(String[] args) {
        loadConfig();

        File inputFolder = new File(INPUT_DIR);
        File[] columns3_stackFiles = inputFolder.listFiles((dir, name) -> name.endsWith(".txt"));

        if (columns3_stackFiles == null || columns3_stackFiles.length == 0) {
            System.err.println("No input files found in " + INPUT_DIR);
            return;
        }

        Arrays.sort(columns3_stackFiles, Comparator.comparing(File::getName));
        System.out.println("Processing " + columns3_stackFiles.length + " files from " + INPUT_DIR);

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

        for (File file : columns3_stackFiles) {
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

    private static void loadConfig() {
        Properties props = new Properties();
        try (InputStream inputStream = new FileInputStream(CONFIG_FILE)) {
            props.load(inputStream);
            String value = props.getProperty(CONFIG_KEY_MANDATORY_SIZE);
            if (value != null) {
                mandatoryStackCount = Integer.parseInt(value.trim());
            }
            String beamWidth = props.getProperty("app.solver.beam.width");
            if (beamWidth != null) {
                SOLVER_BEAM_WIDTH = Integer.parseInt(beamWidth.trim());
            }
        } catch (Exception e) {
            System.err.println("Failed to load config: " + e.getMessage());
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

        if (mandatoryStackCount > 0) {
            if (sequence.size() < mandatoryStackCount) {
                System.out.printf(
                        "%s has less stacks than expected (%d). Skipping the calculation for it... (found %d)\n",
                        file.getName(), mandatoryStackCount, sequence.size());
                return;
            }
            if (sequence.size() > mandatoryStackCount) {
                sequence = sequence.subList(0, mandatoryStackCount);
            }
        }

        System.out.printf("%n--- Processing %s (%d stacks) ---%n", file.getName(), sequence.size());
        currentSolver = new Solver(sequence, SOLVER_BEAM_WIDTH);

        long start = System.currentTimeMillis();
        currentSolver.solve();
        long end = System.currentTimeMillis();

        if (!currentSolver.isInterrupted()) {
            System.out.println("Solver finished naturally in " + (end - start) + "ms.");
        }

        handleOutput(file.getName(), currentSolver);
        currentSolver = null;
    }

    private synchronized static void handleOutput(String filename, Solver solver) {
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
        int fileId = FilenameProcessor.getFileId(filename);
        String htmlFile = FilenameProcessor.formatHtmlFilename(top, fileId);

        HtmlReportGenerator.generateReport(best, htmlFile);
        System.out.println("HTML report generated at: " + htmlFile);

        // summaryReporter.addResult(htmlFile, best);

        System.out.println(
                "Top Solution Status: " + top.totalCollectedPoints + " points, " + top.totalFrames + " frames.");
    }
}
