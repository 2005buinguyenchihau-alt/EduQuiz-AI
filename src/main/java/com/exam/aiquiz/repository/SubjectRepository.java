package com.exam.aiquiz.repository;

import com.exam.aiquiz.entity.Subject;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface SubjectRepository extends JpaRepository<Subject, Long> {
    Optional<Subject> findBySubjectCode(String subjectCode);
    boolean existsBySubjectCode(String subjectCode);
    boolean existsBySubjectCodeAndIdNot(String subjectCode, Long id);
    List<Subject> findByTeacher_Id(Long teacherId);
    List<Subject> findByTeacher_IdOrderByCreatedAtDesc(Long teacherId);
    Optional<Subject> findByIdAndTeacher_Id(Long id, Long teacherId);
    long countByTeacher_Id(Long teacherId);
    List<Subject> findAllByOrderByCreatedAtDesc();
}
