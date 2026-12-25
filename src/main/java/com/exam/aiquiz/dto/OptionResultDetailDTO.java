package com.exam.aiquiz.dto;

import com.exam.aiquiz.enums.OptionLabel;
import lombok.*;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class OptionResultDetailDTO {
    private Long optionId;
    private OptionLabel optionLabel;
    private String optionContent;
    private boolean selectedByStudent;
    private boolean isCorrectOption;
}
