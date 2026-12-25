-- ====================================================================================
-- MIGRATION SCRIPT: V4__create_system_settings_table.sql
-- Project: EduQuiz AI
-- Description: Tạo bảng system_settings lưu cấu hình động (Gemini API Key, Model)
-- Compatible with: MySQL 8.0+
-- ====================================================================================

CREATE TABLE IF NOT EXISTS system_settings (
    setting_key VARCHAR(100) NOT NULL,
    setting_value VARCHAR(1000) NULL,
    updated_at DATETIME(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6) ON UPDATE CURRENT_TIMESTAMP(6),
    PRIMARY KEY (setting_key)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;
