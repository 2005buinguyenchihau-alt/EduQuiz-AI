# FINAL AUDIT REPORT — EDUQUIZ AI (PHASE 1)

**Ngày kiểm tra:** 2026-12-26
**Thư mục dự án:** `D:\EduQuiz AI`
**Nhánh Git:** `feature/eduquiz-subject-chapter` (HEAD: `f77bd57`, tag `v1.0-defense` tại `9c78573`, ghi nhận lúc mở đầu audit có 17 file sửa + 1 file mới chưa commit từ đợt hardening; sau Phase 2–4 là 21 file sửa + 3 file mới gồm `ExamViolationLogItemDTO.java` và 2 báo cáo)
**Công cụ sẵn có trên máy:** JDK 22.0.2 (biên dịch mục tiêu Java 21) / Maven 3.9.9, Ollama `qwen2.5:3b` (`127.0.0.1:11434`), `agent-browser` (CDP browser automation). **Thiếu:** `mysql` CLI, `docker`, `GEMINI_API_KEY` (rỗng).

---

## 1. Xác minh trạng thái ban đầu & phạm vi hệ thống

- **Tech stack (`pom.xml`):** Java 21, Spring Boot `3.3.5` (Web, Thymeleaf, Security 6, Data JPA, Validation), `mysql-connector-j`, `h2`, Apache PDFBox `2.0.31`, Jackson, Lombok. Không thay đổi phiên bản dependency.
- **Cấu hình (`application*.properties`):** Mặc định profile `h2` (`jdbc:h2:file:./data/aiquiz_db;MODE=MySQL`), `spring.h2.console.enabled=false` theo mặc định, `ai.encryption.secret` đọc từ `AI_ENCRYPTION_SECRET` (fail-fast khi chạy profile ngoài `dev`/`h2`/`test`), `pdf.extract.max-pages=40`. Profile `mysql` dùng `MySQLDialect`.
- **Database & Migrations (`12` Entity, `V2`–`V5` SQL + rollback):**
  - 12 Entity JPA (`users`, `roles`, `subjects`, `chapters`, `questions`, `question_options`, `exams`, `exam_questions`, `exam_attempts`, `attempt_answers`, `exam_attempt_violations`, `system_settings`).
  - Các script `V2__add_question_type_and_subject_id.sql`, `V3__support_multiple_choice_attempt_answers.sql`, `V4__create_system_settings_table.sql`, `V5__add_attempt_lock_and_violation_audit.sql` và bộ `rollback_V2..V5` viết theo cú pháp MySQL 8.0+ (`AFTER`, `DROP INDEX ... ON ...`, `ENGINE=InnoDB`, `utf8mb4`).
- **CSDL demo hiện tại (`./data/aiquiz_db.mv.db`):** Được giữ nguyên, không xóa hay ghi đè.

---

## 2. Bản đồ chức năng thực tế & Trạng thái ban đầu (Trước Phase 2–4)

| Vai trò | Module / Tính năng đã phát hiện trong mã nguồn | Controller / Service chính | Trạng thái trước Phase 2–4 |
| --- | --- | --- | --- |
| **PUBLIC / AUTH** | Trang chủ, đăng nhập BCrypt, khóa `LOCKED` user, đăng xuất hủy session, `/access-denied`, khóa `/h2-console/**` | `HomeController`, `AuthController`, `SecurityConfig` | `PASS` (Unit/MockMvc + HTTP smoke) |
| **ADMIN** | Dashboard thống kê hệ thống (`AdminDashboardStatsDTO`) | `AdminController`, `AdminUserServiceImpl` | `PASS` (HTTP E2E, chưa browser UI) |
| **ADMIN** | Quản lý tài khoản (tìm kiếm, tạo, sửa, đổi role/trạng thái, chống tự hạ/khóa admin, reset password, import CSV UTF-8) | `AdminController`, `AdminUserServiceImpl` | `PASS` (Unit/MockMvc; chưa test CSV import qua browser UI) |
| **ADMIN** | Giám sát kỳ thi toàn hệ thống & buộc đóng đề thi (`forceCloseExam`) | `AdminController`, `AdminUserServiceImpl` | `NOT TESTED` (Browser UI), lưu ý có N+1 query ở `getSystemExams` |
| **ADMIN** | Cấu hình AI động (AES-GCM, Gemini/Groq/OpenRouter/Ollama, `/models`, `/test`, xóa DB key) | `AdminSettingsController`, `AiConfigServiceImpl` | `PASS` (HTTP + Ollama live), cần browser test |
| **TEACHER** | Quản lý Môn học & Chương mục (CRUD, chống trùng mã/số chương, IDOR check) | `TeacherSubjectController`, `TeacherChapterController`, `SubjectServiceImpl`, `ChapterServiceImpl` | **FAIL (Edge case dữ liệu)** — `updateChapter` cho phép chuyển môn khi chương đã có câu hỏi gây lệch `Question.subject` |
| **TEACHER** | Ngân hàng câu hỏi (CRUD, lọc đa điều kiện, bật/tắt, nhân bản Clone, chặn sửa/xóa khi đã dùng trong đề thi/bài làm) | `TeacherQuestionController`, `QuestionServiceImpl` | `PASS` (Unit/MockMvc; còn 2 icon `bi-stars` ở `question/list.html`) |
| **TEACHER** | Số hóa PDF -> AI Generator (PDFBox trích xuất tối đa 40 trang, chunking, preview & sửa câu hỏi, lưu vào Question Bank) | `TeacherAiQuestionController`, `AiGenerationRestController`, `PdfExtractorServiceImpl`, `GeminiAiServiceImpl`, `AiQuestionBankServiceImpl` | `PASS` (Unit/HTTP), cần browser test với Ollama |
| **TEACHER** | Quản lý Đề thi (CRUD đề DRAFT, thêm câu thủ công, ma trận tự động, chia điểm BigDecimal 10.00, publish/close, chặn đề rỗng/trùng câu) | `TeacherExamController`, `TeacherExamRestController`, `ExamServiceImpl` | `PASS` (Unit), cần browser test |
| **TEACHER** | Thống kê phổ điểm, bảng điểm, chi tiết bài làm, nhật ký giám sát & xuất CSV BOM | `TeacherExamStatisticsController`, `ExamStatisticsServiceImpl` | `PASS` (Unit + HTTP E2E), cần browser test |
| **STUDENT** | Dashboard, danh sách đề mở, Lịch sử thi, Sổ tay lỗi sai (`mistakes`) + AI drill, Phân tích học tập (`analytics`) | `StudentController`, `StudentExamController`, `StudentExamServiceImpl` | `PASS` (Unit/HTTP), cần browser test |
| **STUDENT** | Phòng thi trực tuyến: vào thi/chống race condition (`uk_attempt_exam_student_lock`), auto-save đáp án, F5 giữ câu hỏi/đáp án/vi phạm, nộp bài, hết giờ tự nộp | `StudentExamController`, `ExamAutoSaveRestController`, `StudentExamServiceImpl`, `take.html` | **FAIL (Concurrency & Performance)** — thiếu lock bi quan trong `submitExam`/`recordViolation`, N+1 trong `buildExamResultResponseDTO`, thiếu guard `onAnswerChanged` lúc đang nộp |
| **STUDENT / ALL** | Trợ lý AI nổi & Giải thích câu sai / Luyện tập điểm yếu sau nộp bài | `AiAssistantRestController`, `StudentAiPracticeRestController`, `ai-widget.html`, `result.html` | `PASS` (403 gate khi `IN_PROGRESS` verified) |
| **INFRA / ENV** | Migration thực tế trên MySQL 8.0+ | `V2..V5`, `scripts/smoke-mysql-v5.ps1` | `BLOCKED` (máy không có MySQL/Docker) |
| **INFRA / ENV** | Kết nối Google Gemini API live | `GeminiConfig`, `GeminiAiServiceImpl` | `BLOCKED` (`GEMINI_API_KEY` rỗng) |

---

## 3. Phân tích chuyên sâu Kiến trúc, Database, Bảo mật & Chất lượng Code

### 3.1. Các phát hiện cần xử lý ở Phase 2 (Critical / Important)
1. **[HIGH – Concurrency / Chấm điểm & Vi phạm]** `StudentExamServiceImpl.submitExam` và `StudentExamServiceImpl.recordViolation` đang nạp `ExamAttempt` bằng `findById` (không có khóa `PESSIMISTIC_WRITE`):
   - *Rủi ro:* Khi 2 tab cùng bấm nộp bài hoặc thao tác nộp thủ công trùng đúng mili-giây với auto-timeout, cả hai giao dịch đều đọc `status == IN_PROGRESS`, gây chấm điểm 2 lần hoặc ghi đè `submittedAt`/`status`. Tương tự, `recordViolation` tăng `violationCount + 1` không khóa có thể mất lượt đếm nếu 2 request vi phạm đến đồng thời.
   - *Hướng sửa:* Bổ sung `findByIdForUpdate(@Param("id") Long id)` (`@Lock(LockModeType.PESSIMISTIC_WRITE)`) trong `ExamAttemptRepository`, dùng ưu tiên tại `submitExam` và `recordViolation` (fallback `findById` để giữ tương thích test mock).
2. **[MEDIUM – Toàn vẹn dữ liệu]** `ChapterServiceImpl.updateChapter` (dòng 89–92) cho phép đổi `chapter.subject` sang môn học khác mà không kiểm tra `questionRepository.countByChapter_Id(id) > 0`:
   - *Rủi ro:* Nếu chương đã có câu hỏi, `questions.subject_id` vẫn giữ môn cũ trong khi `chapter.subject_id` mang môn mới. Sau đó `Question.syncAndValidateSubject()` sẽ ném `IllegalStateException("Lệch dữ liệu...")` mỗi khi chạm tới câu hỏi đó.
   - *Hướng sửa:* Chặn đổi môn học của chương khi `questionRepository.countByChapter_Id(id) > 0` bằng `BusinessRuleException`.
3. **[MEDIUM – Hiệu năng N+1 Query]**
   - `StudentExamServiceImpl.buildExamResultResponseDTO`: gọi `attemptAnswerRepository.findByAttempt_IdAndQuestion_Id(attemptId, q.getId())` bên trong vòng lặp từng câu hỏi (`N` query cho mỗi lần xem kết quả). Có thể batch fetch 1 lần bằng `findByAttempt_Id(attemptId)` (kèm giữ an toàn nếu mock unit test chỉ stub method cũ hoặc cập nhật test tương ứng).
   - `AdminUserServiceImpl.getSystemExams`: trong vòng lặp `for (Exam exam : exams)` gọi 3 query `countByExam_IdAndStatus` / `countByExam_Id` (`3*N` queries).
4. **[LOW – Client-side Edge Case (`take.html`)]**
   - Trong `take.html`, `onAnswerChanged` chưa chặn early-return khi `isSubmitting || hasTriggeredTimeout`. Nếu người dùng click nhanh ngay lúc đang timeout, có thể gửi thêm request auto-save thừa trong khoảng delay 1800ms.
5. **[LOW – Đồng bộ UI Swiss Editorial (`DESIGN.md`)]**
   - Quét toàn bộ 31 template HTML ghi nhận `teacher/question/list.html` (dòng 78 và 172) vẫn còn `<i class="bi bi-stars">`, cần đổi sang icon học thuật (`bi-cpu` / `bi-file-earmark-text`) để sạch hoàn toàn khỏi pattern AI cũ.

### 3.2. Các điểm đã làm tốt & được bảo toàn
- **Lịch sử bài thi & Ngân hàng câu hỏi:** `QuestionServiceImpl` chặn triệt để việc sửa hoặc xóa câu hỏi đã có sinh viên làm bài (`attemptAnswerRepository.countByQuestion_Id > 0`) hoặc đang thuộc đề `PUBLISHED`/`CLOSED`, yêu cầu dùng tính năng **Clone**; đồng thời `AttemptAnswer` lưu `questionContentSnapshot` và `selectedOptionContentSnapshot`.
- **Chống tạo tài khoản/dữ liệu trùng:** `AdminUserServiceImpl` kiểm tra trùng `username` & `email` (chỉ có `LOCKED`, không xóa cứng user làm gãy FK lịch sử), `SubjectServiceImpl` kiểm tra trùng `subjectCode` & chặn xóa khi còn chương/đề thi, `ExamServiceImpl` kiểm tra trùng câu hỏi (`uk_exam_question`) và chặn xuất bản đề 0 câu.
- **Bảo mật:** `SecurityConfig` phân tách rõ đường dẫn theo role + `@PreAuthorize` trên từng controller; IDOR guard tại service cho toàn bộ Subject, Chapter, Question, Exam, Attempt, Violation; không rò rỉ `isCorrect`/`explanation` trong `buildExamTakeResponseDTO`; API Key mã hóa AES-GCM với fail-fast ở profile ngoài `dev`/`h2`/`test`; CSV xuất có UTF-8 BOM và chống formula injection (`'`).
- **Tương thích MySQL 8.0 (Phân tích tĩnh SQL):** Toàn bộ `V2..V5` + `rollback_V2..V5` dùng kiểu dữ liệu và cú pháp hợp lệ với MySQL 8.0 InnoDB `utf8mb4` (`BIGINT`, `DATETIME(6)`, `VARCHAR`, `TEXT`, `AFTER`, `DROP INDEX ... ON ...`). Chưa thể chạy chứng minh thực tế trên MySQL daemon do máy không cài MySQL/Docker (`BLOCKED`).

---

## 4. Kế hoạch thực hiện tiếp theo (Phase 2 -> Phase 6)
1. **Phase 2:** Vá các điểm `[F1]` (Pessimistic lock cho `submitExam` & `recordViolation`), `[F2]` (`ChapterServiceImpl.updateChapter` chặn chuyển môn khi còn câu hỏi), `[F3]` (tối ưu N+1 tại `buildExamResultResponseDTO` và `AdminUserServiceImpl.getSystemExams` nếu gọn/an toàn), `[F4]` (`take.html` guard `onAnswerChanged`), `[F5]` (bỏ 2 `bi-stars` ở `teacher/question/list.html`), kèm unit tests cho lock & chapter subject guard.
2. **Phase 3:** Kiểm chứng đối chiếu Entity JPA với `V2..V5` SQL migrations và chạy kiểm thử tích hợp AI (Ollama `qwen2.5:3b` live test: model list, test connection, và kiểm tra sinh câu hỏi / lỗi khi model sai).
3. **Phase 4:** Dùng `agent-browser` chạy kiểm thử **trình duyệt thật** cho luồng ADMIN, TEACHER, STUDENT (bao gồm chọn đáp án, chuyển tab tăng badge vi phạm, F5 giữ badge, nộp bài, và kiểm tra thực tế hết giờ đếm ngược về `0` tự động nộp bài không kẹt `beforeunload`), chụp screenshot kiểm chứng responsive & giao diện.
4. **Phase 5:** Chạy `mvn test -q`, `mvn clean package` (KHÔNG dùng `-DskipTests`), và `git diff --check`.
5. **Phase 6:** Tạo `FINAL_ACCEPTANCE_REPORT.md` đầy đủ 14 mục cùng hướng dẫn reset demo an toàn & danh sách đối chiếu phản biện hội đồng.
