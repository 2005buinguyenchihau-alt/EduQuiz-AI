package com.exam.aiquiz.dto;

import lombok.*;

import java.util.ArrayList;
import java.util.List;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class StudentMistakeSummaryDTO {
    private int totalUniqueWrongQuestions;
    private int wrongChoiceQuestionsCount;
    private int unansweredQuestionsCount;
    private int totalWrongOccurrences;

    @Builder.Default
    private List<StudentMistakeQuestionDTO> questions = new ArrayList<>();
}
