-- ====================================================================================
-- MIGRATION SCRIPT: V3__support_multiple_choice_attempt_answers.sql
-- Project: EduQuiz AI
-- Description: Chuyển đổi ràng buộc unique trên attempt_answers để hỗ trợ MULTIPLE_CHOICE
-- Compatible with: MySQL 8.0+
-- ====================================================================================

-- ------------------------------------------------------------------------------------
-- BƯỚC 1: XÓA RÀNG BUỘC UNIQUE CŨ (attempt_id, question_id)
-- ------------------------------------------------------------------------------------
ALTER TABLE attempt_answers 
DROP INDEX uk_attempt_question;

-- ------------------------------------------------------------------------------------
-- BƯỚC 2: TẠO RÀNG BUỘC UNIQUE MỚI (attempt_id, question_id, selected_option_id)
-- Cho phép 1 câu hỏi có nhiều bản ghi đáp án được chọn (loại câu MULTIPLE_CHOICE)
-- nhưng không cho phép trùng lặp cùng 1 phương án trong 1 lượt làm bài.
-- ------------------------------------------------------------------------------------
ALTER TABLE attempt_answers 
ADD CONSTRAINT uk_attempt_question_option UNIQUE (attempt_id, question_id, selected_option_id);
