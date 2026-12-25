-- ====================================================================================
-- ROLLBACK SCRIPT: rollback_V2__add_question_type_and_subject_id.sql
-- Project: EduQuiz AI
-- Description: Hoàn nguyên cấu trúc bảng questions về phiên bản V1
-- ====================================================================================
-- CẢNH BÁO:
-- 1. Việc rollback sẽ xóa vĩnh viễn dữ liệu phân loại 'question_type' và 'subject_id'
--    của các câu hỏi mới được tạo sau thời điểm chạy V2!
-- 2. Khuyến nghị BACKUP toàn bộ CSDL trước khi thực hiện rollback.
-- ====================================================================================

-- Bước 1: Xóa khóa ngoại liên kết tới bảng subjects
ALTER TABLE questions DROP FOREIGN KEY fk_question_subject;

-- Bước 2: Xóa các chỉ mục đã tạo phục vụ tìm kiếm theo môn học, người tạo, loại câu hỏi
DROP INDEX idx_question_subject ON questions;
DROP INDEX idx_question_creator ON questions;
DROP INDEX idx_question_type ON questions;
DROP INDEX idx_question_active ON questions;

-- Bước 3: Xóa 2 cột đã thêm
ALTER TABLE questions DROP COLUMN subject_id;
ALTER TABLE questions DROP COLUMN question_type;
