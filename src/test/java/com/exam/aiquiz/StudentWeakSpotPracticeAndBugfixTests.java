package com.exam.aiquiz;

import com.exam.aiquiz.config.CustomUserDetails;
import com.exam.aiquiz.dto.AutoSaveAnswerRequestDTO;
import com.exam.aiquiz.dto.ExamStatisticsResponseDTO;
import com.exam.aiquiz.dto.SubmitExamResponseDTO;
import com.exam.aiquiz.entity.*;
import com.exam.aiquiz.enums.*;
import com.exam.aiquiz.exception.BusinessRuleException;
import com.exam.aiquiz.repository.*;
import com.exam.aiquiz.service.ExamStatisticsService;
import com.exam.aiquiz.service.StudentExamService;
import org.hamcrest.Matchers;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;

import java.nio.charset.StandardCharsets;
import java.time.LocalDateTime;
import java.util.List;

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
class StudentWeakSpotPracticeAndBugfixTests {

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
    private ExamAttemptRepository examAttemptRepository;

    @Autowired
    private StudentExamService studentExamService;

    @Autowired
    private ExamStatisticsService examStatisticsService;

    private Exam createExamWithMultiChoiceQuestion(User teacher) {
        Subject subject = subjectRepository.save(Subject.builder()
                .subjectCode("IT_FIX_" + System.nanoTime())
                .subjectName("Kiểm thử tích hợp")
                .teacher(teacher)
                .build());
        Chapter chapter = chapterRepository.save(Chapter.builder()
                .subject(subject)
                .chapterNumber(1)
                .chapterTitle("Chương 1")
                .build());

        Question q = Question.builder()
                .subject(subject)
                .chapter(chapter)
                .createdBy(teacher)
                .content("Chọn các phát biểu đúng về SQL?")
                .questionType(QuestionType.MULTIPLE_CHOICE)
                .difficultyLevel(DifficultyLevel.MEDIUM)
                .isActive(true)
                .explanation("SELECT và HAVING là từ khóa SQL chuẩn.")
                .build();
        q.addOption(new QuestionOption(OptionLabel.A, "SELECT dùng để truy vấn", true));
        q.addOption(new QuestionOption(OptionLabel.B, "HAVING lọc sau GROUP BY", true));
        q.addOption(new QuestionOption(OptionLabel.C, "DROP chỉ xóa dữ liệu, giữ bảng", false));
        Question savedQ = questionRepository.save(q);

        Exam exam = examRepository.save(Exam.builder()
                .title("Đề kiểm tra bugfix")
                .subject(subject)
                .createdBy(teacher)
                .status(ExamStatus.PUBLISHED)
                .durationMinutes(30)
                .totalQuestions(1)
                .passScore(5.0)
                .startTime(LocalDateTime.now().minusHours(1))
                .endTime(LocalDateTime.now().plusHours(2))
                .build());

        examQuestionRepository.save(new ExamQuestion(exam, savedQ, 1, 10.0));
        return exam;
    }

    @Test
    @DisplayName("Auto-save MULTIPLE_CHOICE cập nhật lại lựa chọn trên H2 không bị đụng unique uk_attempt_question_option")
    void testMultipleChoiceAutoSaveOverwriteDoesNotViolateUniqueConstraint() {
        User teacher = userRepository.findByUsername("teacher").orElseThrow();
        User student = userRepository.findByUsername("student1").orElseThrow();
        Exam exam = createExamWithMultiChoiceQuestion(teacher);
        ExamQuestion eq = examQuestionRepository.findByExam_IdOrderByQuestionOrderAsc(exam.getId()).get(0);
        Question q = eq.getQuestion();
        Long optA = q.getOptions().get(0).getId();
        Long optB = q.getOptions().get(1).getId();

        Long attemptId = studentExamService.startOrResumeExam(exam.getId(), student.getId()).getAttemptId();

        // Lưu lần 1: [optA]
        studentExamService.saveAnswer(attemptId, AutoSaveAnswerRequestDTO.builder()
                .questionId(q.getId())
                .selectedOptionIds(List.of(optA))
                .build(), student.getId());

        // Lưu lần 2 (chứa lại optA + thêm optB): phải DELETE trước INSERT không lỗi constraint
        studentExamService.saveAnswer(attemptId, AutoSaveAnswerRequestDTO.builder()
                .questionId(q.getId())
                .selectedOptionIds(List.of(optA, optB))
                .build(), student.getId());

        SubmitExamResponseDTO submitted = studentExamService.submitExam(attemptId, student.getId());
        assertThat(submitted.getTotalScore()).isEqualTo(10.0);
        assertThat(submitted.getCorrectCount()).isEqualTo(1);
    }

    @Test
    @DisplayName("submitExam sau khi đã quá giờ thi tự động chốt TIMEOUT với thời điểm deadline")
    void testSubmitExamPastDeadlineMarksTimeout() {
        User teacher = userRepository.findByUsername("teacher").orElseThrow();
        User student = userRepository.findByUsername("student1").orElseThrow();
        Exam exam = createExamWithMultiChoiceQuestion(teacher);

        LocalDateTime startedAt = LocalDateTime.now().minusMinutes(45);
        ExamAttempt attempt = examAttemptRepository.save(ExamAttempt.builder()
                .exam(exam)
                .student(student)
                .startedAt(startedAt)
                .status(AttemptStatus.IN_PROGRESS)
                .build());

        studentExamService.submitExam(attempt.getId(), student.getId());

        ExamAttempt updated = examAttemptRepository.findById(attempt.getId()).orElseThrow();
        assertThat(updated.getStatus()).isEqualTo(AttemptStatus.TIMEOUT);
        assertThat(updated.getSubmittedAt()).isEqualTo(startedAt.plusMinutes(exam.getDurationMinutes()));
    }

    @Test
    @DisplayName("ExamStatisticsService.getExamStatistics không crash khi có lượt IN_PROGRESS quá giờ")
    void testExamStatisticsHandlesExpiredInProgressAttemptWithoutCrashing() {
        User teacher = userRepository.findByUsername("teacher").orElseThrow();
        User student = userRepository.findByUsername("student1").orElseThrow();
        Exam exam = createExamWithMultiChoiceQuestion(teacher);

        ExamAttempt expired = examAttemptRepository.save(ExamAttempt.builder()
                .exam(exam)
                .student(student)
                .startedAt(LocalDateTime.now().minusMinutes(40))
                .status(AttemptStatus.IN_PROGRESS)
                .build());

        ExamStatisticsResponseDTO stats = examStatisticsService.getExamStatistics(
                exam.getId(), teacher.getId(), false, null);

        assertThat(stats.getTotalAttempts()).isEqualTo(1);
        ExamAttempt refreshed = examAttemptRepository.findById(expired.getId()).orElseThrow();
        assertThat(refreshed.getStatus()).isEqualTo(AttemptStatus.TIMEOUT);
    }

    @Test
    @DisplayName("Admin truy cập được /teacher/exams/{id}/results và xuất CSV an toàn trước công thức Excel")
    void testAdminCanAccessExamResultsAndCsvNeutralizesFormulas() throws Exception {
        User admin = userRepository.findByUsername("admin").orElseThrow();
        User teacher = userRepository.findByUsername("teacher").orElseThrow();
        Role studentRole = roleRepository.findByName(RoleName.ROLE_STUDENT).orElseThrow();
        User formulaStudent = userRepository.save(User.builder()
                .username("sv_formula_" + System.nanoTime())
                .passwordHash("hash")
                .fullName("=CMD('calc')")
                .email("formula_" + System.nanoTime() + "@eduquiz.vn")
                .role(studentRole)
                .status(UserStatus.ACTIVE)
                .build());

        Exam exam = createExamWithMultiChoiceQuestion(teacher);
        examAttemptRepository.save(ExamAttempt.builder()
                .exam(exam)
                .student(formulaStudent)
                .startedAt(LocalDateTime.now().minusMinutes(10))
                .submittedAt(LocalDateTime.now().minusMinutes(2))
                .totalScore(0.0)
                .correctCount(0)
                .status(AttemptStatus.SUBMITTED)
                .build());

        CustomUserDetails adminDetails = new CustomUserDetails(admin);
        mockMvc.perform(get("/teacher/exams/" + exam.getId() + "/results").with(user(adminDetails)))
                .andExpect(status().isOk())
                .andExpect(view().name("teacher/exams/results"));

        byte[] csvBytes = mockMvc.perform(get("/teacher/exams/" + exam.getId() + "/results/export").with(user(adminDetails)))
                .andExpect(status().isOk())
                .andReturn()
                .getResponse()
                .getContentAsByteArray();

        String csvText = new String(csvBytes, 3, csvBytes.length - 3, StandardCharsets.UTF_8);
        assertThat(csvText).contains("'=CMD('calc')");

        User student = userRepository.findByUsername("student1").orElseThrow();
        mockMvc.perform(get("/teacher/exams/" + exam.getId() + "/results").with(user(new CustomUserDetails(student))))
                .andExpect(status().isForbidden());
    }

    @Test
    @DisplayName("Trang kết quả hiển thị nút Ôn tập AI và endpoint /ai-practice bảo vệ đúng quyền & trạng thái")
    void testWeakSpotPracticeEndpointSecurityAndResultUi() throws Exception {
        User teacher = userRepository.findByUsername("teacher").orElseThrow();
        User student1 = userRepository.findByUsername("student1").orElseThrow();
        User student2 = userRepository.findByUsername("student2").orElseThrow();
        Exam exam = createExamWithMultiChoiceQuestion(teacher);

        ExamAttempt inProgress = examAttemptRepository.save(ExamAttempt.builder()
                .exam(exam)
                .student(student1)
                .startedAt(LocalDateTime.now().minusMinutes(2))
                .status(AttemptStatus.IN_PROGRESS)
                .build());

        CustomUserDetails s1Details = new CustomUserDetails(student1);
        CustomUserDetails s2Details = new CustomUserDetails(student2);

        // Chưa nộp bài không được gọi ai-practice (chống gian lận)
        mockMvc.perform(post("/api/student/attempts/" + inProgress.getId() + "/ai-practice")
                        .with(user(s1Details))
                        .with(csrf()))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.success").value(false));

        // Sinh viên khác gọi -> 403 Forbidden (chống IDOR)
        mockMvc.perform(post("/api/student/attempts/" + inProgress.getId() + "/ai-practice")
                        .with(user(s2Details))
                        .with(csrf()))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.success").value(false));

        // Giảng viên gọi endpoint sinh viên -> 403 Forbidden
        mockMvc.perform(post("/api/student/attempts/" + inProgress.getId() + "/ai-practice")
                        .with(user(new CustomUserDetails(teacher)))
                        .with(csrf()))
                .andExpect(status().isForbidden());

        // Chốt nộp bài -> trang kết quả render callout & modal Ôn tập AI
        studentExamService.submitExam(inProgress.getId(), student1.getId());
        mockMvc.perform(get("/student/attempts/" + inProgress.getId() + "/result").with(user(s1Details)))
                .andExpect(status().isOk())
                .andExpect(content().string(Matchers.containsString("id=\"openWeakSpotPracticeBtn\"")))
                .andExpect(content().string(Matchers.containsString("id=\"aiPracticeModal\"")));
    }
}
