package com.exam.aiquiz.dto;

import lombok.*;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class ChapterErrorStatDTO {
    private Long chapterId;
    private Integer chapterNumber;
    private String chapterTitle;
    private long totalResponses;
    private long correctCount;
    private long wrongCount;
    private double correctRate;
    private double wrongRate;
}
