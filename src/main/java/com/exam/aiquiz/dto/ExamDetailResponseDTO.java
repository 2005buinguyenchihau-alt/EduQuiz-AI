package com.exam.aiquiz.dto;

import com.exam.aiquiz.enums.ExamStatus;
import lombok.*;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class ExamDetailResponseDTO {

    private Long id;
    private String title;
    private String description;
    private Long subjectId;
    private String subjectCode;
    private String subjectName;
    private Integer durationMinutes;
    private LocalDateTime startTime;
    private LocalDateTime endTime;
    private Integer totalQuestions;
    private boolean shuffleQuestions;
    private Double passScore;
    private ExamStatus status;
    private String createdByName;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;

    private long attemptCount;
    private boolean canEdit;
    private boolean canPublish;
    private boolean canClose;
    private boolean canDelete;

    @Builder.Default
    private List<ExamQuestionDetailDTO> questions = new ArrayList<>();
}
