-- ====================================================================================
-- ROLLBACK SCRIPT: rollback_V7__add_exam_variants.sql
-- Project: EduQuiz AI
-- Description: Hoàn nguyên bảng exam_variants, exam_variant_questions và cột variant_id
-- Compatible with: MySQL 8.0+
-- ====================================================================================

ALTER TABLE exam_attempts DROP FOREIGN KEY fk_attempt_variant;

DROP INDEX idx_attempt_variant ON exam_attempts;

ALTER TABLE exam_attempts DROP COLUMN variant_id;

DROP TABLE IF EXISTS exam_variant_questions;

DROP TABLE IF EXISTS exam_variants;
