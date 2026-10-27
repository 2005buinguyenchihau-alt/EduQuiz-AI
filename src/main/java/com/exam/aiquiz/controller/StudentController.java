package com.exam.aiquiz.controller;

import com.exam.aiquiz.config.CustomUserDetails;
import com.exam.aiquiz.enums.ExamStatus;
import com.exam.aiquiz.repository.ExamAttemptRepository;
import com.exam.aiquiz.repository.ExamRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;

@Controller
@RequestMapping("/student")
@PreAuthorize("hasRole('STUDENT')")
@RequiredArgsConstructor
public class StudentController {

    private final ExamRepository examRepository;
    private final ExamAttemptRepository examAttemptRepository;

    @GetMapping("/dashboard")
    public String dashboard(@AuthenticationPrincipal CustomUserDetails userDetails, Model model) {
        Long studentId = userDetails != null ? userDetails.getId() : null;
        String studentName = userDetails != null ? userDetails.getFullName() : "Sinh viên";

        model.addAttribute("studentName", studentName);
        model.addAttribute("availableExams", examRepository.findByStatus(ExamStatus.PUBLISHED));
        if (studentId != null) {
            model.addAttribute("myAttempts", examAttemptRepository.findByStudent_IdOrderByStartedAtDesc(studentId));
        }

        return "student/dashboard";
    }
}
