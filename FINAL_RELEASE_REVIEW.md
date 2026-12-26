# FINAL RELEASE REVIEW — EDUQUIZ AI

**Ngày kiểm tra:** 2026-12-26
**Dự án:** `D:\EduQuiz AI`
**Nhánh Git:** `feature/eduquiz-subject-chapter` (HEAD: `f77bd57`, tag `v1.0-defense` tại `9c78573`)
**Trạng thái kết luận:** **READY WITH LIMITATIONS**

---

## 1. Git status trước và sau

### Trước review (đầu Phase 1)
- **Modified (21 file):**
  - `src/main/java/com/exam/aiquiz/config/DataSeeder.java`
  - `src/main/java/com/exam/aiquiz/config/GeminiConfig.java`
  - `src/main/java/com/exam/aiquiz/dto/ExamResultResponseDTO.java`
  - `src/main/java/com/exam/aiquiz/dto/ExamTakeResponseDTO.java`
  - `src/main/java/com/exam/aiquiz/repository/ExamAttemptRepository.java`
  - `src/main/java/com/exam/aiquiz/service/AiConfigService.java`
  - `src/main/java/com/exam/aiquiz/service/impl/ChapterServiceImpl.java`
  - `src/main/java/com/exam/aiquiz/service/impl/ExamStatisticsServiceImpl.java`
  - `src/main/java/com/exam/aiquiz/service/impl/StudentExamServiceImpl.java`
  - `src/main/resources/templates/admin/settings.html`
  - `src/main/resources/templates/student/exams/result.html`
  - `src/main/resources/templates/student/exams/take.html`
  - `src/main/resources/templates/teacher/ai-generator.html`
  - `src/main/resources/templates/teacher/exams/attempt-detail.html`
  - `src/main/resources/templates/teacher/exams/detail.html`
  - `src/main/resources/templates/teacher/exams/results.html`
  - `src/main/resources/templates/teacher/question/list.html`
  - `src/test/java/com/exam/aiquiz/ExamStatisticsServiceUnitTests.java`
  - `src/test/java/com/exam/aiquiz/SecurityAndAuthTests.java`
  - `src/test/java/com/exam/aiquiz/StudentExamServiceUnitTests.java`
  - `src/test/java/com/exam/aiquiz/SubjectAndChapterServiceUnitTests.java`
- **Untracked (3 file):**
  - `FINAL_AUDIT_REPORT.md`
  - `FINAL_ACCEPTANCE_REPORT.md`
  - `src/main/java/com/exam/aiquiz/dto/ExamViolationLogItemDTO.java`
- **Deleted:** `0` file.

### Sau review (sau Phase 6)
- **Modified (21 file):** Không đổi danh sách code/template/test (không tự ý sửa code ổn định).
- **Untracked (4 file):** 3 file trên (đã đính chính số liệu thực tế trong `FINAL_AUDIT_REPORT.md` và `FINAL_ACCEPTANCE_REPORT.md`) + `FINAL_RELEASE_REVIEW.md` (mới tạo theo yêu cầu Phase 6).
- **Deleted:** `0` file.

---

## 2. Branch hiện tại
- `feature/eduquiz-subject-chapter` (`git branch --show-current`).

---

## 3. Tổng số file thay đổi
- **Trước review:** `24` file (`21` modified + `3` untracked), `+694 / -295` dòng trên 21 file modified.
- **Sau review (tính cả báo cáo này):** `25` file (`21` modified + `4` untracked).
- **Kiểm tra rò rỉ thông tin nhạy cảm & `.gitignore`:**
  - `.gitignore` đã loại trừ đúng: `target/`, `*.log`, `logs/`, `data/`, `*.mv.db`, `*.trace.db`, `*.lock.db`, `.env`, `application-local.properties`, `application-secret.properties`, `*.key`, `docs/archive/`.
  - Quét `git diff` và các file mới: **0** API key, mật khẩu cá nhân, file DB local, file log hay artifact build nằm trong phạm vi Git track.

---

## 4. Các file đã review & kiểm tra chuyên sâu

### 4.1. Bảng phân loại chuẩn bị commit

| File | Loại thay đổi | Đã review | Có thể commit |
|------|--------------|-----------|---------------|
| `src/main/java/com/exam/aiquiz/config/DataSeeder.java` | Backend | Có | Có |
| `src/main/java/com/exam/aiquiz/config/GeminiConfig.java` | Backend | Có | Có |
| `src/main/java/com/exam/aiquiz/dto/ExamResultResponseDTO.java` | Backend | Có | Có |
| `src/main/java/com/exam/aiquiz/dto/ExamTakeResponseDTO.java` | Backend | Có | Có |
| `src/main/java/com/exam/aiquiz/dto/ExamViolationLogItemDTO.java` *(mới)* | Backend | Có | Có |
| `src/main/java/com/exam/aiquiz/repository/ExamAttemptRepository.java` | Backend | Có | Có |
| `src/main/java/com/exam/aiquiz/service/AiConfigService.java` | Backend | Có | Có |
| `src/main/java/com/exam/aiquiz/service/impl/ChapterServiceImpl.java` | Backend | Có | Có |
| `src/main/java/com/exam/aiquiz/service/impl/ExamStatisticsServiceImpl.java` | Backend | Có | Có |
| `src/main/java/com/exam/aiquiz/service/impl/StudentExamServiceImpl.java` | Backend | Có | Có |
| `src/main/resources/templates/admin/settings.html` | Frontend | Có | Có |
| `src/main/resources/templates/student/exams/result.html` | Frontend | Có | Có |
| `src/main/resources/templates/student/exams/take.html` | Frontend | Có | Có |
| `src/main/resources/templates/teacher/ai-generator.html` | Frontend | Có | Có |
| `src/main/resources/templates/teacher/exams/attempt-detail.html` | Frontend | Có | Có |
| `src/main/resources/templates/teacher/exams/detail.html` | Frontend | Có | Có |
| `src/main/resources/templates/teacher/exams/results.html` | Frontend | Có | Có |
| `src/main/resources/templates/teacher/question/list.html` | Frontend | Có | Có |
| `src/test/java/com/exam/aiquiz/ExamStatisticsServiceUnitTests.java` | Tests | Có | Có |
| `src/test/java/com/exam/aiquiz/SecurityAndAuthTests.java` | Tests | Có | Có |
| `src/test/java/com/exam/aiquiz/StudentExamServiceUnitTests.java` | Tests | Có | Có |
| `src/test/java/com/exam/aiquiz/SubjectAndChapterServiceUnitTests.java` | Tests | Có | Có |
| `FINAL_AUDIT_REPORT.md` *(mới)* | Documentation | Có | Có |
| `FINAL_ACCEPTANCE_REPORT.md` *(mới)* | Documentation | Có | Có |
| `FINAL_RELEASE_REVIEW.md` *(mới)* | Documentation | Có | Có |

*(Không có thay đổi ở nhóm Database migration hay Security config trong tập diff hiện tại.)*

### 4.2. Đánh giá nghiệp vụ theo từng thay đổi trọng tâm
- **`ExamAttemptRepository.java` & `StudentExamServiceImpl.java`:** Bổ sung `findByIdForUpdate` (`PESSIMISTIC_WRITE`), dùng cho `submitExam` và `recordViolation`; batch fetch `findByAttempt_Id` qua `loadSelectedOptionIdsByQuestion`; trả `violationCount` vào `ExamTakeResponseDTO` và `violations` (`ExamViolationLogItemDTO`) vào `ExamResultResponseDTO`. Đúng nghiệp vụ, không phá chức năng cũ, đã chứng minh bằng `StudentExamServiceUnitTests` và `SecurityAndAuthTests`.
- **`ChapterServiceImpl.java`:** Chặn chuyển chương đang có câu hỏi (`countByChapter_Id(id) > 0`) sang môn học khác để giữ bất biến `Question.subject == Question.chapter.subject`. Đúng nghiệp vụ, đã có `UNIT 15` trong `SubjectAndChapterServiceUnitTests`.
- **`ExamStatisticsServiceImpl.java`:** Thêm cột `Số lần rời màn hình` vào CSV UTF-8 BOM, giữ nguyên cơ chế escape công thức CSV. Đã có test trong `ExamStatisticsServiceUnitTests`.
- **`AiConfigService.java`, `GeminiConfig.java`, `admin/settings.html`:** Đổi model mặc định Ollama sang `qwen2.5:3b`, bổ sung gợi ý sửa lỗi HTTP 404 Ollama và tự tải model khi bấm preset Ollama Local.
- **`DataSeeder.java`:** Bổ sung `ensureSecondDemoPublishedExam` idempotent tạo đề thi `PUBLISHED` thứ hai (`Kiểm tra Thực hành Cơ sở dữ liệu & SQL`) khi cần, đổi log kết thúc sang trung tính.
- **`take.html`:** Giữ `violationCount` qua F5, khóa âm đồng hồ (`Math.max(0, ...)`), chống double-submit và timeout trùng lặp (`hasTriggeredTimeout`, `dataset.submitted`), thêm guard `onAnswerChanged` khi đang nộp/hết giờ.
- **`result.html`, `results.html`, `attempt-detail.html`, `detail.html`, `ai-generator.html`, `question/list.html`:** Đồng bộ giao diện Swiss Editorial, hiển thị bảng `Nhật ký giám sát phòng thi`, thay `alert()` ở modal chọn câu hỏi bằng `#manualModalAlertBox`, xử lý XSS `innerHTML` ở `result.html` bằng `textContent`, hiển thị ETA + khóa gửi trùng ở `ai-generator.html`, thay 2 icon `bi-stars` cuối cùng ở `question/list.html`.

### 4.3. Kết quả kiểm tra chuyên sâu A–D
- **A. Pessimistic Lock:**
  - `findByIdForUpdate` được gọi bên trong `@Transactional` tại cả `submitExam` và `recordViolation` (qua `getAttemptForUpdateAndVerifyOwner`).
  - Lock dòng `exam_attempts` được giữ suốt giao dịch `submitExam` (kiểm tra `IN_PROGRESS` -> `gradeAttempt` -> cập nhật `status`/`submittedAt`/`totalScore` -> commit).
  - `recordViolation` khóa dòng `ExamAttempt` trước khi đọc và tăng `violationCount + 1`, ngăn mất lượt ghi nhận đồng thời.
  - Không có nguy cơ deadlock giữa `submitExam`, `recordViolation` (chỉ khóa duy nhất 1 dòng `exam_attempts`) và `startOrResumeExam` (chỉ khóa `users` trước khi insert `exam_attempts`). *Ghi chú:* `saveAnswer` đọc `ExamAttempt` bằng `findById` (không `PESSIMISTIC_WRITE`), nhưng vẫn kiểm tra `status == IN_PROGRESS` và `deadlineWithBuffer` tại backend.
- **B. Batch Fetch:**
  - `loadSelectedOptionIdsByQuestion` gọi `attemptAnswerRepository.findByAttempt_Id(attemptId)` 1 lần cho mỗi lần `gradeAttempt`, `buildExamResultResponseDTO`, và `buildExamTakeResponseDTO` — giảm từ `N` query xuống `1` query.
  - Chỉ tải đáp án của một lượt thi (phạm vi nhỏ, không tải thừa toàn bộ bảng).
  - Xử lý an toàn attempt chưa có đáp án (`answers == null` hoặc rỗng -> `Set.of()`).
  - Giữ nguyên logic tập ID đáp án (`Set.equals`) trong `isQuestionAnsweredCorrectly`, bảo toàn kết quả chấm điểm.
- **C. Chapter Integrity:**
  - `ChapterServiceImpl.updateChapter` chặn đổi môn khi `questionRepository.countByChapter_Id(id) > 0`.
  - Ở tầng controller (`TeacherChapterController`), `ChapterFormDTO` có `@NotNull` cho `subjectId` và `@Valid` nên chặn `null` ngay từ đầu vào HTTP; ID môn không tồn tại hoặc thuộc giảng viên khác bị `SubjectServiceImpl.getSubjectByIdAndTeacher` từ chối (`ResourceNotFoundException` / `AccessDeniedException`). *Ghi chú nhỏ:* nếu gọi `updateChapter` trực tiếp trong Java bỏ qua `@Valid` với `dto.getSubjectId() == null` khi chương có `0` câu hỏi, `subjectRepository.findById(null)` sẽ ném `InvalidDataAccessApiUsageException`.
  - Có test cho cả trường hợp hợp lệ (`SubjectAndChapterServiceUnitTests` UNIT 1–14) và chuyển môn bất hợp pháp khi có câu hỏi (`UNIT 15`).
- **D. Exam Timeout:**
  - Frontend (`take.html`) khóa input, khóa nút xác nhận nộp, khóa `onAnswerChanged`, khóa double-submit (`dataset.submitted = 'true'`) khi hết giờ hoặc đã nộp.
  - Backend (`StudentExamServiceImpl`) tự kiểm tra `deadline` ở `saveAnswer` (`deadline + 10s`), `submitExam` (gắn `TIMEOUT` nếu quá `deadline + 10s`, chặn nộp lại nếu `status != IN_PROGRESS`), `startOrResumeExam`, `getExamTakeDetail`, `getExamResult`, và `getStudentAttemptHistory` — bảo vệ triệt để ngay cả khi gọi API trực tiếp.

---

## 5. Các vấn đề phát hiện
1. **Sai lệch số liệu trong tài liệu cũ (`FINAL_AUDIT_REPORT.md`, `FINAL_ACCEPTANCE_REPORT.md`):**
   - Cả hai báo cáo ghi `tag v1.0-defense tại 1c142dd`, thực tế `git rev-parse --short v1.0-defense` là `9c78573`.
   - `FINAL_AUDIT_REPORT.md` ghi `Java 21 / Maven 3.9.9` cho công cụ máy (thực tế máy cài `JDK 22.0.2`, `pom.xml` biên dịch mục tiêu Java 21).
   - `FINAL_ACCEPTANCE_REPORT.md` mục 10 ghi `Hiện có 18 file (và 2 file báo cáo mới)`, thực tế là `21` file sửa và `3` file mới (`ExamViolationLogItemDTO.java` + 2 báo cáo).
2. **Cấu hình model trong CSDL demo hiện tại (`./data/aiquiz_db`):**
   - Khi khởi động `mvn spring-boot:run`, `system_settings` trong `./data/aiquiz_db` đang lưu `model = qwen2.5:7b` trong khi Ollama cài sẵn trên máy chỉ có `qwen2.5:3b` (`1.9 GB`).
3. **Các giới hạn môi trường & ghi chú kỹ thuật không chặn release:**
   - Máy không cài `mysql` CLI / `docker`, và `GEMINI_API_KEY` đang trống.
   - Khi test trình duyệt trên đường dẫn không hợp lệ `/teacher/exams/new` (đường dẫn đúng của app là `/teacher/exams/create`), Spring trả `400` (`MethodArgumentTypeMismatchException` cho `id = "new"`).

---

## 6. Các vấn đề đã sửa
1. Cập nhật chính xác số liệu thực tế trong `FINAL_AUDIT_REPORT.md` (`v1.0-defense` -> `9c78573`, ghi rõ `JDK 22.0.2` mục tiêu Java 21, và giải thích rõ số file trước/sau Phase 2–4) và `FINAL_ACCEPTANCE_REPORT.md` (`9c78573`, `21 file sửa và 3 file mới`).
2. Trong phiên kiểm tra ADMIN trên trình duyệt (`/admin/settings`), đã bấm preset **Ollama Local** và **Lưu cấu hình AI** sang model **`qwen2.5:3b`** đang có sẵn trên máy để AI Generator và Trợ lý AI hoạt động ngay trên CSDL demo `./data/aiquiz_db`.
3. Không chỉnh sửa code Java/template/test đã ổn định (không phát sinh lỗi chức năng mới trong code).

---

## 7. Các vấn đề chưa xử lý
1. **MySQL 8.0 live migration (`V2__...` đến `V5__...`):** `BLOCKED` do thiếu `mysql` CLI và `docker` trên máy kiểm tra.
2. **Google Gemini API live:** `BLOCKED` do biến môi trường `GEMINI_API_KEY` đang rỗng.
3. **Các ghi chú kỹ thuật mức thấp (giữ nguyên theo nguyên tắc đóng băng code):** `ChapterServiceImpl.updateChapter` không tự check `dto.getSubjectId() == null` ở tầng service (đã có `@NotNull` + `@Valid` ở controller); `StudentExamServiceImpl.saveAnswer` chưa dùng `PESSIMISTIC_WRITE`.

---

## 8. Kết quả Maven test
- Lệnh: `mvn test -q` (chạy đầy đủ, không `-DskipTests`)
- **Suites:** `27`
- **Tests:** `281` (`281/281` PASS)
- **Failures:** `0`
- **Errors:** `0`
- **Skipped:** `0`
- **Exit code:** `0`

---

## 9. Kết quả Maven package
- Lệnh: `mvn clean package -q`
- **Kết quả:** `BUILD SUCCESS` (exit code `0`)
- **Artifact:** `target/aiquiz-1.0.0-SNAPSHOT.jar` (`61,485,599` bytes)

---

## 10. Kết quả diff check
- Lệnh: `git diff --check`
- **Exit code:** `0` (chỉ có cảnh báo chuẩn hóa LF/CRLF của Git trên Windows, không có trailing whitespace hay conflict marker).

---

## 11. Kết quả startup
- **Môi trường:** `Java 22.0.2`, `Apache Maven 3.9.9`, Ollama `qwen2.5:3b` chạy tại `127.0.0.1:11434`, cổng `8080` trống trước khi chạy, profile active `h2` (`jdbc:h2:file:./data/aiquiz_db`).
- **Khởi động (`mvn spring-boot:run`):** `Started AiQuizApplication in 3.939 seconds`, Tomcat lắng nghe tại `8080`.
- **CSDL demo:** Giữ nguyên `./data/aiquiz_db` (`DemoDataSeeder` ghi nhận đã có `109` câu hỏi và tự đảm bảo đề `PUBLISHED` thứ hai).
- **Log ứng dụng:** `0` lỗi startup, `0` lỗi Hibernate/database mapping, `0` lỗi Thymeleaf. *(Có 1 stacktrace `ClientAbortException: Connection reset by peer` khi tác vụ test trình duyệt tự động bị hủy giữa chừng lúc AI đang trả response, và 1 cảnh báo `400` khi kiểm thử URL sai `/teacher/exams/new`; sau khi dừng server, cổng `8080` đã được giải phóng sạch.)*

---

## 12. Kết quả browser manual review
Kiểm tra thủ công qua Chromium (`agent-browser`) trên `http://localhost:8080`:

| STT | Hạng mục kiểm tra | Kết quả | Ghi chú thực tế |
|-----|-------------------|---------|-----------------|
| 1 | Đăng nhập ADMIN (`admin`) | `PASS` | Điền sẵn tại `/login`, vào `/admin/dashboard` thành công |
| 2 | Đăng nhập TEACHER (`teacher`) | `PASS` | Vào `/teacher/dashboard` (`ThS. Nguyễn Văn Giảng`) |
| 3 | Đăng nhập STUDENT (`student1`, `student5`) | `PASS` | `student1` giữ nguyên trạng thái sẵn sàng cho đề `132`; dùng `student5` diễn tập đầy đủ phòng thi |
| 4 | Mở các Dashboard (Admin, Teacher, Student) | `PASS` | Hiển thị đúng số liệu và điều hướng |
| 5 | Question Bank (`/teacher/questions`) | `PASS` | Tải danh sách câu hỏi, `0` icon `bi-stars` |
| 6 | AI Generator (`/teacher/ai-generator`) | `PASS` | Cảnh báo 15 câu hiển thị đúng; tải `docs/archive/đề 1.pdf` (trang 1–2, 3 câu) với Ollama `qwen2.5:3b` sinh đủ `3/3` câu xem trước (không lưu rác vào DB) |
| 7 | Tạo & thiết lập đề thi (`/teacher/exams/create`, `/teacher/exams/1`) | `PASS` | Trang tạo mới hiển thị đúng; modal thêm câu hỏi thủ công khi chưa chọn hiện `#manualModalAlertBox` (không dùng `alert()`) |
| 8 | Phòng thi (`/student/attempts/299/take`) | `PASS` | Auto-save (`Đã lưu 11:34:32`), chuyển tab/mất tiêu điểm tăng vi phạm, giữ nguyên đáp án & badge `violationCount=2` sau khi tải lại trang, nộp bài thành công |
| 9 | Kết quả (`/student/attempts/299/result`, `/student/mistakes`, `/student/analytics`) | `PASS` | Hiển thị `0.67 / 10.0` chuẩn Swiss Editorial; trang Sổ tay câu sai & Bản đồ năng lực tải sạch |
| 10 | Bảng điểm (`/teacher/exams/2/results`, `/teacher/exams/132/results`) | `PASS` | 2 biểu đồ Chart.js, đầy đủ cột `Số lần rời màn hình` |
| 11 | Nhật ký vi phạm (`/teacher/exams/2/attempts/37`, `/teacher/exams/132/attempts/299`) | `PASS` | Hiển thị chi tiết `TAB_HIDDEN`, `WINDOW_BLUR` kèm timestamp `dd/MM/yyyy HH:mm:ss` (`Tổng số lần rời màn hình: 9`) |

---

## 13. Đánh giá mức độ sẵn sàng commit
- **Mã nguồn, unit/integration tests, đóng gói JAR, startup & luồng trình duyệt với H2 + Ollama `qwen2.5:3b`:** Đạt toàn bộ tiêu chí nghiệm thu.
- **Đề xuất commit message (chờ xác nhận của người dùng trước khi chạy `git commit`):**
  ```text
  chore: finalize EduQuiz AI defense readiness
  ```
- **Lưu ý trước khi commit:** Kiểm tra lại xem bảng điểm của `student5` trên đề `Kiểm tra Thực hành Cơ sở dữ liệu & SQL` (lượt thi `299` tạo trong bước kiểm tra trình duyệt trên `./data/aiquiz_db`) có cần giữ làm mẫu vi phạm cho giảng viên xem hay không (`student1` vẫn giữ nguyên đề mở `Vào thi ngay` để trình diễn).

**KẾT LUẬN CUỐI CÙNG: `READY WITH LIMITATIONS`** *(Sẵn sàng commit và bảo vệ với H2 + Ollama `qwen2.5:3b`; còn 2 hạng mục ngoài môi trường là MySQL 8.0 live migration và Gemini API live ở trạng thái `BLOCKED`).*
