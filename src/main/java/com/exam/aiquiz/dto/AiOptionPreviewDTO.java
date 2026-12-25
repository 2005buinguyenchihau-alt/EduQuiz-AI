package com.exam.aiquiz.dto;

import com.exam.aiquiz.enums.OptionLabel;
import com.fasterxml.jackson.annotation.JsonAlias;
import lombok.*;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class AiOptionPreviewDTO {

    private OptionLabel optionLabel;

    @JsonAlias({"content", "optionContent"})
    private String optionContent;

    @Builder.Default
    private boolean isCorrect = false;

    // Helper compatibility methods
    public String getContent() {
        return optionContent;
    }

    public void setContent(String content) {
        this.optionContent = content;
    }

    public boolean isCorrect() {
        return isCorrect;
    }

    public boolean getIsCorrect() {
        return isCorrect;
    }

    public void setIsCorrect(boolean isCorrect) {
        this.isCorrect = isCorrect;
    }

    public void setCorrect(boolean isCorrect) {
        this.isCorrect = isCorrect;
    }
}
