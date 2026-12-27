# KẾ HOẠCH TRIỂN KHAI NÂNG CẤP EDUQUIZ AI (IMPLEMENTATION PLAN)

> **Trạng thái:** Đề xuất thiết kế & lộ trình thực thi theo đúng 4 giai đoạn và Quy tắc an toàn. **Chưa thực hiện sửa code hay tạo migration ở bước này.**

---

## Nguyên tắc bảo toàn hệ thống hiện tại

1. **Tương thích ngược dữ liệu lịch sử (`exam_attempts`, `attempt_answers`, `exam_questions`):** Mọi cột hoặc bảng mới liên quan đến mã đề, đảo đáp án hay tự luyện tập phải dùng giá trị mặc định an toàn hoặc nullable cho dữ liệu cũ; không thay đổi ý nghĩa các cột hiện có.
2. **Tuân thủ quy ước Migration (`MigrationScriptsLintTests`):** Mỗi file `V<N>__*.sql` mới trong `src/main/resources/db/migration/` bắt buộc phải đi kèm `rollback_V<N>__*.sql`, cân bằng ngoặc `()` và kết thúc bằng `;`. Đồng thời cập nhật `MigrationScriptsLintTests.java` kiểm tra các version mới.
3. **Không phá vỡ hợp đồng DTO/API đang chạy:** Chỉ bổ sung trường mới với giá trị mặc định hợp lý; giữ nguyên các endpoint hiện có.
4. **Phân lập dữ liệu thi thật và luyện tập:** Luyện tập tự do của sinh viên dùng bảng riêng (`practice_sessions`, `practice_session_questions`, `practice_session_answers`), tuyệt đối không ghi vào `exam_attempts` và không dùng câu hỏi đang nằm trong đề thi `PUBLISHED`.

---

## Lộ trình triển khai theo thứ tự ưu tiên

### Giai đoạn 3.1 – Hoàn thiện Đảo thứ tự đáp án (Ưu tiên 1)

**Mục tiêu:** Khi bật tùy chọn đảo đáp án trên đề thi, mỗi lượt thi nhận thứ tự đáp án xáo trộn ổn định theo `(attemptId, questionId)` nhưng vẫn giữ nguyên tính chính xác khi chấm điểm và xem lại kết quả.

- **Database Migration (`V6__add_shuffle_options_to_exams.sql` + `rollback_V6__add_shuffle_options_to_exams.sql`):**
  - Thêm cột `shuffle_options BOOLEAN NOT NULL DEFAULT TRUE` vào bảng `exams` (sau `shuffle_questions`).
- **Entity / DTO / UI:**
  - `Exam.java`: thêm `private boolean shuffleOptions = true;`.
  - `ExamFormDTO.java` & `ExamDetailResponseDTO.java`: thêm `shuffleOptions` + hiển thị switch trên `teacher/exams/form.html` và trạng thái trên `teacher/exams/detail.html`.
- **Service (`StudentExamServiceImpl.buildExamTakeResponseDTO()`):**
  - Nếu `exam.isShuffleOptions()` là `true` **và** `q.getQuestionType() != QuestionType.TRUE_FALSE`:
    - Tạo bản sao mutable của `q.getOptions()`, xáo trộn bằng `Collections.shuffle(opts, new Random(attempt.getId() * 1009L + q.getId() * 31L))`.
    - Gán lại nhãn hiển thị tuần tự (`A, B, C, D...` theo `OptionLabel.values()[idx]`) trên `ExamOptionTakeDTO` để giao diện hiển thị mạch lạc A→D, trong khi `optionId` vẫn là ID thực trong `question_options`.
  - *Kiểm tra an toàn:* `saveAnswer()` và `gradeAttempt()` dùng `optionId` (`selectedOption.getId()`), không phụ thuộc `optionLabel` trên UI; khi lưu `AttemptAnswer` vẫn lưu `opt.getOptionLabel()` gốc của `QuestionOption` trong DB nên xem lại bài thi (`buildExamResultResponseDTO`) và `computeQuestionErrorStats` hoàn toàn chính xác.
- **Kiểm thử:**
  - Unit test trong `StudentExamServiceUnitTests` & `ExamServiceUnitTests`: xác minh 2 `attemptId` khác nhau cho thứ tự đáp án khác nhau (deterministic khi gọi lại cùng `attemptId`), `TRUE_FALSE` không bị đảo nhầm nhãn, `saveAnswer` và `gradeAttempt` chấm đúng 100% theo `optionId`.

---

### Giai đoạn 3.2 – Hỗ trợ nhiều Mã đề độc lập (Ưu tiên 2)

**Phân tích kiến trúc phù hợp nhất:**
Hiện tại `Exam` có `1` bộ `ExamQuestion` và `ExamAttempt` gắn với `Exam`. Để không làm gãy luồng soạn đề thủ công và dữ liệu đề thi đã phát hành trước đây, áp dụng mô hình **Mã đề tùy chọn (`ExamVariant`)**:
- Đề thi thông thường (tạo thủ công hoặc chỉ tạo 1 đề chuẩn) vẫn chạy trực tiếp với `exam.getExamQuestions()` (`variant == null`) như hiện tại.
- Đề thi cấu hình sinh **nhiều mã đề độc lập** (ví dụ `N = 2..10` mã đề: `101`, `102`, `103`...) từ ma trận đề thi sẽ tạo `N` bản ghi `ExamVariant`, mỗi `ExamVariant` có bộ `ExamVariantQuestion` riêng được bốc ngẫu nhiên theo cùng tập `ExamMatrixRuleDTO`.

- **Database Migration (`V7__add_exam_variants.sql` + `rollback_V7__add_exam_variants.sql`):**
  - Bảng `exam_variants`: `id`, `exam_id` (FK -> `exams`), `variant_code` (`VARCHAR(20)` — VD `"101"`), `created_at`, unique `(exam_id, variant_code)`.
  - Bảng `exam_variant_questions`: `id`, `variant_id` (FK -> `exam_variants` ON DELETE CASCADE), `question_id` (FK -> `questions`), `question_order`, `points`, unique `(variant_id, question_id)`.
  - Bảng `exam_attempts`: thêm cột `variant_id BIGINT NULL` (FK -> `exam_variants` ON DELETE SET NULL).
- **Entity & Repository mới:**
  - `ExamVariant.java`, `ExamVariantQuestion.java`, `ExamVariantRepository.java`, `ExamVariantQuestionRepository.java`.
  - Cập nhật `Exam.java` (`@OneToMany variants`) và `ExamAttempt.java` (`@ManyToOne variant`, nullable).
- **Nghiệp vụ Backend:**
  - `ExamServiceImpl`: thêm `generateVariantsByMatrix(examId, variantCount, rules, teacherId)`:
    - Kiểm tra điều kiện hợp lệ (chỉ ở `DRAFT`, đủ câu hỏi trong ngân hàng cho từng rule).
    - Sinh `variantCount` mã đề (`101`, `102`, ...), mỗi mã bốc ngẫu nhiên từ pool theo rule, cân bằng điểm thang 10.
    - Cập nhật `exam.setTotalQuestions(...)` bằng số câu mỗi mã đề; cập nhật `publishExam()` kiểm tra đề có câu hỏi (hoặc từ `examQuestions` hoặc từ `variants`, không có câu inactive).
  - `StudentExamServiceImpl`:
    - `startOrResumeExam()`: nếu `Exam` có danh sách `ExamVariant`, gán 1 `ExamVariant` cho `ExamAttempt` theo phân phối đều (`attemptCount % variants.size()` hoặc chọn mã đề ít lượt nhất) và lưu `attempt.setVariant(chosenVariant)`.
    - Helper `resolveExamQuestionItems(ExamAttempt)`: nếu `attempt.getVariant() != null` thì lấy từ `examVariantQuestionRepository`, ngược lại fallback `examQuestionRepository` (tương thích ngược 100%).
    - Áp dụng helper này cho `buildExamTakeResponseDTO()`, `saveAnswer()` (validate `questionId` thuộc mã đề của `attempt`), `gradeAttempt()`, `buildExamResultResponseDTO()`.
    - Hiển thị `variantCode` trên `ExamTakeResponseDTO`, `ExamResultResponseDTO`, và `TeacherAttemptItemDTO`.
  - `ExamStatisticsServiceImpl`:
    - `computeQuestionErrorStats()`: duyệt qua từng `ExamAttempt` đã hoàn thành và các câu hỏi thuộc đúng `variant` của lượt thi đó (hoặc `examQuestions` nếu `variant == null`), gom nhóm theo `questionId` để thống kê tỷ lệ sai chính xác ngay cả khi các mã đề có câu hỏi khác nhau.
- **Giao diện:**
  - `teacher/exams/detail.html`: thêm tùy chọn "Số lượng mã đề cần sinh (1 = 1 đề chuẩn, >1 = nhiều mã đề độc lập)" ở tab Ma trận và tab xem danh sách từng mã đề.
  - `student/exams/take.html`, `result.html`, `teacher/exams/results.html`: hiển thị huy hiệu `Mã đề: 101`.
- **Kiểm thử:**
  - Unit & Integration test: sinh 3 mã đề từ ma trận, xác minh mỗi mã đề đủ số câu và độ khó theo rule, nhiều sinh viên vào thi nhận phân bổ đều các mã đề, `saveAnswer` từ chối `questionId` thuộc mã đề khác, `gradeAttempt` & `getExamStatistics` tính đúng cho đề đa mã đề và đề cũ không có mã đề.

---

### Giai đoạn 3.3 – Phát triển tính năng Sinh viên tự tạo đề luyện tập từ ngân hàng câu hỏi (Ưu tiên 3)

**Mục tiêu:** Cho phép sinh viên chủ động chọn Môn học, Chương (tùy chọn nhiều chương hoặc toàn môn), Mức độ khó (tùy chọn) và Số lượng câu hỏi để hệ thống tạo một phiên tự luyện từ ngân hàng câu hỏi, làm bài, chấm điểm và xem giải thích.

- **Quy tắc bảo mật & toàn vẹn khảo thí (Bắt buộc):**
  1. **Không lộ đề thi đang mở:** Truy vấn câu hỏi cho chế độ tự luyện (`isActive = true`) **bắt buộc loại trừ** mọi `questionId` đang nằm trong bất kỳ `Exam` có `status = PUBLISHED` (kể cả qua `ExamQuestion` lẫn `ExamVariantQuestion`).
  2. **Chống gian lận chéo lúc đang thi:** Chặn toàn bộ endpoint `/student/practice/**` khi `studentExamService.hasActiveInProgressAttempt(studentId)` là `true` (tương tự `AiAssistantRestController`).
  3. **Tách biệt dữ liệu:** Không ghi vào `exam_attempts` hay `attempt_answers`, không ảnh hưởng bảng điểm giảng viên hay tỷ lệ đạt kỳ thi.
- **Database Migration (`V8__create_practice_sessions.sql` + `rollback_V8__create_practice_sessions.sql`):**
  - Bảng `practice_sessions`: `id`, `student_id` (FK `users`), `subject_id` (FK `subjects`), `title`, `difficulty_filter`, `total_questions`, `correct_count`, `score`, `status` (`IN_PROGRESS`, `COMPLETED`), `started_at`, `completed_at`.
  - Bảng `practice_session_questions`: `id`, `session_id` (FK `practice_sessions` ON DELETE CASCADE), `question_id` (FK `questions`), `question_order`.
  - Bảng `practice_session_answers`: `id`, `session_id` (FK `practice_sessions` ON DELETE CASCADE), `question_id` (FK `questions`), `selected_option_id` (FK `question_options`), unique `(session_id, question_id, selected_option_id)`.
- **Backend & Frontend:**
  - `StudentPracticeService` / `StudentPracticeServiceImpl`, `StudentPracticeController`:
    - `GET /student/practice`: form tạo đề tự luyện (chỉ hiển thị môn học có câu hỏi khả dụng ngoài đề đang `PUBLISHED`) + API lấy chương & số câu khả dụng theo môn + lịch sử các phiên tự luyện.
    - `POST /student/practice/start`: bốc ngẫu nhiên câu hỏi theo bộ lọc, tạo `PracticeSession`.
    - `GET /student/practice/{sessionId}/take` & `POST /student/practice/{sessionId}/submit` & `GET /student/practice/{sessionId}/result`: làm bài (có xáo trộn đáp án, không gửi `isCorrect` xuống client trước khi nộp), chấm điểm thang 10 và hiển thị lời giải thích.
  - Thêm nút truy cập *"Tự luyện tập"* trên `student/dashboard.html` và `fragments/layout.html`.
- **Kiểm thử:**
  - Test bảo mật: xác minh câu hỏi trong đề `PUBLISHED` không bao giờ xuất hiện trong đề tự luyện; xác minh khi có `IN_PROGRESS` exam attempt thì không thể tạo/làm đề tự luyện; test IDOR sinh viên A không xem/nộp được `PracticeSession` của sinh viên B.

---

### Giai đoạn 3.4 – Nâng cấp Thống kê và Đánh giá năng lực (Ưu tiên 4)

**Mục tiêu:** Nâng cấp màn hình thống kê của Giảng viên để nhận diện nhanh lỗ hổng kiến thức của lớp theo **Chương** và **Độ khó**, không chỉ theo từng câu rời rạc.

- **Backend (`ExamStatisticsServiceImpl`, `ExamStatisticsResponseDTO`, `QuestionErrorStatDTO`):**
  - Bổ sung vào `QuestionErrorStatDTO`: `difficultyLevel`, `chapterNumber`, `chapterTitle`, `correctCount`, `correctRate`.
  - Bổ sung vào `ExamStatisticsResponseDTO`:
    - `List<ChapterErrorStatDTO> chapterErrorStats`: tỷ lệ đúng/sai tổng hợp theo từng Chương trong đề thi (sắp xếp từ chương có tỷ lệ sai cao nhất).
    - `List<DifficultyErrorStatDTO> difficultyErrorStats`: tỷ lệ đúng/sai theo `EASY`, `MEDIUM`, `HARD`.
  - Giữ nguyên cấu trúc các trường cũ và CSV hiện tại (không làm vỡ test `ExamStatisticsServiceUnitTests`).
- **Giao diện (`teacher/exams/results.html`):**
  - Thêm bảng/biểu đồ tỷ lệ đúng-sai theo Chương và theo Mức độ khó ngay cạnh phần phân tích câu hỏi hay sai; thêm bộ lọc nhanh thí sinh có cảnh báo rời màn hình (`violationCount > 0`).
- **Kiểm thử:**
  - Mở rộng `ExamStatisticsServiceUnitTests` & `TeacherExamStatisticsControllerUnitTests` kiểm chứng số liệu từng chương, từng độ khó và trường hợp đề đa mã đề.

---

### Giai đoạn 3.5 – Các tối ưu & mở rộng tiếp theo (Ưu tiên 5)

1. **Hoàn thiện audit snapshot:** Gán `correctOptionLabelSnapshot` trong `StudentExamServiceImpl.saveAnswer()`.
2. **Bảo vệ tài nguyên AI & tối ưu bộ lọc:** Thêm rate-limiting nhẹ theo `userId` cho `/api/teacher/ai/generate`, `/api/student/attempts/*/ai-practice`, `/api/ai/assistant/chat`; tối ưu dropdown môn học phía sinh viên trong `StudentExamController`; bổ sung lọc `isAiGenerated` trong `QuestionSpecification`.
3. **Mở rộng đầu vào AI & ngân hàng câu hỏi (nếu cần):** Cho phép dán văn bản thuần trên `teacher/ai-generator.html` tái sử dụng `GeminiAiService.generateQuestions()`; cân nhắc `reviewStatus` tường minh nếu lưu nháp AI vào DB, import Excel/Word và chia sẻ ngân hàng câu hỏi giữa giảng viên ở pha sau.

---

## Kế hoạch kiểm thử (Giai đoạn 4 – Thực thi sau mỗi bước triển khai)

| Hạng mục | Phạm vi kiểm thử bắt buộc |
|---|---|
| **Unit Test** | `ExamServiceUnitTests`, `StudentExamServiceUnitTests`, `ExamStatisticsServiceUnitTests`, `QuestionServiceUnitTests`, `StudentPracticeServiceUnitTests` (mới), `GeminiAiServiceUnitTests`, `PdfExtractorServiceUnitTests`. |
| **Integration Test** | Kiểm tra luồng end-to-end với H2 + MockMvc: Tạo môn/chương/câu hỏi → Sinh đa mã đề từ ma trận → Sinh viên làm bài (đảo đáp án, auto-save, log vi phạm, nộp bài) → Thống kê giảng viên theo chương/độ khó → Sinh viên tự tạo đề luyện tập. |
| **Phân quyền & Bảo mật** | Cập nhật `SecurityAndAuthTests`: kiểm tra RBAC (`/student/practice/**`), IDOR trên `PracticeSession` và `ExamVariant`, đảm bảo không lộ `isCorrect` khi đang thi/đang tự luyện, không lộ câu hỏi đề `PUBLISHED` vào đề tự luyện, chặn tự luyện khi đang thi thật. |
| **Toàn vẹn dữ liệu & Migration** | Cập nhật `MigrationScriptsLintTests` cho `V6`, `V7`, `V8` và `rollback_V6..V8`; kiểm tra dữ liệu `ExamAttempt` cũ (`variant == null`) vẫn đọc kết quả và thống kê bình thường. |
| **Regression & Build Gate** | Chạy toàn bộ `mvn clean test` và `mvn clean package` sau mỗi giai đoạn hoàn thành, xác nhận 0 lỗi, 0 test bị skip/relax. |
