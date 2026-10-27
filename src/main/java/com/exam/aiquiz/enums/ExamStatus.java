package com.exam.aiquiz.enums;

public enum ExamStatus {
    DRAFT("Bản nháp"),
    PUBLISHED("Đang mở thi"),
    CLOSED("Đã đóng");

    private final String displayName;

    ExamStatus(String displayName) {
        this.displayName = displayName;
    }

    public String getDisplayName() {
        return displayName;
    }
}
