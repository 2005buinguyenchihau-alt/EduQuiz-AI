package com.exam.aiquiz.controller;

import com.exam.aiquiz.entity.User;
import com.exam.aiquiz.enums.RoleName;
import com.exam.aiquiz.enums.UserStatus;
import com.exam.aiquiz.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.stereotype.Controller;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.util.List;

@Controller
@RequestMapping("/admin")
@PreAuthorize("hasRole('ADMIN')")
@RequiredArgsConstructor
public class AdminController {

    private final UserRepository userRepository;

    @GetMapping("/dashboard")
    @Transactional(readOnly = true)
    public String dashboard(Model model) {
        List<User> users = userRepository.findAllByOrderByIdAsc();
        long totalUsers = users.size();
        long totalTeachers = users.stream().filter(u -> u.getRole().getName() == RoleName.ROLE_TEACHER).count();
        long totalStudents = users.stream().filter(u -> u.getRole().getName() == RoleName.ROLE_STUDENT).count();
        long lockedUsers = users.stream().filter(u -> u.getStatus() == UserStatus.LOCKED).count();

        model.addAttribute("users", users);
        model.addAttribute("totalUsers", totalUsers);
        model.addAttribute("totalTeachers", totalTeachers);
        model.addAttribute("totalStudents", totalStudents);
        model.addAttribute("lockedUsers", lockedUsers);

        return "admin/dashboard";
    }

    @PostMapping("/users/{id}/toggle-status")
    public String toggleUserStatus(@PathVariable Long id, RedirectAttributes redirectAttributes) {
        userRepository.findById(id).ifPresent(user -> {
            // Do not allow locking the super admin user
            if ("admin".equals(user.getUsername())) {
                redirectAttributes.addFlashAttribute("errorMessage", "Không thể khóa tài khoản Quản trị viên tối cao!");
                return;
            }

            if (user.getStatus() == UserStatus.ACTIVE) {
                user.setStatus(UserStatus.LOCKED);
                redirectAttributes.addFlashAttribute("successMessage", "Đã khóa tài khoản " + user.getUsername() + " thành công.");
            } else {
                user.setStatus(UserStatus.ACTIVE);
                redirectAttributes.addFlashAttribute("successMessage", "Đã mở khóa tài khoản " + user.getUsername() + " thành công.");
            }
            userRepository.save(user);
        });

        return "redirect:/admin/dashboard";
    }
}
