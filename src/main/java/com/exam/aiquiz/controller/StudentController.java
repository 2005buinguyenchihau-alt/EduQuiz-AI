package com.exam.aiquiz.controller;

import com.exam.aiquiz.config.CustomUserDetails;
import com.exam.aiquiz.dto.StudentAttemptHistoryDTO;
import com.exam.aiquiz.dto.StudentExamCardDTO;
import com.exam.aiquiz.enums.AttemptStatus;
import com.exam.aiquiz.service.StudentExamService;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;

import java.util.List;

@Controller
@RequestMapping("/student")
@PreAuthorize("hasRole('STUDENT')")
@RequiredArgsConstructor
public class StudentController {

    private final StudentExamService studentExamService;

    @GetMapping("/dashboard")
    public String dashboard(@AuthenticationPrincipal CustomUserDetails userDetails, Model model) {
        Long studentId = userDetails != null ? userDetails.getId() : null;
        String studentName = userDetails != null ? userDetails.getFullName() : "Sinh viên";

        List<StudentExamCardDTO> availableExams = studentExamService.getPublishedExamsForStudent(studentId, null, null);
        List<StudentAttemptHistoryDTO> myAttempts = studentId != null
                ? studentExamService.getStudentAttemptHistory(studentId, null)
                : List.of();

        long completedCount = myAttempts.stream()
                .filter(a -> a.getStatus() == AttemptStatus.SUBMITTED || a.getStatus() == AttemptStatus.TIMEOUT)
                .count();
        long passedCount = myAttempts.stream()
                .filter(StudentAttemptHistoryDTO::isPassed)
                .count();
        double averageScore = myAttempts.stream()
                .filter(a -> (a.getStatus() == AttemptStatus.SUBMITTED || a.getStatus() == AttemptStatus.TIMEOUT) && a.getTotalScore() != null)
                .mapToDouble(StudentAttemptHistoryDTO::getTotalScore)
                .average()
                .orElse(0.0);

        model.addAttribute("studentName", studentName);
        model.addAttribute("availableExams", availableExams);
        model.addAttribute("myAttempts", myAttempts);
        model.addAttribute("availableCount", availableExams.size());
        model.addAttribute("completedCount", completedCount);
        model.addAttribute("passedCount", passedCount);
        model.addAttribute("averageScore", Math.round(averageScore * 10.0) / 10.0);

        return "student/dashboard";
    }
}
