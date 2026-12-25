package com.exam.aiquiz.dto;

import com.exam.aiquiz.enums.DifficultyLevel;
import com.exam.aiquiz.enums.QuestionType;
import lombok.*;

import java.util.ArrayList;
import java.util.List;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class AiQuestionPreviewDTO {

    private String content;

    @Builder.Default
    private QuestionType questionType = QuestionType.SINGLE_CHOICE;

    @Builder.Default
    private DifficultyLevel difficultyLevel = DifficultyLevel.MEDIUM;

    private String explanation;

    @Builder.Default
    private List<AiOptionPreviewDTO> options = new ArrayList<>();

    @Builder.Default
    private boolean selected = true;
}
