package com.exam.aiquiz.dto;

import lombok.*;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class PracticeSubjectOptionDTO {
    private Long subjectId;
    private String subjectCode;
    private String subjectName;
    private long availableQuestionCount;
}
