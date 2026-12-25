package com.exam.aiquiz.dto;

import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import lombok.*;

import java.util.ArrayList;
import java.util.List;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class AiSaveQuestionsRequest {

    @NotNull(message = "Vui lòng chọn môn học!")
    private Long subjectId;

    @NotNull(message = "Vui lòng chọn chương học!")
    private Long chapterId;

    @NotEmpty(message = "Danh sách câu hỏi không được để trống!")
    @Builder.Default
    private List<AiQuestionPreviewDTO> questions = new ArrayList<>();
}
