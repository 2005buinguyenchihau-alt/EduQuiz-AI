-- ====================================================================================
-- ROLLBACK SCRIPT: rollback_V6__add_shuffle_options_to_exams.sql
-- Project: EduQuiz AI
-- Description: Xóa cột shuffle_options khỏi bảng exams
-- Compatible with: MySQL 8.0+
-- ====================================================================================

ALTER TABLE exams
    DROP COLUMN shuffle_options;
