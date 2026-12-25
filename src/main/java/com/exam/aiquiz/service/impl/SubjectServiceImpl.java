package com.exam.aiquiz.service.impl;

import com.exam.aiquiz.dto.SubjectFormDTO;
import com.exam.aiquiz.entity.Subject;
import com.exam.aiquiz.entity.User;
import com.exam.aiquiz.exception.BusinessRuleException;
import com.exam.aiquiz.exception.ResourceNotFoundException;
import com.exam.aiquiz.repository.ChapterRepository;
import com.exam.aiquiz.repository.ExamRepository;
import com.exam.aiquiz.repository.SubjectRepository;
import com.exam.aiquiz.repository.UserRepository;
import com.exam.aiquiz.service.SubjectService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@RequiredArgsConstructor
@Slf4j
@Transactional(readOnly = true)
public class SubjectServiceImpl implements SubjectService {

    private final SubjectRepository subjectRepository;
    private final ChapterRepository chapterRepository;
    private final ExamRepository examRepository;
    private final UserRepository userRepository;

    @Override
    public List<Subject> getSubjectsByTeacher(Long teacherId) {
        if (teacherId == null) {
            return List.of();
        }
        return subjectRepository.findByTeacher_IdOrderByCreatedAtDesc(teacherId);
    }

    @Override
    public Subject getSubjectByIdAndTeacher(Long id, Long teacherId) {
        Subject subject = subjectRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Không tìm thấy môn học với ID: " + id));

        if (subject.getTeacher() == null || !subject.getTeacher().getId().equals(teacherId)) {
            log.warn("Truy cập trái phép: Giảng viên ID {} cố gắng truy cập môn học ID {} của giảng viên khác",
                    teacherId, id);
            throw new AccessDeniedException("Bạn không có quyền truy cập hoặc quản lý môn học này!");
        }

        return subject;
    }

    @Override
    @Transactional
    public Subject createSubject(SubjectFormDTO dto, Long teacherId) {
        String cleanCode = dto.getSubjectCode().trim().toUpperCase();
        if (subjectRepository.existsBySubjectCode(cleanCode)) {
            throw new BusinessRuleException("Mã môn học '" + cleanCode + "' đã tồn tại trên hệ thống. Vui lòng chọn mã khác!");
        }

        User teacher = userRepository.findById(teacherId)
                .orElseThrow(() -> new ResourceNotFoundException("Không tìm thấy thông tin giảng viên!"));

        Subject subject = Subject.builder()
                .subjectCode(cleanCode)
                .subjectName(dto.getSubjectName().trim())
                .description(dto.getDescription() != null ? dto.getDescription().trim() : null)
                .creditHours(dto.getCreditHours())
                .teacher(teacher)
                .build();

        Subject saved = subjectRepository.save(subject);
        log.info("Giảng viên {} tạo mới môn học: {} ({})", teacher.getUsername(), saved.getSubjectName(), saved.getSubjectCode());
        return saved;
    }

    @Override
    @Transactional
    public Subject updateSubject(Long id, SubjectFormDTO dto, Long teacherId) {
        Subject subject = getSubjectByIdAndTeacher(id, teacherId);

        String cleanCode = dto.getSubjectCode().trim().toUpperCase();
        if (subjectRepository.existsBySubjectCodeAndIdNot(cleanCode, id)) {
            throw new BusinessRuleException("Mã môn học '" + cleanCode + "' đã được sử dụng bởi môn học khác!");
        }

        subject.setSubjectCode(cleanCode);
        subject.setSubjectName(dto.getSubjectName().trim());
        subject.setDescription(dto.getDescription() != null ? dto.getDescription().trim() : null);
        subject.setCreditHours(dto.getCreditHours());

        Subject updated = subjectRepository.save(subject);
        log.info("Giảng viên ID {} cập nhật môn học ID {}: {}", teacherId, id, updated.getSubjectName());
        return updated;
    }

    @Override
    @Transactional
    public void deleteSubject(Long id, Long teacherId) {
        Subject subject = getSubjectByIdAndTeacher(id, teacherId);

        long chapterCount = chapterRepository.countBySubject_Id(id);
        if (chapterCount > 0) {
            throw new BusinessRuleException("Không thể xóa môn học '" + subject.getSubjectName()
                    + "' vì đang có " + chapterCount + " chương học liên kết. Vui lòng xóa các chương trước!");
        }

        long examCount = examRepository.countBySubject_Id(id);
        if (examCount > 0) {
            throw new BusinessRuleException("Không thể xóa môn học '" + subject.getSubjectName()
                    + "' vì đang có " + examCount + " đề thi liên kết. Vui lòng xử lý các đề thi trước!");
        }

        subjectRepository.delete(subject);
        log.info("Giảng viên ID {} đã xóa môn học ID {}: {}", teacherId, id, subject.getSubjectName());
    }

    @Override
    public long countSubjectsByTeacher(Long teacherId) {
        if (teacherId == null) {
            return 0L;
        }
        return subjectRepository.countByTeacher_Id(teacherId);
    }

    @Override
    public boolean isSubjectOwner(Long subjectId, Long teacherId) {
        if (subjectId == null || teacherId == null) {
            return false;
        }
        return subjectRepository.findByIdAndTeacher_Id(subjectId, teacherId).isPresent();
    }
}
