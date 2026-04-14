package com.resolver.utils;

import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import com.resolver.solver.State;

public class SequenceFileProcessor {
    private static final Pattern DIGIT_PATTERN = Pattern.compile("(\\d+)(?=\\.[^.]+$|$)");
    private static final DateTimeFormatter TIME_FORMATTER = DateTimeFormatter.ofPattern("HHmmss");

    public static int getFileId(String filename) {
        Matcher matcher = DIGIT_PATTERN.matcher(filename);
        String lastMatch = null;
        while (matcher.find()) {
            lastMatch = matcher.group(1);
        }

        if (lastMatch != null) {
            try {
                return Integer.parseInt(lastMatch);
            } catch (NumberFormatException e) {
                // Fallback if it exceeds Integer.MAX_VALUE, though unlikely for IDs
            }
        }

        return Integer.parseInt(LocalTime.now().format(TIME_FORMATTER));
    }

    public static String formatHtmlFilename(State state, int frameOfStartPressedInFileId) {
        int totalScore = state.totalCollectedPoints;
        int sum = state.totalFrames + frameOfStartPressedInFileId;
        return String.format("%d_%d_solutions_%d.html", totalScore, sum, frameOfStartPressedInFileId);
    }
}
