package com.exam.aiquiz.dto;

import com.exam.aiquiz.enums.OptionLabel;
import lombok.*;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class PracticeOptionTakeDTO {
    private Long optionId;
    private OptionLabel optionLabel;
    private String optionContent;
}
