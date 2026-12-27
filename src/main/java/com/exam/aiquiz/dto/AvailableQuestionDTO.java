package com.exam.aiquiz.dto;

import com.exam.aiquiz.enums.DifficultyLevel;
import com.exam.aiquiz.enums.QuestionType;
import lombok.*;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class AvailableQuestionDTO {

    private Long id;
    private String content;
    private QuestionType questionType;
    private DifficultyLevel difficultyLevel;
    private Long chapterId;
    private String chapterTitle;
    private boolean inExam;
    private boolean shared;
    private String ownerName;
    private String subjectCode;
    private String subjectName;
    private boolean ownedByCurrentTeacher;
}
