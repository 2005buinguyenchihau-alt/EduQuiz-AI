package com.exam.aiquiz.enums;

public enum DifficultyLevel {
    EASY("Dễ"),
    MEDIUM("Trung bình"),
    HARD("Vận dụng / Khó");

    private final String displayName;

    DifficultyLevel(String displayName) {
        this.displayName = displayName;
    }

    public String getDisplayName() {
        return displayName;
    }
}
