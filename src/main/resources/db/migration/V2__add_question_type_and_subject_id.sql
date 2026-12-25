-- ====================================================================================
-- MIGRATION SCRIPT: V2__add_question_type_and_subject_id.sql
-- Project: EduQuiz AI
-- Description: Bổ sung question_type và subject_id vào bảng questions, backfill an toàn
-- Compatible with: MySQL 8.0+
-- ====================================================================================

-- ------------------------------------------------------------------------------------
-- BƯỚC 0: KIỂM TRA ĐIỀU KIỆN TIÊN QUYẾT (PRE-FLIGHT DIAGNOSTICS)
-- Kiểm tra xem có câu hỏi mồ côi (không có chapter_id hoặc chapter_id không tồn tại) không.
-- Nếu truy vấn này trả về > 0 bản ghi, KHÔNG ĐƯỢC CHẠY TIẾP BƯỚC 4!
-- Cần liên hệ quản trị viên để chuẩn hóa chapter_id cho các bản ghi lỗi này trước.
-- ------------------------------------------------------------------------------------
-- SELECT q.id, q.content, q.chapter_id 
-- FROM questions q 
-- LEFT JOIN chapters c ON q.chapter_id = c.id 
-- WHERE q.chapter_id IS NULL OR c.id IS NULL;


-- ------------------------------------------------------------------------------------
-- BƯỚC 1: BỔ SUNG CỘT question_type VỚI DEFAULT CHO DỮ LIỆU CŨ
-- Dữ liệu cũ tự động nhận 'SINGLE_CHOICE', đảm bảo không bị NULL.
-- ------------------------------------------------------------------------------------
ALTER TABLE questions 
ADD COLUMN question_type VARCHAR(30) NOT NULL DEFAULT 'SINGLE_CHOICE' AFTER id;


-- ------------------------------------------------------------------------------------
-- BƯỚC 2: BỔ SUNG CỘT subject_id (CHO PHÉP NULL TẠM THỜI ĐỂ BACKFILL DỮ LIỆU)
-- ------------------------------------------------------------------------------------
ALTER TABLE questions 
ADD COLUMN subject_id BIGINT NULL AFTER question_type;


-- ------------------------------------------------------------------------------------
-- BƯỚC 3: BACKFILL DỮ LIỆU subject_id TỪ BẢNG chapters
-- Tự động ánh xạ môn học tương ứng của từng chương vào câu hỏi.
-- ------------------------------------------------------------------------------------
UPDATE questions q 
INNER JOIN chapters c ON q.chapter_id = c.id 
SET q.subject_id = c.subject_id 
WHERE q.subject_id IS NULL;


-- ------------------------------------------------------------------------------------
-- BƯỚC 4: XÁC MINH TOÀN VẸN TRƯỚC KHI KHÓA NOT NULL
-- Kiểm tra còn bản ghi nào có subject_id IS NULL hay không.
-- NẾU CÒN DỮ LIỆU NULL (do chapter_id không hợp lệ), DỪNG LẠI TẠI ĐÂY!
-- ------------------------------------------------------------------------------------
-- SELECT COUNT(*) AS orphan_question_count FROM questions WHERE subject_id IS NULL;


-- ------------------------------------------------------------------------------------
-- BƯỚC 5: THIẾT LẬP RÀNG BUỘC NOT NULL CHO subject_id
-- Chỉ thực hiện khi Bước 4 trả về count = 0 (100% bản ghi đã có subject_id hợp lệ).
-- ------------------------------------------------------------------------------------
ALTER TABLE questions 
MODIFY COLUMN subject_id BIGINT NOT NULL;


-- ------------------------------------------------------------------------------------
-- BƯỚC 6: THÊM RÀNG BUỘC KHÓA NGOẠI VÀ CHỈ MỤC TỐI ƯU
-- Khóa ngoại ON DELETE RESTRICT: Ngăn xóa môn học khi còn câu hỏi liên kết.
-- ------------------------------------------------------------------------------------
ALTER TABLE questions 
ADD CONSTRAINT fk_question_subject 
FOREIGN KEY (subject_id) REFERENCES subjects(id) ON DELETE RESTRICT;

CREATE INDEX idx_question_subject ON questions(subject_id);
CREATE INDEX idx_question_creator ON questions(created_by);
CREATE INDEX idx_question_type ON questions(question_type);
CREATE INDEX idx_question_active ON questions(is_active);
