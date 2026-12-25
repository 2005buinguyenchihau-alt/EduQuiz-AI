package com.exam.aiquiz.controller;

import com.exam.aiquiz.config.CustomUserDetails;
import com.exam.aiquiz.dto.AiWeakSpotPracticeResponseDTO;
import com.exam.aiquiz.dto.ExamResultResponseDTO;
import com.exam.aiquiz.exception.BusinessRuleException;
import com.exam.aiquiz.exception.ResourceNotFoundException;
import com.exam.aiquiz.service.GeminiAiService;
import com.exam.aiquiz.service.StudentExamService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/student/attempts")
@PreAuthorize("hasRole('STUDENT')")
@RequiredArgsConstructor
@Slf4j
public class StudentAiPracticeRestController {

    private final StudentExamService studentExamService;
    private final GeminiAiService geminiAiService;

    @PostMapping(value = "/{attemptId}/ai-practice", produces = MediaType.APPLICATION_JSON_VALUE)
    public ResponseEntity<AiWeakSpotPracticeResponseDTO> generateWeakSpotPractice(
            @PathVariable Long attemptId,
            @AuthenticationPrincipal CustomUserDetails userDetails) {
        ExamResultResponseDTO examResult = studentExamService.getExamResult(attemptId, userDetails.getId());
        AiWeakSpotPracticeResponseDTO response = geminiAiService.generateWeakSpotPractice(examResult);
        return ResponseEntity.ok(response);
    }

    @ExceptionHandler(BusinessRuleException.class)
    public ResponseEntity<AiWeakSpotPracticeResponseDTO> handleBusinessRuleException(BusinessRuleException ex) {
        return ResponseEntity.status(HttpStatus.BAD_REQUEST)
                .body(AiWeakSpotPracticeResponseDTO.builder().success(false).message(ex.getMessage()).build());
    }

    @ExceptionHandler(AccessDeniedException.class)
    public ResponseEntity<AiWeakSpotPracticeResponseDTO> handleAccessDeniedException(AccessDeniedException ex) {
        return ResponseEntity.status(HttpStatus.FORBIDDEN)
                .body(AiWeakSpotPracticeResponseDTO.builder().success(false).message(ex.getMessage()).build());
    }

    @ExceptionHandler(ResourceNotFoundException.class)
    public ResponseEntity<AiWeakSpotPracticeResponseDTO> handleNotFoundException(ResourceNotFoundException ex) {
        return ResponseEntity.status(HttpStatus.NOT_FOUND)
                .body(AiWeakSpotPracticeResponseDTO.builder().success(false).message(ex.getMessage()).build());
    }

    @ExceptionHandler(Exception.class)
    public ResponseEntity<AiWeakSpotPracticeResponseDTO> handleGeneralException(Exception ex) {
        log.error("Lỗi tạo bài luyện tập điểm yếu AI: {}", ex.getMessage(), ex);
        return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                .body(AiWeakSpotPracticeResponseDTO.builder()
                        .success(false)
                        .message("Không thể tạo bộ câu hỏi luyện tập lúc này. Vui lòng thử lại sau.")
                        .build());
    }
}
