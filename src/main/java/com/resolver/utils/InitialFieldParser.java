package com.resolver.utils;

import java.io.File;
import java.io.FileNotFoundException;
import java.util.Scanner;

import com.resolver.logic.Block;
import com.resolver.logic.GameField;

public class InitialFieldParser {

    public static GameField parse(File file) {
        GameField field = new GameField();
        
        try (Scanner scanner = new Scanner(file)) {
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
                        if (".".equals(token)) {
                            field.setBlock(col, row, Block.EMPTY);
                        } else {
                            try {
                                field.setBlock(col, row, Block.valueOf(token));
                            } catch (IllegalArgumentException e) {
                                field.setBlock(col, row, Block.EMPTY);
                            }
                        }
                    }
                    currentLine++;
                }
            }
        } catch (FileNotFoundException e) {
            System.err.println("Failed to read initial field file: " + file.getName());
            return null;
        }
        
        return field;
    }
}
