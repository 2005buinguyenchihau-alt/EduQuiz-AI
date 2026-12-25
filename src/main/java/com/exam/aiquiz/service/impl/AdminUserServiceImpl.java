package com.exam.aiquiz.service.impl;

import com.exam.aiquiz.dto.*;
import com.exam.aiquiz.entity.Exam;
import com.exam.aiquiz.entity.Role;
import com.exam.aiquiz.entity.User;
import com.exam.aiquiz.enums.AttemptStatus;
import com.exam.aiquiz.enums.ExamStatus;
import com.exam.aiquiz.enums.RoleName;
import com.exam.aiquiz.enums.UserStatus;
import com.exam.aiquiz.exception.BusinessRuleException;
import com.exam.aiquiz.exception.ResourceNotFoundException;
import com.exam.aiquiz.repository.*;
import com.exam.aiquiz.service.AdminUserService;
import com.exam.aiquiz.specification.UserSpecification;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;

@Service
@RequiredArgsConstructor
@Slf4j
@Transactional(readOnly = true)
public class AdminUserServiceImpl implements AdminUserService {

    private final UserRepository userRepository;
    private final RoleRepository roleRepository;
    private final SubjectRepository subjectRepository;
    private final ChapterRepository chapterRepository;
    private final QuestionRepository questionRepository;
    private final ExamRepository examRepository;
    private final ExamAttemptRepository examAttemptRepository;
    private final PasswordEncoder passwordEncoder;

    @Override
    public AdminDashboardStatsDTO getDashboardStats() {
        long totalUsers = userRepository.count();
        long totalAdmins = userRepository.countByRole_Name(RoleName.ROLE_ADMIN);
        long totalTeachers = userRepository.countByRole_Name(RoleName.ROLE_TEACHER);
        long totalStudents = userRepository.countByRole_Name(RoleName.ROLE_STUDENT);
        long lockedUsers = userRepository.countByStatus(UserStatus.LOCKED);

        long totalSubjects = subjectRepository.count();
        long totalChapters = chapterRepository.count();

        long totalQuestions = questionRepository.count();
        long aiGeneratedQuestions = questionRepository.countByIsAiGeneratedTrue();
        long manualQuestions = Math.max(0, totalQuestions - aiGeneratedQuestions);

        long totalExams = examRepository.count();
        long totalAttempts = examAttemptRepository.count();

        return AdminDashboardStatsDTO.builder()
                .totalUsers(totalUsers)
                .totalAdmins(totalAdmins)
                .totalTeachers(totalTeachers)
                .totalStudents(totalStudents)
                .lockedUsers(lockedUsers)
                .totalSubjects(totalSubjects)
                .totalChapters(totalChapters)
                .totalQuestions(totalQuestions)
                .aiGeneratedQuestions(aiGeneratedQuestions)
                .manualQuestions(manualQuestions)
                .totalExams(totalExams)
                .totalAttempts(totalAttempts)
                .build();
    }

    @Override
    public Page<UserResponseDTO> searchUsers(UserFilterDTO filter, Pageable pageable) {
        Page<User> userPage = userRepository.findAll(UserSpecification.filter(filter), pageable);
        return userPage.map(this::toResponseDTO);
    }

    @Override
    public UserResponseDTO getUserById(Long id) {
        User user = userRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Không tìm thấy người dùng với mã ID: " + id));
        return toResponseDTO(user);
    }

    @Override
    @Transactional
    public UserResponseDTO createUser(AdminCreateUserDTO dto) {
        if (userRepository.existsByUsername(dto.getUsername().trim())) {
            throw new BusinessRuleException("Tên đăng nhập '" + dto.getUsername() + "' đã tồn tại trong hệ thống!");
        }
        if (userRepository.existsByEmail(dto.getEmail().trim())) {
            throw new BusinessRuleException("Địa chỉ email '" + dto.getEmail() + "' đã được sử dụng!");
        }

        Role role = roleRepository.findByName(dto.getRoleName())
                .orElseThrow(() -> new ResourceNotFoundException("Không tìm thấy vai trò: " + dto.getRoleName()));

        User user = User.builder()
                .username(dto.getUsername().trim())
                .passwordHash(passwordEncoder.encode(dto.getPassword()))
                .fullName(dto.getFullName().trim())
                .email(dto.getEmail().trim().toLowerCase())
                .role(role)
                .status(dto.getStatus() != null ? dto.getStatus() : UserStatus.ACTIVE)
                .build();

        User savedUser = userRepository.save(user);
        log.info("Admin tạo mới tài khoản thành công: ID={}, username={}, role={}",
                savedUser.getId(), savedUser.getUsername(), savedUser.getRole().getName());

        return toResponseDTO(savedUser);
    }

    @Override
    @Transactional
    public UserResponseDTO updateUser(Long id, AdminUpdateUserDTO dto, Long currentAdminId) {
        User user = userRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Không tìm thấy người dùng với mã ID: " + id));

        // 1. Kiểm tra không cho phép tự hạ quyền của chính Admin đang thao tác
        if (currentAdminId != null && currentAdminId.equals(id)) {
            if (dto.getRoleName() != RoleName.ROLE_ADMIN) {
                throw new BusinessRuleException("Không thể tự hạ quyền quản trị viên của chính mình!");
            }
            if (dto.getStatus() == UserStatus.LOCKED) {
                throw new BusinessRuleException("Không thể tự khóa tài khoản quản trị viên của chính mình!");
            }
        }

        // 2. Kiểm tra trùng email nếu thay đổi
        String newEmail = dto.getEmail().trim().toLowerCase();
        if (!newEmail.equalsIgnoreCase(user.getEmail()) && userRepository.existsByEmail(newEmail)) {
            throw new BusinessRuleException("Địa chỉ email '" + newEmail + "' đã được sử dụng bởi tài khoản khác!");
        }

        Role role = roleRepository.findByName(dto.getRoleName())
                .orElseThrow(() -> new ResourceNotFoundException("Không tìm thấy vai trò: " + dto.getRoleName()));

        user.setFullName(dto.getFullName().trim());
        user.setEmail(newEmail);
        user.setRole(role);
        user.setStatus(dto.getStatus());

        User updatedUser = userRepository.save(user);
        log.info("Admin cập nhật tài khoản ID={}: username={}, role={}, status={}",
                updatedUser.getId(), updatedUser.getUsername(), updatedUser.getRole().getName(), updatedUser.getStatus());

        return toResponseDTO(updatedUser);
    }

    @Override
    @Transactional
    public void toggleUserStatus(Long id, Long currentAdminId) {
        User user = userRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Không tìm thấy người dùng với mã ID: " + id));

        // Chặn admin tự khóa chính mình
        if (currentAdminId != null && currentAdminId.equals(id)) {
            throw new BusinessRuleException("Không thể tự khóa tài khoản của chính mình!");
        }

        // Chặn khóa super admin
        if ("admin".equalsIgnoreCase(user.getUsername()) && user.getStatus() == UserStatus.ACTIVE) {
            throw new BusinessRuleException("Không thể khóa tài khoản Quản trị viên tối cao!");
        }

        if (user.getStatus() == UserStatus.ACTIVE) {
            user.setStatus(UserStatus.LOCKED);
            log.info("Admin ID={} đã khóa tài khoản ID={}", currentAdminId, id);
        } else {
            user.setStatus(UserStatus.ACTIVE);
            log.info("Admin ID={} đã mở khóa tài khoản ID={}", currentAdminId, id);
        }

        userRepository.save(user);
    }

    @Override
    @Transactional
    public void resetPassword(Long id, String newPassword) {
        User user = userRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Không tìm thấy người dùng với mã ID: " + id));

        if (newPassword == null || newPassword.trim().length() < 6) {
            throw new BusinessRuleException("Mật khẩu mới phải có độ dài ít nhất 6 ký tự!");
        }

        user.setPasswordHash(passwordEncoder.encode(newPassword.trim()));
        userRepository.save(user);
        log.info("Admin đã cấp lại mật khẩu cho tài khoản ID={}, username={}", id, user.getUsername());
    }

    @Override
    public List<AdminExamMonitorDTO> getSystemExams(ExamStatus statusFilter, String keyword) {
        String normalizedKeyword = keyword == null ? "" : keyword.trim().toLowerCase(Locale.ROOT);
        List<Exam> exams = examRepository.findAllByOrderByCreatedAtDesc();
        List<AdminExamMonitorDTO> result = new ArrayList<>();

        for (Exam exam : exams) {
            if (statusFilter != null && exam.getStatus() != statusFilter) {
                continue;
            }
            String subjectName = exam.getSubject() != null && exam.getSubject().getSubjectName() != null
                    ? exam.getSubject().getSubjectName()
                    : "—";
            String teacherName = exam.getCreatedBy() != null
                    ? (exam.getCreatedBy().getFullName() != null ? exam.getCreatedBy().getFullName() : exam.getCreatedBy().getUsername())
                    : "—";

            if (!normalizedKeyword.isEmpty()) {
                boolean matchesTitle = exam.getTitle() != null && exam.getTitle().toLowerCase(Locale.ROOT).contains(normalizedKeyword);
                boolean matchesSubject = subjectName.toLowerCase(Locale.ROOT).contains(normalizedKeyword);
                boolean matchesTeacher = teacherName.toLowerCase(Locale.ROOT).contains(normalizedKeyword);
                if (!matchesTitle && !matchesSubject && !matchesTeacher) {
                    continue;
                }
            }

            long inProgress = examAttemptRepository.countByExam_IdAndStatus(exam.getId(), AttemptStatus.IN_PROGRESS);
            long submitted = examAttemptRepository.countByExam_IdAndStatus(exam.getId(), AttemptStatus.SUBMITTED)
                    + examAttemptRepository.countByExam_IdAndStatus(exam.getId(), AttemptStatus.TIMEOUT);
            long totalAttempts = examAttemptRepository.countByExam_Id(exam.getId());

            result.add(new AdminExamMonitorDTO(
                    exam.getId(),
                    exam.getTitle(),
                    subjectName,
                    teacherName,
                    exam.getDurationMinutes(),
                    exam.getTotalQuestions(),
                    exam.getStartTime(),
                    exam.getEndTime(),
                    exam.getStatus(),
                    inProgress,
                    submitted,
                    totalAttempts
            ));
        }

        return result;
    }

    @Override
    @Transactional
    public void forceCloseExam(Long examId) {
        Exam exam = examRepository.findById(examId)
                .orElseThrow(() -> new ResourceNotFoundException("Không tìm thấy đề thi với mã ID: " + examId));

        if (exam.getStatus() == ExamStatus.CLOSED) {
            throw new BusinessRuleException("Đề thi '" + exam.getTitle() + "' đã ở trạng thái Đã đóng.");
        }

        exam.setStatus(ExamStatus.CLOSED);
        examRepository.save(exam);
        log.info("Admin đã đóng khẩn cấp đề thi ID={}, title={}", exam.getId(), exam.getTitle());
    }

    @Override
    @Transactional
    public UserCsvImportResultDTO importUsersFromCsv(MultipartFile file) {
        if (file == null || file.isEmpty()) {
            throw new BusinessRuleException("Vui lòng chọn tệp CSV không rỗng để nhập tài khoản!");
        }

        int totalRows = 0;
        int createdCount = 0;
        int skippedCount = 0;
        List<String> errors = new ArrayList<>();
        Set<String> seenUsernames = new HashSet<>();
        Set<String> seenEmails = new HashSet<>();

        try (BufferedReader reader = new BufferedReader(
                new InputStreamReader(file.getInputStream(), StandardCharsets.UTF_8))) {
            String rawLine;
            int lineNumber = 0;
            String delimiter = null;

            while ((rawLine = reader.readLine()) != null) {
                lineNumber++;
                if (lineNumber == 1 && rawLine.startsWith("\uFEFF")) {
                    rawLine = rawLine.substring(1);
                }
                if (rawLine.trim().isEmpty()) {
                    continue;
                }

                if (delimiter == null) {
                    delimiter = countChar(rawLine, ';') > countChar(rawLine, ',') ? ";" : ",";
                }

                String[] cols = parseCsvLine(rawLine, delimiter);
                if (lineNumber == 1 && cols.length > 0 && isHeaderCell(cols[0])) {
                    continue;
                }

                totalRows++;
                try {
                    AdminCreateUserDTO dto = buildCreateDtoFromCsvRow(cols);
                    String normalizedUsername = dto.getUsername().toLowerCase(Locale.ROOT);
                    String normalizedEmail = dto.getEmail().toLowerCase(Locale.ROOT);

                    if (!seenUsernames.add(normalizedUsername)) {
                        throw new BusinessRuleException("Tên đăng nhập '" + dto.getUsername() + "' bị trùng ngay trong tệp CSV.");
                    }
                    if (!seenEmails.add(normalizedEmail)) {
                        throw new BusinessRuleException("Email '" + dto.getEmail() + "' bị trùng ngay trong tệp CSV.");
                    }

                    createUser(dto);
                    createdCount++;
                } catch (BusinessRuleException | ResourceNotFoundException ex) {
                    skippedCount++;
                    errors.add("Dòng " + lineNumber + ": " + ex.getMessage());
                }
            }
        } catch (IOException ex) {
            throw new BusinessRuleException("Không thể đọc nội dung tệp CSV: " + ex.getMessage());
        }

        if (totalRows == 0) {
            throw new BusinessRuleException("Tệp CSV không có dòng dữ liệu tài khoản nào!");
        }

        log.info("Admin nhập CSV hoàn tất: tổng={}, tạo mới={}, bỏ qua={}", totalRows, createdCount, skippedCount);
        return new UserCsvImportResultDTO(totalRows, createdCount, skippedCount, errors);
    }

    private AdminCreateUserDTO buildCreateDtoFromCsvRow(String[] cols) {
        if (cols.length < 4) {
            throw new BusinessRuleException("Thiếu cột dữ liệu (yêu cầu tối thiểu: username,fullName,email,role).");
        }

        String username = cols[0].trim();
        String fullName = cols[1].trim();
        String email = cols[2].trim();
        String roleRaw = cols[3].trim();
        String password = cols.length >= 5 && !cols[4].trim().isEmpty() ? cols[4].trim() : "123456";

        if (username.length() < 3) {
            throw new BusinessRuleException("Tên đăng nhập '" + username + "' phải có ít nhất 3 ký tự.");
        }
        if (fullName.isEmpty()) {
            throw new BusinessRuleException("Họ và tên không được để trống.");
        }
        if (!email.contains("@") || !email.contains(".")) {
            throw new BusinessRuleException("Email '" + email + "' không đúng định dạng.");
        }
        if (password.length() < 6) {
            throw new BusinessRuleException("Mật khẩu phải có ít nhất 6 ký tự.");
        }

        AdminCreateUserDTO dto = new AdminCreateUserDTO();
        dto.setUsername(username);
        dto.setFullName(fullName);
        dto.setEmail(email);
        dto.setRoleName(parseCsvRole(roleRaw));
        dto.setPassword(password);
        dto.setStatus(UserStatus.ACTIVE);
        return dto;
    }

    private RoleName parseCsvRole(String raw) {
        String normalized = raw.trim().toUpperCase(Locale.ROOT);
        return switch (normalized) {
            case "STUDENT", "ROLE_STUDENT", "SINH_VIEN", "SV" -> RoleName.ROLE_STUDENT;
            case "TEACHER", "ROLE_TEACHER", "GIANG_VIEN", "GV" -> RoleName.ROLE_TEACHER;
            case "ADMIN", "ROLE_ADMIN", "QUAN_TRI" -> RoleName.ROLE_ADMIN;
            default -> throw new BusinessRuleException("Vai trò '" + raw + "' không hợp lệ (chỉ nhận STUDENT, TEACHER hoặc ADMIN).");
        };
    }

    private boolean isHeaderCell(String firstCol) {
        String normalized = firstCol.trim().toLowerCase(Locale.ROOT);
        return "username".equals(normalized) || "tên đăng nhập".equals(normalized) || "ten_dang_nhap".equals(normalized);
    }

    private int countChar(String text, char target) {
        int count = 0;
        for (int i = 0; i < text.length(); i++) {
            if (text.charAt(i) == target) {
                count++;
            }
        }
        return count;
    }

    private String[] parseCsvLine(String line, String delimiter) {
        String[] rawCols = line.split(delimiter, -1);
        for (int i = 0; i < rawCols.length; i++) {
            String cell = rawCols[i].trim();
            if (cell.length() >= 2 && cell.startsWith("\"") && cell.endsWith("\"")) {
                cell = cell.substring(1, cell.length() - 1).trim();
            }
            rawCols[i] = cell;
        }
        return rawCols;
    }

    private UserResponseDTO toResponseDTO(User user) {
        return UserResponseDTO.builder()
                .id(user.getId())
                .username(user.getUsername())
                .fullName(user.getFullName())
                .email(user.getEmail())
                .roleName(user.getRole().getName())
                .roleDescription(user.getRole().getDescription())
                .status(user.getStatus())
                .createdAt(user.getCreatedAt())
                .build();
    }
}
