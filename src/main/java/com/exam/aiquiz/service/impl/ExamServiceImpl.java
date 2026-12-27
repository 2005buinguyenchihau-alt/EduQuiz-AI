package com.exam.aiquiz.service.impl;

import com.exam.aiquiz.dto.*;
import com.exam.aiquiz.entity.*;
import com.exam.aiquiz.enums.DifficultyLevel;
import com.exam.aiquiz.enums.ExamStatus;
import com.exam.aiquiz.exception.BusinessRuleException;
import com.exam.aiquiz.exception.ResourceNotFoundException;
import com.exam.aiquiz.repository.*;
import com.exam.aiquiz.service.ChapterService;
import com.exam.aiquiz.service.ExamService;
import com.exam.aiquiz.service.SubjectService;
import com.exam.aiquiz.specification.ExamSpecification;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDateTime;
import java.util.*;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
@Slf4j
@Transactional(readOnly = true)
public class ExamServiceImpl implements ExamService {

    private final ExamRepository examRepository;
    private final ExamQuestionRepository examQuestionRepository;
    private final ExamVariantRepository examVariantRepository;
    private final ExamVariantQuestionRepository examVariantQuestionRepository;
    private final ExamAttemptRepository examAttemptRepository;
    private final QuestionRepository questionRepository;
    private final SubjectService subjectService;
    private final ChapterService chapterService;
    private final UserRepository userRepository;

    @Override
    public Page<ExamSummaryDTO> searchExams(ExamFilterDTO filter, Long teacherId) {
        if (teacherId == null) {
            return Page.empty();
        }

        int page = filter != null && filter.getPage() >= 0 ? filter.getPage() : 0;
        int size = filter != null && filter.getSize() > 0 ? filter.getSize() : 10;
        Pageable pageable = PageRequest.of(page, size, Sort.by(Sort.Direction.DESC, "createdAt"));

        Page<Exam> examPage = examRepository.findAll(
                ExamSpecification.filter(filter, teacherId),
                pageable
        );

        return examPage.map(exam -> {
            long attemptCount = examAttemptRepository.countByExam_Id(exam.getId());
            boolean canEdit = (exam.getStatus() == ExamStatus.DRAFT);
            boolean canDelete = (exam.getStatus() == ExamStatus.DRAFT && attemptCount == 0);

            return ExamSummaryDTO.builder()
                    .id(exam.getId())
                    .title(exam.getTitle())
                    .subjectId(exam.getSubject().getId())
                    .subjectCode(exam.getSubject().getSubjectCode())
                    .subjectName(exam.getSubject().getSubjectName())
                    .durationMinutes(exam.getDurationMinutes())
                    .startTime(exam.getStartTime())
                    .endTime(exam.getEndTime())
                    .totalQuestions(exam.getTotalQuestions())
                    .passScore(exam.getPassScore())
                    .status(exam.getStatus())
                    .createdAt(exam.getCreatedAt())
                    .attemptCount(attemptCount)
                    .canEdit(canEdit)
                    .canDelete(canDelete)
                    .build();
        });
    }

    @Override
    public ExamDetailResponseDTO getExamDetail(Long examId, Long teacherId) {
        Exam exam = getExamAndVerifyOwner(examId, teacherId);
        long attemptCount = examAttemptRepository.countByExam_Id(examId);

        boolean canEdit = (exam.getStatus() == ExamStatus.DRAFT);
        boolean canClose = (exam.getStatus() == ExamStatus.PUBLISHED);
        boolean canDelete = (exam.getStatus() == ExamStatus.DRAFT && attemptCount == 0);

        List<ExamQuestion> examQuestions = examQuestionRepository.findByExam_IdOrderByQuestionOrderAsc(examId);
        List<ExamQuestionDetailDTO> questionDTOs = examQuestions.stream()
                .map(eq -> toExamQuestionDetailDTO(eq.getId(), eq.getQuestion(), eq.getQuestionOrder(), eq.getPoints()))
                .toList();

        List<ExamVariant> variants = resolveExamVariants(exam);
        List<ExamVariantSummaryDTO> variantDTOs = buildVariantSummaryDTOs(variants);

        boolean hasStandardQuestions = !questionDTOs.isEmpty();
        boolean hasValidVariants = !variantDTOs.isEmpty() && variantDTOs.stream()
                .allMatch(v -> v.getTotalQuestions() > 0);
        boolean canPublish = (exam.getStatus() == ExamStatus.DRAFT
                && exam.getTotalQuestions() > 0
                && (hasStandardQuestions || hasValidVariants));

        return ExamDetailResponseDTO.builder()
                .id(exam.getId())
                .title(exam.getTitle())
                .description(exam.getDescription())
                .subjectId(exam.getSubject().getId())
                .subjectCode(exam.getSubject().getSubjectCode())
                .subjectName(exam.getSubject().getSubjectName())
                .durationMinutes(exam.getDurationMinutes())
                .startTime(exam.getStartTime())
                .endTime(exam.getEndTime())
                .totalQuestions(exam.getTotalQuestions())
                .shuffleQuestions(exam.isShuffleQuestions())
                .shuffleOptions(exam.isShuffleOptions())
                .passScore(exam.getPassScore())
                .status(exam.getStatus())
                .createdByName(exam.getCreatedBy() != null ? exam.getCreatedBy().getFullName() : "")
                .createdAt(exam.getCreatedAt())
                .updatedAt(exam.getUpdatedAt())
                .attemptCount(attemptCount)
                .canEdit(canEdit)
                .canPublish(canPublish)
                .canClose(canClose)
                .canDelete(canDelete)
                .variantCount(variantDTOs.size())
                .variantCodes(variantDTOs.stream().map(ExamVariantSummaryDTO::getVariantCode).toList())
                .variants(variantDTOs)
                .questions(questionDTOs)
                .build();
    }

    @Override
    public ExamFormDTO getExamForEdit(Long examId, Long teacherId) {
        Exam exam = getExamAndVerifyOwner(examId, teacherId);

        if (exam.getStatus() != ExamStatus.DRAFT) {
            throw new BusinessRuleException("Không thể chỉnh sửa thông tin đề thi đã công bố (PUBLISHED) hoặc đã kết thúc (CLOSED)!");
        }

        return ExamFormDTO.builder()
                .id(exam.getId())
                .title(exam.getTitle())
                .description(exam.getDescription())
                .subjectId(exam.getSubject().getId())
                .durationMinutes(exam.getDurationMinutes())
                .startTime(exam.getStartTime())
                .endTime(exam.getEndTime())
                .passScore(exam.getPassScore())
                .shuffleQuestions(exam.isShuffleQuestions())
                .shuffleOptions(exam.isShuffleOptions())
                .build();
    }

    @Override
    @Transactional
    public Exam createExam(ExamFormDTO dto, Long teacherId) {
        User teacher = userRepository.findById(teacherId)
                .orElseThrow(() -> new ResourceNotFoundException("Không tìm thấy thông tin giảng viên!"));

        // 1. Kiểm tra IDOR quyền sở hữu môn học
        Subject subject = subjectService.getSubjectByIdAndTeacher(dto.getSubjectId(), teacherId);

        // 2. Kiểm tra khoảng thời gian bắt đầu và kết thúc
        validateExamTime(dto.getStartTime(), dto.getEndTime());

        Exam exam = Exam.builder()
                .title(dto.getTitle().trim())
                .description(dto.getDescription() != null ? dto.getDescription().trim() : null)
                .durationMinutes(dto.getDurationMinutes())
                .startTime(dto.getStartTime())
                .endTime(dto.getEndTime())
                .passScore(dto.getPassScore() != null ? dto.getPassScore() : 5.0)
                .shuffleQuestions(dto.isShuffleQuestions())
                .shuffleOptions(dto.isShuffleOptions())
                .status(ExamStatus.DRAFT)
                .totalQuestions(0)
                .subject(subject)
                .createdBy(teacher)
                .build();

        Exam saved = examRepository.save(exam);
        log.info("Giảng viên ID {} tạo mới đề thi ID '{}': {}", teacherId, saved.getId(), saved.getTitle());
        return saved;
    }

    @Override
    @Transactional
    public Exam updateExam(Long examId, ExamFormDTO dto, Long teacherId) {
        Exam exam = getExamAndVerifyOwner(examId, teacherId);

        if (exam.getStatus() != ExamStatus.DRAFT) {
            throw new BusinessRuleException("Không thể chỉnh sửa đề thi đã công bố hoặc đã đóng!");
        }

        Subject subject = subjectService.getSubjectByIdAndTeacher(dto.getSubjectId(), teacherId);

        // Nếu thay đổi môn học khi đề thi đã có câu hỏi -> cấm để tránh lệch dữ liệu
        if (!exam.getSubject().getId().equals(subject.getId()) && exam.getTotalQuestions() > 0) {
            throw new BusinessRuleException("Không thể đổi môn học khi đề thi đã có câu hỏi! Vui lòng xóa hết câu hỏi khỏi đề trước.");
        }

        validateExamTime(dto.getStartTime(), dto.getEndTime());

        exam.setTitle(dto.getTitle().trim());
        exam.setDescription(dto.getDescription() != null ? dto.getDescription().trim() : null);
        exam.setSubject(subject);
        exam.setDurationMinutes(dto.getDurationMinutes());
        exam.setStartTime(dto.getStartTime());
        exam.setEndTime(dto.getEndTime());
        exam.setPassScore(dto.getPassScore() != null ? dto.getPassScore() : 5.0);
        exam.setShuffleQuestions(dto.isShuffleQuestions());
        exam.setShuffleOptions(dto.isShuffleOptions());

        Exam updated = examRepository.save(exam);
        log.info("Giảng viên ID {} cập nhật đề thi ID {}: {}", teacherId, examId, updated.getTitle());
        return updated;
    }

    @Override
    @Transactional
    public void deleteExam(Long examId, Long teacherId) {
        Exam exam = getExamAndVerifyOwner(examId, teacherId);

        if (exam.getStatus() != ExamStatus.DRAFT) {
            throw new BusinessRuleException("Chỉ được phép xóa đề thi ở trạng thái Bản nháp (DRAFT)!");
        }

        long attemptCount = examAttemptRepository.countByExam_Id(examId);
        if (attemptCount > 0) {
            throw new BusinessRuleException("Không thể xóa đề thi đã có sinh viên làm bài (" + attemptCount + " lượt làm bài)!");
        }

        examRepository.delete(exam);
        log.info("Giảng viên ID {} đã xóa đề thi ID {}", teacherId, examId);
    }

    @Override
    @Transactional
    public void addManualQuestions(Long examId, List<Long> questionIds, Long teacherId) {
        Exam exam = getExamAndVerifyOwner(examId, teacherId);

        if (exam.getStatus() != ExamStatus.DRAFT) {
            throw new BusinessRuleException("Không thể thêm câu hỏi vào đề thi đã công bố hoặc đã đóng!");
        }

        if (!resolveExamVariants(exam).isEmpty()) {
            throw new BusinessRuleException("Đề thi đang sử dụng nhiều mã đề độc lập! Vui lòng sinh lại 1 đề chuẩn theo ma trận trước khi chọn câu hỏi thủ công.");
        }

        if (questionIds == null || questionIds.isEmpty()) {
            throw new BusinessRuleException("Vui lòng chọn ít nhất 1 câu hỏi để thêm vào đề thi!");
        }

        Long subjectId = exam.getSubject().getId();
        List<ExamQuestion> currentExamQuestions = examQuestionRepository.findByExam_IdOrderByQuestionOrderAsc(examId);
        Set<Long> existingQuestionIds = currentExamQuestions.stream()
                .map(eq -> eq.getQuestion().getId())
                .collect(Collectors.toSet());

        List<Question> toAdd = new ArrayList<>();
        for (Long qId : questionIds) {
            if (existingQuestionIds.contains(qId)) {
                continue; // Bỏ qua nếu câu hỏi đã có sẵn trong đề
            }
            Question q = questionRepository.findById(qId)
                    .orElseThrow(() -> new ResourceNotFoundException("Không tìm thấy câu hỏi ID: " + qId));

            boolean isOwnedByOtherTeacher = q.getCreatedBy() != null && !q.getCreatedBy().getId().equals(teacherId);
            if (isOwnedByOtherTeacher && (!q.isShared() || !q.isActive())) {
                log.warn("Cảnh báo IDOR: Giảng viên ID {} cố gắng đưa câu hỏi ID {} của giảng viên khác vào đề thi ID {}",
                        teacherId, qId, examId);
                throw new AccessDeniedException("Bạn không có quyền sử dụng câu hỏi ID " + qId + " của giảng viên khác!");
            }

            if (!q.isActive()) {
                throw new BusinessRuleException("Câu hỏi ID " + qId + " hiện đang bị vô hiệu hóa, không thể đưa vào đề thi!");
            }

            boolean sameSubject = q.getSubject() != null && q.getSubject().getId().equals(subjectId);
            if (!sameSubject && !q.isShared()) {
                throw new BusinessRuleException("Câu hỏi ID " + qId + " không thuộc môn học '" + exam.getSubject().getSubjectName() + "' của đề thi!");
            }
            toAdd.add(q);
        }

        if (toAdd.isEmpty()) {
            return; // Tất cả câu hỏi đã có sẵn trong đề
        }

        int currentOrder = currentExamQuestions.size();
        for (Question q : toAdd) {
            currentOrder++;
            ExamQuestion eq = ExamQuestion.builder()
                    .exam(exam)
                    .question(q)
                    .questionOrder(currentOrder)
                    .points(1.0)
                    .build();
            exam.addExamQuestion(eq);
        }

        // Tái phân bổ điểm số đồng đều (thang điểm 10.0)
        rebalanceExamPoints(exam);

        exam.setTotalQuestions(exam.getExamQuestions().size());
        examRepository.save(exam);

        log.info("Thêm thành công {} câu hỏi thủ công vào đề thi ID {}", toAdd.size(), examId);
    }

    @Override
    @Transactional
    public void removeQuestionFromExam(Long examId, Long questionId, Long teacherId) {
        Exam exam = getExamAndVerifyOwner(examId, teacherId);

        if (exam.getStatus() != ExamStatus.DRAFT) {
            throw new BusinessRuleException("Không thể xóa câu hỏi khỏi đề thi đã công bố hoặc đã đóng!");
        }

        ExamQuestion eq = examQuestionRepository.findByExam_IdAndQuestion_Id(examId, questionId)
                .orElseThrow(() -> new ResourceNotFoundException("Câu hỏi không tồn tại trong đề thi này!"));

        exam.removeExamQuestion(eq);
        examQuestionRepository.delete(eq);

        // Tái đánh số thứ tự câu hỏi và chia lại điểm số
        int order = 1;
        for (ExamQuestion item : exam.getExamQuestions()) {
            item.setQuestionOrder(order++);
        }
        rebalanceExamPoints(exam);

        exam.setTotalQuestions(exam.getExamQuestions().size());
        examRepository.save(exam);

        log.info("Xóa câu hỏi ID {} khỏi đề thi ID {}", questionId, examId);
    }

    @Override
    @Transactional
    public void generateQuestionsByMatrix(ExamMatrixRequestDTO request, Long teacherId) {
        Long examId = request.getExamId();
        Exam exam = getExamAndVerifyOwner(examId, teacherId);

        if (exam.getStatus() != ExamStatus.DRAFT) {
            throw new BusinessRuleException("Không thể tạo ma trận câu hỏi cho đề thi đã công bố hoặc đã kết thúc!");
        }

        if (request.getRules() == null || request.getRules().isEmpty()) {
            throw new BusinessRuleException("Vui lòng cung cấp ít nhất một quy tắc ma trận!");
        }

        List<MatrixRulePool> rulePools = buildMatrixPools(exam, request.getRules(), teacherId);
        List<Question> selectedQuestions = pickQuestionsForVariant(rulePools, new HashMap<>());

        // Xóa cả các câu hỏi chuẩn và các mã đề cũ (nếu có) và flush trước khi thêm mới
        clearExamQuestionsAndVariants(exam, examId);

        int order = 1;
        for (Question q : selectedQuestions) {
            ExamQuestion eq = ExamQuestion.builder()
                    .exam(exam)
                    .question(q)
                    .questionOrder(order++)
                    .points(1.0)
                    .build();
            exam.addExamQuestion(eq);
        }

        rebalanceExamPoints(exam);
        exam.setTotalQuestions(selectedQuestions.size());
        examRepository.save(exam);

        log.info("Giảng viên ID {} đã bốc thành công {} câu hỏi theo ma trận cho đề thi ID {}",
                teacherId, selectedQuestions.size(), examId);
    }

    @Override
    @Transactional
    public void generateVariantsByMatrix(Long examId, int variantCount, List<ExamMatrixRuleDTO> rules, Long teacherId) {
        if (variantCount < 1 || variantCount > 10) {
            throw new BusinessRuleException("Số lượng mã đề cần sinh phải từ 1 đến 10!");
        }

        if (variantCount == 1) {
            generateQuestionsByMatrix(ExamMatrixRequestDTO.builder()
                    .examId(examId)
                    .rules(rules)
                    .build(), teacherId);
            return;
        }

        Exam exam = getExamAndVerifyOwner(examId, teacherId);
        if (exam.getStatus() != ExamStatus.DRAFT) {
            throw new BusinessRuleException("Không thể sinh mã đề cho đề thi đã công bố hoặc đã kết thúc!");
        }

        if (rules == null || rules.isEmpty()) {
            throw new BusinessRuleException("Vui lòng cung cấp ít nhất một quy tắc ma trận!");
        }

        // 1. Validate quỹ câu hỏi & chọn câu hỏi cho tất cả mã đề trong bộ nhớ trước khi xóa dữ liệu cũ
        List<MatrixRulePool> rulePools = buildMatrixPools(exam, rules, teacherId);
        Map<Long, Integer> usageCountAcrossVariants = new HashMap<>();
        List<List<Question>> pickedLists = new ArrayList<>();
        for (int i = 0; i < variantCount; i++) {
            pickedLists.add(pickQuestionsForVariant(rulePools, usageCountAcrossVariants));
        }

        // 2. Xóa bộ câu hỏi và mã đề cũ, flush trước khi tạo bộ mã đề mới
        clearExamQuestionsAndVariants(exam, examId);

        // 3. Tạo các ExamVariant ("101", "102", ...) với thang điểm cân bằng 10.00 cho từng mã đề
        int perVariantCount = pickedLists.get(0).size();
        for (int i = 0; i < variantCount; i++) {
            String variantCode = String.valueOf(101 + i);
            ExamVariant variant = ExamVariant.builder()
                    .exam(exam)
                    .variantCode(variantCode)
                    .build();

            List<Question> variantQuestions = pickedLists.get(i);
            int order = 1;
            for (Question q : variantQuestions) {
                ExamVariantQuestion evq = ExamVariantQuestion.builder()
                        .variant(variant)
                        .question(q)
                        .questionOrder(order++)
                        .points(1.0)
                        .build();
                variant.addVariantQuestion(evq);
            }
            rebalanceVariantPoints(variant);
            exam.addVariant(variant);
        }

        exam.setTotalQuestions(perVariantCount);
        examRepository.save(exam);

        log.info("Giảng viên ID {} đã sinh thành công {} mã đề độc lập ({} câu/mã) cho đề thi ID {}",
                teacherId, variantCount, perVariantCount, examId);
    }

    @Override
    @Transactional
    public void publishExam(Long examId, Long teacherId) {
        Exam exam = getExamAndVerifyOwner(examId, teacherId);

        if (exam.getStatus() != ExamStatus.DRAFT) {
            throw new BusinessRuleException("Chỉ có thể phát hành đề thi đang ở trạng thái Bản nháp (DRAFT)!");
        }

        List<ExamVariant> variants = resolveExamVariants(exam);
        boolean hasStandardQuestions = exam.getExamQuestions() != null && !exam.getExamQuestions().isEmpty();
        boolean hasVariants = !variants.isEmpty();

        if (exam.getTotalQuestions() == 0 || (!hasStandardQuestions && !hasVariants)) {
            throw new BusinessRuleException("Đề thi chưa có câu hỏi nào! Vui lòng chọn câu hỏi thủ công hoặc tạo theo ma trận trước khi phát hành.");
        }

        if (hasVariants) {
            for (ExamVariant variant : variants) {
                List<ExamVariantQuestion> vQuestions = resolveVariantQuestions(variant);
                if (vQuestions.isEmpty()) {
                    throw new BusinessRuleException("Mã đề " + variant.getVariantCode() + " chưa có câu hỏi nào! Vui lòng sinh lại mã đề trước khi phát hành.");
                }
                boolean variantHasInactive = vQuestions.stream()
                        .anyMatch(evq -> evq.getQuestion() == null || !evq.getQuestion().isActive());
                if (variantHasInactive) {
                    throw new BusinessRuleException("Mã đề " + variant.getVariantCode() + " chứa câu hỏi đã bị vô hiệu hóa! Vui lòng kiểm tra và thay thế trước khi phát hành.");
                }
            }
        }

        if (hasStandardQuestions) {
            boolean hasInactive = exam.getExamQuestions().stream()
                    .anyMatch(eq -> eq.getQuestion() == null || !eq.getQuestion().isActive());
            if (hasInactive) {
                throw new BusinessRuleException("Đề thi chứa một số câu hỏi đã bị vô hiệu hóa! Vui lòng kiểm tra và thay thế trước khi phát hành.");
            }
        }

        if (exam.getEndTime() != null && exam.getEndTime().isBefore(LocalDateTime.now())) {
            throw new BusinessRuleException("Không thể phát hành đề thi vì thời gian kết thúc (" + exam.getEndTime() + ") đã qua!");
        }

        exam.setStatus(ExamStatus.PUBLISHED);
        examRepository.save(exam);
        log.info("Đề thi ID {} đã được phát hành (PUBLISHED) bởi giảng viên ID {}", examId, teacherId);
    }

    @Override
    @Transactional
    public void closeExam(Long examId, Long teacherId) {
        Exam exam = getExamAndVerifyOwner(examId, teacherId);

        if (exam.getStatus() != ExamStatus.PUBLISHED) {
            throw new BusinessRuleException("Chỉ có thể đóng đề thi đang ở trạng thái 'Đang mở thi' (PUBLISHED)!");
        }

        exam.setStatus(ExamStatus.CLOSED);
        examRepository.save(exam);
        log.info("Đề thi ID {} đã được đóng (CLOSED) bởi giảng viên ID {}", examId, teacherId);
    }

    @Override
    public List<AvailableQuestionDTO> getAvailableQuestionsForExam(Long examId, Long chapterId, DifficultyLevel difficultyLevel, String keyword, Long teacherId) {
        Exam exam = getExamAndVerifyOwner(examId, teacherId);
        Long subjectId = exam.getSubject().getId();

        List<Question> questions = questionRepository.findReusableQuestionsForExam(subjectId);

        Set<Long> inExamQuestionIds = exam.getExamQuestions().stream()
                .map(eq -> eq.getQuestion().getId())
                .collect(Collectors.toSet());

        return questions.stream()
                .filter(q -> chapterId == null || (q.getChapter() != null && q.getChapter().getId().equals(chapterId)))
                .filter(q -> difficultyLevel == null || q.getDifficultyLevel() == difficultyLevel)
                .filter(q -> {
                    if (keyword == null || keyword.trim().isEmpty()) return true;
                    return q.getContent().toLowerCase().contains(keyword.trim().toLowerCase());
                })
                .map(q -> {
                    boolean isOwnQuestion = q.getCreatedBy() != null && q.getCreatedBy().getId().equals(teacherId);
                    String ownerName = q.getCreatedBy() != null ? q.getCreatedBy().getFullName() : "";
                    String qSubjectCode = q.getSubject() != null ? q.getSubject().getSubjectCode() : "";
                    String qSubjectName = q.getSubject() != null ? q.getSubject().getSubjectName() : "";
                    return AvailableQuestionDTO.builder()
                            .id(q.getId())
                            .content(q.getContent())
                            .questionType(q.getQuestionType())
                            .difficultyLevel(q.getDifficultyLevel())
                            .chapterId(q.getChapter() != null ? q.getChapter().getId() : null)
                            .chapterTitle(q.getChapter() != null ? q.getChapter().getChapterTitle() : "")
                            .inExam(inExamQuestionIds.contains(q.getId()))
                            .shared(q.isShared())
                            .ownerName(ownerName)
                            .subjectCode(qSubjectCode)
                            .subjectName(qSubjectName)
                            .ownedByCurrentTeacher(isOwnQuestion)
                            .build();
                })
                .toList();
    }

    @Override
    public Map<String, Object> getMatrixAvailability(Long examId, Long teacherId) {
        Exam exam = getExamAndVerifyOwner(examId, teacherId);
        Long subjectId = exam.getSubject().getId();

        List<ChapterResponseDTO> chapters = chapterService.getChaptersBySubject(subjectId, teacherId);

        List<Map<String, Object>> chapterStats = new ArrayList<>();
        for (ChapterResponseDTO ch : chapters) {
            long easyCount = questionRepository.countByChapter_IdAndDifficultyLevelAndIsActiveTrue(ch.id(), DifficultyLevel.EASY);
            long mediumCount = questionRepository.countByChapter_IdAndDifficultyLevelAndIsActiveTrue(ch.id(), DifficultyLevel.MEDIUM);
            long hardCount = questionRepository.countByChapter_IdAndDifficultyLevelAndIsActiveTrue(ch.id(), DifficultyLevel.HARD);

            chapterStats.add(Map.of(
                    "chapterId", ch.id(),
                    "chapterNumber", ch.chapterNumber(),
                    "chapterTitle", ch.chapterTitle(),
                    "easy", easyCount,
                    "medium", mediumCount,
                    "hard", hardCount,
                    "total", easyCount + mediumCount + hardCount
            ));
        }

        long totalEasy = questionRepository.countBySubject_IdAndDifficultyLevelAndIsActiveTrue(subjectId, DifficultyLevel.EASY);
        long totalMedium = questionRepository.countBySubject_IdAndDifficultyLevelAndIsActiveTrue(subjectId, DifficultyLevel.MEDIUM);
        long totalHard = questionRepository.countBySubject_IdAndDifficultyLevelAndIsActiveTrue(subjectId, DifficultyLevel.HARD);

        return Map.of(
                "subjectId", subjectId,
                "subjectName", exam.getSubject().getSubjectName(),
                "chapters", chapterStats,
                "overall", Map.of(
                        "easy", totalEasy,
                        "medium", totalMedium,
                        "hard", totalHard,
                        "total", totalEasy + totalMedium + totalHard
                )
        );
    }

    private Exam getExamAndVerifyOwner(Long examId, Long teacherId) {
        Exam exam = examRepository.findById(examId)
                .orElseThrow(() -> new ResourceNotFoundException("Không tìm thấy đề thi với mã ID: " + examId));

        if (exam.getCreatedBy() != null && !exam.getCreatedBy().getId().equals(teacherId)) {
            log.warn("Truy cập trái phép: Giảng viên ID {} cố gắng thao tác đề thi ID {} của giảng viên khác", teacherId, examId);
            throw new AccessDeniedException("Bạn không có quyền truy cập hoặc chỉnh sửa đề thi này!");
        }

        return exam;
    }

    private void validateExamTime(LocalDateTime startTime, LocalDateTime endTime) {
        if (startTime != null && endTime != null && startTime.isAfter(endTime)) {
            throw new BusinessRuleException("Thời gian bắt đầu (" + startTime + ") không được sau thời gian kết thúc (" + endTime + ")!");
        }
    }

    private record MatrixRulePool(String targetName, DifficultyLevel difficultyLevel, int requestedCount, List<Question> pool) {}

    private List<MatrixRulePool> buildMatrixPools(Exam exam, List<ExamMatrixRuleDTO> rules, Long teacherId) {
        Long subjectId = exam.getSubject().getId();
        List<MatrixRulePool> rulePools = new ArrayList<>();

        for (int i = 0; i < rules.size(); i++) {
            ExamMatrixRuleDTO rule = rules.get(i);
            DifficultyLevel diff = rule.getDifficultyLevel();
            int requestedCount = rule.getQuestionCount();

            if (requestedCount < 1) {
                throw new BusinessRuleException("Quy tắc thứ " + (i + 1) + ": Số lượng câu hỏi phải >= 1!");
            }
            if (diff == null) {
                throw new BusinessRuleException("Quy tắc thứ " + (i + 1) + ": Vui lòng chọn độ khó!");
            }

            List<Question> pool;
            String targetName;

            if (rule.getChapterId() != null) {
                Chapter chapter = chapterService.getChapterByIdAndTeacher(rule.getChapterId(), teacherId);
                if (!chapter.getSubject().getId().equals(subjectId)) {
                    throw new BusinessRuleException("Chương '" + chapter.getChapterTitle() + "' không thuộc môn học của đề thi!");
                }
                pool = questionRepository.findByChapter_IdAndDifficultyLevelAndIsActiveTrue(rule.getChapterId(), diff);
                targetName = "Chương " + chapter.getChapterNumber() + " ('" + chapter.getChapterTitle() + "')";
            } else {
                pool = questionRepository.findBySubject_IdAndDifficultyLevelAndIsActiveTrue(subjectId, diff);
                targetName = "Toàn môn học '" + exam.getSubject().getSubjectName() + "'";
            }

            rulePools.add(new MatrixRulePool(targetName, diff, requestedCount, pool));
        }
        return rulePools;
    }

    private List<Question> pickQuestionsForVariant(List<MatrixRulePool> rulePools, Map<Long, Integer> usageCountAcrossVariants) {
        Set<Long> pickedQuestionIds = new HashSet<>();
        List<Question> selectedQuestions = new ArrayList<>();

        for (MatrixRulePool rulePool : rulePools) {
            List<Question> available = rulePool.pool().stream()
                    .filter(q -> !pickedQuestionIds.contains(q.getId()))
                    .collect(Collectors.toList());

            if (available.size() < rulePool.requestedCount()) {
                throw new BusinessRuleException(String.format(
                        "Kho câu hỏi không đủ đáp ứng ma trận đề thi: %s, mức độ '%s' hiện chỉ có %d câu khả dụng (yêu cầu %d câu)!",
                        rulePool.targetName(), rulePool.difficultyLevel().getDisplayName(),
                        available.size(), rulePool.requestedCount()
                ));
            }

            // Xáo trộn trước rồi ưu tiên câu ít xuất hiện ở các mã đề trước để các mã đề độc lập tối đa
            Collections.shuffle(available);
            if (!usageCountAcrossVariants.isEmpty()) {
                available.sort(Comparator.comparingInt(q -> usageCountAcrossVariants.getOrDefault(q.getId(), 0)));
            }

            List<Question> chosen = available.subList(0, rulePool.requestedCount());
            for (Question q : chosen) {
                pickedQuestionIds.add(q.getId());
                selectedQuestions.add(q);
                usageCountAcrossVariants.merge(q.getId(), 1, Integer::sum);
            }
        }
        return selectedQuestions;
    }

    private void clearExamQuestionsAndVariants(Exam exam, Long examId) {
        exam.getExamQuestions().clear();
        examQuestionRepository.deleteByExam_Id(examId);
        examQuestionRepository.flush();

        if (exam.getVariants() != null) {
            exam.getVariants().clear();
        }
        if (examVariantRepository != null) {
            examVariantRepository.deleteByExam_Id(examId);
            examVariantRepository.flush();
        }
    }

    private List<ExamVariant> resolveExamVariants(Exam exam) {
        if (examVariantRepository != null && exam.getId() != null) {
            List<ExamVariant> dbVariants = examVariantRepository.findByExam_IdOrderByVariantCodeAsc(exam.getId());
            if (dbVariants != null && !dbVariants.isEmpty()) {
                return dbVariants;
            }
        }
        if (exam.getVariants() != null && !exam.getVariants().isEmpty()) {
            return exam.getVariants();
        }
        return List.of();
    }

    private List<ExamVariantQuestion> resolveVariantQuestions(ExamVariant variant) {
        if (variant.getVariantQuestions() != null && !variant.getVariantQuestions().isEmpty()) {
            return variant.getVariantQuestions();
        }
        if (examVariantQuestionRepository != null && variant.getId() != null) {
            return examVariantQuestionRepository.findByVariant_IdOrderByQuestionOrderAsc(variant.getId());
        }
        return List.of();
    }

    private List<ExamVariantSummaryDTO> buildVariantSummaryDTOs(List<ExamVariant> variants) {
        if (variants == null || variants.isEmpty()) {
            return List.of();
        }

        List<Long> variantIds = variants.stream()
                .map(ExamVariant::getId)
                .filter(Objects::nonNull)
                .toList();

        Map<Long, List<ExamVariantQuestion>> questionsByVariantId = new HashMap<>();
        if (!variantIds.isEmpty() && examVariantQuestionRepository != null) {
            questionsByVariantId = examVariantQuestionRepository
                    .findByVariant_IdInOrderByQuestionOrderAsc(variantIds)
                    .stream()
                    .collect(Collectors.groupingBy(evq -> evq.getVariant().getId()));
        }

        List<ExamVariantSummaryDTO> result = new ArrayList<>();
        for (ExamVariant variant : variants) {
            List<ExamVariantQuestion> evqList = (variant.getId() != null && questionsByVariantId.containsKey(variant.getId()))
                    ? questionsByVariantId.get(variant.getId())
                    : (variant.getVariantQuestions() != null ? variant.getVariantQuestions() : List.of());

            List<ExamQuestionDetailDTO> qDTOs = evqList.stream()
                    .map(evq -> toExamQuestionDetailDTO(evq.getId(), evq.getQuestion(), evq.getQuestionOrder(), evq.getPoints()))
                    .toList();

            result.add(ExamVariantSummaryDTO.builder()
                    .id(variant.getId())
                    .variantCode(variant.getVariantCode())
                    .totalQuestions(qDTOs.size())
                    .questions(qDTOs)
                    .build());
        }
        return result;
    }

    private ExamQuestionDetailDTO toExamQuestionDetailDTO(Long linkId, Question q, Integer order, Double points) {
        List<String> options = q.getOptions() != null
                ? q.getOptions().stream().map(opt -> opt.getOptionLabel() + ". " + opt.getContent()).toList()
                : List.of();

        return ExamQuestionDetailDTO.builder()
                .examQuestionId(linkId)
                .questionId(q.getId())
                .content(q.getContent())
                .questionType(q.getQuestionType())
                .difficultyLevel(q.getDifficultyLevel())
                .chapterId(q.getChapter() != null ? q.getChapter().getId() : null)
                .chapterTitle(q.getChapter() != null ? q.getChapter().getChapterTitle() : "")
                .questionOrder(order)
                .points(points)
                .options(options)
                .build();
    }

    private void rebalanceExamPoints(Exam exam) {
        List<ExamQuestion> questions = exam.getExamQuestions();
        distributePointsEvenly(questions.size(), (idx, pts) -> questions.get(idx).setPoints(pts));
    }

    private void rebalanceVariantPoints(ExamVariant variant) {
        List<ExamVariantQuestion> questions = variant.getVariantQuestions();
        distributePointsEvenly(questions.size(), (idx, pts) -> questions.get(idx).setPoints(pts));
    }

    private void distributePointsEvenly(int total, java.util.function.BiConsumer<Integer, Double> setter) {
        if (total <= 0) {
            return;
        }
        if (total == 1) {
            setter.accept(0, 10.0);
            return;
        }

        BigDecimal totalPoints = new BigDecimal("10.00");
        BigDecimal divisor = BigDecimal.valueOf(total);
        BigDecimal basePoint = totalPoints.divide(divisor, 2, RoundingMode.HALF_UP);
        BigDecimal allocated = BigDecimal.ZERO;

        for (int i = 0; i < total - 1; i++) {
            setter.accept(i, basePoint.doubleValue());
            allocated = allocated.add(basePoint);
        }
        BigDecimal lastPoint = totalPoints.subtract(allocated).max(BigDecimal.ZERO);
        setter.accept(total - 1, lastPoint.doubleValue());
    }
}
