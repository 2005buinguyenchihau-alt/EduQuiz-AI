package com.exam.aiquiz.repository;

import com.exam.aiquiz.entity.ExamVariantQuestion;
import com.exam.aiquiz.enums.ExamStatus;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.Collection;
import java.util.List;
import java.util.Optional;

@Repository
public interface ExamVariantQuestionRepository extends JpaRepository<ExamVariantQuestion, Long> {
    List<ExamVariantQuestion> findByVariant_IdOrderByQuestionOrderAsc(Long variantId);
    List<ExamVariantQuestion> findByVariant_IdInOrderByQuestionOrderAsc(Collection<Long> variantIds);
    Optional<ExamVariantQuestion> findByVariant_IdAndQuestion_Id(Long variantId, Long questionId);
    boolean existsByVariant_IdAndQuestion_Id(Long variantId, Long questionId);
    long countByVariant_Id(Long variantId);
    void deleteByVariant_Id(Long variantId);

    boolean existsByQuestion_Id(Long questionId);
    long countByQuestion_Id(Long questionId);

    @Query("SELECT DISTINCT evq.variant.exam.status FROM ExamVariantQuestion evq WHERE evq.question.id = :questionId")
    List<ExamStatus> findExamStatusesByQuestionId(@Param("questionId") Long questionId);

    @Query("SELECT COUNT(DISTINCT evq.variant.exam.id) FROM ExamVariantQuestion evq WHERE evq.question.id = :questionId")
    long countDistinctExamsByQuestionId(@Param("questionId") Long questionId);

    @Query("SELECT COUNT(DISTINCT evq.question.id) FROM ExamVariantQuestion evq WHERE evq.question.createdBy.id = :teacherId")
    long countDistinctQuestionsUsedByTeacher(@Param("teacherId") Long teacherId);
}
