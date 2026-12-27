-- ====================================================================================
-- ROLLBACK SCRIPT: rollback_V8__add_question_sharing.sql
-- Project: EduQuiz AI
-- Description: Hoàn nguyên cột is_shared và chỉ mục idx_question_shared trên bảng questions
-- ====================================================================================

DROP INDEX idx_question_shared ON questions;

ALTER TABLE questions
    DROP COLUMN is_shared;
