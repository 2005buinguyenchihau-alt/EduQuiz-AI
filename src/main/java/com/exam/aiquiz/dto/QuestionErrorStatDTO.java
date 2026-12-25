package com.exam.aiquiz.dto;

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
    private long totalResponses;
    private long wrongCount;
    private double wrongRate;
}
