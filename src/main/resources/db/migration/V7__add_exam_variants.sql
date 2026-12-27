-- ====================================================================================
-- MIGRATION SCRIPT: V7__add_exam_variants.sql
-- Project: EduQuiz AI
-- Description: Tạo bảng exam_variants, exam_variant_questions và liên kết variant_id trên exam_attempts
-- Compatible with: MySQL 8.0+ & H2 MODE=MySQL
-- ====================================================================================

CREATE TABLE IF NOT EXISTS exam_variants (
    id BIGINT NOT NULL AUTO_INCREMENT,
    exam_id BIGINT NOT NULL,
    variant_code VARCHAR(20) NOT NULL,
    created_at DATETIME(6) NOT NULL,
    PRIMARY KEY (id),
    CONSTRAINT uk_exam_variant_code UNIQUE (exam_id, variant_code),
    CONSTRAINT fk_variant_exam FOREIGN KEY (exam_id) REFERENCES exams(id) ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE INDEX idx_variant_exam ON exam_variants(exam_id);

CREATE TABLE IF NOT EXISTS exam_variant_questions (
    id BIGINT NOT NULL AUTO_INCREMENT,
    variant_id BIGINT NOT NULL,
    question_id BIGINT NOT NULL,
    question_order INT NOT NULL,
    points DOUBLE NOT NULL DEFAULT 1.0,
    PRIMARY KEY (id),
    CONSTRAINT uk_variant_question UNIQUE (variant_id, question_id),
    CONSTRAINT fk_evq_variant FOREIGN KEY (variant_id) REFERENCES exam_variants(id) ON DELETE CASCADE,
    CONSTRAINT fk_evq_question FOREIGN KEY (question_id) REFERENCES questions(id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE INDEX idx_evq_variant ON exam_variant_questions(variant_id);
CREATE INDEX idx_evq_question ON exam_variant_questions(question_id);

ALTER TABLE exam_attempts
    ADD COLUMN variant_id BIGINT NULL AFTER exam_id;

ALTER TABLE exam_attempts
    ADD CONSTRAINT fk_attempt_variant FOREIGN KEY (variant_id) REFERENCES exam_variants(id) ON DELETE SET NULL;

CREATE INDEX idx_attempt_variant ON exam_attempts(variant_id);
