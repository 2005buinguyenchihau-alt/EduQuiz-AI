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
        boolean canPublish = (exam.getStatus() == ExamStatus.DRAFT && exam.getTotalQuestions() > 0);
        boolean canClose = (exam.getStatus() == ExamStatus.PUBLISHED);
        boolean canDelete = (exam.getStatus() == ExamStatus.DRAFT && attemptCount == 0);

        List<ExamQuestion> examQuestions = examQuestionRepository.findByExam_IdOrderByQuestionOrderAsc(examId);

        List<ExamQuestionDetailDTO> questionDTOs = examQuestions.stream().map(eq -> {
            Question q = eq.getQuestion();
            List<String> options = q.getOptions() != null
                    ? q.getOptions().stream().map(opt -> opt.getOptionLabel() + ". " + opt.getContent()).toList()
                    : List.of();

            return ExamQuestionDetailDTO.builder()
                    .examQuestionId(eq.getId())
                    .questionId(q.getId())
                    .content(q.getContent())
                    .questionType(q.getQuestionType())
                    .difficultyLevel(q.getDifficultyLevel())
                    .chapterId(q.getChapter() != null ? q.getChapter().getId() : null)
                    .chapterTitle(q.getChapter() != null ? q.getChapter().getChapterTitle() : "")
                    .questionOrder(eq.getQuestionOrder())
                    .points(eq.getPoints())
                    .options(options)
                    .build();
        }).toList();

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

            if (!q.getSubject().getId().equals(subjectId)) {
                throw new BusinessRuleException("Câu hỏi ID " + qId + " không thuộc môn học '" + exam.getSubject().getSubjectName() + "' của đề thi!");
            }
            if (!q.isActive()) {
                throw new BusinessRuleException("Câu hỏi ID " + qId + " hiện đang bị vô hiệu hóa, không thể đưa vào đề thi!");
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

        Long subjectId = exam.getSubject().getId();
        Set<Long> pickedQuestionIds = new HashSet<>();
        List<Question> selectedQuestions = new ArrayList<>();

        // 1. Kiểm tra xác thực (Validation & Dry-run)
        for (int i = 0; i < request.getRules().size(); i++) {
            ExamMatrixRuleDTO rule = request.getRules().get(i);
            DifficultyLevel diff = rule.getDifficultyLevel();
            int requestedCount = rule.getQuestionCount();

            if (requestedCount < 1) {
                throw new BusinessRuleException("Quy tắc thứ " + (i + 1) + ": Số lượng câu hỏi phải >= 1!");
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

            // Loại trừ những câu hỏi đã được chọn ở quy tắc trước (nếu có trùng pool)
            List<Question> available = pool.stream()
                    .filter(q -> !pickedQuestionIds.contains(q.getId()))
                    .collect(Collectors.toList());

            if (available.size() < requestedCount) {
                throw new BusinessRuleException(String.format(
                        "Kho câu hỏi không đủ đáp ứng ma trận đề thi: %s, mức độ '%s' hiện chỉ có %d câu khả dụng (yêu cầu %d câu)!",
                        targetName, diff.getDisplayName(), available.size(), requestedCount
                ));
            }

            // Bốc ngẫu nhiên
            Collections.shuffle(available);
            List<Question> chosen = available.subList(0, requestedCount);
            for (Question q : chosen) {
                pickedQuestionIds.add(q.getId());
                selectedQuestions.add(q);
            }
        }

        // 2. Xóa các câu hỏi cũ của đề thi (nếu có) và flush trước khi thêm mới để tránh đụng uk_exam_question
        exam.getExamQuestions().clear();
        examQuestionRepository.deleteByExam_Id(examId);
        examQuestionRepository.flush();

        // 3. Thêm các câu hỏi vừa bốc vào đề thi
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
    public void publishExam(Long examId, Long teacherId) {
        Exam exam = getExamAndVerifyOwner(examId, teacherId);

        if (exam.getStatus() != ExamStatus.DRAFT) {
            throw new BusinessRuleException("Chỉ có thể phát hành đề thi đang ở trạng thái Bản nháp (DRAFT)!");
        }

        if (exam.getTotalQuestions() == 0 || exam.getExamQuestions().isEmpty()) {
            throw new BusinessRuleException("Đề thi chưa có câu hỏi nào! Vui lòng chọn câu hỏi thủ công hoặc tạo theo ma trận trước khi phát hành.");
        }

        // Kiểm tra xem có câu hỏi nào bị vô hiệu hóa không
        boolean hasInactive = exam.getExamQuestions().stream()
                .anyMatch(eq -> !eq.getQuestion().isActive());
        if (hasInactive) {
            throw new BusinessRuleException("Đề thi chứa một số câu hỏi đã bị vô hiệu hóa! Vui lòng kiểm tra và thay thế trước khi phát hành.");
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

        List<Question> questions = questionRepository.findBySubject_IdAndIsActiveTrue(subjectId);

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
                .map(q -> AvailableQuestionDTO.builder()
                        .id(q.getId())
                        .content(q.getContent())
                        .questionType(q.getQuestionType())
                        .difficultyLevel(q.getDifficultyLevel())
                        .chapterId(q.getChapter() != null ? q.getChapter().getId() : null)
                        .chapterTitle(q.getChapter() != null ? q.getChapter().getChapterTitle() : "")
                        .inExam(inExamQuestionIds.contains(q.getId()))
                        .build())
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

    private void rebalanceExamPoints(Exam exam) {
        List<ExamQuestion> questions = exam.getExamQuestions();
        int total = questions.size();
        if (total == 0) {
            return;
        }

        if (total == 1) {
            questions.get(0).setPoints(10.0);
            return;
        }

        BigDecimal totalPoints = new BigDecimal("10.00");
        BigDecimal divisor = BigDecimal.valueOf(total);
        BigDecimal basePoint = totalPoints.divide(divisor, 2, RoundingMode.HALF_UP);
        BigDecimal allocated = BigDecimal.ZERO;

        for (int i = 0; i < total - 1; i++) {
            questions.get(i).setPoints(basePoint.doubleValue());
            allocated = allocated.add(basePoint);
        }
        BigDecimal lastPoint = totalPoints.subtract(allocated).max(BigDecimal.ZERO);
        questions.get(total - 1).setPoints(lastPoint.doubleValue());
    }
}
