package com.exam.aiquiz.dto;

import com.exam.aiquiz.enums.OptionLabel;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.*;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class QuestionOptionFormDTO {

    private Long id;

    @NotNull(message = "Nhãn đáp án không được để trống")
    private OptionLabel optionLabel;

    @NotBlank(message = "Nội dung đáp án không được để trống")
    @Size(max = 2000, message = "Nội dung đáp án tối đa 2000 ký tự")
    private String content;

    @Builder.Default
    private boolean isCorrect = false;

    public boolean isCorrect() {
        return isCorrect;
    }

    public void setCorrect(boolean correct) {
        this.isCorrect = correct;
    }

    public boolean getIsCorrect() {
        return isCorrect;
    }

    public void setIsCorrect(boolean isCorrect) {
        this.isCorrect = isCorrect;
    }
}
