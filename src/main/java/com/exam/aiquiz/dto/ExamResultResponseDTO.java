package com.exam.aiquiz.dto;

import com.exam.aiquiz.enums.AttemptStatus;
import lombok.*;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class ExamResultResponseDTO {
    private Long attemptId;
    private Long examId;
    private String examTitle;
    private String variantCode;
    private String subjectName;
    private String subjectCode;
    private Double totalScore;
    private Double passScore;
    private boolean passed;
    private Integer correctCount;
    private Integer totalQuestions;
    private LocalDateTime startedAt;
    private LocalDateTime submittedAt;
    private Long durationSpentSeconds;
    private AttemptStatus status;
    private int violationCount;

    @Builder.Default
    private List<ExamViolationLogItemDTO> violations = new ArrayList<>();

    @Builder.Default
    private List<QuestionResultDetailDTO> questions = new ArrayList<>();
}
