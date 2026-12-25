package com.exam.aiquiz.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class AiChatResponseDTO {
    private boolean success;
    private String reply;
    private String message;
    private String role;
}
