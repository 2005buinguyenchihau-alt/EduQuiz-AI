# FINAL RELEASE HANDOFF — EDUQUIZ AI

**Dự án:** EduQuiz AI — Xây dựng Hệ thống Số hóa Ngân hàng Câu hỏi và Thi Trực tuyến Tích hợp AI
**Ngày bàn giao:** 2026-12-26
**Trạng thái bàn giao:** **READY WITH LIMITATIONS** *(Đạt 100% tiêu chuẩn demo & bảo vệ bằng H2 + Ollama `qwen2.5:3b`; còn 2 giới hạn môi trường ngoài là MySQL 8.0 live migration và Gemini API live ở trạng thái `BLOCKED`).*

---

## 1. Phiên bản hiện tại
- **Artifact Maven (`pom.xml`):** `com.exam:aiquiz:1.0.0-SNAPSHOT`
- **Gói JAR đã đóng gói:** `target/aiquiz-1.0.0-SNAPSHOT.jar` (`61,485,599` bytes)
- **Framework:** Spring Boot `3.3.5` (biên dịch mục tiêu Java `21`, Apache PDFBox `2.0.31`, Spring Security 6, Spring Data JPA, Thymeleaf)

---

## 2. Branch và HEAD
- **Branch:** `feature/eduquiz-subject-chapter`
- **HEAD:** `f77bd57` (`docs(defense): add slide import deck and screenshot guide`)
- **Working tree hiện tại (chờ xác nhận commit):** `21` file modified + `5` file untracked (`0` file deleted).

---

## 3. Tag release
- **Tag hiện có:** `v1.0-defense` (annotated tag SHA `9c78573`, trỏ tới commit `1c142dd` — *EduQuiz AI defense readiness milestone (279/279 tests pass)*).
- **Lịch sử 5 commit gần nhất:**
  - `f77bd57` `docs(defense): add slide import deck and screenshot guide`
  - `160eb8b` `docs(defense): add slide speaker notes and submission manifest`
  - `20f6726` `docs(defense): add slide outline and pre-demo runbook`
  - `1c142dd` `(tag: v1.0-defense)` `docs(defense): add quick Q&A sheet and before/after comparison`
  - `d4e7ac8` `docs(defense): add defense checklist and live verification scripts`

---

## 4. Kết quả test và build
Chạy kiểm chứng lần cuối (không `-DskipTests`, sau khi hoàn tất backup và kiểm tra tài liệu):
- **`mvn test -q`:** Exit code `0` — **27 test suites**, **281/281 PASS**, `0` failures, `0` errors, `0` skipped.
- **`mvn clean package -q`:** Exit code `0` — **BUILD SUCCESS**, đóng gói `target/aiquiz-1.0.0-SNAPSHOT.jar` (`61,485,599` bytes).
- **`git diff --check`:** Exit code `0` — không có trailing whitespace hoặc conflict marker.
- **`pom.xml`:** Không thay đổi (`git diff pom.xml` trống).

---

## 5. Môi trường chạy demo
- **JDK trên máy:** `Java 22.0.2` (biên dịch tương thích `<java.version>21</java.version>`).
- **Maven:** `Apache Maven 3.9.9`.
- **Database mặc định:** Profile `h2` (`jdbc:h2:file:./data/aiquiz_db;MODE=MySQL;DB_CLOSE_DELAY=-1;DATABASE_TO_LOWER=TRUE;AUTO_SERVER=TRUE`), `109` câu hỏi mẫu, 4 đề thi mẫu (2 đề `PUBLISHED`, 1 đề `CLOSED`, 1 đề `DRAFT`).
- **AI Provider hiện tại (đã lưu trong `system_settings`):** `OLLAMA` — model `qwen2.5:3b` (`http://localhost:11434/v1`).
- **Cổng mạng:** `8080` (ứng dụng web), `11434` (Ollama local).

---

## 6. Hướng dẫn khởi chạy dự án
1. Đảm bảo cổng `8080` đang trống và Ollama đã khởi chạy (xem mục 8).
2. Mở terminal tại `D:\EduQuiz AI` và khởi chạy bằng một trong hai cách:
   ```powershell
   Set-Location "D:\EduQuiz AI"
   mvn spring-boot:run
   ```
   Hoặc chạy trực tiếp từ JAR đã đóng gói:
   ```powershell
   Set-Location "D:\EduQuiz AI"
   java -jar target\aiquiz-1.0.0-SNAPSHOT.jar
   ```
3. Chờ dòng log `Started AiQuizApplication in ... seconds` và truy cập:
   - `http://localhost:8080/login`

---

## 7. Tài khoản demo
*(Không lưu mật khẩu plaintext trong tài liệu; màn hình `/login` đã tích hợp sẵn các nút điền nhanh 1 chạm cho vai trò chính.)*

| Vai trò | Username | Ghi chú sử dụng khi demo |
|---------|----------|--------------------------|
| **ADMIN** | `admin` | Nút điền sẵn trên `/login`; quản lý user, giám sát kỳ thi, cấu hình AI (`/admin/settings`) |
| **TEACHER** | `teacher` | Nút điền sẵn trên `/login`; quản lý môn/chương/câu hỏi, AI Generator PDF, tạo đề, bảng điểm & nhật ký vi phạm |
| **TEACHER (phụ)** | `teacher2` | Minh họa kiểm thử phân quyền / chống IDOR giữa các giảng viên |
| **STUDENT (chính)** | `student1` | Nút điền sẵn trên `/login`; vẫn còn đề `Kiểm tra Thực hành Cơ sở dữ liệu & SQL` ở trạng thái `Vào thi ngay` |
| **STUDENT (khác)** | `student2` .. `student5` | Tài khoản sinh viên bổ sung (`student5` đã có lượt thi mẫu `299` kèm `9` bản ghi vi phạm để giảng viên trình diễn màn hình `attempt-detail`) |
| **LOCKED** | `locked_user` | Nút thử tài khoản bị khóa trên `/login` |

---

## 8. Cách khởi chạy Ollama và kiểm tra model
1. Bật dịch vụ Ollama cục bộ (giữ tiến trình chạy nền):
   ```powershell
   ollama serve
   ```
2. Kiểm tra model `qwen2.5:3b` đang sẵn sàng (không làm treo shell bằng API HTTP hoặc `ollama list`):
   ```powershell
   (Invoke-RestMethod -Uri "http://127.0.0.1:11434/api/tags" -TimeoutSec 3).models | Select-Object name, size
   ```
   Nếu chưa có `qwen2.5:3b`, tải bằng `ollama pull qwen2.5:3b`.
3. Kiểm tra nhanh trên giao diện: đăng nhập `admin` -> `/admin/settings` -> bấm **Ollama Local** -> **Lấy model** -> **Kiểm tra kết nối** -> **Lưu cấu hình AI** (hiện tại CSDL demo đã lưu sẵn `qwen2.5:3b`).

---

## 9. Những giới hạn MySQL và Gemini
1. **MySQL 8.0 live migration (`V2`–`V5` và `rollback_V2`–`V5`):**
   - **Trạng thái:** `BLOCKED` trên máy hiện tại do thiếu `mysql` CLI và `docker`.
   - **Đã kiểm chứng:** Phân tích tĩnh và `MigrationScriptsLintTests` đều pass; cú pháp chuẩn MySQL 8.0 InnoDB `utf8mb4`.
   - **Cách chạy khi có MySQL 8.0 / Docker:** Chạy `scripts\smoke-mysql-v5.ps1 -UseDocker -ApplyV2ToV4` (hoặc truyền tham số `-DbHost`, `-DbName`, `-DbUser`, `-DbPassword`). Khi chạy profile `mysql`, cần đặt biến môi trường `AI_ENCRYPTION_SECRET` (ứng dụng fail-fast nếu thiếu).
2. **Google Gemini API live:**
   - **Trạng thái:** `BLOCKED` do `GEMINI_API_KEY` đang rỗng trong `.env` / môi trường hệ thống.
   - **Cách kích hoạt khi cần demo online:** Dán key thật vào `.env` hoặc nhập trực tiếp qua `/admin/settings` -> chọn preset **Google Gemini** -> **Kiểm tra kết nối** -> **Lưu cấu hình AI**.

---

## 10. Cách backup và khôi phục database
### Bản backup đã tạo trước khi đóng băng
- **Thư mục backup ngoài Git:** `D:\EduQuiz AI_Backup\2026-12-26_freeze` (`239` file: toàn bộ `src/`, `data/`, `docs/` gồm `docs/archive/đề 1.pdf`, `scripts/`, `pom.xml`, `.gitignore`, `.env.example`, `DESIGN.md`, `README.md`, và các báo cáo `FINAL_*.md`).
- **CSDL trong backup:** `data/aiquiz_db.mv.db` (`237,568` bytes), `data/aiquiz_db.trace.db` (`247,019` bytes), `data/aiquiz_db.lock.db` (`153` bytes — sao chép khi không có tiến trình `java` chạy).
- **Bảo mật:** Không sao chép file `.env` thô vào bản backup (chỉ giữ `.env.example`).

### Quy trình backup thủ công
1. Dừng hẳn ứng dụng Spring Boot (`Ctrl+C` hoặc tắt process `java`, xác nhận cổng `8080` trống).
2. Sao chép thư mục `D:\EduQuiz AI\data` sang thư mục sao lưu kèm ngày giờ.

### Quy trình khôi phục database demo
1. Dừng hẳn ứng dụng Spring Boot (đảm bảo không có process `java` nào đang mở `aiquiz_db.mv.db`).
2. Sao lưu bản `D:\EduQuiz AI\data` hiện hành nếu cần giữ lại.
3. Chép đè `aiquiz_db.mv.db` từ `D:\EduQuiz AI_Backup\2026-12-26_freeze\data\aiquiz_db.mv.db` vào `D:\EduQuiz AI\data\aiquiz_db.mv.db` (xóa file `.lock.db` cũ nếu H2 báo khóa khi không có process nào đang chạy).
4. Khởi động lại `mvn spring-boot:run`.

---

## 11. Danh sách file dự kiến commit
**Commit message dự kiến:** `chore: finalize EduQuiz AI defense readiness`

> **Lưu ý:** Dùng `git add -- <danh-sách-file>` thay cho `git add .` để tránh vô tình đưa file ngoài phạm vi nếu có thay đổi phát sinh. Không commit `data/`, `.env`, `target/`, `*.log`, hay `D:\EduQuiz AI_Backup\`.

### Backend (10 file: 9 modified + 1 new)
- `src/main/java/com/exam/aiquiz/config/DataSeeder.java`
- `src/main/java/com/exam/aiquiz/config/GeminiConfig.java`
- `src/main/java/com/exam/aiquiz/dto/ExamResultResponseDTO.java`
- `src/main/java/com/exam/aiquiz/dto/ExamTakeResponseDTO.java`
- `src/main/java/com/exam/aiquiz/dto/ExamViolationLogItemDTO.java` *(mới)*
- `src/main/java/com/exam/aiquiz/repository/ExamAttemptRepository.java`
- `src/main/java/com/exam/aiquiz/service/AiConfigService.java`
- `src/main/java/com/exam/aiquiz/service/impl/ChapterServiceImpl.java`
- `src/main/java/com/exam/aiquiz/service/impl/ExamStatisticsServiceImpl.java`
- `src/main/java/com/exam/aiquiz/service/impl/StudentExamServiceImpl.java`

### Frontend (8 file modified)
- `src/main/resources/templates/admin/settings.html`
- `src/main/resources/templates/student/exams/result.html`
- `src/main/resources/templates/student/exams/take.html`
- `src/main/resources/templates/teacher/ai-generator.html`
- `src/main/resources/templates/teacher/exams/attempt-detail.html`
- `src/main/resources/templates/teacher/exams/detail.html`
- `src/main/resources/templates/teacher/exams/results.html`
- `src/main/resources/templates/teacher/question/list.html`

### Tests (4 file modified)
- `src/test/java/com/exam/aiquiz/ExamStatisticsServiceUnitTests.java`
- `src/test/java/com/exam/aiquiz/SecurityAndAuthTests.java`
- `src/test/java/com/exam/aiquiz/StudentExamServiceUnitTests.java`
- `src/test/java/com/exam/aiquiz/SubjectAndChapterServiceUnitTests.java`

### Documentation (4 file untracked mới)
- `FINAL_AUDIT_REPORT.md` *(mới)*
- `FINAL_ACCEPTANCE_REPORT.md` *(mới)*
- `FINAL_RELEASE_REVIEW.md` *(mới)*
- `FINAL_RELEASE_HANDOFF.md` *(mới)*

---

## 12. Các bước tiếp theo sau khi commit
1. Khi người dùng xác nhận, stage đúng 26 file ở mục 11 và chạy:
   ```powershell
   git commit -m "chore: finalize EduQuiz AI defense readiness"
   ```
2. Kiểm tra lại `git status --short` (sạch working tree ngoại trừ các file bị `.gitignore` bỏ qua) và `git log -2 --oneline`.
3. Chỉ `git push` lên remote khi có yêu cầu rõ ràng của người dùng.
4. Nếu cần kiểm thử thêm trên máy hội đồng có MySQL 8.0 hoặc `GEMINI_API_KEY`, chạy lại `scripts\smoke-mysql-v5.ps1` / `scripts\benchmark-gemini-live.ps1` trước buổi bảo vệ.
