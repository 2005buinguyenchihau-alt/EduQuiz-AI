package com.exam.aiquiz.controller;

import com.exam.aiquiz.config.CustomUserDetails;
import com.exam.aiquiz.dto.ExamResultResponseDTO;
import com.exam.aiquiz.dto.ExamStatisticsResponseDTO;
import com.exam.aiquiz.service.ExamStatisticsService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;

@Controller
@RequestMapping("/teacher/exams")
@PreAuthorize("hasAnyRole('TEACHER', 'ADMIN')")
@RequiredArgsConstructor
@Slf4j
public class TeacherExamStatisticsController {

    private final ExamStatisticsService examStatisticsService;

    @GetMapping("/{examId}/results")
    public String viewExamResults(
            @PathVariable Long examId,
            @RequestParam(required = false) String searchStudent,
            @RequestParam(required = false, defaultValue = "false") boolean onlyViolations,
            @AuthenticationPrincipal CustomUserDetails userDetails,
            Model model) {

        boolean isAdmin = userDetails.getAuthorities().stream()
                .anyMatch(a -> a.getAuthority().equals("ROLE_ADMIN"));

        ExamStatisticsResponseDTO stats = onlyViolations
                ? examStatisticsService.getExamStatistics(examId, userDetails.getId(), isAdmin, searchStudent, true)
                : examStatisticsService.getExamStatistics(examId, userDetails.getId(), isAdmin, searchStudent);

        model.addAttribute("stats", stats);
        model.addAttribute("searchStudent", searchStudent);
        model.addAttribute("onlyViolations", onlyViolations);
        model.addAttribute("teacherName", userDetails.getFullName());

        return "teacher/exams/results";
    }

    @GetMapping("/{examId}/attempts/{attemptId}")
    public String viewStudentAttempt(
            @PathVariable Long examId,
            @PathVariable Long attemptId,
            @AuthenticationPrincipal CustomUserDetails userDetails,
            Model model) {

        boolean isAdmin = userDetails.getAuthorities().stream()
                .anyMatch(a -> a.getAuthority().equals("ROLE_ADMIN"));

        ExamResultResponseDTO result = examStatisticsService.getTeacherAttemptDetail(
                examId, attemptId, userDetails.getId(), isAdmin);

        model.addAttribute("result", result);
        model.addAttribute("examId", examId);
        model.addAttribute("teacherName", userDetails.getFullName());

        return "teacher/exams/attempt-detail";
    }

    @GetMapping("/{examId}/results/export")
    public ResponseEntity<byte[]> exportResultsCsv(
            @PathVariable Long examId,
            @AuthenticationPrincipal CustomUserDetails userDetails) {

        boolean isAdmin = userDetails.getAuthorities().stream()
                .anyMatch(a -> a.getAuthority().equals("ROLE_ADMIN"));

        byte[] csvData = examStatisticsService.exportExamResultsToCsv(
                examId, userDetails.getId(), isAdmin);

        return ResponseEntity.ok()
                .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=\"ket-qua-de-thi-" + examId + ".csv\"")
                .contentType(MediaType.parseMediaType("text/csv; charset=UTF-8"))
                .body(csvData);
    }
}
