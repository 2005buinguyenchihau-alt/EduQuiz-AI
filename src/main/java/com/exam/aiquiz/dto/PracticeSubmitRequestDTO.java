package com.exam.aiquiz.dto;

import lombok.*;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class PracticeSubmitRequestDTO {

    @Builder.Default
    private Map<Long, List<Long>> answersByQuestion = new LinkedHashMap<>();
}
