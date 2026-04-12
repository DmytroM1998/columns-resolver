package com.columns3.evaluation;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Arrays;

import static org.junit.jupiter.api.Assertions.*;

class FileAnalyzerTest {

    private final FileAnalyzer analyzer = new FileAnalyzer();

    @Test
    void testHasThreeIdenticalLetters() {
        assertTrue(analyzer.hasThreeIdenticalLetters("AAA"));
        assertTrue(analyzer.hasThreeIdenticalLetters("abcXXX"));
        assertTrue(analyzer.hasThreeIdenticalLetters("  BBB  "));

        assertFalse(analyzer.hasThreeIdenticalLetters("AAB"));
        assertFalse(analyzer.hasThreeIdenticalLetters("AA"));
        assertFalse(analyzer.hasThreeIdenticalLetters("111"));
        assertFalse(analyzer.hasThreeIdenticalLetters(null));
        assertFalse(analyzer.hasThreeIdenticalLetters("XYZ"));
    }

    // --- MEH: 1 match, NOT in first 3 lines (count=1) ---
    @Test
    void testAnalyzeMeh(@TempDir Path tempDir) throws IOException {
        Path file = tempDir.resolve("meh.txt");
        Files.write(file, Arrays.asList("AAB", "XYZ", "BCA", "ZZZ")); // match on line 4 only
        assertEquals(EvaluationCategory.MEH, analyzer.analyze(file));
    }

    // --- BAD: 2 matches, none in first 3 lines (count=2) ---
    @Test
    void testAnalyzeBad(@TempDir Path tempDir) throws IOException {
        Path file = tempDir.resolve("bad.txt");
        Files.write(file, Arrays.asList("AAB", "XYZ", "BCA", "XXX", "ZZZ")); // matches on lines 4,5
        assertEquals(EvaluationCategory.BAD, analyzer.analyze(file));
    }

    // --- VERY_BAD: 3 matches, none in first 3 lines (count=3) ---
    @Test
    void testAnalyzeVeryBad(@TempDir Path tempDir) throws IOException {
        Path file = tempDir.resolve("very_bad.txt");
        Files.write(file, Arrays.asList("AAB", "XYZ", "BCA", "XXX", "ZZZ", "YYY")); // matches on lines 4,5,6
        assertEquals(EvaluationCategory.VERY_BAD, analyzer.analyze(file));
    }

    // --- VERY_BAD: more than 3 matches (count>=3) ---
    @Test
    void testAnalyzeVeryBadMoreThanThree(@TempDir Path tempDir) throws IOException {
        Path file = tempDir.resolve("very_bad.txt");
        Files.write(file, Arrays.asList("AAB", "XYZ", "BCA", "XXX", "ZZZ", "YYY", "AAA", "BBB")); // 5 matches
        assertEquals(EvaluationCategory.VERY_BAD, analyzer.analyze(file));
    }

    // --- GOOD: 0 matches (count=0) ---
    @Test
    void testAnalyzeGoodZero(@TempDir Path tempDir) throws IOException {
        Path file = tempDir.resolve("good_zero.txt");
        Files.write(file, Arrays.asList("AAB", "ZYZ", "XYZ")); // 0 matching lines
        assertEquals(EvaluationCategory.GOOD, analyzer.analyze(file));
    }

    // --- Early match bonus: match on line 1 (within first 3) adds +2 ---
    @Test
    void testEarlyMatchBonusLine1(@TempDir Path tempDir) throws IOException {
        Path file = tempDir.resolve("early1.txt");
        // "AAA" on line 1 → base count=1, +2 bonus → total=3 → VERY_BAD
        Files.write(file, Arrays.asList("AAA", "XYZ", "BCA", "DEF"));
        assertEquals(EvaluationCategory.VERY_BAD, analyzer.analyze(file));
    }

    // --- Early match bonus: match on line 2 (within first 3) adds +2 ---
    @Test
    void testEarlyMatchBonusLine2(@TempDir Path tempDir) throws IOException {
        Path file = tempDir.resolve("early2.txt");
        // "BBB" on line 2 → base count=1, +2 bonus → total=3 → VERY_BAD
        Files.write(file, Arrays.asList("XYZ", "BBB", "BCA", "DEF"));
        assertEquals(EvaluationCategory.VERY_BAD, analyzer.analyze(file));
    }

    // --- Early match bonus: match on line 3 (within first 3) adds +2 ---
    @Test
    void testEarlyMatchBonusLine3(@TempDir Path tempDir) throws IOException {
        Path file = tempDir.resolve("early3.txt");
        // "CCC" on line 3 → base count=1, +2 bonus → total=3 → VERY_BAD
        Files.write(file, Arrays.asList("XYZ", "BCA", "CCC", "DEF"));
        assertEquals(EvaluationCategory.VERY_BAD, analyzer.analyze(file));
    }

    // --- No bonus: match on line 4 (outside first 3) ---
    @Test
    void testNoEarlyBonusLine4(@TempDir Path tempDir) throws IOException {
        Path file = tempDir.resolve("no_bonus.txt");
        // "DDD" on line 4 → base count=1, no bonus → total=1 → MEH
        Files.write(file, Arrays.asList("XYZ", "BCA", "DEF", "DDD"));
        assertEquals(EvaluationCategory.MEH, analyzer.analyze(file));
    }

    // --- Early bonus applied only once even if multiple early matches ---
    @Test
    void testEarlyBonusAppliedOnceOnly(@TempDir Path tempDir) throws IOException {
        Path file = tempDir.resolve("multi_early.txt");
        // "AAA" on line 1 and "BBB" on line 2 → base count=2, +2 bonus → total=4 → VERY_BAD
        Files.write(file, Arrays.asList("AAA", "BBB", "BCA", "DEF"));
        assertEquals(EvaluationCategory.VERY_BAD, analyzer.analyze(file));
    }

    // --- File with fewer than 3 lines, match in first line ---
    @Test
    void testEarlyBonusShortFile(@TempDir Path tempDir) throws IOException {
        Path file = tempDir.resolve("short.txt");
        // Only 2 lines, "AAA" on line 1 → base count=1, +2 bonus → total=3 → VERY_BAD
        Files.write(file, Arrays.asList("AAA", "XYZ"));
        assertEquals(EvaluationCategory.VERY_BAD, analyzer.analyze(file));
    }
}
