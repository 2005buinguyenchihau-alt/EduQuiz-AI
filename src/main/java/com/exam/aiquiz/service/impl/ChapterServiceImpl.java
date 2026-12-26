package com.exam.aiquiz.service.impl;

import com.exam.aiquiz.dto.ChapterFormDTO;
import com.exam.aiquiz.dto.ChapterResponseDTO;
import com.exam.aiquiz.entity.Chapter;
import com.exam.aiquiz.entity.Subject;
import com.exam.aiquiz.exception.BusinessRuleException;
import com.exam.aiquiz.exception.ResourceNotFoundException;
import com.exam.aiquiz.repository.ChapterRepository;
import com.exam.aiquiz.repository.QuestionRepository;
import com.exam.aiquiz.service.ChapterService;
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
public class ChapterServiceImpl implements ChapterService {

    private final ChapterRepository chapterRepository;
    private final QuestionRepository questionRepository;
    private final SubjectService subjectService;

    @Override
    public List<ChapterResponseDTO> getChaptersBySubject(Long subjectId, Long teacherId) {
        // Kiểm tra quyền sở hữu môn học trước
        Subject subject = subjectService.getSubjectByIdAndTeacher(subjectId, teacherId);

        List<Chapter> chapters = chapterRepository.findBySubject_IdOrderByChapterNumberAsc(subjectId);
        return chapters.stream()
                .map(ch -> {
                    long questionCount = questionRepository.countByChapter_Id(ch.getId());
                    return ChapterResponseDTO.fromEntity(ch, questionCount);
                })
                .toList();
    }

    @Override
    public Chapter getChapterByIdAndTeacher(Long id, Long teacherId) {
        Chapter chapter = chapterRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Không tìm thấy chương học với ID: " + id));

        Subject subject = chapter.getSubject();
        if (subject == null || subject.getTeacher() == null || !subject.getTeacher().getId().equals(teacherId)) {
            log.warn("Truy cập trái phép: Giảng viên ID {} cố gắng truy cập chương học ID {} thuộc môn học của người khác",
                    teacherId, id);
            throw new AccessDeniedException("Bạn không có quyền truy cập hoặc quản lý chương học này!");
        }

        return chapter;
    }

    @Override
    @Transactional
    public Chapter createChapter(ChapterFormDTO dto, Long teacherId) {
        Subject subject = subjectService.getSubjectByIdAndTeacher(dto.getSubjectId(), teacherId);

        if (chapterRepository.existsBySubject_IdAndChapterNumber(dto.getSubjectId(), dto.getChapterNumber())) {
            throw new BusinessRuleException("Chương số " + dto.getChapterNumber() + " đã tồn tại trong môn học '"
                    + subject.getSubjectName() + "'. Vui lòng chọn số thứ tự khác!");
        }

        Chapter chapter = Chapter.builder()
                .chapterNumber(dto.getChapterNumber())
                .chapterTitle(dto.getChapterTitle().trim())
                .description(dto.getDescription() != null ? dto.getDescription().trim() : null)
                .subject(subject)
                .build();

        Chapter saved = chapterRepository.save(chapter);
        log.info("Giảng viên ID {} tạo mới Chương {} cho môn {}: {}",
                teacherId, saved.getChapterNumber(), subject.getSubjectCode(), saved.getChapterTitle());
        return saved;
    }

    @Override
    @Transactional
    public Chapter updateChapter(Long id, ChapterFormDTO dto, Long teacherId) {
        Chapter chapter = getChapterByIdAndTeacher(id, teacherId);

        // Kiểm tra nếu chuyển chương sang môn học khác: chặn nếu đã có câu hỏi liên kết để không làm lệch Question.subject
        if (!chapter.getSubject().getId().equals(dto.getSubjectId())) {
            long questionCount = questionRepository.countByChapter_Id(id);
            if (questionCount > 0) {
                throw new BusinessRuleException("Không thể chuyển chương đang có " + questionCount
                        + " câu hỏi sang môn học khác!");
            }
            Subject newSubject = subjectService.getSubjectByIdAndTeacher(dto.getSubjectId(), teacherId);
            chapter.setSubject(newSubject);
        }

        // Kiểm tra trùng số thứ tự chương trong môn học đích
        if (chapterRepository.existsBySubject_IdAndChapterNumberAndIdNot(dto.getSubjectId(), dto.getChapterNumber(), id)) {
            throw new BusinessRuleException("Chương số " + dto.getChapterNumber() + " đã tồn tại trong môn học này!");
        }

        chapter.setChapterNumber(dto.getChapterNumber());
        chapter.setChapterTitle(dto.getChapterTitle().trim());
        chapter.setDescription(dto.getDescription() != null ? dto.getDescription().trim() : null);

        Chapter updated = chapterRepository.save(chapter);
        log.info("Giảng viên ID {} cập nhật Chương ID {}: {}", teacherId, id, updated.getChapterTitle());
        return updated;
    }

    @Override
    @Transactional
    public void deleteChapter(Long id, Long teacherId) {
        Chapter chapter = getChapterByIdAndTeacher(id, teacherId);

        long questionCount = questionRepository.countByChapter_Id(id);
        if (questionCount > 0) {
            throw new BusinessRuleException("Không thể xóa chương '" + chapter.getChapterTitle()
                    + "' vì đang có " + questionCount + " câu hỏi liên kết. Vui lòng xử lý câu hỏi trước!");
        }

        chapterRepository.delete(chapter);
        log.info("Giảng viên ID {} đã xóa chương ID {}: {}", teacherId, id, chapter.getChapterTitle());
    }
}
