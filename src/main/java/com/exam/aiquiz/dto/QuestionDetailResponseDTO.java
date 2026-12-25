package com.exam.aiquiz.dto;

import com.exam.aiquiz.entity.Question;
import com.exam.aiquiz.entity.QuestionOption;
import com.exam.aiquiz.enums.DifficultyLevel;
import com.exam.aiquiz.enums.OptionLabel;
import com.exam.aiquiz.enums.QuestionType;
import lombok.*;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class QuestionDetailResponseDTO {

    private Long id;
    private String content;
    private QuestionType questionType;
    private DifficultyLevel difficultyLevel;
    private String explanation;
    private Long subjectId;
    private String subjectName;
    private String subjectCode;
    private Long chapterId;
    private String chapterTitle;
    private int chapterNumber;
    private boolean isActive;
    private boolean isAiGenerated;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
    private String creatorName;

    private boolean canEdit;
    private boolean canDelete;
    private long examUsageCount;
    private long studentAttemptCount;

    @Builder.Default
    private List<OptionDetailDTO> options = new ArrayList<>();

    @Getter
    @Setter
    @NoArgsConstructor
    @AllArgsConstructor
    @Builder
    public static class OptionDetailDTO {
        private Long id;
        private OptionLabel optionLabel;
        private String content;
        private boolean isCorrect;

        public static OptionDetailDTO fromEntity(QuestionOption opt) {
            return OptionDetailDTO.builder()
                    .id(opt.getId())
                    .optionLabel(opt.getOptionLabel())
                    .content(opt.getContent())
                    .isCorrect(opt.isCorrect())
                    .build();
        }
    }

    public static QuestionDetailResponseDTO fromEntity(Question q, boolean canEdit, boolean canDelete, long examUsageCount, long studentAttemptCount) {
        List<OptionDetailDTO> optionDTOs = q.getOptions() != null
                ? q.getOptions().stream().map(OptionDetailDTO::fromEntity).toList()
                : List.of();

        return QuestionDetailResponseDTO.builder()
                .id(q.getId())
                .content(q.getContent())
                .questionType(q.getQuestionType())
                .difficultyLevel(q.getDifficultyLevel())
                .explanation(q.getExplanation())
                .subjectId(q.getSubject() != null ? q.getSubject().getId() : (q.getChapter() != null && q.getChapter().getSubject() != null ? q.getChapter().getSubject().getId() : null))
                .subjectName(q.getSubject() != null ? q.getSubject().getSubjectName() : (q.getChapter() != null && q.getChapter().getSubject() != null ? q.getChapter().getSubject().getSubjectName() : ""))
                .subjectCode(q.getSubject() != null ? q.getSubject().getSubjectCode() : (q.getChapter() != null && q.getChapter().getSubject() != null ? q.getChapter().getSubject().getSubjectCode() : ""))
                .chapterId(q.getChapter() != null ? q.getChapter().getId() : null)
                .chapterTitle(q.getChapter() != null ? q.getChapter().getChapterTitle() : "")
                .chapterNumber(q.getChapter() != null ? q.getChapter().getChapterNumber() : 0)
                .isActive(q.isActive())
                .isAiGenerated(q.isAiGenerated())
                .createdAt(q.getCreatedAt())
                .updatedAt(q.getUpdatedAt())
                .creatorName(q.getCreatedBy() != null ? q.getCreatedBy().getFullName() : "")
                .canEdit(canEdit)
                .canDelete(canDelete)
                .examUsageCount(examUsageCount)
                .studentAttemptCount(studentAttemptCount)
                .options(optionDTOs)
                .build();
    }
}
