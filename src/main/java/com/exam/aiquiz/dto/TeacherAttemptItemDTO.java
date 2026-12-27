package com.exam.aiquiz.dto;

import com.exam.aiquiz.enums.AttemptStatus;
import lombok.*;

import java.time.LocalDateTime;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class TeacherAttemptItemDTO {
    private int stt;
    private Long attemptId;
    private String variantCode;
    private Long studentId;
    private String studentFullName;
    private String studentUsername;
    private String studentEmail;
    private LocalDateTime startedAt;
    private LocalDateTime submittedAt;
    private Long durationSpentSeconds;
    private AttemptStatus status;
    private Integer correctCount;
    private Integer totalQuestions;
    private Double totalScore;
    private boolean passed;
    private Integer violationCount;
}
