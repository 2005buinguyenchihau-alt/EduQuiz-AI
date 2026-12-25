# Checklist Kiểm Thử MySQL 8.0 & Migration (`V2`–`V5`)

> **Trạng thái môi trường hiện tại (2026-12-25):** Máy phát triển không cài đặt `mysql`, `mysqld` hoặc `docker`, nên chưa chạy live migration trên MySQL 8.0 daemon. Toàn bộ cặp file `V2`–`V5` và `rollback_V2`–`V5` đã được kiểm tra cú pháp tự động bằng `MigrationScriptsLintTests`.

---

## 1. Lưu ý tương thích MySQL 8.0 vs H2
* `V2`–`V5` sử dụng cú pháp **MySQL 8.0+** (`AFTER`, `ENGINE=InnoDB`, `DATETIME(6)`, `DROP INDEX ... ON ...`).
* Khi chạy profile mặc định `h2` (`application-h2.properties`), Hibernate `ddl-auto=update` tự quản lý schema trên `MODE=MySQL`; không chạy trực tiếp file migration MySQL lên H2.

---

## 2. Thứ tự lệnh chạy thật trên MySQL 8.0 (Forward + Rollback Dry-Run)

```powershell
# 1. Khởi tạo database sạch
mysql -u root -p -e "DROP DATABASE IF EXISTS aiquiz_db; CREATE DATABASE aiquiz_db CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;"

# 2. Khởi chạy ứng dụng để Hibernate tạo schema gốc (hoặc nạp dump V1) và kiểm tra V5
$env:SPRING_PROFILES_ACTIVE = "mysql"
$env:DB_USERNAME = "root"
$env:DB_PASSWORD = "<your_mysql_password>"
$env:AI_ENCRYPTION_SECRET = "<random_secret_min_16_chars>"
mvn spring-boot:run

# 3. (Nếu nâng cấp từ schema cũ chưa có cột V5) Chạy migration V5 & kiểm chứng
mysql -u root -p aiquiz_db < src/main/resources/db/migration/V5__add_attempt_lock_and_violation_audit.sql
mysql -u root -p aiquiz_db -e "SHOW COLUMNS FROM exam_attempts; SHOW CREATE TABLE exam_attempt_violations\G"

# 4. Dry-run rollback V5 (trên DB staging) rồi re-apply V5
mysql -u root -p aiquiz_db < src/main/resources/db/migration/rollback_V5__add_attempt_lock_and_violation_audit.sql
mysql -u root -p aiquiz_db < src/main/resources/db/migration/V5__add_attempt_lock_and_violation_audit.sql
```
