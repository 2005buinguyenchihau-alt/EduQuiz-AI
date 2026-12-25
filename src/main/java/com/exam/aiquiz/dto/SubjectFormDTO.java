package com.exam.aiquiz.dto;

import com.exam.aiquiz.entity.Subject;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class SubjectFormDTO {

    private Long id;

    @NotBlank(message = "Mã môn học không được để trống")
    @Size(min = 2, max = 30, message = "Mã môn học phải từ 2 đến 30 ký tự")
    @Pattern(regexp = "^[A-Za-z0-9_\\-\\.]+$", message = "Mã môn học chỉ được chứa chữ cái, chữ số, dấu gạch dưới, gạch ngang hoặc dấu chấm")
    private String subjectCode;

    @NotBlank(message = "Tên môn học không được để trống")
    @Size(min = 3, max = 150, message = "Tên môn học phải từ 3 đến 150 ký tự")
    private String subjectName;

    @Size(max = 1000, message = "Mô tả không được vượt quá 1000 ký tự")
    private String description;

    @NotNull(message = "Số tín chỉ không được để trống")
    @Min(value = 1, message = "Số tín chỉ tối thiểu là 1")
    @Max(value = 10, message = "Số tín chỉ tối đa là 10")
    @Builder.Default
    private Integer creditHours = 3;

    public static SubjectFormDTO fromEntity(Subject subject) {
        if (subject == null) {
            return null;
        }
        return SubjectFormDTO.builder()
                .id(subject.getId())
                .subjectCode(subject.getSubjectCode())
                .subjectName(subject.getSubjectName())
                .description(subject.getDescription())
                .creditHours(subject.getCreditHours())
                .build();
    }
}
