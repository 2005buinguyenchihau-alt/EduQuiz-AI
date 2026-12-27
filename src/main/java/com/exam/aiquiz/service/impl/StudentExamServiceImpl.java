package com.exam.aiquiz.service.impl;

import com.exam.aiquiz.dto.*;
import com.exam.aiquiz.entity.*;
import com.exam.aiquiz.enums.AttemptStatus;
import com.exam.aiquiz.enums.DifficultyLevel;
import com.exam.aiquiz.enums.ExamStatus;
import com.exam.aiquiz.enums.OptionLabel;
import com.exam.aiquiz.enums.QuestionType;
import com.exam.aiquiz.exception.BusinessRuleException;
import com.exam.aiquiz.exception.ResourceNotFoundException;
import com.exam.aiquiz.repository.*;
import com.exam.aiquiz.service.StudentExamService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Duration;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.*;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
@Slf4j
@Transactional(readOnly = true)
public class StudentExamServiceImpl implements StudentExamService {

    private final ExamRepository examRepository;
    private final ExamQuestionRepository examQuestionRepository;
    private final ExamVariantRepository examVariantRepository;
    private final ExamVariantQuestionRepository examVariantQuestionRepository;
    private final ExamAttemptRepository examAttemptRepository;
    private final AttemptAnswerRepository attemptAnswerRepository;
    private final ExamViolationLogRepository examViolationLogRepository;
    private final UserRepository userRepository;

    private static final DateTimeFormatter TIME_FORMATTER = DateTimeFormatter.ofPattern("HH:mm:ss");

    @Override
    public List<StudentExamCardDTO> getPublishedExamsForStudent(Long studentId, Long subjectId, String keyword) {
        List<Exam> publishedExams = examRepository.findByStatus(ExamStatus.PUBLISHED);

        return publishedExams.stream()
                .filter(exam -> subjectId == null || exam.getSubject().getId().equals(subjectId))
                .filter(exam -> {
                    if (keyword == null || keyword.trim().isEmpty()) return true;
                    String kw = keyword.trim().toLowerCase();
                    return exam.getTitle().toLowerCase().contains(kw)
                            || exam.getSubject().getSubjectName().toLowerCase().contains(kw)
                            || exam.getSubject().getSubjectCode().toLowerCase().contains(kw);
                })
                .map(exam -> {
                    Optional<ExamAttempt> latestAttemptOpt = (studentId != null)
                            ? examAttemptRepository.findFirstByExam_IdAndStudent_IdOrderByStartedAtDesc(exam.getId(), studentId)
                            : Optional.empty();

                    AttemptStatus attemptStatus = latestAttemptOpt.map(ExamAttempt::getStatus).orElse(null);
                    Long attemptId = latestAttemptOpt.map(ExamAttempt::getId).orElse(null);
                    Double score = latestAttemptOpt.map(ExamAttempt::getTotalScore).orElse(null);

                    boolean canTake = false;
                    LocalDateTime now = LocalDateTime.now();
                    boolean inTimeWindow = (exam.getStartTime() == null || !now.isBefore(exam.getStartTime()))
                            && (exam.getEndTime() == null || !now.isAfter(exam.getEndTime()));

                    if (attemptStatus == null) {
                        canTake = inTimeWindow;
                    } else if (attemptStatus == AttemptStatus.IN_PROGRESS) {
                        LocalDateTime deadline = latestAttemptOpt.get().getStartedAt().plusMinutes(exam.getDurationMinutes());
                        canTake = now.isBefore(deadline) && inTimeWindow;
                    }

                    return StudentExamCardDTO.builder()
                            .id(exam.getId())
                            .title(exam.getTitle())
                            .subjectCode(exam.getSubject().getSubjectCode())
                            .subjectName(exam.getSubject().getSubjectName())
                            .durationMinutes(exam.getDurationMinutes())
                            .totalQuestions(exam.getTotalQuestions())
                            .passScore(exam.getPassScore())
                            .startTime(exam.getStartTime())
                            .endTime(exam.getEndTime())
                            .studentAttemptStatus(attemptStatus)
                            .studentAttemptId(attemptId)
                            .studentScore(score)
                            .canTake(canTake)
                            .build();
                })
                .sorted(Comparator.comparing(StudentExamCardDTO::getId).reversed())
                .toList();
    }

    @Override
    @Transactional
    public ExamTakeResponseDTO startOrResumeExam(Long examId, Long studentId) {
        Exam exam = examRepository.findById(examId)
                .orElseThrow(() -> new ResourceNotFoundException("Không tìm thấy kỳ thi với mã: " + examId));

        if (exam.getStatus() != ExamStatus.PUBLISHED) {
            throw new BusinessRuleException("Kỳ thi này hiện chưa được công bố hoặc đã đóng!");
        }

        LocalDateTime now = LocalDateTime.now();
        if (exam.getStartTime() != null && now.isBefore(exam.getStartTime())) {
            throw new BusinessRuleException("Kỳ thi chưa đến giờ mở phòng thi (Bắt đầu lúc: " + exam.getStartTime() + ")!");
        }
        if (exam.getEndTime() != null && now.isAfter(exam.getEndTime())) {
            throw new BusinessRuleException("Kỳ thi đã kết thúc thời gian làm bài (Kết thúc lúc: " + exam.getEndTime() + ")!");
        }

        Optional<ExamAttempt> existingAttemptOpt = examAttemptRepository
                .findFirstByExam_IdAndStudent_IdOrderByStartedAtDesc(examId, studentId);

        if (existingAttemptOpt.isPresent()) {
            return resumeOrRejectExistingAttempt(existingAttemptOpt.get(), exam, studentId, examId, now);
        }

        // Khóa pessimistic trên bản ghi sinh viên và kiểm tra lại (double-checked locking) trước khi tạo mới lượt thi
        User student = userRepository.findByIdForUpdate(studentId)
                .or(() -> userRepository.findById(studentId))
                .orElseThrow(() -> new ResourceNotFoundException("Không tìm thấy thông tin sinh viên!"));

        Optional<ExamAttempt> recheckedAttemptOpt = examAttemptRepository
                .findFirstByExam_IdAndStudent_IdOrderByStartedAtDesc(examId, studentId);
        if (recheckedAttemptOpt.isPresent()) {
            return resumeOrRejectExistingAttempt(recheckedAttemptOpt.get(), exam, studentId, examId, now);
        }

        List<ExamVariant> variants = resolveExamVariants(exam);
        ExamVariant assignedVariant = null;
        if (!variants.isEmpty()) {
            long existingAttemptsCount = examAttemptRepository.countByExam_Id(examId);
            int variantIndex = (int) Math.floorMod(existingAttemptsCount, variants.size());
            assignedVariant = variants.get(variantIndex);
        }

        ExamAttempt newAttempt = ExamAttempt.builder()
                .exam(exam)
                .variant(assignedVariant)
                .student(student)
                .startedAt(now)
                .status(AttemptStatus.IN_PROGRESS)
                .totalScore(0.0)
                .correctCount(0)
                .violationCount(0)
                .attemptLockKey(examId + ":" + studentId)
                .build();

        try {
            ExamAttempt savedAttempt = examAttemptRepository.save(newAttempt);
            examAttemptRepository.flush();
            log.info("Sinh viên ID {} bắt đầu làm mới bài thi ID {} (Attempt ID {})", studentId, examId, savedAttempt.getId());
            return buildExamTakeResponseDTO(savedAttempt);
        } catch (DataIntegrityViolationException ex) {
            log.warn("Phát hiện truy cập đồng thời startOrResumeExam cho examId={}, studentId={}: {}",
                    examId, studentId, ex.getMessage());
            ExamAttempt racedAttempt = examAttemptRepository
                    .findFirstByExam_IdAndStudent_IdOrderByStartedAtDesc(examId, studentId)
                    .or(() -> examAttemptRepository.findByAttemptLockKey(examId + ":" + studentId))
                    .orElseThrow(() -> new BusinessRuleException("Bạn đã có lượt thi cho đề thi này, vui lòng tải lại trang!"));
            return resumeOrRejectExistingAttempt(racedAttempt, exam, studentId, examId, now);
        }
    }

    private ExamTakeResponseDTO resumeOrRejectExistingAttempt(
            ExamAttempt attempt,
            Exam exam,
            Long studentId,
            Long examId,
            LocalDateTime now) {
        if (attempt.getStatus() == AttemptStatus.SUBMITTED) {
            throw new BusinessRuleException("Bạn đã hoàn thành và nộp bài thi này! Mỗi sinh viên chỉ được làm bài 1 lần.");
        }
        if (attempt.getStatus() == AttemptStatus.TIMEOUT) {
            throw new BusinessRuleException("Bài thi của bạn đã hết thời gian làm bài!");
        }

        LocalDateTime deadline = attempt.getStartedAt().plusMinutes(exam.getDurationMinutes());
        if (now.isAfter(deadline)) {
            attempt.setStatus(AttemptStatus.TIMEOUT);
            attempt.setSubmittedAt(deadline);
            gradeAttempt(attempt);
            examAttemptRepository.save(attempt);
            throw new BusinessRuleException("Thời gian làm bài của bạn đã kết thúc!");
        }

        log.info("Sinh viên ID {} tiếp tục làm bài thi ID {} (Attempt ID {})", studentId, examId, attempt.getId());
        return buildExamTakeResponseDTO(attempt);
    }

    @Override
    @Transactional
    public ExamTakeResponseDTO getExamTakeDetail(Long attemptId, Long studentId) {
        ExamAttempt attempt = getAttemptAndVerifyOwner(attemptId, studentId);

        if (attempt.getStatus() == AttemptStatus.SUBMITTED) {
            throw new BusinessRuleException("Bài thi này đã được nộp!");
        }
        if (attempt.getStatus() == AttemptStatus.TIMEOUT) {
            throw new BusinessRuleException("Bài thi này đã hết thời gian làm bài!");
        }

        LocalDateTime deadline = attempt.getStartedAt().plusMinutes(attempt.getExam().getDurationMinutes());
        if (LocalDateTime.now().isAfter(deadline)) {
            attempt.setStatus(AttemptStatus.TIMEOUT);
            attempt.setSubmittedAt(deadline);
            gradeAttempt(attempt);
            examAttemptRepository.save(attempt);
            throw new BusinessRuleException("Thời gian làm bài đã kết thúc!");
        }

        return buildExamTakeResponseDTO(attempt);
    }

    @Override
    @Transactional
    public AutoSaveResponseDTO saveAnswer(Long attemptId, AutoSaveAnswerRequestDTO request, Long studentId) {
        ExamAttempt attempt = getAttemptAndVerifyOwner(attemptId, studentId);

        if (attempt.getStatus() != AttemptStatus.IN_PROGRESS) {
            throw new BusinessRuleException("Bài thi không ở trạng thái đang làm bài!");
        }

        // Kiểm tra thời gian hết giờ (kèm buffer 10 giây độ trễ mạng)
        LocalDateTime deadlineWithBuffer = attempt.getStartedAt()
                .plusMinutes(attempt.getExam().getDurationMinutes())
                .plusSeconds(10);

        if (LocalDateTime.now().isAfter(deadlineWithBuffer)) {
            LocalDateTime deadline = attempt.getStartedAt().plusMinutes(attempt.getExam().getDurationMinutes());
            attempt.setStatus(AttemptStatus.TIMEOUT);
            attempt.setSubmittedAt(deadline);
            gradeAttempt(attempt);
            examAttemptRepository.save(attempt);
            throw new BusinessRuleException("Thời gian làm bài đã kết thúc! Không thể lưu thêm đáp án.");
        }

        Long examId = attempt.getExam().getId();
        Long questionId = request.getQuestionId();

        Question question = resolveQuestionForSaveAnswer(attempt, examId, questionId);
        List<Long> selectedOptionIds = request.getSelectedOptionIds() != null
                ? request.getSelectedOptionIds()
                : List.of();

        // Validate số lượng đáp án theo QuestionType
        if (question.getQuestionType() == QuestionType.SINGLE_CHOICE || question.getQuestionType() == QuestionType.TRUE_FALSE) {
            if (selectedOptionIds.size() > 1) {
                throw new BusinessRuleException("Câu hỏi 1 đáp án / Đúng-Sai chỉ được chọn duy nhất 1 phương án!");
            }
        }

        Map<Long, QuestionOption> optionMap = question.getOptions().stream()
                .collect(Collectors.toMap(QuestionOption::getId, o -> o));

        for (Long optId : selectedOptionIds) {
            if (!optionMap.containsKey(optId)) {
                throw new BusinessRuleException("Phương án ID " + optId + " không thuộc câu hỏi này!");
            }
        }

        // Xóa các lựa chọn cũ của câu hỏi này và flush ngay để DELETE chạy trước INSERT trên uk_attempt_question_option
        attemptAnswerRepository.deleteByAttempt_IdAndQuestion_Id(attemptId, questionId);
        attemptAnswerRepository.flush();

        OptionLabel correctOptionLabelSnapshot = question.getOptions().stream()
                .filter(QuestionOption::isCorrect)
                .map(QuestionOption::getOptionLabel)
                .findFirst()
                .orElse(null);

        // Lưu danh sách phương án mới được chọn
        LocalDateTime answeredAt = LocalDateTime.now();
        for (Long optId : selectedOptionIds) {
            QuestionOption opt = optionMap.get(optId);
            AttemptAnswer answer = AttemptAnswer.builder()
                    .attempt(attempt)
                    .question(question)
                    .selectedOption(opt)
                    .selectedOptionLabel(opt.getOptionLabel())
                    .isCorrect(opt.isCorrect())
                    .answeredAt(answeredAt)
                    .questionContentSnapshot(question.getContent())
                    .selectedOptionContentSnapshot(opt.getContent())
                    .correctOptionLabelSnapshot(correctOptionLabelSnapshot)
                    .build();
            attemptAnswerRepository.save(answer);
        }

        long remainingSeconds = Math.max(0, Duration.between(
                LocalDateTime.now(),
                attempt.getStartedAt().plusMinutes(attempt.getExam().getDurationMinutes())
        ).getSeconds());

        return AutoSaveResponseDTO.builder()
                .saved(true)
                .savedAt(TIME_FORMATTER.format(answeredAt))
                .remainingSeconds(remainingSeconds)
                .message("Đã lưu đáp án tự động thành công!")
                .build();
    }

    @Override
    @Transactional
    public AttemptStatusResponseDTO getAttemptStatus(Long attemptId, Long studentId) {
        ExamAttempt attempt = getAttemptAndVerifyOwner(attemptId, studentId);
        LocalDateTime now = LocalDateTime.now();

        if (attempt.getStatus() == AttemptStatus.IN_PROGRESS) {
            LocalDateTime deadline = attempt.getStartedAt().plusMinutes(attempt.getExam().getDurationMinutes());
            if (now.isAfter(deadline.plusSeconds(10))) {
                attempt.setStatus(AttemptStatus.TIMEOUT);
                attempt.setSubmittedAt(deadline);
                gradeAttempt(attempt);
                examAttemptRepository.save(attempt);
            } else {
                long remainingSeconds = Math.max(0, Duration.between(now, deadline).getSeconds());
                return AttemptStatusResponseDTO.builder()
                        .active(true)
                        .status(AttemptStatus.IN_PROGRESS)
                        .remainingSeconds(remainingSeconds)
                        .message("Đang trong thời gian làm bài.")
                        .build();
            }
        }

        return AttemptStatusResponseDTO.builder()
                .active(false)
                .status(attempt.getStatus())
                .remainingSeconds(0L)
                .message("Lượt thi đã kết thúc hoặc đã được giám thị thu bài.")
                .build();
    }

    @Override
    @Transactional
    public ProctorForceSubmitResultDTO forceFinalizeAttempt(Long examId, Long attemptId, String reason) {
        ExamAttempt attempt = examAttemptRepository.findByIdForUpdate(attemptId)
                .or(() -> examAttemptRepository.findById(attemptId))
                .orElseThrow(() -> new ResourceNotFoundException("Không tìm thấy lượt làm bài ID: " + attemptId));

        if (attempt.getExam() == null || !attempt.getExam().getId().equals(examId)) {
            throw new BusinessRuleException("Lượt làm bài không thuộc đề thi được chọn!");
        }
        if (attempt.getStatus() != AttemptStatus.IN_PROGRESS) {
            throw new BusinessRuleException("Lượt làm bài này đã kết thúc trước đó!");
        }

        LocalDateTime now = LocalDateTime.now();
        LocalDateTime deadline = attempt.getStartedAt().plusMinutes(attempt.getExam().getDurationMinutes());
        gradeAttempt(attempt);
        attempt.setStatus(AttemptStatus.TIMEOUT);
        attempt.setSubmittedAt(now.isAfter(deadline) ? deadline : now);
        examAttemptRepository.save(attempt);

        String auditDetail = (reason != null && !reason.trim().isEmpty())
                ? reason.trim()
                : "Giám thị thực hiện thu bài cưỡng bức tại phòng giám sát";
        if (auditDetail.length() > 500) {
            auditDetail = auditDetail.substring(0, 500);
        }

        if (examViolationLogRepository != null) {
            examViolationLogRepository.save(ExamViolationLog.builder()
                    .attempt(attempt)
                    .violationType("TEACHER_FORCE_SUBMIT")
                    .details(auditDetail)
                    .occurredAt(now)
                    .build());
        }

        String studentName = attempt.getStudent() != null ? attempt.getStudent().getFullName() : ("Sinh viên #" + attemptId);
        log.warn("Giám sát thi [FORCE SUBMIT]: Exam ID {}, Attempt ID {}, Sinh viên '{}', Điểm={}",
                examId, attemptId, studentName, attempt.getTotalScore());

        return ProctorForceSubmitResultDTO.builder()
                .success(true)
                .attemptId(attemptId)
                .studentName(studentName)
                .status(attempt.getStatus())
                .totalScore(attempt.getTotalScore())
                .correctCount(attempt.getCorrectCount())
                .affectedCount(1)
                .message("Đã thu bài và chấm điểm cho " + studentName + " (" + attempt.getTotalScore() + "/10.0 đ).")
                .build();
    }

    @Override
    @Transactional
    public ViolationReportResponseDTO recordViolation(Long attemptId, ViolationReportRequestDTO request, Long studentId) {
        ExamAttempt attempt = getAttemptForUpdateAndVerifyOwner(attemptId, studentId);

        if (attempt.getStatus() != AttemptStatus.IN_PROGRESS) {
            throw new BusinessRuleException("Bài thi đã kết thúc, không thể ghi nhận thêm sự kiện giám sát.");
        }

        String rawType = request != null && request.getViolationType() != null
                ? request.getViolationType().trim().toUpperCase(Locale.ROOT)
                : "UNKNOWN";
        String violationType = rawType.length() > 40 ? rawType.substring(0, 40) : rawType;
        String details = (request != null && request.getDetails() != null)
                ? request.getDetails().trim()
                : "";
        if (details.length() > 500) {
            details = details.substring(0, 500);
        }

        int currentCount = attempt.getViolationCount() != null ? attempt.getViolationCount() : 0;
        int newCount = currentCount + 1;
        attempt.setViolationCount(newCount);
        examAttemptRepository.save(attempt);

        if (examViolationLogRepository != null) {
            ExamViolationLog violationLog = ExamViolationLog.builder()
                    .attempt(attempt)
                    .violationType(violationType)
                    .details(details.isEmpty() ? null : details)
                    .occurredAt(LocalDateTime.now())
                    .build();
            examViolationLogRepository.save(violationLog);
        }

        log.warn("Giám sát thi [AUDIT]: Sinh viên ID {} (Attempt ID {}, Exam ID {}) vi phạm '{}' (Tổng: {} lần)",
                studentId, attemptId, attempt.getExam().getId(), violationType, newCount);

        return ViolationReportResponseDTO.builder()
                .recorded(true)
                .violationCount(newCount)
                .message("Hệ thống đã ghi nhận cảnh báo rời màn hình thi (" + newCount + " lần).")
                .build();
    }

    @Override
    public boolean hasActiveInProgressAttempt(Long studentId) {
        if (studentId == null) {
            return false;
        }
        List<ExamAttempt> inProgress = examAttemptRepository.findByStudent_IdAndStatus(studentId, AttemptStatus.IN_PROGRESS);
        if (inProgress == null || inProgress.isEmpty()) {
            return false;
        }
        LocalDateTime now = LocalDateTime.now();
        for (ExamAttempt att : inProgress) {
            Exam exam = att.getExam();
            if (exam == null || att.getStartedAt() == null) {
                continue;
            }
            LocalDateTime deadline = att.getStartedAt().plusMinutes(exam.getDurationMinutes());
            boolean withinDuration = now.isBefore(deadline);
            boolean withinExamWindow = exam.getEndTime() == null || !now.isAfter(exam.getEndTime());
            if (withinDuration && withinExamWindow) {
                return true;
            }
        }
        return false;
    }

    @Override
    @Transactional
    public SubmitExamResponseDTO submitExam(Long attemptId, Long studentId) {
        ExamAttempt attempt = getAttemptForUpdateAndVerifyOwner(attemptId, studentId);

        if (attempt.getStatus() != AttemptStatus.IN_PROGRESS) {
            throw new BusinessRuleException("Bài thi này không ở trạng thái đang làm bài!");
        }

        gradeAttempt(attempt);
        LocalDateTime now = LocalDateTime.now();
        LocalDateTime deadline = attempt.getStartedAt().plusMinutes(attempt.getExam().getDurationMinutes());
        boolean timedOut = now.isAfter(deadline.plusSeconds(10));
        attempt.setStatus(timedOut ? AttemptStatus.TIMEOUT : AttemptStatus.SUBMITTED);
        attempt.setSubmittedAt(timedOut ? deadline : now);
        examAttemptRepository.save(attempt);

        Exam exam = attempt.getExam();
        boolean passed = attempt.getTotalScore() >= exam.getPassScore();
        log.info("Sinh viên ID {} nộp bài thi ID {} (Attempt ID {}): Điểm {}/10.0, Đúng {}/{} câu, Đạt: {}",
                studentId, exam.getId(), attemptId, attempt.getTotalScore(), attempt.getCorrectCount(), exam.getTotalQuestions(), passed);

        return SubmitExamResponseDTO.builder()
                .attemptId(attemptId)
                .examId(exam.getId())
                .examTitle(exam.getTitle())
                .totalScore(attempt.getTotalScore())
                .correctCount(attempt.getCorrectCount())
                .totalQuestions(exam.getTotalQuestions())
                .passScore(exam.getPassScore())
                .passed(passed)
                .message("Nộp bài thi thành công!")
                .build();
    }

    @Override
    @Transactional
    public ExamResultResponseDTO getExamResult(Long attemptId, Long studentId) {
        ExamAttempt attempt = getAttemptAndVerifyOwner(attemptId, studentId);

        if (attempt.getStatus() == AttemptStatus.IN_PROGRESS) {
            LocalDateTime deadline = attempt.getStartedAt().plusMinutes(attempt.getExam().getDurationMinutes());
            if (LocalDateTime.now().isAfter(deadline)) {
                attempt.setStatus(AttemptStatus.TIMEOUT);
                attempt.setSubmittedAt(deadline);
                gradeAttempt(attempt);
                examAttemptRepository.save(attempt);
            } else {
                throw new BusinessRuleException("Bài thi vẫn đang trong thời gian làm bài, bạn không thể xem kết quả lúc này!");
            }
        }

        return buildExamResultResponseDTO(attempt);
    }

    @Override
    @Transactional
    public List<StudentAttemptHistoryDTO> getStudentAttemptHistory(Long studentId, Long subjectId) {
        List<ExamAttempt> attempts = examAttemptRepository.findByStudent_IdOrderByStartedAtDesc(studentId);

        return attempts.stream()
                .filter(att -> subjectId == null || att.getExam().getSubject().getId().equals(subjectId))
                .map(att -> {
                    if (att.getStatus() == AttemptStatus.IN_PROGRESS) {
                        LocalDateTime deadline = att.getStartedAt().plusMinutes(att.getExam().getDurationMinutes());
                        if (LocalDateTime.now().isAfter(deadline)) {
                            att.setStatus(AttemptStatus.TIMEOUT);
                            att.setSubmittedAt(deadline);
                            gradeAttempt(att);
                            examAttemptRepository.save(att);
                        }
                    }

                    long durationSeconds = 0L;
                    if (att.getSubmittedAt() != null && att.getStartedAt() != null) {
                        durationSeconds = Math.max(0, Duration.between(att.getStartedAt(), att.getSubmittedAt()).getSeconds());
                    }

                    boolean passed = att.getTotalScore() != null && att.getTotalScore() >= att.getExam().getPassScore();

                    return StudentAttemptHistoryDTO.builder()
                            .attemptId(att.getId())
                            .examId(att.getExam().getId())
                            .examTitle(att.getExam().getTitle())
                            .subjectCode(att.getExam().getSubject().getSubjectCode())
                            .subjectName(att.getExam().getSubject().getSubjectName())
                            .totalScore(att.getTotalScore())
                            .passScore(att.getExam().getPassScore())
                            .passed(passed)
                            .correctCount(att.getCorrectCount())
                            .totalQuestions(att.getExam().getTotalQuestions())
                            .startedAt(att.getStartedAt())
                            .submittedAt(att.getSubmittedAt())
                            .durationSpentSeconds(durationSeconds)
                            .status(att.getStatus())
                            .build();
                })
                .toList();
    }

    @Override
    public ExamResultResponseDTO buildExamResultResponseDTO(ExamAttempt attempt) {
        Exam exam = attempt.getExam();
        List<ResolvedQuestionItem> resolvedItems = resolveAttemptQuestions(attempt);

        long durationSeconds = 0L;
        if (attempt.getSubmittedAt() != null && attempt.getStartedAt() != null) {
            durationSeconds = Math.max(0, Duration.between(attempt.getStartedAt(), attempt.getSubmittedAt()).getSeconds());
        }

        Map<Long, Set<Long>> selectedByQuestion = loadSelectedOptionIdsByQuestion(attempt.getId());
        List<QuestionResultDetailDTO> questionResults = new ArrayList<>();
        int order = 1;
        for (ResolvedQuestionItem item : resolvedItems) {
            Question q = item.question();
            Set<Long> studentSelectedIds = selectedByQuestion.getOrDefault(q.getId(), Set.of());

            boolean isQuestionCorrect = isQuestionAnsweredCorrectly(q, studentSelectedIds);

            List<OptionResultDetailDTO> optionDTOs = q.getOptions().stream()
                    .map(opt -> OptionResultDetailDTO.builder()
                            .optionId(opt.getId())
                            .optionLabel(opt.getOptionLabel())
                            .optionContent(opt.getContent())
                            .selectedByStudent(studentSelectedIds.contains(opt.getId()))
                            .isCorrectOption(opt.isCorrect())
                            .build())
                    .toList();

            questionResults.add(QuestionResultDetailDTO.builder()
                    .questionId(q.getId())
                    .questionOrder(order++)
                    .content(q.getContent())
                    .questionType(q.getQuestionType())
                    .points(item.points())
                    .isCorrect(isQuestionCorrect)
                    .explanation(q.getExplanation())
                    .options(optionDTOs)
                    .studentSelectedOptionIds(new ArrayList<>(studentSelectedIds))
                    .build());
        }

        boolean passed = attempt.getTotalScore() != null && attempt.getTotalScore() >= exam.getPassScore();
        int violationCount = attempt.getViolationCount() != null ? attempt.getViolationCount() : 0;
        List<ExamViolationLogItemDTO> violationItems = (examViolationLogRepository != null && attempt.getId() != null)
                ? examViolationLogRepository.findByAttempt_IdOrderByOccurredAtDesc(attempt.getId()).stream()
                        .map(v -> ExamViolationLogItemDTO.builder()
                                .violationType(v.getViolationType())
                                .details(v.getDetails())
                                .occurredAt(v.getOccurredAt())
                                .build())
                        .toList()
                : List.of();

        return ExamResultResponseDTO.builder()
                .attemptId(attempt.getId())
                .examId(exam.getId())
                .examTitle(exam.getTitle())
                .variantCode(attempt.getVariant() != null ? attempt.getVariant().getVariantCode() : null)
                .subjectName(exam.getSubject().getSubjectName())
                .subjectCode(exam.getSubject().getSubjectCode())
                .totalScore(attempt.getTotalScore())
                .passScore(exam.getPassScore())
                .passed(passed)
                .correctCount(attempt.getCorrectCount())
                .totalQuestions(resolvedItems.size())
                .startedAt(attempt.getStartedAt())
                .submittedAt(attempt.getSubmittedAt())
                .durationSpentSeconds(durationSeconds)
                .status(attempt.getStatus())
                .violationCount(violationCount)
                .violations(violationItems)
                .questions(questionResults)
                .build();
    }

    private static final DateTimeFormatter TREND_DATE_FORMATTER = DateTimeFormatter.ofPattern("dd/MM HH:mm");

    private record ResolvedQuestionItem(Question question, Integer questionOrder, Double points) {}

    private record CompletedAttemptContext(
            List<ExamAttempt> completedAttempts,
            Map<Long, List<Question>> questionsByExamId,
            Map<Long, List<Question>> questionsByVariantId,
            Map<Long, Map<Long, Set<Long>>> selectedOptionsByAttemptAndQuestion
    ) {
        List<Question> resolveQuestionsForAttempt(ExamAttempt att) {
            if (att.getVariant() != null && att.getVariant().getId() != null) {
                return questionsByVariantId.getOrDefault(att.getVariant().getId(), List.of());
            }
            return questionsByExamId.getOrDefault(att.getExam().getId(), List.of());
        }
    }

    private CompletedAttemptContext loadCompletedAttemptContext(Long studentId, Long subjectId) {
        if (studentId == null) {
            return new CompletedAttemptContext(List.of(), Map.of(), Map.of(), Map.of());
        }

        List<ExamAttempt> completedAttempts = examAttemptRepository.findByStudent_IdOrderByStartedAtDesc(studentId).stream()
                .filter(att -> att.getStatus() == AttemptStatus.SUBMITTED || att.getStatus() == AttemptStatus.TIMEOUT)
                .filter(att -> subjectId == null || att.getExam().getSubject().getId().equals(subjectId))
                .toList();

        if (completedAttempts.isEmpty()) {
            return new CompletedAttemptContext(List.of(), Map.of(), Map.of(), Map.of());
        }

        List<Long> attemptIds = completedAttempts.stream().map(ExamAttempt::getId).toList();
        Set<Long> examIdsWithoutVariant = completedAttempts.stream()
                .filter(att -> att.getVariant() == null || att.getVariant().getId() == null)
                .map(att -> att.getExam().getId())
                .collect(Collectors.toSet());
        Set<Long> variantIds = completedAttempts.stream()
                .filter(att -> att.getVariant() != null && att.getVariant().getId() != null)
                .map(att -> att.getVariant().getId())
                .collect(Collectors.toSet());

        Map<Long, List<Question>> questionsByExamId = new HashMap<>();
        if (!examIdsWithoutVariant.isEmpty()) {
            for (ExamQuestion eq : examQuestionRepository.findByExam_IdInOrderByQuestionOrderAsc(examIdsWithoutVariant)) {
                if (eq.getExam() != null && eq.getQuestion() != null) {
                    questionsByExamId.computeIfAbsent(eq.getExam().getId(), k -> new ArrayList<>()).add(eq.getQuestion());
                }
            }
        }

        Map<Long, List<Question>> questionsByVariantId = new HashMap<>();
        if (!variantIds.isEmpty() && examVariantQuestionRepository != null) {
            for (ExamVariantQuestion evq : examVariantQuestionRepository.findByVariant_IdInOrderByQuestionOrderAsc(variantIds)) {
                if (evq.getVariant() != null && evq.getQuestion() != null) {
                    questionsByVariantId.computeIfAbsent(evq.getVariant().getId(), k -> new ArrayList<>()).add(evq.getQuestion());
                }
            }
        }

        Map<Long, Map<Long, Set<Long>>> selectedOptionsByAttemptAndQuestion = new HashMap<>();
        for (AttemptAnswer ans : attemptAnswerRepository.findByAttempt_IdIn(attemptIds)) {
            if (ans.getSelectedOption() == null || ans.getAttempt() == null || ans.getQuestion() == null) {
                continue;
            }
            selectedOptionsByAttemptAndQuestion
                    .computeIfAbsent(ans.getAttempt().getId(), k -> new HashMap<>())
                    .computeIfAbsent(ans.getQuestion().getId(), k -> new HashSet<>())
                    .add(ans.getSelectedOption().getId());
        }

        return new CompletedAttemptContext(completedAttempts, questionsByExamId, questionsByVariantId, selectedOptionsByAttemptAndQuestion);
    }

    @Override
    public StudentMistakeSummaryDTO getStudentMistakes(Long studentId, Long subjectId, DifficultyLevel difficulty) {
        CompletedAttemptContext ctx = loadCompletedAttemptContext(studentId, subjectId);
        if (ctx.completedAttempts().isEmpty()) {
            return StudentMistakeSummaryDTO.builder().build();
        }

        Map<Long, StudentMistakeQuestionDTO> mistakeMap = new LinkedHashMap<>();
        int totalWrongOccurrences = 0;

        for (ExamAttempt att : ctx.completedAttempts()) {
            Exam exam = att.getExam();
            List<Question> attemptQuestions = ctx.resolveQuestionsForAttempt(att);
            Map<Long, Set<Long>> attemptSelections = ctx.selectedOptionsByAttemptAndQuestion().getOrDefault(att.getId(), Map.of());

            for (Question q : attemptQuestions) {
                if (difficulty != null && q.getDifficultyLevel() != difficulty) {
                    continue;
                }

                Set<Long> selectedIds = attemptSelections.getOrDefault(q.getId(), Set.of());
                if (isQuestionAnsweredCorrectly(q, selectedIds)) {
                    continue;
                }

                totalWrongOccurrences++;
                StudentMistakeQuestionDTO existing = mistakeMap.get(q.getId());
                if (existing != null) {
                    existing.setWrongCount(existing.getWrongCount() + 1);
                    continue;
                }

                List<OptionResultDetailDTO> optionDTOs = q.getOptions().stream()
                        .map(opt -> OptionResultDetailDTO.builder()
                                .optionId(opt.getId())
                                .optionLabel(opt.getOptionLabel())
                                .optionContent(opt.getContent())
                                .selectedByStudent(selectedIds.contains(opt.getId()))
                                .isCorrectOption(opt.isCorrect())
                                .build())
                        .toList();

                Subject subj = q.getSubject();
                Chapter chap = q.getChapter();
                LocalDateTime attemptedAt = att.getSubmittedAt() != null ? att.getSubmittedAt() : att.getStartedAt();

                mistakeMap.put(q.getId(), StudentMistakeQuestionDTO.builder()
                        .questionId(q.getId())
                        .content(q.getContent())
                        .questionType(q.getQuestionType())
                        .difficultyLevel(q.getDifficultyLevel())
                        .explanation(q.getExplanation())
                        .subjectId(subj != null ? subj.getId() : null)
                        .subjectCode(subj != null ? subj.getSubjectCode() : "")
                        .subjectName(subj != null ? subj.getSubjectName() : "")
                        .chapterNumber(chap != null ? chap.getChapterNumber() : null)
                        .chapterTitle(chap != null ? chap.getChapterTitle() : "")
                        .wrongCount(1)
                        .unansweredLastTime(selectedIds.isEmpty())
                        .lastExamTitle(exam.getTitle())
                        .lastAttemptId(att.getId())
                        .lastAttemptedAt(attemptedAt)
                        .options(optionDTOs)
                        .build());
            }
        }

        // Ưu tiên câu sinh viên từng chọn nhầm lên trước câu bỏ trống, sau đó theo số lần sai giảm dần
        List<StudentMistakeQuestionDTO> sorted = mistakeMap.values().stream()
                .sorted(Comparator
                        .comparing(StudentMistakeQuestionDTO::isUnansweredLastTime)
                        .thenComparing(StudentMistakeQuestionDTO::getWrongCount, Comparator.reverseOrder())
                        .thenComparing(StudentMistakeQuestionDTO::getLastAttemptedAt,
                                Comparator.nullsLast(Comparator.reverseOrder())))
                .toList();

        int wrongChoiceCount = (int) sorted.stream().filter(q -> !q.isUnansweredLastTime()).count();
        int unansweredCount = sorted.size() - wrongChoiceCount;

        return StudentMistakeSummaryDTO.builder()
                .totalUniqueWrongQuestions(sorted.size())
                .wrongChoiceQuestionsCount(wrongChoiceCount)
                .unansweredQuestionsCount(unansweredCount)
                .totalWrongOccurrences(totalWrongOccurrences)
                .questions(sorted)
                .build();
    }

    @Override
    public StudentAnalyticsDTO getStudentAnalytics(Long studentId, Long subjectId) {
        CompletedAttemptContext ctx = loadCompletedAttemptContext(studentId, subjectId);
        List<ExamAttempt> attemptsDesc = ctx.completedAttempts();
        if (attemptsDesc.isEmpty()) {
            return StudentAnalyticsDTO.builder()
                    .difficultyMasteries(buildDifficultyItems(Map.of(), Map.of()))
                    .build();
        }

        List<ExamAttempt> attemptsAsc = new ArrayList<>(attemptsDesc);
        Collections.reverse(attemptsAsc);

        List<StudentAnalyticsDTO.ScoreTrendPoint> scoreTrend = new ArrayList<>();
        int passedCount = 0;
        double sumScore = 0.0;
        double bestScore = 0.0;

        for (ExamAttempt att : attemptsAsc) {
            Exam exam = att.getExam();
            double score = att.getTotalScore() != null ? att.getTotalScore() : 0.0;
            boolean passed = score >= exam.getPassScore();
            if (passed) passedCount++;
            sumScore += score;
            if (score > bestScore) bestScore = score;

            LocalDateTime ts = att.getSubmittedAt() != null ? att.getSubmittedAt() : att.getStartedAt();
            scoreTrend.add(StudentAnalyticsDTO.ScoreTrendPoint.builder()
                    .attemptId(att.getId())
                    .examTitle(exam.getTitle())
                    .subjectCode(exam.getSubject().getSubjectCode())
                    .submittedAtLabel(ts != null ? TREND_DATE_FORMATTER.format(ts) : "")
                    .score(score)
                    .passScore(exam.getPassScore())
                    .passed(passed)
                    .build());
        }

        Map<Long, int[]> chapterCounters = new LinkedHashMap<>();
        Map<Long, Chapter> chapterEntities = new LinkedHashMap<>();
        Map<DifficultyLevel, Integer> diffTotal = new EnumMap<>(DifficultyLevel.class);
        Map<DifficultyLevel, Integer> diffCorrect = new EnumMap<>(DifficultyLevel.class);
        int totalQuestionsAttempted = 0;
        int totalCorrectAnswers = 0;

        for (ExamAttempt att : attemptsDesc) {
            List<Question> attemptQuestions = ctx.resolveQuestionsForAttempt(att);
            Map<Long, Set<Long>> attemptSelections = ctx.selectedOptionsByAttemptAndQuestion().getOrDefault(att.getId(), Map.of());

            for (Question q : attemptQuestions) {
                Set<Long> selectedIds = attemptSelections.getOrDefault(q.getId(), Set.of());
                boolean correct = isQuestionAnsweredCorrectly(q, selectedIds);

                totalQuestionsAttempted++;
                if (correct) totalCorrectAnswers++;

                Chapter chap = q.getChapter();
                if (chap != null) {
                    chapterEntities.putIfAbsent(chap.getId(), chap);
                    int[] counts = chapterCounters.computeIfAbsent(chap.getId(), k -> new int[2]);
                    counts[0]++; // total
                    if (correct) counts[1]++; // correct
                }

                DifficultyLevel diff = q.getDifficultyLevel();
                if (diff != null) {
                    diffTotal.merge(diff, 1, Integer::sum);
                    if (correct) diffCorrect.merge(diff, 1, Integer::sum);
                }
            }
        }

        List<StudentAnalyticsDTO.ChapterMasteryItem> chapterItems = chapterEntities.entrySet().stream()
                .map(entry -> {
                    Chapter chap = entry.getValue();
                    int[] counts = chapterCounters.get(entry.getKey());
                    int total = counts[0];
                    int correct = counts[1];
                    double acc = total > 0 ? Math.round((correct * 1000.0) / total) / 10.0 : 0.0;
                    Subject subj = chap.getSubject();
                    return StudentAnalyticsDTO.ChapterMasteryItem.builder()
                            .subjectId(subj != null ? subj.getId() : null)
                            .subjectCode(subj != null ? subj.getSubjectCode() : "")
                            .subjectName(subj != null ? subj.getSubjectName() : "")
                            .chapterId(chap.getId())
                            .chapterNumber(chap.getChapterNumber())
                            .chapterTitle(chap.getChapterTitle())
                            .correctCount(correct)
                            .totalCount(total)
                            .accuracyPercent(acc)
                            .build();
                })
                .sorted(Comparator
                        .comparingDouble(StudentAnalyticsDTO.ChapterMasteryItem::getAccuracyPercent)
                        .thenComparing(StudentAnalyticsDTO.ChapterMasteryItem::getTotalCount, Comparator.reverseOrder()))
                .toList();

        int totalAttempts = attemptsDesc.size();
        double passRate = Math.round((passedCount * 1000.0) / totalAttempts) / 10.0;
        double avgScore = Math.round((sumScore * 10.0) / totalAttempts) / 10.0;
        double overallAccuracy = totalQuestionsAttempted > 0
                ? Math.round((totalCorrectAnswers * 1000.0) / totalQuestionsAttempted) / 10.0
                : 0.0;

        return StudentAnalyticsDTO.builder()
                .totalCompletedAttempts(totalAttempts)
                .passedAttempts(passedCount)
                .passRatePercent(passRate)
                .averageScore(avgScore)
                .bestScore(bestScore)
                .totalQuestionsAttempted(totalQuestionsAttempted)
                .totalCorrectAnswers(totalCorrectAnswers)
                .overallAccuracyPercent(overallAccuracy)
                .scoreTrend(scoreTrend)
                .chapterMasteries(chapterItems)
                .difficultyMasteries(buildDifficultyItems(diffTotal, diffCorrect))
                .build();
    }

    private List<StudentAnalyticsDTO.DifficultyMasteryItem> buildDifficultyItems(
            Map<DifficultyLevel, Integer> diffTotal,
            Map<DifficultyLevel, Integer> diffCorrect) {
        List<StudentAnalyticsDTO.DifficultyMasteryItem> items = new ArrayList<>();
        for (DifficultyLevel level : DifficultyLevel.values()) {
            int total = diffTotal.getOrDefault(level, 0);
            int correct = diffCorrect.getOrDefault(level, 0);
            double acc = total > 0 ? Math.round((correct * 1000.0) / total) / 10.0 : 0.0;
            String label = switch (level) {
                case EASY -> "Dễ";
                case MEDIUM -> "Trung bình";
                case HARD -> "Khó";
            };
            items.add(StudentAnalyticsDTO.DifficultyMasteryItem.builder()
                    .difficultyLevel(level)
                    .label(label)
                    .correctCount(correct)
                    .totalCount(total)
                    .accuracyPercent(acc)
                    .build());
        }
        return items;
    }

    private void gradeAttempt(ExamAttempt attempt) {
        List<ResolvedQuestionItem> resolvedItems = resolveAttemptQuestions(attempt);
        Map<Long, Set<Long>> selectedByQuestion = loadSelectedOptionIdsByQuestion(attempt.getId());

        BigDecimal totalScore = BigDecimal.ZERO;
        int correctCount = 0;

        for (ResolvedQuestionItem item : resolvedItems) {
            Question q = item.question();
            BigDecimal questionPoints = BigDecimal.valueOf(item.points());
            Set<Long> studentSelectedOptionIds = selectedByQuestion.getOrDefault(q.getId(), Set.of());

            if (isQuestionAnsweredCorrectly(q, studentSelectedOptionIds)) {
                totalScore = totalScore.add(questionPoints);
                correctCount++;
            }
        }

        double finalScore = Math.min(10.0, totalScore.setScale(2, RoundingMode.HALF_UP).doubleValue());
        attempt.setTotalScore(finalScore);
        attempt.setCorrectCount(correctCount);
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

    private List<ResolvedQuestionItem> resolveAttemptQuestions(ExamAttempt attempt) {
        if (attempt.getVariant() != null) {
            Long variantId = attempt.getVariant().getId();
            List<ExamVariantQuestion> evqList = (examVariantQuestionRepository != null && variantId != null)
                    ? examVariantQuestionRepository.findByVariant_IdOrderByQuestionOrderAsc(variantId)
                    : (attempt.getVariant().getVariantQuestions() != null
                            ? attempt.getVariant().getVariantQuestions()
                            : List.of());
            return evqList.stream()
                    .map(evq -> new ResolvedQuestionItem(evq.getQuestion(), evq.getQuestionOrder(), evq.getPoints()))
                    .toList();
        }
        Long examId = attempt.getExam().getId();
        List<ExamQuestion> eqList = examQuestionRepository.findByExam_IdOrderByQuestionOrderAsc(examId);
        return eqList.stream()
                .map(eq -> new ResolvedQuestionItem(eq.getQuestion(), eq.getQuestionOrder(), eq.getPoints()))
                .toList();
    }

    private Question resolveQuestionForSaveAnswer(ExamAttempt attempt, Long examId, Long questionId) {
        if (attempt.getVariant() != null) {
            Long variantId = attempt.getVariant().getId();
            if (examVariantQuestionRepository != null && variantId != null) {
                return examVariantQuestionRepository.findByVariant_IdAndQuestion_Id(variantId, questionId)
                        .map(ExamVariantQuestion::getQuestion)
                        .orElseThrow(() -> new BusinessRuleException("Câu hỏi ID " + questionId + " không thuộc mã đề thi của bạn!"));
            }
            List<ExamVariantQuestion> vQuestions = attempt.getVariant().getVariantQuestions() != null
                    ? attempt.getVariant().getVariantQuestions()
                    : List.of();
            return vQuestions.stream()
                    .filter(evq -> evq.getQuestion() != null && questionId.equals(evq.getQuestion().getId()))
                    .map(ExamVariantQuestion::getQuestion)
                    .findFirst()
                    .orElseThrow(() -> new BusinessRuleException("Câu hỏi ID " + questionId + " không thuộc mã đề thi của bạn!"));
        }
        ExamQuestion eq = examQuestionRepository.findByExam_IdAndQuestion_Id(examId, questionId)
                .orElseThrow(() -> new BusinessRuleException("Câu hỏi ID " + questionId + " không thuộc đề thi này!"));
        return eq.getQuestion();
    }

    private Map<Long, Set<Long>> loadSelectedOptionIdsByQuestion(Long attemptId) {
        if (attemptId == null) {
            return Map.of();
        }
        Map<Long, Set<Long>> result = new HashMap<>();
        List<AttemptAnswer> answers = attemptAnswerRepository.findByAttempt_Id(attemptId);
        if (answers == null) {
            return result;
        }
        for (AttemptAnswer ans : answers) {
            if (ans.getQuestion() == null || ans.getSelectedOption() == null) {
                continue;
            }
            result.computeIfAbsent(ans.getQuestion().getId(), k -> new LinkedHashSet<>())
                    .add(ans.getSelectedOption().getId());
        }
        return result;
    }

    private boolean isQuestionAnsweredCorrectly(Question q, Set<Long> studentSelectedIds) {
        if (studentSelectedIds == null || studentSelectedIds.isEmpty()) {
            return false;
        }
        Set<Long> correctOptionIds = q.getOptions().stream()
                .filter(QuestionOption::isCorrect)
                .map(QuestionOption::getId)
                .collect(Collectors.toSet());
        if (q.getQuestionType() == QuestionType.SINGLE_CHOICE || q.getQuestionType() == QuestionType.TRUE_FALSE) {
            return studentSelectedIds.size() == 1 && correctOptionIds.equals(studentSelectedIds);
        }
        if (q.getQuestionType() == QuestionType.MULTIPLE_CHOICE) {
            return correctOptionIds.equals(studentSelectedIds);
        }
        return false;
    }

    private ExamAttempt getAttemptAndVerifyOwner(Long attemptId, Long studentId) {
        ExamAttempt attempt = examAttemptRepository.findById(attemptId)
                .orElseThrow(() -> new ResourceNotFoundException("Không tìm thấy lượt làm bài ID: " + attemptId));

        verifyAttemptOwner(attempt, attemptId, studentId);
        return attempt;
    }

    private ExamAttempt getAttemptForUpdateAndVerifyOwner(Long attemptId, Long studentId) {
        ExamAttempt attempt = examAttemptRepository.findByIdForUpdate(attemptId)
                .or(() -> examAttemptRepository.findById(attemptId))
                .orElseThrow(() -> new ResourceNotFoundException("Không tìm thấy lượt làm bài ID: " + attemptId));

        verifyAttemptOwner(attempt, attemptId, studentId);
        return attempt;
    }

    private void verifyAttemptOwner(ExamAttempt attempt, Long attemptId, Long studentId) {
        if (attempt.getStudent() != null && !attempt.getStudent().getId().equals(studentId)) {
            log.warn("Truy cập trái phép IDOR: Sinh viên ID {} cố gắng truy cập lượt thi ID {} của sinh viên khác", studentId, attemptId);
            throw new AccessDeniedException("Bạn không có quyền truy cập vào bài thi này!");
        }
    }

    private ExamTakeResponseDTO buildExamTakeResponseDTO(ExamAttempt attempt) {
        Exam exam = attempt.getExam();
        List<ResolvedQuestionItem> resolvedItems = resolveAttemptQuestions(attempt);
        Map<Long, Set<Long>> selectedByQuestion = loadSelectedOptionIdsByQuestion(attempt.getId());

        long attemptSeed = attempt.getId() != null ? attempt.getId() : 0L;
        List<ResolvedQuestionItem> orderedList = new ArrayList<>(resolvedItems);
        // Xáo trộn thứ tự câu hỏi ổn định theo attemptId để F5 không bị đổi thứ tự
        if (exam.isShuffleQuestions()) {
            Collections.shuffle(orderedList, new Random(attemptSeed * 31L + 17L));
        }

        OptionLabel[] optionLabels = OptionLabel.values();
        List<ExamQuestionTakeDTO> questionTakeDTOs = new ArrayList<>();
        int displayOrder = 1;
        for (ResolvedQuestionItem item : orderedList) {
            Question q = item.question();
            List<QuestionOption> rawOptions = new ArrayList<>(q.getOptions() != null ? q.getOptions() : List.of());

            // Xáo trộn đáp án ổn định theo (attemptId, questionId), giữ nguyên câu TRUE_FALSE
            boolean shouldShuffleOptions = exam.isShuffleOptions()
                    && q.getQuestionType() != QuestionType.TRUE_FALSE
                    && rawOptions.size() > 1;
            if (shouldShuffleOptions) {
                long qSeed = q.getId() != null ? q.getId() : 0L;
                Collections.shuffle(rawOptions, new Random(attemptSeed * 1009L + qSeed * 53L));
            }

            List<ExamOptionTakeDTO> options = new ArrayList<>(rawOptions.size());
            for (int idx = 0; idx < rawOptions.size(); idx++) {
                QuestionOption opt = rawOptions.get(idx);
                OptionLabel displayLabel = (shouldShuffleOptions && idx < optionLabels.length)
                        ? optionLabels[idx]
                        : opt.getOptionLabel();
                options.add(ExamOptionTakeDTO.builder()
                        .optionId(opt.getId())
                        .optionLabel(displayLabel)
                        .optionContent(opt.getContent())
                        .build()); // Tuyệt đối KHÔNG truyền isCorrect xuống client!
            }

            List<Long> selectedOptionIds = new ArrayList<>(selectedByQuestion.getOrDefault(q.getId(), Set.of()));

            questionTakeDTOs.add(ExamQuestionTakeDTO.builder()
                    .questionId(q.getId())
                    .questionOrder(displayOrder++)
                    .content(q.getContent())
                    .questionType(q.getQuestionType())
                    .points(item.points())
                    .options(options)
                    .selectedOptionIds(selectedOptionIds)
                    .build()); // Tuyệt đối KHÔNG truyền explanation xuống client!
        }

        long remainingSeconds = Math.max(0, Duration.between(
                LocalDateTime.now(),
                attempt.getStartedAt().plusMinutes(exam.getDurationMinutes())
        ).getSeconds());

        return ExamTakeResponseDTO.builder()
                .attemptId(attempt.getId())
                .examId(exam.getId())
                .examTitle(exam.getTitle())
                .variantCode(attempt.getVariant() != null ? attempt.getVariant().getVariantCode() : null)
                .subjectName(exam.getSubject().getSubjectName())
                .durationMinutes(exam.getDurationMinutes())
                .startedAt(attempt.getStartedAt())
                .remainingSeconds(remainingSeconds)
                .violationCount(attempt.getViolationCount() != null ? attempt.getViolationCount() : 0)
                .questions(questionTakeDTOs)
                .build();
    }
}
