package com.exam.aiquiz.service;

import com.exam.aiquiz.dto.*;
import com.exam.aiquiz.enums.ExamStatus;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.web.multipart.MultipartFile;

import java.util.List;

public interface AdminUserService {

    AdminDashboardStatsDTO getDashboardStats();

    Page<UserResponseDTO> searchUsers(UserFilterDTO filter, Pageable pageable);

    UserResponseDTO getUserById(Long id);

    UserResponseDTO createUser(AdminCreateUserDTO dto);

    UserResponseDTO updateUser(Long id, AdminUpdateUserDTO dto, Long currentAdminId);

    void toggleUserStatus(Long id, Long currentAdminId);

    void resetPassword(Long id, String newPassword);

    List<AdminExamMonitorDTO> getSystemExams(ExamStatus statusFilter, String keyword);

    void forceCloseExam(Long examId);

    UserCsvImportResultDTO importUsersFromCsv(MultipartFile file);
}
