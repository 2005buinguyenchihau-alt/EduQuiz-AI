package com.exam.aiquiz.service.impl;

import com.exam.aiquiz.dto.*;
import com.exam.aiquiz.entity.AttemptAnswer;
import com.exam.aiquiz.entity.Chapter;
import com.exam.aiquiz.entity.Exam;
import com.exam.aiquiz.entity.ExamAttempt;
import com.exam.aiquiz.entity.ExamQuestion;
import com.exam.aiquiz.entity.ExamVariantQuestion;
import com.exam.aiquiz.entity.Question;
import com.exam.aiquiz.entity.QuestionOption;
import com.exam.aiquiz.enums.AttemptStatus;
import com.exam.aiquiz.enums.DifficultyLevel;
import com.exam.aiquiz.enums.QuestionType;
import com.exam.aiquiz.exception.ResourceNotFoundException;
import com.exam.aiquiz.repository.AttemptAnswerRepository;
import com.exam.aiquiz.repository.ExamAttemptRepository;
import com.exam.aiquiz.repository.ExamQuestionRepository;
import com.exam.aiquiz.repository.ExamRepository;
import com.exam.aiquiz.repository.ExamVariantQuestionRepository;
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
import java.util.EnumMap;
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
    private final ExamVariantQuestionRepository examVariantQuestionRepository;
    private final AttemptAnswerRepository attemptAnswerRepository;
    private final StudentExamService studentExamService;

    private static final DateTimeFormatter DATE_TIME_FORMATTER = DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm:ss");

    @Override
    @Transactional
    public ExamStatisticsResponseDTO getExamStatistics(Long examId, Long teacherId, boolean isAdmin, String searchStudent) {
        return getExamStatistics(examId, teacherId, isAdmin, searchStudent, false);
    }

    @Override
    @Transactional
    public ExamStatisticsResponseDTO getExamStatistics(
            Long examId, Long teacherId, boolean isAdmin, String searchStudent, boolean onlyViolations) {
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

        AnalyticsBreakdown breakdown = computeAnalyticsBreakdown(exam, completedAttempts);

        // Lọc danh sách sinh viên hiển thị theo từ khóa tìm kiếm và bộ lọc cảnh báo vi phạm (nếu có)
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

            int violationCount = att.getViolationCount() != null ? att.getViolationCount() : 0;
            if (onlyViolations && violationCount <= 0) {
                continue;
            }

            long durationSeconds = 0L;
            if (att.getSubmittedAt() != null && att.getStartedAt() != null) {
                durationSeconds = Math.max(0, Duration.between(att.getStartedAt(), att.getSubmittedAt()).getSeconds());
            }

            boolean passed = att.getTotalScore() != null && att.getTotalScore() >= exam.getPassScore();
            int attemptTotalQuestions = exam.getTotalQuestions() != null ? exam.getTotalQuestions() : 0;
            if (att.getVariant() != null && att.getVariant().getId() != null) {
                Integer variantCount = breakdown.variantQuestionCounts().get(att.getVariant().getId());
                if (variantCount != null && variantCount > 0) {
                    attemptTotalQuestions = variantCount;
                }
            }

            attemptItems.add(TeacherAttemptItemDTO.builder()
                    .stt(stt++)
                    .attemptId(att.getId())
                    .variantCode(att.getVariant() != null ? att.getVariant().getVariantCode() : null)
                    .studentId(att.getStudent() != null ? att.getStudent().getId() : null)
                    .studentFullName(studentName)
                    .studentUsername(username)
                    .studentEmail(email)
                    .startedAt(att.getStartedAt())
                    .submittedAt(att.getSubmittedAt())
                    .durationSpentSeconds(durationSeconds)
                    .status(att.getStatus())
                    .correctCount(att.getCorrectCount())
                    .totalQuestions(attemptTotalQuestions)
                    .totalScore(att.getTotalScore())
                    .passed(passed)
                    .violationCount(violationCount)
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
                .questionErrorStats(breakdown.questionErrorStats())
                .chapterErrorStats(breakdown.chapterErrorStats())
                .difficultyErrorStats(breakdown.difficultyErrorStats())
                .build();
    }

    private AnalyticsBreakdown computeAnalyticsBreakdown(Exam exam, List<ExamAttempt> completedAttempts) {
        if (exam == null || completedAttempts == null || completedAttempts.isEmpty()) {
            return new AnalyticsBreakdown(List.of(), List.of(), List.of(), Map.of());
        }

        List<Long> attemptIds = new ArrayList<>();
        Set<Long> variantIds = new HashSet<>();
        boolean hasRegularAttempt = false;

        for (ExamAttempt att : completedAttempts) {
            if (att.getId() != null) {
                attemptIds.add(att.getId());
            }
            if (att.getVariant() != null && att.getVariant().getId() != null) {
                variantIds.add(att.getVariant().getId());
            } else {
                hasRegularAttempt = true;
            }
        }

        List<ExamQuestion> regularExamQuestions = List.of();
        if (hasRegularAttempt) {
            List<ExamQuestion> fetched = examQuestionRepository.findByExam_IdOrderByQuestionOrderAsc(exam.getId());
            if (fetched != null) {
                regularExamQuestions = fetched;
            }
        }

        Map<Long, List<ExamVariantQuestion>> variantQuestionsMap = new HashMap<>();
        Map<Long, Integer> variantQuestionCounts = new HashMap<>();
        if (!variantIds.isEmpty() && examVariantQuestionRepository != null) {
            List<ExamVariantQuestion> fetchedVariants =
                    examVariantQuestionRepository.findByVariant_IdInOrderByQuestionOrderAsc(variantIds);
            if (fetchedVariants != null) {
                for (ExamVariantQuestion evq : fetchedVariants) {
                    if (evq.getVariant() == null || evq.getVariant().getId() == null) {
                        continue;
                    }
                    variantQuestionsMap
                            .computeIfAbsent(evq.getVariant().getId(), k -> new ArrayList<>())
                            .add(evq);
                }
                variantQuestionsMap.forEach((vId, list) -> variantQuestionCounts.put(vId, list.size()));
            }
        }

        // Batch fetch 1 lần toàn bộ AttemptAnswer của tất cả lượt thi để loại bỏ N+1 query
        Map<Long, Map<Long, Set<Long>>> selectedByAttemptAndQuestion = new HashMap<>();
        if (!attemptIds.isEmpty()) {
            List<AttemptAnswer> allAnswers = attemptAnswerRepository.findByAttempt_IdIn(attemptIds);
            if (allAnswers != null) {
                for (AttemptAnswer ans : allAnswers) {
                    if (ans.getAttempt() == null || ans.getQuestion() == null || ans.getSelectedOption() == null) {
                        continue;
                    }
                    selectedByAttemptAndQuestion
                            .computeIfAbsent(ans.getAttempt().getId(), k -> new HashMap<>())
                            .computeIfAbsent(ans.getQuestion().getId(), k -> new HashSet<>())
                            .add(ans.getSelectedOption().getId());
                }
            }
        }

        Map<Long, QuestionErrorStatDTO> questionStatsMap = new LinkedHashMap<>();
        Map<Long, ChapterAccumulator> chapterAccMap = new LinkedHashMap<>();
        Map<DifficultyLevel, long[]> diffCounts = new EnumMap<>(DifficultyLevel.class);
        Map<Long, Set<Long>> correctOptionIdsCache = new HashMap<>();

        for (ExamAttempt att : completedAttempts) {
            List<QuestionOrderPair> attemptQuestions = resolveAttemptQuestions(att, regularExamQuestions, variantQuestionsMap);
            if (attemptQuestions.isEmpty()) {
                continue;
            }
            Map<Long, Set<Long>> chosenByQuestion = att.getId() != null
                    ? selectedByAttemptAndQuestion.getOrDefault(att.getId(), Map.of())
                    : Map.of();

            int fallbackOrder = 1;
            for (QuestionOrderPair pair : attemptQuestions) {
                Question q = pair.question();
                if (q == null || q.getId() == null) {
                    continue;
                }
                int order = pair.order() != null ? pair.order() : fallbackOrder;
                fallbackOrder++;

                Chapter chapter = q.getChapter();
                DifficultyLevel diffLevel = q.getDifficultyLevel();

                QuestionErrorStatDTO stat = questionStatsMap.computeIfAbsent(q.getId(), id ->
                        QuestionErrorStatDTO.builder()
                                .questionId(id)
                                .questionOrder(order)
                                .content(q.getContent())
                                .difficultyLevel(diffLevel)
                                .difficultyLabel(formatDifficultyLabel(diffLevel))
                                .chapterNumber(chapter != null ? chapter.getChapterNumber() : null)
                                .chapterTitle(chapter != null ? chapter.getChapterTitle() : null)
                                .totalResponses(0)
                                .correctCount(0)
                                .wrongCount(0)
                                .correctRate(0.0)
                                .wrongRate(0.0)
                                .build());

                Set<Long> correctOptionIds = correctOptionIdsCache.computeIfAbsent(q.getId(), id ->
                        q.getOptions() == null
                                ? Set.of()
                                : q.getOptions().stream()
                                        .filter(QuestionOption::isCorrect)
                                        .map(QuestionOption::getId)
                                        .collect(Collectors.toSet()));

                Set<Long> chosen = chosenByQuestion.getOrDefault(q.getId(), Set.of());
                boolean isCorrect = isQuestionAnsweredCorrectly(q, chosen, correctOptionIds);

                stat.setTotalResponses(stat.getTotalResponses() + 1);
                if (isCorrect) {
                    stat.setCorrectCount(stat.getCorrectCount() + 1);
                } else {
                    stat.setWrongCount(stat.getWrongCount() + 1);
                }

                if (chapter != null && chapter.getId() != null) {
                    ChapterAccumulator chAcc = chapterAccMap.computeIfAbsent(chapter.getId(),
                            id -> new ChapterAccumulator(chapter));
                    chAcc.totalResponses++;
                    if (isCorrect) {
                        chAcc.correctCount++;
                    } else {
                        chAcc.wrongCount++;
                    }
                }

                if (diffLevel != null) {
                    long[] counts = diffCounts.computeIfAbsent(diffLevel, k -> new long[3]);
                    counts[0]++;
                    if (isCorrect) {
                        counts[1]++;
                    } else {
                        counts[2]++;
                    }
                }
            }
        }

        List<QuestionErrorStatDTO> questionStats = new ArrayList<>(questionStatsMap.values());
        for (QuestionErrorStatDTO item : questionStats) {
            item.setCorrectRate(roundRate(item.getCorrectCount(), item.getTotalResponses()));
            item.setWrongRate(roundRate(item.getWrongCount(), item.getTotalResponses()));
        }
        questionStats.sort(Comparator.comparingDouble(QuestionErrorStatDTO::getWrongRate).reversed()
                .thenComparing(Comparator.comparingLong(QuestionErrorStatDTO::getWrongCount).reversed())
                .thenComparing(q -> q.getQuestionOrder() != null ? q.getQuestionOrder() : Integer.MAX_VALUE));

        List<ChapterErrorStatDTO> chapterStats = chapterAccMap.values().stream()
                .map(acc -> ChapterErrorStatDTO.builder()
                        .chapterId(acc.chapter.getId())
                        .chapterNumber(acc.chapter.getChapterNumber())
                        .chapterTitle(acc.chapter.getChapterTitle())
                        .totalResponses(acc.totalResponses)
                        .correctCount(acc.correctCount)
                        .wrongCount(acc.wrongCount)
                        .correctRate(roundRate(acc.correctCount, acc.totalResponses))
                        .wrongRate(roundRate(acc.wrongCount, acc.totalResponses))
                        .build())
                .sorted(Comparator.comparingDouble(ChapterErrorStatDTO::getWrongRate).reversed()
                        .thenComparing(Comparator.comparingLong(ChapterErrorStatDTO::getWrongCount).reversed())
                        .thenComparing(c -> c.getChapterNumber() != null ? c.getChapterNumber() : Integer.MAX_VALUE))
                .toList();

        List<DifficultyErrorStatDTO> difficultyStats = new ArrayList<>();
        if (!diffCounts.isEmpty()) {
            for (DifficultyLevel level : DifficultyLevel.values()) {
                long[] counts = diffCounts.getOrDefault(level, new long[3]);
                long total = counts[0];
                long correct = counts[1];
                long wrong = counts[2];
                difficultyStats.add(DifficultyErrorStatDTO.builder()
                        .difficultyLevel(level)
                        .label(formatDifficultyLabel(level))
                        .totalResponses(total)
                        .correctCount(correct)
                        .wrongCount(wrong)
                        .correctRate(roundRate(correct, total))
                        .wrongRate(roundRate(wrong, total))
                        .build());
            }
        }

        return new AnalyticsBreakdown(questionStats, chapterStats, difficultyStats, variantQuestionCounts);
    }

    private List<QuestionOrderPair> resolveAttemptQuestions(
            ExamAttempt att,
            List<ExamQuestion> regularExamQuestions,
            Map<Long, List<ExamVariantQuestion>> variantQuestionsMap) {
        if (att.getVariant() != null && att.getVariant().getId() != null) {
            List<ExamVariantQuestion> variantQuestions =
                    variantQuestionsMap.getOrDefault(att.getVariant().getId(), List.of());
            List<QuestionOrderPair> pairs = new ArrayList<>(variantQuestions.size());
            for (ExamVariantQuestion evq : variantQuestions) {
                pairs.add(new QuestionOrderPair(evq.getQuestion(), evq.getQuestionOrder()));
            }
            return pairs;
        }
        List<QuestionOrderPair> pairs = new ArrayList<>(regularExamQuestions.size());
        for (ExamQuestion eq : regularExamQuestions) {
            pairs.add(new QuestionOrderPair(eq.getQuestion(), eq.getQuestionOrder()));
        }
        return pairs;
    }

    private String formatDifficultyLabel(DifficultyLevel level) {
        if (level == null) {
            return null;
        }
        return switch (level) {
            case EASY -> "Dễ";
            case MEDIUM -> "Trung bình";
            case HARD -> "Khó";
        };
    }

    private double roundRate(long count, long total) {
        if (total <= 0) {
            return 0.0;
        }
        return Math.round(((double) count / total) * 1000.0) / 10.0;
    }

    private record QuestionOrderPair(Question question, Integer order) {
    }

    private record AnalyticsBreakdown(
            List<QuestionErrorStatDTO> questionErrorStats,
            List<ChapterErrorStatDTO> chapterErrorStats,
            List<DifficultyErrorStatDTO> difficultyErrorStats,
            Map<Long, Integer> variantQuestionCounts) {
    }

    private static final class ChapterAccumulator {
        private final Chapter chapter;
        private long totalResponses;
        private long correctCount;
        private long wrongCount;

        private ChapterAccumulator(Chapter chapter) {
            this.chapter = chapter;
        }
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
