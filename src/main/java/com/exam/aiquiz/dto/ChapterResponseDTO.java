package com.exam.aiquiz.dto;

import com.exam.aiquiz.entity.Chapter;

public record ChapterResponseDTO(
        Long id,
        Integer chapterNumber,
        String chapterTitle,
        String description,
        Long subjectId,
        String subjectName,
        long questionCount
) {
    public static ChapterResponseDTO fromEntity(Chapter chapter, long questionCount) {
        if (chapter == null) {
            return null;
        }
        return new ChapterResponseDTO(
                chapter.getId(),
                chapter.getChapterNumber(),
                chapter.getChapterTitle(),
                chapter.getDescription(),
                chapter.getSubject() != null ? chapter.getSubject().getId() : null,
                chapter.getSubject() != null ? chapter.getSubject().getSubjectName() : null,
                questionCount
        );
    }
}
