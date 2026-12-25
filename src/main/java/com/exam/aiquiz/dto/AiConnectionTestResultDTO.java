package com.exam.aiquiz.dto;

import lombok.*;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class AiConnectionTestResultDTO {

    private boolean success;
    private int statusCode;
    private String model;
    private String reply;
    private String message;
    private long latencyMs;
}
