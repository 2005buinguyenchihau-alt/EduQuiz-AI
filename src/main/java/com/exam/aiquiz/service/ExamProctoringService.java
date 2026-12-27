package com.exam.aiquiz.service;

import com.exam.aiquiz.dto.ExamProctoringResponseDTO;
import com.exam.aiquiz.dto.ProctorForceSubmitResultDTO;

public interface ExamProctoringService {

    ExamProctoringResponseDTO getProctoringSnapshot(
            Long examId,
            Long operatorId,
            boolean isAdmin,
            String statusFilter,
            String searchStudent);

    ProctorForceSubmitResultDTO forceSubmitAttempt(
            Long examId,
            Long attemptId,
            Long operatorId,
            boolean isAdmin,
            String reason);

    ProctorForceSubmitResultDTO forceSubmitAllExpired(
            Long examId,
            Long operatorId,
            boolean isAdmin);
}
