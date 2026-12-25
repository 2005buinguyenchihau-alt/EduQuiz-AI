package com.exam.aiquiz.enums;

import lombok.Getter;

@Getter
public enum QuestionType {
    SINGLE_CHOICE("Trắc nghiệm đơn (1 đáp án đúng)"),
    MULTIPLE_CHOICE("Trắc nghiệm nhiều đáp án"),
    TRUE_FALSE("Đúng / Sai");

    private final String displayName;

    QuestionType(String displayName) {
        this.displayName = displayName;
    }
}
