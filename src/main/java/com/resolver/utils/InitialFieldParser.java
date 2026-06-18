package com.resolver.utils;

import java.io.File;
import java.io.FileNotFoundException;
import java.util.Scanner;

import com.resolver.logic.Block;
import com.resolver.logic.GameField;
import com.resolver.solver.State;

public class InitialFieldParser {

    private static final String LEVEL_LINE_DECLARATION = "Level =";
    private static final String JEWELS_LINE_DECLARATION = "Jewels =";

    public record ParsedInitialState(GameField field, int initialLevel, int initialJewels) {}

    public static ParsedInitialState parse(File file) {
        GameField field = new GameField();
        int level = State.DEFAULT_LEVEL;
        int jewels = 0;
        
        try (Scanner scanner = new Scanner(file)) {
            scanEachLineOfGameFieldArea(scanner, field);

            while (scanner.hasNextLine()) {
                String line = scanner.nextLine().trim();
                if (line.isEmpty()) {
                    continue;
                }
                if (line.startsWith(LEVEL_LINE_DECLARATION)) {
                    level = Integer.parseInt(line.substring(LEVEL_LINE_DECLARATION.length()).trim());
                } else if (line.startsWith(JEWELS_LINE_DECLARATION)) {
                    jewels = Integer.parseInt(line.substring(JEWELS_LINE_DECLARATION.length()).trim());
                }
            }
        } catch (FileNotFoundException e) {
            System.err.println("Failed to read initial field file: " + file.getName());
            return null;
        } catch (NumberFormatException e) {
            System.err.println("Failed to parse integers in initial field file: " + file.getName());
        }
        
        return new ParsedInitialState(field, level, jewels);
    }

    private static void scanEachLineOfGameFieldArea(Scanner scanner, GameField field) {
        int currentLine = 0;
        while (scanner.hasNextLine() && currentLine < GameField.ROWS_VISIBLE_AREA) {
            String line = scanner.nextLine().trim();
            if (line.isEmpty()) {
                continue;
            }
            
            String[] tokens = line.split("\\s+");
            if (tokens.length >= GameField.COLS) {
                int row = GameField.ROWS_VISIBLE_AREA - 1 - currentLine;
                for (int col = 0; col < GameField.COLS; col++) {
                    String token = tokens[col];
                    if (gameFieldCellIsEmpty(token)) {
                        field.setBlock(col, row, Block.EMPTY);
                    } else {
                        try {
                            field.setBlock(col, row, Block.valueOf(token));
                        } catch (IllegalArgumentException e) {
                            System.out.printf("Warning: cell(%d-%d) is not a valid block %n", col, row);
                            field.setBlock(col, row, Block.EMPTY);
                        }
                    }
                }
                currentLine++;
            }
        }
    }

    private static boolean gameFieldCellIsEmpty(String token) {
        return ".".equals(token);
    }
}
