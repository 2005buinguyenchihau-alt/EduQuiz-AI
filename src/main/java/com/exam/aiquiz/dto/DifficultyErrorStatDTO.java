package com.exam.aiquiz.dto;

import com.exam.aiquiz.enums.DifficultyLevel;
import lombok.*;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class DifficultyErrorStatDTO {
    private DifficultyLevel difficultyLevel;
    private String label;
    private long totalResponses;
    private long correctCount;
    private long wrongCount;
    private double correctRate;
    private double wrongRate;
}
