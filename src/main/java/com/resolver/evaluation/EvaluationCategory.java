package com.resolver.evaluation;

public enum EvaluationCategory {
    MEH("evaluation/meh"),
    BAD("evaluation/bad"),
    VERY_BAD("evaluation/very-bad"),
    GOOD("evaluation/good");

    private final String folderPath;

    EvaluationCategory(String folderPath) {
        this.folderPath = folderPath;
    }

    public String getFolderPath() {
        return folderPath;
    }
}
