package com.exam.aiquiz.controller;

import com.exam.aiquiz.config.CustomUserDetails;
import com.exam.aiquiz.enums.DifficultyLevel;
import com.exam.aiquiz.enums.QuestionType;
import com.exam.aiquiz.service.PdfExtractorService;
import com.exam.aiquiz.service.SubjectService;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;

@Controller
@RequestMapping("/teacher")
@PreAuthorize("hasRole('TEACHER')")
@Slf4j
public class TeacherAiQuestionController {

    private final SubjectService subjectService;
    private final PdfExtractorService pdfExtractorService;

    public TeacherAiQuestionController(SubjectService subjectService) {
        this(subjectService, null);
    }

    @Autowired
    public TeacherAiQuestionController(SubjectService subjectService, PdfExtractorService pdfExtractorService) {
        this.subjectService = subjectService;
        this.pdfExtractorService = pdfExtractorService;
    }

    @GetMapping("/ai-generator")
    public String showAiGeneratorPage(@AuthenticationPrincipal CustomUserDetails userDetails,
                                      Model model) {
        Long teacherId = userDetails.getId();
        model.addAttribute("subjects", subjectService.getSubjectsByTeacher(teacherId));
        model.addAttribute("questionTypes", QuestionType.values());
        model.addAttribute("difficultyLevels", DifficultyLevel.values());
        model.addAttribute("teacherName", userDetails.getFullName());
        model.addAttribute("maxExtractPages", pdfExtractorService != null ? pdfExtractorService.getMaxPageRange() : 40);
        return "teacher/ai-generator";
    }
}
