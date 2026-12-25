package com.exam.aiquiz.dto;

import lombok.*;

import java.util.ArrayList;
import java.util.List;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class AiWeakSpotPracticeResponseDTO {

    private boolean success;
    private String message;
    private boolean challengeMode;
    private String diagnosis;

    @Builder.Default
    private List<String> weakTopics = new ArrayList<>();

    @Builder.Default
    private List<AiQuestionPreviewDTO> questions = new ArrayList<>();
}
