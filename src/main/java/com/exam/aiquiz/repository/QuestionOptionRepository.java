package com.exam.aiquiz.repository;

import com.exam.aiquiz.entity.QuestionOption;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface QuestionOptionRepository extends JpaRepository<QuestionOption, Long> {
    List<QuestionOption> findByQuestion_Id(Long questionId);
    Optional<QuestionOption> findByQuestion_IdAndIsCorrectTrue(Long questionId);
}
