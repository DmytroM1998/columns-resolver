package com.resolver.evaluation;

import com.resolver.config.ConfigManager;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

public class FileAnalyzer {

    private static final int CATEGORY_TARGET_MEH = 1;
    private static final int CATEGORY_TARGET_BAD = 2;
    private static final int CATEGORY_TARGET_VERY_BAD = 3;
    private static final int EARLY_MATCH_LINE_THRESHOLD = 3;
    private static final int EARLY_MATCH_BONUS = 2;
    private static final int DEFAULT_SEQUENCE_FINISH = 14;

    public EvaluationCategory analyze(Path filePath) throws IOException {
        int sequenceFinish = ConfigManager.getInt("app.inputs.stack.sequence.end", DEFAULT_SEQUENCE_FINISH);
        List<String> lines = Files.readAllLines(filePath).subList(0, sequenceFinish);

        //stop after 15 lines
        long identicalLinesCount = lines.stream()
                .filter(this::hasThreeIdenticalLetters)
                .count();

        boolean hasEarlyMatch = lines.stream()
                .limit(EARLY_MATCH_LINE_THRESHOLD)
                .anyMatch(this::hasThreeIdenticalLetters);

        if (hasEarlyMatch) {
            identicalLinesCount += EARLY_MATCH_BONUS;
        }

        if (identicalLinesCount == CATEGORY_TARGET_MEH) {
            return EvaluationCategory.MEH;
        } else if (identicalLinesCount == CATEGORY_TARGET_BAD) {
            return EvaluationCategory.BAD;
        } else if (identicalLinesCount >= CATEGORY_TARGET_VERY_BAD) {
            return EvaluationCategory.VERY_BAD;
        } else {
            return EvaluationCategory.GOOD;
        }
    }

    protected boolean hasThreeIdenticalLetters(String line) {
        if (line == null) {
            return false;
        }
        String trimmed = line.trim();
        if (trimmed.length() < 3) {
            return false;
        }

        int len = trimmed.length();
        char c1 = trimmed.charAt(len - 1);
        char c2 = trimmed.charAt(len - 2);
        char c3 = trimmed.charAt(len - 3);

        return Character.isLetter(c1) && c1 == c2 && c2 == c3;
    }
}
