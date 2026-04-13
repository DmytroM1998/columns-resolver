package com.resolver.logic;

public record PlacementResult(
        int score,
        int frames,
        int multiLineComboStepCount,
        int comboSteps,
        int clearedJewels) {
}
