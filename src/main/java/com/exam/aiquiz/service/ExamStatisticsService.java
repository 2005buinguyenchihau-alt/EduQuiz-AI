package com.exam.aiquiz.service;

import com.exam.aiquiz.dto.ExamResultResponseDTO;
import com.exam.aiquiz.dto.ExamStatisticsResponseDTO;

public interface ExamStatisticsService {

    ExamStatisticsResponseDTO getExamStatistics(Long examId, Long teacherId, boolean isAdmin, String searchStudent);

    default ExamStatisticsResponseDTO getExamStatistics(
            Long examId, Long teacherId, boolean isAdmin, String searchStudent, boolean onlyViolations) {
        return getExamStatistics(examId, teacherId, isAdmin, searchStudent);
    }

    ExamResultResponseDTO getTeacherAttemptDetail(Long examId, Long attemptId, Long teacherId, boolean isAdmin);

    byte[] exportExamResultsToCsv(Long examId, Long teacherId, boolean isAdmin);
}
