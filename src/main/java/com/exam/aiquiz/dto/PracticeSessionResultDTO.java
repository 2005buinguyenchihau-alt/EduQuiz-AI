package com.exam.aiquiz.dto;

import com.exam.aiquiz.enums.DifficultyLevel;
import com.exam.aiquiz.enums.PracticeStatus;
import lombok.*;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class PracticeSessionResultDTO {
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

    @Builder.Default
    private List<QuestionResultDetailDTO> questions = new ArrayList<>();
}
