package com.exam.aiquiz.dto;

import com.exam.aiquiz.enums.AttemptStatus;
import lombok.*;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class ProctorAttemptItemDTO {
    private Long attemptId;
    private Long studentId;
    private String studentFullName;
    private String studentUsername;
    private String studentEmail;
    private String variantCode;
    private AttemptStatus status;
    private int answeredCount;
    private int totalQuestions;
    private LocalDateTime startedAt;
    private LocalDateTime submittedAt;
    private long remainingSeconds;
    private boolean expired;
    private Double totalScore;
    private Integer correctCount;
    private int violationCount;

    @Builder.Default
    private List<ExamViolationLogItemDTO> recentViolations = new ArrayList<>();
}
