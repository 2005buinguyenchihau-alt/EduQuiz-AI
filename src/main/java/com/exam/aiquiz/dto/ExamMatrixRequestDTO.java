package com.exam.aiquiz.dto;

import jakarta.validation.Valid;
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
public class ExamMatrixRequestDTO {

    @NotNull(message = "Vui lòng xác định mã đề thi!")
    private Long examId;

    @NotEmpty(message = "Ma trận đề thi phải có ít nhất 1 quy tắc!")
    @Valid
    @Builder.Default
    private List<ExamMatrixRuleDTO> rules = new ArrayList<>();
}
