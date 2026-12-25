# Kịch Bản Thuyết Trình Slide Chi Tiết — EduQuiz AI (`v1.0-defense`)

> **Thời lượng đọc mỗi slide:** ~30–45 giây (tổng ~6 phút trình bày + 5 phút demo trực tiếp)  
> **Đồng bộ với:** `docs/defense-slides-outline.md`, `docs/benchmark-ai.md`, `docs/defense-qa-sheet.md`.

---

## 1. Lời Thuyết Trình Chi Tiết Cho 9 Slides

### Slide 1 — Trang bìa: EduQuiz AI (~30 giây)
> *"Kính thưa quý thầy cô trong hội đồng. Hôm nay em xin trình bày đồ án **EduQuiz AI — Hệ thống Số hóa Ngân hàng Câu hỏi và Thi Trực tuyến Tích hợp AI**. Hệ thống được xây dựng trên nền tảng **Java 21**, **Spring Boot 3.3.5**, **Spring Security 6**, **MySQL 8.0 / H2** và thư viện **Apache PDFBox**, hỗ trợ đa nhà cung cấp AI từ Google Gemini đến mô hình cục bộ Ollama."*

### Slide 2 — Bài toán & Mục tiêu (~40 giây)
> *"Trong thực tế giảng dạy, giảng viên mất rất nhiều thời gian nhập thủ công câu hỏi từ giáo trình PDF, còn nếu copy dán vào chatbot rời rạc thì câu hỏi không gắn được vào đúng môn học, chương và độ khó để bốc đề thi. Ở chiều ngược lại, thi trực tuyến phổ thông thường thiếu lớp chặn gian lận ở tầng API, dễ bị lệch điểm khi chia lẻ thang 10 và chậm khi lớp đông. EduQuiz AI giải quyết trọn vẹn vòng đời khảo thí cho 3 vai trò **Admin, Giảng viên và Sinh viên**, hỗ trợ 3 dạng câu hỏi (**Single Choice, Multiple Choice, True/False**) ở 3 mức độ (**Dễ, Trung bình, Khó**)."*

### Slide 3 — Kiến trúc tổng thể & Cơ sở dữ liệu (~40 giây)
> *"Về kiến trúc, ứng dụng tổ chức theo mô hình phân tầng chuẩn MVC/REST kết hợp Service Layer và Spring Data JPA, hiện có **136 file Java**, **31 template Thymeleaf** và **12 cặp Service**. Cơ sở dữ liệu gồm **11 bảng chính** trong `README.md` cùng bảng audit vi phạm `exam_attempt_violations` ở migration `V5`. Điểm thiết kế quan trọng là bảng `attempt_answers` lưu **Snapshot Audit** nội dung câu hỏi và phương án tại thời điểm sinh viên trả lời, giúp bảo toàn 100% lịch sử điểm thi dù giảng viên có sửa ngân hàng câu hỏi về sau."*

### Slide 4 — Pipeline AI Số hóa PDF & Trợ lý Đa Provider (~45 giây)
> *"Điểm cốt lõi của phần AI là pipeline khép kín từ tài liệu PDF đến ngân hàng câu hỏi. Hệ thống hỗ trợ đa provider qua `AiConfigServiceImpl`, mặc định `gemini-2.5-flash` và tự fallback sang `gemini-2.5-flash-lite` khi gặp lỗi 503. `PdfExtractorServiceImpl` mở rộng trích xuất tối đa **40 trang/lần** (cấu hình được) và chủ động từ chối PDF scan kèm thông báo giới hạn chưa có OCR. Với văn bản dài, `GeminiAiServiceImpl` tự chia chunk theo ngân sách từng provider — **6.000 ký tự** cho Ollama 4K context và **12.000 ký tự** cho cloud — phân bổ quota theo tỷ lệ độ dài, chạy backfill pass chống hụt câu, sửa JSON cắt cụt và **chỉ lưu sau khi giảng viên kiểm duyệt**."*

### Slide 5 — Phòng thi Trực tuyến & Chống gian lận thực chất (~45 giây)
> *"Khi sinh viên bắt đầu thi, `startOrResumeExam` dùng khóa bi quan `PESSIMISTIC_WRITE` kết hợp double-checked locking và unique constraint `uk_attempt_exam_student_lock` để chặn triệt để lỗi bấm đúp tạo 2 lượt thi. Trang phòng thi `take.html` tuyệt đối không nhận đáp án đúng hay giải thích, giữ thứ tự xáo ổn định theo `attemptId`, và tách hẳn khỏi widget AI. Trong lúc thi, trình duyệt bắt sự kiện `visibilitychange` và `blur` gửi về bảng audit vi phạm; đồng thời backend `AiAssistantRestController` kiểm tra trạng thái `IN_PROGRESS` và **chặn cứng HTTP 403** mọi yêu cầu chat AI — kể cả khi sinh viên mở tab mới hay gọi API ngoài."*

### Slide 6 — Bảo mật hệ thống & Độ chính xác nghiệp vụ (~40 giây)
> *"Về bảo mật và tính đúng đắn, toàn bộ API key lưu trong `system_settings` được mã hóa **AES-GCM** (`enc:v1:...`), che key trên UI/log và bật cơ chế **fail-fast** khi chạy profile ngoài `dev`/`h2`/`test` mà thiếu `AI_ENCRYPTION_SECRET`. Đường dẫn `/h2-console/**` được tắt mặc định và khóa `denyAll` nếu không bật flag ở môi trường dev. Ở nghiệp vụ thi, thuật toán `rebalanceExamPoints` tính bằng `BigDecimal` và dồn phần dư vào câu cuối để tổng điểm luôn bằng **10.00**, trang thống kê đề thi khử lỗi N+1 bằng batch fetch `findByAttempt_IdIn`, và file xuất CSV gắn UTF-8 BOM kèm chống Formula Injection."*

### Slide 7 — Kiểm thử tự động & Cải tiến Trước–Sau (~35 giây)
> *"Trong quá trình hoàn thiện đồ án, nhóm đã rà soát và đóng toàn bộ 9 điểm yếu kỹ thuật trọng yếu như trên bảng Trước–Sau. Hiện tại bộ kiểm thử tự động `mvn test` đạt **27/27 test suites và 279/279 tests pass** (0 fail, 0 error, 0 skip). Bên cạnh đó, em đã chạy live HTTP smoke test trên server khởi động thật tại `127.0.0.1:8099`, xác nhận chặn `/h2-console` trả `302`, chặn AI chat khi đang thi trả **`403`** trong `62 ms`, và ghi nhận log vi phạm trả **`200`** trong `11 ms`."*

### Slide 8 — Thực nghiệm Benchmark AI & Giới hạn đã biết (~40 giây)
> *"Về thực nghiệm AI, em chạy benchmark trực tiếp qua pipeline thật với mô hình cục bộ Ollama `qwen2.5:3b`. Ban đầu khi giữ chunk `12.000` ký tự, mô hình nhỏ bị tràn context và chỉ sinh `2/4` câu; sau khi tối ưu ngân sách xuống `6.000` ký tự/chunk và phân bổ tỷ lệ, hệ thống đạt đủ **`4/4` câu trong `21.9 giây`** với **100% JSON hợp lệ ngay lần đầu**. Về minh bạch kiểm chứng: do máy phát triển chưa có `GEMINI_API_KEY` và chưa cài MySQL 8.0 daemon nên Gemini live và migration `V2`–`V5` trên MySQL thật chưa đo trực tiếp, nhưng đã có test lint SQL và script chạy sẵn cho máy demo."*

### Slide 9 — Demo trực tiếp & Hướng phát triển (~30 giây)
> *"Ngay sau đây em xin chuyển sang phần demo trực tiếp 5 phút qua 5 chặng từ Đăng nhập, Cấu hình AI của Admin, Số hóa PDF & Ma trận đề của Giảng viên, Phòng thi chống gian lận của Sinh viên cho đến Thống kê Phổ điểm. Về hướng phát triển tiếp theo, hệ thống sẵn sàng tích hợp thêm OCR (Tesseract) cho tài liệu PDF scan và giám sát phòng thi thời gian thực qua WebSocket. Em xin cảm ơn quý thầy cô và kính mời hội đồng theo dõi phần demo."*

---

## 2. Dữ Liệu & Biểu Đồ Gợi Ý Chèn Vào Slide

### Bảng A — Tổng hợp kiểm chứng kỹ thuật
| Nguồn kiểm chứng | Thông số thực tế | Gợi ý trực quan trên Slide |
| :--- | :--- | :--- |
| Bộ test tự động (`mvn test`) | **27 suites / 279 tests pass** (`0 fail, 0 error, 0 skip`) | Badge số lớn ở Slide 7 |
| Live HTTP Smoke (`127.0.0.1:8099`) | `/login` (`200`, `25ms`), `/admin/settings` (`200`, `59ms`), `/teacher/ai-generator` (`200`, `28ms`), `/take` (`200`, `69ms`), AI Gate (`403`, `62ms`), Violation (`200`, `11ms`) | Bảng latency + HTTP status ở Slide 5 & 7 |
| Benchmark Ollama `qwen2.5:3b` | Case 1 (`de1.pdf`): `14.390ms` (`3/3`); Case 2 (CSDL): `15.771ms` (`5/5`); Case 3 trước tối ưu: `9.280ms` (`2/4`); Case 3 sau tối ưu `6k`: `21.876ms` (`4/4`); Case 4 (Chat): `4.288ms` | Biểu đồ cột so sánh tỷ lệ hoàn thành quota `2/4` vs `4/4` ở Slide 8 |

### Bảng B — Tóm tắt Trước–Sau 9 hạng mục (Slide 7)
1. Model Gemini `3.8` -> `2.5-flash` / `2.5-flash-lite`
2. `/h2-console/**` `permitAll()` -> tắt mặc định (`H2_CONSOLE_ENABLED=false`), chỉ `ROLE_ADMIN` ở `h2`/`dev`
3. API key plaintext -> `AES-GCM` (`enc:v1:...`) + fail-fast non-dev
4. Chống gian lận prompt -> `visibilitychange`/`blur` DB audit + backend chặn **`403`**
5. Race condition `startOrResumeExam` -> `PESSIMISTIC_WRITE` + `uk_attempt_exam_student_lock` + catch duplicate
6. Chia điểm `9.99`/`10.01` -> `BigDecimal` dồn phần dư = **`10.00`**
7. Thống kê N+1 -> Batch `findByAttempt_IdIn`
8. PDF 15 trang dễ vỡ JSON -> Max `40` trang, chunk `6k`/`12k`, backfill + dedup + `repairJsonArray` + 1 retry
9. Repo lộn xộn / test ghi nhầm MySQL -> Chuẩn hóa `AiQuizApplicationTests`, lint `V2`–`V5`, dọn `docs/archive/`

---

## 3. Câu Hỏi Hóc Búa Từ Hội Đồng & Cách Trả Lời Ngắn

1. **“Nếu sinh viên tắt JavaScript hoặc chặn request `/violations` ở trình duyệt thì tính năng bắt chuyển tab có vô hiệu không?”**
   - *Trả lời:* Ghi nhận chuyển tab ở client là lớp răn đe/hậu kiểm (giúp giảng viên thấy số lần rời màn hình), nên không thể tin 100% client. Vì vậy lớp bảo vệ cứng nằm ở **server**: đáp án không gửi xuống client, thứ tự câu cố định, deadline tính theo server clock, và **backend chặn HTTP `403` endpoint Trợ lý AI** khi sinh viên đang có lượt thi `IN_PROGRESS` — dù tắt JS hay dùng Postman vẫn bị chặn.
2. **“Tại sao không chạy Flyway tự động trong Spring Boot mà để file SQL `V2`–`V5` riêng?”**
   - *Trả lời:* Đồ án hỗ trợ chạy zero-config trên H2 `MODE=MySQL` (cho demo nhanh) lẫn MySQL 8.0, nên hiện dùng Hibernate `ddl-auto=update` làm đường mặc định, đồng thời chuẩn bị sẵn script migration MySQL 8.0 (`V2`–`V5` kèm `rollback_V2`–`V5`), kiểm tra cú pháp tự động bằng `MigrationScriptsLintTests` và script `scripts/smoke-mysql-v5.ps1` cho môi trường staging/production.
3. **“Vì sao model Ollama `qwen2.5:3b` có lúc viết sai chính tả tiếng Việt ở Case 2?”**
   - *Trả lời:* Đây là giới hạn tự nhiên của mô hình 3 tỷ tham số lượng tử hóa 4-bit (`Q4_K_M`) khi chạy cục bộ trên CPU/RAM phổ thông. Chính kết quả đo thực tế này chứng minh thiết kế **Human-in-the-loop** (cho giảng viên rà soát, sửa câu hỏi trước khi lưu ngân hàng) và kiến trúc đa provider (dễ chuyển sang `gemini-2.5-flash` hoặc `llama-3.3-70b` khi có mạng) là hoàn toàn đúng đắn.
4. **“Tại sao chưa đo live `gemini-2.5-flash` và MySQL 8.0 ngay trong báo cáo?”**
   - *Trả lời:* Máy phát triển dùng để kiểm thử hiện không đặt `GEMINI_API_KEY` và không cài MySQL Server/Docker. Thay vì bịa số liệu, toàn bộ hợp đồng HTTP Gemini (kể cả fallback 503 và JSON repair) được kiểm chứng qua `MockRestServiceServer`, còn script chạy thật (`scripts/benchmark-gemini-live.ps1` và `scripts/smoke-mysql-v5.ps1`) đã viết sẵn để chạy ngay trên máy demo có key/MySQL.
