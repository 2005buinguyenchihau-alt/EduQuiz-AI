package com.exam.aiquiz.service;

import com.exam.aiquiz.dto.ChapterFormDTO;
import com.exam.aiquiz.dto.ChapterResponseDTO;
import com.exam.aiquiz.entity.Chapter;

import java.util.List;

public interface ChapterService {
    List<ChapterResponseDTO> getChaptersBySubject(Long subjectId, Long teacherId);
    Chapter getChapterByIdAndTeacher(Long id, Long teacherId);
    Chapter createChapter(ChapterFormDTO dto, Long teacherId);
    Chapter updateChapter(Long id, ChapterFormDTO dto, Long teacherId);
    void deleteChapter(Long id, Long teacherId);
}
