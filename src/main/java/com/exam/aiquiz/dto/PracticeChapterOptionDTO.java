package com.exam.aiquiz.dto;

import lombok.*;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class PracticeChapterOptionDTO {
    private Long chapterId;
    private Integer chapterNumber;
    private String chapterTitle;
    private long availableQuestionCount;
}
