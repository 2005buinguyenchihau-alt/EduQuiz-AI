-- ====================================================================================
-- ROLLBACK SCRIPT: rollback_V5__add_attempt_lock_and_violation_audit.sql
-- ====================================================================================

DROP TABLE IF EXISTS exam_attempt_violations;

DROP INDEX idx_attempt_exam_student ON exam_attempts;

ALTER TABLE exam_attempts
    DROP INDEX uk_attempt_exam_student_lock;

ALTER TABLE exam_attempts
    DROP COLUMN violation_count,
    DROP COLUMN attempt_lock_key;
