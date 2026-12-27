package com.exam.aiquiz.service.impl;

import com.exam.aiquiz.dto.*;
import com.exam.aiquiz.entity.*;
import com.exam.aiquiz.enums.DifficultyLevel;
import com.exam.aiquiz.enums.OptionLabel;
import com.exam.aiquiz.enums.PracticeStatus;
import com.exam.aiquiz.enums.QuestionType;
import com.exam.aiquiz.exception.BusinessRuleException;
import com.exam.aiquiz.exception.ResourceNotFoundException;
import com.exam.aiquiz.repository.*;
import com.exam.aiquiz.service.StudentExamService;
import com.exam.aiquiz.service.StudentPracticeService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Duration;
import java.time.LocalDateTime;
import java.util.*;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
@Slf4j
@Transactional(readOnly = true)
public class StudentPracticeServiceImpl implements StudentPracticeService {

    public static final String ACTIVE_EXAM_BLOCK_MESSAGE =
            "Bạn đang trong thời gian làm bài thi trực tuyến, chức năng tự luyện tập tạm khóa để đảm bảo quy chế thi.";

    private static final int MIN_PRACTICE_QUESTIONS = 1;
    private static final int MAX_PRACTICE_QUESTIONS = 50;

    private final PracticeQuestionRepository practiceQuestionRepository;
    private final PracticeSessionRepository practiceSessionRepository;
    private final PracticeSessionQuestionRepository practiceSessionQuestionRepository;
    private final PracticeSessionAnswerRepository practiceSessionAnswerRepository;
    private final SubjectRepository subjectRepository;
    private final ChapterRepository chapterRepository;
    private final UserRepository userRepository;
    private final StudentExamService studentExamService;

    @Override
    public List<PracticeSubjectOptionDTO> getAvailableSubjectsForPractice() {
        List<Object[]> rows = practiceQuestionRepository.findAvailableSubjectCounts();
        List<PracticeSubjectOptionDTO> result = new ArrayList<>();
        for (Object[] row : rows) {
            long count = ((Number) row[3]).longValue();
            if (count <= 0) {
                continue;
            }
            result.add(PracticeSubjectOptionDTO.builder()
                    .subjectId((Long) row[0])
                    .subjectCode((String) row[1])
                    .subjectName((String) row[2])
                    .availableQuestionCount(count)
                    .build());
        }
        return result;
    }

    @Override
    public List<PracticeChapterOptionDTO> getAvailableChaptersForSubject(Long subjectId, DifficultyLevel difficulty) {
        if (subjectId == null) {
            return List.of();
        }
        if (!subjectRepository.existsById(subjectId)) {
            throw new ResourceNotFoundException("Không tìm thấy môn học với mã: " + subjectId);
        }
        List<Object[]> rows = practiceQuestionRepository.findAvailableChapterCounts(subjectId, difficulty);
        List<PracticeChapterOptionDTO> result = new ArrayList<>();
        for (Object[] row : rows) {
            long count = ((Number) row[3]).longValue();
            if (count <= 0) {
                continue;
            }
            result.add(PracticeChapterOptionDTO.builder()
                    .chapterId((Long) row[0])
                    .chapterNumber((Integer) row[1])
                    .chapterTitle((String) row[2])
                    .availableQuestionCount(count)
                    .build());
        }
        return result;
    }

    @Override
    @Transactional
    public PracticeSessionTakeDTO createPracticeSession(Long studentId, PracticeConfigRequestDTO req) {
        assertNoActiveInProgressExam(studentId);

        if (req == null) {
            throw new BusinessRuleException("Vui lòng cung cấp cấu hình đề tự luyện tập!");
        }
        if (req.getSubjectId() == null) {
            throw new BusinessRuleException("Vui lòng chọn môn học để luyện tập!");
        }
        Integer requestedCount = req.getQuestionCount();
        if (requestedCount == null || requestedCount < MIN_PRACTICE_QUESTIONS || requestedCount > MAX_PRACTICE_QUESTIONS) {
            throw new BusinessRuleException("Số lượng câu hỏi luyện tập phải từ "
                    + MIN_PRACTICE_QUESTIONS + " đến " + MAX_PRACTICE_QUESTIONS + " câu!");
        }

        User student = userRepository.findById(studentId)
                .orElseThrow(() -> new ResourceNotFoundException("Không tìm thấy thông tin sinh viên!"));
        Subject subject = subjectRepository.findById(req.getSubjectId())
                .orElseThrow(() -> new ResourceNotFoundException("Không tìm thấy môn học với mã: " + req.getSubjectId()));

        List<Long> cleanChapterIds = req.getChapterIds() == null
                ? List.of()
                : req.getChapterIds().stream().filter(Objects::nonNull).distinct().toList();

        if (!cleanChapterIds.isEmpty()) {
            List<Chapter> chapters = chapterRepository.findAllById(cleanChapterIds);
            boolean allBelongToSubject = chapters.size() == cleanChapterIds.size()
                    && chapters.stream().allMatch(ch -> ch.getSubject() != null && ch.getSubject().getId().equals(subject.getId()));
            if (!allBelongToSubject) {
                throw new BusinessRuleException("Một hoặc nhiều chương được chọn không hợp lệ hoặc không thuộc môn học đã chọn!");
            }
        }

        List<Question> eligible = practiceQuestionRepository.findEligibleQuestions(
                subject.getId(), cleanChapterIds, req.getDifficulty());

        if (eligible.isEmpty()) {
            throw new BusinessRuleException(
                    "Hiện không có câu hỏi khả dụng nào phù hợp với bộ lọc đã chọn (câu hỏi thuộc đề thi đang mở được loại trừ tự động để bảo mật kỳ thi).");
        }
        if (eligible.size() < requestedCount) {
            throw new BusinessRuleException(String.format(
                    "Hiện chỉ có %d câu hỏi khả dụng phù hợp với bộ lọc (bạn đã yêu cầu %d câu). Vui lòng giảm số câu hoặc mở rộng phạm vi chương/độ khó.",
                    eligible.size(), requestedCount));
        }

        List<Question> shuffledPool = new ArrayList<>(eligible);
        Collections.shuffle(shuffledPool);
        List<Question> pickedQuestions = shuffledPool.subList(0, requestedCount);

        String title = buildSessionTitle(req.getTitle(), subject, req.getDifficulty());

        PracticeSession session = PracticeSession.builder()
                .student(student)
                .subject(subject)
                .title(title)
                .difficultyFilter(req.getDifficulty())
                .totalQuestions(pickedQuestions.size())
                .correctCount(0)
                .score(0.0)
                .status(PracticeStatus.IN_PROGRESS)
                .startedAt(LocalDateTime.now())
                .build();

        int order = 1;
        for (Question q : pickedQuestions) {
            session.addQuestion(PracticeSessionQuestion.builder()
                    .question(q)
                    .questionOrder(order++)
                    .build());
        }

        PracticeSession savedSession = practiceSessionRepository.saveAndFlush(session);
        log.info("Sinh viên ID {} tạo phiên tự luyện tập ID {} (môn {}, {} câu)",
                studentId, savedSession.getId(), subject.getSubjectCode(), pickedQuestions.size());

        return buildTakeDTO(savedSession, savedSession.getQuestions(), Map.of());
    }

    @Override
    public PracticeSessionTakeDTO getPracticeTakeDetail(Long sessionId, Long studentId) {
        assertNoActiveInProgressExam(studentId);
        PracticeSession session = getSessionAndVerifyOwner(sessionId, studentId);

        if (session.getStatus() == PracticeStatus.COMPLETED) {
            throw new BusinessRuleException("Phiên tự luyện tập này đã hoàn thành! Vui lòng xem lại kết quả chi tiết.");
        }

        List<PracticeSessionQuestion> sessionQuestions =
                practiceSessionQuestionRepository.findBySession_IdOrderByQuestionOrderAsc(sessionId);
        Map<Long, Set<Long>> selectedByQuestion = loadSelectedOptionIdsByQuestion(sessionId);

        return buildTakeDTO(session, sessionQuestions, selectedByQuestion);
    }

    @Override
    @Transactional
    public PracticeSessionResultDTO submitPracticeSession(Long sessionId, Long studentId, Map<Long, List<Long>> answersByQuestion) {
        assertNoActiveInProgressExam(studentId);
        PracticeSession session = getSessionAndVerifyOwner(sessionId, studentId);

        if (session.getStatus() == PracticeStatus.COMPLETED) {
            throw new BusinessRuleException("Phiên tự luyện tập này đã được nộp bài trước đó!");
        }

        List<PracticeSessionQuestion> sessionQuestions =
                practiceSessionQuestionRepository.findBySession_IdOrderByQuestionOrderAsc(sessionId);

        Map<Long, Question> sessionQuestionMap = sessionQuestions.stream()
                .collect(Collectors.toMap(psq -> psq.getQuestion().getId(), PracticeSessionQuestion::getQuestion));

        Map<Long, List<Long>> safeAnswers = answersByQuestion != null ? answersByQuestion : Map.of();
        for (Map.Entry<Long, List<Long>> entry : safeAnswers.entrySet()) {
            Long qId = entry.getKey();
            List<Long> rawSelected = entry.getValue();
            if (qId == null || rawSelected == null || rawSelected.isEmpty()) {
                continue;
            }
            if (!sessionQuestionMap.containsKey(qId)) {
                throw new BusinessRuleException("Câu hỏi ID " + qId + " không thuộc phiên tự luyện tập này!");
            }
        }

        practiceSessionAnswerRepository.deleteBySession_Id(sessionId);
        practiceSessionAnswerRepository.flush();

        Map<Long, Set<Long>> normalizedSelectedByQuestion = new LinkedHashMap<>();
        int correctCount = 0;

        for (PracticeSessionQuestion psq : sessionQuestions) {
            Question q = psq.getQuestion();
            List<Long> rawSelected = safeAnswers.getOrDefault(q.getId(), List.of());
            Set<Long> selectedIds = rawSelected == null
                    ? Set.of()
                    : rawSelected.stream().filter(Objects::nonNull).collect(Collectors.toCollection(LinkedHashSet::new));

            if ((q.getQuestionType() == QuestionType.SINGLE_CHOICE || q.getQuestionType() == QuestionType.TRUE_FALSE)
                    && selectedIds.size() > 1) {
                throw new BusinessRuleException("Câu hỏi 1 đáp án / Đúng-Sai chỉ được chọn tối đa 1 phương án!");
            }

            Map<Long, QuestionOption> optionMap = q.getOptions().stream()
                    .collect(Collectors.toMap(QuestionOption::getId, o -> o));

            for (Long optId : selectedIds) {
                QuestionOption opt = optionMap.get(optId);
                if (opt == null) {
                    throw new BusinessRuleException("Phương án ID " + optId + " không thuộc câu hỏi ID " + q.getId() + "!");
                }
                practiceSessionAnswerRepository.save(PracticeSessionAnswer.builder()
                        .session(session)
                        .question(q)
                        .selectedOption(opt)
                        .build());
            }

            normalizedSelectedByQuestion.put(q.getId(), selectedIds);
            if (isQuestionAnsweredCorrectly(q, selectedIds)) {
                correctCount++;
            }
        }

        int total = sessionQuestions.size();
        double score = total > 0
                ? BigDecimal.valueOf(correctCount * 10.0)
                        .divide(BigDecimal.valueOf(total), 2, RoundingMode.HALF_UP)
                        .doubleValue()
                : 0.0;

        session.setCorrectCount(correctCount);
        session.setScore(score);
        session.setStatus(PracticeStatus.COMPLETED);
        session.setCompletedAt(LocalDateTime.now());
        practiceSessionRepository.save(session);

        log.info("Sinh viên ID {} hoàn thành phiên tự luyện tập ID {}: {}/{} câu đúng, điểm {}/10.0",
                studentId, sessionId, correctCount, total, score);

        return buildResultDTO(session, sessionQuestions, normalizedSelectedByQuestion);
    }

    @Override
    public PracticeSessionResultDTO getPracticeResult(Long sessionId, Long studentId) {
        assertNoActiveInProgressExam(studentId);
        PracticeSession session = getSessionAndVerifyOwner(sessionId, studentId);

        if (session.getStatus() != PracticeStatus.COMPLETED) {
            throw new BusinessRuleException("Bạn cần nộp bài tự luyện tập trước khi xem kết quả và đáp án!");
        }

        List<PracticeSessionQuestion> sessionQuestions =
                practiceSessionQuestionRepository.findBySession_IdOrderByQuestionOrderAsc(sessionId);
        Map<Long, Set<Long>> selectedByQuestion = loadSelectedOptionIdsByQuestion(sessionId);

        return buildResultDTO(session, sessionQuestions, selectedByQuestion);
    }

    @Override
    public List<PracticeSessionSummaryDTO> getPracticeHistory(Long studentId) {
        assertNoActiveInProgressExam(studentId);
        if (studentId == null) {
            return List.of();
        }
        return practiceSessionRepository.findByStudent_IdOrderByStartedAtDesc(studentId).stream()
                .map(s -> PracticeSessionSummaryDTO.builder()
                        .sessionId(s.getId())
                        .subjectId(s.getSubject().getId())
                        .subjectCode(s.getSubject().getSubjectCode())
                        .subjectName(s.getSubject().getSubjectName())
                        .title(s.getTitle())
                        .difficultyFilter(s.getDifficultyFilter())
                        .totalQuestions(s.getTotalQuestions())
                        .correctCount(s.getCorrectCount())
                        .score(s.getScore())
                        .status(s.getStatus())
                        .startedAt(s.getStartedAt())
                        .completedAt(s.getCompletedAt())
                        .durationSpentSeconds(computeDurationSeconds(s.getStartedAt(), s.getCompletedAt()))
                        .build())
                .toList();
    }

    private void assertNoActiveInProgressExam(Long studentId) {
        if (studentId != null && studentExamService.hasActiveInProgressAttempt(studentId)) {
            throw new BusinessRuleException(ACTIVE_EXAM_BLOCK_MESSAGE);
        }
    }

    private PracticeSession getSessionAndVerifyOwner(Long sessionId, Long studentId) {
        PracticeSession session = practiceSessionRepository.findById(sessionId)
                .orElseThrow(() -> new ResourceNotFoundException("Không tìm thấy phiên tự luyện tập với mã: " + sessionId));

        if (session.getStudent() == null || !session.getStudent().getId().equals(studentId)) {
            log.warn("Truy cập trái phép IDOR: Sinh viên ID {} cố gắng truy cập phiên luyện tập ID {} của người khác",
                    studentId, sessionId);
            throw new AccessDeniedException("Bạn không có quyền truy cập vào phiên tự luyện tập này!");
        }
        return session;
    }

    private String buildSessionTitle(String customTitle, Subject subject, DifficultyLevel difficulty) {
        String raw;
        if (customTitle != null && !customTitle.trim().isEmpty()) {
            raw = customTitle.trim();
        } else {
            String base = "Tự luyện: " + subject.getSubjectCode() + " - " + subject.getSubjectName();
            raw = difficulty != null ? base + " (" + difficulty.getDisplayName() + ")" : base;
        }
        return raw.length() > 200 ? raw.substring(0, 200) : raw;
    }

    private PracticeSessionTakeDTO buildTakeDTO(PracticeSession session,
                                                List<PracticeSessionQuestion> sessionQuestions,
                                                Map<Long, Set<Long>> selectedByQuestion) {
        List<PracticeQuestionTakeDTO> questionDTOs = new ArrayList<>();
        int fallbackOrder = 1;
        for (PracticeSessionQuestion psq : sessionQuestions) {
            Question q = psq.getQuestion();
            List<QuestionOption> optionsCopy = new ArrayList<>(q.getOptions());
            optionsCopy.sort(Comparator
                    .comparing(QuestionOption::getOptionLabel, Comparator.nullsLast(Comparator.naturalOrder()))
                    .thenComparing(QuestionOption::getId, Comparator.nullsLast(Comparator.naturalOrder())));

            if (q.getQuestionType() != QuestionType.TRUE_FALSE && session.getId() != null && q.getId() != null) {
                Collections.shuffle(optionsCopy, new Random(session.getId() * 1009L + q.getId() * 31L));
            }

            OptionLabel[] labels = OptionLabel.values();
            List<PracticeOptionTakeDTO> optionDTOs = new ArrayList<>();
            for (int i = 0; i < optionsCopy.size(); i++) {
                QuestionOption opt = optionsCopy.get(i);
                OptionLabel displayLabel = i < labels.length ? labels[i] : opt.getOptionLabel();
                optionDTOs.add(PracticeOptionTakeDTO.builder()
                        .optionId(opt.getId())
                        .optionLabel(displayLabel)
                        .optionContent(opt.getContent())
                        .build()); // Tuyệt đối KHÔNG truyền isCorrect xuống client!
            }

            Chapter chapter = q.getChapter();
            int order = psq.getQuestionOrder() != null ? psq.getQuestionOrder() : fallbackOrder;
            fallbackOrder++;

            questionDTOs.add(PracticeQuestionTakeDTO.builder()
                    .questionId(q.getId())
                    .questionOrder(order)
                    .content(q.getContent())
                    .questionType(q.getQuestionType())
                    .difficultyLevel(q.getDifficultyLevel())
                    .chapterNumber(chapter != null ? chapter.getChapterNumber() : null)
                    .chapterTitle(chapter != null ? chapter.getChapterTitle() : "")
                    .options(optionDTOs)
                    .selectedOptionIds(new ArrayList<>(selectedByQuestion.getOrDefault(q.getId(), Set.of())))
                    .build()); // Tuyệt đối KHÔNG truyền explanation xuống client!
        }

        Subject subject = session.getSubject();
        return PracticeSessionTakeDTO.builder()
                .sessionId(session.getId())
                .subjectId(subject.getId())
                .subjectCode(subject.getSubjectCode())
                .subjectName(subject.getSubjectName())
                .title(session.getTitle())
                .difficultyFilter(session.getDifficultyFilter())
                .totalQuestions(session.getTotalQuestions())
                .status(session.getStatus())
                .startedAt(session.getStartedAt())
                .questions(questionDTOs)
                .build();
    }

    private PracticeSessionResultDTO buildResultDTO(PracticeSession session,
                                                    List<PracticeSessionQuestion> sessionQuestions,
                                                    Map<Long, Set<Long>> selectedByQuestion) {
        int total = sessionQuestions.size();
        double pointsPerQuestion = total > 0
                ? BigDecimal.valueOf(10.0).divide(BigDecimal.valueOf(total), 2, RoundingMode.HALF_UP).doubleValue()
                : 0.0;

        List<QuestionResultDetailDTO> questionResults = new ArrayList<>();
        int fallbackOrder = 1;
        for (PracticeSessionQuestion psq : sessionQuestions) {
            Question q = psq.getQuestion();
            Set<Long> studentSelectedIds = selectedByQuestion.getOrDefault(q.getId(), Set.of());
            boolean isQuestionCorrect = isQuestionAnsweredCorrectly(q, studentSelectedIds);

            List<QuestionOption> sortedOptions = new ArrayList<>(q.getOptions());
            sortedOptions.sort(Comparator
                    .comparing(QuestionOption::getOptionLabel, Comparator.nullsLast(Comparator.naturalOrder()))
                    .thenComparing(QuestionOption::getId, Comparator.nullsLast(Comparator.naturalOrder())));

            List<OptionResultDetailDTO> optionDTOs = sortedOptions.stream()
                    .map(opt -> OptionResultDetailDTO.builder()
                            .optionId(opt.getId())
                            .optionLabel(opt.getOptionLabel())
                            .optionContent(opt.getContent())
                            .selectedByStudent(studentSelectedIds.contains(opt.getId()))
                            .isCorrectOption(opt.isCorrect())
                            .build())
                    .toList();

            int order = psq.getQuestionOrder() != null ? psq.getQuestionOrder() : fallbackOrder;
            fallbackOrder++;

            questionResults.add(QuestionResultDetailDTO.builder()
                    .questionId(q.getId())
                    .questionOrder(order)
                    .content(q.getContent())
                    .questionType(q.getQuestionType())
                    .points(pointsPerQuestion)
                    .isCorrect(isQuestionCorrect)
                    .explanation(q.getExplanation())
                    .options(optionDTOs)
                    .studentSelectedOptionIds(new ArrayList<>(studentSelectedIds))
                    .build());
        }

        Subject subject = session.getSubject();
        return PracticeSessionResultDTO.builder()
                .sessionId(session.getId())
                .subjectId(subject.getId())
                .subjectCode(subject.getSubjectCode())
                .subjectName(subject.getSubjectName())
                .title(session.getTitle())
                .difficultyFilter(session.getDifficultyFilter())
                .totalQuestions(session.getTotalQuestions())
                .correctCount(session.getCorrectCount())
                .score(session.getScore())
                .status(session.getStatus())
                .startedAt(session.getStartedAt())
                .completedAt(session.getCompletedAt())
                .durationSpentSeconds(computeDurationSeconds(session.getStartedAt(), session.getCompletedAt()))
                .questions(questionResults)
                .build();
    }

    private Map<Long, Set<Long>> loadSelectedOptionIdsByQuestion(Long sessionId) {
        if (sessionId == null) {
            return Map.of();
        }
        Map<Long, Set<Long>> result = new HashMap<>();
        List<PracticeSessionAnswer> answers = practiceSessionAnswerRepository.findBySession_Id(sessionId);
        if (answers == null) {
            return result;
        }
        for (PracticeSessionAnswer ans : answers) {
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

    private long computeDurationSeconds(LocalDateTime startedAt, LocalDateTime completedAt) {
        if (startedAt == null || completedAt == null) {
            return 0L;
        }
        return Math.max(0L, Duration.between(startedAt, completedAt).getSeconds());
    }
}
