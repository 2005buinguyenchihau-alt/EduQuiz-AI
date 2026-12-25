package com.exam.aiquiz.controller;

import com.exam.aiquiz.config.CustomUserDetails;
import com.exam.aiquiz.dto.SubjectFormDTO;
import com.exam.aiquiz.entity.Subject;
import com.exam.aiquiz.exception.BusinessRuleException;
import com.exam.aiquiz.service.SubjectService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.util.List;

@Controller
@RequestMapping("/teacher/subjects")
@PreAuthorize("hasRole('TEACHER')")
@RequiredArgsConstructor
@Slf4j
public class TeacherSubjectController {

    private final SubjectService subjectService;

    @GetMapping
    public String listSubjects(@AuthenticationPrincipal CustomUserDetails userDetails, Model model) {
        Long teacherId = userDetails.getId();
        List<Subject> subjects = subjectService.getSubjectsByTeacher(teacherId);

        model.addAttribute("subjects", subjects);
        model.addAttribute("teacherName", userDetails.getFullName());
        return "teacher/subject/list";
    }

    @GetMapping("/create")
    public String showCreateForm(@AuthenticationPrincipal CustomUserDetails userDetails, Model model) {
        model.addAttribute("subjectForm", new SubjectFormDTO());
        model.addAttribute("isEdit", false);
        model.addAttribute("teacherName", userDetails.getFullName());
        return "teacher/subject/form";
    }

    @PostMapping("/create")
    public String createSubject(@Valid @ModelAttribute("subjectForm") SubjectFormDTO dto,
                                BindingResult bindingResult,
                                @AuthenticationPrincipal CustomUserDetails userDetails,
                                Model model,
                                RedirectAttributes redirectAttributes) {
        if (bindingResult.hasErrors()) {
            model.addAttribute("isEdit", false);
            model.addAttribute("teacherName", userDetails.getFullName());
            return "teacher/subject/form";
        }

        try {
            Subject created = subjectService.createSubject(dto, userDetails.getId());
            redirectAttributes.addFlashAttribute("successMessage",
                    "Thêm mới môn học '" + created.getSubjectName() + "' thành công!");
            return "redirect:/teacher/subjects";
        } catch (BusinessRuleException ex) {
            model.addAttribute("errorMessage", ex.getMessage());
            model.addAttribute("isEdit", false);
            model.addAttribute("teacherName", userDetails.getFullName());
            return "teacher/subject/form";
        }
    }

    @GetMapping("/{id}/edit")
    public String showEditForm(@PathVariable Long id,
                               @AuthenticationPrincipal CustomUserDetails userDetails,
                               Model model) {
        Subject subject = subjectService.getSubjectByIdAndTeacher(id, userDetails.getId());
        model.addAttribute("subjectForm", SubjectFormDTO.fromEntity(subject));
        model.addAttribute("isEdit", true);
        model.addAttribute("teacherName", userDetails.getFullName());
        return "teacher/subject/form";
    }

    @PostMapping("/{id}/edit")
    public String updateSubject(@PathVariable Long id,
                                @Valid @ModelAttribute("subjectForm") SubjectFormDTO dto,
                                BindingResult bindingResult,
                                @AuthenticationPrincipal CustomUserDetails userDetails,
                                Model model,
                                RedirectAttributes redirectAttributes) {
        if (bindingResult.hasErrors()) {
            model.addAttribute("isEdit", true);
            model.addAttribute("teacherName", userDetails.getFullName());
            return "teacher/subject/form";
        }

        try {
            Subject updated = subjectService.updateSubject(id, dto, userDetails.getId());
            redirectAttributes.addFlashAttribute("successMessage",
                    "Cập nhật môn học '" + updated.getSubjectName() + "' thành công!");
            return "redirect:/teacher/subjects";
        } catch (BusinessRuleException ex) {
            model.addAttribute("errorMessage", ex.getMessage());
            model.addAttribute("isEdit", true);
            model.addAttribute("teacherName", userDetails.getFullName());
            return "teacher/subject/form";
        }
    }

    @PostMapping("/{id}/delete")
    public String deleteSubject(@PathVariable Long id,
                                @AuthenticationPrincipal CustomUserDetails userDetails,
                                RedirectAttributes redirectAttributes) {
        try {
            subjectService.deleteSubject(id, userDetails.getId());
            redirectAttributes.addFlashAttribute("successMessage", "Xóa môn học thành công!");
        } catch (BusinessRuleException ex) {
            redirectAttributes.addFlashAttribute("errorMessage", ex.getMessage());
        }
        return "redirect:/teacher/subjects";
    }
}
