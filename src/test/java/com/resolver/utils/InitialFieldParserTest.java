package com.resolver.utils;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;

import java.io.File;

import org.junit.jupiter.api.Test;

import com.resolver.logic.Block;
import com.resolver.logic.GameField;

public class InitialFieldParserTest {

    @Test
    public void parse_fileIsValid_returnsFieldWithData() {
        File file = new File("src/test/resources/inputs/init_field-columns1_stack.txt");
        InitialFieldParser.ParsedInitialState state = InitialFieldParser.parse(file);
        
        assertNotNull(state, "Parsed state should not be null for existing file.");
        GameField field = state.field();
        assertNotNull(field, "Parsed GameField should not be null for existing file.");
        
        // Verify values from bottom row (row 0), which is line 13 of the file:
        // .    O    Y    .    Y    B
        assertEquals(Block.EMPTY, field.getBlock(0, 0));
        assertEquals(Block.O, field.getBlock(1, 0));
        assertEquals(Block.Y, field.getBlock(2, 0));
        assertEquals(Block.EMPTY, field.getBlock(3, 0));
        assertEquals(Block.Y, field.getBlock(4, 0));
        assertEquals(Block.B, field.getBlock(5, 0));
        
        // Verify row 1, which is line 12 of the file:
        // .    R    R    .    P    Y
        assertEquals(Block.EMPTY, field.getBlock(0, 1));
        assertEquals(Block.R, field.getBlock(1, 1));
        assertEquals(Block.R, field.getBlock(2, 1));
        assertEquals(Block.EMPTY, field.getBlock(3, 1));
        assertEquals(Block.P, field.getBlock(4, 1));
        assertEquals(Block.Y, field.getBlock(5, 1));

        // Verify row 12, which is line 1 of the file:
        // .    .    .    .    .    .
        for (int c = 0; c < GameField.COLS; c++) {
            assertEquals(Block.EMPTY, field.getBlock(c, 12));
        }
        
        // Verify row 10, which is line 3 of the file:
        // .    .    .    .    .    B
        assertEquals(Block.EMPTY, field.getBlock(0, 10));
        assertEquals(Block.B, field.getBlock(5, 10));
    }

    @Test
    public void parse_fileNotExists_returnsNull() {
        File file = new File("src/test/resources/inputs/does_not_exist_file.txt");
        InitialFieldParser.ParsedInitialState state = InitialFieldParser.parse(file);
        assertNull(state, "Expected null due to file not found.");
    }
}
