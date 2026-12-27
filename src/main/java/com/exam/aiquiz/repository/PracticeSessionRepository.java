package com.exam.aiquiz.repository;

import com.exam.aiquiz.entity.PracticeSession;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface PracticeSessionRepository extends JpaRepository<PracticeSession, Long> {
    List<PracticeSession> findByStudent_IdOrderByStartedAtDesc(Long studentId);
}
