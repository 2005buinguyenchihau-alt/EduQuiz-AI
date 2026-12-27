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
public class PracticeQuestionTakeDTO {
    private Long questionId;
    private Integer questionOrder;
    private String content;
    private QuestionType questionType;
    private DifficultyLevel difficultyLevel;
    private Integer chapterNumber;
    private String chapterTitle;

    @Builder.Default
    private List<PracticeOptionTakeDTO> options = new ArrayList<>();

    @Builder.Default
    private List<Long> selectedOptionIds = new ArrayList<>();
}
