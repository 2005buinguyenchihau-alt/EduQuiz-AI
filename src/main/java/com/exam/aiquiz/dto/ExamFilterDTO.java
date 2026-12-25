package com.exam.aiquiz.dto;

import com.exam.aiquiz.enums.ExamStatus;
import lombok.*;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class ExamFilterDTO {
    private Long subjectId;
    private ExamStatus status;
    private String keyword;
    @Builder.Default
    private int page = 0;
    @Builder.Default
    private int size = 10;
}
