package com.exam.aiquiz;

import com.exam.aiquiz.config.CustomUserDetails;
import com.exam.aiquiz.controller.AdminController;
import com.exam.aiquiz.dto.*;
import com.exam.aiquiz.entity.Role;
import com.exam.aiquiz.entity.User;
import com.exam.aiquiz.enums.ExamStatus;
import com.exam.aiquiz.enums.RoleName;
import com.exam.aiquiz.enums.UserStatus;
import com.exam.aiquiz.exception.BusinessRuleException;
import com.exam.aiquiz.service.AdminUserService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.core.MethodParameter;
import org.springframework.data.domain.PageImpl;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.bind.support.WebDataBinderFactory;
import org.springframework.web.context.request.NativeWebRequest;
import org.springframework.web.method.support.HandlerMethodArgumentResolver;
import org.springframework.web.method.support.ModelAndViewContainer;

import java.nio.charset.StandardCharsets;
import java.util.List;

import static org.hamcrest.Matchers.containsString;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doThrow;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@ExtendWith(MockitoExtension.class)
class AdminControllerUnitTests {

    @Mock
    private AdminUserService adminUserService;

    private MockMvc mockMvc;
    private CustomUserDetails adminDetails;

    @BeforeEach
    void setUp() {
        Role adminRole = new Role(RoleName.ROLE_ADMIN, "Quản trị viên");
        User admin = User.builder()
                .id(1L)
                .username("admin")
                .fullName("Quản Trị Viên")
                .email("admin@eduquiz.vn")
                .role(adminRole)
                .status(UserStatus.ACTIVE)
                .build();
        adminDetails = new CustomUserDetails(admin);

        HandlerMethodArgumentResolver authPrincipalResolver = new HandlerMethodArgumentResolver() {
            @Override
            public boolean supportsParameter(MethodParameter parameter) {
                return parameter.hasParameterAnnotation(AuthenticationPrincipal.class);
            }

            @Override
            public Object resolveArgument(MethodParameter parameter, ModelAndViewContainer mavContainer,
                                          NativeWebRequest webRequest, WebDataBinderFactory binderFactory) {
                return adminDetails;
            }
        };

        AdminController controller = new AdminController(adminUserService);
        mockMvc = MockMvcBuilders.standaloneSetup(controller)
                .setCustomArgumentResolvers(authPrincipalResolver)
                .build();
    }

    @Test
    @DisplayName("GET /admin/dashboard trả về view admin/dashboard và model stats")
    void testDashboard_Success() throws Exception {
        when(adminUserService.getDashboardStats()).thenReturn(new AdminDashboardStatsDTO());

        mockMvc.perform(get("/admin/dashboard"))
                .andExpect(status().isOk())
                .andExpect(view().name("admin/dashboard"))
                .andExpect(model().attributeExists("stats"))
                .andExpect(model().attribute("adminName", "Quản Trị Viên"));
    }

    @Test
    @DisplayName("GET /admin/users trả về view admin/users/list và model usersPage")
    void testListUsers_Success() throws Exception {
        when(adminUserService.searchUsers(any(), any())).thenReturn(new PageImpl<>(List.of()));

        mockMvc.perform(get("/admin/users"))
                .andExpect(status().isOk())
                .andExpect(view().name("admin/users/list"))
                .andExpect(model().attributeExists("usersPage"))
                .andExpect(model().attributeExists("roles"))
                .andExpect(model().attributeExists("statuses"));
    }

    @Test
    @DisplayName("GET /admin/users/create trả về form thêm mới tài khoản")
    void testCreateUserForm_Success() throws Exception {
        mockMvc.perform(get("/admin/users/create"))
                .andExpect(status().isOk())
                .andExpect(view().name("admin/users/form"))
                .andExpect(model().attribute("isEdit", false));
    }

    @Test
    @DisplayName("POST /admin/users/create thành công chuyển hướng về danh sách")
    void testCreateUser_Success() throws Exception {
        UserResponseDTO responseDTO = UserResponseDTO.builder().username("newuser").build();
        when(adminUserService.createUser(any(AdminCreateUserDTO.class))).thenReturn(responseDTO);

        mockMvc.perform(post("/admin/users/create")
                        .param("username", "newuser")
                        .param("password", "Password@123")
                        .param("fullName", "Nguyễn Văn Mới")
                        .param("email", "newuser@eduquiz.vn")
                        .param("roleName", "ROLE_STUDENT")
                        .param("status", "ACTIVE"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/admin/users"))
                .andExpect(flash().attributeExists("successMessage"));
    }

    @Test
    @DisplayName("POST /admin/users/create lỗi validation trả về form tạo mới")
    void testCreateUser_ValidationFailure() throws Exception {
        mockMvc.perform(post("/admin/users/create")
                        .param("username", "") // rỗng
                        .param("password", "123") // quá ngắn
                        .param("fullName", "")
                        .param("email", "invalid-email"))
                .andExpect(status().isOk())
                .andExpect(view().name("admin/users/form"))
                .andExpect(model().attributeHasFieldErrors("userForm", "username", "password", "fullName", "email"));
    }

    @Test
    @DisplayName("POST /admin/users/create lỗi nghiệp vụ (trùng username) hiển thị errorMessage")
    void testCreateUser_BusinessRuleException() throws Exception {
        when(adminUserService.createUser(any(AdminCreateUserDTO.class)))
                .thenThrow(new BusinessRuleException("Tên đăng nhập đã tồn tại trong hệ thống!"));

        mockMvc.perform(post("/admin/users/create")
                        .param("username", "admin")
                        .param("password", "Password@123")
                        .param("fullName", "Admin Trùng")
                        .param("email", "admin2@eduquiz.vn")
                        .param("roleName", "ROLE_ADMIN")
                        .param("status", "ACTIVE"))
                .andExpect(status().isOk())
                .andExpect(view().name("admin/users/form"))
                .andExpect(model().attributeExists("errorMessage"));
    }

    @Test
    @DisplayName("GET /admin/users/{id}/edit trả về form chỉnh sửa với dữ liệu người dùng")
    void testEditUserForm_Success() throws Exception {
        UserResponseDTO user = UserResponseDTO.builder()
                .id(2L)
                .username("teacher1")
                .fullName("ThS. Giảng Viên")
                .email("teacher1@eduquiz.vn")
                .roleName(RoleName.ROLE_TEACHER)
                .status(UserStatus.ACTIVE)
                .build();

        when(adminUserService.getUserById(2L)).thenReturn(user);

        mockMvc.perform(get("/admin/users/2/edit"))
                .andExpect(status().isOk())
                .andExpect(view().name("admin/users/form"))
                .andExpect(model().attribute("isEdit", true))
                .andExpect(model().attributeExists("userForm"));
    }

    @Test
    @DisplayName("POST /admin/users/{id}/edit thành công chuyển hướng về danh sách")
    void testUpdateUser_Success() throws Exception {
        UserResponseDTO user = UserResponseDTO.builder().id(2L).username("teacher1").build();
        when(adminUserService.updateUser(eq(2L), any(AdminUpdateUserDTO.class), eq(1L))).thenReturn(user);

        mockMvc.perform(post("/admin/users/2/edit")
                        .param("id", "2")
                        .param("username", "teacher1")
                        .param("fullName", "ThS. Giảng Viên Update")
                        .param("email", "teacher_update@eduquiz.vn")
                        .param("roleName", "ROLE_TEACHER")
                        .param("status", "ACTIVE"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/admin/users"))
                .andExpect(flash().attributeExists("successMessage"));
    }

    @Test
    @DisplayName("POST /admin/users/{id}/toggle-status thành công chuyển hướng và hiển thị thông báo")
    void testToggleUserStatus_Success() throws Exception {
        doNothing().when(adminUserService).toggleUserStatus(2L, 1L);

        mockMvc.perform(post("/admin/users/2/toggle-status"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/admin/users"))
                .andExpect(flash().attributeExists("successMessage"));
    }

    @Test
    @DisplayName("POST /admin/users/{id}/reset-password thành công cập nhật mật khẩu mới")
    void testResetPassword_Success() throws Exception {
        doNothing().when(adminUserService).resetPassword(2L, "NewSecret@123");

        mockMvc.perform(post("/admin/users/2/reset-password")
                        .param("newPassword", "NewSecret@123"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/admin/users"))
                .andExpect(flash().attributeExists("successMessage"));
    }

    @Test
    @DisplayName("GET /admin/exams hiển thị màn hình giám sát kỳ thi hệ thống")
    void testMonitorExams_ReturnsView() throws Exception {
        AdminExamMonitorDTO item = new AdminExamMonitorDTO(
                10L, "Đề kiểm tra", "Mạng máy tính", "ThS. An",
                45, 20, null, null, ExamStatus.PUBLISHED, 4L, 8L, 12L);
        when(adminUserService.getSystemExams(null, null)).thenReturn(List.of(item));

        mockMvc.perform(get("/admin/exams"))
                .andExpect(status().isOk())
                .andExpect(view().name("admin/exams/list"))
                .andExpect(model().attributeExists("exams"))
                .andExpect(model().attribute("publishedCount", 1L))
                .andExpect(model().attribute("inProgressTotal", 4L));
    }

    @Test
    @DisplayName("POST /admin/exams/{id}/close đóng đề thi hoặc báo lỗi nếu đã đóng")
    void testForceCloseExam_Success_And_Error() throws Exception {
        doNothing().when(adminUserService).forceCloseExam(10L);

        mockMvc.perform(post("/admin/exams/10/close"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/admin/exams"))
                .andExpect(flash().attributeExists("successMessage"));

        doThrow(new BusinessRuleException("Đề đã đóng"))
                .when(adminUserService).forceCloseExam(11L);

        mockMvc.perform(post("/admin/exams/11/close"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/admin/exams"))
                .andExpect(flash().attributeExists("errorMessage"));
    }

    @Test
    @DisplayName("GET /admin/users/import/template và POST /admin/users/import hoạt động đúng")
    void testCsvTemplateAndImport() throws Exception {
        mockMvc.perform(get("/admin/users/import/template"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("username,fullName,email,role,password")));

        MockMultipartFile file = new MockMultipartFile(
                "file", "users.csv", "text/csv",
                "username,fullName,email,role\nsv1,Nguyen A,sv1@eduquiz.vn,STUDENT".getBytes(StandardCharsets.UTF_8));
        UserCsvImportResultDTO summary = new UserCsvImportResultDTO(1, 1, 0, List.of());
        when(adminUserService.importUsersFromCsv(any())).thenReturn(summary);

        mockMvc.perform(multipart("/admin/users/import").file(file))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/admin/users"))
                .andExpect(flash().attributeExists("importResult"))
                .andExpect(flash().attributeExists("successMessage"));
    }
}
