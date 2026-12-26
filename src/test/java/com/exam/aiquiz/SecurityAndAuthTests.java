package com.exam.aiquiz;

import com.exam.aiquiz.config.CustomUserDetails;
import com.exam.aiquiz.entity.Exam;
import com.exam.aiquiz.entity.User;
import com.exam.aiquiz.enums.ExamStatus;
import com.exam.aiquiz.enums.UserStatus;
import com.exam.aiquiz.repository.ExamAttemptRepository;
import com.exam.aiquiz.repository.ExamRepository;
import com.exam.aiquiz.repository.UserRepository;
import com.exam.aiquiz.service.AiConfigService;
import org.hamcrest.Matchers;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
@Transactional
class SecurityAndAuthTests {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private ExamRepository examRepository;

    @Autowired
    private ExamAttemptRepository examAttemptRepository;

    @Autowired
    private AiConfigService aiConfigService;

    @Test
    @DisplayName("Các đường dẫn công khai (/, /login, /access-denied) truy cập được không cần đăng nhập")
    void testPublicUrlsAccessible() throws Exception {
        mockMvc.perform(get("/"))
                .andExpect(status().isOk());

        mockMvc.perform(get("/login"))
                .andExpect(status().isOk())
                .andExpect(view().name("login"));

        mockMvc.perform(get("/access-denied"))
                .andExpect(status().isOk())
                .andExpect(view().name("access-denied"));
    }

    @Test
    @DisplayName("Khách chưa đăng nhập truy cập /admin/dashboard sẽ bị chuyển hướng đến /login")
    void testAnonymousAccessAdminRedirectsToLogin() throws Exception {
        mockMvc.perform(get("/admin/dashboard"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrlPattern("**/login"));
    }

    @Test
    @WithMockUser(username = "admin", roles = {"ADMIN"})
    @DisplayName("Admin có quyền truy cập /admin/dashboard thành công (HTTP 200)")
    void testAdminAccessAdminDashboardSuccess() throws Exception {
        mockMvc.perform(get("/admin/dashboard"))
                .andExpect(status().isOk())
                .andExpect(view().name("admin/dashboard"))
                .andExpect(model().attributeExists("totalUsers"));
    }

    @Test
    @WithMockUser(username = "teacher", roles = {"TEACHER"})
    @DisplayName("Teacher truy cập /admin/dashboard sẽ bị cấm 403 Forbidden")
    void testTeacherAccessAdminDashboardForbidden() throws Exception {
        mockMvc.perform(get("/admin/dashboard"))
                .andExpect(status().isForbidden());
    }

    @Test
    @WithMockUser(username = "student1", roles = {"STUDENT"})
    @DisplayName("Student truy cập /admin/dashboard sẽ bị cấm 403 Forbidden")
    void testStudentAccessAdminDashboardForbidden() throws Exception {
        mockMvc.perform(get("/admin/dashboard"))
                .andExpect(status().isForbidden());
    }

    @Test
    @WithMockUser(username = "teacher", roles = {"TEACHER"})
    @DisplayName("Teacher truy cập /teacher/dashboard thành công (HTTP 200)")
    void testTeacherAccessTeacherDashboardSuccess() throws Exception {
        mockMvc.perform(get("/teacher/dashboard"))
                .andExpect(status().isOk())
                .andExpect(view().name("teacher/dashboard"));
    }

    @Test
    @WithMockUser(username = "student1", roles = {"STUDENT"})
    @DisplayName("Student truy cập /student/dashboard thành công (HTTP 200)")
    void testStudentAccessStudentDashboardSuccess() throws Exception {
        mockMvc.perform(get("/student/dashboard"))
                .andExpect(status().isOk())
                .andExpect(view().name("student/dashboard"));
    }

    @Test
    @DisplayName("Đăng nhập thực tế bằng tài khoản Admin -> Redirect đúng /admin/dashboard")
    void testRealLoginAdminRedirectsToAdminDashboard() throws Exception {
        mockMvc.perform(post("/login")
                .param("username", "admin")
                .param("password", "Admin@123")
                .with(csrf()))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/admin/dashboard"));
    }

    @Test
    @DisplayName("Đăng nhập thực tế bằng tài khoản Teacher -> Redirect đúng /teacher/dashboard")
    void testRealLoginTeacherRedirectsToTeacherDashboard() throws Exception {
        mockMvc.perform(post("/login")
                .param("username", "teacher")
                .param("password", "Teacher@123")
                .with(csrf()))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/teacher/dashboard"));
    }

    @Test
    @DisplayName("Đăng nhập thực tế bằng tài khoản Student -> Redirect đúng /student/dashboard")
    void testRealLoginStudentRedirectsToStudentDashboard() throws Exception {
        mockMvc.perform(post("/login")
                .param("username", "student1")
                .param("password", "Student@123")
                .with(csrf()))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/student/dashboard"));
    }

    @Test
    @DisplayName("Đăng nhập sai mật khẩu -> Redirect về /login?error=true")
    void testRealLoginWrongPassword() throws Exception {
        mockMvc.perform(post("/login")
                .param("username", "admin")
                .param("password", "WrongPassword999")
                .with(csrf()))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/login?error=true"));
    }

    @Test
    @DisplayName("Tài khoản bị khóa (locked_user) không thể đăng nhập -> Redirect về /login?error=true")
    void testRealLoginLockedUserFails() throws Exception {
        mockMvc.perform(post("/login")
                .param("username", "locked_user")
                .param("password", "Locked@123")
                .with(csrf()))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/login?error=true"));
    }

    @Test
    @WithMockUser(username = "admin", roles = {"ADMIN"})
    @DisplayName("Admin có thể Khóa / Mở khóa tài khoản người dùng")
    void testAdminToggleUserStatus() throws Exception {
        User student = userRepository.findByUsername("student1").orElseThrow();
        assertThat(student.getStatus()).isEqualTo(UserStatus.ACTIVE);

        // Khóa tài khoản
        mockMvc.perform(post("/admin/users/" + student.getId() + "/toggle-status").with(csrf()))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/admin/users"));

        User lockedStudent = userRepository.findById(student.getId()).orElseThrow();
        assertThat(lockedStudent.getStatus()).isEqualTo(UserStatus.LOCKED);

        // Mở khóa lại
        mockMvc.perform(post("/admin/users/" + student.getId() + "/toggle-status").with(csrf()))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/admin/users"));

        User unLockedStudent = userRepository.findById(student.getId()).orElseThrow();
        assertThat(unLockedStudent.getStatus()).isEqualTo(UserStatus.ACTIVE);
    }

    @Test
    @DisplayName("Chưa đăng nhập gọi /api/ai/assistant/chat sẽ bị chặn và redirect sang /login")
    void testAiAssistantUnauthenticatedBlocked() throws Exception {
        mockMvc.perform(post("/api/ai/assistant/chat")
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"message\": \"Xin chào\"}"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrlPattern("**/login"));
    }

    @Test
    @WithMockUser(username = "teacher", roles = {"TEACHER"})
    @DisplayName("Đã đăng nhập gọi /api/ai/assistant/chat khi thiếu API Key trả về JSON thân thiện (không 500)")
    void testAiAssistantAuthenticatedWithoutApiKeyDoesNotReturn500() throws Exception {
        aiConfigService.clearDatabaseApiKey();
        mockMvc.perform(post("/api/ai/assistant/chat")
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"message\": \"Gợi ý câu hỏi\"}"))
                .andExpect(status().is4xxClientError())
                .andExpect(jsonPath("$.success").value(false))
                .andExpect(jsonPath("$.message").isNotEmpty());
    }

    @Test
    @DisplayName("Kiểm tra UI mới: AI Widget có trên Dashboard nhưng KHÔNG có trong Phòng thi (take.html)")
    void testFloatingAiWidgetPresenceAndExamRoomExclusion() throws Exception {
        User teacher = userRepository.findByUsername("teacher").orElseThrow();
        CustomUserDetails teacherDetails = new CustomUserDetails(teacher);

        mockMvc.perform(get("/teacher/dashboard").with(user(teacherDetails)))
                .andExpect(status().isOk())
                .andExpect(content().string(Matchers.containsString("id=\"aiFloatingWidget\"")));

        mockMvc.perform(get("/teacher/ai-generator").with(user(teacherDetails)))
                .andExpect(status().isOk())
                .andExpect(content().string(Matchers.containsString("id=\"aiFloatingWidget\"")))
                .andExpect(content().string(Matchers.not(Matchers.containsString("Human-in-the-loop Verified"))))
                .andExpect(content().string(Matchers.not(Matchers.containsString("ai-gradient-header"))));

        User admin = userRepository.findByUsername("admin").orElseThrow();
        CustomUserDetails adminDetails = new CustomUserDetails(admin);
        mockMvc.perform(get("/admin/dashboard").with(user(adminDetails)))
                .andExpect(status().isOk())
                .andExpect(content().string(Matchers.containsString("id=\"aiFloatingWidget\"")))
                .andExpect(content().string(Matchers.not(Matchers.containsString("navbar-dark bg-danger"))));

        User student = userRepository.findByUsername("student1").orElseThrow();
        CustomUserDetails studentDetails = new CustomUserDetails(student);
        mockMvc.perform(get("/student/dashboard").with(user(studentDetails)))
                .andExpect(status().isOk())
                .andExpect(content().string(Matchers.containsString("id=\"aiFloatingWidget\"")));

        List<Exam> publishedExams = examRepository.findByStatus(ExamStatus.PUBLISHED);
        if (!publishedExams.isEmpty()) {
            Exam exam = publishedExams.get(0);
            LocalDateTime now = LocalDateTime.now();
            if (exam.getStartTime() != null && exam.getStartTime().isAfter(now)) {
                exam.setStartTime(now.minusHours(1));
            }
            if (exam.getEndTime() == null || exam.getEndTime().isBefore(now.plusMinutes(5))) {
                exam.setEndTime(now.plusDays(7));
            }
            examRepository.saveAndFlush(exam);

            examAttemptRepository.findByExam_IdOrderByStartedAtDesc(exam.getId()).stream()
                    .filter(att -> att.getStudent() != null && att.getStudent().getId().equals(student.getId()))
                    .forEach(examAttemptRepository::delete);
            examAttemptRepository.flush();

            String redirectLocation = mockMvc.perform(post("/student/exams/" + exam.getId() + "/start")
                            .with(user(studentDetails))
                            .with(csrf()))
                    .andExpect(status().is3xxRedirection())
                    .andReturn()
                    .getResponse()
                    .getRedirectedUrl();

            assertThat(redirectLocation).contains("/take");
            mockMvc.perform(get(redirectLocation).with(user(studentDetails)))
                    .andExpect(status().isOk())
                    .andExpect(view().name("student/exams/take"))
                    .andExpect(content().string(Matchers.containsString("visibilitychange")))
                    .andExpect(content().string(Matchers.containsString("/violations")))
                    .andExpect(content().string(Matchers.not(Matchers.containsString("id=\"aiFloatingWidget\""))))
                    .andExpect(content().string(Matchers.not(Matchers.containsString("/api/ai/assistant/chat"))));
        }
    }

    @Test
    @DisplayName("Trang /error tùy chỉnh hiển thị giao diện thân thiện thay vì Whitelabel Error Page")
    void testCustomErrorPageRenders() throws Exception {
        mockMvc.perform(get("/error")
                        .accept(MediaType.TEXT_HTML)
                        .requestAttr("jakarta.servlet.error.status_code", 404))
                .andExpect(status().isNotFound())
                .andExpect(view().name("error"))
                .andExpect(content().string(Matchers.containsString("Mã lỗi 404")))
                .andExpect(content().string(Matchers.containsString("EduQuiz AI")))
                .andExpect(content().string(Matchers.not(Matchers.containsString("Whitelabel Error Page"))));

        mockMvc.perform(get("/error")
                        .accept(MediaType.TEXT_HTML)
                        .requestAttr("jakarta.servlet.error.status_code", 500))
                .andExpect(status().isInternalServerError())
                .andExpect(view().name("error"))
                .andExpect(content().string(Matchers.containsString("Mã lỗi 500")));
    }

    @Test
    @DisplayName("Toàn bộ các trang giao diện Admin, Teacher, Student render HTTP 200 sạch sẽ không lỗi Thymeleaf")
    void testAllRefactoredTemplatesRenderWithoutErrors() throws Exception {
        User admin = userRepository.findByUsername("admin").orElseThrow();
        CustomUserDetails adminDetails = new CustomUserDetails(admin);
        mockMvc.perform(get("/admin/users").with(user(adminDetails)))
                .andExpect(status().isOk())
                .andExpect(content().string(Matchers.containsString("id=\"aiFloatingWidget\"")));
        mockMvc.perform(get("/admin/users/create").with(user(adminDetails)))
                .andExpect(status().isOk());

        User teacher = userRepository.findByUsername("teacher").orElseThrow();
        CustomUserDetails teacherDetails = new CustomUserDetails(teacher);
        mockMvc.perform(get("/teacher/subjects").with(user(teacherDetails)))
                .andExpect(status().isOk());
        mockMvc.perform(get("/teacher/subjects/create").with(user(teacherDetails)))
                .andExpect(status().isOk());
        mockMvc.perform(get("/teacher/questions").with(user(teacherDetails)))
                .andExpect(status().isOk())
                .andExpect(model().attributeExists("questionStats"))
                .andExpect(content().string(Matchers.containsString("Số hóa AI từ PDF")));
        mockMvc.perform(get("/teacher/questions/create").with(user(teacherDetails)))
                .andExpect(status().isOk());
        mockMvc.perform(get("/teacher/exams").with(user(teacherDetails)))
                .andExpect(status().isOk());
        mockMvc.perform(get("/teacher/exams/create").with(user(teacherDetails)))
                .andExpect(status().isOk());

        User student = userRepository.findByUsername("student1").orElseThrow();
        CustomUserDetails studentDetails = new CustomUserDetails(student);
        mockMvc.perform(get("/student/exams").with(user(studentDetails)))
                .andExpect(status().isOk());
        mockMvc.perform(get("/student/history").with(user(studentDetails)))
                .andExpect(status().isOk());
    }

    @Test
    @DisplayName("Phân quyền /admin/settings và /api/admin/settings/ai/test: chỉ ROLE_ADMIN được truy cập, lưu key có hiệu lực ngay và không lộ key thật ra HTML")
    void testAdminAiSettingsSecurityAndMasking() throws Exception {
        // Chưa đăng nhập -> redirect login
        mockMvc.perform(get("/admin/settings"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrlPattern("**/login"));

        // Teacher / Student -> 403 Forbidden
        User teacher = userRepository.findByUsername("teacher").orElseThrow();
        CustomUserDetails teacherDetails = new CustomUserDetails(teacher);
        mockMvc.perform(get("/admin/settings").with(user(teacherDetails)))
                .andExpect(status().isForbidden());
        mockMvc.perform(post("/api/admin/settings/ai/test")
                        .with(user(teacherDetails))
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{}"))
                .andExpect(status().isForbidden());

        User student = userRepository.findByUsername("student1").orElseThrow();
        CustomUserDetails studentDetails = new CustomUserDetails(student);
        mockMvc.perform(get("/admin/settings").with(user(studentDetails)))
                .andExpect(status().isForbidden());

        // Admin lưu key -> DB kích hoạt ngay và HTML chỉ render key đã che
        User admin = userRepository.findByUsername("admin").orElseThrow();
        CustomUserDetails adminDetails = new CustomUserDetails(admin);
        String fakeSecretKey = "AIzaSySecretDemoKey9876";

        mockMvc.perform(post("/admin/settings/ai")
                        .with(user(adminDetails))
                        .with(csrf())
                        .param("apiKey", "  " + fakeSecretKey + "  ")
                        .param("model", "gemini-2.5-flash"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/admin/settings"));

        assertThat(aiConfigService.isAiConfigured()).isTrue();
        assertThat(aiConfigService.getEffectiveApiKey()).isEqualTo(fakeSecretKey);

        mockMvc.perform(get("/admin/settings").with(user(adminDetails)))
                .andExpect(status().isOk())
                .andExpect(view().name("admin/settings"))
                .andExpect(content().string(Matchers.containsString("AIzaSy••••••••9876")))
                .andExpect(content().string(Matchers.not(Matchers.containsString(fakeSecretKey))));
    }

    @Test
    @DisplayName("Khóa /h2-console/** không còn permitAll: anonymous bị redirect login, student/teacher bị chặn")
    void testH2ConsoleIsNotPubliclyAccessible() throws Exception {
        mockMvc.perform(get("/h2-console/"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrlPattern("**/login"));

        User student = userRepository.findByUsername("student1").orElseThrow();
        mockMvc.perform(get("/h2-console/").with(user(new CustomUserDetails(student))))
                .andExpect(status().isForbidden());

        User teacher = userRepository.findByUsername("teacher").orElseThrow();
        mockMvc.perform(get("/h2-console/").with(user(new CustomUserDetails(teacher))))
                .andExpect(status().isForbidden());
    }

    @Test
    @DisplayName("Chặn /api/ai/assistant/chat (HTTP 403) khi sinh viên đang có lượt thi IN_PROGRESS và ghi nhận audit vi phạm")
    void testStudentBlockedFromAiAssistantDuringActiveExamAndViolationRecorded() throws Exception {
        User student = userRepository.findByUsername("student1").orElseThrow();
        CustomUserDetails studentDetails = new CustomUserDetails(student);

        List<Exam> publishedExams = examRepository.findByStatus(ExamStatus.PUBLISHED);
        if (publishedExams.isEmpty()) {
            return;
        }
        Exam exam = publishedExams.get(0);
        LocalDateTime now = LocalDateTime.now();
        exam.setStartTime(now.minusHours(1));
        exam.setEndTime(now.plusDays(3));
        examRepository.saveAndFlush(exam);

        examAttemptRepository.findByExam_IdOrderByStartedAtDesc(exam.getId()).stream()
                .filter(att -> att.getStudent() != null && att.getStudent().getId().equals(student.getId()))
                .forEach(examAttemptRepository::delete);
        examAttemptRepository.flush();

        String redirectLocation = mockMvc.perform(post("/student/exams/" + exam.getId() + "/start")
                        .with(user(studentDetails))
                        .with(csrf()))
                .andExpect(status().is3xxRedirection())
                .andReturn()
                .getResponse()
                .getRedirectedUrl();

        Long attemptId = Long.parseLong(redirectLocation.replaceAll(".*/attempts/(\\d+)/take", "$1"));

        // Khi đang thi IN_PROGRESS -> AI chat bị chặn 403 ở backend
        mockMvc.perform(post("/api/ai/assistant/chat")
                        .with(user(studentDetails))
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"message\": \"Giải hộ câu 1\"}"))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.success").value(false))
                .andExpect(jsonPath("$.message").value(Matchers.containsString("đang trong thời gian làm bài thi")));

        // Ghi nhận sự kiện chuyển tab vi phạm
        mockMvc.perform(post("/api/student/attempts/" + attemptId + "/violations")
                        .with(user(studentDetails))
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"violationType\": \"TAB_HIDDEN\", \"details\": \"Chuyển tab\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.recorded").value(true))
                .andExpect(jsonPath("$.violationCount").value(1));

        // IDOR check: sinh viên khác không được ghi vi phạm vào attempt của student1
        User student2 = userRepository.findByUsername("student2").orElseThrow();
        mockMvc.perform(post("/api/student/attempts/" + attemptId + "/violations")
                        .with(user(new CustomUserDetails(student2)))
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"violationType\": \"TAB_HIDDEN\"}"))
                .andExpect(status().isForbidden());

        // Kiểm tra F5 lại trang thi -> badge vẫn giữ violationCount = 1 (không reset về 0)
        mockMvc.perform(get("/student/attempts/" + attemptId + "/take")
                        .with(user(studentDetails)))
                .andExpect(status().isOk())
                .andExpect(content().string(Matchers.containsString("id=\"violationCountText\">1<")));

        // Sinh viên nộp bài thành công, sau đó bấm nộp lần 2 bị chặn
        mockMvc.perform(post("/student/attempts/" + attemptId + "/submit")
                        .with(user(studentDetails))
                        .with(csrf()))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/student/attempts/" + attemptId + "/result"));

        mockMvc.perform(post("/student/attempts/" + attemptId + "/submit")
                        .with(user(studentDetails))
                        .with(csrf()))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/student/attempts/" + attemptId + "/take"))
                .andExpect(flash().attributeExists("errorMessage"));

        // Phân quyền: sinh viên không được xem màn hình attempt-detail hay results của giảng viên
        mockMvc.perform(get("/teacher/exams/" + exam.getId() + "/attempts/" + attemptId)
                        .with(user(studentDetails)))
                .andExpect(status().isForbidden());
        mockMvc.perform(get("/student/attempts/" + attemptId + "/result")
                        .with(user(new CustomUserDetails(student2))))
                .andExpect(status().isForbidden());

        // Giảng viên sở hữu đề thi xem được bảng điểm, nhật ký vi phạm & CSV có cột Số lần rời màn hình
        if (exam.getCreatedBy() != null) {
            CustomUserDetails ownerDetails = new CustomUserDetails(exam.getCreatedBy());
            mockMvc.perform(get("/teacher/exams/" + exam.getId() + "/results")
                            .with(user(ownerDetails)))
                    .andExpect(status().isOk())
                    .andExpect(content().string(Matchers.containsString("Số lần rời màn hình")));

            mockMvc.perform(get("/teacher/exams/" + exam.getId() + "/attempts/" + attemptId)
                            .with(user(ownerDetails)))
                    .andExpect(status().isOk())
                    .andExpect(content().string(Matchers.containsString("Nhật ký giám sát phòng thi")))
                    .andExpect(content().string(Matchers.containsString("TAB_HIDDEN")));

            mockMvc.perform(get("/teacher/exams/" + exam.getId() + "/results/export")
                            .with(user(ownerDetails)))
                    .andExpect(status().isOk())
                    .andExpect(content().string(Matchers.containsString("Số lần rời màn hình")));
        }
    }
}
