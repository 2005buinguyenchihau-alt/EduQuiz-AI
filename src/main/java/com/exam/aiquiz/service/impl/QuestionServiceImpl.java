package com.exam.aiquiz.service.impl;

import com.exam.aiquiz.dto.*;
import com.exam.aiquiz.entity.*;
import com.exam.aiquiz.enums.ExamStatus;
import com.exam.aiquiz.enums.QuestionType;
import com.exam.aiquiz.exception.BusinessRuleException;
import com.exam.aiquiz.exception.ResourceNotFoundException;
import com.exam.aiquiz.repository.*;
import com.exam.aiquiz.service.ChapterService;
import com.exam.aiquiz.service.QuestionService;
import com.exam.aiquiz.service.SubjectService;
import com.exam.aiquiz.specification.QuestionSpecification;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@Slf4j
@Transactional(readOnly = true)
public class QuestionServiceImpl implements QuestionService {

    private final QuestionRepository questionRepository;
    private final ExamQuestionRepository examQuestionRepository;
    private final ExamVariantQuestionRepository examVariantQuestionRepository;
    private final AttemptAnswerRepository attemptAnswerRepository;
    private final SubjectService subjectService;
    private final ChapterService chapterService;
    private final UserRepository userRepository;

    public QuestionServiceImpl(QuestionRepository questionRepository,
                               ExamQuestionRepository examQuestionRepository,
                               AttemptAnswerRepository attemptAnswerRepository,
                               SubjectService subjectService,
                               ChapterService chapterService,
                               UserRepository userRepository) {
        this(questionRepository, examQuestionRepository, null, attemptAnswerRepository,
                subjectService, chapterService, userRepository);
    }

    @Autowired
    public QuestionServiceImpl(QuestionRepository questionRepository,
                               ExamQuestionRepository examQuestionRepository,
                               ExamVariantQuestionRepository examVariantQuestionRepository,
                               AttemptAnswerRepository attemptAnswerRepository,
                               SubjectService subjectService,
                               ChapterService chapterService,
                               UserRepository userRepository) {
        this.questionRepository = questionRepository;
        this.examQuestionRepository = examQuestionRepository;
        this.examVariantQuestionRepository = examVariantQuestionRepository;
        this.attemptAnswerRepository = attemptAnswerRepository;
        this.subjectService = subjectService;
        this.chapterService = chapterService;
        this.userRepository = userRepository;
    }

    @Override
    public Page<QuestionResponseDTO> searchQuestions(QuestionFilterDTO filter, Long teacherId) {
        if (teacherId == null) {
            return Page.empty();
        }

        int page = filter != null && filter.getPage() >= 0 ? filter.getPage() : 0;
        int size = filter != null && filter.getSize() > 0 ? filter.getSize() : 10;
        Pageable pageable = PageRequest.of(page, size, Sort.by(Sort.Direction.DESC, "createdAt"));

        Page<Question> questionsPage = questionRepository.findAll(
                QuestionSpecification.filter(filter, teacherId),
                pageable
        );

        return questionsPage.map(q -> {
            boolean isOwner = q.getCreatedBy() != null && q.getCreatedBy().getId().equals(teacherId);
            boolean canDelete = isOwner && checkCanDelete(q.getId());
            boolean canEdit = isOwner && checkCanEdit(q.getId());
            return QuestionResponseDTO.fromEntity(q, canEdit, canDelete, teacherId);
        });
    }

    @Override
    public Page<QuestionResponseDTO> searchSharedQuestions(QuestionFilterDTO filter, Long teacherId) {
        QuestionFilterDTO sharedFilter = QuestionFilterDTO.builder()
                .subjectId(filter != null ? filter.getSubjectId() : null)
                .chapterId(filter != null ? filter.getChapterId() : null)
                .questionType(filter != null ? filter.getQuestionType() : null)
                .difficultyLevel(filter != null ? filter.getDifficultyLevel() : null)
                .keyword(filter != null ? filter.getKeyword() : null)
                .isAiGenerated(filter != null ? filter.getIsAiGenerated() : null)
                .isShared(Boolean.TRUE)
                .isActive(Boolean.TRUE)
                .bankScope("SHARED")
                .page(filter != null ? filter.getPage() : 0)
                .size(filter != null ? filter.getSize() : 10)
                .build();
        return searchQuestions(sharedFilter, teacherId);
    }

    @Override
    public QuestionDetailResponseDTO getQuestionDetail(Long questionId, Long teacherId) {
        Question q = getQuestionAndVerifyViewOrCloneAccess(questionId, teacherId);
        boolean isOwner = teacherId != null && q.getCreatedBy() != null && q.getCreatedBy().getId().equals(teacherId);

        long examUsageCount = isOwner ? countQuestionExamUsage(questionId) : 0L;
        long studentAttemptCount = isOwner ? attemptAnswerRepository.countByQuestion_Id(questionId) : 0L;
        boolean canDelete = isOwner && checkCanDelete(questionId);
        boolean canEdit = isOwner && checkCanEdit(questionId);

        return QuestionDetailResponseDTO.fromEntity(q, canEdit, canDelete, examUsageCount, studentAttemptCount, teacherId);
    }

    @Override
    public QuestionFormDTO getQuestionForEdit(Long questionId, Long teacherId) {
        Question q = getQuestionAndVerifyOwner(questionId, teacherId);

        List<QuestionOptionFormDTO> optionDTOs = q.getOptions().stream()
                .map(opt -> QuestionOptionFormDTO.builder()
                        .id(opt.getId())
                        .optionLabel(opt.getOptionLabel())
                        .content(opt.getContent())
                        .isCorrect(opt.isCorrect())
                        .build())
                .toList();

        return QuestionFormDTO.builder()
                .id(q.getId())
                .subjectId(q.getSubject() != null ? q.getSubject().getId() : (q.getChapter() != null ? q.getChapter().getSubject().getId() : null))
                .chapterId(q.getChapter() != null ? q.getChapter().getId() : null)
                .questionType(q.getQuestionType())
                .difficultyLevel(q.getDifficultyLevel())
                .content(q.getContent())
                .explanation(q.getExplanation())
                .isActive(q.isActive())
                .isShared(q.isShared())
                .options(optionDTOs)
                .build();
    }

    @Override
    @Transactional
    public QuestionDetailResponseDTO createQuestion(QuestionFormDTO dto, Long teacherId) {
        User teacher = userRepository.findById(teacherId)
                .orElseThrow(() -> new ResourceNotFoundException("Không tìm thấy thông tin giảng viên!"));

        // 1. Xác minh Subject và Chapter thuộc về giảng viên và tương thích với nhau
        Subject subject = subjectService.getSubjectByIdAndTeacher(dto.getSubjectId(), teacherId);
        Chapter chapter = chapterService.getChapterByIdAndTeacher(dto.getChapterId(), teacherId);

        if (!chapter.getSubject().getId().equals(subject.getId())) {
            throw new BusinessRuleException("Chương '" + chapter.getChapterTitle()
                    + "' không thuộc môn học '" + subject.getSubjectName() + "'!");
        }

        // 2. Kiểm tra tính hợp lệ của danh sách phương án theo QuestionType
        validateQuestionOptions(dto.getQuestionType(), dto.getOptions());

        // 3. Tạo Entity Question
        Question question = Question.builder()
                .content(dto.getContent().trim())
                .questionType(dto.getQuestionType())
                .difficultyLevel(dto.getDifficultyLevel())
                .explanation(dto.getExplanation() != null ? dto.getExplanation().trim() : null)
                .isActive(dto.isActive())
                .isShared(dto.isShared())
                .subject(subject)
                .chapter(chapter)
                .createdBy(teacher)
                .build();

        // 4. Thêm các phương án trả lời
        for (var optDto : dto.getOptions()) {
            QuestionOption opt = QuestionOption.builder()
                    .optionLabel(optDto.getOptionLabel())
                    .content(optDto.getContent().trim())
                    .isCorrect(optDto.isCorrect())
                    .build();
            question.addOption(opt);
        }

        Question saved = questionRepository.save(question);
        log.info("Giảng viên ID {} tạo mới câu hỏi ID {}: {} ({})",
                teacherId, saved.getId(), saved.getQuestionType(), saved.getDifficultyLevel());

        return QuestionDetailResponseDTO.fromEntity(saved, true, true, 0L, 0L, teacherId);
    }

    @Override
    @Transactional
    public QuestionDetailResponseDTO updateQuestion(Long questionId, QuestionFormDTO dto, Long teacherId) {
        Question question = getQuestionAndVerifyOwner(questionId, teacherId);

        // 1. BẢO VỆ ĐỀ THI & KẾT QUẢ THI:
        // Nếu đã có sinh viên làm bài, cấm sửa đổi nội dung và đáp án nhằm bảo vệ tính toàn vẹn học thuật
        long attemptCount = attemptAnswerRepository.countByQuestion_Id(questionId);
        if (attemptCount > 0) {
            throw new BusinessRuleException("Câu hỏi này đã có sinh viên làm bài thi trong hệ thống ("
                    + attemptCount + " lượt làm bài). Không được phép chỉnh sửa nội dung hoặc đáp án. "
                    + "Vui lòng sử dụng tính năng 'Nhân bản' (Clone) để tạo câu hỏi mới!");
        }

        // Nếu câu hỏi đang nằm trong đề thi đã công bố (PUBLISHED) hoặc đã đóng (CLOSED), cấm sửa
        if (isQuestionInExamWithStatuses(questionId, ExamStatus.PUBLISHED, ExamStatus.CLOSED)) {
            throw new BusinessRuleException("Không thể chỉnh sửa câu hỏi đang thuộc đề thi đã công bố (PUBLISHED) hoặc đã kết thúc (CLOSED). "
                    + "Vui lòng sử dụng tính năng 'Nhân bản' (Clone) để tạo câu hỏi mới!");
        }

        // 2. Xác minh Subject và Chapter
        Subject subject = subjectService.getSubjectByIdAndTeacher(dto.getSubjectId(), teacherId);
        Chapter chapter = chapterService.getChapterByIdAndTeacher(dto.getChapterId(), teacherId);

        if (!chapter.getSubject().getId().equals(subject.getId())) {
            throw new BusinessRuleException("Chương '" + chapter.getChapterTitle()
                    + "' không thuộc môn học '" + subject.getSubjectName() + "'!");
        }

        // 3. Kiểm tra tính hợp lệ của phương án theo QuestionType
        validateQuestionOptions(dto.getQuestionType(), dto.getOptions());

        // 4. Cập nhật thông tin câu hỏi
        question.setContent(dto.getContent().trim());
        question.setQuestionType(dto.getQuestionType());
        question.setDifficultyLevel(dto.getDifficultyLevel());
        question.setExplanation(dto.getExplanation() != null ? dto.getExplanation().trim() : null);
        question.setActive(dto.isActive());
        question.setShared(dto.isShared());
        question.setSubject(subject);
        question.setChapter(chapter);

        // 5. Cập nhật danh sách phương án (xóa cũ để kích hoạt orphanRemoval và thêm mới)
        question.getOptions().clear();
        for (var optDto : dto.getOptions()) {
            QuestionOption opt = QuestionOption.builder()
                    .optionLabel(optDto.getOptionLabel())
                    .content(optDto.getContent().trim())
                    .isCorrect(optDto.isCorrect())
                    .build();
            question.addOption(opt);
        }

        Question updated = questionRepository.save(question);
        log.info("Giảng viên ID {} cập nhật câu hỏi ID {}: {}", teacherId, questionId, updated.getContent());

        return getQuestionDetail(updated.getId(), teacherId);
    }

    @Override
    @Transactional
    public void deleteQuestion(Long questionId, Long teacherId) {
        Question question = getQuestionAndVerifyOwner(questionId, teacherId);

        // 1. Kiểm tra ràng buộc đề thi: Không xóa câu hỏi đã nằm trong bất kỳ đề thi nào (kể cả mã đề)
        long examUsageCount = countQuestionExamUsage(questionId);
        if (examUsageCount > 0) {
            throw new BusinessRuleException("Không thể xóa câu hỏi này vì đang được sử dụng trong "
                    + examUsageCount + " đề thi. Hãy tắt kích hoạt câu hỏi (Ngừng hoạt động) thay vì xóa!");
        }

        // 2. Kiểm tra ràng buộc bài thi: Không xóa câu hỏi đã có sinh viên làm bài
        long attemptCount = attemptAnswerRepository.countByQuestion_Id(questionId);
        if (attemptCount > 0) {
            throw new BusinessRuleException("Không thể xóa câu hỏi này vì đã có sinh viên làm bài thi liên quan!");
        }

        questionRepository.delete(question);
        log.info("Giảng viên ID {} đã xóa câu hỏi ID {}", teacherId, questionId);
    }

    @Override
    @Transactional
    public boolean toggleQuestionStatus(Long questionId, Long teacherId) {
        Question question = getQuestionAndVerifyOwner(questionId, teacherId);

        // Nếu câu hỏi đang hoạt động và người dùng muốn vô hiệu hóa:
        // Ngăn chặn nếu câu hỏi đang được sử dụng trong đề thi đang mở (PUBLISHED)
        if (question.isActive()) {
            if (isQuestionInExamWithStatuses(questionId, ExamStatus.PUBLISHED)) {
                throw new BusinessRuleException("Không thể vô hiệu hóa câu hỏi đang được sử dụng trong đề thi đang mở (PUBLISHED). "
                        + "Vui lòng kết thúc đề thi trước khi tắt kích hoạt câu hỏi này!");
            }
        }

        boolean newStatus = !question.isActive();
        question.setActive(newStatus);
        questionRepository.save(question);
        log.info("Giảng viên ID {} đổi trạng thái câu hỏi ID {} thành: {}", teacherId, questionId, newStatus);
        return newStatus;
    }

    @Override
    @Transactional
    public boolean toggleQuestionShare(Long questionId, Long teacherId) {
        Question question = getQuestionAndVerifyOwner(questionId, teacherId);
        boolean newShared = !question.isShared();
        question.setShared(newShared);
        questionRepository.save(question);
        log.info("Giảng viên ID {} đổi trạng thái chia sẻ câu hỏi ID {} thành: {}", teacherId, questionId, newShared);
        return newShared;
    }

    @Override
    @Transactional
    public QuestionDetailResponseDTO cloneQuestion(Long questionId, Long teacherId) {
        Question source = getQuestionAndVerifyOwner(questionId, teacherId);

        Question cloned = Question.builder()
                .content(source.getContent() + " (Bản sao)")
                .questionType(source.getQuestionType())
                .difficultyLevel(source.getDifficultyLevel())
                .explanation(source.getExplanation())
                .isAiGenerated(source.isAiGenerated())
                .isActive(true)
                .isShared(false)
                .subject(source.getSubject())
                .chapter(source.getChapter())
                .createdBy(source.getCreatedBy())
                .build();

        for (var opt : source.getOptions()) {
            cloned.addOption(QuestionOption.builder()
                    .optionLabel(opt.getOptionLabel())
                    .content(opt.getContent())
                    .isCorrect(opt.isCorrect())
                    .build());
        }

        Question saved = questionRepository.save(cloned);
        log.info("Giảng viên ID {} nhân bản câu hỏi ID {} thành câu hỏi mới ID {}",
                teacherId, questionId, saved.getId());

        return QuestionDetailResponseDTO.fromEntity(saved, true, true, 0L, 0L, teacherId);
    }

    @Override
    @Transactional
    public QuestionDetailResponseDTO cloneToSubjectChapter(Long questionId, Long targetSubjectId, Long targetChapterId, Long teacherId) {
        if (teacherId == null) {
            throw new AccessDeniedException("Bạn không có quyền truy cập hoặc chỉnh sửa câu hỏi này!");
        }

        Question source = getQuestionAndVerifyViewOrCloneAccess(questionId, teacherId);

        User targetTeacher = userRepository.findById(teacherId)
                .orElseThrow(() -> new ResourceNotFoundException("Không tìm thấy thông tin giảng viên!"));
        Subject targetSubject = subjectService.getSubjectByIdAndTeacher(targetSubjectId, teacherId);
        Chapter targetChapter = chapterService.getChapterByIdAndTeacher(targetChapterId, teacherId);

        if (!targetChapter.getSubject().getId().equals(targetSubject.getId())) {
            throw new BusinessRuleException("Chương '" + targetChapter.getChapterTitle()
                    + "' không thuộc môn học '" + targetSubject.getSubjectName() + "'!");
        }

        Question cloned = Question.builder()
                .content(source.getContent() + " (Bản sao)")
                .questionType(source.getQuestionType())
                .difficultyLevel(source.getDifficultyLevel())
                .explanation(source.getExplanation())
                .isAiGenerated(source.isAiGenerated())
                .isActive(true)
                .isShared(false)
                .subject(targetSubject)
                .chapter(targetChapter)
                .createdBy(targetTeacher)
                .build();

        for (var opt : source.getOptions()) {
            cloned.addOption(QuestionOption.builder()
                    .optionLabel(opt.getOptionLabel())
                    .content(opt.getContent())
                    .isCorrect(opt.isCorrect())
                    .build());
        }

        Question saved = questionRepository.save(cloned);
        log.info("Giảng viên ID {} nhân bản câu hỏi ID {} về môn ID {} - chương ID {} thành câu hỏi mới ID {}",
                teacherId, questionId, targetSubjectId, targetChapterId, saved.getId());

        return QuestionDetailResponseDTO.fromEntity(saved, true, true, 0L, 0L, teacherId);
    }

    @Override
    public List<Subject> getSharedQuestionSubjects() {
        return questionRepository.findDistinctSubjectsWithSharedActiveQuestions();
    }

    @Override
    public long countQuestionsByTeacher(Long teacherId) {
        if (teacherId == null) {
            return 0L;
        }
        return questionRepository.countByCreatedBy_Id(teacherId);
    }

    // =========================================================================
    // HELPER METHODS
    // =========================================================================

    private Question getQuestionAndVerifyOwner(Long questionId, Long teacherId) {
        Question question = questionRepository.findById(questionId)
                .orElseThrow(() -> new ResourceNotFoundException("Không tìm thấy câu hỏi với ID: " + questionId));

        if (teacherId == null || question.getCreatedBy() == null || !question.getCreatedBy().getId().equals(teacherId)) {
            log.warn("Cảnh báo IDOR: Giảng viên ID {} cố gắng truy cập câu hỏi ID {} thuộc sở hữu của người khác",
                    teacherId, questionId);
            throw new AccessDeniedException("Bạn không có quyền truy cập hoặc chỉnh sửa câu hỏi này!");
        }

        return question;
    }

    private Question getQuestionAndVerifyViewOrCloneAccess(Long questionId, Long teacherId) {
        Question question = questionRepository.findById(questionId)
                .orElseThrow(() -> new ResourceNotFoundException("Không tìm thấy câu hỏi với ID: " + questionId));

        boolean isOwner = teacherId != null
                && question.getCreatedBy() != null
                && question.getCreatedBy().getId().equals(teacherId);

        if (isOwner || (question.isShared() && question.isActive())) {
            return question;
        }

        log.warn("Cảnh báo IDOR: Giảng viên ID {} cố gắng truy cập câu hỏi ID {} chưa được chia sẻ hoặc đã ngừng hoạt động",
                teacherId, questionId);
        throw new AccessDeniedException("Bạn không có quyền truy cập hoặc chỉnh sửa câu hỏi này!");
    }

    private void validateQuestionOptions(QuestionType questionType, List<QuestionOptionFormDTO> options) {
        if (options == null || options.size() < 2) {
            throw new BusinessRuleException("Câu hỏi phải có ít nhất 2 đáp án lựa chọn!");
        }

        for (var opt : options) {
            if (opt.getContent() == null || opt.getContent().trim().isEmpty()) {
                throw new BusinessRuleException("Nội dung của từng đáp án không được để trống!");
            }
        }

        long correctCount = options.stream().filter(QuestionOptionFormDTO::isCorrect).count();

        switch (questionType) {
            case SINGLE_CHOICE -> {
                if (correctCount == 0) {
                    throw new BusinessRuleException("Câu hỏi trắc nghiệm 1 đáp án phải có ít nhất 1 đáp án đúng!");
                }
                if (correctCount > 1) {
                    throw new BusinessRuleException("Câu hỏi trắc nghiệm 1 đáp án chỉ được có chính xác 1 đáp án đúng (hiện đang chọn "
                            + correctCount + " đáp án đúng)!");
                }
            }
            case MULTIPLE_CHOICE -> {
                if (correctCount == 0) {
                    throw new BusinessRuleException("Câu hỏi nhiều đáp án phải có ít nhất 1 đáp án đúng!");
                }
            }
            case TRUE_FALSE -> {
                if (options.size() != 2) {
                    throw new BusinessRuleException("Câu hỏi Đúng / Sai phải có chính xác 2 đáp án lựa chọn!");
                }
                if (correctCount != 1) {
                    throw new BusinessRuleException("Câu hỏi Đúng / Sai phải có chính xác 1 đáp án đúng!");
                }
            }
        }
    }

    private long countQuestionExamUsage(Long questionId) {
        long standardCount = examQuestionRepository.countByQuestion_Id(questionId);
        long variantCount = examVariantQuestionRepository != null
                ? examVariantQuestionRepository.countDistinctExamsByQuestionId(questionId)
                : 0L;
        return standardCount + variantCount;
    }

    private boolean isQuestionInExamWithStatuses(Long questionId, ExamStatus... targetStatuses) {
        List<ExamStatus> statuses = examQuestionRepository.findExamStatusesByQuestionId(questionId);
        for (ExamStatus status : targetStatuses) {
            if (statuses.contains(status)) {
                return true;
            }
        }
        if (examVariantQuestionRepository != null) {
            List<ExamStatus> variantStatuses = examVariantQuestionRepository.findExamStatusesByQuestionId(questionId);
            for (ExamStatus status : targetStatuses) {
                if (variantStatuses.contains(status)) {
                    return true;
                }
            }
        }
        return false;
    }

    private boolean checkCanDelete(Long questionId) {
        boolean usedInVariant = examVariantQuestionRepository != null
                && examVariantQuestionRepository.existsByQuestion_Id(questionId);
        return !examQuestionRepository.existsByQuestion_Id(questionId)
                && !usedInVariant
                && !attemptAnswerRepository.existsByQuestion_Id(questionId);
    }

    private boolean checkCanEdit(Long questionId) {
        if (attemptAnswerRepository.existsByQuestion_Id(questionId)) {
            return false;
        }
        return !isQuestionInExamWithStatuses(questionId, ExamStatus.PUBLISHED, ExamStatus.CLOSED);
    }

    @Override
    public QuestionStatsDTO getQuestionStatsByTeacher(Long teacherId) {
        if (teacherId == null) {
            return new QuestionStatsDTO();
        }
        return QuestionStatsDTO.builder()
                .totalQuestions(questionRepository.countByCreatedBy_Id(teacherId))
                .activeQuestions(questionRepository.countByCreatedBy_IdAndIsActiveTrue(teacherId))
                .aiGeneratedQuestions(questionRepository.countByCreatedBy_IdAndIsAiGeneratedTrue(teacherId))
                .lockedOrUsedQuestions(examQuestionRepository.countDistinctQuestionsUsedByTeacher(teacherId))
                .sharedQuestions(questionRepository.countByCreatedBy_IdAndIsSharedTrue(teacherId))
                .sharedBankQuestions(questionRepository.countByIsSharedTrueAndIsActiveTrue())
                .build();
    }
}
