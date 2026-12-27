package com.exam.aiquiz.dto;

import com.exam.aiquiz.enums.AttemptStatus;
import lombok.*;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class ProctorForceSubmitResultDTO {
    private boolean success;
    private Long attemptId;
    private String studentName;
    private AttemptStatus status;
    private Double totalScore;
    private Integer correctCount;
    private int affectedCount;
    private String message;
}
