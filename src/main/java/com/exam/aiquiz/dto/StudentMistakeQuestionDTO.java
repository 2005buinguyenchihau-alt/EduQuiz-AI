package com.exam.aiquiz.dto;

import com.exam.aiquiz.enums.DifficultyLevel;
import com.exam.aiquiz.enums.QuestionType;
import lombok.*;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class StudentMistakeQuestionDTO {
    private Long questionId;
    private String content;
    private QuestionType questionType;
    private DifficultyLevel difficultyLevel;
    private String explanation;

    private Long subjectId;
    private String subjectCode;
    private String subjectName;
    private Integer chapterNumber;
    private String chapterTitle;

    private int wrongCount;
    private boolean unansweredLastTime;
    private String lastExamTitle;
    private Long lastAttemptId;
    private LocalDateTime lastAttemptedAt;

    @Builder.Default
    private List<OptionResultDetailDTO> options = new ArrayList<>();
}
