-- ====================================================================================
-- ROLLBACK SCRIPT: rollback_V3__support_multiple_choice_attempt_answers.sql
-- Project: EduQuiz AI
-- Description: Khôi phục lại ràng buộc unique cũ (attempt_id, question_id)
-- Compatible with: MySQL 8.0+
-- ====================================================================================

ALTER TABLE attempt_answers 
DROP INDEX uk_attempt_question_option;

ALTER TABLE attempt_answers 
ADD CONSTRAINT uk_attempt_question UNIQUE (attempt_id, question_id);
