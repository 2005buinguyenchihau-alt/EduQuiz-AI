package com.exam.aiquiz.controller;

import com.exam.aiquiz.config.CustomUserDetails;
import com.exam.aiquiz.dto.AvailableQuestionDTO;
import com.exam.aiquiz.dto.ExamManualQuestionsRequestDTO;
import com.exam.aiquiz.dto.ExamMatrixRequestDTO;
import com.exam.aiquiz.enums.DifficultyLevel;
import com.exam.aiquiz.exception.BusinessRuleException;
import com.exam.aiquiz.service.ExamService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/teacher/exams")
@PreAuthorize("hasRole('TEACHER')")
@RequiredArgsConstructor
@Slf4j
public class TeacherExamRestController {

    private final ExamService examService;

    /**
     * Lấy danh sách câu hỏi khả dụng của môn học để chọn thủ công vào đề
     */
    @GetMapping("/{examId}/available-questions")
    public ResponseEntity<List<AvailableQuestionDTO>> getAvailableQuestions(
            @PathVariable Long examId,
            @RequestParam(required = false) Long chapterId,
            @RequestParam(required = false) DifficultyLevel difficultyLevel,
            @RequestParam(required = false) String keyword,
            @AuthenticationPrincipal CustomUserDetails userDetails) {

        List<AvailableQuestionDTO> list = examService.getAvailableQuestionsForExam(
                examId, chapterId, difficultyLevel, keyword, userDetails.getId()
        );
        return ResponseEntity.ok(list);
    }

    /**
     * Thêm câu hỏi thủ công vào đề thi
     */
    @PostMapping("/{examId}/manual-questions")
    public ResponseEntity<Map<String, Object>> addManualQuestions(
            @PathVariable Long examId,
            @Valid @RequestBody ExamManualQuestionsRequestDTO request,
            BindingResult bindingResult,
            @AuthenticationPrincipal CustomUserDetails userDetails) {

        if (bindingResult.hasErrors()) {
            String errorMsg = bindingResult.getAllErrors().get(0).getDefaultMessage();
            return ResponseEntity.badRequest().body(Map.of("success", false, "message", errorMsg));
        }

        examService.addManualQuestions(examId, request.getQuestionIds(), userDetails.getId());
        return ResponseEntity.ok(Map.of("success", true, "message", "Đã thêm câu hỏi vào đề thi thành công!"));
    }

    /**
     * Xóa 1 câu hỏi khỏi đề thi
     */
    @DeleteMapping("/{examId}/questions/{questionId}")
    public ResponseEntity<Map<String, Object>> removeQuestion(
            @PathVariable Long examId,
            @PathVariable Long questionId,
            @AuthenticationPrincipal CustomUserDetails userDetails) {

        examService.removeQuestionFromExam(examId, questionId, userDetails.getId());
        return ResponseEntity.ok(Map.of("success", true, "message", "Đã xóa câu hỏi khỏi đề thi thành công!"));
    }

    /**
     * Tạo câu hỏi tự động theo ma trận đề thi
     */
    @PostMapping("/{examId}/matrix-generate")
    public ResponseEntity<Map<String, Object>> generateByMatrix(
            @PathVariable Long examId,
            @Valid @RequestBody ExamMatrixRequestDTO request,
            BindingResult bindingResult,
            @AuthenticationPrincipal CustomUserDetails userDetails) {

        if (bindingResult.hasErrors()) {
            String errorMsg = bindingResult.getAllErrors().get(0).getDefaultMessage();
            return ResponseEntity.badRequest().body(Map.of("success", false, "message", errorMsg));
        }

        request.setExamId(examId);
        examService.generateQuestionsByMatrix(request, userDetails.getId());
        return ResponseEntity.ok(Map.of("success", true, "message", "Đã bốc câu hỏi theo ma trận thành công!"));
    }

    /**
     * Thống kê số lượng câu hỏi khả dụng theo chương & độ khó để hiển thị trên UI ma trận
     */
    @GetMapping("/{examId}/matrix-stats")
    public ResponseEntity<Map<String, Object>> getMatrixStats(
            @PathVariable Long examId,
            @AuthenticationPrincipal CustomUserDetails userDetails) {

        Map<String, Object> stats = examService.getMatrixAvailability(examId, userDetails.getId());
        return ResponseEntity.ok(stats);
    }

    @ExceptionHandler(BusinessRuleException.class)
    public ResponseEntity<Map<String, Object>> handleBusinessRuleException(BusinessRuleException ex) {
        log.warn("Nghiệp vụ Exam phát sinh lỗi: {}", ex.getMessage());
        return ResponseEntity.status(HttpStatus.BAD_REQUEST).body(Map.of(
                "success", false,
                "message", ex.getMessage()
        ));
    }

    @ExceptionHandler(Exception.class)
    public ResponseEntity<Map<String, Object>> handleGeneralException(Exception ex) {
        log.error("Lỗi hệ thống khi xử lý Exam: {}", ex.getMessage(), ex);
        return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).body(Map.of(
                "success", false,
                "message", "Đã xảy ra lỗi: " + ex.getMessage()
        ));
    }
}
