package com.exam.aiquiz.dto;

import jakarta.validation.constraints.*;
import lombok.*;
import org.springframework.format.annotation.DateTimeFormat;

import java.time.LocalDateTime;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class ExamFormDTO {

    private Long id;

    @NotBlank(message = "Tiêu đề đề thi không được để trống!")
    @Size(max = 200, message = "Tiêu đề đề thi không được vượt quá 200 ký tự!")
    private String title;

    private String description;

    @NotNull(message = "Vui lòng chọn môn học!")
    private Long subjectId;

    @NotNull(message = "Thời gian làm bài không được để trống!")
    @Min(value = 1, message = "Thời gian làm bài phải từ 1 phút trở lên!")
    @Builder.Default
    private Integer durationMinutes = 45;

    @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME)
    private LocalDateTime startTime;

    @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME)
    private LocalDateTime endTime;

    @NotNull(message = "Điểm đạt không được để trống!")
    @DecimalMin(value = "0.0", message = "Điểm đạt tối thiểu là 0.0")
    @DecimalMax(value = "10.0", message = "Điểm đạt tối đa là 10.0")
    @Builder.Default
    private Double passScore = 5.0;

    @Builder.Default
    private boolean shuffleQuestions = true;

    @Builder.Default
    private boolean shuffleOptions = true;
}
