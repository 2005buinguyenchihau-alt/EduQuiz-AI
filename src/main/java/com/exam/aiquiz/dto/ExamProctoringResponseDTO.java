package com.exam.aiquiz.dto;

import com.exam.aiquiz.enums.ExamStatus;
import lombok.*;

import java.util.ArrayList;
import java.util.List;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class ExamProctoringResponseDTO {
    private Long examId;
    private String examTitle;
    private String subjectCode;
    private String subjectName;
    private ExamStatus examStatus;
    private Integer durationMinutes;
    private Integer totalQuestions;
    private Double passScore;
    private int totalAttempts;
    private int inProgressCount;
    private int completedCount;
    private int flaggedStudentCount;
    private int totalViolations;
    private int expiredInProgressCount;
    private String lastRefreshedAt;

    @Builder.Default
    private List<ProctorAttemptItemDTO> attempts = new ArrayList<>();
}
