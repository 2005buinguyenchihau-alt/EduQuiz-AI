package com.exam.aiquiz.dto;

import com.exam.aiquiz.enums.QuestionType;
import lombok.*;

import java.util.ArrayList;
import java.util.List;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class ExamQuestionTakeDTO {
    private Long questionId;
    private Integer questionOrder;
    private String content;
    private QuestionType questionType;
    private Double points;

    @Builder.Default
    private List<ExamOptionTakeDTO> options = new ArrayList<>();

    @Builder.Default
    private List<Long> selectedOptionIds = new ArrayList<>();
}
