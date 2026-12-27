package com.exam.aiquiz.service.impl;

import com.exam.aiquiz.dto.ExamProctoringResponseDTO;
import com.exam.aiquiz.dto.ExamViolationLogItemDTO;
import com.exam.aiquiz.dto.ProctorAttemptItemDTO;
import com.exam.aiquiz.dto.ProctorForceSubmitResultDTO;
import com.exam.aiquiz.entity.Exam;
import com.exam.aiquiz.entity.ExamAttempt;
import com.exam.aiquiz.entity.ExamViolationLog;
import com.exam.aiquiz.entity.User;
import com.exam.aiquiz.enums.AttemptStatus;
import com.exam.aiquiz.exception.ResourceNotFoundException;
import com.exam.aiquiz.repository.AttemptAnswerRepository;
import com.exam.aiquiz.repository.ExamAttemptRepository;
import com.exam.aiquiz.repository.ExamRepository;
import com.exam.aiquiz.repository.ExamViolationLogRepository;
import com.exam.aiquiz.service.ExamProctoringService;
import com.exam.aiquiz.service.StudentExamService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Duration;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.*;

@Service
@RequiredArgsConstructor
@Slf4j
@Transactional(readOnly = true)
public class ExamProctoringServiceImpl implements ExamProctoringService {

    private static final DateTimeFormatter REFRESH_TIME_FORMATTER = DateTimeFormatter.ofPattern("HH:mm:ss");

    private final ExamRepository examRepository;
    private final ExamAttemptRepository examAttemptRepository;
    private final AttemptAnswerRepository attemptAnswerRepository;
    private final ExamViolationLogRepository examViolationLogRepository;
    private final StudentExamService studentExamService;

    @Override
    public ExamProctoringResponseDTO getProctoringSnapshot(
            Long examId,
            Long operatorId,
            boolean isAdmin,
            String statusFilter,
            String searchStudent) {
        Exam exam = getExamAndVerifyPermission(examId, operatorId, isAdmin);
        List<ExamAttempt> allAttempts = examAttemptRepository.findByExam_IdOrderByStartedAtDesc(examId);

        LocalDateTime now = LocalDateTime.now();
        List<Long> attemptIds = allAttempts.stream().map(ExamAttempt::getId).toList();

        Map<Long, Integer> answeredCountMap = new HashMap<>();
        if (!attemptIds.isEmpty()) {
            for (Object[] row : attemptAnswerRepository.countDistinctAnsweredQuestionsByAttemptIds(attemptIds)) {
                if (row != null && row.length >= 2 && row[0] != null && row[1] != null) {
                    answeredCountMap.put(((Number) row[0]).longValue(), ((Number) row[1]).intValue());
                }
            }
        }

        Map<Long, List<ExamViolationLogItemDTO>> violationLogMap = new HashMap<>();
        if (!attemptIds.isEmpty()) {
            for (ExamViolationLog logEntry : examViolationLogRepository.findByAttempt_IdInOrderByOccurredAtDesc(attemptIds)) {
                if (logEntry.getAttempt() == null) {
                    continue;
                }
                violationLogMap.computeIfAbsent(logEntry.getAttempt().getId(), k -> new ArrayList<>())
                        .add(ExamViolationLogItemDTO.builder()
                                .violationType(logEntry.getViolationType())
                                .details(logEntry.getDetails())
                                .occurredAt(logEntry.getOccurredAt())
                                .build());
            }
        }

        int totalQuestions = exam.getTotalQuestions() != null ? exam.getTotalQuestions() : 0;
        int durationMinutes = exam.getDurationMinutes() != null ? exam.getDurationMinutes() : 0;

        int inProgressCount = 0;
        int completedCount = 0;
        int flaggedStudentCount = 0;
        int totalViolations = 0;
        int expiredInProgressCount = 0;

        List<ProctorAttemptItemDTO> items = new ArrayList<>(allAttempts.size());
        for (ExamAttempt att : allAttempts) {
            int violations = att.getViolationCount() != null ? att.getViolationCount() : 0;
            if (violations > 0) {
                flaggedStudentCount++;
                totalViolations += violations;
            }

            long remainingSeconds = 0L;
            boolean expired = false;
            if (att.getStatus() == AttemptStatus.IN_PROGRESS) {
                inProgressCount++;
                if (att.getStartedAt() != null) {
                    LocalDateTime deadline = att.getStartedAt().plusMinutes(durationMinutes);
                    remainingSeconds = Math.max(0L, Duration.between(now, deadline).getSeconds());
                    expired = now.isAfter(deadline);
                    if (expired) {
                        expiredInProgressCount++;
                    }
                }
            } else {
                completedCount++;
            }

            User student = att.getStudent();
            items.add(ProctorAttemptItemDTO.builder()
                    .attemptId(att.getId())
                    .studentId(student != null ? student.getId() : null)
                    .studentFullName(student != null ? student.getFullName() : "—")
                    .studentUsername(student != null ? student.getUsername() : "—")
                    .studentEmail(student != null ? student.getEmail() : "")
                    .variantCode(att.getVariant() != null ? att.getVariant().getVariantCode() : null)
                    .status(att.getStatus())
                    .answeredCount(answeredCountMap.getOrDefault(att.getId(), 0))
                    .totalQuestions(totalQuestions)
                    .startedAt(att.getStartedAt())
                    .submittedAt(att.getSubmittedAt())
                    .remainingSeconds(remainingSeconds)
                    .expired(expired)
                    .totalScore(att.getTotalScore())
                    .correctCount(att.getCorrectCount())
                    .violationCount(violations)
                    .recentViolations(violationLogMap.getOrDefault(att.getId(), List.of()))
                    .build());
        }

        String normalizedFilter = statusFilter != null ? statusFilter.trim().toUpperCase(Locale.ROOT) : "ALL";
        String kw = searchStudent != null ? searchStudent.trim().toLowerCase(Locale.ROOT) : "";

        List<ProctorAttemptItemDTO> filtered = items.stream()
                .filter(item -> switch (normalizedFilter) {
                    case "IN_PROGRESS" -> item.getStatus() == AttemptStatus.IN_PROGRESS;
                    case "FLAGGED" -> item.getViolationCount() > 0;
                    case "COMPLETED" -> item.getStatus() != AttemptStatus.IN_PROGRESS;
                    default -> true;
                })
                .filter(item -> kw.isEmpty()
                        || item.getStudentFullName().toLowerCase(Locale.ROOT).contains(kw)
                        || item.getStudentUsername().toLowerCase(Locale.ROOT).contains(kw)
                        || (item.getStudentEmail() != null && item.getStudentEmail().toLowerCase(Locale.ROOT).contains(kw))
                        || (item.getVariantCode() != null && item.getVariantCode().toLowerCase(Locale.ROOT).contains(kw)))
                .sorted(Comparator
                        .comparing((ProctorAttemptItemDTO item) -> item.getStatus() != AttemptStatus.IN_PROGRESS)
                        .thenComparing(ProctorAttemptItemDTO::getViolationCount, Comparator.reverseOrder())
                        .thenComparing(ProctorAttemptItemDTO::getStartedAt, Comparator.nullsLast(Comparator.reverseOrder())))
                .toList();

        return ExamProctoringResponseDTO.builder()
                .examId(exam.getId())
                .examTitle(exam.getTitle())
                .subjectCode(exam.getSubject() != null ? exam.getSubject().getSubjectCode() : "")
                .subjectName(exam.getSubject() != null ? exam.getSubject().getSubjectName() : "")
                .examStatus(exam.getStatus())
                .durationMinutes(durationMinutes)
                .totalQuestions(totalQuestions)
                .passScore(exam.getPassScore())
                .totalAttempts(allAttempts.size())
                .inProgressCount(inProgressCount)
                .completedCount(completedCount)
                .flaggedStudentCount(flaggedStudentCount)
                .totalViolations(totalViolations)
                .expiredInProgressCount(expiredInProgressCount)
                .lastRefreshedAt(REFRESH_TIME_FORMATTER.format(now))
                .attempts(filtered)
                .build();
    }

    @Override
    @Transactional
    public ProctorForceSubmitResultDTO forceSubmitAttempt(
            Long examId,
            Long attemptId,
            Long operatorId,
            boolean isAdmin,
            String reason) {
        getExamAndVerifyPermission(examId, operatorId, isAdmin);
        return studentExamService.forceFinalizeAttempt(examId, attemptId, reason);
    }

    @Override
    @Transactional
    public ProctorForceSubmitResultDTO forceSubmitAllExpired(Long examId, Long operatorId, boolean isAdmin) {
        Exam exam = getExamAndVerifyPermission(examId, operatorId, isAdmin);
        int durationMinutes = exam.getDurationMinutes() != null ? exam.getDurationMinutes() : 0;
        LocalDateTime now = LocalDateTime.now();

        List<ExamAttempt> expiredAttempts = examAttemptRepository.findByExam_IdOrderByStartedAtDesc(examId).stream()
                .filter(att -> att.getStatus() == AttemptStatus.IN_PROGRESS)
                .filter(att -> att.getStartedAt() != null && now.isAfter(att.getStartedAt().plusMinutes(durationMinutes)))
                .toList();

        int finalized = 0;
        for (ExamAttempt att : expiredAttempts) {
            studentExamService.forceFinalizeAttempt(examId, att.getId(), "Giám thị đóng các lượt thi đã quá giờ làm bài");
            finalized++;
        }

        String msg = finalized > 0
                ? "Đã thu bài và chấm điểm " + finalized + " lượt thi quá giờ."
                : "Hiện không có lượt thi quá giờ nào cần thu.";

        return ProctorForceSubmitResultDTO.builder()
                .success(true)
                .affectedCount(finalized)
                .message(msg)
                .build();
    }

    private Exam getExamAndVerifyPermission(Long examId, Long operatorId, boolean isAdmin) {
        Exam exam = examRepository.findById(examId)
                .orElseThrow(() -> new ResourceNotFoundException("Không tìm thấy đề thi với ID: " + examId));

        if (!isAdmin && (exam.getCreatedBy() == null || !exam.getCreatedBy().getId().equals(operatorId))) {
            log.warn("Truy cập trái phép IDOR Giám sát thi: User ID {} cố gắng truy cập đề thi ID {}", operatorId, examId);
            throw new AccessDeniedException("Bạn không có quyền giám sát phòng thi của đề thi này!");
        }
        return exam;
    }
}
