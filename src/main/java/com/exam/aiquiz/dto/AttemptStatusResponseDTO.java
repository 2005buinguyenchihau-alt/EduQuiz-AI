package com.exam.aiquiz.dto;

import com.exam.aiquiz.enums.AttemptStatus;
import lombok.*;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class AttemptStatusResponseDTO {
    private boolean active;
    private AttemptStatus status;
    private long remainingSeconds;
    private String message;
}
