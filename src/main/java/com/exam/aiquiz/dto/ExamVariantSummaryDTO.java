package com.exam.aiquiz.dto;

import lombok.*;

import java.util.ArrayList;
import java.util.List;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class ExamVariantSummaryDTO {
    private Long id;
    private String variantCode;
    private int totalQuestions;

    @Builder.Default
    private List<ExamQuestionDetailDTO> questions = new ArrayList<>();
}
