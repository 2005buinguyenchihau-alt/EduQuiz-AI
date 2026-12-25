package com.exam.aiquiz.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.*;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class ViolationReportRequestDTO {

    @NotBlank(message = "Loại vi phạm không được để trống!")
    @Size(max = 40, message = "Loại vi phạm tối đa 40 ký tự!")
    private String violationType;

    @Size(max = 500, message = "Chi tiết vi phạm tối đa 500 ký tự!")
    private String details;
}
