package com.exam.aiquiz;

import com.exam.aiquiz.dto.*;
import com.exam.aiquiz.entity.Exam;
import com.exam.aiquiz.entity.Role;
import com.exam.aiquiz.entity.Subject;
import com.exam.aiquiz.entity.User;
import com.exam.aiquiz.enums.AttemptStatus;
import com.exam.aiquiz.enums.ExamStatus;
import com.exam.aiquiz.enums.RoleName;
import com.exam.aiquiz.enums.UserStatus;
import com.exam.aiquiz.exception.BusinessRuleException;
import com.exam.aiquiz.exception.ResourceNotFoundException;
import com.exam.aiquiz.repository.*;
import com.exam.aiquiz.service.impl.AdminUserServiceImpl;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.security.crypto.password.PasswordEncoder;

import java.nio.charset.StandardCharsets;

import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class AdminUserServiceUnitTests {

    @Mock
    private UserRepository userRepository;

    @Mock
    private RoleRepository roleRepository;

    @Mock
    private SubjectRepository subjectRepository;

    @Mock
    private ChapterRepository chapterRepository;

    @Mock
    private QuestionRepository questionRepository;

    @Mock
    private ExamRepository examRepository;

    @Mock
    private ExamAttemptRepository examAttemptRepository;

    @Mock
    private PasswordEncoder passwordEncoder;

    @InjectMocks
    private AdminUserServiceImpl adminUserService;

    private Role adminRole;
    private Role teacherRole;
    private Role studentRole;
    private User adminUser;
    private User teacherUser;

    @BeforeEach
    void setUp() {
        adminRole = new Role(RoleName.ROLE_ADMIN, "Quản trị viên");
        teacherRole = new Role(RoleName.ROLE_TEACHER, "Giảng viên");
        studentRole = new Role(RoleName.ROLE_STUDENT, "Sinh viên");

        adminUser = User.builder()
                .id(1L)
                .username("admin")
                .fullName("Quản Trị Viên")
                .email("admin@eduquiz.vn")
                .role(adminRole)
                .status(UserStatus.ACTIVE)
                .build();

        teacherUser = User.builder()
                .id(2L)
                .username("teacher1")
                .fullName("ThS. Nguyễn Văn Giảng")
                .email("teacher1@eduquiz.vn")
                .role(teacherRole)
                .status(UserStatus.ACTIVE)
                .build();
    }

    @Test
    @DisplayName("getDashboardStats trả về đầy đủ 4 nhóm chỉ số KPI hệ thống")
    void getDashboardStats_Success() {
        when(userRepository.count()).thenReturn(10L);
        when(userRepository.countByRole_Name(RoleName.ROLE_ADMIN)).thenReturn(1L);
        when(userRepository.countByRole_Name(RoleName.ROLE_TEACHER)).thenReturn(3L);
        when(userRepository.countByRole_Name(RoleName.ROLE_STUDENT)).thenReturn(6L);
        when(userRepository.countByStatus(UserStatus.LOCKED)).thenReturn(1L);

        when(subjectRepository.count()).thenReturn(2L);
        when(chapterRepository.count()).thenReturn(7L);

        when(questionRepository.count()).thenReturn(80L);
        when(questionRepository.countByIsAiGeneratedTrue()).thenReturn(30L);

        when(examRepository.count()).thenReturn(3L);
        when(examAttemptRepository.count()).thenReturn(16L);

        AdminDashboardStatsDTO stats = adminUserService.getDashboardStats();

        assertNotNull(stats);
        assertEquals(10L, stats.getTotalUsers());
        assertEquals(1L, stats.getTotalAdmins());
        assertEquals(3L, stats.getTotalTeachers());
        assertEquals(6L, stats.getTotalStudents());
        assertEquals(1L, stats.getLockedUsers());
        assertEquals(2L, stats.getTotalSubjects());
        assertEquals(7L, stats.getTotalChapters());
        assertEquals(80L, stats.getTotalQuestions());
        assertEquals(30L, stats.getAiGeneratedQuestions());
        assertEquals(50L, stats.getManualQuestions());
        assertEquals(3L, stats.getTotalExams());
        assertEquals(16L, stats.getTotalAttempts());
    }

    @Test
    @DisplayName("searchUsers phân trang và tìm kiếm người dùng thành công")
    void searchUsers_Success() {
        Page<User> mockPage = new PageImpl<>(List.of(teacherUser));
        when(userRepository.findAll(any(Specification.class), any(PageRequest.class))).thenReturn(mockPage);

        UserFilterDTO filter = UserFilterDTO.builder().keyword("teacher").build();
        Page<UserResponseDTO> result = adminUserService.searchUsers(filter, PageRequest.of(0, 10));

        assertNotNull(result);
        assertEquals(1, result.getTotalElements());
        assertEquals("teacher1", result.getContent().get(0).getUsername());
    }

    @Test
    @DisplayName("getUserById trả về thông tin người dùng hoặc ném ResourceNotFoundException")
    void getUserById_Success_And_NotFound() {
        when(userRepository.findById(2L)).thenReturn(Optional.of(teacherUser));
        when(userRepository.findById(999L)).thenReturn(Optional.empty());

        UserResponseDTO userDTO = adminUserService.getUserById(2L);
        assertNotNull(userDTO);
        assertEquals("teacher1", userDTO.getUsername());

        assertThrows(ResourceNotFoundException.class, () -> adminUserService.getUserById(999L));
    }

    @Test
    @DisplayName("createUser tạo mới tài khoản thành công")
    void createUser_Success() {
        AdminCreateUserDTO dto = AdminCreateUserDTO.builder()
                .username("newstudent")
                .password("Password@123")
                .fullName("Sinh Viên Mới")
                .email("student@eduquiz.vn")
                .roleName(RoleName.ROLE_STUDENT)
                .status(UserStatus.ACTIVE)
                .build();

        when(userRepository.existsByUsername("newstudent")).thenReturn(false);
        when(userRepository.existsByEmail("student@eduquiz.vn")).thenReturn(false);
        when(roleRepository.findByName(RoleName.ROLE_STUDENT)).thenReturn(Optional.of(studentRole));
        when(passwordEncoder.encode("Password@123")).thenReturn("hashedPass");
        when(userRepository.save(any(User.class))).thenAnswer(inv -> inv.getArgument(0));

        UserResponseDTO res = adminUserService.createUser(dto);

        assertNotNull(res);
        assertEquals("newstudent", res.getUsername());
        assertEquals(RoleName.ROLE_STUDENT, res.getRoleName());
        assertEquals(UserStatus.ACTIVE, res.getStatus());
    }

    @Test
    @DisplayName("createUser chặn khi tên đăng nhập hoặc email bị trùng")
    void createUser_DuplicateCheck_ThrowsException() {
        AdminCreateUserDTO dto = AdminCreateUserDTO.builder()
                .username("admin")
                .password("Pass123")
                .email("admin@eduquiz.vn")
                .build();

        when(userRepository.existsByUsername("admin")).thenReturn(true);
        assertThrows(BusinessRuleException.class, () -> adminUserService.createUser(dto));

        when(userRepository.existsByUsername("admin")).thenReturn(false);
        when(userRepository.existsByEmail("admin@eduquiz.vn")).thenReturn(true);
        assertThrows(BusinessRuleException.class, () -> adminUserService.createUser(dto));
    }

    @Test
    @DisplayName("updateUser chặn Admin tự hạ quyền quản trị viên của chính mình")
    void updateUser_AdminCannotDemoteSelf_ThrowsException() {
        when(userRepository.findById(1L)).thenReturn(Optional.of(adminUser));

        AdminUpdateUserDTO dto = AdminUpdateUserDTO.builder()
                .fullName("Admin Update")
                .email("admin@eduquiz.vn")
                .roleName(RoleName.ROLE_TEACHER) // cố tình hạ quyền
                .status(UserStatus.ACTIVE)
                .build();

        BusinessRuleException ex = assertThrows(BusinessRuleException.class, () ->
                adminUserService.updateUser(1L, dto, 1L)
        );
        assertTrue(ex.getMessage().contains("Không thể tự hạ quyền"));
    }

    @Test
    @DisplayName("updateUser chặn Admin tự khóa tài khoản của chính mình")
    void updateUser_AdminCannotLockSelf_ThrowsException() {
        when(userRepository.findById(1L)).thenReturn(Optional.of(adminUser));

        AdminUpdateUserDTO dto = AdminUpdateUserDTO.builder()
                .fullName("Admin Update")
                .email("admin@eduquiz.vn")
                .roleName(RoleName.ROLE_ADMIN)
                .status(UserStatus.LOCKED) // cố tình khóa chính mình
                .build();

        BusinessRuleException ex = assertThrows(BusinessRuleException.class, () ->
                adminUserService.updateUser(1L, dto, 1L)
        );
        assertTrue(ex.getMessage().contains("Không thể tự khóa tài khoản"));
    }

    @Test
    @DisplayName("toggleUserStatus chặn Admin tự khóa chính mình và chặn khóa super admin")
    void toggleUserStatus_SafetyChecks() {
        when(userRepository.findById(1L)).thenReturn(Optional.of(adminUser));

        // 1. Chặn tự khóa chính mình
        assertThrows(BusinessRuleException.class, () -> adminUserService.toggleUserStatus(1L, 1L));

        // 2. Chặn khóa tài khoản "admin" (kể cả khi admin khác thao tác)
        assertThrows(BusinessRuleException.class, () -> adminUserService.toggleUserStatus(1L, 99L));
    }

    @Test
    @DisplayName("toggleUserStatus chuyển đổi trạng thái ACTIVE <-> LOCKED thành công")
    void toggleUserStatus_Success() {
        when(userRepository.findById(2L)).thenReturn(Optional.of(teacherUser));

        // Khóa tài khoản
        adminUserService.toggleUserStatus(2L, 1L);
        assertEquals(UserStatus.LOCKED, teacherUser.getStatus());

        // Mở khóa tài khoản
        adminUserService.toggleUserStatus(2L, 1L);
        assertEquals(UserStatus.ACTIVE, teacherUser.getStatus());
    }

    @Test
    @DisplayName("resetPassword đặt lại mật khẩu thành công và kiểm tra độ dài")
    void resetPassword_Success_And_Validation() {
        when(userRepository.findById(2L)).thenReturn(Optional.of(teacherUser));
        when(passwordEncoder.encode("NewPass@123")).thenReturn("newHashed");

        adminUserService.resetPassword(2L, "NewPass@123");
        verify(passwordEncoder).encode("NewPass@123");
        verify(userRepository).save(teacherUser);

        // Chặn mật khẩu ngắn hơn 6 ký tự
        assertThrows(BusinessRuleException.class, () -> adminUserService.resetPassword(2L, "123"));
    }

    @Test
    @DisplayName("getSystemExams lọc theo trạng thái, từ khóa và đếm số lượt đang thi/đã nộp")
    void getSystemExams_FiltersAndCountsAttempts() {
        Subject subject = Subject.builder().id(5L).subjectName("Mạng máy tính").build();
        Exam openExam = Exam.builder()
                .id(10L)
                .title("Kiểm tra giữa kỳ")
                .subject(subject)
                .createdBy(teacherUser)
                .durationMinutes(45)
                .totalQuestions(20)
                .status(ExamStatus.PUBLISHED)
                .build();
        Exam closedExam = Exam.builder()
                .id(11L)
                .title("Thi thử cuối kỳ")
                .subject(subject)
                .createdBy(teacherUser)
                .durationMinutes(60)
                .totalQuestions(30)
                .status(ExamStatus.CLOSED)
                .build();

        when(examRepository.findAllByOrderByCreatedAtDesc()).thenReturn(List.of(openExam, closedExam));
        when(examAttemptRepository.countByExam_IdAndStatus(10L, AttemptStatus.IN_PROGRESS)).thenReturn(3L);
        when(examAttemptRepository.countByExam_IdAndStatus(10L, AttemptStatus.SUBMITTED)).thenReturn(12L);
        when(examAttemptRepository.countByExam_IdAndStatus(10L, AttemptStatus.TIMEOUT)).thenReturn(2L);
        when(examAttemptRepository.countByExam_Id(10L)).thenReturn(17L);

        List<AdminExamMonitorDTO> filtered = adminUserService.getSystemExams(ExamStatus.PUBLISHED, "giữa kỳ");

        assertEquals(1, filtered.size());
        AdminExamMonitorDTO dto = filtered.get(0);
        assertEquals(10L, dto.getId());
        assertEquals(3L, dto.getInProgressCount());
        assertEquals(14L, dto.getSubmittedCount());
        assertEquals(17L, dto.getTotalAttempts());
    }

    @Test
    @DisplayName("forceCloseExam đóng đề đang mở và chặn đóng đề đã đóng trước đó")
    void forceCloseExam_Success_And_AlreadyClosed() {
        Exam openExam = Exam.builder().id(10L).title("Đề thi số 1").status(ExamStatus.PUBLISHED).build();
        Exam closedExam = Exam.builder().id(11L).title("Đề đã đóng").status(ExamStatus.CLOSED).build();

        when(examRepository.findById(10L)).thenReturn(Optional.of(openExam));
        when(examRepository.findById(11L)).thenReturn(Optional.of(closedExam));

        adminUserService.forceCloseExam(10L);
        assertEquals(ExamStatus.CLOSED, openExam.getStatus());
        verify(examRepository).save(openExam);

        assertThrows(BusinessRuleException.class, () -> adminUserService.forceCloseExam(11L));
    }

    @Test
    @DisplayName("importUsersFromCsv hỗ trợ UTF-8 BOM, dấu ';', tạo dòng hợp lệ và bỏ qua dòng trùng")
    void importUsersFromCsv_MixedValidAndDuplicateRows() {
        String csv = "\uFEFFusername;fullName;email;role;password\n"
                + "sv_moi;Sinh Viên Mới;sv_moi@eduquiz.vn;STUDENT;\n"
                + "admin;Trùng Admin;dup@eduquiz.vn;ADMIN;secret123\n";

        MockMultipartFile file = new MockMultipartFile(
                "file", "users.csv", "text/csv", csv.getBytes(StandardCharsets.UTF_8));

        when(userRepository.existsByUsername("sv_moi")).thenReturn(false);
        when(userRepository.existsByEmail("sv_moi@eduquiz.vn")).thenReturn(false);
        when(userRepository.existsByUsername("admin")).thenReturn(true);
        when(roleRepository.findByName(RoleName.ROLE_STUDENT)).thenReturn(Optional.of(studentRole));
        when(passwordEncoder.encode("123456")).thenReturn("hashedDefault");
        when(userRepository.save(any(User.class))).thenAnswer(inv -> inv.getArgument(0));

        UserCsvImportResultDTO result = adminUserService.importUsersFromCsv(file);

        assertEquals(2, result.getTotalRows());
        assertEquals(1, result.getCreatedCount());
        assertEquals(1, result.getSkippedCount());
        assertEquals(1, result.getErrors().size());
        verify(userRepository, times(1)).save(any(User.class));
    }
}
