# Báo Cáo Benchmark Thực Nghiệm & Kiểm Chứng Hệ Thống — EduQuiz AI

> **Ngày cập nhật:** 2026-12-25  
> **Môi trường đo:** Windows 11, Java 22.0.2 (Spring Boot 3.3.5, target Java 21), Ollama `0.40.25` (`qwen2.5:3b`, Q4_K_M) trên `127.0.0.1:11434`.

---

## 1. Kết Quả Bộ Kiểm Thử Tự Động (`mvn test`)

| Chỉ số | Kết quả thực tế |
| :--- | :--- |
| Tổng số Test Suites | **27** |
| Tổng số Test Cases | **279** |
| Passed / Failed / Errors / Skipped | **279 / 0 / 0 / 0** |

Các kiểm chứng trọng tâm đã phủ tự động:
* **AES-GCM Fail-fast:** Chặn khởi động / lưu key khi chạy profile ngoài `dev`/`h2`/`test` mà thiếu `AI_ENCRYPTION_SECRET`; giữ fallback cục bộ cho `dev`/`h2`/`test` và tương thích ngược plaintext cũ.
* **Khóa `/h2-console/**`:** Tắt mặc định (`H2_CONSOLE_ENABLED=false`), chỉ mở khi bật flag ở profile `h2`/`dev` và bắt buộc `ROLE_ADMIN`.
* **Chống gian lận:** Chặn `POST /api/ai/assistant/chat` HTTP `403` khi sinh viên có `IN_PROGRESS` attempt còn hạn; endpoint `POST /api/student/attempts/{attemptId}/violations` kiểm tra IDOR và lưu `ExamViolationLog`.
* **Race condition & chia điểm:** Double-checked locking (`PESSIMISTIC_WRITE`) + `uk_attempt_exam_student_lock` + xử lý `DataIntegrityViolationException`; `rebalanceExamPoints` luôn đạt tổng `10.00` (3, 7, 10 câu).
* **Khử N+1 & Lint SQL:** Batch fetch `findByAttempt_IdIn` ở `ExamStatisticsServiceImpl`; `MigrationScriptsLintTests` kiểm tra cặp script forward/rollback `V2`–`V5`.
* **AI Pipeline:** Chia chunk theo provider (`6.000` ký tự cho Ollama local, `12.000` ký tự cho cloud API), phân bổ quota theo tỷ lệ độ dài + backfill pass + dedup, sửa JSON lỗi/cắt cụt, unwrap `{"questions": [...]}` và retry 1 lần.

---

## 2. Benchmark Live AI Pipeline (Ollama Local — `qwen2.5:3b`)

| Kịch bản đo | Đầu vào / Độ dài | Provider / Model | PDFBox | AI Latency | JSON hợp lệ | Kết quả sinh / Nhận xét |
| :--- | :--- | :--- | :---: | :---: | :---: | :--- |
| **Case 1: PDF thật (`de1.pdf`)** | Trang 1–2, **4.074 ký tự**, 3 câu `MEDIUM` | `OLLAMA` / `qwen2.5:3b` | `203 ms` | `14.390 ms` | **100%** (lần 1) | Đạt **3/3 câu** hợp lệ, bám sát kiến thức ERD. |
| **Case 2: Bài giảng CSDL** | 1 trang, **975 ký tự**, 5 câu `MEDIUM` | `OLLAMA` / `qwen2.5:3b` | `5 ms` | `15.771 ms` | **100%** (lần 1) | Đạt **5/5 câu** hợp lệ (model 3B đôi lúc sai chính tả nhẹ tiếng Việt -> cần bước giảng viên duyệt). |
| **Case 3 (Trước tối ưu chunk Ollama)** | 14.800 ký tự, budget 12.000 (2 chunks), 4 câu | `OLLAMA` / `qwen2.5:3b` | — | `9.280 ms` | 100% | Chỉ đạt **2/4 câu** do không bù quota và context dài với Ollama 4K. |
| **Case 3 (Sau tối ưu chunk `6.000` + tỷ lệ)** | **13.564 ký tự**, budget 6.000 (**3 chunks**), 4 câu `MEDIUM` | `OLLAMA` / `qwen2.5:3b` | — | `21.876 ms` | **100%** (lần 1 ở cả 3 chunks) | Đạt đủ **4/4 câu** (`2 + 1 + 1`), không bị context shift trên Ollama 3B. |
| **Case 4: Trợ lý AI (`ROLE_STUDENT`)** | Câu hỏi phân biệt `WHERE` và `HAVING` | `OLLAMA` / `qwen2.5:3b` | — | `4.288 ms` | Plain text | Trả lời 950 ký tự, đúng kiến thức SQL. |

---

## 3. Live HTTP Smoke Test Trên Server Khởi Động Thật (`127.0.0.1:8099`, `h2:mem:smokedb`)

| Luồng kiểm tra HTTP thực tế | HTTP Status | Latency | Kết quả xác minh |
| :--- | :---: | :---: | :--- |
| `GET /login` (anonymous) | `200` | `25 ms` | Trang đăng nhập tải bình thường |
| `GET /h2-console/` (anonymous) | `302` | — | Bị chặn, chuyển hướng về `/login` |
| `GET /admin/settings` (`admin`) | `200` | `59 ms` | Render `settings.html`, chứa model mặc định `gemini-2.5-flash` |
| `GET /teacher/ai-generator` (`teacher`) | `200` | `28 ms` | Render `ai-generator.html`, hiển thị giới hạn `40` trang |
| `GET /student/attempts/{id}/take` (`student1`/`student2`) | `200` | `69 ms` | Render `take.html`, có `visibilitychange` + `/violations`, không có `#aiFloatingWidget` |
| `POST /api/ai/assistant/chat` khi đang `IN_PROGRESS` | **`403`** | `62 ms` | Trả `{"success":false,"message":"Bạn đang trong thời gian làm bài thi trực tuyến, Trợ lý AI tạm khóa..."}` |
| `POST /api/student/attempts/{id}/violations` | **`200`** | `11 ms` | Trả `{"recorded":true,"violationCount":1,...}` |
| `POST /student/attempts/{id}/submit` -> `POST /api/ai/assistant/chat` | `302` -> `400` | — | Nộp bài thành công; endpoint AI mở khóa lại (trả 400 do chưa cấu hình API key trên `smokedb`, không còn 403) |

---

## 4. Hạng Mục Bị Chặn Do Thiếu Dịch Vụ/Key Trên Môi Trường Hiện Tại

* **Google Gemini Live API (`gemini-2.5-flash`):** Chưa đo được latency thực tế vì biến môi trường `GEMINI_API_KEY` và file `.env` hiện đang trống (`len=0`). Hợp đồng request/response, fallback 503 và JSON repair đã được kiểm chứng bằng `MockRestServiceServer`.
* **MySQL 8.0 Server & Migration Live (`V2`–`V5`):** Máy phát triển không cài đặt `mysql`, `mysqld` hay `docker`, nên chưa chạy migrate/rollback trực tiếp trên MySQL 8.0 daemon. Đã kiểm tra cú pháp bằng `MigrationScriptsLintTests` và lập hướng dẫn tại [mysql-migration-checklist.md](file:///D:/EduQuiz%20AI/docs/mysql-migration-checklist.md).
