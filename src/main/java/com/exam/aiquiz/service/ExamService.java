package com.exam.aiquiz.service;

import com.exam.aiquiz.dto.*;
import com.exam.aiquiz.entity.Exam;
import com.exam.aiquiz.enums.DifficultyLevel;
import org.springframework.data.domain.Page;

import java.util.List;
import java.util.Map;

public interface ExamService {

    Page<ExamSummaryDTO> searchExams(ExamFilterDTO filter, Long teacherId);

    ExamDetailResponseDTO getExamDetail(Long examId, Long teacherId);

    ExamFormDTO getExamForEdit(Long examId, Long teacherId);

    Exam createExam(ExamFormDTO dto, Long teacherId);

    Exam updateExam(Long examId, ExamFormDTO dto, Long teacherId);

    void deleteExam(Long examId, Long teacherId);

    void addManualQuestions(Long examId, List<Long> questionIds, Long teacherId);

    void removeQuestionFromExam(Long examId, Long questionId, Long teacherId);

    void generateQuestionsByMatrix(ExamMatrixRequestDTO request, Long teacherId);

    void generateVariantsByMatrix(Long examId, int variantCount, List<ExamMatrixRuleDTO> rules, Long teacherId);

    void publishExam(Long examId, Long teacherId);

    void closeExam(Long examId, Long teacherId);

    List<AvailableQuestionDTO> getAvailableQuestionsForExam(Long examId, Long chapterId, DifficultyLevel difficultyLevel, String keyword, Long teacherId);

    Map<String, Object> getMatrixAvailability(Long examId, Long teacherId);
}
