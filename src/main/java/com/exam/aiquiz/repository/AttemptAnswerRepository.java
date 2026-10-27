package com.exam.aiquiz.repository;

import com.exam.aiquiz.entity.AttemptAnswer;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface AttemptAnswerRepository extends JpaRepository<AttemptAnswer, Long> {
    List<AttemptAnswer> findByAttempt_Id(Long attemptId);
    Optional<AttemptAnswer> findByAttempt_IdAndQuestion_Id(Long attemptId, Long questionId);
    long countByAttempt_IdAndIsCorrectTrue(Long attemptId);
}
