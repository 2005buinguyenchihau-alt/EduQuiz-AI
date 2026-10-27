package com.exam.aiquiz.repository;

import com.exam.aiquiz.entity.ExamQuestion;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface ExamQuestionRepository extends JpaRepository<ExamQuestion, Long> {
    List<ExamQuestion> findByExam_IdOrderByQuestionOrderAsc(Long examId);
    Optional<ExamQuestion> findByExam_IdAndQuestion_Id(Long examId, Long questionId);
    void deleteByExam_Id(Long examId);
}
