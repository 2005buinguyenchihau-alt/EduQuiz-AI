-- ====================================================================================
-- MIGRATION SCRIPT: V6__add_shuffle_options_to_exams.sql
-- Project: EduQuiz AI
-- Description: Bổ sung cờ shuffle_options vào bảng exams để hỗ trợ đảo thứ tự đáp án
-- Compatible with: MySQL 8.0+ & H2 MODE=MySQL
-- ====================================================================================

ALTER TABLE exams
    ADD COLUMN shuffle_options BOOLEAN NOT NULL DEFAULT TRUE AFTER shuffle_questions;
