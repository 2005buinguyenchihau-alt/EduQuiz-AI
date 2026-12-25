package com.exam.aiquiz;

import com.exam.aiquiz.config.CustomUserDetails;
import com.exam.aiquiz.dto.AutoSaveAnswerRequestDTO;
import com.exam.aiquiz.dto.StudentAnalyticsDTO;
import com.exam.aiquiz.entity.*;
import com.exam.aiquiz.enums.*;
import com.exam.aiquiz.repository.*;
import com.exam.aiquiz.service.StudentExamService;
import org.hamcrest.Matchers;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
@Transactional
class StudentAnalyticsTests {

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
    private StudentExamService studentExamService;

    @Autowired
    private PasswordEncoder passwordEncoder;

    private Question buildQuestion(Subject subject, Chapter chapter, User teacher,
                                   String content, DifficultyLevel diff) {
        Question q = Question.builder()
                .subject(subject)
                .chapter(chapter)
                .createdBy(teacher)
                .content(content)
                .questionType(QuestionType.SINGLE_CHOICE)
                .difficultyLevel(diff)
                .explanation("Giải thích")
                .isActive(true)
                .build();
        q.addOption(QuestionOption.builder().optionLabel(OptionLabel.A).content("Đúng").isCorrect(true).build());
        q.addOption(QuestionOption.builder().optionLabel(OptionLabel.B).content("Sai").isCorrect(false).build());
        return questionRepository.saveAndFlush(q);
    }

    @Test
    @DisplayName("Bản đồ năng lực tính đúng xu hướng điểm, tỷ lệ theo chương/độ khó và bỏ qua bài đang thi")
    void testGetStudentAnalyticsComputesTrendsAndWeakChapters() {
        Role studentRole = roleRepository.findByName(RoleName.ROLE_STUDENT).orElseThrow();
        User teacher = userRepository.findByUsername("teacher").orElseThrow();

        long ts = System.nanoTime();
        User sv = userRepository.saveAndFlush(User.builder()
                .username("ana_sv_" + ts)
                .email("ana_sv_" + ts + "@eduquiz.vn")
                .passwordHash(passwordEncoder.encode("Pass@123"))
                .fullName("SV Phân Tích")
                .role(studentRole)
                .status(UserStatus.ACTIVE)
                .build());

        User otherSv = userRepository.saveAndFlush(User.builder()
                .username("ana_other_" + ts)
                .email("ana_other_" + ts + "@eduquiz.vn")
                .passwordHash(passwordEncoder.encode("Pass@123"))
                .fullName("SV Khác")
                .role(studentRole)
                .status(UserStatus.ACTIVE)
                .build());

        Subject subj = subjectRepository.saveAndFlush(Subject.builder()
                .subjectCode("ANA101_" + ts)
                .subjectName("Hệ điều hành")
                .teacher(teacher)
                .build());
        Chapter ch1 = chapterRepository.saveAndFlush(Chapter.builder()
                .subject(subj).chapterNumber(1).chapterTitle("Tiến trình").build());
        Chapter ch2 = chapterRepository.saveAndFlush(Chapter.builder()
                .subject(subj).chapterNumber(2).chapterTitle("Bộ nhớ ảo").build());

        Question q1EasyCh1 = buildQuestion(subj, ch1, teacher, "Q1?", DifficultyLevel.EASY);
        Question q2HardCh2 = buildQuestion(subj, ch2, teacher, "Q2?", DifficultyLevel.HARD);

        LocalDateTime now = LocalDateTime.now();
        Exam exam1 = examRepository.saveAndFlush(Exam.builder()
                .title("Đề số 1")
                .subject(subj)
                .createdBy(teacher)
                .durationMinutes(30)
                .startTime(now.minusHours(3))
                .endTime(now.plusDays(1))
                .totalQuestions(2)
                .passScore(5.0)
                .status(ExamStatus.PUBLISHED)
                .build());
        examQuestionRepository.saveAndFlush(ExamQuestion.builder().exam(exam1).question(q1EasyCh1).questionOrder(1).points(5.0).build());
        examQuestionRepository.saveAndFlush(ExamQuestion.builder().exam(exam1).question(q2HardCh2).questionOrder(2).points(5.0).build());

        Exam activeExam = examRepository.saveAndFlush(Exam.builder()
                .title("Đề đang thi dở")
                .subject(subj)
                .createdBy(teacher)
                .durationMinutes(30)
                .startTime(now.minusHours(1))
                .endTime(now.plusDays(1))
                .totalQuestions(1)
                .passScore(5.0)
                .status(ExamStatus.PUBLISHED)
                .build());
        examQuestionRepository.saveAndFlush(ExamQuestion.builder().exam(activeExam).question(q2HardCh2).questionOrder(1).points(10.0).build());

        // SV làm đúng Q1 (Chương 1, EASY), sai Q2 (Chương 2, HARD) -> 5.0đ (Đạt)
        Long attId = studentExamService.startOrResumeExam(exam1.getId(), sv.getId()).getAttemptId();
        Long q1Right = q1EasyCh1.getOptions().stream().filter(QuestionOption::isCorrect).findFirst().orElseThrow().getId();
        Long q2Wrong = q2HardCh2.getOptions().stream().filter(o -> !o.isCorrect()).findFirst().orElseThrow().getId();
        studentExamService.saveAnswer(attId, new AutoSaveAnswerRequestDTO(q1EasyCh1.getId(), List.of(q1Right)), sv.getId());
        studentExamService.saveAnswer(attId, new AutoSaveAnswerRequestDTO(q2HardCh2.getId(), List.of(q2Wrong)), sv.getId());
        studentExamService.submitExam(attId, sv.getId());

        // Bài đang làm dở (IN_PROGRESS) -> không được tính vào analytics
        studentExamService.startOrResumeExam(activeExam.getId(), sv.getId());

        // Sinh viên khác nộp bài -> không được trộn vào analytics của sv
        Long otherAtt = studentExamService.startOrResumeExam(exam1.getId(), otherSv.getId()).getAttemptId();
        studentExamService.submitExam(otherAtt, otherSv.getId());

        StudentAnalyticsDTO dto = studentExamService.getStudentAnalytics(sv.getId(), subj.getId());
        assertThat(dto.getTotalCompletedAttempts()).isEqualTo(1);
        assertThat(dto.getPassedAttempts()).isEqualTo(1);
        assertThat(dto.getPassRatePercent()).isEqualTo(100.0);
        assertThat(dto.getAverageScore()).isEqualTo(5.0);
        assertThat(dto.getBestScore()).isEqualTo(5.0);
        assertThat(dto.getTotalQuestionsAttempted()).isEqualTo(2);
        assertThat(dto.getTotalCorrectAnswers()).isEqualTo(1);
        assertThat(dto.getOverallAccuracyPercent()).isEqualTo(50.0);

        // Chương yếu nhất (Chương 2 = 0%) xếp đầu tiên trước Chương 1 (100%)
        assertThat(dto.getChapterMasteries()).hasSize(2);
        assertThat(dto.getChapterMasteries().get(0).getChapterTitle()).isEqualTo("Bộ nhớ ảo");
        assertThat(dto.getChapterMasteries().get(0).getAccuracyPercent()).isEqualTo(0.0);
        assertThat(dto.getChapterMasteries().get(1).getChapterTitle()).isEqualTo("Tiến trình");
        assertThat(dto.getChapterMasteries().get(1).getAccuracyPercent()).isEqualTo(100.0);

        // Độ khó EASY=100%, MEDIUM=0/0, HARD=0%
        assertThat(dto.getDifficultyMasteries()).hasSize(3);
        assertThat(dto.getDifficultyMasteries().get(0).getAccuracyPercent()).isEqualTo(100.0);
        assertThat(dto.getDifficultyMasteries().get(2).getAccuracyPercent()).isEqualTo(0.0);
    }

    @Test
    @DisplayName("GET /student/analytics bảo vệ ROLE_STUDENT và render biểu đồ Chart.js cùng link sang Sổ tay câu sai")
    void testAnalyticsEndpointSecurityAndRendering() throws Exception {
        User student1 = userRepository.findByUsername("student1").orElseThrow();
        User teacher = userRepository.findByUsername("teacher").orElseThrow();

        mockMvc.perform(get("/student/analytics"))
                .andExpect(status().is3xxRedirection());

        mockMvc.perform(get("/student/analytics").with(user(new CustomUserDetails(teacher))))
                .andExpect(status().isForbidden());

        mockMvc.perform(get("/student/analytics").with(user(new CustomUserDetails(student1))))
                .andExpect(status().isOk())
                .andExpect(view().name("student/analytics"))
                .andExpect(model().attributeExists("analytics", "subjects"))
                .andExpect(content().string(Matchers.containsString("scoreTrendChart")))
                .andExpect(content().string(Matchers.containsString("/student/mistakes")))
                .andExpect(content().string(Matchers.containsString("id=\"aiFloatingWidget\"")));
    }
}
