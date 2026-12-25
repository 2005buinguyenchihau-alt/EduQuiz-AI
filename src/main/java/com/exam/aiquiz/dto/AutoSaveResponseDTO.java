package com.exam.aiquiz.dto;

import lombok.*;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class AutoSaveResponseDTO {
    @Builder.Default
    private boolean saved = true;
    private String savedAt;
    private long remainingSeconds;
    private String message;
}
