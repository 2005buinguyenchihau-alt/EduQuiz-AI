package com.exam.aiquiz.controller;

import com.exam.aiquiz.config.CustomUserDetails;
import com.exam.aiquiz.dto.ExamProctoringResponseDTO;
import com.exam.aiquiz.dto.ProctorForceSubmitResultDTO;
import com.exam.aiquiz.exception.BusinessRuleException;
import com.exam.aiquiz.exception.ResourceNotFoundException;
import com.exam.aiquiz.service.ExamProctoringService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

@Controller
@PreAuthorize("hasAnyRole('TEACHER', 'ADMIN')")
@RequiredArgsConstructor
@Slf4j
public class TeacherExamProctoringController {

    private final ExamProctoringService examProctoringService;

    @GetMapping("/teacher/exams/{examId}/monitor")
    public String viewLiveProctoring(
            @PathVariable Long examId,
            @RequestParam(required = false, defaultValue = "ALL") String statusFilter,
            @RequestParam(required = false) String searchStudent,
            @AuthenticationPrincipal CustomUserDetails userDetails,
            Model model) {

        boolean isAdmin = isAdmin(userDetails);
        ExamProctoringResponseDTO snapshot = examProctoringService.getProctoringSnapshot(
                examId, userDetails.getId(), isAdmin, statusFilter, searchStudent);

        model.addAttribute("snapshot", snapshot);
        model.addAttribute("statusFilter", statusFilter);
        model.addAttribute("searchStudent", searchStudent);
        model.addAttribute("teacherName", userDetails.getFullName());
        return "teacher/exams/monitor";
    }

    @GetMapping(value = "/api/teacher/exams/{examId}/proctoring", produces = MediaType.APPLICATION_JSON_VALUE)
    @ResponseBody
    public ResponseEntity<ExamProctoringResponseDTO> fetchProctoringSnapshot(
            @PathVariable Long examId,
            @RequestParam(required = false, defaultValue = "ALL") String statusFilter,
            @RequestParam(required = false) String searchStudent,
            @AuthenticationPrincipal CustomUserDetails userDetails) {

        boolean isAdmin = isAdmin(userDetails);
        ExamProctoringResponseDTO snapshot = examProctoringService.getProctoringSnapshot(
                examId, userDetails.getId(), isAdmin, statusFilter, searchStudent);
        return ResponseEntity.ok(snapshot);
    }

    @PostMapping(value = "/api/teacher/exams/{examId}/proctoring/attempts/{attemptId}/force-submit",
            produces = MediaType.APPLICATION_JSON_VALUE)
    @ResponseBody
    public ResponseEntity<?> forceSubmitAttempt(
            @PathVariable Long examId,
            @PathVariable Long attemptId,
            @RequestBody(required = false) Map<String, String> payload,
            @AuthenticationPrincipal CustomUserDetails userDetails) {

        boolean isAdmin = isAdmin(userDetails);
        String reason = payload != null ? payload.get("reason") : null;
        try {
            ProctorForceSubmitResultDTO result = examProctoringService.forceSubmitAttempt(
                    examId, attemptId, userDetails.getId(), isAdmin, reason);
            return ResponseEntity.ok(result);
        } catch (BusinessRuleException ex) {
            return ResponseEntity.status(HttpStatus.BAD_REQUEST)
                    .body(ProctorForceSubmitResultDTO.builder().success(false).message(ex.getMessage()).build());
        } catch (AccessDeniedException ex) {
            return ResponseEntity.status(HttpStatus.FORBIDDEN)
                    .body(ProctorForceSubmitResultDTO.builder().success(false).message(ex.getMessage()).build());
        } catch (ResourceNotFoundException ex) {
            return ResponseEntity.status(HttpStatus.NOT_FOUND)
                    .body(ProctorForceSubmitResultDTO.builder().success(false).message(ex.getMessage()).build());
        }
    }

    @PostMapping(value = "/api/teacher/exams/{examId}/proctoring/force-submit-expired",
            produces = MediaType.APPLICATION_JSON_VALUE)
    @ResponseBody
    public ResponseEntity<?> forceSubmitExpired(
            @PathVariable Long examId,
            @AuthenticationPrincipal CustomUserDetails userDetails) {

        boolean isAdmin = isAdmin(userDetails);
        try {
            ProctorForceSubmitResultDTO result = examProctoringService.forceSubmitAllExpired(
                    examId, userDetails.getId(), isAdmin);
            return ResponseEntity.ok(result);
        } catch (BusinessRuleException ex) {
            return ResponseEntity.status(HttpStatus.BAD_REQUEST)
                    .body(ProctorForceSubmitResultDTO.builder().success(false).message(ex.getMessage()).build());
        } catch (AccessDeniedException ex) {
            return ResponseEntity.status(HttpStatus.FORBIDDEN)
                    .body(ProctorForceSubmitResultDTO.builder().success(false).message(ex.getMessage()).build());
        } catch (ResourceNotFoundException ex) {
            return ResponseEntity.status(HttpStatus.NOT_FOUND)
                    .body(ProctorForceSubmitResultDTO.builder().success(false).message(ex.getMessage()).build());
        }
    }

    private boolean isAdmin(CustomUserDetails userDetails) {
        return userDetails != null && userDetails.getAuthorities().stream()
                .anyMatch(a -> "ROLE_ADMIN".equals(a.getAuthority()));
    }
}
