package com.exam.aiquiz.enums;

import lombok.Getter;

@Getter
public enum PracticeStatus {
    IN_PROGRESS("Đang luyện tập"),
    COMPLETED("Đã hoàn thành");

    private final String displayName;

    PracticeStatus(String displayName) {
        this.displayName = displayName;
    }
}
