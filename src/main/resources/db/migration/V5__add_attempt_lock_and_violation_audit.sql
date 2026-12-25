-- ====================================================================================
-- MIGRATION SCRIPT: V5__add_attempt_lock_and_violation_audit.sql
-- Project: EduQuiz AI
-- Description: Bổ sung attempt_lock_key (chống race condition), violation_count và bảng audit vi phạm thi
-- Compatible with: MySQL 8.0+
-- ====================================================================================

ALTER TABLE exam_attempts
    ADD COLUMN attempt_lock_key VARCHAR(80) NULL AFTER status,
    ADD COLUMN violation_count INT NOT NULL DEFAULT 0 AFTER attempt_lock_key;

ALTER TABLE exam_attempts
    ADD CONSTRAINT uk_attempt_exam_student_lock UNIQUE (attempt_lock_key);

CREATE INDEX idx_attempt_exam_student ON exam_attempts(exam_id, student_id);

CREATE TABLE IF NOT EXISTS exam_attempt_violations (
    id BIGINT NOT NULL AUTO_INCREMENT,
    attempt_id BIGINT NOT NULL,
    violation_type VARCHAR(40) NOT NULL,
    details VARCHAR(500) NULL,
    occurred_at DATETIME(6) NOT NULL,
    PRIMARY KEY (id),
    INDEX idx_violation_attempt (attempt_id),
    INDEX idx_violation_occurred_at (occurred_at),
    CONSTRAINT fk_violation_attempt FOREIGN KEY (attempt_id) REFERENCES exam_attempts(id) ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;
