package com.exam.aiquiz.enums;

public enum AttemptStatus {
    IN_PROGRESS("Đang làm bài"),
    SUBMITTED("Đã nộp bài"),
    TIMEOUT("Hết giờ tự động nộp");

    private final String displayName;

    AttemptStatus(String displayName) {
        this.displayName = displayName;
    }

    public String getDisplayName() {
        return displayName;
    }
}
