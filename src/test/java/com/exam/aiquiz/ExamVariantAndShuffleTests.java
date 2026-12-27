package com.exam.aiquiz;

import com.exam.aiquiz.config.CustomUserDetails;
import com.exam.aiquiz.dto.*;
import com.exam.aiquiz.entity.*;
import com.exam.aiquiz.enums.*;
import com.exam.aiquiz.exception.BusinessRuleException;
import com.exam.aiquiz.repository.*;
import com.exam.aiquiz.service.ExamService;
import com.exam.aiquiz.service.StudentExamService;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.hamcrest.Matchers;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.*;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
@Transactional
class ExamVariantAndShuffleTests {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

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
    private ExamAttemptRepository examAttemptRepository;

    @Autowired
    private AttemptAnswerRepository attemptAnswerRepository;

    @Autowired
    private ExamService examService;

    @Autowired
    private StudentExamService studentExamService;

    private User createUser(String prefix, RoleName roleName) {
        Role role = roleRepository.findByName(roleName).orElseThrow();
        long ts = System.nanoTime();
        return userRepository.saveAndFlush(User.builder()
                .username(prefix + "_" + ts)
                .email(prefix + "_" + ts + "@eduquiz.vn")
                .passwordHash(passwordEncoder.encode("Pass@123"))
                .fullName("User " + prefix + " " + ts)
                .role(role)
                .status(UserStatus.ACTIVE)
                .build());
    }

    private Subject createSubject(User teacher, String codePrefix) {
        long ts = System.nanoTime();
        return subjectRepository.saveAndFlush(Subject.builder()
                .subjectCode(codePrefix + "_" + ts)
                .subjectName("Môn học " + codePrefix)
                .teacher(teacher)
                .build());
    }

    private Chapter createChapter(Subject subject, int number, String title) {
        return chapterRepository.saveAndFlush(Chapter.builder()
                .subject(subject)
                .chapterNumber(number)
                .chapterTitle(title)
                .build());
    }

    private Question createFourOptionQuestion(Subject subject, Chapter chapter, User teacher,
                                              String content, DifficultyLevel diff, int correctIndex) {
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
        OptionLabel[] labels = {OptionLabel.A, OptionLabel.B, OptionLabel.C, OptionLabel.D};
        for (int i = 0; i < 4; i++) {
            q.addOption(QuestionOption.builder()
                    .optionLabel(labels[i])
                    .content("Lựa chọn " + labels[i] + " của " + content)
                    .isCorrect(i == correctIndex)
                    .build());
        }
        return questionRepository.saveAndFlush(q);
    }

    private Question createTrueFalseQuestion(Subject subject, Chapter chapter, User teacher,
                                             String content, DifficultyLevel diff, boolean trueIsCorrect) {
        Question q = Question.builder()
                .subject(subject)
                .chapter(chapter)
                .createdBy(teacher)
                .content(content)
                .questionType(QuestionType.TRUE_FALSE)
                .difficultyLevel(diff)
                .explanation("Giải thích Đúng/Sai")
                .isActive(true)
                .build();
        q.addOption(QuestionOption.builder().optionLabel(OptionLabel.A).content("Đúng").isCorrect(trueIsCorrect).build());
        q.addOption(QuestionOption.builder().optionLabel(OptionLabel.B).content("Sai").isCorrect(!trueIsCorrect).build());
        return questionRepository.saveAndFlush(q);
    }

    // =========================================================================
    // 1. SHUFFLE OPTIONS & SNAPSHOT TESTS
    // =========================================================================

    @Test
    @DisplayName("Đảo đáp án ổn định theo (attemptId, questionId), giữ nguyên TRUE_FALSE, chấm đúng theo optionId và ghi correctOptionLabelSnapshot")
    void testShuffleOptionsDeterministic_PreservesTrueFalse_AndSnapshotsCorrectLabel() {
        User teacher = createUser("gv_shuf", RoleName.ROLE_TEACHER);
        Subject subject = createSubject(teacher, "SHUF");
        Chapter ch1 = createChapter(subject, 1, "Chương 1");

        // Đáp án đúng đặt ở index 2 (nhãn gốc C) để kiểm tra correctOptionLabelSnapshot = C và chấm điểm theo optionId
        Question scq = createFourOptionQuestion(subject, ch1, teacher, "Câu 4 đáp án?", DifficultyLevel.EASY, 2);
        Question tfq = createTrueFalseQuestion(subject, ch1, teacher, "Java là ngôn ngữ hướng đối tượng?", DifficultyLevel.EASY, true);

        ExamFormDTO form = ExamFormDTO.builder()
                .title("Đề kiểm tra đảo đáp án")
                .subjectId(subject.getId())
                .durationMinutes(30)
                .passScore(5.0)
                .shuffleQuestions(false)
                .shuffleOptions(true)
                .startTime(LocalDateTime.now().minusHours(1))
                .endTime(LocalDateTime.now().plusDays(1))
                .build();

        Exam exam = examService.createExam(form, teacher.getId());
        examService.addManualQuestions(exam.getId(), List.of(scq.getId(), tfq.getId()), teacher.getId());
        examService.publishExam(exam.getId(), teacher.getId());

        // Tạo 5 sinh viên để kiểm tra phân hóa thứ tự đáp án giữa các attemptId khác nhau
        List<List<Long>> observedOptionOrders = new ArrayList<>();
        ExamTakeResponseDTO firstTake = null;
        User firstStudent = null;

        for (int i = 0; i < 5; i++) {
            User sv = createUser("sv_shuf_" + i, RoleName.ROLE_STUDENT);
            ExamTakeResponseDTO take1 = studentExamService.startOrResumeExam(exam.getId(), sv.getId());
            ExamTakeResponseDTO take2 = studentExamService.getExamTakeDetail(take1.getAttemptId(), sv.getId()); // giả lập F5

            ExamQuestionTakeDTO qSc1 = take1.getQuestions().get(0);
            ExamQuestionTakeDTO qSc2 = take2.getQuestions().get(0);

            // F5 giữ nguyên hoàn toàn thứ tự optionId và optionLabel
            assertThat(qSc1.getOptions()).extracting(ExamOptionTakeDTO::getOptionId)
                    .containsExactlyElementsOf(qSc2.getOptions().stream().map(ExamOptionTakeDTO::getOptionId).toList());
            assertThat(qSc1.getOptions()).extracting(ExamOptionTakeDTO::getOptionLabel)
                    .containsExactly(OptionLabel.A, OptionLabel.B, OptionLabel.C, OptionLabel.D);

            // Câu TRUE_FALSE không bị xáo trộn nhãn hay thứ tự
            ExamQuestionTakeDTO qTf = take1.getQuestions().get(1);
            assertThat(qTf.getOptions()).extracting(ExamOptionTakeDTO::getOptionLabel)
                    .containsExactly(OptionLabel.A, OptionLabel.B);
            assertThat(qTf.getOptions()).extracting(ExamOptionTakeDTO::getOptionContent)
                    .containsExactly("Đúng", "Sai");

            observedOptionOrders.add(qSc1.getOptions().stream().map(ExamOptionTakeDTO::getOptionId).toList());
            if (i == 0) {
                firstTake = take1;
                firstStudent = sv;
            }
        }

        // Ít nhất 2 lượt thi khác nhau có thứ tự đáp án khác nhau
        assertThat(new HashSet<>(observedOptionOrders).size()).isGreaterThan(1);

        // Tìm đúng optionId của câu 4 đáp án (kể cả sau khi đã bị đảo vị trí hiển thị)
        Long originalCorrectOptionId = scq.getOptions().stream()
                .filter(QuestionOption::isCorrect)
                .findFirst().orElseThrow().getId();
        Long tfCorrectOptionId = tfq.getOptions().stream()
                .filter(QuestionOption::isCorrect)
                .findFirst().orElseThrow().getId();

        studentExamService.saveAnswer(firstTake.getAttemptId(),
                new AutoSaveAnswerRequestDTO(scq.getId(), List.of(originalCorrectOptionId)), firstStudent.getId());
        studentExamService.saveAnswer(firstTake.getAttemptId(),
                new AutoSaveAnswerRequestDTO(tfq.getId(), List.of(tfCorrectOptionId)), firstStudent.getId());

        // Kiểm tra AttemptAnswer đã ghi correctOptionLabelSnapshot = OptionLabel.C cho scq
        List<AttemptAnswer> savedAnswers = attemptAnswerRepository.findByAttempt_IdAndQuestion_Id(
                firstTake.getAttemptId(), scq.getId());
        assertThat(savedAnswers).hasSize(1);
        assertThat(savedAnswers.get(0).getCorrectOptionLabelSnapshot()).isEqualTo(OptionLabel.C);

        SubmitExamResponseDTO submitted = studentExamService.submitExam(firstTake.getAttemptId(), firstStudent.getId());
        assertThat(submitted.getTotalScore()).isEqualTo(10.0);
        assertThat(submitted.getCorrectCount()).isEqualTo(2);
    }

    @Test
    @DisplayName("Khi tắt shuffleOptions = false, đáp án giữ nguyên thứ tự gốc")
    void testShuffleOptionsDisabled_PreservesOriginalOrder() {
        User teacher = createUser("gv_noshuf", RoleName.ROLE_TEACHER);
        User student = createUser("sv_noshuf", RoleName.ROLE_STUDENT);
        Subject subject = createSubject(teacher, "NOSHUF");
        Chapter ch1 = createChapter(subject, 1, "Chương 1");
        Question scq = createFourOptionQuestion(subject, ch1, teacher, "Câu giữ nguyên thứ tự?", DifficultyLevel.MEDIUM, 1);

        Exam exam = examService.createExam(ExamFormDTO.builder()
                .title("Đề không đảo đáp án")
                .subjectId(subject.getId())
                .durationMinutes(20)
                .passScore(5.0)
                .shuffleQuestions(false)
                .shuffleOptions(false)
                .startTime(LocalDateTime.now().minusHours(1))
                .endTime(LocalDateTime.now().plusDays(1))
                .build(), teacher.getId());
        examService.addManualQuestions(exam.getId(), List.of(scq.getId()), teacher.getId());
        examService.publishExam(exam.getId(), teacher.getId());

        ExamTakeResponseDTO take = studentExamService.startOrResumeExam(exam.getId(), student.getId());
        List<Long> originalIds = scq.getOptions().stream().map(QuestionOption::getId).toList();
        assertThat(take.getQuestions().get(0).getOptions())
                .extracting(ExamOptionTakeDTO::getOptionId)
                .containsExactlyElementsOf(originalIds);
        assertThat(take.getVariantCode()).isNull();
    }

    // =========================================================================
    // 2. INDEPENDENT EXAM VARIANTS TESTS
    // =========================================================================

    @Test
    @DisplayName("Sinh 3 mã đề độc lập từ ma trận, phân bổ đều sinh viên, chặn trả lời câu thuộc mã đề khác và chấm điểm chuẩn")
    void testGenerateMultiVariants_Distribution_CrossVariantAnswerBlocked_AndGrading() {
        User teacher = createUser("gv_var", RoleName.ROLE_TEACHER);
        User otherTeacher = createUser("gv_other", RoleName.ROLE_TEACHER);
        Subject subject = createSubject(teacher, "VAR");
        Chapter ch1 = createChapter(subject, 1, "Chương 1");
        Chapter ch2 = createChapter(subject, 2, "Chương 2");

        // Tạo 6 câu EASY ở ch1 và 6 câu HARD ở ch2 để đủ cho 3 mã đề mỗi mã 2 EASY + 2 HARD
        List<Question> ch1Easy = new ArrayList<>();
        List<Question> ch2Hard = new ArrayList<>();
        for (int i = 1; i <= 6; i++) {
            ch1Easy.add(createFourOptionQuestion(subject, ch1, teacher, "Ch1 Easy #" + i, DifficultyLevel.EASY, 0));
            ch2Hard.add(createFourOptionQuestion(subject, ch2, teacher, "Ch2 Hard #" + i, DifficultyLevel.HARD, 1));
        }

        Exam exam = examService.createExam(ExamFormDTO.builder()
                .title("Đề thi đa mã đề")
                .subjectId(subject.getId())
                .durationMinutes(45)
                .passScore(5.0)
                .shuffleQuestions(false)
                .shuffleOptions(true)
                .startTime(LocalDateTime.now().minusHours(1))
                .endTime(LocalDateTime.now().plusDays(1))
                .build(), teacher.getId());

        List<ExamMatrixRuleDTO> rules = List.of(
                ExamMatrixRuleDTO.builder().chapterId(ch1.getId()).difficultyLevel(DifficultyLevel.EASY).questionCount(2).build(),
                ExamMatrixRuleDTO.builder().chapterId(ch2.getId()).difficultyLevel(DifficultyLevel.HARD).questionCount(2).build()
        );

        // IDOR check: giảng viên khác không được sinh mã đề
        assertThatThrownBy(() -> examService.generateVariantsByMatrix(exam.getId(), 3, rules, otherTeacher.getId()))
                .isInstanceOf(AccessDeniedException.class);

        // Validate số lượng mã đề ngoài khoảng 1..10
        assertThatThrownBy(() -> examService.generateVariantsByMatrix(exam.getId(), 11, rules, teacher.getId()))
                .isInstanceOf(BusinessRuleException.class);

        // Sinh 3 mã đề độc lập ("101", "102", "103")
        examService.generateVariantsByMatrix(exam.getId(), 3, rules, teacher.getId());

        ExamDetailResponseDTO detail = examService.getExamDetail(exam.getId(), teacher.getId());
        assertThat(detail.getTotalQuestions()).isEqualTo(4);
        assertThat(detail.getVariantCount()).isEqualTo(3);
        assertThat(detail.getVariantCodes()).containsExactly("101", "102", "103");
        assertThat(detail.isCanPublish()).isTrue();
        assertThat(examQuestionRepository.countByExam_Id(exam.getId())).isZero();

        // Mỗi mã đề có 4 câu (2 EASY Ch1, 2 HARD Ch2) và tổng điểm đúng 10.00
        for (ExamVariantSummaryDTO v : detail.getVariants()) {
            assertThat(v.getTotalQuestions()).isEqualTo(4);
            double sumPts = v.getQuestions().stream().mapToDouble(ExamQuestionDetailDTO::getPoints).sum();
            assertThat(Math.round(sumPts * 100.0) / 100.0).isEqualTo(10.0);
            assertThat(v.getQuestions().stream().filter(q -> q.getDifficultyLevel() == DifficultyLevel.EASY)).hasSize(2);
            assertThat(v.getQuestions().stream().filter(q -> q.getDifficultyLevel() == DifficultyLevel.HARD)).hasSize(2);
        }

        // Vì có 6 câu mỗi pool và bốc 2 câu/mã -> 3 mã đề hoàn toàn độc lập không trùng câu nào!
        Set<Long> allPickedIds = new HashSet<>();
        detail.getVariants().forEach(v -> v.getQuestions().forEach(q -> allPickedIds.add(q.getQuestionId())));
        assertThat(allPickedIds).hasSize(12);

        // Phát hành đề thi thành công
        examService.publishExam(exam.getId(), teacher.getId());

        // 4 sinh viên vào thi -> phân bổ round-robin 101, 102, 103, 101
        User sv1 = createUser("sv_v1", RoleName.ROLE_STUDENT);
        User sv2 = createUser("sv_v2", RoleName.ROLE_STUDENT);
        User sv3 = createUser("sv_v3", RoleName.ROLE_STUDENT);
        User sv4 = createUser("sv_v4", RoleName.ROLE_STUDENT);

        ExamTakeResponseDTO take1 = studentExamService.startOrResumeExam(exam.getId(), sv1.getId());
        ExamTakeResponseDTO take2 = studentExamService.startOrResumeExam(exam.getId(), sv2.getId());
        ExamTakeResponseDTO take3 = studentExamService.startOrResumeExam(exam.getId(), sv3.getId());
        ExamTakeResponseDTO take4 = studentExamService.startOrResumeExam(exam.getId(), sv4.getId());

        assertThat(List.of(take1.getVariantCode(), take2.getVariantCode(), take3.getVariantCode(), take4.getVariantCode()))
                .containsExactly("101", "102", "103", "101");

        // F5 lại phòng thi sv1 phải giữ nguyên mã đề 101 và bộ câu hỏi của mã đề 101
        ExamTakeResponseDTO take1Reload = studentExamService.startOrResumeExam(exam.getId(), sv1.getId());
        assertThat(take1Reload.getVariantCode()).isEqualTo("101");
        assertThat(take1Reload.getQuestions()).extracting(ExamQuestionTakeDTO::getQuestionId)
                .containsExactlyElementsOf(take1.getQuestions().stream().map(ExamQuestionTakeDTO::getQuestionId).toList());

        // Sinh viên 1 không được lưu đáp án cho câu hỏi thuộc mã đề 102 (take2)
        Long questionFromVariant102 = take2.getQuestions().get(0).getQuestionId();
        assertThat(take1.getQuestions().stream().map(ExamQuestionTakeDTO::getQuestionId).toList())
                .doesNotContain(questionFromVariant102);

        Question q102 = questionRepository.findById(questionFromVariant102).orElseThrow();
        Long anyOptFrom102 = q102.getOptions().get(0).getId();

        assertThatThrownBy(() -> studentExamService.saveAnswer(
                take1.getAttemptId(),
                new AutoSaveAnswerRequestDTO(questionFromVariant102, List.of(anyOptFrom102)),
                sv1.getId()))
                .isInstanceOf(BusinessRuleException.class)
                .hasMessageContaining("không thuộc mã đề thi");

        // Sinh viên 1 trả lời đúng hết cả 4 câu của mã đề 101 -> 10.0 điểm
        for (ExamQuestionTakeDTO qTake : take1.getQuestions()) {
            Question qEntity = questionRepository.findById(qTake.getQuestionId()).orElseThrow();
            Long rightOptId = qEntity.getOptions().stream()
                    .filter(QuestionOption::isCorrect)
                    .findFirst().orElseThrow().getId();
            studentExamService.saveAnswer(take1.getAttemptId(),
                    new AutoSaveAnswerRequestDTO(qTake.getQuestionId(), List.of(rightOptId)),
                    sv1.getId());
        }

        SubmitExamResponseDTO submit1 = studentExamService.submitExam(take1.getAttemptId(), sv1.getId());
        assertThat(submit1.getTotalScore()).isEqualTo(10.0);
        assertThat(submit1.getCorrectCount()).isEqualTo(4);

        ExamResultResponseDTO result1 = studentExamService.getExamResult(take1.getAttemptId(), sv1.getId());
        assertThat(result1.getVariantCode()).isEqualTo("101");
        assertThat(result1.getQuestions()).hasSize(4);

        // Kiểm tra bảo vệ câu hỏi trong ExamVariantQuestionRepository
        Long qIn101Id = take1.getQuestions().get(0).getQuestionId();
        assertThat(examVariantQuestionRepository.existsByQuestion_Id(qIn101Id)).isTrue();
        assertThat(examVariantQuestionRepository.countByQuestion_Id(qIn101Id)).isEqualTo(1L);
        assertThat(examVariantQuestionRepository.findExamStatusesByQuestionId(qIn101Id))
                .containsExactly(ExamStatus.PUBLISHED);
    }

    @Test
    @DisplayName("Sinh variantCount = 1 chuyển về 1 đề chuẩn và xóa các mã đề cũ sạch sẽ")
    void testGenerateVariantCountOne_ResetsVariantsToStandardExam() {
        User teacher = createUser("gv_v1", RoleName.ROLE_TEACHER);
        Subject subject = createSubject(teacher, "V1");
        Chapter ch1 = createChapter(subject, 1, "Chương 1");
        createFourOptionQuestion(subject, ch1, teacher, "Q1", DifficultyLevel.EASY, 0);
        createFourOptionQuestion(subject, ch1, teacher, "Q2", DifficultyLevel.EASY, 0);

        Exam exam = examService.createExam(ExamFormDTO.builder()
                .title("Đề chuyển đổi mã đề")
                .subjectId(subject.getId())
                .durationMinutes(30)
                .passScore(5.0)
                .build(), teacher.getId());

        List<ExamMatrixRuleDTO> rules = List.of(
                ExamMatrixRuleDTO.builder().chapterId(ch1.getId()).difficultyLevel(DifficultyLevel.EASY).questionCount(2).build()
        );

        examService.generateVariantsByMatrix(exam.getId(), 2, rules, teacher.getId());
        assertThat(examVariantRepository.countByExam_Id(exam.getId())).isEqualTo(2);

        // Chuyển về 1 đề chuẩn
        examService.generateVariantsByMatrix(exam.getId(), 1, rules, teacher.getId());
        assertThat(examVariantRepository.countByExam_Id(exam.getId())).isZero();
        assertThat(examQuestionRepository.countByExam_Id(exam.getId())).isEqualTo(2);

        ExamDetailResponseDTO detail = examService.getExamDetail(exam.getId(), teacher.getId());
        assertThat(detail.getVariantCount()).isZero();
        assertThat(detail.getQuestions()).hasSize(2);
    }

    // =========================================================================
    // 3. MOCKMVC CONTROLLER & TEMPLATE INTEGRATION TESTS
    // =========================================================================

    @Test
    @DisplayName("Luồng MockMvc đầy đủ: cấu hình shuffleOptions, sinh mã đề qua REST API, thi và hiển thị huy hiệu Mã đề")
    void testEndToEndMockMvc_VariantGenerationAndBadges() throws Exception {
        User teacher = createUser("gv_mvc", RoleName.ROLE_TEACHER);
        User otherTeacher = createUser("gv_mvc_other", RoleName.ROLE_TEACHER);
        User student = createUser("sv_mvc", RoleName.ROLE_STUDENT);

        Subject subject = createSubject(teacher, "MVC");
        Chapter ch1 = createChapter(subject, 1, "Chương 1");
        createFourOptionQuestion(subject, ch1, teacher, "MVC Q1", DifficultyLevel.MEDIUM, 0);
        createFourOptionQuestion(subject, ch1, teacher, "MVC Q2", DifficultyLevel.MEDIUM, 1);
        createFourOptionQuestion(subject, ch1, teacher, "MVC Q3", DifficultyLevel.MEDIUM, 2);
        createFourOptionQuestion(subject, ch1, teacher, "MVC Q4", DifficultyLevel.MEDIUM, 3);

        CustomUserDetails teacherDetails = new CustomUserDetails(teacher);
        CustomUserDetails otherTeacherDetails = new CustomUserDetails(otherTeacher);
        CustomUserDetails studentDetails = new CustomUserDetails(student);

        // 1. Form tạo đề có switch shuffleOptions
        mockMvc.perform(get("/teacher/exams/create").with(user(teacherDetails)))
                .andExpect(status().isOk())
                .andExpect(content().string(Matchers.containsString("id=\"shuffleOptions\"")));

        // 2. Tạo đề với shuffleOptions = false
        String redirectToDetail = mockMvc.perform(post("/teacher/exams/create")
                        .with(user(teacherDetails))
                        .with(csrf())
                        .param("title", "Đề thi MockMvc Đa Mã Đề")
                        .param("subjectId", subject.getId().toString())
                        .param("durationMinutes", "30")
                        .param("passScore", "5.0")
                        .param("shuffleQuestions", "true")
                        .param("shuffleOptions", "false"))
                .andExpect(status().is3xxRedirection())
                .andReturn().getResponse().getRedirectedUrl();

        Long examId = Long.parseLong(redirectToDetail.replaceAll(".*/teacher/exams/(\\d+)", "$1"));
        Exam createdExam = examRepository.findById(examId).orElseThrow();
        assertThat(createdExam.isShuffleOptions()).isFalse();

        // 3. Sinh 2 mã đề qua POST /api/teacher/exams/{examId}/variants-generate
        ExamVariantsGenerateRequestDTO genReq = ExamVariantsGenerateRequestDTO.builder()
                .examId(examId)
                .variantCount(2)
                .rules(List.of(ExamMatrixRuleDTO.builder()
                        .chapterId(ch1.getId())
                        .difficultyLevel(DifficultyLevel.MEDIUM)
                        .questionCount(2)
                        .build()))
                .build();

        // Sinh viên bị chặn 403
        mockMvc.perform(post("/api/teacher/exams/" + examId + "/variants-generate")
                        .with(user(studentDetails))
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(genReq)))
                .andExpect(status().isForbidden());

        // Giảng viên khác bị chặn 403 (IDOR)
        mockMvc.perform(post("/api/teacher/exams/" + examId + "/variants-generate")
                        .with(user(otherTeacherDetails))
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(genReq)))
                .andExpect(status().isForbidden());

        // Chủ sở hữu sinh thành công 200 OK
        mockMvc.perform(post("/api/teacher/exams/" + examId + "/variants-generate")
                        .with(user(teacherDetails))
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(genReq)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.variantCount").value(2));

        // 4. Trang detail.html hiển thị Mã đề 101, 102 và Đảo đáp án
        mockMvc.perform(get("/teacher/exams/" + examId).with(user(teacherDetails)))
                .andExpect(status().isOk())
                .andExpect(content().string(Matchers.containsString("Mã đề 101")))
                .andExpect(content().string(Matchers.containsString("Mã đề 102")))
                .andExpect(content().string(Matchers.containsString("Đảo đáp án")));

        // 5. Phát hành đề thi
        mockMvc.perform(post("/teacher/exams/" + examId + "/publish")
                        .with(user(teacherDetails))
                        .with(csrf()))
                .andExpect(status().is3xxRedirection());

        // 6. Sinh viên vào phòng thi -> take.html hiển thị badge Mã đề: 101
        String takeRedirect = mockMvc.perform(post("/student/exams/" + examId + "/start")
                        .with(user(studentDetails))
                        .with(csrf()))
                .andExpect(status().is3xxRedirection())
                .andReturn().getResponse().getRedirectedUrl();

        Long attemptId = Long.parseLong(takeRedirect.replaceAll(".*/attempts/(\\d+)/take", "$1"));

        mockMvc.perform(get("/student/attempts/" + attemptId + "/take").with(user(studentDetails)))
                .andExpect(status().isOk())
                .andExpect(content().string(Matchers.containsString("Mã đề: 101")));

        // 7. Nộp bài -> result.html hiển thị badge Mã đề: 101
        mockMvc.perform(post("/student/attempts/" + attemptId + "/submit")
                        .with(user(studentDetails))
                        .with(csrf()))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/student/attempts/" + attemptId + "/result"));

        mockMvc.perform(get("/student/attempts/" + attemptId + "/result").with(user(studentDetails)))
                .andExpect(status().isOk())
                .andExpect(content().string(Matchers.containsString("Mã đề: 101")));

        // 8. Giảng viên xem chi tiết bài làm -> attempt-detail.html hiển thị badge Mã đề: 101
        mockMvc.perform(get("/teacher/exams/" + examId + "/attempts/" + attemptId).with(user(teacherDetails)))
                .andExpect(status().isOk())
                .andExpect(content().string(Matchers.containsString("Mã đề: 101")));
    }
}
