package com.exam.aiquiz.repository;

import com.exam.aiquiz.entity.ExamVariant;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface ExamVariantRepository extends JpaRepository<ExamVariant, Long> {
    List<ExamVariant> findByExam_IdOrderByVariantCodeAsc(Long examId);
    Optional<ExamVariant> findByExam_IdAndVariantCode(Long examId, String variantCode);
    long countByExam_Id(Long examId);
    void deleteByExam_Id(Long examId);
}
