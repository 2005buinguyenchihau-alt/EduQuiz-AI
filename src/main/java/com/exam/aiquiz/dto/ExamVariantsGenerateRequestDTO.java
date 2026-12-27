package com.exam.aiquiz.dto;

import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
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
public class ExamVariantsGenerateRequestDTO {

    private Long examId;

    @NotNull(message = "Vui lòng nhập số lượng mã đề!")
    @Min(value = 1, message = "Số lượng mã đề tối thiểu là 1!")
    @Max(value = 10, message = "Số lượng mã đề tối đa là 10!")
    @Builder.Default
    private Integer variantCount = 1;

    @NotEmpty(message = "Ma trận đề thi phải có ít nhất 1 quy tắc!")
    @Valid
    @Builder.Default
    private List<ExamMatrixRuleDTO> rules = new ArrayList<>();
}
