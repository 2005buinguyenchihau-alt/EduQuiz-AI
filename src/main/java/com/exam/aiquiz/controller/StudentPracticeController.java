package com.exam.aiquiz.controller;

import com.exam.aiquiz.config.CustomUserDetails;
import com.exam.aiquiz.dto.*;
import com.exam.aiquiz.enums.DifficultyLevel;
import com.exam.aiquiz.exception.BusinessRuleException;
import com.exam.aiquiz.exception.ResourceNotFoundException;
import com.exam.aiquiz.service.StudentExamService;
import com.exam.aiquiz.service.StudentPracticeService;
import com.exam.aiquiz.service.impl.StudentPracticeServiceImpl;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.util.List;
import java.util.Map;

@Controller
@RequestMapping("/student/practice")
@PreAuthorize("hasRole('STUDENT')")
@RequiredArgsConstructor
@Slf4j
public class StudentPracticeController {

    private final StudentPracticeService studentPracticeService;
    private final StudentExamService studentExamService;

    @GetMapping
    public String index(@RequestParam(required = false) Long subjectId,
                        @RequestParam(required = false) DifficultyLevel difficulty,
                        @AuthenticationPrincipal CustomUserDetails userDetails,
                        Model model,
                        RedirectAttributes redirectAttributes) {
        Long studentId = userDetails.getId();
        if (studentExamService.hasActiveInProgressAttempt(studentId)) {
            redirectAttributes.addFlashAttribute("errorMessage", StudentPracticeServiceImpl.ACTIVE_EXAM_BLOCK_MESSAGE);
            return "redirect:/student/exams";
        }

        List<PracticeSubjectOptionDTO> availableSubjects = studentPracticeService.getAvailableSubjectsForPractice();
        Long selectedSubjectId = subjectId;
        if (selectedSubjectId == null && !availableSubjects.isEmpty()) {
            selectedSubjectId = availableSubjects.get(0).getSubjectId();
        }

        List<PracticeChapterOptionDTO> chapters = List.of();
        if (selectedSubjectId != null) {
            try {
                chapters = studentPracticeService.getAvailableChaptersForSubject(selectedSubjectId, difficulty);
            } catch (ResourceNotFoundException ex) {
                model.addAttribute("errorMessage", ex.getMessage());
                selectedSubjectId = null;
            }
        }

        List<PracticeSessionSummaryDTO> history = studentPracticeService.getPracticeHistory(studentId);
        long completedPracticeCount = history.stream()
                .filter(s -> s.getStatus() == com.exam.aiquiz.enums.PracticeStatus.COMPLETED)
                .count();
        double averagePracticeScore = history.stream()
                .filter(s -> s.getStatus() == com.exam.aiquiz.enums.PracticeStatus.COMPLETED && s.getScore() != null)
                .mapToDouble(PracticeSessionSummaryDTO::getScore)
                .average()
                .orElse(0.0);

        if (!model.containsAttribute("practiceConfig")) {
            model.addAttribute("practiceConfig", PracticeConfigRequestDTO.builder()
                    .subjectId(selectedSubjectId)
                    .difficulty(difficulty)
                    .questionCount(10)
                    .build());
        }

        model.addAttribute("availableSubjects", availableSubjects);
        model.addAttribute("chapters", chapters);
        model.addAttribute("selectedSubjectId", selectedSubjectId);
        model.addAttribute("selectedDifficulty", difficulty);
        model.addAttribute("difficulties", DifficultyLevel.values());
        model.addAttribute("history", history);
        model.addAttribute("completedPracticeCount", completedPracticeCount);
        model.addAttribute("averagePracticeScore", Math.round(averagePracticeScore * 10.0) / 10.0);
        model.addAttribute("studentName", userDetails.getFullName());

        return "student/practice/index";
    }

    @GetMapping("/api/chapters")
    @ResponseBody
    public ResponseEntity<?> getAvailableChaptersApi(@RequestParam("subjectId") Long subjectId,
                                                     @RequestParam(value = "difficulty", required = false) DifficultyLevel difficulty,
                                                     @AuthenticationPrincipal CustomUserDetails userDetails) {
        if (userDetails != null && studentExamService.hasActiveInProgressAttempt(userDetails.getId())) {
            return ResponseEntity.status(HttpStatus.FORBIDDEN).body(Map.of(
                    "success", false,
                    "message", StudentPracticeServiceImpl.ACTIVE_EXAM_BLOCK_MESSAGE
            ));
        }

        try {
            List<PracticeChapterOptionDTO> chapters =
                    studentPracticeService.getAvailableChaptersForSubject(subjectId, difficulty);
            return ResponseEntity.ok(chapters);
        } catch (ResourceNotFoundException ex) {
            return ResponseEntity.status(HttpStatus.NOT_FOUND).body(Map.of(
                    "success", false,
                    "message", ex.getMessage()
            ));
        }
    }

    @PostMapping("/start")
    public String startPractice(@Valid @ModelAttribute("practiceConfig") PracticeConfigRequestDTO request,
                                BindingResult bindingResult,
                                @AuthenticationPrincipal CustomUserDetails userDetails,
                                RedirectAttributes redirectAttributes) {
        Long studentId = userDetails.getId();
        if (studentExamService.hasActiveInProgressAttempt(studentId)) {
            redirectAttributes.addFlashAttribute("errorMessage", StudentPracticeServiceImpl.ACTIVE_EXAM_BLOCK_MESSAGE);
            return "redirect:/student/exams";
        }

        if (bindingResult.hasErrors()) {
            redirectAttributes.addFlashAttribute("errorMessage", bindingResult.getAllErrors().get(0).getDefaultMessage());
            redirectAttributes.addFlashAttribute("practiceConfig", request);
            return "redirect:/student/practice";
        }

        try {
            PracticeSessionTakeDTO takeDTO = studentPracticeService.createPracticeSession(studentId, request);
            return "redirect:/student/practice/" + takeDTO.getSessionId() + "/take";
        } catch (BusinessRuleException | ResourceNotFoundException ex) {
            redirectAttributes.addFlashAttribute("errorMessage", ex.getMessage());
            redirectAttributes.addFlashAttribute("practiceConfig", request);
            if (studentExamService.hasActiveInProgressAttempt(studentId)) {
                return "redirect:/student/exams";
            }
            return "redirect:/student/practice" + (request.getSubjectId() != null ? "?subjectId=" + request.getSubjectId() : "");
        }
    }

    @GetMapping("/{sessionId}/take")
    public String takePractice(@PathVariable Long sessionId,
                               @AuthenticationPrincipal CustomUserDetails userDetails,
                               Model model,
                               RedirectAttributes redirectAttributes) {
        Long studentId = userDetails.getId();
        if (studentExamService.hasActiveInProgressAttempt(studentId)) {
            redirectAttributes.addFlashAttribute("errorMessage", StudentPracticeServiceImpl.ACTIVE_EXAM_BLOCK_MESSAGE);
            return "redirect:/student/exams";
        }

        try {
            PracticeSessionTakeDTO practiceTake = studentPracticeService.getPracticeTakeDetail(sessionId, studentId);
            model.addAttribute("practiceTake", practiceTake);
            model.addAttribute("studentName", userDetails.getFullName());
            return "student/practice/take";
        } catch (BusinessRuleException ex) {
            redirectAttributes.addFlashAttribute("errorMessage", ex.getMessage());
            if (studentExamService.hasActiveInProgressAttempt(studentId)) {
                return "redirect:/student/exams";
            }
            return "redirect:/student/practice";
        }
    }

    @PostMapping("/{sessionId}/submit")
    public String submitPractice(@PathVariable Long sessionId,
                                 @ModelAttribute PracticeSubmitRequestDTO submitRequest,
                                 @AuthenticationPrincipal CustomUserDetails userDetails,
                                 RedirectAttributes redirectAttributes) {
        Long studentId = userDetails.getId();
        if (studentExamService.hasActiveInProgressAttempt(studentId)) {
            redirectAttributes.addFlashAttribute("errorMessage", StudentPracticeServiceImpl.ACTIVE_EXAM_BLOCK_MESSAGE);
            return "redirect:/student/exams";
        }

        try {
            Map<Long, List<Long>> answers = submitRequest != null ? submitRequest.getAnswersByQuestion() : Map.of();
            PracticeSessionResultDTO result = studentPracticeService.submitPracticeSession(sessionId, studentId, answers);
            redirectAttributes.addFlashAttribute("successMessage",
                    "Hoàn thành bài tự luyện tập! Điểm số: " + result.getScore() + "/10.0 ("
                            + result.getCorrectCount() + "/" + result.getTotalQuestions() + " câu đúng).");
            return "redirect:/student/practice/" + sessionId + "/result";
        } catch (BusinessRuleException ex) {
            redirectAttributes.addFlashAttribute("errorMessage", ex.getMessage());
            if (studentExamService.hasActiveInProgressAttempt(studentId)) {
                return "redirect:/student/exams";
            }
            return "redirect:/student/practice";
        }
    }

    @GetMapping("/{sessionId}/result")
    public String viewPracticeResult(@PathVariable Long sessionId,
                                     @AuthenticationPrincipal CustomUserDetails userDetails,
                                     Model model,
                                     RedirectAttributes redirectAttributes) {
        Long studentId = userDetails.getId();
        if (studentExamService.hasActiveInProgressAttempt(studentId)) {
            redirectAttributes.addFlashAttribute("errorMessage", StudentPracticeServiceImpl.ACTIVE_EXAM_BLOCK_MESSAGE);
            return "redirect:/student/exams";
        }

        try {
            PracticeSessionResultDTO result = studentPracticeService.getPracticeResult(sessionId, studentId);
            model.addAttribute("result", result);
            model.addAttribute("studentName", userDetails.getFullName());
            return "student/practice/result";
        } catch (BusinessRuleException ex) {
            redirectAttributes.addFlashAttribute("errorMessage", ex.getMessage());
            if (studentExamService.hasActiveInProgressAttempt(studentId)) {
                return "redirect:/student/exams";
            }
            return "redirect:/student/practice/" + sessionId + "/take";
        }
    }
}
