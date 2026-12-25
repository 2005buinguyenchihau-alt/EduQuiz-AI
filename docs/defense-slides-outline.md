# Dàn Ý Slide Bảo Vệ Đồ Án — EduQuiz AI (`v1.0-defense`)

> **Thời lượng trình bày gợi ý:** 7–10 phút (9 slides + Demo trực tiếp 5 phút)  
> **Nguồn số liệu:** Toàn bộ số liệu lấy trực tiếp từ `mvn test`, `docs/benchmark-ai.md`, `docs/defense-checklist.md`, `docs/defense-qa-sheet.md`.

---

## 1. Dàn Ý 9 Slides Bảo Vệ

### Slide 1: Trang bìa — EduQuiz AI
* **Tiêu đề:** EduQuiz AI — Hệ thống Số hóa Ngân hàng Câu hỏi & Thi Trực tuyến Tích hợp AI
* **Ý chính:** Tên đề tài, thành viên/GVHD, công nghệ cốt lõi (Java 21, Spring Boot 3.3.5, Spring Security 6, MySQL 8.0 / H2, Apache PDFBox, Multi-Provider AI).
* **Số liệu / Minh chứng từ repo:** `README.md`, `pom.xml`, tag phát hành `v1.0-defense`.
* **Ghi chú thuyết trình:** Giới thiệu ngắn gọn bối cảnh: giảng viên tốn nhiều thời gian biên soạn câu hỏi từ giáo trình PDF và sinh viên cần nền tảng thi trực tuyến minh bạch, có phản hồi ôn tập cá nhân hóa.

### Slide 2: Bài toán & Mục tiêu đồ án
* **Tiêu đề:** Khoảng trống thực tế & Mục tiêu giải quyết
* **Ý chính:**
  - Số hóa câu hỏi thủ công tốn thời gian; dùng chatbot rời rạc không gắn với cấu trúc Môn/Chương/Độ khó.
  - Thi trực tuyến dễ gặp rủi ro gian lận (chuyển tab, hỏi AI song song), sai lệch điểm khi chia lẻ và chậm ở thống kê lớp đông.
* **Số liệu / Minh chứng từ repo:** 3 nhóm người dùng (`ADMIN`, `TEACHER`, `STUDENT`), 3 dạng câu hỏi (`SINGLE_CHOICE`, `MULTIPLE_CHOICE`, `TRUE_FALSE`), 3 mức độ (`EASY`, `MEDIUM`, `HARD`).
* **Ghi chú thuyết trình:** Nhấn mạnh bài toán không chỉ là "gọi API AI", mà là đưa AI vào đúng quy trình khảo thí có kiểm duyệt và an toàn dữ liệu.

### Slide 3: Kiến trúc tổng thể & Cơ sở dữ liệu
* **Tiêu đề:** Kiến trúc phân tầng Spring Boot & Mô hình 11 bảng CSDL
* **Ý chính:**
  - Kiến trúc MVC + REST + Service Layer + Spring Data JPA (`136` file Java, `31` template Thymeleaf, `12` cặp Service/Impl).
  - 11 bảng CSDL gồm `roles`, `users`, `subjects`, `chapters`, `questions`, `question_options`, `exams`, `exam_questions`, `exam_attempts`, `attempt_answers` (Snapshot Audit), `system_settings`, plus bảng `exam_attempt_violations` (`V5`).
* **Số liệu / Minh chứng từ repo:** `README.md`, `ExamAttempt.java`, `AttemptAnswer.java`, `V2`–`V5` trong `src/main/resources/db/migration/`.
* **Ghi chú thuyết trình:** Chỉ rõ Snapshot Audit trên `attempt_answers` giúp bảo toàn lịch sử bài làm ngay cả khi giảng viên chỉnh sửa nội dung câu hỏi sau này.

### Slide 4: Pipeline AI Số hóa PDF & Trợ lý AI Đa Provider
* **Tiêu đề:** Pipeline PDF -> Chunking -> JSON Repair -> Human-in-the-loop
* **Ý chính:**
  - Hỗ trợ đa provider (`Gemini`, `Groq`, `OpenRouter`, `Ollama Local`), mặc định `gemini-2.5-flash` và fallback 503 sang `gemini-2.5-flash-lite`.
  - PDFBox trích xuất tối đa `40` trang/lần (`pdf.extract.max-pages`), chặn PDF scan và báo rõ giới hạn OCR.
  - Chunking thích ứng (`6.000` ký tự/chunk cho Ollama 4K context, `12.000` cho cloud), phân bổ quota theo tỷ lệ độ dài + backfill pass + dedup, sửa JSON lỗi (`repairJsonArray`) và retry 1 lần.
* **Số liệu / Minh chứng từ repo:** `PdfExtractorServiceImpl.java`, `GeminiAiServiceImpl.java`, `teacher/ai-generator.html`, `20` unit tests Gemini + `9` tests PDF.
* **Ghi chú thuyết trình:** Giải thích tại sao bắt buộc có bước giảng viên duyệt/sửa câu hỏi trước khi lưu vào Ngân hàng câu hỏi.

### Slide 5: Luồng Phòng thi Trực tuyến & Chống gian lận thực chất
* **Tiêu đề:** Bảo vệ toàn vẹn kỳ thi: Từ lúc Bắt đầu tới Nộp bài
* **Ý chính:**
  - Chống race condition tạo 2 lượt thi: `PESSIMISTIC_WRITE` (`findByIdForUpdate`) + double-checked locking + unique constraint `uk_attempt_exam_student_lock` + catch `DataIntegrityViolationException`.
  - Không gửi `isCorrect`/`explanation` xuống client khi thi; seed xáo câu hỏi cố định theo `attempt.getId() * 31L + 17L`.
  - Bắt `visibilitychange`/`blur` gửi về `POST /api/student/attempts/{id}/violations` và backend chặn HTTP `403` mọi yêu cầu `/api/ai/assistant/chat` khi sinh viên đang có lượt thi `IN_PROGRESS` còn hạn.
* **Số liệu / Minh chứng từ repo:** `StudentExamServiceImpl.java`, `AiAssistantRestController.java`, `take.html`, live smoke test `403` (`62 ms`) và `200` violation log (`11 ms`).
* **Ghi chú thuyết trình:** Nhấn mạnh điểm khác biệt giữa "chống gian lận bằng prompt" và "chặn cứng ở tầng backend API".

### Slide 6: Bảo mật hệ thống & Độ chính xác nghiệp vụ
* **Tiêu đề:** Gia cố Bảo mật (AES-GCM, H2 Lock, IDOR) & Chia điểm `10.00`
* **Ý chính:**
  - Mã hóa `AES/GCM/NoPadding` (`enc:v1:...`) API Key trong `system_settings`; fail-fast khi profile ngoài `dev`/`h2`/`test` thiếu `AI_ENCRYPTION_SECRET`.
  - Khóa `/h2-console/**` (`H2_CONSOLE_ENABLED=false` mặc định; chỉ mở cho `ROLE_ADMIN` ở `h2`/`dev`).
  - Kiểm tra ownership chống IDOR ở mọi service; chia điểm `BigDecimal` tổng chuẩn `10.00`; khử N+1 ở thống kê bằng `findByAttempt_IdIn`; xuất CSV UTF-8 BOM chống Formula Injection.
* **Số liệu / Minh chứng từ repo:** `SecurityConfig.java`, `AiConfigServiceImpl.java`, `ExamServiceImpl.java`, `ExamStatisticsServiceImpl.java`.
* **Ghi chú thuyết trình:** Dùng ví dụ đề 3 câu (`3.33 + 3.33 + 3.34 = 10.00`) và thống kê lớp đông chỉ tốn 2 batch query thay vì N+1.

### Slide 7: Kiểm thử tự động & Cải tiến Trước – Sau
* **Tiêu đề:** Kết quả Kiểm thử (`279/279` pass) & 9 Hạng mục Đã Gia Cố
* **Ý chính:** Trình bày bảng tổng hợp Trước–Sau 9 hạng mục và kết quả `mvn test` + Live HTTP Smoke Test (`127.0.0.1:8099`).
* **Số liệu / Minh chứng từ repo:** **27 Test Suites / 279 Tests pass** (`0 fail, 0 error, 0 skip`, `12.76s`–`27.56s`), `docs/defense-qa-sheet.md`.
* **Ghi chú thuyết trình:** Khẳng định mọi điểm yếu kỹ thuật phát hiện qua audit đều đã có test tự động khóa hồi quy.

### Slide 8: Thực nghiệm Benchmark AI (Ollama Local) & Giới hạn đã biết
* **Tiêu đề:** Số liệu đo thực tế với `qwen2.5:3b` & Minh bạch ranh giới kiểm chứng
* **Ý chính:** Trình bày bảng benchmark 4 kịch bản thực tế trên `qwen2.5:3b`, lý do tách `6.000` ký tự cho Ollama để khắc phục lỗi hụt quota `2/4 -> 4/4`. Nêu thẳng các phần chưa chạy live do thiếu `GEMINI_API_KEY` / MySQL daemon và giới hạn chưa có OCR cho PDF scan.
* **Số liệu / Minh chứng từ repo:** `docs/benchmark-ai.md`, `scripts/benchmark-gemini-live.ps1`, `scripts/smoke-mysql-v5.ps1`.
* **Ghi chú thuyết trình:** Hội đồng đánh giá rất cao sự trung thực khi phân tách rõ số liệu đã đo vs phần phụ thuộc môi trường ngoài.

### Slide 9: Demo trực tiếp & Hướng phát triển
* **Tiêu đề:** Demo hệ thống (5 phút) & Lộ trình nâng cấp
* **Ý chính:**
  - Demo 5 chặng: Auth -> Admin AI Settings -> Teacher PDF/Matrix -> Student Exam/Anti-cheat -> Teacher Statistics/CSV.
  - Hướng phát triển: tích hợp OCR (Tesseract) cho PDF scan, chạy benchmark đối chiếu thêm với `gemini-2.5-flash` và mở rộng giám sát thi theo thời gian thực (WebSocket).
* **Số liệu / Minh chứng từ repo:** `docs/defense-checklist.md`, `docs/pre-demo-runbook.md`.
* **Ghi chú thuyết trình:** Chuyển mượt sang cửa sổ trình duyệt đã chuẩn bị sẵn cho phần demo 5 phút.

---

## 2. Bảng Tóm Tắt Trước – Sau 9 Hạng Mục

| # | Hạng mục | Trước sửa | Sau sửa |
| :-: | :--- | :--- | :--- |
| 1 | Model Gemini mặc định | `gemini-3.8-flash` / `3.5-flash-lite` (không tồn tại) | `gemini-2.5-flash` / `gemini-2.5-flash-lite` |
| 2 | `/h2-console/**` | `permitAll()` + bật mặc định | `H2_CONSOLE_ENABLED=false`, chỉ `ROLE_ADMIN` ở `h2`/`dev` |
| 3 | API Key trong DB | Lưu plaintext | Mã hóa `AES-GCM` (`enc:v1:...`) + fail-fast non-dev |
| 4 | Chống gian lận thi | Chỉ `beforeunload` + prompt | `visibilitychange`/`blur` audit DB + chặn AI chat `403` khi `IN_PROGRESS` |
| 5 | Race condition lượt thi | Có thể tạo trùng lượt thi | `PESSIMISTIC_WRITE` + `uk_attempt_exam_student_lock` + catch duplicate |
| 6 | Chia điểm tổng `10.00` | Dư/thiếu (`9.99` / `10.01`) | `BigDecimal` dồn phần dư vào câu cuối = đúng `10.00` |
| 7 | Thống kê đề thi | N+1 query theo từng attempt/question | Batch fetch `findByAttempt_IdIn` |
| 8 | Pipeline PDF -> AI | Cắt cứng 15 trang, thiếu chunking/retry | Max 40 trang, chunk `6k`/`12k`, backfill + dedup + `repairJsonArray` + 1 retry |
| 9 | Test & Vệ sinh repo | `@DisplayName` ghi nhầm MySQL; file rác ở root | `279/279` tests pass, SQL lint `V2`–`V5`, dọn vào `docs/archive/` |

---

## 3. Bảng Benchmark Ollama (`qwen2.5:3b`, Q4_K_M trên `127.0.0.1:11434`)

| Kịch bản đo | Đầu vào | PDFBox | AI Latency | JSON hợp lệ | Kết quả |
| :--- | :--- | :---: | :---: | :---: | :--- |
| Case 1: PDF thật (`de1.pdf`) | Trang 1–2, 4.074 ký tự, 3 câu `MEDIUM` | `203 ms` | `14.390 ms` | **100%** (lần 1) | **3/3 câu** hợp lệ |
| Case 2: Bài giảng CSDL | 1 trang, 975 ký tự, 5 câu `MEDIUM` | `5 ms` | `15.771 ms` | **100%** (lần 1) | **5/5 câu** hợp lệ |
| Case 3 (Trước tối ưu chunk) | 14.800 ký tự, budget 12k (2 chunks), 4 câu | — | `9.280 ms` | 100% | **2/4 câu** (hụt quota) |
| Case 3 (Sau tối ưu `6k` + tỷ lệ) | 13.564 ký tự, budget 6k (3 chunks), 4 câu | — | `21.876 ms` | **100%** (lần 1) | **4/4 câu** (`2+1+1`) |
| Case 4: Trợ lý AI học tập | Giải thích `WHERE` vs `HAVING` | — | `4.288 ms` | Plain text | Trả lời 950 ký tự, đúng kiến thức |

---

## 4. Kịch Bản Dự Phòng Khi Gặp Sự Cố Demo

| Tình huống rủi ro | Phương án xử lý ngay tại chỗ |
| :--- | :--- |
| **Mất mạng / không có `GEMINI_API_KEY`** | Chuyển sang **Ollama Local** đã cài sẵn model `qwen2.5:3b` trên máy: bật `ollama serve`, vào `/admin/settings` chọn preset **Ollama Local** (`http://localhost:11434/v1`, model `qwen2.5:3b`) -> Bấm **Kiểm tra kết nối** -> toàn bộ Số hóa PDF & Trợ lý AI chạy offline 100%. |
| **Cả Ollama cũng chưa bật kịp / lỗi AI** | Hệ thống quản lý Môn học, Ngân hàng câu hỏi thủ công, Ma trận đề thi, Phòng thi Auto-save, Chống gian lận, Chấm điểm & Thống kê Chart.js vẫn chạy bình thường 100% với **108+ câu hỏi & 16 lượt thi mẫu** từ `DataSeeder`; dùng `docs/benchmark-ai.md` để trình bày kết quả AI đã đo. |
| **Máy hội đồng không có MySQL 8.0** | Chạy mặc định bằng profile `h2` (`MODE=MySQL`, zero-config) cho toàn bộ demo web, đồng thời mở `docs/mysql-migration-checklist.md` và `scripts/smoke-mysql-v5.ps1` để chứng minh tính sẵn sàng triển khai MySQL 8.0. |
