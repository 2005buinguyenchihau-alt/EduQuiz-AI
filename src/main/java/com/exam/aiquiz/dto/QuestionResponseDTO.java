package com.exam.aiquiz.dto;

import com.exam.aiquiz.entity.Question;
import com.exam.aiquiz.enums.DifficultyLevel;
import com.exam.aiquiz.enums.QuestionType;
import lombok.*;

import java.time.LocalDateTime;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class QuestionResponseDTO {

    private Long id;
    private String content;
    private QuestionType questionType;
    private DifficultyLevel difficultyLevel;
    private Long subjectId;
    private String subjectName;
    private String subjectCode;
    private Long chapterId;
    private String chapterTitle;
    private int chapterNumber;
    private int optionCount;
    private boolean isActive;
    private boolean isAiGenerated;
    private boolean isShared;
    private Long creatorId;
    private String creatorName;
    private boolean owner;
    private boolean canManageStatus;
    private boolean canClone;
    private LocalDateTime createdAt;
    private boolean canEdit;
    private boolean canDelete;

    public static QuestionResponseDTO fromEntity(Question q, boolean canEdit, boolean canDelete) {
        Long ownerId = q.getCreatedBy() != null ? q.getCreatedBy().getId() : null;
        return fromEntity(q, canEdit, canDelete, ownerId);
    }

    public static QuestionResponseDTO fromEntity(Question q, boolean canEdit, boolean canDelete, Long currentTeacherId) {
        Long ownerId = q.getCreatedBy() != null ? q.getCreatedBy().getId() : null;
        boolean isOwner = currentTeacherId != null && ownerId != null && ownerId.equals(currentTeacherId);
        boolean effectiveCanEdit = isOwner && canEdit;
        boolean effectiveCanDelete = isOwner && canDelete;
        boolean effectiveCanManageStatus = isOwner;
        boolean effectiveCanClone = isOwner || (q.isShared() && q.isActive());

        return QuestionResponseDTO.builder()
                .id(q.getId())
                .content(q.getContent())
                .questionType(q.getQuestionType())
                .difficultyLevel(q.getDifficultyLevel())
                .subjectId(q.getSubject() != null ? q.getSubject().getId() : (q.getChapter() != null && q.getChapter().getSubject() != null ? q.getChapter().getSubject().getId() : null))
                .subjectName(q.getSubject() != null ? q.getSubject().getSubjectName() : (q.getChapter() != null && q.getChapter().getSubject() != null ? q.getChapter().getSubject().getSubjectName() : ""))
                .subjectCode(q.getSubject() != null ? q.getSubject().getSubjectCode() : (q.getChapter() != null && q.getChapter().getSubject() != null ? q.getChapter().getSubject().getSubjectCode() : ""))
                .chapterId(q.getChapter() != null ? q.getChapter().getId() : null)
                .chapterTitle(q.getChapter() != null ? q.getChapter().getChapterTitle() : "")
                .chapterNumber(q.getChapter() != null ? q.getChapter().getChapterNumber() : 0)
                .optionCount(q.getOptions() != null ? q.getOptions().size() : 0)
                .isActive(q.isActive())
                .isAiGenerated(q.isAiGenerated())
                .isShared(q.isShared())
                .creatorId(ownerId)
                .creatorName(q.getCreatedBy() != null ? q.getCreatedBy().getFullName() : "")
                .owner(isOwner)
                .canManageStatus(effectiveCanManageStatus)
                .canClone(effectiveCanClone)
                .createdAt(q.getCreatedAt())
                .canEdit(effectiveCanEdit)
                .canDelete(effectiveCanDelete)
                .build();
    }
}
