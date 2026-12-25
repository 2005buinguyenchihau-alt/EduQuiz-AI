package com.exam.aiquiz.service;

import com.exam.aiquiz.dto.AiQuestionPreviewDTO;
import com.exam.aiquiz.dto.AiWeakSpotPracticeResponseDTO;
import com.exam.aiquiz.dto.ExamResultResponseDTO;
import com.exam.aiquiz.enums.DifficultyLevel;
import com.exam.aiquiz.enums.QuestionType;

import java.util.List;

public interface GeminiAiService {

    /**
     * Gọi Google Gemini API để tạo bộ câu hỏi trắc nghiệm từ văn bản đã trích xuất.
     *
     * @param extractedText   Nội dung văn bản bóc tách từ tài liệu
     * @param numQuestions    Số lượng câu hỏi cần tạo (1-20)
     * @param difficultyLevel Mức độ khó (EASY, MEDIUM, HARD)
     * @param questionType    Loại câu hỏi (SINGLE_CHOICE, MULTIPLE_CHOICE, TRUE_FALSE)
     * @return Danh sách câu hỏi DTO xem trước
     */
    List<AiQuestionPreviewDTO> generateQuestions(String extractedText,
                                                 int numQuestions,
                                                 DifficultyLevel difficultyLevel,
                                                 QuestionType questionType);

    /**
     * Phân tích các câu hỏi sinh viên làm sai trong một lượt thi đã nộp
     * và sinh bộ câu hỏi luyện tập cá nhân hóa cho đúng lỗ hổng kiến thức.
     */
    AiWeakSpotPracticeResponseDTO generateWeakSpotPractice(ExamResultResponseDTO examResult);
}
