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
public class ExamManualQuestionsRequestDTO {

    @NotNull(message = "Vui lòng xác định mã đề thi!")
    private Long examId;

    @NotEmpty(message = "Danh sách câu hỏi chọn không được để trống!")
    @Builder.Default
    private List<Long> questionIds = new ArrayList<>();
}
