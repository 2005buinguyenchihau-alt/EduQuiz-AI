package com.exam.aiquiz.dto;

import com.exam.aiquiz.enums.DifficultyLevel;
import com.exam.aiquiz.enums.QuestionType;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.*;

import java.util.ArrayList;
import java.util.List;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class QuestionFormDTO {

    private Long id;

    @NotNull(message = "Vui lòng chọn môn học")
    private Long subjectId;

    @NotNull(message = "Vui lòng chọn chương mục")
    private Long chapterId;

    @NotNull(message = "Vui lòng chọn loại câu hỏi")
    private QuestionType questionType;

    @NotBlank(message = "Nội dung câu hỏi không được để trống")
    @Size(max = 10000, message = "Nội dung câu hỏi tối đa 10000 ký tự")
    private String content;

    @NotNull(message = "Vui lòng chọn độ khó")
    private DifficultyLevel difficultyLevel;

    private String explanation;

    @Builder.Default
    private boolean isActive = true;

    @Builder.Default
    private boolean isShared = false;

    @NotEmpty(message = "Câu hỏi phải có ít nhất 2 đáp án lựa chọn")
    @Valid
    @Builder.Default
    private List<QuestionOptionFormDTO> options = new ArrayList<>();
}
