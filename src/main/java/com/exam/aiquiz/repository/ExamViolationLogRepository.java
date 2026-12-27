package com.exam.aiquiz.repository;

import com.exam.aiquiz.entity.ExamViolationLog;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.Collection;
import java.util.List;

@Repository
public interface ExamViolationLogRepository extends JpaRepository<ExamViolationLog, Long> {
    List<ExamViolationLog> findByAttempt_IdOrderByOccurredAtDesc(Long attemptId);
    List<ExamViolationLog> findByAttempt_IdInOrderByOccurredAtDesc(Collection<Long> attemptIds);
    long countByAttempt_Id(Long attemptId);
}
