package com.exam.aiquiz.repository;

import com.exam.aiquiz.entity.Exam;
import com.exam.aiquiz.enums.ExamStatus;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface ExamRepository extends JpaRepository<Exam, Long>, JpaSpecificationExecutor<Exam> {
    List<Exam> findBySubject_Id(Long subjectId);
    long countBySubject_Id(Long subjectId);
    List<Exam> findByStatus(ExamStatus status);
    List<Exam> findByCreatedBy_Id(Long teacherId);
    long countByCreatedBy_Id(Long teacherId);
    Optional<Exam> findByIdAndCreatedBy_Id(Long id, Long teacherId);
    List<Exam> findAllByOrderByCreatedAtDesc();
}
