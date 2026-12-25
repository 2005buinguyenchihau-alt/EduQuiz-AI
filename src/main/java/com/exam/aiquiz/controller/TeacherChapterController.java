package com.exam.aiquiz.controller;

import com.exam.aiquiz.config.CustomUserDetails;
import com.exam.aiquiz.dto.ChapterFormDTO;
import com.exam.aiquiz.dto.ChapterResponseDTO;
import com.exam.aiquiz.entity.Chapter;
import com.exam.aiquiz.entity.Subject;
import com.exam.aiquiz.exception.BusinessRuleException;
import com.exam.aiquiz.service.ChapterService;
import com.exam.aiquiz.service.SubjectService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.util.List;

@Controller
@RequestMapping("/teacher")
@PreAuthorize("hasRole('TEACHER')")
@RequiredArgsConstructor
@Slf4j
public class TeacherChapterController {

    private final ChapterService chapterService;
    private final SubjectService subjectService;

    @GetMapping("/chapters")
    public String listChapters(@RequestParam("subjectId") Long subjectId,
                               @AuthenticationPrincipal CustomUserDetails userDetails,
                               Model model) {
        Long teacherId = userDetails.getId();
        Subject subject = subjectService.getSubjectByIdAndTeacher(subjectId, teacherId);
        List<ChapterResponseDTO> chapters = chapterService.getChaptersBySubject(subjectId, teacherId);

        model.addAttribute("subject", subject);
        model.addAttribute("chapters", chapters);
        model.addAttribute("teacherName", userDetails.getFullName());

        // Chuẩn bị form cho modal thêm mới
        ChapterFormDTO emptyForm = ChapterFormDTO.builder()
                .subjectId(subjectId)
                .chapterNumber(chapters.size() + 1)
                .build();
        model.addAttribute("chapterForm", emptyForm);

        return "teacher/chapter/list";
    }

    @PostMapping("/chapters/create")
    public String createChapter(@Valid @ModelAttribute("chapterForm") ChapterFormDTO dto,
                                BindingResult bindingResult,
                                @AuthenticationPrincipal CustomUserDetails userDetails,
                                RedirectAttributes redirectAttributes) {
        if (bindingResult.hasErrors()) {
            String firstError = bindingResult.getAllErrors().get(0).getDefaultMessage();
            redirectAttributes.addFlashAttribute("errorMessage", firstError);
            return "redirect:/teacher/chapters?subjectId=" + dto.getSubjectId();
        }

        try {
            Chapter chapter = chapterService.createChapter(dto, userDetails.getId());
            redirectAttributes.addFlashAttribute("successMessage",
                    "Thêm mới Chương " + chapter.getChapterNumber() + ": '" + chapter.getChapterTitle() + "' thành công!");
        } catch (BusinessRuleException ex) {
            redirectAttributes.addFlashAttribute("errorMessage", ex.getMessage());
        }

        return "redirect:/teacher/chapters?subjectId=" + dto.getSubjectId();
    }

    @PostMapping("/chapters/{id}/edit")
    public String updateChapter(@PathVariable Long id,
                                @Valid @ModelAttribute("chapterForm") ChapterFormDTO dto,
                                BindingResult bindingResult,
                                @AuthenticationPrincipal CustomUserDetails userDetails,
                                RedirectAttributes redirectAttributes) {
        if (bindingResult.hasErrors()) {
            String firstError = bindingResult.getAllErrors().get(0).getDefaultMessage();
            redirectAttributes.addFlashAttribute("errorMessage", firstError);
            return "redirect:/teacher/chapters?subjectId=" + dto.getSubjectId();
        }

        try {
            Chapter updated = chapterService.updateChapter(id, dto, userDetails.getId());
            redirectAttributes.addFlashAttribute("successMessage",
                    "Cập nhật Chương " + updated.getChapterNumber() + " thành công!");
        } catch (BusinessRuleException ex) {
            redirectAttributes.addFlashAttribute("errorMessage", ex.getMessage());
        }

        return "redirect:/teacher/chapters?subjectId=" + dto.getSubjectId();
    }

    @PostMapping("/chapters/{id}/delete")
    public String deleteChapter(@PathVariable Long id,
                                @RequestParam("subjectId") Long subjectId,
                                @AuthenticationPrincipal CustomUserDetails userDetails,
                                RedirectAttributes redirectAttributes) {
        try {
            chapterService.deleteChapter(id, userDetails.getId());
            redirectAttributes.addFlashAttribute("successMessage", "Xóa chương học thành công!");
        } catch (BusinessRuleException ex) {
            redirectAttributes.addFlashAttribute("errorMessage", ex.getMessage());
        }

        return "redirect:/teacher/chapters?subjectId=" + subjectId;
    }

    /**
     * REST API trả về danh sách chương học theo môn của giảng viên hiện tại.
     * Sử dụng cho việc load động dropdown trên giao diện.
     */
    @GetMapping("/api/chapters")
    @ResponseBody
    public ResponseEntity<List<ChapterResponseDTO>> getChaptersApi(@RequestParam("subjectId") Long subjectId,
                                                                   @AuthenticationPrincipal CustomUserDetails userDetails) {
        Long teacherId = userDetails.getId();
        List<ChapterResponseDTO> chapters = chapterService.getChaptersBySubject(subjectId, teacherId);
        return ResponseEntity.ok(chapters);
    }
}
