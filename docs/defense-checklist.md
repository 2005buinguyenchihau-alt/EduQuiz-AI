# Defense Readiness Checklist — EduQuiz AI

> **Nhánh Git:** `feature/eduquiz-subject-chapter` | **Tech Stack:** Java 21, Spring Boot 3.3.5, Spring Security 6, JPA/Hibernate, Thymeleaf, Bootstrap 5.3, Chart.js 4.4.4, Apache PDFBox 2.0.31, MySQL 8.0 / H2.

---

## 1. Kiến Trúc & Các Điểm Đã Gia Cố Kỹ Thuật

1. **Chống IDOR ở tầng Service:**
   - Mọi thao tác đọc/sửa/xóa/thống kê đều xác minh quyền sở hữu theo `teacherId` hoặc `studentId` (`getSubjectByIdAndTeacher`, `getExamAndVerifyOwner`, `getAttemptAndVerifyOwner`, `getExamAndVerifyPermission`).
2. **Mã hóa AES-GCM API Key & Fail-fast cấu hình:**
   - `AiConfigServiceImpl` mã hóa API Key trước khi ghi `system_settings` bằng `AES/GCM/NoPadding` (12-byte random IV, 128-bit tag, tiền tố `enc:v1:`), che key ở UI (`maskApiKey`) và log (`redactApiKeyFromText`).
   - Khi chạy profile ngoài `dev`/`h2`/`test` (ví dụ `mysql`), `@PostConstruct` và `resolveAesKey()` fail-fast nếu thiếu `AI_ENCRYPTION_SECRET`.
3. **Khóa `/h2-console/**`:**
   - Tắt mặc định qua `H2_CONSOLE_ENABLED=false` trong `application-h2.properties`.
   - `SecurityConfig` bỏ `permitAll()`, mặc định `denyAll()`, chỉ mở khi bật flag trên profile `h2`/`dev` và bắt buộc `ROLE_ADMIN`.
4. **Chống Race Condition lượt thi:**
   - `StudentExamServiceImpl.startOrResumeExam` kết hợp `PESSIMISTIC_WRITE` (`UserRepository.findByIdForUpdate`), double-checked locking, unique constraint `uk_attempt_exam_student_lock` trên `exam_attempts(attempt_lock_key)` và xử lý `DataIntegrityViolationException`.
5. **Chấm & chia điểm chính xác `10.00`:**
   - `ExamServiceImpl.rebalanceExamPoints` và `DataSeeder` tính bằng `BigDecimal`, dồn phần dư `10.00 - sum(các câu trước)` vào câu cuối; `gradeAttempt` cộng điểm bằng `BigDecimal`.
6. **Khử truy vấn N+1 ở Thống kê Đề thi:**
   - `ExamStatisticsServiceImpl.computeQuestionErrorStats` batch fetch 1 lần qua `examQuestionRepository.findByExam_IdOrderByQuestionOrderAsc` và `attemptAnswerRepository.findByAttempt_IdIn(attemptIds)` thay vì lặp N lần `buildExamResultResponseDTO`.
7. **Chống gian lận thực chất trong Phòng thi:**
   - Phòng thi (`take.html`) tách khỏi layout chính và loại bỏ hoàn toàn `#aiFloatingWidget`.
   - JS bắt `visibilitychange` + `blur` (debounce `1500 ms`), gửi audit về `POST /api/student/attempts/{attemptId}/violations` (có IDOR guard) lưu bảng `exam_attempt_violations` và đếm `violation_count`.
   - Backend `AiAssistantRestController` kiểm tra `hasActiveInProgressAttempt(studentId)` — chặn cứng HTTP `403 Forbidden` nếu sinh viên đang thi dù mở tab mới.
8. **AI Pipeline (PDFBox -> LLM -> Review -> Ngân hàng câu hỏi):**
   - Hỗ trợ đa provider (Google Gemini `gemini-2.5-flash` / fallback 503 `gemini-2.5-flash-lite`, Groq, OpenRouter, Ollama Local).
   - `PdfExtractorServiceImpl` bỏ giới hạn cứng 15 trang (cấu hình `pdf.extract.max-pages`, mặc định `40`), tách chunk theo ranh giới đoạn và thông báo rõ giới hạn chưa hỗ trợ OCR cho PDF scan.
   - `GeminiAiServiceImpl` dùng chunk budget theo provider (`6.000` ký tự cho Ollama local, `12.000` cho cloud), phân bổ quota theo tỷ lệ độ dài + backfill pass + dedup, sửa JSON lỗi (`repairJsonArray`), unwrap `{"questions": [...]}` và retry 1 lần khi JSON hỏng.

---

## 2. Trạng Thái Kiểm Chứng: Đã Chạy Thật vs Phụ Thuộc Môi Trường Demo

### A. Đã kiểm chứng thật trên máy phát triển
* **Bộ kiểm thử tự động (`mvn test -q`):** **27 Test Suites / 279 Tests — 0 Failures, 0 Errors, 0 Skipped** (`27.56s`), gồm cả unit tests Mockito, MockMvc integration tests (`SecurityAndAuthTests`) và SQL lint (`MigrationScriptsLintTests`).
* **Live HTTP Smoke Test (`127.0.0.1:8099`, `jdbc:h2:mem:smokedb;MODE=MySQL`):**
  * `GET /login` -> `200` (`25 ms`)
  * `GET /h2-console/` (anonymous) -> `302` (chuyển hướng `/login`, không public)
  * `GET /admin/settings` (`admin`) -> `200` (`59 ms`, hiển thị `gemini-2.5-flash`)
  * `GET /teacher/ai-generator` (`teacher`) -> `200` (`28 ms`, hiển thị giới hạn `40` trang)
  * `GET /student/attempts/{id}/take` (`student2`) -> `200` (`69 ms`, chứa `visibilitychange`, `/violations`, không chứa `aiFloatingWidget`)
  * `POST /api/ai/assistant/chat` khi đang `IN_PROGRESS` -> **`403 Forbidden`** (`62 ms`)
  * `POST /api/student/attempts/{id}/violations` -> **`200 OK`** (`11 ms`, `recorded: true, violationCount: 1`)
  * `POST /student/attempts/{id}/submit` -> `302` (`/result`), sau nộp bài endpoint AI mở khóa `403`.
* **Live AI Benchmark (Ollama Local `qwen2.5:3b`, Q4_K_M):** xem chi tiết tại `docs/benchmark-ai.md`:
  * `de1.pdf` (2 trang, 4.074 ký tự, 3 câu): PDFBox `203 ms`, AI `14.390 ms`, JSON hợp lệ `100%`, đạt `3/3` câu.
  * Bài giảng CSDL (1 trang, 975 ký tự, 5 câu): PDFBox `5 ms`, AI `15.771 ms`, JSON hợp lệ `100%`, đạt `5/5` câu.
  * Tài liệu dài multi-chunk (13.564 ký tự -> 3 chunks budget `6.000`, 4 câu): AI `21.876 ms`, JSON hợp lệ `100%`, đạt đủ `4/4` câu (`2 + 1 + 1`).
  * Trợ lý AI học tập (`ROLE_STUDENT`): `4.288 ms`, trả lời 950 ký tự đúng kiến thức.

### B. Phụ thuộc môi trường máy demo (cần chạy trước giờ bảo vệ)
* **Google Gemini Live (`gemini-2.5-flash`):** Chưa đo được latency/chất lượng live do thiếu `GEMINI_API_KEY` thật -> chạy `scripts/benchmark-gemini-live.ps1` khi có key.
* **MySQL 8.0 + Migration `V2`–`V5` live:** Chưa chạy thực tế do máy phát triển không cài MySQL/Docker -> chạy `scripts/smoke-mysql-v5.ps1` trên máy demo có MySQL 8.0 / Docker.

---

## 3. Kịch Bản Demo Bảo Vệ 5 Phút (Không Trượt)

1. **0:00 – 0:45 | Trang chủ & Đăng nhập phân quyền (`/` -> `/login`)**
   - Mở `http://localhost:8080`, nhấn mạnh giao diện học thuật Swiss Editorial (`DESIGN.md`) và tính năng thử tài khoản bị khóa (`locked_user`) bị Spring Security chặn.
2. **0:45 – 1:30 | Admin cấu hình AI & Giám sát (`/admin/settings`, `/admin/exams`)**
   - Đăng nhập `admin` / `Admin@123`. Vào **Cài đặt AI**, chỉ rõ API key lưu DB được mã hóa `AES-GCM` (`enc:v1:`), giao diện chỉ hiển thị mask (`AIzaSy••••••••`), bấm **Kiểm tra kết nối** với Gemini (`gemini-2.5-flash`) hoặc Ollama local.
3. **1:30 – 2:45 | Giảng viên Số hóa PDF AI -> Tạo đề Ma trận (`/teacher/ai-generator`, `/teacher/exams`)**
   - Đăng nhập `teacher` / `Teacher@123`. Upload PDF -> AI sinh câu hỏi -> sửa trực tiếp một câu trên màn hình preview (Human-in-the-loop) rồi lưu vào Ngân hàng câu hỏi.
   - Mở đề thi `DRAFT`, trình bày chia điểm `BigDecimal` tổng chuẩn `10.00`, bốc câu theo ma trận Chương/Độ khó.
4. **2:45 – 4:15 | Sinh viên Thi trực tuyến & Chống gian lận (`/student/exams` -> `/take` -> `/result`)**
   - Đăng nhập `student1` / `Student@123`, vào thi đề đang mở.
   - Chỉ rõ: trang thi **không** có AI widget, đáp án đúng không gửi xuống client; thử chuyển tab trình duyệt -> badge đếm **Rời màn hình: 1** bật lên (ghi nhận bảng `exam_attempt_violations`); mở tab thứ 2 gọi Trợ lý AI -> bị chặn `403`.
   - Chọn đáp án (Auto-save) -> Nộp bài -> xem điểm + giải thích + AI ôn tập điểm yếu.
5. **4:15 – 5:00 | Thống kê Phổ điểm & Benchmark (`/teacher/exams/{id}/results`)**
   - Quay lại `teacher` xem phổ điểm 5 khoảng Chart.js, tỷ lệ câu làm sai (batch query chống N+1), cột số lần rời màn hình và xuất CSV (UTF-8 BOM + chống Formula Injection). Kết thúc bằng số liệu `279/279` tests và `docs/benchmark-ai.md`.
