package com.exam.aiquiz;

import com.exam.aiquiz.entity.User;
import com.exam.aiquiz.enums.UserStatus;
import com.exam.aiquiz.repository.UserRepository;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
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
                .andExpect(redirectedUrl("/admin/dashboard"));

        User lockedStudent = userRepository.findById(student.getId()).orElseThrow();
        assertThat(lockedStudent.getStatus()).isEqualTo(UserStatus.LOCKED);

        // Mở khóa lại
        mockMvc.perform(post("/admin/users/" + student.getId() + "/toggle-status").with(csrf()))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/admin/dashboard"));

        User unLockedStudent = userRepository.findById(student.getId()).orElseThrow();
        assertThat(unLockedStudent.getStatus()).isEqualTo(UserStatus.ACTIVE);
    }
}
