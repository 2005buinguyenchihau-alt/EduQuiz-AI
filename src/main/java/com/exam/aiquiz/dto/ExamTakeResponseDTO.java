package com.exam.aiquiz.dto;

import lombok.*;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class ExamTakeResponseDTO {
    private Long attemptId;
    private Long examId;
    private String examTitle;
    private String variantCode;
    private String subjectName;
    private Integer durationMinutes;
    private LocalDateTime startedAt;
    private long remainingSeconds;
    private int violationCount;

    @Builder.Default
    private List<ExamQuestionTakeDTO> questions = new ArrayList<>();
}
