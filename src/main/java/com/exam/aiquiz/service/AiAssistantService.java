package com.exam.aiquiz.service;

import com.exam.aiquiz.enums.RoleName;

public interface AiAssistantService {

    /**
     * Gửi tin nhắn tới Trợ lý AI theo vai trò người dùng đang đăng nhập.
     *
     * @param message  Nội dung câu hỏi của người dùng
     * @param roleName Vai trò người dùng (ROLE_ADMIN, ROLE_TEACHER, ROLE_STUDENT)
     * @return Câu trả lời văn bản thuần túy từ Gemini API
     */
    String chat(String message, RoleName roleName);
}
