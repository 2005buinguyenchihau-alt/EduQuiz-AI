-- ====================================================================================
-- MIGRATION SCRIPT: V8__add_question_sharing.sql
-- Project: EduQuiz AI
-- Description: Bổ sung cột is_shared và chỉ mục idx_question_shared vào bảng questions phục vụ chia sẻ ngân hàng câu hỏi giữa giảng viên
-- Compatible with: MySQL 8.0+ & H2 (MODE=MySQL)
-- ====================================================================================

ALTER TABLE questions
    ADD COLUMN is_shared BOOLEAN NOT NULL DEFAULT FALSE AFTER is_active;

CREATE INDEX idx_question_shared ON questions(is_shared);
