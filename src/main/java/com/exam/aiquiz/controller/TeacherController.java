package com.exam.aiquiz.controller;

import com.exam.aiquiz.config.CustomUserDetails;
import com.exam.aiquiz.dto.ExamFilterDTO;
import com.exam.aiquiz.dto.ExamSummaryDTO;
import com.exam.aiquiz.dto.QuestionStatsDTO;
import com.exam.aiquiz.repository.ExamRepository;
import com.exam.aiquiz.service.ExamService;
import com.exam.aiquiz.service.QuestionService;
import com.exam.aiquiz.service.SubjectService;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;

import java.util.List;

@Controller
@RequestMapping("/teacher")
@PreAuthorize("hasRole('TEACHER')")
@RequiredArgsConstructor
public class TeacherController {

    private final SubjectService subjectService;
    private final QuestionService questionService;
    private final ExamRepository examRepository;
    private final ExamService examService;

    @GetMapping("/dashboard")
    public String dashboard(@AuthenticationPrincipal CustomUserDetails userDetails, Model model) {
        Long teacherId = userDetails != null ? userDetails.getId() : null;
        model.addAttribute("teacherName", userDetails != null ? userDetails.getFullName() : "Giảng viên");
        model.addAttribute("totalSubjects", subjectService.countSubjectsByTeacher(teacherId));
        model.addAttribute("totalQuestions", questionService.countQuestionsByTeacher(teacherId));
        QuestionStatsDTO qStats = questionService.getQuestionStatsByTeacher(teacherId);
        model.addAttribute("aiQuestionsCount", qStats != null ? qStats.getAiGeneratedQuestions() : 0L);
        model.addAttribute("totalExams", teacherId != null
                ? examRepository.countByCreatedBy_Id(teacherId)
                : examRepository.count());

        ExamFilterDTO recentFilter = new ExamFilterDTO();
        recentFilter.setPage(0);
        recentFilter.setSize(5);
        List<ExamSummaryDTO> recentExams = examService.searchExams(recentFilter, teacherId).getContent();

        model.addAttribute("recentExams", recentExams);
        model.addAttribute("subjects", subjectService.getSubjectsByTeacher(teacherId));

        return "teacher/dashboard";
    }
}
