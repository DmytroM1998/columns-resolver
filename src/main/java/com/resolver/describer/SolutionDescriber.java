package com.resolver.describer;

import com.resolver.Resolver;
import com.resolver.logic.GameField;
import com.resolver.logic.Stack;
import com.resolver.output.HtmlReportGenerator;
import com.resolver.solver.State;

import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Generates an HTML solution report based on the provided solution plan.
 * This tool was designed to describe the 
 * <a href="https://www.youtube.com/watch?v=zKjwc6remhI">Super Columns playaround TAS</a> 
 * using my manual notes matching {@link Resolver} tool's HTML solutions output.
 * Basically, {@link HtmlReportGenerator} is reused.
 * 
 * Usage: 
 * 1. Place one or more text files into "src/main/resources/analysing" which stores solution steps inside. 
 * 2. Launch com.resolver.describer.SolutionDescriber.main
 */
public class SolutionDescriber {

    public static final String ANALYSING_FOLDER_PATH = "src/main/resources/analysing";
    public static final String FILE_EXTENSION = ".txt";
    public static final String DIMENSIONS_REGEX = "^(\\d+)x(\\d+)";
    public static final String STACK_REGEX = "Stack:\\s*([A-Z]{3}),\\s*Swaps:\\s*(\\d+),\\s*Column:\\s*(\\d+)";
    public static final String REPORT_FORMAT = "analysed-%s.html";
    
    public static final int INVISIBLE_ROWS = 2;
    public static final int GROUP_COLS = 1;
    public static final int GROUP_ROWS = 2;
    public static final int GROUP_STACK = 1;
    public static final int GROUP_SWAPS = 2;
    public static final int GROUP_COLUMN = 3;

    private static final Pattern DIMENSIONS_PATTERN = Pattern.compile(DIMENSIONS_REGEX);
    private static final Pattern LINE_PATTERN = Pattern.compile(STACK_REGEX);

    public static void main(String[] args) {
        File folder = new File(ANALYSING_FOLDER_PATH);
        validateFolder(folder);

        File[] files = folder.listFiles((_, name) -> name.endsWith(FILE_EXTENSION));
        validateFilesPresence(files, folder);

        for (File file : files) {
            processFile(file);
        }
    }

    private static void validateFilesPresence(File[] files, File folder) {
        if (files == null || files.length == 0) {
            throw new IllegalArgumentException("No files found in " + folder.getAbsolutePath());
        }
    }

    private static void validateFolder(File folder) {
        if (!folder.exists() || !folder.isDirectory()) {
            throw new IllegalStateException("Folder does not exist: " + folder.getAbsolutePath());
        }
    }

    private static void processFile(File file) {
        String filename = file.getName();
        Matcher matcher = DIMENSIONS_PATTERN.matcher(filename);
        
        if (!matcher.find()) {
            System.out.printf("Skipping %s: does not match pattern %s %n", filename, "%dx%d");
            return;
        }

        setGameFieldBoundaryConstants(matcher);
        System.out.printf("Processing %s as %dx%d field %n", filename, GameField.COLS, GameField.ROWS_VISIBLE_AREA);
        
        GameField initialField = new GameField();
        State state = new State(initialField);
        try {
            state = processLines(file, state);
        } catch (IOException e) {
            System.err.println("Error reading file " + filename);
            e.printStackTrace();
        }
        if (state != null) {
            generateReportForState(filename, state, initialField);
        }
    }
    
    private static void setGameFieldBoundaryConstants(Matcher filenameMatcher) {
        int cols = Integer.parseInt(filenameMatcher.group(GROUP_COLS));
        int rows = Integer.parseInt(filenameMatcher.group(GROUP_ROWS));

        GameField.COLS = cols;
        GameField.ROWS_VISIBLE_AREA = rows;
        GameField.TOTAL_ROWS = rows + INVISIBLE_ROWS;
    }

    private static State processLines(File file, State state) throws IOException {
        List<String> lines = Files.readAllLines(file.toPath());
        for (String line : lines) {
            Matcher lineMatcher = LINE_PATTERN.matcher(line);
            if (lineMatcher.find()) {
                state = applyMoveFromLine(state, lineMatcher);
                if (state == null) {
                    System.err.println("Failed to apply move in " + file.getName() + ": " + line);
                    return null;
                }
            }
        }
        return state;
    }

    private static State applyMoveFromLine(State state, Matcher lineMatcher) {
        String stackStr = lineMatcher.group(GROUP_STACK);
        int swaps = Integer.parseInt(lineMatcher.group(GROUP_SWAPS));
        int col = Integer.parseInt(lineMatcher.group(GROUP_COLUMN));
        
        Stack stack = Stack.fromString(stackStr);
        return state.applyMove(stack, swaps, col);
    }

    private static void generateReportForState(String filename, State state, GameField initialField) {
        String nameWithoutExt = filename.substring(0, filename.lastIndexOf('.'));
        String filepath = String.format(REPORT_FORMAT, nameWithoutExt);
        HtmlReportGenerator.generateReport(List.of(state), filepath, initialField);
        System.out.println("Generated report: " + filepath);
    }
}
