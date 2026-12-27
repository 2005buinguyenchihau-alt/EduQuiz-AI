package com.exam.aiquiz.dto;

import com.exam.aiquiz.enums.DifficultyLevel;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import lombok.*;

import java.util.ArrayList;
import java.util.List;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class PracticeConfigRequestDTO {

    @NotNull(message = "Vui lòng chọn môn học để luyện tập!")
    private Long subjectId;

    @Builder.Default
    private List<Long> chapterIds = new ArrayList<>();

    private DifficultyLevel difficulty;

    @NotNull(message = "Vui lòng nhập số lượng câu hỏi!")
    @Min(value = 1, message = "Số lượng câu hỏi phải từ 1 đến 50!")
    @Max(value = 50, message = "Số lượng câu hỏi tối đa 50 câu mỗi lượt!")
    @Builder.Default
    private Integer questionCount = 10;

    private String title;
}
