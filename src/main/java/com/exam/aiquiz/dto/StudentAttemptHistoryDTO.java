package com.exam.aiquiz.dto;

import com.exam.aiquiz.enums.AttemptStatus;
import lombok.*;

import java.time.LocalDateTime;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class StudentAttemptHistoryDTO {
    private Long attemptId;
    private Long examId;
    private String examTitle;
    private String subjectCode;
    private String subjectName;
    private Double totalScore;
    private Double passScore;
    private boolean passed;
    private Integer correctCount;
    private Integer totalQuestions;
    private LocalDateTime startedAt;
    private LocalDateTime submittedAt;
    private Long durationSpentSeconds;
    private AttemptStatus status;
}
