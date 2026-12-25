package com.exam.aiquiz.controller;

import com.exam.aiquiz.config.CustomUserDetails;
import com.exam.aiquiz.dto.QuestionDetailResponseDTO;
import com.exam.aiquiz.dto.QuestionFilterDTO;
import com.exam.aiquiz.dto.QuestionFormDTO;
import com.exam.aiquiz.dto.QuestionOptionFormDTO;
import com.exam.aiquiz.dto.QuestionResponseDTO;
import com.exam.aiquiz.dto.QuestionStatsDTO;
import com.exam.aiquiz.enums.DifficultyLevel;
import com.exam.aiquiz.enums.OptionLabel;
import com.exam.aiquiz.enums.QuestionType;
import com.exam.aiquiz.exception.BusinessRuleException;
import com.exam.aiquiz.service.ChapterService;
import com.exam.aiquiz.service.QuestionService;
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

import java.util.ArrayList;
import java.util.List;

@Controller
@RequestMapping("/teacher/questions")
@PreAuthorize("hasRole('TEACHER')")
@RequiredArgsConstructor
@Slf4j
public class TeacherQuestionController {

    private final QuestionService questionService;
    private final SubjectService subjectService;
    private final ChapterService chapterService;

    @GetMapping
    public String listQuestions(@ModelAttribute("filter") QuestionFilterDTO filter,
                                @AuthenticationPrincipal CustomUserDetails userDetails,
                                Model model) {
        Long teacherId = userDetails.getId();
        Page<QuestionResponseDTO> questionsPage = questionService.searchQuestions(filter, teacherId);
        QuestionStatsDTO questionStats = questionService.getQuestionStatsByTeacher(teacherId);

        model.addAttribute("questionsPage", questionsPage);
        model.addAttribute("questionStats", questionStats != null ? questionStats : new QuestionStatsDTO());
        model.addAttribute("filter", filter != null ? filter : new QuestionFilterDTO());
        model.addAttribute("subjects", subjectService.getSubjectsByTeacher(teacherId));
        if (filter != null && filter.getSubjectId() != null) {
            model.addAttribute("chapters", chapterService.getChaptersBySubject(filter.getSubjectId(), teacherId));
        } else {
            model.addAttribute("chapters", List.of());
        }
        model.addAttribute("questionTypes", QuestionType.values());
        model.addAttribute("difficultyLevels", DifficultyLevel.values());
        model.addAttribute("teacherName", userDetails.getFullName());

        return "teacher/question/list";
    }

    @GetMapping("/create")
    public String showCreateForm(@RequestParam(value = "subjectId", required = false) Long subjectId,
                                 @RequestParam(value = "chapterId", required = false) Long chapterId,
                                 @AuthenticationPrincipal CustomUserDetails userDetails,
                                 Model model) {
        Long teacherId = userDetails.getId();

        QuestionFormDTO form = initDefaultQuestionForm();
        if (subjectId != null) {
            form.setSubjectId(subjectId);
            model.addAttribute("chapters", chapterService.getChaptersBySubject(subjectId, teacherId));
        } else {
            model.addAttribute("chapters", List.of());
        }
        if (chapterId != null) {
            form.setChapterId(chapterId);
        }

        model.addAttribute("questionForm", form);
        model.addAttribute("isEdit", false);
        populateFormData(model, teacherId);
        model.addAttribute("teacherName", userDetails.getFullName());

        return "teacher/question/form";
    }

    @PostMapping("/create")
    public String createQuestion(@Valid @ModelAttribute("questionForm") QuestionFormDTO form,
                                 BindingResult bindingResult,
                                 @AuthenticationPrincipal CustomUserDetails userDetails,
                                 RedirectAttributes redirectAttributes,
                                 Model model) {
        Long teacherId = userDetails.getId();

        if (bindingResult.hasErrors()) {
            model.addAttribute("isEdit", false);
            populateFormData(model, teacherId);
            if (form.getSubjectId() != null) {
                model.addAttribute("chapters", chapterService.getChaptersBySubject(form.getSubjectId(), teacherId));
            } else {
                model.addAttribute("chapters", List.of());
            }
            model.addAttribute("teacherName", userDetails.getFullName());
            return "teacher/question/form";
        }

        try {
            QuestionDetailResponseDTO created = questionService.createQuestion(form, teacherId);
            redirectAttributes.addFlashAttribute("successMessage", "Tạo mới câu hỏi thành công!");
            return "redirect:/teacher/questions/" + created.getId();
        } catch (BusinessRuleException ex) {
            model.addAttribute("errorMessage", ex.getMessage());
            model.addAttribute("isEdit", false);
            populateFormData(model, teacherId);
            if (form.getSubjectId() != null) {
                model.addAttribute("chapters", chapterService.getChaptersBySubject(form.getSubjectId(), teacherId));
            } else {
                model.addAttribute("chapters", List.of());
            }
            model.addAttribute("teacherName", userDetails.getFullName());
            return "teacher/question/form";
        }
    }

    @GetMapping("/{id}")
    public String showQuestionDetail(@PathVariable Long id,
                                     @AuthenticationPrincipal CustomUserDetails userDetails,
                                     Model model) {
        Long teacherId = userDetails.getId();
        QuestionDetailResponseDTO detail = questionService.getQuestionDetail(id, teacherId);

        model.addAttribute("question", detail);
        model.addAttribute("teacherName", userDetails.getFullName());

        return "teacher/question/detail";
    }

    @GetMapping("/{id}/edit")
    public String showEditForm(@PathVariable Long id,
                               @AuthenticationPrincipal CustomUserDetails userDetails,
                               Model model) {
        Long teacherId = userDetails.getId();
        QuestionFormDTO form = questionService.getQuestionForEdit(id, teacherId);

        model.addAttribute("questionForm", form);
        model.addAttribute("isEdit", true);
        populateFormData(model, teacherId);
        if (form.getSubjectId() != null) {
            model.addAttribute("chapters", chapterService.getChaptersBySubject(form.getSubjectId(), teacherId));
        } else {
            model.addAttribute("chapters", List.of());
        }
        model.addAttribute("teacherName", userDetails.getFullName());

        return "teacher/question/form";
    }

    @PostMapping("/{id}/edit")
    public String updateQuestion(@PathVariable Long id,
                                 @Valid @ModelAttribute("questionForm") QuestionFormDTO form,
                                 BindingResult bindingResult,
                                 @AuthenticationPrincipal CustomUserDetails userDetails,
                                 RedirectAttributes redirectAttributes,
                                 Model model) {
        Long teacherId = userDetails.getId();

        if (bindingResult.hasErrors()) {
            model.addAttribute("isEdit", true);
            populateFormData(model, teacherId);
            if (form.getSubjectId() != null) {
                model.addAttribute("chapters", chapterService.getChaptersBySubject(form.getSubjectId(), teacherId));
            } else {
                model.addAttribute("chapters", List.of());
            }
            model.addAttribute("teacherName", userDetails.getFullName());
            return "teacher/question/form";
        }

        try {
            questionService.updateQuestion(id, form, teacherId);
            redirectAttributes.addFlashAttribute("successMessage", "Cập nhật câu hỏi thành công!");
            return "redirect:/teacher/questions/" + id;
        } catch (BusinessRuleException ex) {
            model.addAttribute("errorMessage", ex.getMessage());
            model.addAttribute("isEdit", true);
            populateFormData(model, teacherId);
            if (form.getSubjectId() != null) {
                model.addAttribute("chapters", chapterService.getChaptersBySubject(form.getSubjectId(), teacherId));
            } else {
                model.addAttribute("chapters", List.of());
            }
            model.addAttribute("teacherName", userDetails.getFullName());
            return "teacher/question/form";
        }
    }

    @PostMapping("/{id}/delete")
    public String deleteQuestion(@PathVariable Long id,
                                 @AuthenticationPrincipal CustomUserDetails userDetails,
                                 RedirectAttributes redirectAttributes) {
        Long teacherId = userDetails.getId();
        try {
            questionService.deleteQuestion(id, teacherId);
            redirectAttributes.addFlashAttribute("successMessage", "Xóa câu hỏi thành công!");
        } catch (BusinessRuleException ex) {
            redirectAttributes.addFlashAttribute("errorMessage", ex.getMessage());
        }
        return "redirect:/teacher/questions";
    }

    @PostMapping("/{id}/toggle-status")
    public String toggleStatus(@PathVariable Long id,
                               @AuthenticationPrincipal CustomUserDetails userDetails,
                               RedirectAttributes redirectAttributes) {
        Long teacherId = userDetails.getId();
        try {
            boolean newStatus = questionService.toggleQuestionStatus(id, teacherId);
            redirectAttributes.addFlashAttribute("successMessage",
                    "Đã " + (newStatus ? "kích hoạt" : "vô hiệu hóa") + " câu hỏi thành công!");
        } catch (BusinessRuleException ex) {
            redirectAttributes.addFlashAttribute("errorMessage", ex.getMessage());
        }
        return "redirect:/teacher/questions";
    }

    @PostMapping("/{id}/clone")
    public String cloneQuestion(@PathVariable Long id,
                                @AuthenticationPrincipal CustomUserDetails userDetails,
                                RedirectAttributes redirectAttributes) {
        Long teacherId = userDetails.getId();
        QuestionDetailResponseDTO cloned = questionService.cloneQuestion(id, teacherId);
        redirectAttributes.addFlashAttribute("successMessage",
                "Đã nhân bản câu hỏi thành công! Bạn có thể cập nhật bản sao này.");
        return "redirect:/teacher/questions/" + cloned.getId() + "/edit";
    }

    // =========================================================================
    // HELPER METHODS
    // =========================================================================

    private void populateFormData(Model model, Long teacherId) {
        model.addAttribute("subjects", subjectService.getSubjectsByTeacher(teacherId));
        model.addAttribute("questionTypes", QuestionType.values());
        model.addAttribute("difficultyLevels", DifficultyLevel.values());
    }

    private QuestionFormDTO initDefaultQuestionForm() {
        List<QuestionOptionFormDTO> defaultOptions = new ArrayList<>();
        defaultOptions.add(QuestionOptionFormDTO.builder().optionLabel(OptionLabel.A).content("").isCorrect(true).build());
        defaultOptions.add(QuestionOptionFormDTO.builder().optionLabel(OptionLabel.B).content("").isCorrect(false).build());
        defaultOptions.add(QuestionOptionFormDTO.builder().optionLabel(OptionLabel.C).content("").isCorrect(false).build());
        defaultOptions.add(QuestionOptionFormDTO.builder().optionLabel(OptionLabel.D).content("").isCorrect(false).build());

        return QuestionFormDTO.builder()
                .questionType(QuestionType.SINGLE_CHOICE)
                .difficultyLevel(DifficultyLevel.MEDIUM)
                .isActive(true)
                .options(defaultOptions)
                .build();
    }
}
