# EduQuiz AI — Hệ Thống Số Hóa Ngân Hàng Câu Hỏi & Thi Trực Tuyến Tích Hợp AI

Dự án đồ án tốt nghiệp công nghệ thông tin xây dựng nền tảng web quản lý ngân hàng câu hỏi (hỗ trợ kho dùng chung), bóc tách tài liệu bài giảng PDF để sinh câu hỏi trắc nghiệm tự động bằng Google Gemini API (`gemini-2.5-flash`), tổ chức phòng thi trực tuyến đa mã đề/đảo đáp án có giám sát rời màn hình và khóa trợ lý AI cũng như chế độ tự luyện tập khi đang thi, trợ lý AI theo vai trò, khu vực sinh viên tự tạo đề luyện tập và bảng điều khiển thống kê phổ điểm – năng lực theo Chương & Độ khó trực quan với Chart.js.

---

## 1. Công Nghệ Sử Dụng (Tech Stack)
* **Ngôn ngữ:** Java 21 LTS
* **Khung ứng dụng:** Spring Boot 3.3.5 (Spring MVC, Spring Data JPA, Spring Security 6)
* **Giao diện:** Thymeleaf (Server-Side Rendering) kết hợp Bootstrap 5.3, Bootstrap Icons & Vanilla JS (Fetch API)
* **Trực quan hóa dữ liệu:** Chart.js 4.4.4 (Phổ điểm 5 khoảng, Tỷ lệ đạt, Tỷ lệ đúng/sai theo Chương & Độ khó)
* **Cơ sở dữ liệu:** MySQL 8.0+ (InnoDB, UTF-8 MB4) & H2 (`MODE=MySQL` dùng cho chạy thử nhanh / kiểm thử)
* **Xử lý tài liệu:** Apache PDFBox 2.0.31
* **Trí tuệ nhân tạo:** Google Gemini API (mặc định model `gemini-2.5-flash`, dự phòng `gemini-2.5-flash-lite`), hỗ trợ Groq, OpenRouter và Ollama Local (`qwen2.5:3b` / `qwen2.5:7b`)
* **Công cụ build & quản lý:** Apache Maven 3.9+, Git

---

## 2. Cơ Sở Dữ Liệu (17 Bảng Hệ Thống & Kịch Bản Migration V2–V9)

Hệ thống quản lý đầy đủ **17 bảng** (ánh xạ qua 17 JPA Entities bằng Hibernate `spring.jpa.hibernate.ddl-auto=update` trên H2 và MySQL 8.0 `aiquiz_db`), đi kèm **script khởi tạo toàn bộ 17 bảng từ đầu** tại [`src/main/resources/db/schema_aiquiz_mysql8.sql`](src/main/resources/db/schema_aiquiz_mysql8.sql) và đầy đủ các cặp kịch bản SQL migration tiến/hoàn nguyên (`V2`–`V9` và `rollback_V2`–`rollback_V9`) trong `src/main/resources/db/migration/`:

1. `roles` — Danh mục vai trò (`ROLE_ADMIN`, `ROLE_TEACHER`, `ROLE_STUDENT`)
2. `users` — Tài khoản người dùng, mật khẩu BCrypt và trạng thái (`ACTIVE` / `LOCKED`)
3. `subjects` — Môn học do giảng viên phụ trách
4. `chapters` — Chương/chủ đề thuộc môn học
5. `questions` — Ngân hàng câu hỏi (`SINGLE_CHOICE`, `MULTIPLE_CHOICE`, `TRUE_FALSE`, độ khó, lời giải thích, cờ `is_shared` chia sẻ dùng chung)
6. `question_options` — Các phương án trả lời (`A`–`F`, cờ `is_correct`)
7. `exams` — Đề thi (`DRAFT` / `PUBLISHED` / `CLOSED`, thời lượng, khung giờ, điểm đạt, cờ `shuffle_questions`, `shuffle_options`)
8. `exam_questions` — Danh sách câu hỏi & thang điểm trong đề thi chuẩn
9. `exam_variants` — Danh sách mã đề thi độc lập (`variant_code` như `101`, `102`...) của đề thi (`V7`)
10. `exam_variant_questions` — Bộ câu hỏi, thứ tự & thang điểm riêng của từng mã đề (`V7`)
11. `exam_attempts` — Phiên thi trực tuyến của sinh viên (`IN_PROGRESS` / `SUBMITTED` / `TIMEOUT`, liên kết `variant_id`, khóa chống trùng `attempt_lock_key`, bộ đếm `violation_count`)
12. `exam_attempt_violations` — Nhật ký kiểm toán các sự kiện giám sát rời màn hình / mất tiêu điểm khi thi (`V5`)
13. `attempt_answers` — Đáp án sinh viên đã chọn kèm Snapshot Audit (`uk_attempt_question_option`, `correct_option_label_snapshot`)
14. `system_settings` — Cấu hình động của hệ thống (lưu Google Gemini API Key mã hóa & Model) (`V4`)
15. `practice_sessions` — Phiên tự luyện tập độc lập của sinh viên (`IN_PROGRESS` / `COMPLETED`, tách biệt hoàn toàn khỏi `exam_attempts`) (`V9`)
16. `practice_session_questions` — Danh sách câu hỏi & thứ tự câu trong phiên tự luyện tập (`V9`)
17. `practice_session_answers` — Phương án sinh viên đã chọn trong phiên tự luyện tập (`V9`)

### Tóm Tắt Kịch Bản Migration & Rollback (`src/main/resources/db/migration/`)

| Phiên bản | Script Forward | Script Rollback | Nội dung thay đổi lược đồ CSDL |
| :---: | :--- | :--- | :--- |
| **V2** | `V2__add_question_type_and_subject_id.sql` | `rollback_V2__add_question_type_and_subject_id.sql` | Bổ sung `question_type`, `subject_id` (kèm backfill từ `chapters`, FK `fk_question_subject` và index) vào `questions`. |
| **V3** | `V3__support_multiple_choice_attempt_answers.sql` | `rollback_V3__support_multiple_choice_attempt_answers.sql` | Chuyển ràng buộc unique trên `attempt_answers` sang `uk_attempt_question_option` để hỗ trợ câu hỏi `MULTIPLE_CHOICE`. |
| **V4** | `V4__create_system_settings_table.sql` | `rollback_V4__create_system_settings_table.sql` | Tạo bảng `system_settings` lưu cấu hình động (Gemini API Key mã hóa, Model). |
| **V5** | `V5__add_attempt_lock_and_violation_audit.sql` | `rollback_V5__add_attempt_lock_and_violation_audit.sql` | Bổ sung `attempt_lock_key` (`uk_attempt_exam_student_lock`), `violation_count` trên `exam_attempts` và bảng `exam_attempt_violations`. |
| **V6** | `V6__add_shuffle_options_to_exams.sql` | `rollback_V6__add_shuffle_options_to_exams.sql` | Bổ sung cột `shuffle_options` (`BOOLEAN NOT NULL DEFAULT TRUE`) vào bảng `exams` để cấu hình đảo đáp án. |
| **V7** | `V7__add_exam_variants.sql` | `rollback_V7__add_exam_variants.sql` | Tạo bảng `exam_variants`, `exam_variant_questions` và thêm cột `variant_id` (`fk_attempt_variant`) trên `exam_attempts`. |
| **V8** | `V8__add_question_sharing.sql` | `rollback_V8__add_question_sharing.sql` | Bổ sung cột `is_shared` (`BOOLEAN NOT NULL DEFAULT FALSE`) và chỉ mục `idx_question_shared` vào bảng `questions`. |
| **V9** | `V9__create_practice_sessions.sql` | `rollback_V9__create_practice_sessions.sql` | Tạo 3 bảng `practice_sessions`, `practice_session_questions`, `practice_session_answers` phục vụ sinh viên tự luyện tập. |

---

## 3. Các Tính Năng Nâng Cấp Mới (V6–V9)

1. **Đảo đáp án ổn định theo lượt thi (`V6`):**
   * Thực thể `Exam` bổ sung `shuffleOptions` (`shuffle_options`, mặc định `true`, cấu hình trên `teacher/exams/form.html` và hiển thị tại `teacher/exams/detail.html`).
   * Khi sinh viên làm bài (`StudentExamServiceImpl`), các phương án trả lời được xáo trộn xác định (deterministic shuffle) theo seed `(attemptId, questionId)` để khi tải lại trang (F5) không bị đảo vị trí, đồng thời đánh nhãn hiển thị tuần tự `A, B, C...`.
   * Tự động loại trừ câu hỏi dạng `TRUE_FALSE` (luôn giữ nguyên thứ tự gốc `Đúng` / `Sai`). Việc chấm điểm dựa trên ID phương án thực tế và lưu `correctOptionLabelSnapshot` vào `attempt_answers`.

2. **Sinh nhiều mã đề độc lập & phân bổ đều thí sinh (`V7`):**
   * Hỗ trợ sinh **1–10 mã đề** từ ma trận đề thi qua API `POST /api/teacher/exams/{examId}/variants-generate` (`ExamServiceImpl.generateVariantsByMatrix`, thao tác trên `teacher/exams/detail.html`).
   * Khi chọn `1` mã đề: hệ thống tạo 1 đề chuẩn (`exam_questions`). Khi chọn `2–10` mã đề: hệ thống tạo các `ExamVariant` (`101`, `102`, ...) và `ExamVariantQuestion` ưu tiên giảm trùng lặp câu hỏi giữa các mã đề, cân bằng tổng điểm `10.00` cho từng mã.
   * Khi thí sinh vào thi, hệ thống phân bổ đều mã đề theo vòng (round-robin), ràng buộc `saveAnswer` chỉ chấp nhận câu hỏi thuộc đúng mã đề được phát, và hiển thị huy hiệu **`Mã đề`** tại phòng thi (`student/exams/take.html`), kết quả thi (`student/exams/result.html`), bảng kết quả (`teacher/exams/results.html`) và chi tiết bài làm (`teacher/exams/attempt-detail.html`).

3. **Kho câu hỏi dùng chung & chống IDOR (`V8`):**
   * Thực thể `Question` bổ sung cờ `isShared` (`is_shared`, mặc định `false`) cùng chỉ mục `idx_question_shared`.
   * Trên `teacher/question/list.html` (`TeacherQuestionController`, `QuestionSpecification`), giảng viên chuyển đổi giữa tab **"Kho của tôi"** và **"Kho dùng chung"** (`bankScope=SHARED`), hỗ trợ lọc theo môn học có câu chia sẻ, độ khó, loại câu, nguồn AI (`isAiGenerated`), trạng thái chia sẻ (`isShared`) và từ khóa.
   * **Bảo vệ IDOR chặt chẽ (`QuestionServiceImpl`, `ExamServiceImpl`):** Chỉ tác giả sở hữu mới được chỉnh sửa, xóa, bật/tắt trạng thái kích hoạt (`toggle-status`), bật/tắt chia sẻ (`toggle-share`) hoặc nhân bản trực tiếp (`clone`). Giảng viên khác chỉ được xem chi tiết câu hỏi đang chia sẻ & hoạt động (`isShared = true` & `isActive = true`), nhân bản về Môn/Chương của riêng mình (`POST /teacher/questions/{id}/clone-to-bank`) hoặc tái sử dụng trực tiếp các câu đã chia sẻ khi chọn câu thủ công vào đề thi.

4. **Sinh viên tự tạo đề luyện tập `/student/practice` (`V9`):**
   * Hoạt động hoàn toàn độc lập trên 3 bảng `practice_sessions`, `practice_session_questions`, `practice_session_answers` (`StudentPracticeController`, `StudentPracticeServiceImpl`), **không** ghi vào `exam_attempts` và không ảnh hưởng điểm thi chính thức.
   * Sinh viên chọn Môn học, một hoặc nhiều Chương (`GET /student/practice/api/chapters`), Độ khó và Số câu hỏi (`1..50`) qua `POST /student/practice/start`, làm bài tại `/student/practice/{sessionId}/take`, nộp bài tại `/student/practice/{sessionId}/submit` và xem đáp án/giải thích tại `/student/practice/{sessionId}/result`.
   * **Bảo mật & toàn vẹn khảo thí (`PracticeQuestionRepository`, `StudentPracticeServiceImpl`):**
     * Tự động **loại trừ** toàn bộ câu hỏi đang nằm trong đề thi trạng thái `PUBLISHED` (trên cả `exam_questions` lẫn `exam_variant_questions`) và câu hỏi đã vô hiệu hóa.
     * **Chặn toàn bộ `/student/practice/**`** khi sinh viên đang có lượt thi thật ở trạng thái `IN_PROGRESS` còn hiệu lực (`studentExamService.hasActiveInProgressAttempt`), tự động chuyển hướng về `/student/exams` (hoặc trả HTTP `403` cho API).
     * Chống IDOR giữa các sinh viên, xáo trộn đáp án deterministic theo `(sessionId, questionId)` (trừ `TRUE_FALSE`), và **tuyệt đối không rò rỉ đáp án/lời giải thích** trước khi nộp bài.

5. **Thống kê theo Chương, Độ khó & Lọc cảnh báo giám sát (`ExamStatisticsServiceImpl`, `teacher/exams/results.html`):**
   * Tổng hợp thống kê cho cả đề chuẩn lẫn đề nhiều mã đề (batch-fetch `ExamVariantQuestion` & `AttemptAnswer`, loại bỏ truy vấn N+1).
   * Cung cấp `chapterErrorStats` (`ChapterErrorStatDTO`, sắp xếp từ chương có tỷ lệ sai cao nhất), `difficultyErrorStats` (`DifficultyErrorStatDTO` cho `Dễ`, `Trung bình`, `Khó`) và `questionErrorStats` (`QuestionErrorStatDTO` kèm thông tin Chương và `difficultyLabel`).
   * Giao diện `teacher/exams/results.html` hiển thị thêm 2 biểu đồ **Chart.js** (`chapterErrorChart`, `difficultyErrorChart`), cột huy hiệu **`Mã đề`** và bộ lọc **"Chỉ hiện thí sinh có cảnh báo rời màn hình (`violationCount > 0`)"** (`onlyViolations=true`).

---

## 4. Danh Sách Tài Khoản Mẫu Phục Vụ Demo (`DataSeeder` & `/login`)

Hệ thống tích hợp bộ khởi tạo dữ liệu mẫu tự động (`DataSeeder`) chạy an toàn, idempotent và **khớp 100%** với các nút điền nhanh tại trang `/login`:

| STT | Vai trò (Role) | Tên đăng nhập (Username) | Mật khẩu mặc định | Họ và tên | Chức năng chính |
| :---: | :--- | :--- | :--- | :--- | :--- |
| **1** | **Quản Trị Viên (ADMIN)** | `admin` | `Admin@123` | Quản Trị Viên Hệ Thống | Quản trị tài khoản, phân quyền, khóa/mở khóa, reset mật khẩu, cấu hình Gemini AI (`/admin/settings`). |
| **2** | **Giảng Viên (TEACHER)** | `teacher` | `Teacher@123` | ThS. Nguyễn Văn Giảng | Quản lý Môn học, Chương, Ngân hàng câu hỏi & Kho dùng chung, Số hóa PDF AI, Đề thi đa mã đề, Thống kê & Xuất CSV. |
| **3** | **Giảng Viên (TEACHER)** | `teacher2` | `Teacher@123` | TS. Lê Thị Hoa | Giảng viên thứ hai (phục vụ kiểm thử phân quyền, chia sẻ kho câu hỏi và chống IDOR giữa các giảng viên). |
| **4** | **Sinh Viên (STUDENT)** | `student1` | `Student@123` | Trần Văn Sinh Viên 1 | Tham gia phòng thi trực tuyến, tự tạo đề luyện tập `/student/practice`, auto-save, nộp bài, xem điểm & lịch sử thi. |
| **5** | **Sinh Viên (STUDENT)** | `student2` | `Student@123` | Lê Thị Sinh Viên 2 | Sinh viên làm bài thi, tự luyện tập và tra cứu bảng điểm. |
| **6** | **Sinh Viên (STUDENT)** | `student3` | `Student@123` | Phạm Văn Hoàng | Sinh viên có lượt thi mẫu sẵn trên hệ thống. |
| **7** | **Sinh Viên (STUDENT)** | `student4` | `Student@123` | Đỗ Thị Mai | Sinh viên có lượt thi mẫu sẵn trên hệ thống. |
| **8** | **Sinh Viên (STUDENT)** | `student5` | `Student@123` | Vũ Quốc Bảo | Sinh viên có lượt thi mẫu sẵn trên hệ thống. |
| **9** | **Tài khoản Khóa (LOCKED)** | `locked_user` | `Locked@123` | Tài Khoản Thử Nghiệm Bị Khóa | Kiểm thử cơ chế bảo mật: Spring Security từ chối đăng nhập khi tài khoản bị khóa. |

---

## 5. Cấu Hình Google Gemini API (`GEMINI_API_KEY`)

Cả chức năng **Số hóa PDF bằng AI** và **Trợ lý EduQuiz AI nổi** đều đọc cấu hình tập trung qua `AiConfigService` với model mặc định `gemini-2.5-flash` theo thứ tự ưu tiên:
1. **Cơ sở dữ liệu (`system_settings`)** — cấu hình qua giao diện Admin (API Key được mã hóa AES-GCM trước khi lưu), có hiệu lực **ngay lập tức**.
2. **Biến môi trường hệ điều hành (`GEMINI_API_KEY`)**.
3. **File cấu hình cục bộ (`.env` / `application-local.properties` / `application.properties`)**.

> **Bảo mật bắt buộc (Non-dev / MySQL / Production):** Khi chạy với profile ngoài `dev`/`h2`/`test` (ví dụ `SPRING_PROFILES_ACTIVE=mysql`), hệ thống **bắt buộc phải có `AI_ENCRYPTION_SECRET`** (fail-fast khi khởi động nếu thiếu). Fallback cục bộ chỉ dùng cho môi trường `dev`/`h2`/`test`.

### Cách 1: Cấu hình trực tiếp trên giao diện Admin (Khuyên dùng khi Demo)
1. Đăng nhập bằng tài khoản Admin (`admin` / `Admin@123`).
2. Vào mục **Cài đặt AI** (`/admin/settings`) trên thanh Sidebar.
3. Dán Google Gemini API Key thật, chọn model (mặc định `gemini-2.5-flash`), bấm **Kiểm tra kết nối** rồi bấm **Lưu cấu hình AI** $\rightarrow$ dùng được ngay không cần khởi động lại server.

### Cách 2: Cấu hình qua file `.env` hoặc biến môi trường
* Sao chép file `.env.example` thành `.env` ở thư mục gốc dự án và điền:
  ```properties
  GEMINI_API_KEY=your_actual_gemini_api_key
  ```
* Hoặc thiết lập biến môi trường:
  ```powershell
  $env:GEMINI_API_KEY="your_actual_gemini_api_key"
  ```
*(Nếu chưa cấu hình API Key, toàn bộ các chức năng quản lý môn học, câu hỏi thủ công, đề thi, phòng thi trực tuyến, tự luyện tập và thống kê vẫn hoạt động bình thường 100%).*

---

## 6. Hướng Dẫn Cài Đặt, Chạy Ứng Dụng & Nâng Cấp MySQL 8.0

### Cách 1: Chạy nhanh mặc định bằng H2 Database (Zero-config)
Mặc định `application.properties` kích hoạt profile `h2` (`jdbc:h2:file:./data/aiquiz_db;MODE=MySQL`), không cần cài MySQL trước:
```powershell
mvn clean test
mvn spring-boot:run
```

### Cách 2: Chạy bằng MySQL 8.0 thật (`SPRING_PROFILES_ACTIVE=mysql`)
1. Khởi động MySQL Server (cổng `3306`) và tạo database (hoặc ứng dụng tự tạo nhờ `createDatabaseIfNotExist=true`):
   ```sql
   CREATE DATABASE IF NOT EXISTS aiquiz_db CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;
   ```
2. Thiết lập biến môi trường profile, khóa mã hóa AI và thông tin kết nối:
   ```powershell
   $env:SPRING_PROFILES_ACTIVE="mysql"
   $env:AI_ENCRYPTION_SECRET="your_strong_encryption_secret"
   $env:DB_USERNAME="root"
   $env:DB_PASSWORD="your_mysql_password"
   mvn spring-boot:run
   ```
   *(Với CSDL mới hoàn toàn, ứng dụng tự động tạo đủ 17 bảng trong `aiquiz_db` và nạp dữ liệu mẫu từ `DataSeeder`.)*

> **Lưu ý vận hành khi nâng cấp MySQL 8.0 đã có dữ liệu lịch sử:** Nếu nâng cấp một cơ sở dữ liệu MySQL 8.0 đang vận hành và đã có dữ liệu lịch sử, quản trị viên **bắt buộc phải chạy tuần tự các script migration V6–V9 theo đúng thứ tự `V6` -> `V7` -> `V8` -> `V9` trước khi khởi động ứng dụng** (và đảm bảo `V2`–`V5` đã được áp dụng trước đó nếu nâng cấp từ phiên bản cũ hơn; khuyến nghị sao lưu CSDL trước khi thực thi):
> 1. `src/main/resources/db/migration/V6__add_shuffle_options_to_exams.sql`
> 2. `src/main/resources/db/migration/V7__add_exam_variants.sql`
> 3. `src/main/resources/db/migration/V8__add_question_sharing.sql`
> 4. `src/main/resources/db/migration/V9__create_practice_sessions.sql`

Sau khi khởi động thành công, truy cập ứng dụng tại:
👉 **http://localhost:8080**

---

## 7. Dữ Liệu Demo Sẵn Sàng (Ready for Presentation)

Khi ứng dụng khởi chạy lần đầu, `DataSeeder` tự động chuẩn bị:
1. **2 Môn học CNTT chuẩn:** `CS201` (Cơ Sở Dữ Liệu — 3 chương) và `CS301` (Lập Trình Java Web — 4 chương).
2. **Ngân hàng câu hỏi mẫu phong phú:** Phân bổ 3 độ khó (`EASY`, `MEDIUM`, `HARD`), 3 hình thức (`SINGLE_CHOICE`, `MULTIPLE_CHOICE`, `TRUE_FALSE`), kèm `explanation` và cờ `isAiGenerated`.
3. **Các đề thi tiêu biểu ở các trạng thái vòng đời (`DRAFT`, `PUBLISHED`, `CLOSED`):** Có sẵn đề `PUBLISHED` đang mở để đăng nhập `student1` vào thi thử ngay.
4. **16 Lượt thi mẫu phong phú:** Điểm số rải đều 5 khoảng `[0-2)`, `[2-4)`, `[4-6)`, `[6-8)`, `[8-10]` để biểu đồ Chart.js hiển thị trực quan và xuất báo cáo CSV chuẩn UTF-8 BOM.

---

## 8. Kết Quả Kiểm Chứng & Kiểm Thử (Verification Status)

* **Kiểm thử tự động (`mvn clean test`):** **302/302 tests PASS** (`302 tests run, 0 failures, 0 errors, 0 skipped`, `BUILD SUCCESS`).
  * Bao gồm 281 test hiện có (`SecurityAndAuthTests`, `EntityAndRepositoryTests`, `SubjectAndChapterModuleTests`, `StudentWeakSpotPracticeAndBugfixTests`, `MigrationScriptsLintTests` đã cập nhật cho `V2`–`V9`, cùng các Unit/MockMvc test của Admin, Teacher, Student, AI) và 21 test mới cho các tính năng V6–V9:
    * `ExamVariantAndShuffleTests` (5 tests) — Đảo đáp án deterministic, loại trừ `TRUE_FALSE`, `correctOptionLabelSnapshot`, sinh 1–10 mã đề, phân bổ round-robin, chặn lưu câu hỏi chéo mã đề, huy hiệu `Mã đề`.
    * `QuestionSharingTests` (7 tests) — Lọc `MINE`/`SHARED`, chống IDOR chỉnh sửa/xóa/toggle, nhân bản về Môn/Chương riêng, tái sử dụng câu chia sẻ vào đề thi, bảo vệ câu hỏi trong `ExamVariantQuestion`.
    * `ExamStatisticsUpgradeTests` (3 tests) — Batch-fetch đa mã đề không N+1, tính `chapterErrorStats`, `difficultyErrorStats`, `QuestionErrorStatDTO`, bộ lọc `violationCount > 0`, biểu đồ Chart.js và xuất CSV UTF-8 BOM.
    * `StudentPracticeTests` (6 tests) — Loại trừ câu thuộc đề `PUBLISHED` (`ExamQuestion` & `ExamVariantQuestion`), chặn `/student/practice/**` khi đang thi `IN_PROGRESS`, chống IDOR, không rò rỉ đáp án trước khi nộp, chấm điểm `SINGLE_CHOICE`/`MULTIPLE_CHOICE`/`TRUE_FALSE` độc lập khỏi `exam_attempts`.
    * `MigrationScriptsLintTests` (1 test, cập nhật trong nhóm 281 test hiện có) — Kiểm tra đủ cặp forward/rollback `V2`–`V9` và `rollback_V2`–`rollback_V9`.
* **Đóng gói ứng dụng (`mvn clean package -DskipTests`):** **`BUILD SUCCESS`** (tạo artifact `target/aiquiz-1.0.0-SNAPSHOT.jar`).

---

## 9. Cấu Trúc Mã Nguồn (`com.exam.aiquiz`)

```text
src/
├── main/
│   ├── java/com/exam/aiquiz/
│   │   ├── config/         # Spring Security 6, GeminiConfig, DataSeeder, CustomUserDetails
│   │   ├── controller/     # Admin, AdminSettings, Teacher, Student (gồm StudentPracticeController) MVC & REST Controllers
│   │   ├── dto/            # Data Transfer Objects (ExamVariant*, Practice*, QuestionErrorStatDTO, ChapterErrorStatDTO, DifficultyErrorStatDTO...)
│   │   ├── entity/         # 17 JPA Entities ánh xạ CSDL MySQL
│   │   ├── enums/          # QuestionType, DifficultyLevel, ExamStatus, AttemptStatus, PracticeStatus...
│   │   ├── exception/      # ResourceNotFoundException, BusinessRuleException
│   │   ├── repository/     # Spring Data JPA Repositories (gồm ExamVariant*, Practice*)
│   │   ├── service/        # Business Logic Services & Implementations (AiConfigService, ExamServiceImpl, ExamStatisticsServiceImpl, QuestionServiceImpl, StudentExamServiceImpl, StudentPracticeServiceImpl...)
│   │   ├── specification/  # JPA Criteria Specifications (Question, Exam, User)
│   │   └── AiQuizApplication.java
│   └── resources/
│       ├── db/migration/   # Kịch bản SQL Migration (V2–V9) & Rollback (rollback_V2–rollback_V9)
│       ├── static/         # CSS, JS, Assets
│       ├── templates/      # Giao diện Thymeleaf HTML (admin, teacher, student/exams, student/practice, fragments)
│       ├── application.properties
│       ├── application-h2.properties
│       └── application-mysql.properties
└── test/                   # Bộ kiểm thử JUnit 5, Mockito & Spring Security MockMvc (302 tests)
```

---

&copy; 2026 EduQuiz AI &bull; Đồ án Tốt nghiệp Công nghệ Thông tin.
