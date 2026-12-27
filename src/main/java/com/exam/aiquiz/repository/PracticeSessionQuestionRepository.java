package com.exam.aiquiz.repository;

import com.exam.aiquiz.entity.PracticeSessionQuestion;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface PracticeSessionQuestionRepository extends JpaRepository<PracticeSessionQuestion, Long> {
    List<PracticeSessionQuestion> findBySession_IdOrderByQuestionOrderAsc(Long sessionId);
}
