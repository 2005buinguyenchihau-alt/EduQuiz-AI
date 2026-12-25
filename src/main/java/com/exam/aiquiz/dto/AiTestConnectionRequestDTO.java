package com.exam.aiquiz.dto;

import lombok.*;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class AiTestConnectionRequestDTO {

    private String provider;
    private String apiKey;
    private String model;
    private String baseUrl;

    public AiTestConnectionRequestDTO(String apiKey, String model) {
        this.apiKey = apiKey;
        this.model = model;
    }
}
