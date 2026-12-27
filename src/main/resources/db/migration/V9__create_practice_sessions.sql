-- ====================================================================================
-- MIGRATION SCRIPT: V9__create_practice_sessions.sql
-- Project: EduQuiz AI
-- Description: Tạo các bảng phục vụ Sinh viên tự tạo đề luyện tập từ ngân hàng câu hỏi
-- Compatible with: MySQL 8.0+ và H2 (MODE=MySQL)
-- ====================================================================================

CREATE TABLE IF NOT EXISTS practice_sessions (
    id BIGINT NOT NULL AUTO_INCREMENT,
    student_id BIGINT NOT NULL,
    subject_id BIGINT NOT NULL,
    title VARCHAR(200) NOT NULL,
    difficulty_filter VARCHAR(20) NULL,
    total_questions INT NOT NULL DEFAULT 0,
    correct_count INT NOT NULL DEFAULT 0,
    score DOUBLE NOT NULL DEFAULT 0,
    status VARCHAR(20) NOT NULL,
    started_at DATETIME(6) NOT NULL,
    completed_at DATETIME(6) NULL,
    PRIMARY KEY (id),
    CONSTRAINT fk_practice_session_student FOREIGN KEY (student_id) REFERENCES users(id),
    CONSTRAINT fk_practice_session_subject FOREIGN KEY (subject_id) REFERENCES subjects(id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE INDEX idx_practice_session_student ON practice_sessions(student_id);
CREATE INDEX idx_practice_session_subject ON practice_sessions(subject_id);
CREATE INDEX idx_practice_session_status ON practice_sessions(status);

CREATE TABLE IF NOT EXISTS practice_session_questions (
    id BIGINT NOT NULL AUTO_INCREMENT,
    session_id BIGINT NOT NULL,
    question_id BIGINT NOT NULL,
    question_order INT NOT NULL,
    PRIMARY KEY (id),
    CONSTRAINT uk_practice_session_question_order UNIQUE (session_id, question_order),
    CONSTRAINT uk_practice_session_question UNIQUE (session_id, question_id),
    CONSTRAINT fk_practice_question_session FOREIGN KEY (session_id) REFERENCES practice_sessions(id) ON DELETE CASCADE,
    CONSTRAINT fk_practice_question_question FOREIGN KEY (question_id) REFERENCES questions(id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE INDEX idx_practice_question_session ON practice_session_questions(session_id);
CREATE INDEX idx_practice_question_question ON practice_session_questions(question_id);

CREATE TABLE IF NOT EXISTS practice_session_answers (
    id BIGINT NOT NULL AUTO_INCREMENT,
    session_id BIGINT NOT NULL,
    question_id BIGINT NOT NULL,
    selected_option_id BIGINT NOT NULL,
    PRIMARY KEY (id),
    CONSTRAINT uk_practice_answer_session_q_opt UNIQUE (session_id, question_id, selected_option_id),
    CONSTRAINT fk_practice_answer_session FOREIGN KEY (session_id) REFERENCES practice_sessions(id) ON DELETE CASCADE,
    CONSTRAINT fk_practice_answer_question FOREIGN KEY (question_id) REFERENCES questions(id),
    CONSTRAINT fk_practice_answer_option FOREIGN KEY (selected_option_id) REFERENCES question_options(id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE INDEX idx_practice_answer_session ON practice_session_answers(session_id);
CREATE INDEX idx_practice_answer_question ON practice_session_answers(question_id);
