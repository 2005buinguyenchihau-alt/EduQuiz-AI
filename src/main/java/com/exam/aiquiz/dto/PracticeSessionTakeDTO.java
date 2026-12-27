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
public class PracticeSessionTakeDTO {
    private Long sessionId;
    private Long subjectId;
    private String subjectCode;
    private String subjectName;
    private String title;
    private DifficultyLevel difficultyFilter;
    private Integer totalQuestions;
    private PracticeStatus status;
    private LocalDateTime startedAt;

    @Builder.Default
    private List<PracticeQuestionTakeDTO> questions = new ArrayList<>();
}
