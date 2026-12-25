package com.exam.aiquiz.controller;

import com.exam.aiquiz.config.CustomUserDetails;
import com.exam.aiquiz.dto.ExamDetailResponseDTO;
import com.exam.aiquiz.dto.ExamFilterDTO;
import com.exam.aiquiz.dto.ExamFormDTO;
import com.exam.aiquiz.dto.ExamSummaryDTO;
import com.exam.aiquiz.entity.Exam;
import com.exam.aiquiz.enums.DifficultyLevel;
import com.exam.aiquiz.enums.ExamStatus;
import com.exam.aiquiz.exception.BusinessRuleException;
import com.exam.aiquiz.service.ChapterService;
import com.exam.aiquiz.service.ExamService;
import com.exam.aiquiz.service.SubjectService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Page;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

@Controller
@RequestMapping("/teacher/exams")
@PreAuthorize("hasRole('TEACHER')")
@RequiredArgsConstructor
@Slf4j
public class TeacherExamController {

    private final ExamService examService;
    private final SubjectService subjectService;
    private final ChapterService chapterService;

    @GetMapping
    public String listExams(@ModelAttribute("filter") ExamFilterDTO filter,
                            @AuthenticationPrincipal CustomUserDetails userDetails,
                            Model model) {
        Long teacherId = userDetails.getId();
        Page<ExamSummaryDTO> examsPage = examService.searchExams(filter, teacherId);

        model.addAttribute("examsPage", examsPage);
        model.addAttribute("filter", filter != null ? filter : new ExamFilterDTO());
        model.addAttribute("subjects", subjectService.getSubjectsByTeacher(teacherId));
        model.addAttribute("statuses", ExamStatus.values());
        model.addAttribute("teacherName", userDetails.getFullName());

        return "teacher/exams/list";
    }

    @GetMapping("/create")
    public String showCreateForm(@AuthenticationPrincipal CustomUserDetails userDetails,
                                 Model model) {
        Long teacherId = userDetails.getId();
        model.addAttribute("examForm", ExamFormDTO.builder().build());
        model.addAttribute("subjects", subjectService.getSubjectsByTeacher(teacherId));
        model.addAttribute("isEdit", false);
        model.addAttribute("teacherName", userDetails.getFullName());
        return "teacher/exams/form";
    }

    @PostMapping("/create")
    public String createExam(@Valid @ModelAttribute("examForm") ExamFormDTO dto,
                             BindingResult bindingResult,
                             @AuthenticationPrincipal CustomUserDetails userDetails,
                             Model model,
                             RedirectAttributes redirectAttributes) {
        Long teacherId = userDetails.getId();
        if (bindingResult.hasErrors()) {
            model.addAttribute("subjects", subjectService.getSubjectsByTeacher(teacherId));
            model.addAttribute("isEdit", false);
            model.addAttribute("teacherName", userDetails.getFullName());
            return "teacher/exams/form";
        }

        try {
            Exam created = examService.createExam(dto, teacherId);
            redirectAttributes.addFlashAttribute("successMessage",
                    "Khởi tạo đề thi '" + created.getTitle() + "' thành công! Hãy thêm câu hỏi vào đề.");
            return "redirect:/teacher/exams/" + created.getId();
        } catch (BusinessRuleException ex) {
            model.addAttribute("errorMessage", ex.getMessage());
            model.addAttribute("subjects", subjectService.getSubjectsByTeacher(teacherId));
            model.addAttribute("isEdit", false);
            model.addAttribute("teacherName", userDetails.getFullName());
            return "teacher/exams/form";
        }
    }

    @GetMapping("/{id}/edit")
    public String showEditForm(@PathVariable Long id,
                               @AuthenticationPrincipal CustomUserDetails userDetails,
                               Model model,
                               RedirectAttributes redirectAttributes) {
        Long teacherId = userDetails.getId();
        try {
            ExamFormDTO dto = examService.getExamForEdit(id, teacherId);
            model.addAttribute("examForm", dto);
            model.addAttribute("subjects", subjectService.getSubjectsByTeacher(teacherId));
            model.addAttribute("isEdit", true);
            model.addAttribute("teacherName", userDetails.getFullName());
            return "teacher/exams/form";
        } catch (BusinessRuleException ex) {
            redirectAttributes.addFlashAttribute("errorMessage", ex.getMessage());
            return "redirect:/teacher/exams/" + id;
        }
    }

    @PostMapping("/{id}/edit")
    public String updateExam(@PathVariable Long id,
                             @Valid @ModelAttribute("examForm") ExamFormDTO dto,
                             BindingResult bindingResult,
                             @AuthenticationPrincipal CustomUserDetails userDetails,
                             Model model,
                             RedirectAttributes redirectAttributes) {
        Long teacherId = userDetails.getId();
        if (bindingResult.hasErrors()) {
            model.addAttribute("subjects", subjectService.getSubjectsByTeacher(teacherId));
            model.addAttribute("isEdit", true);
            model.addAttribute("teacherName", userDetails.getFullName());
            return "teacher/exams/form";
        }

        try {
            Exam updated = examService.updateExam(id, dto, teacherId);
            redirectAttributes.addFlashAttribute("successMessage",
                    "Cập nhật đề thi '" + updated.getTitle() + "' thành công!");
            return "redirect:/teacher/exams/" + id;
        } catch (BusinessRuleException ex) {
            model.addAttribute("errorMessage", ex.getMessage());
            model.addAttribute("subjects", subjectService.getSubjectsByTeacher(teacherId));
            model.addAttribute("isEdit", true);
            model.addAttribute("teacherName", userDetails.getFullName());
            return "teacher/exams/form";
        }
    }

    @GetMapping("/{id}")
    public String showExamDetail(@PathVariable Long id,
                                 @AuthenticationPrincipal CustomUserDetails userDetails,
                                 Model model) {
        Long teacherId = userDetails.getId();
        ExamDetailResponseDTO exam = examService.getExamDetail(id, teacherId);

        model.addAttribute("exam", exam);
        model.addAttribute("chapters", chapterService.getChaptersBySubject(exam.getSubjectId(), teacherId));
        model.addAttribute("difficultyLevels", DifficultyLevel.values());
        model.addAttribute("teacherName", userDetails.getFullName());

        return "teacher/exams/detail";
    }

    @PostMapping("/{id}/publish")
    public String publishExam(@PathVariable Long id,
                              @AuthenticationPrincipal CustomUserDetails userDetails,
                              RedirectAttributes redirectAttributes) {
        try {
            examService.publishExam(id, userDetails.getId());
            redirectAttributes.addFlashAttribute("successMessage", "Phát hành đề thi thành công! Sinh viên hiện đã có thể tham gia thi.");
        } catch (BusinessRuleException ex) {
            redirectAttributes.addFlashAttribute("errorMessage", ex.getMessage());
        }
        return "redirect:/teacher/exams/" + id;
    }

    @PostMapping("/{id}/close")
    public String closeExam(@PathVariable Long id,
                            @AuthenticationPrincipal CustomUserDetails userDetails,
                            RedirectAttributes redirectAttributes) {
        try {
            examService.closeExam(id, userDetails.getId());
            redirectAttributes.addFlashAttribute("successMessage", "Đã đóng đề thi thành công! Sinh viên không thể vào thi nữa.");
        } catch (BusinessRuleException ex) {
            redirectAttributes.addFlashAttribute("errorMessage", ex.getMessage());
        }
        return "redirect:/teacher/exams/" + id;
    }

    @PostMapping("/{id}/delete")
    public String deleteExam(@PathVariable Long id,
                             @AuthenticationPrincipal CustomUserDetails userDetails,
                             RedirectAttributes redirectAttributes) {
        try {
            examService.deleteExam(id, userDetails.getId());
            redirectAttributes.addFlashAttribute("successMessage", "Xóa đề thi thành công!");
        } catch (BusinessRuleException ex) {
            redirectAttributes.addFlashAttribute("errorMessage", ex.getMessage());
        }
        return "redirect:/teacher/exams";
    }
}
