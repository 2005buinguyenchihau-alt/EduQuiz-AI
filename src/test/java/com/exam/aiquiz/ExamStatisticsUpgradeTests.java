package com.exam.aiquiz;

import com.exam.aiquiz.config.CustomUserDetails;
import com.exam.aiquiz.dto.*;
import com.exam.aiquiz.entity.*;
import com.exam.aiquiz.enums.*;
import com.exam.aiquiz.repository.*;
import com.exam.aiquiz.service.ExamStatisticsService;
import com.exam.aiquiz.service.StudentExamService;
import com.exam.aiquiz.service.impl.ExamStatisticsServiceImpl;
import org.hamcrest.Matchers;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;

import java.nio.charset.StandardCharsets;
import java.time.LocalDateTime;
import java.util.*;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.argThat;
import static org.mockito.Mockito.*;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
@Transactional
class ExamStatisticsUpgradeTests {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private PasswordEncoder passwordEncoder;

    @Autowired
    private RoleRepository roleRepository;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private SubjectRepository subjectRepository;

    @Autowired
    private ChapterRepository chapterRepository;

    @Autowired
    private QuestionRepository questionRepository;

    @Autowired
    private ExamRepository examRepository;

    @Autowired
    private ExamQuestionRepository examQuestionRepository;

    @Autowired
    private ExamVariantRepository examVariantRepository;

    @Autowired
    private ExamVariantQuestionRepository examVariantQuestionRepository;

    @Autowired
    private ExamStatisticsService examStatisticsService;

    @Autowired
    private StudentExamService studentExamService;

    private User createUser(String prefix, RoleName roleName) {
        Role role = roleRepository.findByName(roleName).orElseThrow();
        long ts = System.nanoTime();
        return userRepository.saveAndFlush(User.builder()
                .username(prefix + "_" + ts)
                .email(prefix + "_" + ts + "@eduquiz.vn")
                .passwordHash(passwordEncoder.encode("Pass@123"))
                .fullName("Người dùng " + prefix + " " + ts)
                .role(role)
                .status(UserStatus.ACTIVE)
                .build());
    }

    private Question createSingleChoiceQuestion(Subject subject, Chapter chapter, User teacher,
                                                String content, DifficultyLevel diff) {
        Question q = Question.builder()
                .subject(subject)
                .chapter(chapter)
                .createdBy(teacher)
                .content(content)
                .questionType(QuestionType.SINGLE_CHOICE)
                .difficultyLevel(diff)
                .explanation("Giải thích cho " + content)
                .isActive(true)
                .build();
        q.addOption(QuestionOption.builder().optionLabel(OptionLabel.A).content("Phương án đúng").isCorrect(true).build());
        q.addOption(QuestionOption.builder().optionLabel(OptionLabel.B).content("Phương án sai").isCorrect(false).build());
        return questionRepository.saveAndFlush(q);
    }

    private Long findOptionId(Question q, boolean correct) {
        return q.getOptions().stream()
                .filter(o -> o.isCorrect() == correct)
                .findFirst()
                .orElseThrow()
                .getId();
    }

    @Test
    @DisplayName("Unit test: Batch-fetch đa mã đề không N+1, tính chính xác câu hỏi/chương/độ khó và lọc violation")
    void testMultiVariantStatisticsBatchFetchesWithoutNPlusOne_AndComputesAccurateRates() {
        ExamRepository mockExamRepo = mock(ExamRepository.class);
        ExamAttemptRepository mockAttemptRepo = mock(ExamAttemptRepository.class);
        ExamQuestionRepository mockEqRepo = mock(ExamQuestionRepository.class);
        ExamVariantQuestionRepository mockEvqRepo = mock(ExamVariantQuestionRepository.class);
        AttemptAnswerRepository mockAnsRepo = mock(AttemptAnswerRepository.class);
        StudentExamService mockStudentService = mock(StudentExamService.class);

        ExamStatisticsServiceImpl service = new ExamStatisticsServiceImpl(
                mockExamRepo, mockAttemptRepo, mockEqRepo, mockEvqRepo, mockAnsRepo, mockStudentService);

        User teacher = User.builder().id(101L).username("gv1").fullName("GV A").build();
        Subject subject = Subject.builder().id(1L).subjectCode("CS301").subjectName("Cấu trúc dữ liệu").build();
        Chapter ch1 = Chapter.builder().id(11L).subject(subject).chapterNumber(1).chapterTitle("Cơ bản").build();
        Chapter ch2 = Chapter.builder().id(12L).subject(subject).chapterNumber(2).chapterTitle("Đồ thị").build();

        Exam exam = Exam.builder()
                .id(10L)
                .title("Kiểm tra đa mã đề")
                .subject(subject)
                .createdBy(teacher)
                .status(ExamStatus.PUBLISHED)
                .durationMinutes(45)
                .totalQuestions(2)
                .passScore(5.0)
                .build();

        QuestionOption q1Ok = QuestionOption.builder().id(1001L).optionLabel(OptionLabel.A).content("Đúng").isCorrect(true).build();
        QuestionOption q1No = QuestionOption.builder().id(1002L).optionLabel(OptionLabel.B).content("Sai").isCorrect(false).build();
        Question q1 = Question.builder()
                .id(101L).content("Câu 1 dễ").chapter(ch1).difficultyLevel(DifficultyLevel.EASY)
                .questionType(QuestionType.SINGLE_CHOICE).options(List.of(q1Ok, q1No)).build();

        QuestionOption q2Ok = QuestionOption.builder().id(2001L).optionLabel(OptionLabel.A).content("Đúng").isCorrect(true).build();
        QuestionOption q2No = QuestionOption.builder().id(2002L).optionLabel(OptionLabel.B).content("Sai").isCorrect(false).build();
        Question q2 = Question.builder()
                .id(102L).content("Câu 2 trung bình").chapter(ch1).difficultyLevel(DifficultyLevel.MEDIUM)
                .questionType(QuestionType.SINGLE_CHOICE).options(List.of(q2Ok, q2No)).build();

        QuestionOption q3Ok = QuestionOption.builder().id(3001L).optionLabel(OptionLabel.A).content("Đúng").isCorrect(true).build();
        QuestionOption q3No = QuestionOption.builder().id(3002L).optionLabel(OptionLabel.B).content("Sai").isCorrect(false).build();
        Question q3 = Question.builder()
                .id(103L).content("Câu 3 khó").chapter(ch2).difficultyLevel(DifficultyLevel.HARD)
                .questionType(QuestionType.SINGLE_CHOICE).options(List.of(q3Ok, q3No)).build();

        ExamVariant v101 = ExamVariant.builder().id(51L).exam(exam).variantCode("101").build();
        ExamVariant v102 = ExamVariant.builder().id(52L).exam(exam).variantCode("102").build();

        ExamVariantQuestion evq1 = ExamVariantQuestion.builder().id(1L).variant(v101).question(q1).questionOrder(1).points(5.0).build();
        ExamVariantQuestion evq2 = ExamVariantQuestion.builder().id(2L).variant(v101).question(q2).questionOrder(2).points(5.0).build();
        ExamVariantQuestion evq3 = ExamVariantQuestion.builder().id(3L).variant(v102).question(q2).questionOrder(1).points(5.0).build();
        ExamVariantQuestion evq4 = ExamVariantQuestion.builder().id(4L).variant(v102).question(q3).questionOrder(2).points(5.0).build();

        User s1 = User.builder().id(201L).fullName("SV Một").username("sv1").email("sv1@edu.vn").build();
        User s2 = User.builder().id(202L).fullName("SV Hai").username("sv2").email("sv2@edu.vn").build();

        ExamAttempt a1 = ExamAttempt.builder()
                .id(1000L).exam(exam).variant(v101).student(s1).status(AttemptStatus.SUBMITTED)
                .startedAt(LocalDateTime.now().minusMinutes(20)).submittedAt(LocalDateTime.now())
                .totalScore(5.0).correctCount(1).violationCount(2).build();
        ExamAttempt a2 = ExamAttempt.builder()
                .id(1001L).exam(exam).variant(v102).student(s2).status(AttemptStatus.SUBMITTED)
                .startedAt(LocalDateTime.now().minusMinutes(15)).submittedAt(LocalDateTime.now())
                .totalScore(5.0).correctCount(1).violationCount(0).build();

        when(mockExamRepo.findById(10L)).thenReturn(Optional.of(exam));
        when(mockAttemptRepo.findByExam_IdOrderByStartedAtDesc(10L)).thenReturn(List.of(a1, a2));
        when(mockEvqRepo.findByVariant_IdInOrderByQuestionOrderAsc(any())).thenReturn(List.of(evq1, evq2, evq3, evq4));
        when(mockAnsRepo.findByAttempt_IdIn(List.of(1000L, 1001L))).thenReturn(List.of(
                AttemptAnswer.builder().attempt(a1).question(q1).selectedOption(q1Ok).build(),
                AttemptAnswer.builder().attempt(a1).question(q2).selectedOption(q2No).build(),
                AttemptAnswer.builder().attempt(a2).question(q2).selectedOption(q2Ok).build(),
                AttemptAnswer.builder().attempt(a2).question(q3).selectedOption(q3No).build()
        ));

        ExamStatisticsResponseDTO stats = service.getExamStatistics(10L, 101L, false, null);

        // Xác nhận batch fetch đúng 1 lần, không N+1
        verify(mockEvqRepo, times(1)).findByVariant_IdInOrderByQuestionOrderAsc(
                argThat(ids -> ids.containsAll(List.of(51L, 52L)) && ids.size() == 2));
        verify(mockEqRepo, never()).findByExam_IdOrderByQuestionOrderAsc(any());
        verify(mockAnsRepo, times(1)).findByAttempt_IdIn(List.of(1000L, 1001L));

        // Kiểm tra variantCode trên TeacherAttemptItemDTO
        assertThat(stats.getAttempts()).hasSize(2);
        assertThat(stats.getAttempts().get(0).getVariantCode()).isEqualTo("101");
        assertThat(stats.getAttempts().get(1).getVariantCode()).isEqualTo("102");

        // Kiểm tra questionErrorStats theo đa mã đề (Q3=100% sai, Q2=50% sai trên 2 lượt, Q1=0% sai)
        assertThat(stats.getQuestionErrorStats()).hasSize(3);
        QuestionErrorStatDTO statQ3 = stats.getQuestionErrorStats().get(0);
        assertThat(statQ3.getQuestionId()).isEqualTo(103L);
        assertThat(statQ3.getTotalResponses()).isEqualTo(1L);
        assertThat(statQ3.getCorrectCount()).isEqualTo(0L);
        assertThat(statQ3.getWrongCount()).isEqualTo(1L);
        assertThat(statQ3.getWrongRate()).isEqualTo(100.0);
        assertThat(statQ3.getCorrectRate()).isEqualTo(0.0);
        assertThat(statQ3.getDifficultyLevel()).isEqualTo(DifficultyLevel.HARD);
        assertThat(statQ3.getDifficultyLabel()).isEqualTo("Khó");
        assertThat(statQ3.getChapterNumber()).isEqualTo(2);
        assertThat(statQ3.getChapterTitle()).isEqualTo("Đồ thị");

        QuestionErrorStatDTO statQ2 = stats.getQuestionErrorStats().get(1);
        assertThat(statQ2.getQuestionId()).isEqualTo(102L);
        assertThat(statQ2.getTotalResponses()).isEqualTo(2L);
        assertThat(statQ2.getCorrectCount()).isEqualTo(1L);
        assertThat(statQ2.getWrongCount()).isEqualTo(1L);
        assertThat(statQ2.getWrongRate()).isEqualTo(50.0);
        assertThat(statQ2.getCorrectRate()).isEqualTo(50.0);
        assertThat(statQ2.getDifficultyLabel()).isEqualTo("Trung bình");

        QuestionErrorStatDTO statQ1 = stats.getQuestionErrorStats().get(2);
        assertThat(statQ1.getQuestionId()).isEqualTo(101L);
        assertThat(statQ1.getTotalResponses()).isEqualTo(1L);
        assertThat(statQ1.getCorrectCount()).isEqualTo(1L);
        assertThat(statQ1.getWrongRate()).isEqualTo(0.0);
        assertThat(statQ1.getCorrectRate()).isEqualTo(100.0);
        assertThat(statQ1.getDifficultyLabel()).isEqualTo("Dễ");

        // Kiểm tra chapterErrorStats: Chương 2 yếu nhất (100% sai) xếp trước Chương 1 (1/3 = 33.3% sai)
        assertThat(stats.getChapterErrorStats()).hasSize(2);
        ChapterErrorStatDTO weakestChapter = stats.getChapterErrorStats().get(0);
        assertThat(weakestChapter.getChapterNumber()).isEqualTo(2);
        assertThat(weakestChapter.getWrongRate()).isEqualTo(100.0);
        assertThat(weakestChapter.getCorrectRate()).isEqualTo(0.0);

        ChapterErrorStatDTO strongerChapter = stats.getChapterErrorStats().get(1);
        assertThat(strongerChapter.getChapterNumber()).isEqualTo(1);
        assertThat(strongerChapter.getTotalResponses()).isEqualTo(3L);
        assertThat(strongerChapter.getCorrectCount()).isEqualTo(2L);
        assertThat(strongerChapter.getWrongCount()).isEqualTo(1L);
        assertThat(strongerChapter.getCorrectRate()).isEqualTo(66.7);
        assertThat(strongerChapter.getWrongRate()).isEqualTo(33.3);

        // Kiểm tra difficultyErrorStats (đủ 3 mức Dễ / Trung bình / Khó)
        assertThat(stats.getDifficultyErrorStats()).hasSize(3);
        assertThat(stats.getDifficultyErrorStats().get(0).getLabel()).isEqualTo("Dễ");
        assertThat(stats.getDifficultyErrorStats().get(0).getCorrectRate()).isEqualTo(100.0);
        assertThat(stats.getDifficultyErrorStats().get(1).getLabel()).isEqualTo("Trung bình");
        assertThat(stats.getDifficultyErrorStats().get(1).getWrongRate()).isEqualTo(50.0);
        assertThat(stats.getDifficultyErrorStats().get(2).getLabel()).isEqualTo("Khó");
        assertThat(stats.getDifficultyErrorStats().get(2).getWrongRate()).isEqualTo(100.0);

        // Kiểm tra bộ lọc onlyViolations giữ nguyên thống kê tổng hợp nhưng lọc bảng điểm
        ExamStatisticsResponseDTO filteredStats = service.getExamStatistics(10L, 101L, false, null, true);
        assertThat(filteredStats.getTotalAttempts()).isEqualTo(2);
        assertThat(filteredStats.getChapterErrorStats()).hasSize(2);
        assertThat(filteredStats.getAttempts()).hasSize(1);
        assertThat(filteredStats.getAttempts().get(0).getAttemptId()).isEqualTo(1000L);
        assertThat(filteredStats.getAttempts().get(0).getViolationCount()).isEqualTo(2);
    }

    @Test
    @DisplayName("Integration: Đề thường tính đúng thống kê Chương/Độ khó, lọc violationCount > 0 và render UI Chart.js")
    void testIntegrationRegularExamChapterDifficultyAndViolationFilterAndHtmlRender() throws Exception {
        User teacher = userRepository.findByUsername("teacher").orElseThrow();
        User sv1 = createUser("stat_sv1", RoleName.ROLE_STUDENT);
        User sv2 = createUser("stat_sv2", RoleName.ROLE_STUDENT);

        Subject subject = subjectRepository.saveAndFlush(Subject.builder()
                .subjectCode("STAT_" + System.nanoTime())
                .subjectName("Mạng máy tính")
                .teacher(teacher)
                .build());
        Chapter ch1 = chapterRepository.saveAndFlush(Chapter.builder()
                .subject(subject).chapterNumber(1).chapterTitle("Tổng quan mạng").build());
        Chapter ch2 = chapterRepository.saveAndFlush(Chapter.builder()
                .subject(subject).chapterNumber(2).chapterTitle("Tầng giao vận").build());

        Question q1Easy = createSingleChoiceQuestion(subject, ch1, teacher, "Câu 1 mô hình OSI?", DifficultyLevel.EASY);
        Question q2Med = createSingleChoiceQuestion(subject, ch2, teacher, "Câu 2 giao thức TCP?", DifficultyLevel.MEDIUM);
        Question q3Hard = createSingleChoiceQuestion(subject, ch2, teacher, "Câu 3 kiểm soát tắc nghẽn?", DifficultyLevel.HARD);

        LocalDateTime now = LocalDateTime.now();
        Exam exam = examRepository.saveAndFlush(Exam.builder()
                .title("Kiểm tra Mạng Chương 1-2")
                .subject(subject)
                .createdBy(teacher)
                .status(ExamStatus.PUBLISHED)
                .durationMinutes(45)
                .startTime(now.minusHours(1))
                .endTime(now.plusHours(2))
                .totalQuestions(3)
                .passScore(5.0)
                .build());
        examQuestionRepository.saveAndFlush(new ExamQuestion(exam, q1Easy, 1, 3.33));
        examQuestionRepository.saveAndFlush(new ExamQuestion(exam, q2Med, 2, 3.33));
        examQuestionRepository.saveAndFlush(new ExamQuestion(exam, q3Hard, 3, 3.34));

        // sv1: đúng Q1, Q2; sai Q3; có 1 lần vi phạm rời màn hình
        Long att1 = studentExamService.startOrResumeExam(exam.getId(), sv1.getId()).getAttemptId();
        studentExamService.saveAnswer(att1, new AutoSaveAnswerRequestDTO(q1Easy.getId(), List.of(findOptionId(q1Easy, true))), sv1.getId());
        studentExamService.saveAnswer(att1, new AutoSaveAnswerRequestDTO(q2Med.getId(), List.of(findOptionId(q2Med, true))), sv1.getId());
        studentExamService.saveAnswer(att1, new AutoSaveAnswerRequestDTO(q3Hard.getId(), List.of(findOptionId(q3Hard, false))), sv1.getId());
        studentExamService.recordViolation(att1, new ViolationReportRequestDTO("TAB_HIDDEN", "Chuyển tab"), sv1.getId());
        studentExamService.submitExam(att1, sv1.getId());

        // sv2: đúng Q1; sai Q2, Q3; không vi phạm
        Long att2 = studentExamService.startOrResumeExam(exam.getId(), sv2.getId()).getAttemptId();
        studentExamService.saveAnswer(att2, new AutoSaveAnswerRequestDTO(q1Easy.getId(), List.of(findOptionId(q1Easy, true))), sv2.getId());
        studentExamService.saveAnswer(att2, new AutoSaveAnswerRequestDTO(q2Med.getId(), List.of(findOptionId(q2Med, false))), sv2.getId());
        studentExamService.saveAnswer(att2, new AutoSaveAnswerRequestDTO(q3Hard.getId(), List.of(findOptionId(q3Hard, false))), sv2.getId());
        studentExamService.submitExam(att2, sv2.getId());

        ExamStatisticsResponseDTO stats = examStatisticsService.getExamStatistics(exam.getId(), teacher.getId(), false, null);
        assertThat(stats.getTotalAttempts()).isEqualTo(2);
        assertThat(stats.getAttempts()).allMatch(a -> a.getVariantCode() == null);

        // Chương 2 có 4 lượt trả lời (sv1 đúng Q2, sai Q3; sv2 sai Q2, sai Q3) -> 3 sai / 4 = 75.0% sai
        // Chương 1 có 2 lượt trả lời (đều đúng Q1) -> 0.0% sai
        assertThat(stats.getChapterErrorStats()).hasSize(2);
        assertThat(stats.getChapterErrorStats().get(0).getChapterNumber()).isEqualTo(2);
        assertThat(stats.getChapterErrorStats().get(0).getWrongRate()).isEqualTo(75.0);
        assertThat(stats.getChapterErrorStats().get(0).getCorrectRate()).isEqualTo(25.0);
        assertThat(stats.getChapterErrorStats().get(1).getChapterNumber()).isEqualTo(1);
        assertThat(stats.getChapterErrorStats().get(1).getWrongRate()).isEqualTo(0.0);

        // Độ khó: EASY=100% đúng, MEDIUM=50% đúng, HARD=0% đúng
        assertThat(stats.getDifficultyErrorStats()).hasSize(3);
        assertThat(stats.getDifficultyErrorStats().get(0).getCorrectRate()).isEqualTo(100.0);
        assertThat(stats.getDifficultyErrorStats().get(1).getCorrectRate()).isEqualTo(50.0);
        assertThat(stats.getDifficultyErrorStats().get(2).getCorrectRate()).isEqualTo(0.0);

        // Render trang results.html đầy đủ
        CustomUserDetails teacherDetails = new CustomUserDetails(teacher);
        mockMvc.perform(get("/teacher/exams/" + exam.getId() + "/results").with(user(teacherDetails)))
                .andExpect(status().isOk())
                .andExpect(view().name("teacher/exams/results"))
                .andExpect(content().string(Matchers.containsString("chapterErrorChart")))
                .andExpect(content().string(Matchers.containsString("difficultyErrorChart")))
                .andExpect(content().string(Matchers.containsString("onlyViolationsToggle")))
                .andExpect(content().string(Matchers.containsString(sv1.getFullName())))
                .andExpect(content().string(Matchers.containsString(sv2.getFullName())))
                .andExpect(content().string(Matchers.containsString("Tầng giao vận")));

        // Filter onlyViolations=true trên controller
        mockMvc.perform(get("/teacher/exams/" + exam.getId() + "/results")
                        .param("onlyViolations", "true")
                        .with(user(teacherDetails)))
                .andExpect(status().isOk())
                .andExpect(model().attribute("onlyViolations", true))
                .andExpect(content().string(Matchers.containsString(sv1.getFullName())))
                .andExpect(content().string(Matchers.not(Matchers.containsString(sv2.getFullName()))));
    }

    @Test
    @DisplayName("Integration: Thống kê đề nhiều mã đề (101, 102) hiển thị badge Mã đề và xuất CSV tương thích")
    void testIntegrationMultiVariantExamStatisticsAndVariantBadgeRendering() throws Exception {
        User teacher = userRepository.findByUsername("teacher").orElseThrow();
        User sv1 = createUser("mv_sv1", RoleName.ROLE_STUDENT);
        User sv2 = createUser("mv_sv2", RoleName.ROLE_STUDENT);

        Subject subject = subjectRepository.saveAndFlush(Subject.builder()
                .subjectCode("MV_" + System.nanoTime())
                .subjectName("Cơ sở dữ liệu")
                .teacher(teacher)
                .build());
        Chapter ch1 = chapterRepository.saveAndFlush(Chapter.builder()
                .subject(subject).chapterNumber(1).chapterTitle("Mô hình ER").build());
        Chapter ch2 = chapterRepository.saveAndFlush(Chapter.builder()
                .subject(subject).chapterNumber(2).chapterTitle("Chuẩn hóa BCNF").build());

        Question qShared = createSingleChoiceQuestion(subject, ch1, teacher, "Câu chung ER?", DifficultyLevel.EASY);
        Question qVar101Only = createSingleChoiceQuestion(subject, ch2, teacher, "Câu riêng mã 101?", DifficultyLevel.HARD);
        Question qVar102Only = createSingleChoiceQuestion(subject, ch2, teacher, "Câu riêng mã 102?", DifficultyLevel.MEDIUM);

        LocalDateTime now = LocalDateTime.now();
        Exam exam = examRepository.saveAndFlush(Exam.builder()
                .title("Kiểm tra Đa mã đề CSDL")
                .subject(subject)
                .createdBy(teacher)
                .status(ExamStatus.PUBLISHED)
                .durationMinutes(30)
                .startTime(now.minusHours(1))
                .endTime(now.plusHours(2))
                .totalQuestions(2)
                .passScore(5.0)
                .shuffleOptions(false)
                .shuffleQuestions(false)
                .build());

        ExamVariant v101 = examVariantRepository.saveAndFlush(ExamVariant.builder().exam(exam).variantCode("101").build());
        ExamVariant v102 = examVariantRepository.saveAndFlush(ExamVariant.builder().exam(exam).variantCode("102").build());

        examVariantQuestionRepository.saveAndFlush(new ExamVariantQuestion(v101, qShared, 1, 5.0));
        examVariantQuestionRepository.saveAndFlush(new ExamVariantQuestion(v101, qVar101Only, 2, 5.0));
        examVariantQuestionRepository.saveAndFlush(new ExamVariantQuestion(v102, qShared, 1, 5.0));
        examVariantQuestionRepository.saveAndFlush(new ExamVariantQuestion(v102, qVar102Only, 2, 5.0));

        Map<Long, Question> qById = Map.of(
                qShared.getId(), qShared,
                qVar101Only.getId(), qVar101Only,
                qVar102Only.getId(), qVar102Only
        );

        // 2 sinh viên lần lượt vào thi -> nhận lần lượt 2 mã đề 101 và 102
        ExamTakeResponseDTO take1 = studentExamService.startOrResumeExam(exam.getId(), sv1.getId());
        for (ExamQuestionTakeDTO qDto : take1.getQuestions()) {
            Question q = qById.get(qDto.getQuestionId());
            boolean answerCorrect = q.getId().equals(qShared.getId());
            studentExamService.saveAnswer(take1.getAttemptId(),
                    new AutoSaveAnswerRequestDTO(q.getId(), List.of(findOptionId(q, answerCorrect))), sv1.getId());
        }
        studentExamService.submitExam(take1.getAttemptId(), sv1.getId());

        ExamTakeResponseDTO take2 = studentExamService.startOrResumeExam(exam.getId(), sv2.getId());
        for (ExamQuestionTakeDTO qDto : take2.getQuestions()) {
            Question q = qById.get(qDto.getQuestionId());
            boolean answerCorrect = true;
            studentExamService.saveAnswer(take2.getAttemptId(),
                    new AutoSaveAnswerRequestDTO(q.getId(), List.of(findOptionId(q, answerCorrect))), sv2.getId());
        }
        studentExamService.submitExam(take2.getAttemptId(), sv2.getId());

        ExamStatisticsResponseDTO stats = examStatisticsService.getExamStatistics(exam.getId(), teacher.getId(), false, null);
        assertThat(stats.getTotalAttempts()).isEqualTo(2);
        assertThat(stats.getAttempts())
                .extracting(TeacherAttemptItemDTO::getVariantCode)
                .containsExactlyInAnyOrder("101", "102");

        // qShared xuất hiện ở cả 2 mã đề -> totalResponses = 2; câu riêng mỗi mã đề -> totalResponses = 1
        Map<Long, QuestionErrorStatDTO> statByQuestionId = new HashMap<>();
        for (QuestionErrorStatDTO dto : stats.getQuestionErrorStats()) {
            statByQuestionId.put(dto.getQuestionId(), dto);
        }
        assertThat(statByQuestionId).hasSize(3);
        assertThat(statByQuestionId.get(qShared.getId()).getTotalResponses()).isEqualTo(2L);
        assertThat(statByQuestionId.get(qShared.getId()).getCorrectRate()).isEqualTo(100.0);
        assertThat(statByQuestionId.get(qVar101Only.getId()).getTotalResponses()).isEqualTo(1L);
        assertThat(statByQuestionId.get(qVar102Only.getId()).getTotalResponses()).isEqualTo(1L);

        // Kiểm tra UI render badge Mã đề 101 & Mã đề 102
        CustomUserDetails teacherDetails = new CustomUserDetails(teacher);
        mockMvc.perform(get("/teacher/exams/" + exam.getId() + "/results").with(user(teacherDetails)))
                .andExpect(status().isOk())
                .andExpect(view().name("teacher/exams/results"))
                .andExpect(content().string(Matchers.containsString("Mã đề 101")))
                .andExpect(content().string(Matchers.containsString("Mã đề 102")));

        // Kiểm tra export CSV giữ nguyên định dạng BOM UTF-8 tương thích
        byte[] csvBytes = examStatisticsService.exportExamResultsToCsv(exam.getId(), teacher.getId(), false);
        assertThat(csvBytes).hasSizeGreaterThan(3);
        assertThat(csvBytes[0]).isEqualTo((byte) 0xEF);
        assertThat(csvBytes[1]).isEqualTo((byte) 0xBB);
        assertThat(csvBytes[2]).isEqualTo((byte) 0xBF);
        String csv = new String(csvBytes, 3, csvBytes.length - 3, StandardCharsets.UTF_8);
        assertThat(csv).contains("STT,Họ và tên,Tên đăng nhập,Email,Thời gian bắt đầu,Thời gian nộp bài,Trạng thái,Số câu đúng,Điểm số,Kết quả,Số lần rời màn hình");
        assertThat(csv).contains(sv1.getUsername());
        assertThat(csv).contains(sv2.getUsername());
    }
}
