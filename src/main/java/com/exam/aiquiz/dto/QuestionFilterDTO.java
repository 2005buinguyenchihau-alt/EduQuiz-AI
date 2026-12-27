package com.exam.aiquiz.dto;

import com.exam.aiquiz.enums.DifficultyLevel;
import com.exam.aiquiz.enums.QuestionType;
import lombok.*;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class QuestionFilterDTO {

    private Long subjectId;
    private Long chapterId;
    private QuestionType questionType;
    private DifficultyLevel difficultyLevel;
    private String keyword;
    private Boolean isActive;
    private Boolean isAiGenerated;
    private Boolean isShared;

    @Builder.Default
    private boolean includeSharedBank = false;

    @Builder.Default
    private String bankScope = "MINE";

    @Builder.Default
    private int page = 0;

    @Builder.Default
    private int size = 10;
}
