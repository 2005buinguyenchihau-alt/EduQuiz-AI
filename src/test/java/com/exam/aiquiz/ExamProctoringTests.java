package com.exam.aiquiz;

import com.exam.aiquiz.config.CustomUserDetails;
import com.exam.aiquiz.entity.Exam;
import com.exam.aiquiz.entity.ExamAttempt;
import com.exam.aiquiz.entity.ExamQuestion;
import com.exam.aiquiz.entity.Question;
import com.exam.aiquiz.entity.QuestionOption;
import com.exam.aiquiz.entity.User;
import com.exam.aiquiz.enums.AttemptStatus;
import com.exam.aiquiz.enums.ExamStatus;
import com.exam.aiquiz.repository.ExamAttemptRepository;
import com.exam.aiquiz.repository.ExamQuestionRepository;
import com.exam.aiquiz.repository.ExamRepository;
import com.exam.aiquiz.repository.ExamViolationLogRepository;
import com.exam.aiquiz.repository.UserRepository;
import org.hamcrest.Matchers;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.view;

@SpringBootTest
@AutoConfigureMockMvc
@Transactional
class ExamProctoringTests {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private ExamRepository examRepository;

    @Autowired
    private ExamQuestionRepository examQuestionRepository;

    @Autowired
    private ExamAttemptRepository examAttemptRepository;

    @Autowired
    private ExamViolationLogRepository examViolationLogRepository;

    @Test
    @DisplayName("Phân quyền & IDOR: Student và giảng viên khác bị chặn 403; chủ đề thi và Admin xem được giám sát trực tiếp")
    void testProctoringAccessControlAndIdor() throws Exception {
        User owner = userRepository.findByUsername("teacher").orElseThrow();
        User otherTeacher = userRepository.findByUsername("teacher2").orElseThrow();
        User admin = userRepository.findByUsername("admin").orElseThrow();
        User student = userRepository.findByUsername("student1").orElseThrow();

        Exam exam = findPublishedExamOwnedBy(owner.getId());

        mockMvc.perform(get("/teacher/exams/" + exam.getId() + "/monitor")
                        .with(user(new CustomUserDetails(student))))
                .andExpect(status().isForbidden());

        mockMvc.perform(get("/api/teacher/exams/" + exam.getId() + "/proctoring")
                        .with(user(new CustomUserDetails(otherTeacher))))
                .andExpect(status().isForbidden());

        mockMvc.perform(get("/teacher/exams/" + exam.getId() + "/monitor")
                        .with(user(new CustomUserDetails(owner))))
                .andExpect(status().isOk())
                .andExpect(view().name("teacher/exams/monitor"))
                .andExpect(content().string(Matchers.containsString("Giám sát phòng thi")));

        mockMvc.perform(get("/api/teacher/exams/" + exam.getId() + "/proctoring")
                        .with(user(new CustomUserDetails(admin))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.examId").value(exam.getId()));
    }

    @Test
    @DisplayName("Luồng E2E Giám sát & Thu bài cưỡng bức: Auto-save + Violation -> Monitor thấy live -> Thu bài -> Student status false")
    void testLiveProctoringSnapshotAndForceSubmitFlow() throws Exception {
        User owner = userRepository.findByUsername("teacher").orElseThrow();
        User otherTeacher = userRepository.findByUsername("teacher2").orElseThrow();
        User student = userRepository.findByUsername("student1").orElseThrow();
        CustomUserDetails ownerDetails = new CustomUserDetails(owner);
        CustomUserDetails studentDetails = new CustomUserDetails(student);

        Exam exam = findPublishedExamOwnedBy(owner.getId());
        LocalDateTime now = LocalDateTime.now();
        exam.setStartTime(now.minusHours(1));
        exam.setEndTime(now.plusDays(2));
        examRepository.saveAndFlush(exam);

        // Xóa attempt cũ của student1 trên đề này để mở lượt thi mới sạch
        examAttemptRepository.findByExam_IdOrderByStartedAtDesc(exam.getId()).stream()
                .filter(att -> att.getStudent() != null && att.getStudent().getId().equals(student.getId()))
                .forEach(examAttemptRepository::delete);
        examAttemptRepository.flush();

        String redirectUrl = mockMvc.perform(post("/student/exams/" + exam.getId() + "/start")
                        .with(user(studentDetails))
                        .with(csrf()))
                .andExpect(status().is3xxRedirection())
                .andReturn()
                .getResponse()
                .getRedirectedUrl();

        Long attemptId = Long.parseLong(redirectUrl.replaceAll(".*/attempts/(\\d+)/take", "$1"));

        // Lưu 1 đáp án đúng (nếu đề có câu hỏi)
        List<ExamQuestion> eqs = examQuestionRepository.findByExam_IdOrderByQuestionOrderAsc(exam.getId());
        if (!eqs.isEmpty()) {
            Question q = eqs.get(0).getQuestion();
            QuestionOption correctOpt = q.getOptions().stream().filter(QuestionOption::isCorrect).findFirst()
                    .orElse(q.getOptions().get(0));
            String body = "{\"questionId\":" + q.getId() + ",\"selectedOptionIds\":[" + correctOpt.getId() + "]}";
            mockMvc.perform(post("/api/student/attempts/" + attemptId + "/answers")
                            .with(user(studentDetails))
                            .with(csrf())
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(body))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.saved").value(true));
        }

        // Ghi nhận 1 cảnh báo rời tab
        mockMvc.perform(post("/api/student/attempts/" + attemptId + "/violations")
                        .with(user(studentDetails))
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"violationType\":\"TAB_HIDDEN\",\"details\":\"Mở tab khác\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.violationCount").value(1));

        // Heartbeat của sinh viên báo đang active
        mockMvc.perform(get("/api/student/attempts/" + attemptId + "/status")
                        .with(user(studentDetails)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.active").value(true))
                .andExpect(jsonPath("$.status").value("IN_PROGRESS"));

        // Giảng viên xem snapshot giám sát live: thấy thí sinh, số câu đã lưu và vi phạm
        mockMvc.perform(get("/api/teacher/exams/" + exam.getId() + "/proctoring")
                        .param("statusFilter", "FLAGGED")
                        .param("searchStudent", student.getUsername())
                        .with(user(ownerDetails)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.inProgressCount").value(Matchers.greaterThanOrEqualTo(1)))
                .andExpect(jsonPath("$.attempts[0].attemptId").value(attemptId))
                .andExpect(jsonPath("$.attempts[0].violationCount").value(1))
                .andExpect(jsonPath("$.attempts[0].recentViolations[0].violationType").value("TAB_HIDDEN"));

        // Giảng viên khác không được thu bài hộ
        mockMvc.perform(post("/api/teacher/exams/" + exam.getId() + "/proctoring/attempts/" + attemptId + "/force-submit")
                        .with(user(new CustomUserDetails(otherTeacher)))
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"reason\":\"Thử vượt quyền\"}"))
                .andExpect(status().isForbidden());

        // Chủ đề thi thực hiện thu bài cưỡng bức
        mockMvc.perform(post("/api/teacher/exams/" + exam.getId() + "/proctoring/attempts/" + attemptId + "/force-submit")
                        .with(user(ownerDetails))
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"reason\":\"Gian lận nhiều lần\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.status").value("TIMEOUT"));

        ExamAttempt updated = examAttemptRepository.findById(attemptId).orElseThrow();
        assertThat(updated.getStatus()).isEqualTo(AttemptStatus.TIMEOUT);
        assertThat(examViolationLogRepository.findByAttempt_IdOrderByOccurredAtDesc(attemptId))
                .anyMatch(v -> "TEACHER_FORCE_SUBMIT".equals(v.getViolationType()));

        // Heartbeat của sinh viên ngay lập tức trả về active = false
        mockMvc.perform(get("/api/student/attempts/" + attemptId + "/status")
                        .with(user(studentDetails)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.active").value(false))
                .andExpect(jsonPath("$.status").value("TIMEOUT"));

        // Thu bài lần 2 phải trả về 400
        mockMvc.perform(post("/api/teacher/exams/" + exam.getId() + "/proctoring/attempts/" + attemptId + "/force-submit")
                        .with(user(ownerDetails))
                        .with(csrf()))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.success").value(false));
    }

    private Exam findPublishedExamOwnedBy(Long ownerId) {
        return examRepository.findByStatus(ExamStatus.PUBLISHED).stream()
                .filter(e -> e.getCreatedBy() != null && e.getCreatedBy().getId().equals(ownerId))
                .findFirst()
                .orElseThrow(() -> new IllegalStateException("Cần ít nhất 1 đề thi PUBLISHED thuộc giảng viên mẫu"));
    }
}
