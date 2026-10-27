package com.exam.aiquiz.repository;

import com.exam.aiquiz.entity.Exam;
import com.exam.aiquiz.enums.ExamStatus;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface ExamRepository extends JpaRepository<Exam, Long> {
    List<Exam> findBySubject_Id(Long subjectId);
    List<Exam> findByStatus(ExamStatus status);
    List<Exam> findByCreatedBy_Id(Long teacherId);
    List<Exam> findAllByOrderByCreatedAtDesc();
}
