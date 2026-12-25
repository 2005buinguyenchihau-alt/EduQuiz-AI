# Bộ Thẻ Phản Biện & Tổng Kết Bảo Vệ — EduQuiz AI (`v1.0-defense`)

> **Baseline kiểm chứng:** `mvn test` **27/27 test suites, 279/279 tests pass** (0 fail, 0 error, 0 skip) • Live HTTP Smoke Test (`127.0.0.1:8099`) • Live Ollama `qwen2.5:3b` benchmark (`docs/benchmark-ai.md`).

---

## 1. Bảng So Sánh 9 Hạng Mục: Trước Sửa vs Sau Sửa

| # | Hạng mục | Trước sửa (Rủi ro) | Sau sửa (Cơ chế & File) | Mức kiểm chứng |
| :-: | :--- | :--- | :--- | :--- |
| **1** | Model Gemini mặc định | `gemini-3.8-flash` / `3.5-flash-lite` không tồn tại -> lỗi 404 khi gọi Gemini API | Đổi sang `gemini-2.5-flash` và fallback `gemini-2.5-flash-lite` (`AiConfigService.java`, `GeminiConfig.java`, `application.properties`, `settings.html`, `README.md`) | Unit (`MockRestServiceServer`) + Live HTTP render `settings.html` (`200`) |
| **2** | Khóa `/h2-console/**` | `permitAll()` toàn cục + tắt CSRF + bật H2 console mặc định (`sa` không pass) | Tắt mặc định (`H2_CONSOLE_ENABLED=false`), `denyAll()` mặc định, chỉ mở cho `ROLE_ADMIN` khi profile `h2`/`dev` bật flag (`SecurityConfig.java`, `application-h2.properties`) | MockMvc (`SecurityAndAuthTests`) + Live HTTP (`302` về `/login`) |
| **3** | Mã hóa API Key DB | Lưu plaintext trong `system_settings` | Mã hóa `AES/GCM/NoPadding` (`enc:v1:...`, 12B IV ngẫu nhiên), fail-fast khi profile ngoài `dev`/`h2`/`test` thiếu `AI_ENCRYPTION_SECRET` (`AiConfigServiceImpl.java`) | Unit (`AiConfigServiceUnitTests`: AES round-trip, legacy fallback, fail-fast `mysql`) |
| **4** | Chống gian lận thi | Chỉ `beforeunload` + nhắc trong system prompt; mở tab mới vẫn dùng được AI | Tách widget khỏi `take.html`; JS bắt `visibilitychange`/`blur` -> `POST /api/student/attempts/{id}/violations` lưu `exam_attempt_violations`; backend `AiAssistantRestController` chặn **`403`** nếu đang có `IN_PROGRESS` attempt còn hạn | Unit + MockMvc + Live HTTP (`403` chat khi đang thi, `200` violation log, mở khóa sau nộp bài) |
| **5** | Race condition lượt thi | Chưa có lock/unique key -> bấm đúp tạo 2 `ExamAttempt` | Double-checked locking `PESSIMISTIC_WRITE` (`findByIdForUpdate`) + `uk_attempt_exam_student_lock` trên `exam_attempts(attempt_lock_key)` + bắt `DataIntegrityViolationException` (`StudentExamServiceImpl.java`, `ExamAttempt.java`) | Unit (`StudentExamServiceUnitTests` giả lập `DataIntegrityViolationException`) |
| **6** | Chia điểm tổng `10.00` | Chia đều `HALF_UP` -> đề 3 câu chỉ đạt `9.99`, đề 7 câu thành `10.01` | Dồn phần dư `10.00 - sum(các câu trước)` vào câu cuối bằng `BigDecimal` (`ExamServiceImpl.java`, `DataSeeder.java`, `gradeAttempt`) | Unit (`ExamServiceUnitTests`: 3 câu, 7 câu, 10 câu = `10.00`) |
| **7** | Lỗi N+1 thống kê đề thi | Vòng lặp từng `ExamAttempt` gọi `buildExamResultResponseDTO` -> ~5.100 query cho 100 SV x 50 câu | Batch fetch 1 lần `findByExam_IdOrderByQuestionOrderAsc` + 1 lần `findByAttempt_IdIn` (`ExamStatisticsServiceImpl.java`) | Unit (`ExamStatisticsServiceUnitTests`: verify 0 lần gọi `buildExamResultResponseDTO`) |
| **8** | Pipeline PDF -> AI | Cắt cứng 15 trang, không chunking, dễ vỡ JSON hoặc thiếu quota | Cấu hình `pdf.extract.max-pages=40`, chunk budget `6k` (Ollama) / `12k` (cloud), phân bổ tỷ lệ + backfill + dedup, `repairJsonArray` + unwrap `{"questions":...}` + 1 retry (`PdfExtractorServiceImpl.java`, `GeminiAiServiceImpl.java`) | Unit (`20` tests Gemini + `9` tests PDF) + Live Ollama `qwen2.5:3b` (`4/4` câu trong `21.9s`) |
| **9** | Test & Vệ sinh repo | `@DisplayName` ghi nhầm MySQL trên H2; 70+ file untracked và rác tài liệu ở root | Chuẩn hóa `AiQuizApplicationTests.java`, thêm test bảo mật/race/backfill/N+1/`MigrationScriptsLintTests`, lưu file nháp vào `docs/archive/` (ignored), commit theo module | `mvn test`: **27 suites / 279 tests pass**; `git status -sb` sạch |

---

## 2. 6 Câu Hỏi Phản Biện Hội Đồng (Trả Lời 30 Giây)

1. **Bảo mật AES-GCM & H2 Console:** *"Tại sao dùng AES-GCM tự mã hóa thay vì để plaintext trong DB, và nếu mất `AI_ENCRYPTION_SECRET` thì sao?"*
   - **Trả lời:** API key bên thứ ba là bí mật có thể đổi động qua giao diện Admin nên không thể băm một chiều như mật khẩu BCrypt; AES-GCM (128-bit auth tag + IV ngẫu nhiên mỗi lần ghi) bảo vệ key khỏi rò rỉ qua dump DB hoặc backup. Ở môi trường ngoài `dev`/`h2`/`test` (như `mysql`), hệ thống fail-fast ngay khi khởi động nếu thiếu `AI_ENCRYPTION_SECRET`, tránh chạy ngầm với khóa mặc định.
2. **Chống race condition thi 2 lần:** *"Nếu sinh viên bấm Bắt đầu thi 2 tab cùng mili-giây thì sao?"*
   - **Trả lời:** `startOrResumeExam` khóa pessimistic `SELECT ... FOR UPDATE` trên bản ghi `User`, kiểm tra lại lượt thi (`double-checked locking`), đồng thời bảng `exam_attempts` có unique constraint `uk_attempt_exam_student_lock` trên cột `examId:studentId`. Nếu vẫn xảy ra va chạm đồng thời, catch `DataIntegrityViolationException` sẽ đọc lại và resume đúng lượt thi đang mở chứ không tạo bản ghi thứ hai.
3. **Chống gian lận & AI Gate `403`:** *"Sinh viên mở tab khác hoặc dùng Postman gọi `/api/ai/assistant/chat` trong lúc đang thi thì sao?"*
   - **Trả lời:** Ngoài việc loại bỏ `#aiFloatingWidget` khỏi `take.html` và ghi log chuyển tab `visibilitychange`/`blur` về `exam_attempt_violations`, backend `AiAssistantRestController` luôn truy vấn `hasActiveInProgressAttempt(studentId)` trước khi gọi LLM. Nếu sinh viên có lượt thi `IN_PROGRESS` còn hạn, server chặn cứng HTTP `403 Forbidden`, không phụ thuộc vào prompt.
4. **Multi-chunk & JSON Repair:** *"Model nhỏ hoặc PDF dài dễ trả JSON hỏng hoặc thiếu số câu yêu cầu?"*
   - **Trả lời:** Pipeline tự động chọn ngân sách chunk theo provider (`6.000` ký tự cho Ollama 4K context, `12.000` ký tự cho cloud API), chia quota theo tỷ lệ độ dài, tự sửa lỗi trailing comma / cắt cụt cuối mảng / bọc `{"questions":...}`, retry tối đa 1 lần khi JSON hỏng và chạy tối đa 2 lượt backfill kèm danh sách tránh trùng lặp để bù đủ số câu.
5. **Khử N+1 ở Thống kê:** *"Trang kết quả giảng viên có chậm khi lớp đông sinh viên không?"*
   - **Trả lời:** Trước đây hàm thống kê câu sai lặp từng lượt thi gây N+1 query (`1 + N*(1+Q)`). Hiện `ExamStatisticsServiceImpl` chỉ thực hiện 1 query lấy cấu trúc câu hỏi đề thi và 1 batch query `findByAttempt_IdIn(attemptIds)` lấy toàn bộ đáp án rồi tổng hợp trong bộ nhớ O(N).
6. **MySQL 8.0 & Migration `V2`–`V5`:** *"Nếu nâng cấp DB thật trên MySQL 8.0 mà cột mới bị lỗi hoặc cần quay lui thì làm thế nào?"*
   - **Trả lời:** Hệ thống tách sẵn các script `V2`–`V5` kèm script rollback tương ứng (`rollback_V2`–`V5`), kiểm tra tự động cặp ngoặc/cú pháp bằng `MigrationScriptsLintTests`, và có sẵn [smoke-mysql-v5.ps1](file:///D:/EduQuiz%20AI/scripts/smoke-mysql-v5.ps1) hỗ trợ cả `mysql` CLI lẫn Docker để chạy apply -> verify -> rollback dry-run -> re-apply trước khi bảo vệ.

---

## 3. Giới Hạn Đã Biết — Không Giấu Giếm

* **Google Gemini Live API (`gemini-2.5-flash`):** Chưa đo latency thực tế do máy phát triển chưa có `GEMINI_API_KEY`; sẵn sàng đo ngay bằng [benchmark-gemini-live.ps1](file:///D:/EduQuiz%20AI/scripts/benchmark-gemini-live.ps1) khi gắn key.
* **MySQL 8.0 Live & Migration `V2`–`V5`:** Chưa chạy thực tế trên MySQL daemon do máy phát triển chưa cài MySQL/Docker; mới kiểm chứng trên H2 `MODE=MySQL` và SQL lint (`MigrationScriptsLintTests`).
* **PDF Scan (OCR):** `PdfExtractorServiceImpl` chỉ trích xuất lớp text qua Apache PDFBox; PDF dạng ảnh scan không có text layer sẽ bị từ chối kèm thông báo giới hạn chưa tích hợp OCR.
* **Model Ollama nhỏ (`qwen2.5:3b`):** Tốc độ chạy CPU/local ~14–22s nhưng đôi lúc có lỗi chính tả tiếng Việt nhẹ, nên màn hình duyệt/sửa trước khi lưu (Human-in-the-loop) là bắt buộc.
