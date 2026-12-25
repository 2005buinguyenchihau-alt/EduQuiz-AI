package com.exam.aiquiz.dto;

import lombok.*;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class ScoreDistributionDTO {
    @Builder.Default
    private int range0To2 = 0; // [0 - 2)

    @Builder.Default
    private int range2To4 = 0; // [2 - 4)

    @Builder.Default
    private int range4To6 = 0; // [4 - 6)

    @Builder.Default
    private int range6To8 = 0; // [6 - 8)

    @Builder.Default
    private int range8To10 = 0; // [8 - 10]
}
