package com.exam.aiquiz.repository;

import com.exam.aiquiz.entity.PracticeSessionAnswer;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface PracticeSessionAnswerRepository extends JpaRepository<PracticeSessionAnswer, Long> {
    List<PracticeSessionAnswer> findBySession_Id(Long sessionId);
    void deleteBySession_Id(Long sessionId);
}
