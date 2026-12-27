package com.exam.aiquiz.controller;

import com.exam.aiquiz.config.CustomUserDetails;
import com.exam.aiquiz.dto.AttemptStatusResponseDTO;
import com.exam.aiquiz.dto.AutoSaveAnswerRequestDTO;
import com.exam.aiquiz.dto.AutoSaveResponseDTO;
import com.exam.aiquiz.dto.ViolationReportRequestDTO;
import com.exam.aiquiz.dto.ViolationReportResponseDTO;
import com.exam.aiquiz.exception.BusinessRuleException;
import com.exam.aiquiz.service.StudentExamService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

@RestController
@RequestMapping("/api/student/attempts")
@PreAuthorize("hasRole('STUDENT')")
@RequiredArgsConstructor
@Slf4j
public class ExamAutoSaveRestController {

    private final StudentExamService studentExamService;

    @GetMapping("/{attemptId}/status")
    public ResponseEntity<AttemptStatusResponseDTO> checkAttemptStatus(
            @PathVariable Long attemptId,
            @AuthenticationPrincipal CustomUserDetails userDetails) {
        return ResponseEntity.ok(studentExamService.getAttemptStatus(attemptId, userDetails.getId()));
    }

    @PostMapping("/{attemptId}/answers")
    public ResponseEntity<?> saveAnswer(
            @PathVariable Long attemptId,
            @Valid @RequestBody AutoSaveAnswerRequestDTO request,
            BindingResult bindingResult,
            @AuthenticationPrincipal CustomUserDetails userDetails) {

        if (bindingResult.hasErrors()) {
            String errorMsg = bindingResult.getAllErrors().get(0).getDefaultMessage();
            return ResponseEntity.badRequest().body(Map.of("saved", false, "message", errorMsg));
        }

        AutoSaveResponseDTO response = studentExamService.saveAnswer(attemptId, request, userDetails.getId());
        return ResponseEntity.ok(response);
    }

    @PostMapping("/{attemptId}/violations")
    public ResponseEntity<?> reportViolation(
            @PathVariable Long attemptId,
            @Valid @RequestBody ViolationReportRequestDTO request,
            BindingResult bindingResult,
            @AuthenticationPrincipal CustomUserDetails userDetails) {

        if (bindingResult.hasErrors()) {
            String errorMsg = bindingResult.getAllErrors().get(0).getDefaultMessage();
            return ResponseEntity.badRequest().body(Map.of("recorded", false, "message", errorMsg));
        }

        ViolationReportResponseDTO response = studentExamService.recordViolation(attemptId, request, userDetails.getId());
        return ResponseEntity.ok(response);
    }

    @ExceptionHandler(BusinessRuleException.class)
    public ResponseEntity<Map<String, Object>> handleBusinessRuleException(BusinessRuleException ex) {
        log.warn("Nghiệp vụ phòng thi sinh viên phát sinh lỗi: {}", ex.getMessage());
        return ResponseEntity.status(HttpStatus.BAD_REQUEST).body(Map.of(
                "saved", false,
                "message", ex.getMessage()
        ));
    }

    @ExceptionHandler(org.springframework.security.access.AccessDeniedException.class)
    public ResponseEntity<Map<String, Object>> handleAccessDeniedException(org.springframework.security.access.AccessDeniedException ex) {
        log.warn("Truy cập trái phép lượt thi: {}", ex.getMessage());
        return ResponseEntity.status(HttpStatus.FORBIDDEN).body(Map.of(
                "saved", false,
                "message", ex.getMessage()
        ));
    }

    @ExceptionHandler(com.exam.aiquiz.exception.ResourceNotFoundException.class)
    public ResponseEntity<Map<String, Object>> handleNotFoundException(com.exam.aiquiz.exception.ResourceNotFoundException ex) {
        return ResponseEntity.status(HttpStatus.NOT_FOUND).body(Map.of(
                "saved", false,
                "message", ex.getMessage()
        ));
    }

    @ExceptionHandler(Exception.class)
    public ResponseEntity<Map<String, Object>> handleGeneralException(Exception ex) {
        log.error("Lỗi hệ thống khi tự động lưu đáp án: {}", ex.getMessage(), ex);
        return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).body(Map.of(
                "saved", false,
                "message", "Lỗi máy chủ khi lưu đáp án: " + ex.getMessage()
        ));
    }
}
