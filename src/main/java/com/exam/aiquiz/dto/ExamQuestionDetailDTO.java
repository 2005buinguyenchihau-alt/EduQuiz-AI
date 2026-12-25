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
public class ExamQuestionDetailDTO {

    private Long examQuestionId;
    private Long questionId;
    private String content;
    private QuestionType questionType;
    private DifficultyLevel difficultyLevel;
    private Long chapterId;
    private String chapterTitle;
    private Integer questionOrder;
    private Double points;

    @Builder.Default
    private List<String> options = new ArrayList<>();
}
