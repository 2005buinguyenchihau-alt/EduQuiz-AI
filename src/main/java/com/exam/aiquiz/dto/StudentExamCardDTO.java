package com.exam.aiquiz.dto;

import com.exam.aiquiz.enums.AttemptStatus;
import lombok.*;

import java.time.LocalDateTime;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class StudentExamCardDTO {
    private Long id;
    private String title;
    private String subjectCode;
    private String subjectName;
    private Integer durationMinutes;
    private Integer totalQuestions;
    private Double passScore;
    private LocalDateTime startTime;
    private LocalDateTime endTime;

    private AttemptStatus studentAttemptStatus;
    private Long studentAttemptId;
    private Double studentScore;
    private boolean canTake;
}
