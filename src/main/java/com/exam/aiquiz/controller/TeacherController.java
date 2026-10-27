package com.exam.aiquiz.controller;

import com.exam.aiquiz.config.CustomUserDetails;
import com.exam.aiquiz.repository.ChapterRepository;
import com.exam.aiquiz.repository.ExamRepository;
import com.exam.aiquiz.repository.QuestionRepository;
import com.exam.aiquiz.repository.SubjectRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;

@Controller
@RequestMapping("/teacher")
@PreAuthorize("hasRole('TEACHER')")
@RequiredArgsConstructor
public class TeacherController {

    private final SubjectRepository subjectRepository;
    private final ChapterRepository chapterRepository;
    private final QuestionRepository questionRepository;
    private final ExamRepository examRepository;

    @GetMapping("/dashboard")
    public String dashboard(@AuthenticationPrincipal CustomUserDetails userDetails, Model model) {
        model.addAttribute("teacherName", userDetails != null ? userDetails.getFullName() : "Giảng viên");
        model.addAttribute("totalSubjects", subjectRepository.count());
        model.addAttribute("totalQuestions", questionRepository.count());
        model.addAttribute("totalExams", examRepository.count());
        model.addAttribute("subjects", subjectRepository.findAllByOrderByCreatedAtDesc());

        return "teacher/dashboard";
    }
}
