package com.exam.aiquiz.service.impl;

import com.exam.aiquiz.dto.*;
import com.exam.aiquiz.entity.AttemptAnswer;
import com.exam.aiquiz.entity.Exam;
import com.exam.aiquiz.entity.ExamAttempt;
import com.exam.aiquiz.entity.ExamQuestion;
import com.exam.aiquiz.entity.Question;
import com.exam.aiquiz.entity.QuestionOption;
import com.exam.aiquiz.enums.AttemptStatus;
import com.exam.aiquiz.enums.QuestionType;
import com.exam.aiquiz.exception.ResourceNotFoundException;
import com.exam.aiquiz.repository.AttemptAnswerRepository;
import com.exam.aiquiz.repository.ExamAttemptRepository;
import com.exam.aiquiz.repository.ExamQuestionRepository;
import com.exam.aiquiz.repository.ExamRepository;
import com.exam.aiquiz.service.StudentExamService;
import com.exam.aiquiz.service.ExamStatisticsService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
@Slf4j
@Transactional(readOnly = true)
public class ExamStatisticsServiceImpl implements ExamStatisticsService {

    private final ExamRepository examRepository;
    private final ExamAttemptRepository examAttemptRepository;
    private final ExamQuestionRepository examQuestionRepository;
    private final AttemptAnswerRepository attemptAnswerRepository;
    private final StudentExamService studentExamService;

    private static final DateTimeFormatter DATE_TIME_FORMATTER = DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm:ss");

    @Override
    @Transactional
    public ExamStatisticsResponseDTO getExamStatistics(Long examId, Long teacherId, boolean isAdmin, String searchStudent) {
        Exam exam = getExamAndVerifyPermission(examId, teacherId, isAdmin);

        List<ExamAttempt> allAttempts = examAttemptRepository.findByExam_IdOrderByStartedAtDesc(examId);

        // Chuẩn hóa và lọc các bài thi đã kết thúc (SUBMITTED hoặc TIMEOUT)
        List<ExamAttempt> completedAttempts = new ArrayList<>();
        LocalDateTime now = LocalDateTime.now();

        for (ExamAttempt att : allAttempts) {
            if (att.getStatus() == AttemptStatus.IN_PROGRESS) {
                LocalDateTime deadline = att.getStartedAt().plusMinutes(exam.getDurationMinutes());
                if (now.isAfter(deadline)) {
                    // Giao lại cho submitExam chấm điểm và chốt trạng thái trước để không tự chặn chính mình trong cùng persistence context
                    studentExamService.submitExam(att.getId(), att.getStudent().getId());
                    if (att.getStatus() == AttemptStatus.IN_PROGRESS) {
                        att.setStatus(AttemptStatus.TIMEOUT);
                        att.setSubmittedAt(deadline);
                    }
                }
            }
            if (att.getStatus() == AttemptStatus.SUBMITTED || att.getStatus() == AttemptStatus.TIMEOUT) {
                completedAttempts.add(att);
            }
        }

        int totalAttempts = completedAttempts.size();
        double averageScore = 0.0;
        double maxScore = 0.0;
        double minScore = 0.0;
        int passedCount = 0;
        int failedCount = 0;
        double passRate = 0.0;
        ScoreDistributionDTO scoreDistribution = new ScoreDistributionDTO();

        if (totalAttempts > 0) {
            double sumScore = 0.0;
            double max = Double.MIN_VALUE;
            double min = Double.MAX_VALUE;

            for (ExamAttempt att : completedAttempts) {
                double score = att.getTotalScore() != null ? att.getTotalScore() : 0.0;
                sumScore += score;
                if (score > max) max = score;
                if (score < min) min = score;

                if (score >= exam.getPassScore()) {
                    passedCount++;
                }

                // Phổ điểm 5 khoảng: [0 - 2), [2 - 4), [4 - 6), [6 - 8), [8 - 10]
                if (score < 2.0) {
                    scoreDistribution.setRange0To2(scoreDistribution.getRange0To2() + 1);
                } else if (score < 4.0) {
                    scoreDistribution.setRange2To4(scoreDistribution.getRange2To4() + 1);
                } else if (score < 6.0) {
                    scoreDistribution.setRange4To6(scoreDistribution.getRange4To6() + 1);
                } else if (score < 8.0) {
                    scoreDistribution.setRange6To8(scoreDistribution.getRange6To8() + 1);
                } else {
                    scoreDistribution.setRange8To10(scoreDistribution.getRange8To10() + 1);
                }
            }

            failedCount = totalAttempts - passedCount;
            averageScore = Math.round((sumScore / totalAttempts) * 100.0) / 100.0;
            maxScore = Math.round(max * 100.0) / 100.0;
            minScore = Math.round(min * 100.0) / 100.0;
            passRate = Math.round(((double) passedCount / totalAttempts) * 10000.0) / 100.0;
        }

        // Lọc danh sách sinh viên hiển thị theo từ khóa tìm kiếm (nếu có)
        String kw = (searchStudent != null) ? searchStudent.trim().toLowerCase() : "";
        List<TeacherAttemptItemDTO> attemptItems = new ArrayList<>();
        int stt = 1;

        for (ExamAttempt att : completedAttempts) {
            String studentName = att.getStudent() != null ? att.getStudent().getFullName() : "";
            String username = att.getStudent() != null ? att.getStudent().getUsername() : "";
            String email = att.getStudent() != null ? att.getStudent().getEmail() : "";

            if (!kw.isEmpty()) {
                boolean match = studentName.toLowerCase().contains(kw)
                        || username.toLowerCase().contains(kw)
                        || email.toLowerCase().contains(kw);
                if (!match) continue;
            }

            long durationSeconds = 0L;
            if (att.getSubmittedAt() != null && att.getStartedAt() != null) {
                durationSeconds = Math.max(0, Duration.between(att.getStartedAt(), att.getSubmittedAt()).getSeconds());
            }

            boolean passed = att.getTotalScore() != null && att.getTotalScore() >= exam.getPassScore();

            attemptItems.add(TeacherAttemptItemDTO.builder()
                    .stt(stt++)
                    .attemptId(att.getId())
                    .studentId(att.getStudent() != null ? att.getStudent().getId() : null)
                    .studentFullName(studentName)
                    .studentUsername(username)
                    .studentEmail(email)
                    .startedAt(att.getStartedAt())
                    .submittedAt(att.getSubmittedAt())
                    .durationSpentSeconds(durationSeconds)
                    .status(att.getStatus())
                    .correctCount(att.getCorrectCount())
                    .totalQuestions(exam.getTotalQuestions())
                    .totalScore(att.getTotalScore())
                    .passed(passed)
                    .violationCount(att.getViolationCount() != null ? att.getViolationCount() : 0)
                    .build());
        }

        return ExamStatisticsResponseDTO.builder()
                .examId(exam.getId())
                .examTitle(exam.getTitle())
                .subjectName(exam.getSubject().getSubjectName())
                .subjectCode(exam.getSubject().getSubjectCode())
                .passScore(exam.getPassScore())
                .totalQuestions(exam.getTotalQuestions())
                .durationMinutes(exam.getDurationMinutes())
                .status(exam.getStatus())
                .totalAttempts(totalAttempts)
                .averageScore(averageScore)
                .maxScore(maxScore)
                .minScore(minScore)
                .passedCount(passedCount)
                .failedCount(failedCount)
                .passRate(passRate)
                .scoreDistribution(scoreDistribution)
                .attempts(attemptItems)
                .questionErrorStats(computeQuestionErrorStats(exam, completedAttempts))
                .build();
    }

    private List<QuestionErrorStatDTO> computeQuestionErrorStats(Exam exam, List<ExamAttempt> completedAttempts) {
        if (exam == null || completedAttempts == null || completedAttempts.isEmpty()) {
            return List.of();
        }

        List<ExamQuestion> examQuestions = examQuestionRepository.findByExam_IdOrderByQuestionOrderAsc(exam.getId());
        if (examQuestions == null || examQuestions.isEmpty()) {
            return List.of();
        }

        List<Long> attemptIds = completedAttempts.stream()
                .map(ExamAttempt::getId)
                .filter(id -> id != null)
                .toList();

        // Batch fetch 1 lần toàn bộ AttemptAnswer của tất cả lượt thi để loại bỏ N+1 query
        Map<Long, Map<Long, Set<Long>>> selectedByAttemptAndQuestion = new HashMap<>();
        if (!attemptIds.isEmpty()) {
            for (AttemptAnswer ans : attemptAnswerRepository.findByAttempt_IdIn(attemptIds)) {
                if (ans.getAttempt() == null || ans.getQuestion() == null || ans.getSelectedOption() == null) {
                    continue;
                }
                selectedByAttemptAndQuestion
                        .computeIfAbsent(ans.getAttempt().getId(), k -> new HashMap<>())
                        .computeIfAbsent(ans.getQuestion().getId(), k -> new HashSet<>())
                        .add(ans.getSelectedOption().getId());
            }
        }

        Map<Long, QuestionErrorStatDTO> statsMap = new LinkedHashMap<>();
        int fallbackOrder = 1;
        for (ExamQuestion eq : examQuestions) {
            Question q = eq.getQuestion();
            if (q == null || q.getId() == null) {
                continue;
            }
            int order = eq.getQuestionOrder() != null ? eq.getQuestionOrder() : fallbackOrder++;
            QuestionErrorStatDTO stat = QuestionErrorStatDTO.builder()
                    .questionId(q.getId())
                    .questionOrder(order)
                    .content(q.getContent())
                    .totalResponses(0)
                    .wrongCount(0)
                    .wrongRate(0.0)
                    .build();

            Set<Long> correctOptionIds = q.getOptions() == null
                    ? Set.of()
                    : q.getOptions().stream()
                            .filter(QuestionOption::isCorrect)
                            .map(QuestionOption::getId)
                            .collect(Collectors.toSet());

            for (ExamAttempt att : completedAttempts) {
                Set<Long> chosen = selectedByAttemptAndQuestion
                        .getOrDefault(att.getId(), Map.of())
                        .getOrDefault(q.getId(), Set.of());
                boolean isCorrect = isQuestionAnsweredCorrectly(q, chosen, correctOptionIds);
                stat.setTotalResponses(stat.getTotalResponses() + 1);
                if (!isCorrect) {
                    stat.setWrongCount(stat.getWrongCount() + 1);
                }
            }
            statsMap.put(q.getId(), stat);
        }

        List<QuestionErrorStatDTO> list = new ArrayList<>(statsMap.values());
        for (QuestionErrorStatDTO item : list) {
            if (item.getTotalResponses() > 0) {
                double rate = ((double) item.getWrongCount() / item.getTotalResponses()) * 100.0;
                item.setWrongRate(Math.round(rate * 10.0) / 10.0);
            }
        }

        list.sort(Comparator.comparingDouble(QuestionErrorStatDTO::getWrongRate).reversed()
                .thenComparing(Comparator.comparingLong(QuestionErrorStatDTO::getWrongCount).reversed())
                .thenComparing(q -> q.getQuestionOrder() != null ? q.getQuestionOrder() : Integer.MAX_VALUE));
        return list;
    }

    private boolean isQuestionAnsweredCorrectly(Question q, Set<Long> chosenOptionIds, Set<Long> correctOptionIds) {
        if (chosenOptionIds == null || chosenOptionIds.isEmpty()) {
            return false;
        }
        if (q.getQuestionType() == QuestionType.SINGLE_CHOICE || q.getQuestionType() == QuestionType.TRUE_FALSE) {
            return chosenOptionIds.size() == 1 && correctOptionIds.equals(chosenOptionIds);
        }
        if (q.getQuestionType() == QuestionType.MULTIPLE_CHOICE) {
            return correctOptionIds.equals(chosenOptionIds);
        }
        return false;
    }

    @Override
    public ExamResultResponseDTO getTeacherAttemptDetail(Long examId, Long attemptId, Long teacherId, boolean isAdmin) {
        Exam exam = getExamAndVerifyPermission(examId, teacherId, isAdmin);

        ExamAttempt attempt = examAttemptRepository.findById(attemptId)
                .orElseThrow(() -> new ResourceNotFoundException("Không tìm thấy lượt thi ID: " + attemptId));

        if (!attempt.getExam().getId().equals(exam.getId())) {
            throw new ResourceNotFoundException("Lượt thi ID " + attemptId + " không thuộc đề thi này!");
        }

        return studentExamService.buildExamResultResponseDTO(attempt);
    }

    @Override
    public byte[] exportExamResultsToCsv(Long examId, Long teacherId, boolean isAdmin) {
        Exam exam = getExamAndVerifyPermission(examId, teacherId, isAdmin);
        List<ExamAttempt> allAttempts = examAttemptRepository.findByExam_IdOrderByStartedAtDesc(examId);

        List<ExamAttempt> completedAttempts = allAttempts.stream()
                .filter(a -> a.getStatus() == AttemptStatus.SUBMITTED || a.getStatus() == AttemptStatus.TIMEOUT)
                .toList();

        StringBuilder csv = new StringBuilder();
        // Dòng tiêu đề CSV
        csv.append("STT,Họ và tên,Tên đăng nhập,Email,Thời gian bắt đầu,Thời gian nộp bài,Trạng thái,Số câu đúng,Điểm số,Kết quả,Số lần rời màn hình\n");

        int stt = 1;
        for (ExamAttempt att : completedAttempts) {
            String studentName = att.getStudent() != null ? att.getStudent().getFullName() : "";
            String username = att.getStudent() != null ? att.getStudent().getUsername() : "";
            String email = att.getStudent() != null ? att.getStudent().getEmail() : "";
            String startedAtStr = att.getStartedAt() != null ? DATE_TIME_FORMATTER.format(att.getStartedAt()) : "";
            String submittedAtStr = att.getSubmittedAt() != null ? DATE_TIME_FORMATTER.format(att.getSubmittedAt()) : "";
            String statusStr = (att.getStatus() == AttemptStatus.SUBMITTED) ? "Hoàn thành" : "Hết giờ (Timeout)";
            String correctStr = (att.getCorrectCount() != null ? att.getCorrectCount() : 0) + "/" + exam.getTotalQuestions();
            double score = att.getTotalScore() != null ? att.getTotalScore() : 0.0;
            String resultStr = (score >= exam.getPassScore()) ? "Đạt" : "Chưa đạt";
            int violationCount = att.getViolationCount() != null ? att.getViolationCount() : 0;

            csv.append(stt++).append(",")
                    .append(escapeCsv(studentName)).append(",")
                    .append(escapeCsv(username)).append(",")
                    .append(escapeCsv(email)).append(",")
                    .append(escapeCsv(startedAtStr)).append(",")
                    .append(escapeCsv(submittedAtStr)).append(",")
                    .append(escapeCsv(statusStr)).append(",")
                    .append(escapeCsv(correctStr)).append(",")
                    .append(score).append(",")
                    .append(escapeCsv(resultStr)).append(",")
                    .append(violationCount).append("\n");
        }

        ByteArrayOutputStream out = new ByteArrayOutputStream();
        try {
            // Ghi UTF-8 BOM (\uFEFF) để Microsoft Excel hiển thị tiếng Việt không bị lỗi font
            out.write(new byte[]{(byte) 0xEF, (byte) 0xBB, (byte) 0xBF});
            out.write(csv.toString().getBytes(StandardCharsets.UTF_8));
        } catch (IOException e) {
            log.error("Lỗi khi ghi luồng CSV cho đề thi ID {}: {}", examId, e.getMessage());
        }

        return out.toByteArray();
    }

    private Exam getExamAndVerifyPermission(Long examId, Long teacherId, boolean isAdmin) {
        Exam exam = examRepository.findById(examId)
                .orElseThrow(() -> new ResourceNotFoundException("Không tìm thấy đề thi với mã: " + examId));

        if (!isAdmin && exam.getCreatedBy() != null && !exam.getCreatedBy().getId().equals(teacherId)) {
            log.warn("Truy cập trái phép IDOR: Giảng viên ID {} cố gắng truy cập dữ liệu đề thi ID {} của người khác", teacherId, examId);
            throw new AccessDeniedException("Bạn không có quyền truy cập vào thông tin đề thi này!");
        }

        return exam;
    }

    private String escapeCsv(String value) {
        if (value == null) return "";
        String safe = value;
        if (!safe.isEmpty()) {
            char first = safe.charAt(0);
            if (first == '=' || first == '+' || first == '-' || first == '@' || first == '\t' || first == '\r') {
                safe = "'" + safe;
            }
        }
        if (safe.contains(",") || safe.contains("\"") || safe.contains("\n") || safe.contains("\r")) {
            return "\"" + safe.replace("\"", "\"\"") + "\"";
        }
        return safe;
    }
}
