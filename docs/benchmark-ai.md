# Báo Cáo Benchmark Thực Nghiệm & Đánh Giá Kỹ Thuật — EduQuiz AI

> **Ngày đo:** 2026-12-25  
> **Môi trường đo:** Windows 11, Java 22.0.2 (Spring Boot 3.3.5, target Java 21), Ollama `0.40.25` chạy cục bộ trên `127.0.0.1:11434`.

---

## 1. Kết Quả Bộ Kiểm Thử Tự Động (`mvn test`)

| Chỉ số | Kết quả thực tế |
| :--- | :--- |
| Tổng số Test Suites | **26** |
| Tổng số Test Cases | **275** |
| Passed | **275** |
| Failed / Errors / Skipped | **0 / 0 / 0** |
| Tổng thời gian chạy | **26.10 giây** |

Các kịch bản trọng tâm đã được phủ kiểm thử tự động:
* Khóa `/h2-console/**` (không còn `permitAll()`, tắt mặc định qua `H2_CONSOLE_ENABLED=false`).
* Mã hóa AES-GCM API Key trước khi lưu `system_settings` và tương thích ngược dữ liệu cũ.
* Chặn `POST /api/ai/assistant/chat` trả HTTP `403` khi sinh viên đang có lượt thi `IN_PROGRESS` còn hạn; ghi nhận vi phạm `TAB_HIDDEN`/`WINDOW_BLUR` kèm IDOR guard.
* Chống race condition `startOrResumeExam` (double-checked locking với `PESSIMISTIC_WRITE` + `uk_attempt_exam_student_lock` + xử lý `DataIntegrityViolationException`).
* Chia điểm `rebalanceExamPoints` luôn đạt tổng chính xác `10.00` (kiểm chứng với 3 câu, 7 câu, 10 câu).
* Khử truy vấn N+1 ở `ExamStatisticsServiceImpl` (batch fetch `findByAttempt_IdIn` 1 lần thay vì `N` lần `buildExamResultResponseDTO`).
* Chia chunk tài liệu dài (`> 12.000` ký tự), sửa JSON lỗi dấu phẩy dư / cắt cụt mảng và retry 1 lần ở `GeminiAiServiceImpl`.

---

## 2. Benchmark Live AI Pipeline (Ollama Local — `qwen2.5:3b`, Q4_K_M)

Thử nghiệm chạy trực tiếp qua các class thật của hệ thống (`PdfExtractorServiceImpl`, `GeminiAiServiceImpl`, `AiAssistantServiceImpl`) kết nối Ollama local (`http://localhost:11434/v1`):

| Kịch bản đo | Đầu vào / Độ dài | Provider / Model | Thời gian PDFBox | Thời gian AI | Tỷ lệ JSON hợp lệ | Kết quả sinh / Chất lượng thực tế |
| :--- | :--- | :--- | :---: | :---: | :---: | :--- |
| **Case 1: Đề/Tài liệu PDF thật (`de1.pdf`)** | Trang 1–2, **4.074 ký tự** (1 chunk), yêu cầu **3 câu** `MEDIUM` (`SINGLE_CHOICE`) | `OLLAMA` / `qwen2.5:3b` | `203 ms` | `14.390 ms` (`14.4s`) | **100%** (lần 1) | Sinh đủ **3/3 câu** hợp lệ. Câu hỏi bám sát nội dung ERD, có giải thích đầy đủ. |
| **Case 2: Bài giảng CSDL (`csdl_lecture.pdf`)** | 1 trang, **975 ký tự** (1 chunk), yêu cầu **5 câu** `MEDIUM` (`SINGLE_CHOICE`) | `OLLAMA` / `qwen2.5:3b` | `5 ms` | `15.771 ms` (`15.8s`) | **100%** (lần 1) | Sinh đủ **5/5 câu** hợp lệ. Đáp án đúng chuẩn xác, nhưng model nhỏ 3B đôi lúc dính lỗi chính tả nhẹ tiếng Việt (ví dụ `"ngô ngôn SQL"`), khẳng định sự cần thiết của bước giảng viên kiểm duyệt trước khi lưu. |
| **Case 3: Tài liệu dài kích hoạt Multi-Chunking** | **14.800 ký tự** -> chia **2 chunks** (`11.838` + `2.958` ký tự), yêu cầu **4 câu** `EASY` | `OLLAMA` / `qwen2.5:3b` | N/A (text chunking) | `9.280 ms` (`9.3s`) | **100%** (lần 1) | Sinh được **2/4 câu** hợp lệ (`1/2` mỗi chunk). Nguyên nhân: ngữ cảnh thử nghiệm lặp nội dung và model nhỏ 3B thường tự dừng sớm khi số câu/chunk ít; cần cân nhắc prompt hoặc model >= 7B khi yêu cầu số lượng lớn. |
| **Case 4: Trợ lý AI học tập (`ROLE_STUDENT`)** | Câu hỏi phân biệt `WHERE` và `HAVING` | `OLLAMA` / `qwen2.5:3b` | — | `4.288 ms` (`4.3s`) | N/A (plain text) | Trả lời **950 ký tự**, đúng bản chất SQL (lọc trước vs lọc sau `GROUP BY`), văn phong có chỗ hơi dịch máy nhẹ. |

---

## 3. Các Hạng Mục Chưa Đo Được Trên Môi Trường Hiện Tại

* **Google Gemini Live API (`gemini-2.5-flash` / `gemini-2.5-flash-lite`):** Chưa đo được latency/chất lượng live vì file `.env` và biến môi trường hệ điều hành trên máy hiện không cấu hình `GEMINI_API_KEY`. Đã kiểm chứng toàn bộ hợp đồng HTTP request/response, fallback 503, sửa JSON và retry bằng `MockRestServiceServer` trong unit tests.
* **MySQL 8.0 Server & Migration Live (`V2`–`V5`):** Máy hiện tại không cài đặt dịch vụ MySQL Server / CLI `mysql`, nên các script migration MySQL 8.0 (`V2`–`V5` và `rollback_V2`–`V5`) mới được rà soát cú pháp SQL và kiểm thử ứng dụng thực tế trên H2 `MODE=MySQL`.
* **Chưa hỗ trợ OCR:** Tài liệu PDF dạng ảnh scan (không có lớp text) sẽ bị từ chối kèm thông báo giới hạn OCR thay vì sinh câu hỏi rác.
