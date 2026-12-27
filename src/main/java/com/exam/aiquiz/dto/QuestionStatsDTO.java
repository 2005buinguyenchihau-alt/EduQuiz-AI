package com.exam.aiquiz.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class QuestionStatsDTO {
    private long totalQuestions;
    private long activeQuestions;
    private long aiGeneratedQuestions;
    private long lockedOrUsedQuestions;
    private long sharedQuestions;
    private long sharedBankQuestions;
}
