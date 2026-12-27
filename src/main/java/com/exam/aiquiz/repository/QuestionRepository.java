package com.exam.aiquiz.repository;

import com.exam.aiquiz.entity.Question;
import com.exam.aiquiz.entity.Subject;
import com.exam.aiquiz.enums.DifficultyLevel;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface QuestionRepository extends JpaRepository<Question, Long>, JpaSpecificationExecutor<Question> {
    List<Question> findByChapter_Id(Long chapterId);
    List<Question> findByChapter_Subject_Id(Long subjectId);
    List<Question> findBySubject_Id(Long subjectId);
    List<Question> findBySubject_IdAndIsActiveTrue(Long subjectId);
    List<Question> findByChapter_IdAndIsActiveTrue(Long chapterId);
    List<Question> findByChapter_IdAndDifficultyLevel(Long chapterId, DifficultyLevel difficultyLevel);
    List<Question> findByChapter_IdAndDifficultyLevelAndIsActiveTrue(Long chapterId, DifficultyLevel difficultyLevel);
    List<Question> findBySubject_IdAndDifficultyLevelAndIsActiveTrue(Long subjectId, DifficultyLevel difficultyLevel);
    long countByChapter_Id(Long chapterId);
    long countBySubject_Id(Long subjectId);
    long countByCreatedBy_Id(Long teacherId);
    long countByCreatedBy_IdAndIsActiveTrue(Long teacherId);
    long countByCreatedBy_IdAndIsAiGeneratedTrue(Long teacherId);
    long countByCreatedBy_IdAndIsSharedTrue(Long teacherId);
    long countByIsSharedTrueAndIsActiveTrue();
    long countByIsAiGeneratedTrue();
    long countByChapter_IdAndDifficultyLevelAndIsActiveTrue(Long chapterId, DifficultyLevel difficultyLevel);
    long countBySubject_IdAndDifficultyLevelAndIsActiveTrue(Long subjectId, DifficultyLevel difficultyLevel);

    Page<Question> findByChapter_Subject_Id(Long subjectId, Pageable pageable);
    Page<Question> findBySubject_Id(Long subjectId, Pageable pageable);
    Page<Question> findByChapter_Id(Long chapterId, Pageable pageable);
    Page<Question> findByDifficultyLevel(DifficultyLevel difficultyLevel, Pageable pageable);

    @Query("SELECT q FROM Question q WHERE q.chapter.id = :chapterId AND q.difficultyLevel = :level AND q.isActive = true ORDER BY function('RAND')")
    List<Question> findRandomByChapterAndDifficulty(@Param("chapterId") Long chapterId,
                                                    @Param("level") DifficultyLevel level,
                                                    Pageable pageable);

    @Query("SELECT q FROM Question q WHERE q.isShared = true AND q.isActive = true ORDER BY q.createdAt DESC")
    List<Question> findAllSharedActiveQuestions();

    @Query("SELECT DISTINCT s FROM Question q JOIN q.subject s WHERE q.isShared = true AND q.isActive = true ORDER BY s.subjectName ASC")
    List<Subject> findDistinctSubjectsWithSharedActiveQuestions();

    @Query("SELECT q FROM Question q WHERE q.isActive = true AND (q.subject.id = :subjectId OR q.isShared = true) ORDER BY q.createdAt DESC")
    List<Question> findReusableQuestionsForExam(@Param("subjectId") Long subjectId);
}
