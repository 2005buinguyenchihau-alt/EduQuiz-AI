package com.exam.aiquiz.controller;

import com.exam.aiquiz.config.CustomUserDetails;
import com.exam.aiquiz.dto.AiQuestionGenerateRequest;
import com.exam.aiquiz.dto.AiQuestionPreviewDTO;
import com.exam.aiquiz.dto.AiSaveQuestionsRequest;
import com.exam.aiquiz.entity.Chapter;
import com.exam.aiquiz.entity.Subject;
import com.exam.aiquiz.exception.BusinessRuleException;
import com.exam.aiquiz.service.AiQuestionBankService;
import com.exam.aiquiz.service.ChapterService;
import com.exam.aiquiz.service.GeminiAiService;
import com.exam.aiquiz.service.PdfExtractorService;
import com.exam.aiquiz.service.SubjectService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.*;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/teacher/ai")
@PreAuthorize("hasRole('TEACHER')")
@RequiredArgsConstructor
@Slf4j
public class AiGenerationRestController {

    private final PdfExtractorService pdfExtractorService;
    private final GeminiAiService geminiAiService;
    private final AiQuestionBankService aiQuestionBankService;
    private final SubjectService subjectService;
    private final ChapterService chapterService;

    /**
     * Bóc tách PDF và gọi Gemini API để sinh câu hỏi xem trước
     */
    @PostMapping(value = "/generate", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public ResponseEntity<Map<String, Object>> generateQuestions(
            @Valid @ModelAttribute AiQuestionGenerateRequest request,
            BindingResult bindingResult,
            @AuthenticationPrincipal CustomUserDetails userDetails) {

        if (bindingResult.hasErrors()) {
            String firstError = bindingResult.getAllErrors().get(0).getDefaultMessage();
            return ResponseEntity.badRequest().body(Map.of("success", false, "message", firstError));
        }

        if (request.getFile() == null || request.getFile().isEmpty()) {
            return ResponseEntity.badRequest().body(Map.of("success", false, "message", "Vui lòng chọn tệp tin PDF cần bóc tách!"));
        }

        Long teacherId = userDetails.getId();

        // Kiểm tra quyền sở hữu IDOR
        Subject subject = subjectService.getSubjectByIdAndTeacher(request.getSubjectId(), teacherId);
        Chapter chapter = chapterService.getChapterByIdAndTeacher(request.getChapterId(), teacherId);

        if (!chapter.getSubject().getId().equals(subject.getId())) {
            throw new BusinessRuleException("Chương '" + chapter.getChapterTitle()
                    + "' không thuộc môn học '" + subject.getSubjectName() + "'!");
        }

        // 1. Trích xuất văn bản từ PDF
        String extractedText = pdfExtractorService.extractText(
                request.getFile(),
                request.getStartPage(),
                request.getEndPage()
        );

        // 2. Gọi Gemini AI sinh câu hỏi
        List<AiQuestionPreviewDTO> generatedQuestions = geminiAiService.generateQuestions(
                extractedText,
                request.getNumQuestions(),
                request.getDifficultyLevel(),
                request.getQuestionType()
        );

        Map<String, Object> response = new HashMap<>();
        response.put("success", true);
        response.put("data", generatedQuestions);
        response.put("totalGenerated", generatedQuestions.size());
        response.put("message", "Đã tạo thành công " + generatedQuestions.size() + " câu hỏi từ tài liệu PDF!");

        return ResponseEntity.ok(response);
    }

    /**
     * Lưu danh sách câu hỏi đã được giáo viên duyệt/sửa vào Ngân hàng câu hỏi
     */
    @PostMapping(value = "/save", consumes = MediaType.APPLICATION_JSON_VALUE)
    public ResponseEntity<Map<String, Object>> saveQuestions(
            @Valid @RequestBody AiSaveQuestionsRequest request,
            BindingResult bindingResult,
            @AuthenticationPrincipal CustomUserDetails userDetails) {

        if (bindingResult.hasErrors()) {
            String firstError = bindingResult.getAllErrors().get(0).getDefaultMessage();
            return ResponseEntity.badRequest().body(Map.of("success", false, "message", firstError));
        }

        Long teacherId = userDetails.getId();
        int savedCount = aiQuestionBankService.saveAiGeneratedQuestions(request, teacherId);

        Map<String, Object> response = new HashMap<>();
        response.put("success", true);
        response.put("savedCount", savedCount);
        response.put("message", "Đã lưu thành công " + savedCount + " câu hỏi vào Ngân hàng câu hỏi!");
        response.put("redirectUrl", "/teacher/questions?subjectId=" + request.getSubjectId() + "&chapterId=" + request.getChapterId());

        return ResponseEntity.ok(response);
    }

    @ExceptionHandler(BusinessRuleException.class)
    public ResponseEntity<Map<String, Object>> handleBusinessRuleException(BusinessRuleException ex) {
        log.warn("Nghiệp vụ AI phát sinh lỗi: {}", ex.getMessage());
        return ResponseEntity.status(HttpStatus.BAD_REQUEST).body(Map.of(
                "success", false,
                "message", ex.getMessage()
        ));
    }

    @ExceptionHandler(Exception.class)
    public ResponseEntity<Map<String, Object>> handleGeneralException(Exception ex) {
        log.error("Lỗi hệ thống khi xử lý AI: {}", ex.getMessage(), ex);
        return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).body(Map.of(
                "success", false,
                "message", "Đã xảy ra lỗi trong quá trình xử lý: " + ex.getMessage()
        ));
    }
}
