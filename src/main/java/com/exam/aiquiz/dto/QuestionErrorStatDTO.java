package com.exam.aiquiz.dto;

import com.exam.aiquiz.enums.DifficultyLevel;
import lombok.*;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class QuestionErrorStatDTO {
    private Long questionId;
    private Integer questionOrder;
    private String content;
    private DifficultyLevel difficultyLevel;
    private String difficultyLabel;
    private Integer chapterNumber;
    private String chapterTitle;
    private long totalResponses;
    private long correctCount;
    private long wrongCount;
    private double correctRate;
    private double wrongRate;
}
