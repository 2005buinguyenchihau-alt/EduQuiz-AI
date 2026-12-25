package com.exam.aiquiz.repository;

import com.exam.aiquiz.entity.Chapter;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface ChapterRepository extends JpaRepository<Chapter, Long> {
    List<Chapter> findBySubject_IdOrderByChapterNumberAsc(Long subjectId);
    Optional<Chapter> findBySubject_IdAndChapterNumber(Long subjectId, Integer chapterNumber);
    Optional<Chapter> findByIdAndSubject_Teacher_Id(Long id, Long teacherId);
    boolean existsBySubject_IdAndChapterNumber(Long subjectId, Integer chapterNumber);
    boolean existsBySubject_IdAndChapterNumberAndIdNot(Long subjectId, Integer chapterNumber, Long id);
    long countBySubject_Id(Long subjectId);
}
