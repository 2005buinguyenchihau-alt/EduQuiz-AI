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
public class QuestionResultDetailDTO {
    private Long questionId;
    private Integer questionOrder;
    private String content;
    private QuestionType questionType;
    private Double points;
    private boolean isCorrect;
    private String explanation;

    @Builder.Default
    private List<OptionResultDetailDTO> options = new ArrayList<>();

    @Builder.Default
    private List<Long> studentSelectedOptionIds = new ArrayList<>();
}
