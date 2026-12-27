-- ====================================================================================
-- COMPLETE DATABASE SCHEMA: EduQuiz AI (MySQL 8.0+)
-- Project: EduQuiz AI - He Thong So Hoa Ngan Hang Cau Hoi & Thi Truc Tuyen Tich Hop AI
-- Description: Khoi tao day du 17 bang he thong (V1 -> V9) + Seed 3 vai tro mac dinh.
--              Du lieu mau (users, subjects, chapters, questions, exams...) duoc
--              DataSeeder tu dong khoi tao an toan khi khoi dong ung dung Spring Boot.
-- ====================================================================================

CREATE DATABASE IF NOT EXISTS aiquiz_db
    CHARACTER SET utf8mb4
    COLLATE utf8mb4_unicode_ci;

USE aiquiz_db;

-- 1. Bang roles
CREATE TABLE IF NOT EXISTS roles (
    id BIGINT NOT NULL AUTO_INCREMENT,
    name VARCHAR(50) NOT NULL,
    description VARCHAR(255) NULL,
    PRIMARY KEY (id),
    CONSTRAINT uk_role_name UNIQUE (name)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- 2. Bang users
CREATE TABLE IF NOT EXISTS users (
    id BIGINT NOT NULL AUTO_INCREMENT,
    username VARCHAR(50) NOT NULL,
    password_hash VARCHAR(255) NOT NULL,
    full_name VARCHAR(100) NOT NULL,
    email VARCHAR(100) NOT NULL,
    status VARCHAR(20) NOT NULL DEFAULT 'ACTIVE',
    role_id BIGINT NOT NULL,
    created_at DATETIME(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
    updated_at DATETIME(6) NULL DEFAULT CURRENT_TIMESTAMP(6) ON UPDATE CURRENT_TIMESTAMP(6),
    PRIMARY KEY (id),
    CONSTRAINT uk_user_username UNIQUE (username),
    CONSTRAINT uk_user_email UNIQUE (email),
    CONSTRAINT fk_user_role FOREIGN KEY (role_id) REFERENCES roles(id),
    INDEX idx_user_username (username),
    INDEX idx_user_email (email)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- 3. Bang subjects
CREATE TABLE IF NOT EXISTS subjects (
    id BIGINT NOT NULL AUTO_INCREMENT,
    subject_code VARCHAR(30) NOT NULL,
    subject_name VARCHAR(150) NOT NULL,
    description TEXT NULL,
    credit_hours INT NOT NULL DEFAULT 3,
    teacher_id BIGINT NULL,
    created_at DATETIME(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
    updated_at DATETIME(6) NULL DEFAULT CURRENT_TIMESTAMP(6) ON UPDATE CURRENT_TIMESTAMP(6),
    PRIMARY KEY (id),
    CONSTRAINT uk_subject_code UNIQUE (subject_code),
    CONSTRAINT fk_subject_teacher FOREIGN KEY (teacher_id) REFERENCES users(id),
    INDEX idx_subject_code (subject_code)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- 4. Bang chapters
CREATE TABLE IF NOT EXISTS chapters (
    id BIGINT NOT NULL AUTO_INCREMENT,
    chapter_number INT NOT NULL,
    chapter_title VARCHAR(200) NOT NULL,
    description TEXT NULL,
    subject_id BIGINT NOT NULL,
    created_at DATETIME(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
    updated_at DATETIME(6) NULL DEFAULT CURRENT_TIMESTAMP(6) ON UPDATE CURRENT_TIMESTAMP(6),
    PRIMARY KEY (id),
    CONSTRAINT uk_subject_chapter_number UNIQUE (subject_id, chapter_number),
    CONSTRAINT fk_chapter_subject FOREIGN KEY (subject_id) REFERENCES subjects(id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- 5. Bang questions (bao gom V2 & V8)
CREATE TABLE IF NOT EXISTS questions (
    id BIGINT NOT NULL AUTO_INCREMENT,
    question_type VARCHAR(30) NOT NULL DEFAULT 'SINGLE_CHOICE',
    subject_id BIGINT NOT NULL,
    chapter_id BIGINT NOT NULL,
    created_by BIGINT NULL,
    content TEXT NOT NULL,
    difficulty_level VARCHAR(20) NOT NULL,
    explanation TEXT NULL,
    is_ai_generated BOOLEAN NOT NULL DEFAULT FALSE,
    is_active BOOLEAN NOT NULL DEFAULT TRUE,
    is_shared BOOLEAN NOT NULL DEFAULT FALSE,
    created_at DATETIME(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
    updated_at DATETIME(6) NULL DEFAULT CURRENT_TIMESTAMP(6) ON UPDATE CURRENT_TIMESTAMP(6),
    PRIMARY KEY (id),
    CONSTRAINT fk_question_subject FOREIGN KEY (subject_id) REFERENCES subjects(id) ON DELETE RESTRICT,
    CONSTRAINT fk_question_chapter FOREIGN KEY (chapter_id) REFERENCES chapters(id),
    CONSTRAINT fk_question_creator FOREIGN KEY (created_by) REFERENCES users(id),
    INDEX idx_question_subject (subject_id),
    INDEX idx_question_chapter (chapter_id),
    INDEX idx_question_creator (created_by),
    INDEX idx_question_type (question_type),
    INDEX idx_question_difficulty (difficulty_level),
    INDEX idx_question_active (is_active),
    INDEX idx_question_shared (is_shared)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- 6. Bang question_options
CREATE TABLE IF NOT EXISTS question_options (
    id BIGINT NOT NULL AUTO_INCREMENT,
    question_id BIGINT NOT NULL,
    option_label VARCHAR(10) NOT NULL,
    content TEXT NOT NULL,
    is_correct BOOLEAN NOT NULL DEFAULT FALSE,
    PRIMARY KEY (id),
    CONSTRAINT fk_option_question FOREIGN KEY (question_id) REFERENCES questions(id) ON DELETE CASCADE,
    INDEX idx_option_question (question_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- 7. Bang exams (bao gom V6)
CREATE TABLE IF NOT EXISTS exams (
    id BIGINT NOT NULL AUTO_INCREMENT,
    title VARCHAR(200) NOT NULL,
    description TEXT NULL,
    duration_minutes INT NOT NULL,
    start_time DATETIME(6) NULL,
    end_time DATETIME(6) NULL,
    total_questions INT NOT NULL DEFAULT 0,
    shuffle_questions BOOLEAN NOT NULL DEFAULT TRUE,
    shuffle_options BOOLEAN NOT NULL DEFAULT TRUE,
    pass_score DOUBLE NOT NULL DEFAULT 5.0,
    status VARCHAR(20) NOT NULL DEFAULT 'DRAFT',
    subject_id BIGINT NOT NULL,
    created_by BIGINT NOT NULL,
    created_at DATETIME(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
    updated_at DATETIME(6) NULL DEFAULT CURRENT_TIMESTAMP(6) ON UPDATE CURRENT_TIMESTAMP(6),
    PRIMARY KEY (id),
    CONSTRAINT fk_exam_subject FOREIGN KEY (subject_id) REFERENCES subjects(id),
    CONSTRAINT fk_exam_creator FOREIGN KEY (created_by) REFERENCES users(id),
    INDEX idx_exam_subject (subject_id),
    INDEX idx_exam_status (status)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- 8. Bang exam_questions
CREATE TABLE IF NOT EXISTS exam_questions (
    id BIGINT NOT NULL AUTO_INCREMENT,
    exam_id BIGINT NOT NULL,
    question_id BIGINT NOT NULL,
    question_order INT NOT NULL,
    points DOUBLE NOT NULL DEFAULT 1.0,
    PRIMARY KEY (id),
    CONSTRAINT uk_exam_question UNIQUE (exam_id, question_id),
    CONSTRAINT fk_eq_exam FOREIGN KEY (exam_id) REFERENCES exams(id) ON DELETE CASCADE,
    CONSTRAINT fk_eq_question FOREIGN KEY (question_id) REFERENCES questions(id),
    INDEX idx_eq_exam (exam_id),
    INDEX idx_eq_question (question_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- 9. Bang exam_variants (V7)
CREATE TABLE IF NOT EXISTS exam_variants (
    id BIGINT NOT NULL AUTO_INCREMENT,
    exam_id BIGINT NOT NULL,
    variant_code VARCHAR(20) NOT NULL,
    created_at DATETIME(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
    PRIMARY KEY (id),
    CONSTRAINT uk_exam_variant_code UNIQUE (exam_id, variant_code),
    CONSTRAINT fk_variant_exam FOREIGN KEY (exam_id) REFERENCES exams(id) ON DELETE CASCADE,
    INDEX idx_variant_exam (exam_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- 10. Bang exam_variant_questions (V7)
CREATE TABLE IF NOT EXISTS exam_variant_questions (
    id BIGINT NOT NULL AUTO_INCREMENT,
    variant_id BIGINT NOT NULL,
    question_id BIGINT NOT NULL,
    question_order INT NOT NULL,
    points DOUBLE NOT NULL DEFAULT 1.0,
    PRIMARY KEY (id),
    CONSTRAINT uk_variant_question UNIQUE (variant_id, question_id),
    CONSTRAINT fk_evq_variant FOREIGN KEY (variant_id) REFERENCES exam_variants(id) ON DELETE CASCADE,
    CONSTRAINT fk_evq_question FOREIGN KEY (question_id) REFERENCES questions(id),
    INDEX idx_evq_variant (variant_id),
    INDEX idx_evq_question (question_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- 11. Bang exam_attempts (bao gom V5 & V7)
CREATE TABLE IF NOT EXISTS exam_attempts (
    id BIGINT NOT NULL AUTO_INCREMENT,
    exam_id BIGINT NOT NULL,
    variant_id BIGINT NULL,
    student_id BIGINT NOT NULL,
    started_at DATETIME(6) NOT NULL,
    submitted_at DATETIME(6) NULL,
    total_score DOUBLE NOT NULL DEFAULT 0.0,
    correct_count INT NOT NULL DEFAULT 0,
    status VARCHAR(20) NOT NULL DEFAULT 'IN_PROGRESS',
    attempt_lock_key VARCHAR(80) NULL,
    violation_count INT NOT NULL DEFAULT 0,
    PRIMARY KEY (id),
    CONSTRAINT uk_attempt_exam_student_lock UNIQUE (attempt_lock_key),
    CONSTRAINT fk_attempt_exam FOREIGN KEY (exam_id) REFERENCES exams(id),
    CONSTRAINT fk_attempt_variant FOREIGN KEY (variant_id) REFERENCES exam_variants(id) ON DELETE SET NULL,
    CONSTRAINT fk_attempt_student FOREIGN KEY (student_id) REFERENCES users(id),
    INDEX idx_attempt_exam (exam_id),
    INDEX idx_attempt_student (student_id),
    INDEX idx_attempt_exam_student (exam_id, student_id),
    INDEX idx_attempt_variant (variant_id),
    INDEX idx_attempt_status (status)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- 12. Bang exam_attempt_violations (V5)
CREATE TABLE IF NOT EXISTS exam_attempt_violations (
    id BIGINT NOT NULL AUTO_INCREMENT,
    attempt_id BIGINT NOT NULL,
    violation_type VARCHAR(40) NOT NULL,
    details VARCHAR(500) NULL,
    occurred_at DATETIME(6) NOT NULL,
    PRIMARY KEY (id),
    CONSTRAINT fk_violation_attempt FOREIGN KEY (attempt_id) REFERENCES exam_attempts(id) ON DELETE CASCADE,
    INDEX idx_violation_attempt (attempt_id),
    INDEX idx_violation_occurred_at (occurred_at)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- 13. Bang attempt_answers (bao gom V3)
CREATE TABLE IF NOT EXISTS attempt_answers (
    id BIGINT NOT NULL AUTO_INCREMENT,
    attempt_id BIGINT NOT NULL,
    question_id BIGINT NOT NULL,
    selected_option_id BIGINT NULL,
    selected_option_label VARCHAR(10) NULL,
    is_correct BOOLEAN NULL,
    answered_at DATETIME(6) NULL,
    question_content_snapshot TEXT NULL,
    selected_option_content_snapshot TEXT NULL,
    correct_option_label_snapshot VARCHAR(10) NULL,
    PRIMARY KEY (id),
    CONSTRAINT uk_attempt_question_option UNIQUE (attempt_id, question_id, selected_option_id),
    CONSTRAINT fk_answer_attempt FOREIGN KEY (attempt_id) REFERENCES exam_attempts(id) ON DELETE CASCADE,
    CONSTRAINT fk_answer_question FOREIGN KEY (question_id) REFERENCES questions(id),
    CONSTRAINT fk_answer_option FOREIGN KEY (selected_option_id) REFERENCES question_options(id),
    INDEX idx_answer_attempt (attempt_id),
    INDEX idx_answer_question (question_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- 14. Bang system_settings (V4)
CREATE TABLE IF NOT EXISTS system_settings (
    setting_key VARCHAR(100) NOT NULL,
    setting_value VARCHAR(1000) NULL,
    updated_at DATETIME(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6) ON UPDATE CURRENT_TIMESTAMP(6),
    PRIMARY KEY (setting_key)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- 15. Bang practice_sessions (V9)
CREATE TABLE IF NOT EXISTS practice_sessions (
    id BIGINT NOT NULL AUTO_INCREMENT,
    student_id BIGINT NOT NULL,
    subject_id BIGINT NOT NULL,
    title VARCHAR(200) NOT NULL,
    difficulty_filter VARCHAR(20) NULL,
    total_questions INT NOT NULL DEFAULT 0,
    correct_count INT NOT NULL DEFAULT 0,
    score DOUBLE NOT NULL DEFAULT 0,
    status VARCHAR(20) NOT NULL DEFAULT 'IN_PROGRESS',
    started_at DATETIME(6) NOT NULL,
    completed_at DATETIME(6) NULL,
    PRIMARY KEY (id),
    CONSTRAINT fk_practice_session_student FOREIGN KEY (student_id) REFERENCES users(id),
    CONSTRAINT fk_practice_session_subject FOREIGN KEY (subject_id) REFERENCES subjects(id),
    INDEX idx_practice_session_student (student_id),
    INDEX idx_practice_session_subject (subject_id),
    INDEX idx_practice_session_status (status)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- 16. Bang practice_session_questions (V9)
CREATE TABLE IF NOT EXISTS practice_session_questions (
    id BIGINT NOT NULL AUTO_INCREMENT,
    session_id BIGINT NOT NULL,
    question_id BIGINT NOT NULL,
    question_order INT NOT NULL,
    PRIMARY KEY (id),
    CONSTRAINT uk_practice_session_question_order UNIQUE (session_id, question_order),
    CONSTRAINT uk_practice_session_question UNIQUE (session_id, question_id),
    CONSTRAINT fk_practice_question_session FOREIGN KEY (session_id) REFERENCES practice_sessions(id) ON DELETE CASCADE,
    CONSTRAINT fk_practice_question_question FOREIGN KEY (question_id) REFERENCES questions(id),
    INDEX idx_practice_question_session (session_id),
    INDEX idx_practice_question_question (question_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- 17. Bang practice_session_answers (V9)
CREATE TABLE IF NOT EXISTS practice_session_answers (
    id BIGINT NOT NULL AUTO_INCREMENT,
    session_id BIGINT NOT NULL,
    question_id BIGINT NOT NULL,
    selected_option_id BIGINT NOT NULL,
    PRIMARY KEY (id),
    CONSTRAINT uk_practice_answer_session_q_opt UNIQUE (session_id, question_id, selected_option_id),
    CONSTRAINT fk_practice_answer_session FOREIGN KEY (session_id) REFERENCES practice_sessions(id) ON DELETE CASCADE,
    CONSTRAINT fk_practice_answer_question FOREIGN KEY (question_id) REFERENCES questions(id),
    CONSTRAINT fk_practice_answer_option FOREIGN KEY (selected_option_id) REFERENCES question_options(id),
    INDEX idx_practice_answer_session (session_id),
    INDEX idx_practice_answer_question (question_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- Seed 3 vai tro co ban (an toan khi chay lai)
INSERT IGNORE INTO roles (name, description) VALUES
    ('ROLE_ADMIN', 'Quan tri vien he thong'),
    ('ROLE_TEACHER', 'Giang vien quan ly mon hoc, ngan hang cau hoi va de thi'),
    ('ROLE_STUDENT', 'Sinh vien tham gia thi truc tuyen va tu luyen tap');
