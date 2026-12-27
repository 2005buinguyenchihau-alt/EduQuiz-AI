package com.exam.aiquiz;

import com.exam.aiquiz.config.CustomUserDetails;
import com.exam.aiquiz.dto.*;
import com.exam.aiquiz.entity.*;
import com.exam.aiquiz.enums.*;
import com.exam.aiquiz.exception.BusinessRuleException;
import com.exam.aiquiz.repository.*;
import com.exam.aiquiz.service.StudentExamService;
import com.exam.aiquiz.service.StudentPracticeService;
import org.hamcrest.Matchers;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;

import java.lang.reflect.Field;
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
class StudentPracticeTests {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private RoleRepository roleRepository;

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
    private PracticeSessionRepository practiceSessionRepository;

    @Autowired
    private PracticeSessionAnswerRepository practiceSessionAnswerRepository;

    @Autowired
    private StudentPracticeService studentPracticeService;

    @Autowired
    private StudentExamService studentExamService;

    @Autowired
    private PasswordEncoder passwordEncoder;

    private User createFreshStudent(String prefix) {
        Role studentRole = roleRepository.findByName(RoleName.ROLE_STUDENT).orElseThrow();
        long ts = System.nanoTime();
        return userRepository.saveAndFlush(User.builder()
                .username(prefix + "_" + ts)
                .email(prefix + "_" + ts + "@eduquiz.vn")
                .passwordHash(passwordEncoder.encode("Pass@123"))
                .fullName("SV Luyện Tập " + ts)
                .role(studentRole)
                .status(UserStatus.ACTIVE)
                .build());
    }

    private Subject createSubject(User teacher, String codePrefix) {
        return subjectRepository.saveAndFlush(Subject.builder()
                .subjectCode(codePrefix + "_" + System.nanoTime())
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

    private Question createQuestion(Subject subject, Chapter chapter, User teacher,
                                    String content, QuestionType type, DifficultyLevel diff,
                                    boolean active, String explanation, List<Boolean> correctnessFlags) {
        Question q = Question.builder()
                .subject(subject)
                .chapter(chapter)
                .createdBy(teacher)
                .content(content)
                .questionType(type)
                .difficultyLevel(diff)
                .isActive(active)
                .explanation(explanation)
                .build();
        OptionLabel[] labels = OptionLabel.values();
        for (int i = 0; i < correctnessFlags.size(); i++) {
            q.addOption(QuestionOption.builder()
                    .optionLabel(labels[i])
                    .content("Phương án " + labels[i] + " của " + content)
                    .isCorrect(correctnessFlags.get(i))
                    .build());
        }
        return questionRepository.saveAndFlush(q);
    }

    private Exam createExam(User teacher, Subject subject, ExamStatus status) {
        LocalDateTime now = LocalDateTime.now();
        return examRepository.saveAndFlush(Exam.builder()
                .title("Kỳ thi " + status.name() + " " + System.nanoTime())
                .subject(subject)
                .createdBy(teacher)
                .durationMinutes(30)
                .startTime(now.minusHours(1))
                .endTime(now.plusDays(1))
                .totalQuestions(1)
                .passScore(5.0)
                .status(status)
                .build());
    }

    @Test
    @DisplayName("Loại trừ nghiêm ngặt câu hỏi thuộc đề PUBLISHED (cả ExamQuestion và ExamVariantQuestion) và câu inactive; cho phép câu DRAFT/CLOSED")
    void testExcludesPublishedExamQuestionsAndInactiveQuestions() {
        User teacher = userRepository.findByUsername("teacher").orElseThrow();
        User student = createFreshStudent("practice_excl");

        Subject practiceSubj = createSubject(teacher, "PRAC_MIX");
        Chapter ch1 = createChapter(practiceSubj, 1, "Chương 1");
        Chapter ch2 = createChapter(practiceSubj, 2, "Chương 2");

        Question qPublished = createQuestion(practiceSubj, ch1, teacher, "Câu đang thi PUBLISHED",
                QuestionType.SINGLE_CHOICE, DifficultyLevel.MEDIUM, true, "Exp", List.of(true, false, false, false));
        Question qVariantPublished = createQuestion(practiceSubj, ch1, teacher, "Câu trong mã đề ExamVariant PUBLISHED",
                QuestionType.SINGLE_CHOICE, DifficultyLevel.MEDIUM, true, "Exp", List.of(true, false, false, false));
        Question qDraft = createQuestion(practiceSubj, ch1, teacher, "Câu trong đề DRAFT",
                QuestionType.SINGLE_CHOICE, DifficultyLevel.MEDIUM, true, "Exp", List.of(true, false, false, false));
        Question qVariantDraft = createQuestion(practiceSubj, ch2, teacher, "Câu trong mã đề ExamVariant DRAFT",
                QuestionType.SINGLE_CHOICE, DifficultyLevel.EASY, true, "Exp", List.of(true, false, false, false));
        Question qClosed = createQuestion(practiceSubj, ch2, teacher, "Câu trong đề CLOSED",
                QuestionType.SINGLE_CHOICE, DifficultyLevel.EASY, true, "Exp", List.of(true, false, false, false));
        Question qInactive = createQuestion(practiceSubj, ch2, teacher, "Câu đã vô hiệu hóa",
                QuestionType.SINGLE_CHOICE, DifficultyLevel.EASY, false, "Exp", List.of(true, false, false, false));
        Question qFree = createQuestion(practiceSubj, ch2, teacher, "Câu tự do hoàn toàn",
                QuestionType.SINGLE_CHOICE, DifficultyLevel.HARD, true, "Exp", List.of(true, false, false, false));

        Exam publishedExam = createExam(teacher, practiceSubj, ExamStatus.PUBLISHED);
        examQuestionRepository.saveAndFlush(new ExamQuestion(publishedExam, qPublished, 1, 10.0));

        Exam publishedVariantExam = createExam(teacher, practiceSubj, ExamStatus.PUBLISHED);
        ExamVariant publishedVariant = examVariantRepository.saveAndFlush(ExamVariant.builder()
                .exam(publishedVariantExam)
                .variantCode("101")
                .build());
        examVariantQuestionRepository.saveAndFlush(new ExamVariantQuestion(publishedVariant, qVariantPublished, 1, 10.0));

        Exam draftExam = createExam(teacher, practiceSubj, ExamStatus.DRAFT);
        examQuestionRepository.saveAndFlush(new ExamQuestion(draftExam, qDraft, 1, 10.0));
        ExamVariant draftVariant = examVariantRepository.saveAndFlush(ExamVariant.builder()
                .exam(draftExam)
                .variantCode("101")
                .build());
        examVariantQuestionRepository.saveAndFlush(new ExamVariantQuestion(draftVariant, qVariantDraft, 1, 10.0));

        Exam closedExam = createExam(teacher, practiceSubj, ExamStatus.CLOSED);
        examQuestionRepository.saveAndFlush(new ExamQuestion(closedExam, qClosed, 1, 10.0));

        // Môn học mà toàn bộ câu hỏi đều nằm trong mã đề PUBLISHED -> không được xuất hiện trong danh sách luyện tập
        Subject lockedSubj = createSubject(teacher, "PRAC_LOCKED");
        Chapter lockedCh = createChapter(lockedSubj, 1, "Chương khóa");
        Question qOnlyInPublishedVariant = createQuestion(lockedSubj, lockedCh, teacher, "Câu môn bị khóa qua Variant",
                QuestionType.SINGLE_CHOICE, DifficultyLevel.EASY, true, "Exp", List.of(true, false));
        Exam lockedPublishedExam = createExam(teacher, lockedSubj, ExamStatus.PUBLISHED);
        ExamVariant lockedVariant = examVariantRepository.saveAndFlush(ExamVariant.builder()
                .exam(lockedPublishedExam)
                .variantCode("101")
                .build());
        examVariantQuestionRepository.saveAndFlush(new ExamVariantQuestion(lockedVariant, qOnlyInPublishedVariant, 1, 10.0));

        List<PracticeSubjectOptionDTO> availableSubjects = studentPracticeService.getAvailableSubjectsForPractice();
        assertThat(availableSubjects).extracting(PracticeSubjectOptionDTO::getSubjectId)
                .contains(practiceSubj.getId())
                .doesNotContain(lockedSubj.getId());

        PracticeSubjectOptionDTO practiceSubjOpt = availableSubjects.stream()
                .filter(s -> s.getSubjectId().equals(practiceSubj.getId()))
                .findFirst()
                .orElseThrow();
        assertThat(practiceSubjOpt.getAvailableQuestionCount()).isEqualTo(4L); // qDraft, qVariantDraft, qClosed, qFree

        List<PracticeChapterOptionDTO> chapters =
                studentPracticeService.getAvailableChaptersForSubject(practiceSubj.getId(), null);
        assertThat(chapters).hasSize(2);
        assertThat(chapters.get(0).getChapterId()).isEqualTo(ch1.getId());
        assertThat(chapters.get(0).getAvailableQuestionCount()).isEqualTo(1L); // chỉ qDraft
        assertThat(chapters.get(1).getChapterId()).isEqualTo(ch2.getId());
        assertThat(chapters.get(1).getAvailableQuestionCount()).isEqualTo(3L); // qVariantDraft + qClosed + qFree

        // Yêu cầu vượt quá số câu khả dụng -> báo lỗi rõ số lượng khả dụng
        assertThatThrownBy(() -> studentPracticeService.createPracticeSession(student.getId(),
                PracticeConfigRequestDTO.builder()
                        .subjectId(practiceSubj.getId())
                        .questionCount(5)
                        .build()))
                .isInstanceOf(BusinessRuleException.class)
                .hasMessageContaining("4");

        // Môn bị khóa 100% -> báo lỗi rõ
        assertThatThrownBy(() -> studentPracticeService.createPracticeSession(student.getId(),
                PracticeConfigRequestDTO.builder()
                        .subjectId(lockedSubj.getId())
                        .questionCount(1)
                        .build()))
                .isInstanceOf(BusinessRuleException.class);

        // Bốc tối đa 4 câu khả dụng -> không bao giờ chứa qPublished, qVariantPublished hay qInactive
        PracticeSessionTakeDTO takeDTO = studentPracticeService.createPracticeSession(student.getId(),
                PracticeConfigRequestDTO.builder()
                        .subjectId(practiceSubj.getId())
                        .questionCount(4)
                        .build());

        assertThat(takeDTO.getQuestions()).hasSize(4);
        assertThat(takeDTO.getQuestions())
                .extracting(PracticeQuestionTakeDTO::getQuestionId)
                .containsExactlyInAnyOrder(qDraft.getId(), qVariantDraft.getId(), qClosed.getId(), qFree.getId())
                .doesNotContain(qPublished.getId(), qVariantPublished.getId(), qInactive.getId());
    }

    @Test
    @DisplayName("Chặn toàn bộ tự luyện tập khi sinh viên đang có bài thi thật IN_PROGRESS và mở khóa sau khi nộp")
    void testBlocksPracticeDuringActiveInProgressExam() throws Exception {
        User teacher = userRepository.findByUsername("teacher").orElseThrow();
        User student = createFreshStudent("practice_block");
        CustomUserDetails studentDetails = new CustomUserDetails(student);

        Subject practiceSubj = createSubject(teacher, "PRAC_FREE");
        Chapter practiceCh = createChapter(practiceSubj, 1, "Chương ôn tập");
        createQuestion(practiceSubj, practiceCh, teacher, "Câu luyện tập 1",
                QuestionType.SINGLE_CHOICE, DifficultyLevel.EASY, true, "Exp", List.of(true, false, false, false));

        // Tạo trước 1 phiên luyện tập trước khi vào thi để kiểm thử chặn truy cập /take, /submit, /result khi đang thi
        PracticeSessionTakeDTO existingPractice = studentPracticeService.createPracticeSession(student.getId(),
                PracticeConfigRequestDTO.builder()
                        .subjectId(practiceSubj.getId())
                        .questionCount(1)
                        .build());

        // Tạo 1 kỳ thi thật ở môn khác và cho sinh viên bắt đầu làm bài (IN_PROGRESS)
        Subject examSubj = createSubject(teacher, "REAL_EXAM");
        Chapter examCh = createChapter(examSubj, 1, "Chương thi");
        Question examQ = createQuestion(examSubj, examCh, teacher, "Câu thi thật",
                QuestionType.SINGLE_CHOICE, DifficultyLevel.MEDIUM, true, "Exp", List.of(true, false));
        Exam liveExam = createExam(teacher, examSubj, ExamStatus.PUBLISHED);
        examQuestionRepository.saveAndFlush(new ExamQuestion(liveExam, examQ, 1, 10.0));

        Long attemptId = studentExamService.startOrResumeExam(liveExam.getId(), student.getId()).getAttemptId();
        assertThat(studentExamService.hasActiveInProgressAttempt(student.getId())).isTrue();

        // Service layer phải chặn
        assertThatThrownBy(() -> studentPracticeService.createPracticeSession(student.getId(),
                PracticeConfigRequestDTO.builder().subjectId(practiceSubj.getId()).questionCount(1).build()))
                .isInstanceOf(BusinessRuleException.class);
        assertThatThrownBy(() -> studentPracticeService.getPracticeTakeDetail(existingPractice.getSessionId(), student.getId()))
                .isInstanceOf(BusinessRuleException.class);
        assertThatThrownBy(() -> studentPracticeService.submitPracticeSession(existingPractice.getSessionId(), student.getId(), Map.of()))
                .isInstanceOf(BusinessRuleException.class);
        assertThatThrownBy(() -> studentPracticeService.getPracticeResult(existingPractice.getSessionId(), student.getId()))
                .isInstanceOf(BusinessRuleException.class);
        assertThatThrownBy(() -> studentPracticeService.getPracticeHistory(student.getId()))
                .isInstanceOf(BusinessRuleException.class);

        // Controller endpoints phải chặn toàn bộ /student/practice/**
        mockMvc.perform(get("/student/practice").with(user(studentDetails)))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/student/exams"))
                .andExpect(flash().attributeExists("errorMessage"));

        mockMvc.perform(get("/student/practice/api/chapters")
                        .param("subjectId", String.valueOf(practiceSubj.getId()))
                        .with(user(studentDetails)))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.success").value(false));

        mockMvc.perform(post("/student/practice/start")
                        .param("subjectId", String.valueOf(practiceSubj.getId()))
                        .param("questionCount", "1")
                        .with(user(studentDetails))
                        .with(csrf()))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/student/exams"));

        mockMvc.perform(get("/student/practice/" + existingPractice.getSessionId() + "/take").with(user(studentDetails)))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/student/exams"));

        mockMvc.perform(post("/student/practice/" + existingPractice.getSessionId() + "/submit")
                        .with(user(studentDetails))
                        .with(csrf()))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/student/exams"));

        mockMvc.perform(get("/student/practice/" + existingPractice.getSessionId() + "/result").with(user(studentDetails)))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/student/exams"));

        // Sau khi nộp bài thi thật -> mở khóa lại tự luyện tập bình thường
        studentExamService.submitExam(attemptId, student.getId());
        assertThat(studentExamService.hasActiveInProgressAttempt(student.getId())).isFalse();

        mockMvc.perform(get("/student/practice").with(user(studentDetails)))
                .andExpect(status().isOk())
                .andExpect(view().name("student/practice/index"));
    }

    @Test
    @DisplayName("Chống IDOR giữa các sinh viên và phân quyền RBAC trên /student/practice/**")
    void testIdorAndRbacProtection() throws Exception {
        User teacher = userRepository.findByUsername("teacher").orElseThrow();
        User studentA = createFreshStudent("prac_sva");
        User studentB = createFreshStudent("prac_svb");
        CustomUserDetails detailsA = new CustomUserDetails(studentA);
        CustomUserDetails detailsB = new CustomUserDetails(studentB);
        CustomUserDetails teacherDetails = new CustomUserDetails(teacher);

        Subject subj = createSubject(teacher, "PRAC_IDOR");
        Chapter ch = createChapter(subj, 1, "Chương 1");
        createQuestion(subj, ch, teacher, "Câu IDOR", QuestionType.SINGLE_CHOICE, DifficultyLevel.EASY,
                true, "Giải thích", List.of(true, false));

        PracticeSessionTakeDTO sessionA = studentPracticeService.createPracticeSession(studentA.getId(),
                PracticeConfigRequestDTO.builder().subjectId(subj.getId()).questionCount(1).build());

        // Anonymous & Teacher bị chặn
        mockMvc.perform(get("/student/practice"))
                .andExpect(status().is3xxRedirection());
        mockMvc.perform(get("/student/practice").with(user(teacherDetails)))
                .andExpect(status().isForbidden());

        // Student B không được xem/nộp/xem kết quả phiên của Student A
        assertThatThrownBy(() -> studentPracticeService.getPracticeTakeDetail(sessionA.getSessionId(), studentB.getId()))
                .isInstanceOf(AccessDeniedException.class);
        assertThatThrownBy(() -> studentPracticeService.submitPracticeSession(sessionA.getSessionId(), studentB.getId(), Map.of()))
                .isInstanceOf(AccessDeniedException.class);
        assertThatThrownBy(() -> studentPracticeService.getPracticeResult(sessionA.getSessionId(), studentB.getId()))
                .isInstanceOf(AccessDeniedException.class);

        mockMvc.perform(get("/student/practice/" + sessionA.getSessionId() + "/take").with(user(detailsB)))
                .andExpect(status().isForbidden());
        mockMvc.perform(post("/student/practice/" + sessionA.getSessionId() + "/submit").with(user(detailsB)).with(csrf()))
                .andExpect(status().isForbidden());
        mockMvc.perform(get("/student/practice/" + sessionA.getSessionId() + "/result").with(user(detailsB)))
                .andExpect(status().isForbidden());

        // Chính chủ xem trang take OK
        mockMvc.perform(get("/student/practice/" + sessionA.getSessionId() + "/take").with(user(detailsA)))
                .andExpect(status().isOk())
                .andExpect(view().name("student/practice/take"));
    }

    @Test
    @DisplayName("Không lộ isCorrect/explanation ở trang take; xáo trộn đáp án deterministic (trừ TRUE_FALSE); chặn xem kết quả trước khi nộp")
    void testNoAnswerLeakAndDeterministicOptionShuffle() throws Exception {
        User teacher = userRepository.findByUsername("teacher").orElseThrow();
        User student = createFreshStudent("prac_leak");
        CustomUserDetails details = new CustomUserDetails(student);

        // Kiểm tra cấu trúc DTO tuyệt đối không có field lộ đáp án
        assertThat(Arrays.stream(PracticeOptionTakeDTO.class.getDeclaredFields()).map(Field::getName))
                .doesNotContain("isCorrect", "correct", "isCorrectOption");
        assertThat(Arrays.stream(PracticeQuestionTakeDTO.class.getDeclaredFields()).map(Field::getName))
                .doesNotContain("explanation", "isCorrect", "correctOptionId");

        Subject subj = createSubject(teacher, "PRAC_LEAK");
        Chapter ch = createChapter(subj, 1, "Chương bảo mật");
        String secretExplanation = "BI_MAT_GIAI_THICH_CHI_HIEN_SAU_KHI_NOP_98765";

        Question qSingle = createQuestion(subj, ch, teacher, "Câu đơn xáo đáp án", QuestionType.SINGLE_CHOICE,
                DifficultyLevel.MEDIUM, true, secretExplanation, List.of(false, true, false, false));
        Question qTf = createQuestion(subj, ch, teacher, "Câu Đúng Sai không xáo", QuestionType.TRUE_FALSE,
                DifficultyLevel.EASY, true, secretExplanation, List.of(true, false));

        PracticeSessionTakeDTO takeFirst = studentPracticeService.createPracticeSession(student.getId(),
                PracticeConfigRequestDTO.builder().subjectId(subj.getId()).questionCount(2).build());
        PracticeSessionTakeDTO takeReloaded = studentPracticeService.getPracticeTakeDetail(takeFirst.getSessionId(), student.getId());

        // Kiểm tra deterministic shuffle khi tải lại trang take
        PracticeQuestionTakeDTO single1 = takeFirst.getQuestions().stream()
                .filter(q -> q.getQuestionId().equals(qSingle.getId())).findFirst().orElseThrow();
        PracticeQuestionTakeDTO single2 = takeReloaded.getQuestions().stream()
                .filter(q -> q.getQuestionId().equals(qSingle.getId())).findFirst().orElseThrow();
        assertThat(single1.getOptions()).extracting(PracticeOptionTakeDTO::getOptionId)
                .containsExactlyElementsOf(single2.getOptions().stream().map(PracticeOptionTakeDTO::getOptionId).toList());
        assertThat(single1.getOptions()).extracting(PracticeOptionTakeDTO::getOptionLabel)
                .containsExactly(OptionLabel.A, OptionLabel.B, OptionLabel.C, OptionLabel.D);

        // TRUE_FALSE giữ nguyên thứ tự gốc
        PracticeQuestionTakeDTO tfTake = takeReloaded.getQuestions().stream()
                .filter(q -> q.getQuestionId().equals(qTf.getId())).findFirst().orElseThrow();
        assertThat(tfTake.getOptions()).extracting(PracticeOptionTakeDTO::getOptionId)
                .containsExactly(qTf.getOptions().get(0).getId(), qTf.getOptions().get(1).getId());
        assertThat(tfTake.getOptions()).extracting(PracticeOptionTakeDTO::getOptionLabel)
                .containsExactly(OptionLabel.A, OptionLabel.B);

        // Trang take HTML tuyệt đối không chứa secretExplanation hay badge đáp án đúng
        mockMvc.perform(get("/student/practice/" + takeFirst.getSessionId() + "/take").with(user(details)))
                .andExpect(status().isOk())
                .andExpect(content().string(Matchers.not(Matchers.containsString(secretExplanation))))
                .andExpect(content().string(Matchers.not(Matchers.containsString("Đáp án đúng"))))
                .andExpect(content().string(Matchers.not(Matchers.containsString("isCorrect"))));

        // Trước khi nộp bài, không được xem trang result
        assertThatThrownBy(() -> studentPracticeService.getPracticeResult(takeFirst.getSessionId(), student.getId()))
                .isInstanceOf(BusinessRuleException.class);
        mockMvc.perform(get("/student/practice/" + takeFirst.getSessionId() + "/result").with(user(details)))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/student/practice/" + takeFirst.getSessionId() + "/take"));
    }

    @Test
    @DisplayName("Chấm điểm chính xác SINGLE_CHOICE, TRUE_FALSE, MULTIPLE_CHOICE; lưu practice_session_answers; không ghi vào exam_attempts")
    void testAccurateGradingAcrossAllQuestionTypesAndNoExamAttemptPollution() throws Exception {
        User teacher = userRepository.findByUsername("teacher").orElseThrow();
        User student = createFreshStudent("prac_grade");
        CustomUserDetails details = new CustomUserDetails(student);

        Subject subj = createSubject(teacher, "PRAC_GRADE");
        Chapter ch = createChapter(subj, 1, "Chương chấm điểm");

        Question qSingle = createQuestion(subj, ch, teacher, "Câu 1 đáp án", QuestionType.SINGLE_CHOICE,
                DifficultyLevel.EASY, true, "Giải thích Single", List.of(false, true, false, false));
        Question qTf = createQuestion(subj, ch, teacher, "Câu Đúng/Sai", QuestionType.TRUE_FALSE,
                DifficultyLevel.EASY, true, "Giải thích TF", List.of(true, false));
        Question qMultiCorrect = createQuestion(subj, ch, teacher, "Câu nhiều đáp án chọn đủ", QuestionType.MULTIPLE_CHOICE,
                DifficultyLevel.HARD, true, "Giải thích Multi 1", List.of(true, false, true, false));
        Question qMultiPartial = createQuestion(subj, ch, teacher, "Câu nhiều đáp án chọn thiếu", QuestionType.MULTIPLE_CHOICE,
                DifficultyLevel.HARD, true, "Giải thích Multi 2", List.of(true, true, false, false));

        PracticeSessionTakeDTO takeDTO = studentPracticeService.createPracticeSession(student.getId(),
                PracticeConfigRequestDTO.builder()
                        .subjectId(subj.getId())
                        .questionCount(4)
                        .build());

        Long singleCorrectOptId = qSingle.getOptions().get(1).getId();
        Long tfCorrectOptId = qTf.getOptions().get(0).getId();
        Long multi1OptA = qMultiCorrect.getOptions().get(0).getId();
        Long multi1OptC = qMultiCorrect.getOptions().get(2).getId();
        Long multi2OnlyOneOpt = qMultiPartial.getOptions().get(0).getId(); // Thiếu đáp án B -> sai

        // Nộp bài qua MockMvc form POST
        mockMvc.perform(post("/student/practice/" + takeDTO.getSessionId() + "/submit")
                        .param("answersByQuestion[" + qSingle.getId() + "]", String.valueOf(singleCorrectOptId))
                        .param("answersByQuestion[" + qTf.getId() + "]", String.valueOf(tfCorrectOptId))
                        .param("answersByQuestion[" + qMultiCorrect.getId() + "]", String.valueOf(multi1OptA), String.valueOf(multi1OptC))
                        .param("answersByQuestion[" + qMultiPartial.getId() + "]", String.valueOf(multi2OnlyOneOpt))
                        .with(user(details))
                        .with(csrf()))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/student/practice/" + takeDTO.getSessionId() + "/result"));

        // Kiểm tra kết quả lưu DB & chấm điểm: đúng 3/4 câu = 7.5 điểm
        PracticeSession savedSession = practiceSessionRepository.findById(takeDTO.getSessionId()).orElseThrow();
        assertThat(savedSession.getStatus()).isEqualTo(PracticeStatus.COMPLETED);
        assertThat(savedSession.getCorrectCount()).isEqualTo(3);
        assertThat(savedSession.getScore()).isEqualTo(7.5);
        assertThat(practiceSessionAnswerRepository.findBySession_Id(savedSession.getId())).hasSize(5);

        // Tuyệt đối không ghi vào exam_attempts
        assertThat(examAttemptRepository.findByStudent_IdOrderByStartedAtDesc(student.getId())).isEmpty();

        // Không được nộp lại lần 2 và không được mở lại trang take sau khi COMPLETED
        assertThatThrownBy(() -> studentPracticeService.submitPracticeSession(savedSession.getId(), student.getId(), Map.of()))
                .isInstanceOf(BusinessRuleException.class);
        assertThatThrownBy(() -> studentPracticeService.getPracticeTakeDetail(savedSession.getId(), student.getId()))
                .isInstanceOf(BusinessRuleException.class);

        // Trang kết quả hiển thị giải thích và số câu đúng; dashboard & sidebar có link /student/practice
        mockMvc.perform(get("/student/practice/" + savedSession.getId() + "/result").with(user(details)))
                .andExpect(status().isOk())
                .andExpect(view().name("student/practice/result"))
                .andExpect(content().string(Matchers.containsString("Giải thích Single")))
                .andExpect(content().string(Matchers.containsString("Giải thích Multi 1")));

        mockMvc.perform(get("/student/dashboard").with(user(details)))
                .andExpect(status().isOk())
                .andExpect(content().string(Matchers.containsString("/student/practice")))
                .andExpect(content().string(Matchers.containsString("Tự luyện tập")));
    }

    @Test
    @DisplayName("API /student/practice/api/chapters lọc đúng theo độ khó và POST /student/practice/start tạo phiên thành công")
    void testChaptersApiAndStartPracticeFlow() throws Exception {
        User teacher = userRepository.findByUsername("teacher").orElseThrow();
        User student = createFreshStudent("prac_flow");
        CustomUserDetails details = new CustomUserDetails(student);

        Subject subj = createSubject(teacher, "PRAC_FLOW");
        Chapter ch1 = createChapter(subj, 1, "Chương Dễ");
        Chapter ch2 = createChapter(subj, 2, "Chương Khó");

        createQuestion(subj, ch1, teacher, "Câu dễ 1", QuestionType.SINGLE_CHOICE,
                DifficultyLevel.EASY, true, "Exp", List.of(true, false));
        createQuestion(subj, ch2, teacher, "Câu khó 1", QuestionType.SINGLE_CHOICE,
                DifficultyLevel.HARD, true, "Exp", List.of(true, false));

        // API lấy tất cả chương
        mockMvc.perform(get("/student/practice/api/chapters")
                        .param("subjectId", String.valueOf(subj.getId()))
                        .with(user(details)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", Matchers.hasSize(2)))
                .andExpect(jsonPath("$[0].chapterId").value(ch1.getId()))
                .andExpect(jsonPath("$[0].availableQuestionCount").value(1));

        // API lọc theo độ khó HARD chỉ còn ch2
        mockMvc.perform(get("/student/practice/api/chapters")
                        .param("subjectId", String.valueOf(subj.getId()))
                        .param("difficulty", "HARD")
                        .with(user(details)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", Matchers.hasSize(1)))
                .andExpect(jsonPath("$[0].chapterId").value(ch2.getId()));

        // POST /student/practice/start tạo phiên và redirect tới /take
        String redirectUrl = mockMvc.perform(post("/student/practice/start")
                        .param("subjectId", String.valueOf(subj.getId()))
                        .param("chapterIds", String.valueOf(ch2.getId()))
                        .param("difficulty", "HARD")
                        .param("questionCount", "1")
                        .param("title", "Ôn chương Khó")
                        .with(user(details))
                        .with(csrf()))
                .andExpect(status().is3xxRedirection())
                .andReturn()
                .getResponse()
                .getRedirectedUrl();

        assertThat(redirectUrl).matches("/student/practice/\\d+/take");

        mockMvc.perform(get(redirectUrl).with(user(details)))
                .andExpect(status().isOk())
                .andExpect(view().name("student/practice/take"))
                .andExpect(content().string(Matchers.containsString("Câu khó 1")))
                .andExpect(content().string(Matchers.containsString("Ôn chương Khó")));
    }
}
