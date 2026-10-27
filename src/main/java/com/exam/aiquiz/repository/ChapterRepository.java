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
    long countBySubject_Id(Long subjectId);
}
