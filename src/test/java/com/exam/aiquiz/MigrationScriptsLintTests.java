package com.exam.aiquiz;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

class MigrationScriptsLintTests {

    private static final Path MIGRATION_DIR = Path.of("src", "main", "resources", "db", "migration");

    @Test
    @DisplayName("Kiểm tra đầy đủ cặp script forward/rollback V2-V5 và cú pháp SQL cơ bản")
    void testMigrationAndRollbackPairsAndBasicSqlLint() throws Exception {
        List<String> versions = List.of(
                "V2__add_question_type_and_subject_id.sql",
                "V3__support_multiple_choice_attempt_answers.sql",
                "V4__create_system_settings_table.sql",
                "V5__add_attempt_lock_and_violation_audit.sql"
        );

        for (String fileName : versions) {
            Path forward = MIGRATION_DIR.resolve(fileName);
            Path rollback = MIGRATION_DIR.resolve("rollback_" + fileName);

            assertThat(forward).exists().isRegularFile();
            assertThat(rollback).exists().isRegularFile();

            assertSqlBalancedAndTerminated(forward);
            assertSqlBalancedAndTerminated(rollback);
        }

        String v5Sql = Files.readString(MIGRATION_DIR.resolve("V5__add_attempt_lock_and_violation_audit.sql"), StandardCharsets.UTF_8);
        assertThat(v5Sql)
                .contains("attempt_lock_key")
                .contains("violation_count")
                .contains("uk_attempt_exam_student_lock")
                .contains("exam_attempt_violations");

        String rollbackV5Sql = Files.readString(MIGRATION_DIR.resolve("rollback_V5__add_attempt_lock_and_violation_audit.sql"), StandardCharsets.UTF_8);
        assertThat(rollbackV5Sql)
                .contains("DROP TABLE IF EXISTS exam_attempt_violations")
                .contains("uk_attempt_exam_student_lock")
                .contains("attempt_lock_key")
                .contains("violation_count");
    }

    private void assertSqlBalancedAndTerminated(Path sqlFile) throws Exception {
        String content = Files.readString(sqlFile, StandardCharsets.UTF_8);
        String withoutLineComments = content.replaceAll("(?m)^\\s*--.*$", "").trim();
        assertThat(withoutLineComments)
                .as("File %s phải có câu lệnh SQL không rỗng và kết thúc bằng ';'", sqlFile.getFileName())
                .isNotEmpty()
                .endsWith(";");

        long openParens = withoutLineComments.chars().filter(ch -> ch == '(').count();
        long closeParens = withoutLineComments.chars().filter(ch -> ch == ')').count();
        assertThat(openParens)
                .as("Cặp ngoặc () trong %s phải cân bằng", sqlFile.getFileName())
                .isEqualTo(closeParens);
    }
}
