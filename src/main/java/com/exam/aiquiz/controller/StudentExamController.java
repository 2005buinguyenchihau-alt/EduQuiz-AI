package com.exam.aiquiz.controller;

import com.exam.aiquiz.config.CustomUserDetails;
import com.exam.aiquiz.dto.*;
import com.exam.aiquiz.enums.DifficultyLevel;
import com.exam.aiquiz.exception.BusinessRuleException;
import com.exam.aiquiz.repository.SubjectRepository;
import com.exam.aiquiz.service.StudentExamService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.util.List;

@Controller
@RequestMapping("/student")
@PreAuthorize("hasRole('STUDENT')")
@RequiredArgsConstructor
@Slf4j
public class StudentExamController {

    private final StudentExamService studentExamService;
    private final SubjectRepository subjectRepository;

    @GetMapping("/exams")
    public String listExams(@RequestParam(required = false) Long subjectId,
                            @RequestParam(required = false) String keyword,
                            @AuthenticationPrincipal CustomUserDetails userDetails,
                            Model model) {
        Long studentId = userDetails.getId();
        List<StudentExamCardDTO> exams = studentExamService.getPublishedExamsForStudent(studentId, subjectId, keyword);

        model.addAttribute("exams", exams);
        model.addAttribute("subjects", subjectRepository.findAll());
        model.addAttribute("subjectId", subjectId);
        model.addAttribute("keyword", keyword);
        model.addAttribute("studentName", userDetails.getFullName());

        return "student/exams/list";
    }

    @PostMapping("/exams/{examId}/start")
    public String startOrResumeExam(@PathVariable Long examId,
                                    @AuthenticationPrincipal CustomUserDetails userDetails,
                                    RedirectAttributes redirectAttributes) {
        try {
            ExamTakeResponseDTO takeDTO = studentExamService.startOrResumeExam(examId, userDetails.getId());
            return "redirect:/student/attempts/" + takeDTO.getAttemptId() + "/take";
        } catch (BusinessRuleException ex) {
            redirectAttributes.addFlashAttribute("errorMessage", ex.getMessage());
            return "redirect:/student/exams";
        }
    }

    @GetMapping("/attempts/{attemptId}/take")
    public String takeExam(@PathVariable Long attemptId,
                           @AuthenticationPrincipal CustomUserDetails userDetails,
                           Model model,
                           RedirectAttributes redirectAttributes) {
        try {
            ExamTakeResponseDTO takeDTO = studentExamService.getExamTakeDetail(attemptId, userDetails.getId());
            model.addAttribute("examTake", takeDTO);
            model.addAttribute("studentName", userDetails.getFullName());
            return "student/exams/take";
        } catch (BusinessRuleException ex) {
            redirectAttributes.addFlashAttribute("errorMessage", ex.getMessage());
            return "redirect:/student/exams";
        }
    }

    @PostMapping("/attempts/{attemptId}/submit")
    public String submitExam(@PathVariable Long attemptId,
                             @AuthenticationPrincipal CustomUserDetails userDetails,
                             RedirectAttributes redirectAttributes) {
        try {
            SubmitExamResponseDTO result = studentExamService.submitExam(attemptId, userDetails.getId());
            redirectAttributes.addFlashAttribute("submitResult", result);
            redirectAttributes.addFlashAttribute("successMessage",
                    "Bạn đã hoàn thành bài thi '" + result.getExamTitle() + "' với số điểm: " + result.getTotalScore() + "/10.0!");
            return "redirect:/student/attempts/" + attemptId + "/result";
        } catch (BusinessRuleException ex) {
            redirectAttributes.addFlashAttribute("errorMessage", ex.getMessage());
            return "redirect:/student/attempts/" + attemptId + "/take";
        }
    }

    @GetMapping("/attempts/{attemptId}/result")
    public String viewExamResult(@PathVariable Long attemptId,
                                 @AuthenticationPrincipal CustomUserDetails userDetails,
                                 Model model,
                                 RedirectAttributes redirectAttributes) {
        try {
            ExamResultResponseDTO result = studentExamService.getExamResult(attemptId, userDetails.getId());
            model.addAttribute("result", result);
            model.addAttribute("studentName", userDetails.getFullName());
            return "student/exams/result";
        } catch (BusinessRuleException ex) {
            redirectAttributes.addFlashAttribute("errorMessage", ex.getMessage());
            return "redirect:/student/exams";
        }
    }

    @GetMapping("/history")
    public String viewExamHistory(@RequestParam(required = false) Long subjectId,
                                  @AuthenticationPrincipal CustomUserDetails userDetails,
                                  Model model) {
        Long studentId = userDetails.getId();
        List<StudentAttemptHistoryDTO> history = studentExamService.getStudentAttemptHistory(studentId, subjectId);
        model.addAttribute("history", history);
        model.addAttribute("subjects", subjectRepository.findAll());
        model.addAttribute("selectedSubjectId", subjectId);
        model.addAttribute("studentName", userDetails.getFullName());
        return "student/exams/history";
    }

    @GetMapping("/mistakes")
    public String viewMistakeNotebook(@RequestParam(required = false) Long subjectId,
                                      @RequestParam(required = false) DifficultyLevel difficulty,
                                      @AuthenticationPrincipal CustomUserDetails userDetails,
                                      Model model) {
        Long studentId = userDetails.getId();
        StudentMistakeSummaryDTO mistakesSummary = studentExamService.getStudentMistakes(studentId, subjectId, difficulty);

        model.addAttribute("mistakesSummary", mistakesSummary);
        model.addAttribute("subjects", subjectRepository.findAll());
        model.addAttribute("selectedSubjectId", subjectId);
        model.addAttribute("selectedDifficulty", difficulty);
        model.addAttribute("difficulties", DifficultyLevel.values());
        model.addAttribute("studentName", userDetails.getFullName());
        return "student/mistakes";
    }

    @GetMapping("/analytics")
    public String viewStudentAnalytics(@RequestParam(required = false) Long subjectId,
                                       @AuthenticationPrincipal CustomUserDetails userDetails,
                                       Model model) {
        Long studentId = userDetails.getId();
        StudentAnalyticsDTO analytics = studentExamService.getStudentAnalytics(studentId, subjectId);

        model.addAttribute("analytics", analytics);
        model.addAttribute("subjects", subjectRepository.findAll());
        model.addAttribute("selectedSubjectId", subjectId);
        model.addAttribute("studentName", userDetails.getFullName());
        return "student/analytics";
    }
}
