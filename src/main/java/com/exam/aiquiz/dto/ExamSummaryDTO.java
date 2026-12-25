package com.exam.aiquiz.dto;

import com.exam.aiquiz.enums.ExamStatus;
import lombok.*;

import java.time.LocalDateTime;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class ExamSummaryDTO {

    private Long id;
    private String title;
    private Long subjectId;
    private String subjectCode;
    private String subjectName;
    private Integer durationMinutes;
    private LocalDateTime startTime;
    private LocalDateTime endTime;
    private Integer totalQuestions;
    private Double passScore;
    private ExamStatus status;
    private LocalDateTime createdAt;
    private long attemptCount;
    private boolean canEdit;
    private boolean canDelete;
}
