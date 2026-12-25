package com.exam.aiquiz.dto;

import com.exam.aiquiz.enums.DifficultyLevel;
import lombok.*;

import java.util.ArrayList;
import java.util.List;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class StudentAnalyticsDTO {
    private int totalCompletedAttempts;
    private int passedAttempts;
    private double passRatePercent;
    private double averageScore;
    private double bestScore;
    private int totalQuestionsAttempted;
    private int totalCorrectAnswers;
    private double overallAccuracyPercent;

    @Builder.Default
    private List<ScoreTrendPoint> scoreTrend = new ArrayList<>();

    @Builder.Default
    private List<ChapterMasteryItem> chapterMasteries = new ArrayList<>();

    @Builder.Default
    private List<DifficultyMasteryItem> difficultyMasteries = new ArrayList<>();

    @Getter
    @Setter
    @NoArgsConstructor
    @AllArgsConstructor
    @Builder
    public static class ScoreTrendPoint {
        private Long attemptId;
        private String examTitle;
        private String subjectCode;
        private String submittedAtLabel;
        private double score;
        private double passScore;
        private boolean passed;
    }

    @Getter
    @Setter
    @NoArgsConstructor
    @AllArgsConstructor
    @Builder
    public static class ChapterMasteryItem {
        private Long subjectId;
        private String subjectCode;
        private String subjectName;
        private Long chapterId;
        private Integer chapterNumber;
        private String chapterTitle;
        private int correctCount;
        private int totalCount;
        private double accuracyPercent;
    }

    @Getter
    @Setter
    @NoArgsConstructor
    @AllArgsConstructor
    @Builder
    public static class DifficultyMasteryItem {
        private DifficultyLevel difficultyLevel;
        private String label;
        private int correctCount;
        private int totalCount;
        private double accuracyPercent;
    }
}
