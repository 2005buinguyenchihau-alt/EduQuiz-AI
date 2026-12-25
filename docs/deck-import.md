# EduQuiz AI — Hệ Thống Số Hóa Ngân Hàng Câu Hỏi & Thi Trực Tuyến Tích Hợp AI

**Đồ án Chuyên ngành Công nghệ Thông tin**  
Java 21 • Spring Boot 3.3.5 • Spring Security 6 • Spring Data JPA • Thymeleaf • MySQL 8.0 / H2 • Apache PDFBox • Multi-Provider AI  
Mốc phát hành: tag `v1.0-defense` (`1c142dd`) • HEAD `160eb8b`

---

## Bài Toán & Mục Tiêu Hệ Thống

- **Vấn đề thực tế:**
  - Giảng viên tốn nhiều thời gian biên soạn câu hỏi trắc nghiệm thủ công từ giáo trình PDF.
  - Dùng chatbot AI rời rạc không gắn được câu hỏi vào đúng cấu trúc **Môn học / Chương / Độ khó** và không có bước kiểm duyệt trước khi đưa vào đề thi.
  - Thi trực tuyến thiếu lớp chặn gian lận ở backend, dễ bị lệch tổng điểm khi chia lẻ thang `10.00` và chậm khi thống kê lớp đông.
- **Mục tiêu giải quyết:**
  - Số hóa vòng đời khảo thí cho **3 vai trò** (`ADMIN`, `TEACHER`, `STUDENT`).
  - Hỗ trợ **3 dạng câu hỏi** (`SINGLE_CHOICE`, `MULTIPLE_CHOICE`, `TRUE_FALSE`) và **3 mức độ** (`EASY`, `MEDIUM`, `HARD`).

---

## Kiến Trúc Phân Tầng & Cơ Sở Dữ Liệu

- **Quy mô mã nguồn:** `136` file Java (`9.372` dòng code), `31` template Thymeleaf, `12` cặp Service/Impl, `27` file test.
- **Kiến trúc:** Spring MVC + REST Controllers -> Service Layer (IDOR guards) -> Spring Data JPA / Criteria Specifications -> MySQL 8.0 / H2 (`MODE=MySQL`).
- **CSDL 11 bảng chính + bảng audit (`V5`):**
  - `roles`, `users`, `subjects`, `chapters`, `questions`, `question_options`, `exams`, `exam_questions`, `exam_attempts`, `attempt_answers`, `system_settings`, `exam_attempt_violations`.
  - **Snapshot Audit** trên `attempt_answers` (`question_content_snapshot`, `selected_option_content_snapshot`) bảo toàn lịch sử bài làm khi câu hỏi bị sửa về sau.

---

## Pipeline AI Số Hóa PDF & Đa Provider

- **Đa nhà cung cấp tập trung qua `AiConfigServiceImpl`:**
  - Google Gemini (mặc định `gemini-2.5-flash`, fallback HTTP 503 sang `gemini-2.5-flash-lite`), Groq, OpenRouter và **Ollama Local** (`qwen2.5:3b` / `qwen2.5:7b`).
- **Pipeline xử lý PDF (`PdfExtractorServiceImpl` -> `GeminiAiServiceImpl`):**
  - Trích xuất tối đa `40` trang/lần (`pdf.extract.max-pages`), từ chối PDF scan và báo rõ giới hạn chưa tích hợp OCR.
  - Chia chunk thích ứng theo ngữ cảnh provider (`6.000` ký tự cho Ollama 4K context, `12.000` ký tự cho cloud API).
  - Phân bổ quota theo tỷ lệ độ dài + **backfill pass** (tối đa 2 lượt) + dedup nội dung trùng.
  - Tự sửa JSON (`repairJsonArray`), unwrap `{"questions": [...]}` và retry tối đa 1 lần trước khi báo lỗi nghiệp vụ sạch.
  - **Human-in-the-loop:** Giảng viên rà soát và sửa trực tiếp trên UI trước khi lưu vào ngân hàng.

---

## Phòng Thi Trực Tuyến & Chống Gian Lận Thực Chất

- **Chống race condition tạo 2 lượt thi (`startOrResumeExam`):**
  - Khóa `PESSIMISTIC_WRITE` (`findByIdForUpdate`) + double-checked locking + unique constraint `uk_attempt_exam_student_lock` + bắt `DataIntegrityViolationException`.
- **Bảo mật nội dung bài thi:**
  - `ExamTakeResponseDTO` tuyệt đối không trả `isCorrect` hay `explanation` xuống client; xáo câu hỏi ổn định theo seed `attempt.getId() * 31L + 17L`.
- **Giám sát & AI Gate ở tầng Backend:**
  - Tách riêng `take.html` (không nhúng `#aiFloatingWidget`); JS bắt `visibilitychange`/`blur` (debounce `1500 ms`) gửi về `POST /api/student/attempts/{id}/violations`.
  - `AiAssistantRestController` kiểm tra `hasActiveInProgressAttempt(studentId)` — chặn cứng **HTTP `403`** nếu sinh viên đang thi (`IN_PROGRESS` còn hạn), kể cả khi mở tab thứ 2.

---

## Bảo Mật Hệ Thống & Độ Chính Xác Nghiệp Vụ

- **Mã hóa API Key (`AES/GCM/NoPadding`):**
  - Lưu dạng `enc:v1:<Base64(iv + ciphertext)>`; tự động **fail-fast** khi chạy profile ngoài `dev`/`h2`/`test` mà thiếu `AI_ENCRYPTION_SECRET`; mask/redact key trên UI và log.
- **Khóa `/h2-console/**`:**
  - Tắt mặc định (`H2_CONSOLE_ENABLED=false`), `denyAll()` mặc định, chỉ mở cho `ROLE_ADMIN` khi bật ở profile `h2`/`dev`.
- **Độ chính xác & Hiệu năng:**
  - Chia điểm và chấm điểm bằng `BigDecimal`, dồn phần dư vào câu cuối -> tổng điểm luôn chính xác **`10.00`**.
  - Khử lỗi N+1 ở `ExamStatisticsServiceImpl` bằng 1 batch query `findByAttempt_IdIn(attemptIds)`.
  - Xuất CSV có **UTF-8 BOM** và chống **CSV Formula Injection** (`=`, `+`, `-`, `@`, `\t`, `\r`).

---

## Tổng Hợp 9 Hạng Mục Cải Tiến (Trước vs Sau)

| # | Hạng mục | Trước sửa | Sau sửa |
| :-: | :--- | :--- | :--- |
| 1 | Model Gemini mặc định | `gemini-3.8-flash` (không tồn tại) | `gemini-2.5-flash` / `gemini-2.5-flash-lite` |
| 2 | `/h2-console/**` | `permitAll()` + bật mặc định | `H2_CONSOLE_ENABLED=false`, chỉ `ROLE_ADMIN` ở `h2`/`dev` |
| 3 | API Key trong DB | Lưu plaintext | `AES-GCM` (`enc:v1:...`) + fail-fast non-dev |
| 4 | Chống gian lận | Chỉ `beforeunload` + system prompt | `visibilitychange`/`blur` DB audit + chặn AI chat `403` |
| 5 | Race condition lượt thi | Có thể tạo trùng lượt thi | `PESSIMISTIC_WRITE` + `uk_attempt_exam_student_lock` |
| 6 | Chia điểm tổng `10.00` | Dư/thiếu (`9.99` / `10.01`) | `BigDecimal` dồn phần dư vào câu cuối = `10.00` |
| 7 | Thống kê đề thi | N+1 query theo từng attempt | Batch fetch `findByAttempt_IdIn` |
| 8 | Pipeline PDF -> AI | Cứng 15 trang, thiếu chunking/retry | Max `40` trang, chunk `6k`/`12k`, backfill + `repairJsonArray` + 1 retry |
| 9 | Test & Vệ sinh repo | Ghi nhầm MySQL trên H2; file rác | **`279/279`** tests pass, SQL lint `V2`–`V5`, dọn `docs/archive/` |

---

## Kết Quả Kiểm Chứng Tự Động & Live HTTP Smoke Test

- **Bộ kiểm thử tự động (`mvn test -q`):**
  - **27/27 Test Suites • 279/279 Tests Pass** (`0` fail, `0` error, `0` skipped).
- **Live HTTP Smoke Test trên server thật (`127.0.0.1:8099`, `h2:mem:smokedb`):**
  - `GET /login` -> `200` (`25 ms`) | `GET /h2-console/` (anonymous) -> `302` (`/login`)
  - `GET /admin/settings` (`admin`) -> `200` (`59 ms`) | `GET /teacher/ai-generator` (`teacher`) -> `200` (`28 ms`)
  - `GET /student/attempts/18/take` (`student2`) -> `200` (`69 ms`, không có AI widget)
  - `POST /api/ai/assistant/chat` khi đang `IN_PROGRESS` -> **`403 Forbidden`** (`62 ms`)
  - `POST /api/student/attempts/17/violations` -> **`200 OK`** (`11 ms`, `violationCount: 1`)

---

## Thực Nghiệm Benchmark Ollama (`qwen2.5:3b`) & Giới Hạn

| Kịch bản đo (`127.0.0.1:11434`) | Đầu vào | AI Latency | JSON hợp lệ | Kết quả |
| :--- | :--- | :---: | :---: | :--- |
| Case 1: PDF thật (`de1.pdf`) | Trang 1–2, `4.074` ký tự, 3 câu | `14.390 ms` | **100%** (lần 1) | `3/3` câu hợp lệ |
| Case 2: Bài giảng CSDL | 1 trang, `975` ký tự, 5 câu | `15.771 ms` | **100%** (lần 1) | `5/5` câu hợp lệ |
| Case 3 (Trước tối ưu chunk) | `14.800` ký tự, budget `12k` (2 chunks) | `9.280 ms` | 100% | `2/4` câu (hụt quota) |
| Case 3 (Sau tối ưu `6k` + tỷ lệ) | `13.564` ký tự, budget `6k` (3 chunks) | **`21.9s`** (`21.876 ms`) | **100%** (lần 1) | **`4/4` câu** (`2+1+1`) |
| Case 4: Trợ lý AI học tập | Phân biệt `WHERE` vs `HAVING` | `4.288 ms` | Plain text | `950` ký tự, đúng kiến thức |

- **Minh bạch ranh giới kiểm chứng:**
  - Chưa đo live `gemini-2.5-flash` và migration `V2`–`V5` trên MySQL daemon do máy dev không có `GEMINI_API_KEY` và MySQL/Docker (đã chuẩn bị sẵn `scripts/benchmark-gemini-live.ps1` và `scripts/smoke-mysql-v5.ps1`).

---

## Demo Trực Tiếp 5 Phút & Hướng Phát Triển

- **Kịch bản Demo 5 Chặng:**
  1. `Auth & Lock`: `locked_user` bị chặn + `/h2-console/` không public.
  2. `Admin AI`: `/admin/settings` mask key, `AES-GCM`, test kết nối Ollama `qwen2.5:3b` / Gemini.
  3. `Teacher PDF & Matrix`: Sinh câu hỏi từ PDF -> sửa preview -> tạo đề ma trận điểm `10.00`.
  4. `Student Exam`: Thi thử -> chuyển tab ghi nhận vi phạm -> tab 2 hỏi AI bị chặn `403` -> nộp bài & AI ôn tập điểm yếu.
  5. `Statistics & CSV`: Chart.js 5 khoảng phổ điểm -> tỷ lệ câu sai -> xuất CSV UTF-8 BOM.
- **Hướng phát triển:** Tích hợp OCR (Tesseract) cho PDF scan, giám sát thi thời gian thực qua WebSocket và chạy benchmark đối chiếu trên `gemini-2.5-flash` / MySQL 8.0.
