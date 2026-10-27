package com.exam.aiquiz.repository;

import com.exam.aiquiz.entity.Question;
import com.exam.aiquiz.enums.DifficultyLevel;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface QuestionRepository extends JpaRepository<Question, Long> {
    List<Question> findByChapter_Id(Long chapterId);
    List<Question> findByChapter_Subject_Id(Long subjectId);
    List<Question> findByChapter_IdAndDifficultyLevel(Long chapterId, DifficultyLevel difficultyLevel);
    long countByChapter_Id(Long chapterId);

    Page<Question> findByChapter_Subject_Id(Long subjectId, Pageable pageable);
    Page<Question> findByChapter_Id(Long chapterId, Pageable pageable);
    Page<Question> findByDifficultyLevel(DifficultyLevel difficultyLevel, Pageable pageable);

    @Query("SELECT q FROM Question q WHERE q.chapter.id = :chapterId AND q.difficultyLevel = :level AND q.isActive = true ORDER BY function('RAND')")
    List<Question> findRandomByChapterAndDifficulty(@Param("chapterId") Long chapterId,
                                                    @Param("level") DifficultyLevel level,
                                                    Pageable pageable);
}
