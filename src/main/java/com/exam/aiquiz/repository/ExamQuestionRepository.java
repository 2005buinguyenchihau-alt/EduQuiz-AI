package com.exam.aiquiz.repository;

import com.exam.aiquiz.entity.ExamQuestion;
import com.exam.aiquiz.enums.ExamStatus;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.Collection;
import java.util.List;
import java.util.Optional;

@Repository
public interface ExamQuestionRepository extends JpaRepository<ExamQuestion, Long> {
    List<ExamQuestion> findByExam_IdOrderByQuestionOrderAsc(Long examId);
    List<ExamQuestion> findByExam_IdInOrderByQuestionOrderAsc(Collection<Long> examIds);
    Optional<ExamQuestion> findByExam_IdAndQuestion_Id(Long examId, Long questionId);
    boolean existsByExam_IdAndQuestion_Id(Long examId, Long questionId);
    void deleteByExam_Id(Long examId);
    void deleteByExam_IdAndQuestion_Id(Long examId, Long questionId);
    long countByExam_Id(Long examId);
    long countByQuestion_Id(Long questionId);
    boolean existsByQuestion_Id(Long questionId);

    @Query("SELECT COUNT(eq) FROM ExamQuestion eq WHERE eq.question.id = :questionId AND eq.exam.status IN (:statuses)")
    long countByQuestionIdAndExamStatusIn(@Param("questionId") Long questionId, @Param("statuses") List<ExamStatus> statuses);

    @Query("SELECT DISTINCT eq.exam.status FROM ExamQuestion eq WHERE eq.question.id = :questionId")
    List<ExamStatus> findExamStatusesByQuestionId(@Param("questionId") Long questionId);

    @Query("SELECT COUNT(DISTINCT eq.question.id) FROM ExamQuestion eq WHERE eq.question.createdBy.id = :teacherId")
    long countDistinctQuestionsUsedByTeacher(@Param("teacherId") Long teacherId);
}
