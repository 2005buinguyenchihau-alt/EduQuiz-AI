package com.exam.aiquiz.dto;

import lombok.*;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class ViolationReportResponseDTO {
    private boolean recorded;
    private int violationCount;
    private String message;
}
