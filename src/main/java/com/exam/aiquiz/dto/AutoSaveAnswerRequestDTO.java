package com.exam.aiquiz.dto;

import jakarta.validation.constraints.NotNull;
import lombok.*;

import java.util.ArrayList;
import java.util.List;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class AutoSaveAnswerRequestDTO {

    @NotNull(message = "Mã câu hỏi không được để trống!")
    private Long questionId;

    @Builder.Default
    private List<Long> selectedOptionIds = new ArrayList<>();
}
