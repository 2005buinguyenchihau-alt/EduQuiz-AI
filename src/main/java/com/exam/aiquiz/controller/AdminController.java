package com.exam.aiquiz.controller;

import com.exam.aiquiz.config.CustomUserDetails;
import com.exam.aiquiz.dto.*;
import com.exam.aiquiz.enums.ExamStatus;
import com.exam.aiquiz.enums.RoleName;
import com.exam.aiquiz.enums.UserStatus;
import com.exam.aiquiz.exception.BusinessRuleException;
import com.exam.aiquiz.exception.ResourceNotFoundException;
import com.exam.aiquiz.service.AdminUserService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.nio.charset.StandardCharsets;
import java.util.List;

@Controller
@RequestMapping("/admin")
@PreAuthorize("hasRole('ADMIN')")
@RequiredArgsConstructor
@Slf4j
public class AdminController {

    private final AdminUserService adminUserService;

    @GetMapping("/dashboard")
    public String dashboard(@AuthenticationPrincipal CustomUserDetails userDetails, Model model) {
        AdminDashboardStatsDTO stats = adminUserService.getDashboardStats();

        model.addAttribute("stats", stats);
        model.addAttribute("totalUsers", stats.getTotalUsers());
        model.addAttribute("adminName", userDetails != null ? userDetails.getFullName() : "Quản trị viên");

        return "admin/dashboard";
    }

    @GetMapping("/users")
    public String listUsers(
            @ModelAttribute UserFilterDTO filter,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int size,
            @AuthenticationPrincipal CustomUserDetails userDetails,
            Model model) {

        Page<UserResponseDTO> usersPage = adminUserService.searchUsers(
                filter, PageRequest.of(page, size, Sort.by(Sort.Direction.ASC, "id")));

        model.addAttribute("usersPage", usersPage);
        model.addAttribute("filter", filter);
        model.addAttribute("roles", RoleName.values());
        model.addAttribute("statuses", UserStatus.values());
        model.addAttribute("adminName", userDetails != null ? userDetails.getFullName() : "Quản trị viên");
        model.addAttribute("currentAdminId", userDetails != null ? userDetails.getId() : null);

        return "admin/users/list";
    }

    @GetMapping("/users/create")
    public String createUserForm(Model model) {
        model.addAttribute("userForm", new AdminCreateUserDTO());
        model.addAttribute("roles", RoleName.values());
        model.addAttribute("statuses", UserStatus.values());
        model.addAttribute("isEdit", false);
        return "admin/users/form";
    }

    @PostMapping("/users/create")
    public String createUser(
            @Valid @ModelAttribute("userForm") AdminCreateUserDTO userForm,
            BindingResult bindingResult,
            Model model,
            RedirectAttributes redirectAttributes) {

        if (bindingResult.hasErrors()) {
            model.addAttribute("roles", RoleName.values());
            model.addAttribute("statuses", UserStatus.values());
            model.addAttribute("isEdit", false);
            return "admin/users/form";
        }

        try {
            UserResponseDTO created = adminUserService.createUser(userForm);
            redirectAttributes.addFlashAttribute("successMessage",
                    "Thêm mới người dùng '" + created.getUsername() + "' thành công!");
            return "redirect:/admin/users";
        } catch (BusinessRuleException ex) {
            model.addAttribute("errorMessage", ex.getMessage());
            model.addAttribute("roles", RoleName.values());
            model.addAttribute("statuses", UserStatus.values());
            model.addAttribute("isEdit", false);
            return "admin/users/form";
        }
    }

    @GetMapping("/users/{id}/edit")
    public String editUserForm(@PathVariable Long id, Model model, RedirectAttributes redirectAttributes) {
        try {
            UserResponseDTO user = adminUserService.getUserById(id);
            AdminUpdateUserDTO form = AdminUpdateUserDTO.builder()
                    .id(user.getId())
                    .username(user.getUsername())
                    .fullName(user.getFullName())
                    .email(user.getEmail())
                    .roleName(user.getRoleName())
                    .status(user.getStatus())
                    .build();

            model.addAttribute("userForm", form);
            model.addAttribute("roles", RoleName.values());
            model.addAttribute("statuses", UserStatus.values());
            model.addAttribute("isEdit", true);
            return "admin/users/form";
        } catch (ResourceNotFoundException ex) {
            redirectAttributes.addFlashAttribute("errorMessage", ex.getMessage());
            return "redirect:/admin/users";
        }
    }

    @PostMapping("/users/{id}/edit")
    public String updateUser(
            @PathVariable Long id,
            @Valid @ModelAttribute("userForm") AdminUpdateUserDTO userForm,
            BindingResult bindingResult,
            @AuthenticationPrincipal CustomUserDetails userDetails,
            Model model,
            RedirectAttributes redirectAttributes) {

        if (bindingResult.hasErrors()) {
            model.addAttribute("roles", RoleName.values());
            model.addAttribute("statuses", UserStatus.values());
            model.addAttribute("isEdit", true);
            return "admin/users/form";
        }

        try {
            Long currentAdminId = userDetails != null ? userDetails.getId() : null;
            UserResponseDTO updated = adminUserService.updateUser(id, userForm, currentAdminId);
            redirectAttributes.addFlashAttribute("successMessage",
                    "Cập nhật tài khoản '" + updated.getUsername() + "' thành công!");
            return "redirect:/admin/users";
        } catch (BusinessRuleException ex) {
            model.addAttribute("errorMessage", ex.getMessage());
            model.addAttribute("roles", RoleName.values());
            model.addAttribute("statuses", UserStatus.values());
            model.addAttribute("isEdit", true);
            return "admin/users/form";
        }
    }

    @PostMapping("/users/{id}/toggle-status")
    public String toggleUserStatus(
            @PathVariable Long id,
            @AuthenticationPrincipal CustomUserDetails userDetails,
            RedirectAttributes redirectAttributes) {

        try {
            Long currentAdminId = userDetails != null ? userDetails.getId() : null;
            adminUserService.toggleUserStatus(id, currentAdminId);
            redirectAttributes.addFlashAttribute("successMessage", "Thay đổi trạng thái tài khoản thành công!");
        } catch (BusinessRuleException ex) {
            redirectAttributes.addFlashAttribute("errorMessage", ex.getMessage());
        }

        return "redirect:/admin/users";
    }

    @PostMapping("/users/{id}/reset-password")
    public String resetPassword(
            @PathVariable Long id,
            @RequestParam String newPassword,
            RedirectAttributes redirectAttributes) {

        try {
            adminUserService.resetPassword(id, newPassword);
            redirectAttributes.addFlashAttribute("successMessage", "Đặt lại mật khẩu mới cho người dùng thành công!");
        } catch (BusinessRuleException ex) {
            redirectAttributes.addFlashAttribute("errorMessage", ex.getMessage());
        }

        return "redirect:/admin/users";
    }

    @GetMapping("/exams")
    public String monitorExams(
            @RequestParam(required = false) ExamStatus status,
            @RequestParam(required = false) String keyword,
            Model model) {
        List<AdminExamMonitorDTO> exams = adminUserService.getSystemExams(status, keyword);
        long publishedCount = exams.stream().filter(e -> e.getStatus() == ExamStatus.PUBLISHED).count();
        long inProgressTotal = exams.stream().mapToLong(AdminExamMonitorDTO::getInProgressCount).sum();

        model.addAttribute("exams", exams);
        model.addAttribute("selectedStatus", status);
        model.addAttribute("keyword", keyword);
        model.addAttribute("examStatuses", ExamStatus.values());
        model.addAttribute("publishedCount", publishedCount);
        model.addAttribute("inProgressTotal", inProgressTotal);
        return "admin/exams/list";
    }

    @PostMapping("/exams/{id}/close")
    public String forceCloseExam(@PathVariable Long id, RedirectAttributes redirectAttributes) {
        try {
            adminUserService.forceCloseExam(id);
            redirectAttributes.addFlashAttribute("successMessage", "Đã đóng khẩn cấp đề thi thành công!");
        } catch (BusinessRuleException | ResourceNotFoundException ex) {
            redirectAttributes.addFlashAttribute("errorMessage", ex.getMessage());
        }
        return "redirect:/admin/exams";
    }

    @GetMapping("/users/import/template")
    @ResponseBody
    public ResponseEntity<byte[]> downloadCsvTemplate() {
        String template = "\uFEFFusername,fullName,email,role,password\n"
                + "sv_nguyenvana,Nguyễn Văn A,sv_nguyenvana@eduquiz.local,STUDENT,123456\n"
                + "gv_tranvanb,Trần Văn B,gv_tranvanb@eduquiz.local,TEACHER,123456\n";
        byte[] bytes = template.getBytes(StandardCharsets.UTF_8);

        return ResponseEntity.ok()
                .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=\"users_import_template.csv\"")
                .contentType(new MediaType("text", "csv", StandardCharsets.UTF_8))
                .body(bytes);
    }

    @PostMapping("/users/import")
    public String importUsersFromCsv(
            @RequestParam("file") MultipartFile file,
            RedirectAttributes redirectAttributes) {
        try {
            UserCsvImportResultDTO result = adminUserService.importUsersFromCsv(file);
            redirectAttributes.addFlashAttribute("importResult", result);

            if (result.getCreatedCount() > 0 && result.getSkippedCount() == 0) {
                redirectAttributes.addFlashAttribute("successMessage",
                        "Đã nhập thành công " + result.getCreatedCount() + " tài khoản từ tệp CSV!");
            } else if (result.getCreatedCount() > 0) {
                redirectAttributes.addFlashAttribute("successMessage",
                        "Đã tạo " + result.getCreatedCount() + "/" + result.getTotalRows()
                                + " tài khoản (" + result.getSkippedCount() + " dòng bị bỏ qua).");
            } else {
                redirectAttributes.addFlashAttribute("errorMessage",
                        "Không tạo được tài khoản nào (" + result.getSkippedCount() + " dòng lỗi).");
            }
        } catch (BusinessRuleException ex) {
            redirectAttributes.addFlashAttribute("errorMessage", ex.getMessage());
        }
        return "redirect:/admin/users";
    }
}
