package com.exam.aiquiz.config;

import com.exam.aiquiz.entity.Role;
import com.exam.aiquiz.entity.User;
import com.exam.aiquiz.enums.RoleName;
import com.exam.aiquiz.enums.UserStatus;
import com.exam.aiquiz.repository.RoleRepository;
import com.exam.aiquiz.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.CommandLineRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

@Component
@RequiredArgsConstructor
@Slf4j
public class DataSeeder implements CommandLineRunner {

    private final RoleRepository roleRepository;
    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;

    @Override
    @Transactional
    public void run(String... args) {
        log.info("Khởi chạy DataSeeder: Kiểm tra và khởi tạo dữ liệu mẫu phân quyền...");

        // 1. Khởi tạo 3 vai trò
        Role adminRole = getOrCreateRole(RoleName.ROLE_ADMIN, "Quản trị viên toàn quyền hệ thống");
        Role teacherRole = getOrCreateRole(RoleName.ROLE_TEACHER, "Giảng viên quản lý môn học, câu hỏi, đề thi");
        Role studentRole = getOrCreateRole(RoleName.ROLE_STUDENT, "Sinh viên tham gia thi trực tuyến");

        // 2. Khởi tạo tài khoản Quản trị viên mẫu
        createUserIfNotExists(
                "admin",
                "Admin@123",
                "Quản Trị Viên Hệ Thống",
                "admin@eduquiz.vn",
                adminRole,
                UserStatus.ACTIVE
        );

        // 3. Khởi tạo tài khoản Giảng viên mẫu
        createUserIfNotExists(
                "teacher",
                "Teacher@123",
                "ThS. Nguyễn Văn Giảng",
                "teacher@eduquiz.vn",
                teacherRole,
                UserStatus.ACTIVE
        );

        // 4. Khởi tạo 2 tài khoản Sinh viên mẫu
        createUserIfNotExists(
                "student1",
                "Student@123",
                "Trần Văn Sinh Viên 1",
                "student1@eduquiz.vn",
                studentRole,
                UserStatus.ACTIVE
        );

        createUserIfNotExists(
                "student2",
                "Student@123",
                "Lê Thị Sinh Viên 2",
                "student2@eduquiz.vn",
                studentRole,
                UserStatus.ACTIVE
        );

        // 5. Khởi tạo 1 tài khoản Bị Khóa để kiểm thử và demo trạng thái LOCKED
        createUserIfNotExists(
                "locked_user",
                "Locked@123",
                "Tài Khoản Thử Nghiệm Bị Khóa",
                "locked@eduquiz.vn",
                studentRole,
                UserStatus.LOCKED
        );

        log.info("DataSeeder hoàn tất: Đã sẵn sàng các tài khoản mẫu (admin, teacher, student1, student2, locked_user).");
    }

    private Role getOrCreateRole(RoleName name, String description) {
        return roleRepository.findByName(name).orElseGet(() -> {
            log.info("Tạo mới vai trò: {}", name);
            return roleRepository.save(new Role(name, description));
        });
    }

    private void createUserIfNotExists(String username, String rawPassword, String fullName, String email, Role role, UserStatus status) {
        if (!userRepository.existsByUsername(username)) {
            log.info("Tạo mới tài khoản mẫu: {} (Vai trò: {})", username, role.getName());
            userRepository.save(User.builder()
                    .username(username)
                    .passwordHash(passwordEncoder.encode(rawPassword))
                    .fullName(fullName)
                    .email(email)
                    .role(role)
                    .status(status)
                    .build());
        }
    }
}
