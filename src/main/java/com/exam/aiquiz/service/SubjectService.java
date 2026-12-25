package com.exam.aiquiz.service;

import com.exam.aiquiz.dto.SubjectFormDTO;
import com.exam.aiquiz.entity.Subject;

import java.util.List;

public interface SubjectService {
    List<Subject> getSubjectsByTeacher(Long teacherId);
    Subject getSubjectByIdAndTeacher(Long id, Long teacherId);
    Subject createSubject(SubjectFormDTO dto, Long teacherId);
    Subject updateSubject(Long id, SubjectFormDTO dto, Long teacherId);
    void deleteSubject(Long id, Long teacherId);
    long countSubjectsByTeacher(Long teacherId);
    boolean isSubjectOwner(Long subjectId, Long teacherId);
}
