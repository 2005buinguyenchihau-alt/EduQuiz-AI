package com.exam.aiquiz.dto;

import lombok.*;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class SubmitExamResponseDTO {
    private Long attemptId;
    private Long examId;
    private String examTitle;
    private Double totalScore;
    private Integer correctCount;
    private Integer totalQuestions;
    private Double passScore;
    private boolean passed;
    private String message;
}
