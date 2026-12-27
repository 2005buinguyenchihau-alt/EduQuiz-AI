package com.exam.aiquiz.repository;

import com.exam.aiquiz.entity.AttemptAnswer;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.Collection;
import java.util.List;
import java.util.Optional;

@Repository
public interface AttemptAnswerRepository extends JpaRepository<AttemptAnswer, Long> {
    List<AttemptAnswer> findByAttempt_Id(Long attemptId);
    List<AttemptAnswer> findByAttempt_IdIn(Collection<Long> attemptIds);
    List<AttemptAnswer> findByAttempt_IdAndQuestion_Id(Long attemptId, Long questionId);
    Optional<AttemptAnswer> findByAttempt_IdAndQuestion_IdAndSelectedOption_Id(Long attemptId, Long questionId, Long selectedOptionId);
    void deleteByAttempt_IdAndQuestion_Id(Long attemptId, Long questionId);
    long countByAttempt_IdAndIsCorrectTrue(Long attemptId);
    long countByQuestion_Id(Long questionId);
    boolean existsByQuestion_Id(Long questionId);

    @Query("SELECT a.attempt.id, COUNT(DISTINCT a.question.id) FROM AttemptAnswer a WHERE a.attempt.id IN :attemptIds GROUP BY a.attempt.id")
    List<Object[]> countDistinctAnsweredQuestionsByAttemptIds(@Param("attemptIds") Collection<Long> attemptIds);
}
