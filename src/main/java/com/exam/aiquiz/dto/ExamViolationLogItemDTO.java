package com.exam.aiquiz.dto;

import lombok.*;

import java.time.LocalDateTime;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class ExamViolationLogItemDTO {
    private String violationType;
    private String details;
    private LocalDateTime occurredAt;
}
