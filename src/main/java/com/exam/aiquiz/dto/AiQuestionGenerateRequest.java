package com.exam.aiquiz.dto;

import com.exam.aiquiz.enums.DifficultyLevel;
import com.exam.aiquiz.enums.QuestionType;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import lombok.*;
import org.springframework.web.multipart.MultipartFile;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class AiQuestionGenerateRequest {

    private MultipartFile file;

    @NotNull(message = "Vui lòng chọn môn học!")
    private Long subjectId;

    @NotNull(message = "Vui lòng chọn chương học!")
    private Long chapterId;

    @NotNull(message = "Trang bắt đầu không được để trống!")
    @Min(value = 1, message = "Trang bắt đầu phải từ trang 1 trở lên!")
    @Builder.Default
    private Integer startPage = 1;

    @NotNull(message = "Trang kết thúc không được để trống!")
    @Min(value = 1, message = "Trang kết thúc phải từ trang 1 trở lên!")
    @Builder.Default
    private Integer endPage = 1;

    @NotNull(message = "Số lượng câu hỏi không được để trống!")
    @Min(value = 1, message = "Số lượng câu hỏi tối thiểu là 1!")
    @Max(value = 20, message = "Số lượng câu hỏi tối đa là 20!")
    @Builder.Default
    private Integer numQuestions = 5;

    @NotNull(message = "Vui lòng chọn độ khó!")
    @Builder.Default
    private DifficultyLevel difficultyLevel = DifficultyLevel.MEDIUM;

    @NotNull(message = "Vui lòng chọn loại câu hỏi!")
    @Builder.Default
    private QuestionType questionType = QuestionType.SINGLE_CHOICE;
}
