package com.exam.aiquiz.repository;

import com.exam.aiquiz.entity.ExamAttempt;
import com.exam.aiquiz.enums.AttemptStatus;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface ExamAttemptRepository extends JpaRepository<ExamAttempt, Long> {
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT a FROM ExamAttempt a WHERE a.id = :id")
    Optional<ExamAttempt> findByIdForUpdate(@Param("id") Long id);

    List<ExamAttempt> findByStudent_IdOrderByStartedAtDesc(Long studentId);
    List<ExamAttempt> findByExam_Id(Long examId);
    List<ExamAttempt> findByExam_IdOrderByStartedAtDesc(Long examId);
    List<ExamAttempt> findByExam_IdAndStudent_Id(Long examId, Long studentId);
    Optional<ExamAttempt> findFirstByExam_IdAndStudent_IdOrderByStartedAtDesc(Long examId, Long studentId);
    Optional<ExamAttempt> findByIdAndStudent_Id(Long id, Long studentId);
    Optional<ExamAttempt> findFirstByExam_IdAndStudent_IdAndStatus(Long examId, Long studentId, AttemptStatus status);
    List<ExamAttempt> findByStudent_IdAndStatus(Long studentId, AttemptStatus status);
    Optional<ExamAttempt> findByAttemptLockKey(String attemptLockKey);
    long countByExam_Id(Long examId);
    long countByExam_IdAndStatus(Long examId, AttemptStatus status);
}
