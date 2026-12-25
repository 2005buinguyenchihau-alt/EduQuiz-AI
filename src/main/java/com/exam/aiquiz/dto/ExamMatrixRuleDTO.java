package com.exam.aiquiz.dto;

import com.exam.aiquiz.enums.DifficultyLevel;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import lombok.*;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class ExamMatrixRuleDTO {

    private Long chapterId; // null nếu bốc toàn môn học

    @NotNull(message = "Vui lòng chọn độ khó!")
    private DifficultyLevel difficultyLevel;

    @Min(value = 1, message = "Số lượng câu hỏi phải từ 1 trở lên!")
    @Builder.Default
    private int questionCount = 1;
}
