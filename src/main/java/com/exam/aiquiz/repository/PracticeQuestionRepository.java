package com.exam.aiquiz.repository;

import com.exam.aiquiz.entity.Question;
import com.exam.aiquiz.enums.DifficultyLevel;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface PracticeQuestionRepository extends JpaRepository<Question, Long> {

    @Query("""
        SELECT q.subject.id, q.subject.subjectCode, q.subject.subjectName, COUNT(q.id)
        FROM Question q
        WHERE q.isActive = true
          AND NOT EXISTS (
              SELECT 1 FROM ExamQuestion eq
              WHERE eq.question.id = q.id
                AND eq.exam.status = com.exam.aiquiz.enums.ExamStatus.PUBLISHED
          )
          AND NOT EXISTS (
              SELECT 1 FROM ExamVariantQuestion evq
              WHERE evq.question.id = q.id
                AND evq.variant.exam.status = com.exam.aiquiz.enums.ExamStatus.PUBLISHED
          )
        GROUP BY q.subject.id, q.subject.subjectCode, q.subject.subjectName
        ORDER BY q.subject.subjectName ASC
        """)
    List<Object[]> findAvailableSubjectCounts();

    @Query("""
        SELECT q.chapter.id, q.chapter.chapterNumber, q.chapter.chapterTitle, COUNT(q.id)
        FROM Question q
        WHERE q.isActive = true
          AND q.subject.id = :subjectId
          AND NOT EXISTS (
              SELECT 1 FROM ExamQuestion eq
              WHERE eq.question.id = q.id
                AND eq.exam.status = com.exam.aiquiz.enums.ExamStatus.PUBLISHED
          )
          AND NOT EXISTS (
              SELECT 1 FROM ExamVariantQuestion evq
              WHERE evq.question.id = q.id
                AND evq.variant.exam.status = com.exam.aiquiz.enums.ExamStatus.PUBLISHED
          )
        GROUP BY q.chapter.id, q.chapter.chapterNumber, q.chapter.chapterTitle
        ORDER BY q.chapter.chapterNumber ASC
        """)
    List<Object[]> findAvailableChapterCountsBySubject(@Param("subjectId") Long subjectId);

    @Query("""
        SELECT q.chapter.id, q.chapter.chapterNumber, q.chapter.chapterTitle, COUNT(q.id)
        FROM Question q
        WHERE q.isActive = true
          AND q.subject.id = :subjectId
          AND q.difficultyLevel = :difficulty
          AND NOT EXISTS (
              SELECT 1 FROM ExamQuestion eq
              WHERE eq.question.id = q.id
                AND eq.exam.status = com.exam.aiquiz.enums.ExamStatus.PUBLISHED
          )
          AND NOT EXISTS (
              SELECT 1 FROM ExamVariantQuestion evq
              WHERE evq.question.id = q.id
                AND evq.variant.exam.status = com.exam.aiquiz.enums.ExamStatus.PUBLISHED
          )
        GROUP BY q.chapter.id, q.chapter.chapterNumber, q.chapter.chapterTitle
        ORDER BY q.chapter.chapterNumber ASC
        """)
    List<Object[]> findAvailableChapterCountsBySubjectAndDifficulty(@Param("subjectId") Long subjectId,
                                                                    @Param("difficulty") DifficultyLevel difficulty);

    default List<Object[]> findAvailableChapterCounts(Long subjectId, DifficultyLevel difficulty) {
        if (difficulty != null) {
            return findAvailableChapterCountsBySubjectAndDifficulty(subjectId, difficulty);
        }
        return findAvailableChapterCountsBySubject(subjectId);
    }

    @Query("""
        SELECT DISTINCT q
        FROM Question q
        WHERE q.isActive = true
          AND q.subject.id = :subjectId
          AND NOT EXISTS (
              SELECT 1 FROM ExamQuestion eq
              WHERE eq.question.id = q.id
                AND eq.exam.status = com.exam.aiquiz.enums.ExamStatus.PUBLISHED
          )
          AND NOT EXISTS (
              SELECT 1 FROM ExamVariantQuestion evq
              WHERE evq.question.id = q.id
                AND evq.variant.exam.status = com.exam.aiquiz.enums.ExamStatus.PUBLISHED
          )
        """)
    List<Question> findEligibleBySubject(@Param("subjectId") Long subjectId);

    @Query("""
        SELECT DISTINCT q
        FROM Question q
        WHERE q.isActive = true
          AND q.subject.id = :subjectId
          AND q.difficultyLevel = :difficulty
          AND NOT EXISTS (
              SELECT 1 FROM ExamQuestion eq
              WHERE eq.question.id = q.id
                AND eq.exam.status = com.exam.aiquiz.enums.ExamStatus.PUBLISHED
          )
          AND NOT EXISTS (
              SELECT 1 FROM ExamVariantQuestion evq
              WHERE evq.question.id = q.id
                AND evq.variant.exam.status = com.exam.aiquiz.enums.ExamStatus.PUBLISHED
          )
        """)
    List<Question> findEligibleBySubjectAndDifficulty(@Param("subjectId") Long subjectId,
                                                      @Param("difficulty") DifficultyLevel difficulty);

    @Query("""
        SELECT DISTINCT q
        FROM Question q
        WHERE q.isActive = true
          AND q.subject.id = :subjectId
          AND q.chapter.id IN :chapterIds
          AND NOT EXISTS (
              SELECT 1 FROM ExamQuestion eq
              WHERE eq.question.id = q.id
                AND eq.exam.status = com.exam.aiquiz.enums.ExamStatus.PUBLISHED
          )
          AND NOT EXISTS (
              SELECT 1 FROM ExamVariantQuestion evq
              WHERE evq.question.id = q.id
                AND evq.variant.exam.status = com.exam.aiquiz.enums.ExamStatus.PUBLISHED
          )
        """)
    List<Question> findEligibleBySubjectAndChapters(@Param("subjectId") Long subjectId,
                                                    @Param("chapterIds") List<Long> chapterIds);

    @Query("""
        SELECT DISTINCT q
        FROM Question q
        WHERE q.isActive = true
          AND q.subject.id = :subjectId
          AND q.chapter.id IN :chapterIds
          AND q.difficultyLevel = :difficulty
          AND NOT EXISTS (
              SELECT 1 FROM ExamQuestion eq
              WHERE eq.question.id = q.id
                AND eq.exam.status = com.exam.aiquiz.enums.ExamStatus.PUBLISHED
          )
          AND NOT EXISTS (
              SELECT 1 FROM ExamVariantQuestion evq
              WHERE evq.question.id = q.id
                AND evq.variant.exam.status = com.exam.aiquiz.enums.ExamStatus.PUBLISHED
          )
        """)
    List<Question> findEligibleBySubjectAndChaptersAndDifficulty(@Param("subjectId") Long subjectId,
                                                                 @Param("chapterIds") List<Long> chapterIds,
                                                                 @Param("difficulty") DifficultyLevel difficulty);

    default List<Question> findEligibleQuestions(Long subjectId, List<Long> chapterIds, DifficultyLevel difficulty) {
        boolean hasChapters = chapterIds != null && !chapterIds.isEmpty();
        if (hasChapters && difficulty != null) {
            return findEligibleBySubjectAndChaptersAndDifficulty(subjectId, chapterIds, difficulty);
        }
        if (hasChapters) {
            return findEligibleBySubjectAndChapters(subjectId, chapterIds);
        }
        if (difficulty != null) {
            return findEligibleBySubjectAndDifficulty(subjectId, difficulty);
        }
        return findEligibleBySubject(subjectId);
    }
}
