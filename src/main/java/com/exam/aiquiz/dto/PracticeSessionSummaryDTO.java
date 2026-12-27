package com.exam.aiquiz.dto;

import com.exam.aiquiz.enums.DifficultyLevel;
import com.exam.aiquiz.enums.PracticeStatus;
import lombok.*;

import java.time.LocalDateTime;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class PracticeSessionSummaryDTO {
    private Long sessionId;
    private Long subjectId;
    private String subjectCode;
    private String subjectName;
    private String title;
    private DifficultyLevel difficultyFilter;
    private Integer totalQuestions;
    private Integer correctCount;
    private Double score;
    private PracticeStatus status;
    private LocalDateTime startedAt;
    private LocalDateTime completedAt;
    private Long durationSpentSeconds;
}
