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
public class ExamStatisticsResponseDTO {
    private Long examId;
    private String examTitle;
    private String subjectName;
    private String subjectCode;
    private Double passScore;
    private Integer totalQuestions;
    private Integer durationMinutes;
    private ExamStatus status;

    private int totalAttempts;
    private double averageScore;
    private double maxScore;
    private double minScore;
    private int passedCount;
    private int failedCount;
    private double passRate;

    @Builder.Default
    private ScoreDistributionDTO scoreDistribution = new ScoreDistributionDTO();

    @Builder.Default
    private List<TeacherAttemptItemDTO> attempts = new ArrayList<>();

    @Builder.Default
    private List<QuestionErrorStatDTO> questionErrorStats = new ArrayList<>();

    @Builder.Default
    private List<ChapterErrorStatDTO> chapterErrorStats = new ArrayList<>();

    @Builder.Default
    private List<DifficultyErrorStatDTO> difficultyErrorStats = new ArrayList<>();
}
