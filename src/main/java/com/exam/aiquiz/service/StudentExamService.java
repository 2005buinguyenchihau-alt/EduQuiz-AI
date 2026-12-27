package com.exam.aiquiz.service;

import com.exam.aiquiz.dto.*;
import com.exam.aiquiz.enums.DifficultyLevel;

import java.util.List;

public interface StudentExamService {

    List<StudentExamCardDTO> getPublishedExamsForStudent(Long studentId, Long subjectId, String keyword);

    ExamTakeResponseDTO startOrResumeExam(Long examId, Long studentId);

    ExamTakeResponseDTO getExamTakeDetail(Long attemptId, Long studentId);

    AutoSaveResponseDTO saveAnswer(Long attemptId, AutoSaveAnswerRequestDTO request, Long studentId);

    AttemptStatusResponseDTO getAttemptStatus(Long attemptId, Long studentId);

    ViolationReportResponseDTO recordViolation(Long attemptId, ViolationReportRequestDTO request, Long studentId);

    ProctorForceSubmitResultDTO forceFinalizeAttempt(Long examId, Long attemptId, String reason);

    boolean hasActiveInProgressAttempt(Long studentId);

    SubmitExamResponseDTO submitExam(Long attemptId, Long studentId);

    ExamResultResponseDTO getExamResult(Long attemptId, Long studentId);

    List<StudentAttemptHistoryDTO> getStudentAttemptHistory(Long studentId, Long subjectId);

    ExamResultResponseDTO buildExamResultResponseDTO(com.exam.aiquiz.entity.ExamAttempt attempt);

    StudentMistakeSummaryDTO getStudentMistakes(Long studentId, Long subjectId, DifficultyLevel difficulty);

    StudentAnalyticsDTO getStudentAnalytics(Long studentId, Long subjectId);
}
