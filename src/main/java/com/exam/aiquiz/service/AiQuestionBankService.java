package com.exam.aiquiz.service;

import com.exam.aiquiz.dto.AiSaveQuestionsRequest;

public interface AiQuestionBankService {

    /**
     * Lưu danh sách các câu hỏi do AI tạo (được giảng viên chọn) vào Ngân hàng câu hỏi.
     *
     * @param request   Dữ liệu lưu gồm subjectId, chapterId và danh sách câu hỏi xem trước
     * @param teacherId ID giảng viên thực hiện
     * @return Số lượng câu hỏi đã lưu thành công
     */
    int saveAiGeneratedQuestions(AiSaveQuestionsRequest request, Long teacherId);
}
