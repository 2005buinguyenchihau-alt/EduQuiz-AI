# BÁO CÁO AUDIT HIỆN TRẠNG HỆ THỐNG EDUQUIZ AI

- **Dự án:** EduQuiz AI – Xây dựng Hệ thống Số hóa Ngân hàng Câu hỏi và Thi Trực tuyến Tích hợp AI
- **Nhánh Git kiểm tra:** `feature/eduquiz-subject-chapter` (`D:\EduQuiz AI`, commit `237d044`)
- **Nền tảng kỹ thuật:** Java 21, Spring Boot 3.3.5 (Web, Thymeleaf, Spring Security 6, Data JPA, Validation), Apache PDFBox 2.0.31, H2 (mặc định dev/test) & MySQL 8.0+, Chart.js 4.4.4 (`pom.xml`, `application.properties`, `application-h2.properties`, `application-mysql.properties`).
- **Phạm vi kiểm tra:** Đọc trực tiếp source code `Controller`, `Service`, `Repository`, `Entity`, `DTO`, `Specification`, migration SQL (`V2`–`V5` và `rollback_V2`–`rollback_V5`), cấu hình bảo mật và các template Thymeleaf; chạy kiểm tra test suite hiện tại (`mvn test`: **281 tests run, 0 failures, 0 errors, 0 skipped**). Không gọi live Gemini API và không chỉnh sửa mã nguồn hay database.

---

## 1. Đánh giá chi tiết 4 giá trị cốt lõi

### 1.1. Hạn chế gian lận trong thi cử

| Tiêu chí | Trạng thái | Bằng chứng mã nguồn |
|---|---|---|
| **Xáo trộn thứ tự câu hỏi** | **Đã hoàn thành** | - Entity `Exam` có trường `shuffleQuestions` (mặc định `true`, `Exam.java#L47-L49`).<br>- Giảng viên bật/tắt trên form tạo/sửa đề (`ExamFormDTO.java`, `teacher/exams/form.html#L97-L100`).<br>- Khi sinh viên làm bài, `StudentExamServiceImpl.buildExamTakeResponseDTO()` thực hiện `Collections.shuffle(orderedList, new Random(attempt.getId() * 31L + 17L))` (`StudentExamServiceImpl.java#L898-L902`). Seed theo `attempt.getId()` giúp mỗi lượt thi có thứ tự riêng nhưng tải lại trang (F5) không bị xáo lại. |
| **Đảo thứ tự đáp án** | **Chưa có** | - Trong `StudentExamServiceImpl.buildExamTakeResponseDTO()` (`StudentExamServiceImpl.java#L906-L916`), `q.getOptions()` được map trực tiếp theo thứ tự gốc trong CSDL sang `ExamOptionTakeDTO` mà không có bước xáo trộn.<br>- Entity `Exam` chưa có cờ `shuffleOptions`. |
| **Tạo nhiều mã đề độc lập** | **Chưa có** | - `Exam` liên kết trực tiếp `1-N` với `ExamQuestion` (`Exam.java#L69-L71`, `ExamQuestion.java`).<br>- `ExamServiceImpl.generateQuestionsByMatrix()` (`ExamServiceImpl.java#L332-L418`) xóa bộ `ExamQuestion` cũ của `examId` và bốc 1 bộ câu hỏi duy nhất cho `Exam` đó.<br>- `ExamAttempt` liên kết thẳng tới `Exam`, chưa có thực thể/bảng mã đề (`ExamVariant`) hay `variantCode`. |
| **Ghi nhận rời tab / mất tiêu điểm** | **Đã hoàn thành (mức trình duyệt)** | - Giao diện phòng thi `student/exams/take.html#L557-L595` lắng nghe `visibilitychange` (gửi `TAB_HIDDEN`) và `window.blur` (gửi `WINDOW_BLUR`) với debounce `1500ms` tới `POST /api/student/attempts/{attemptId}/violations` (`ExamAutoSaveRestController.java#L46-L61`).<br>- `StudentExamServiceImpl.recordViolation()` (`StudentExamServiceImpl.java#L295-L336`) khóa pessimistic lượt thi, tăng `ExamAttempt.violationCount` và lưu chi tiết vào bảng `exam_attempt_violations` (`ExamViolationLog.java`).<br>- Hiển thị cảnh báo trực tiếp cho sinh viên trên phòng thi (`take.html#L198-L202`) và hiển thị `violationCount` trên bảng điểm giảng viên (`teacher/exams/results.html#L194-L201`) + nhật ký chi tiết trên `teacher/exams/attempt-detail.html#L121-L169`.<br>- *Hạn chế:* Chưa có ngưỡng tự động khóa/thu bài khi vượt quá số lần vi phạm; sự kiện JS phía client có thể bị can thiệp nếu thí sinh vô hiệu hóa script trên trình duyệt. |
| **Kiểm soát thời gian & lượt thi phía server** | **Đã hoàn thành** | - Mỗi sinh viên tối đa 1 lượt cho mỗi kỳ thi: khóa `uk_attempt_exam_student_lock` trên `ExamAttempt.attemptLockKey` (`examId + ":" + studentId`, `ExamAttempt.java#L12-L13, L61-L62`) kết hợp `userRepository.findByIdForUpdate(studentId)` và double-checked locking trong `startOrResumeExam()` (`StudentExamServiceImpl.java#L116-L154`).<br>- Kiểm tra `ExamStatus.PUBLISHED`, `startTime`, `endTime`.<br>- Tính `deadline = startedAt + durationMinutes` trên server ở cả `getExamTakeDetail()`, `saveAnswer()` (có buffer 10s trễ mạng), `submitExam()`, `getExamResult()` và `ExamStatisticsServiceImpl.getExamStatistics()`, tự động chuyển `AttemptStatus.TIMEOUT` và chấm điểm khi quá hạn. |
| **Không lộ đáp án đúng khi đang thi** | **Đã hoàn thành** | - `ExamTakeResponseDTO` chỉ dùng `ExamOptionTakeDTO` (`optionId`, `optionLabel`, `optionContent`) và `ExamQuestionTakeDTO` — không chứa `isCorrect` hay `explanation` (`StudentExamServiceImpl.java#L906-L934`).<br>- `getExamResult()` chặn xem kết quả khi `attempt.getStatus() == AttemptStatus.IN_PROGRESS` chưa hết giờ (`StudentExamServiceImpl.java#L401-L418`).<br>- `AiAssistantRestController.chat()` chặn `ROLE_STUDENT` sử dụng Trợ lý AI khi `hasActiveInProgressAttempt(studentId)` là `true` (`AiAssistantRestController.java#L60-L68`). Phòng thi `take.html` cũng không dùng `fragments/layout.html` nên không nhúng floating AI widget. |

---

### 1.2. Tái sử dụng ngân hàng câu hỏi

| Tiêu chí | Trạng thái | Bằng chứng mã nguồn |
|---|---|---|
| **Quản lý Môn học → Chương mục → Câu hỏi** | **Đã hoàn thành** | - `Subject.java`: `subjectCode` (unique), `subjectName`, `creditHours`, `teacher`.<br>- `Chapter.java`: `chapterNumber`, `chapterTitle`, unique `(subject_id, chapter_number)`.<br>- `Question.java`: liên kết bắt buộc `subject` và `chapter`; `@PrePersist`/`@PreUpdate` gọi `syncAndValidateSubject()` để ngăn lệch môn giữa `Chapter` và `Question` (`Question.java#L99-L127`).<br>- CRUD đầy đủ tại `TeacherSubjectController`, `TeacherChapterController`, `TeacherQuestionController` + API `/teacher/api/chapters`. |
| **Phân loại theo dạng & độ khó** | **Đã hoàn thành** | - `QuestionType`: `SINGLE_CHOICE`, `MULTIPLE_CHOICE`, `TRUE_FALSE`.<br>- `DifficultyLevel`: `EASY`, `MEDIUM`, `HARD`.<br>- `QuestionServiceImpl.validateQuestionOptions()` (`QuestionServiceImpl.java#L289-L327`) kiểm tra ràng buộc số phương án và số đáp án đúng theo từng `QuestionType`.<br>- Tìm kiếm/lọc phân trang theo môn, chương, dạng, độ khó, trạng thái `isActive`, từ khóa qua `QuestionSpecification` (`QuestionSpecification.java#L11-L57`). *(Lưu ý: `QuestionSpecification` chưa lọc theo `isAiGenerated` dù `QuestionStatsDTO` có đếm `aiGeneratedQuestions`).* |
| **Tái sử dụng câu hỏi trong nhiều kỳ thi** | **Đã hoàn thành (phạm vi từng giảng viên)** | - Bảng `exam_questions` (`ExamQuestion.java`) có unique theo `(exam_id, question_id)`, cho phép 1 `Question` nằm trong nhiều `Exam` khác nhau.<br>- `ExamServiceImpl.addManualQuestions()` và `generateQuestionsByMatrix()` lọc từ kho câu hỏi `isActive = true` thuộc môn học của đề thi.<br>- *Hạn chế:* Dữ liệu môn học/câu hỏi cô lập theo `teacherId` (IDOR check tại `SubjectServiceImpl`, `QuestionServiceImpl`), chưa có cơ chế chia sẻ kho câu hỏi giữa nhiều giảng viên hoặc import Excel/Word. |
| **Sinh đề theo ma trận** | **Đã hoàn thành** | - `ExamServiceImpl.generateQuestionsByMatrix()` (`ExamServiceImpl.java#L332-L418`) nhận danh sách `ExamMatrixRuleDTO` (`chapterId` tùy chọn hoặc toàn môn, `difficultyLevel`, `questionCount`), kiểm tra đủ quỹ câu hỏi trước khi xóa/ghi, bốc ngẫu nhiên bằng `Collections.shuffle(available)`, tránh trùng câu giữa các rule và tự động cân bằng điểm thang 10 (`rebalanceExamPoints`).<br>- `getMatrixAvailability()` cung cấp số lượng câu khả dụng theo từng chương/độ khó cho UI (`teacher/exams/detail.html`). |
| **Bảo toàn dữ liệu lịch sử khảo thí** | **Đã hoàn thành** | - `QuestionServiceImpl.updateQuestion()` (`QuestionServiceImpl.java#L151-L167`) cấm sửa câu hỏi nếu đã có `AttemptAnswer` (`attemptAnswerRepository.countByQuestion_Id > 0`) hoặc đang thuộc đề `PUBLISHED`/`CLOSED`.<br>- `QuestionServiceImpl.deleteQuestion()` (`QuestionServiceImpl.java#L204-L220`) cấm xóa câu hỏi đang dùng trong `ExamQuestion` hoặc `AttemptAnswer`; hỗ trợ tắt kích hoạt (`toggleQuestionStatus`) và nhân bản (`cloneQuestion`) để tạo phiên bản mới.<br>- `AttemptAnswer.java#L51-L60` có 3 cột snapshot (`questionContentSnapshot`, `selectedOptionContentSnapshot`, `correctOptionLabelSnapshot`); `StudentExamServiceImpl.saveAnswer()` lưu 2 cột đầu (`StudentExamServiceImpl.java#L275-L276`), riêng `correctOptionLabelSnapshot` hiện chưa được gán giá trị khi lưu. |

---

### 1.3. Theo dõi và đánh giá năng lực học viên

| Tiêu chí | Trạng thái | Bằng chứng mã nguồn |
|---|---|---|
| **Thống kê điểm thi & tỷ lệ đạt** | **Đã hoàn thành** | - `ExamStatisticsServiceImpl.getExamStatistics()` (`ExamStatisticsServiceImpl.java#L54-L179`) tự động chốt các lượt `IN_PROGRESS` đã quá hạn rồi tổng hợp `totalAttempts`, `averageScore`, `maxScore`, `minScore`, `passedCount`, `failedCount`, `passRate`, phổ điểm 5 khoảng (`ScoreDistributionDTO`), bảng điểm sinh viên có tìm kiếm, xem chi tiết bài làm (`getTeacherAttemptDetail`) và xuất CSV UTF-8 BOM (`exportExamResultsToCsv`, có chống CSV formula injection ở `escapeCsv`).<br>- UI `teacher/exams/results.html` vẽ biểu đồ cột phổ điểm và doughnut Đạt/Chưa đạt bằng Chart.js. |
| **Phân tích câu hỏi khó, dễ** | **Hoàn thành một phần** | - **Phía giảng viên:** `ExamStatisticsServiceImpl.computeQuestionErrorStats()` (`ExamStatisticsServiceImpl.java#L181-L259`) dùng batch query `findByAttempt_IdIn` (tránh N+1) tính `wrongCount`, `totalResponses`, `wrongRate (%)` cho từng câu trong đề thi và sắp xếp giảm dần theo tỷ lệ sai (`teacher/exams/results.html#L213-L256`). Tuy nhiên `QuestionErrorStatDTO` (`QuestionErrorStatDTO.java`) **chưa kèm nhãn độ khó cấu hình (`DifficultyLevel`) hay thông tin Chương**.<br>- **Phía sinh viên:** `StudentExamServiceImpl.getStudentAnalytics()` tính tỷ lệ trả lời đúng theo từng mức độ `EASY`, `MEDIUM`, `HARD` (`DifficultyMasteryItem`, `StudentExamServiceImpl.java#L787-L814`). |
| **Thống kê kết quả theo chương và độ khó** | **Hoàn thành phía Sinh viên; Chưa có phía Giảng viên** | - Sinh viên có trang `Bản đồ năng lực` (`/student/analytics`, `student/analytics.html`) thống kê `chapterMasteries` (sắp xếp từ chương yếu nhất) và `difficultyMasteries`.<br>- Giảng viên hiện chỉ có thống kê theo đề thi và từng câu hỏi trong đề (`teacher/exams/results.html`), **chưa có** thống kê tỷ lệ đúng/sai theo từng Chương hay theo Độ khó trên màn hình kết quả của giảng viên hoặc tổng hợp nhiều kỳ thi. |
| **Theo dõi tiến bộ học tập** | **Đã hoàn thành (phía Sinh viên)** | - `StudentAnalyticsDTO.scoreTrend` + biểu đồ đường `scoreTrendChart` trong `student/analytics.html#L207-L246` theo dõi biến động điểm số qua các lần thi (lọc theo tất cả môn hoặc từng môn).<br>- Giảng viên chưa có biểu đồ theo dõi tiến bộ của một sinh viên xuyên suốt nhiều kỳ thi. |
| **Dữ liệu hỗ trợ giảng viên điều chỉnh giảng dạy** | **Hoàn thành mức cơ bản** | - Giảng viên thấy danh sách câu hỏi có tỷ lệ sai cao nhất trong từng kỳ thi để điều chỉnh ôn tập; tuy nhiên thiếu gom nhóm tỷ lệ sai theo Chương và Độ khó để kết luận nhanh phần kiến thức nào cả lớp yếu nhất. |

---

### 1.4. Hỗ trợ học viên tự luyện tập

| Tiêu chí | Trạng thái | Bằng chứng mã nguồn |
|---|---|---|
| **Sổ tay câu hỏi sai** | **Đã hoàn thành** | - `GET /student/mistakes` (`StudentExamController.java#L118-L133`, `StudentExamServiceImpl.getStudentMistakes()` `#L555-L646`): tự động tổng hợp câu làm sai hoặc bỏ trống từ các lượt `SUBMITTED`/`TIMEOUT`, gom theo `questionId`, đếm `wrongCount`, ưu tiên câu chọn nhầm trước câu bỏ trống, lọc theo môn học và độ khó. |
| **Flashcard và tự làm lại** | **Đã hoàn thành** | - `student/mistakes.html` cung cấp 3 chế độ trên cùng dữ liệu sổ tay:<br>  1. *Danh sách & Giải thích* (kèm đánh dấu "Đã nắm vững" theo phiên JS).<br>  2. *Flashcard lật thẻ* (hiển thị đáp án đúng & giải thích, hỗ trợ phím tắt).<br>  3. *Tự làm lại (Self Drill)*: chọn tối đa 10 câu ưu tiên hàng đầu để làm lại và chấm điểm ngay trên trình duyệt (không ghi đè điểm thi chính thức). |
| **AI phân tích điểm yếu & sinh câu luyện tập bổ sung** | **Đã hoàn thành** | - `POST /api/student/attempts/{attemptId}/ai-practice` (`StudentAiPracticeRestController.java`) gọi `GeminiAiServiceImpl.generateWeakSpotPractice()` (`GeminiAiServiceImpl.java#L218-L250`).<br>- Lấy tối đa 8 câu sai (hoặc 6 câu ở `challengeMode` nếu đạt 100%) gửi AI để trả về `diagnosis`, `weakTopics` và 3–5 câu hỏi trắc nghiệm mới hoàn toàn (`AiWeakSpotPracticeResponseDTO`).<br>- Sinh viên làm và chấm trực tiếp trong modal tại `student/exams/result.html#L216-L577`. Ngoài ra có nút *"Hỏi AI giải thích câu sai này"* và widget Trợ lý AI (`fragments/ai-widget.html`). |
| **Sinh viên tự tạo đề luyện tập từ ngân hàng câu hỏi (theo môn, chương, số câu)** | **Chưa có** | - Trong `StudentExamController.java` và `StudentExamServiceImpl.java`, không có luồng hay bảng dữ liệu nào cho phép sinh viên tự chọn môn/chương/số câu để rút đề luyện tập từ `QuestionRepository`.<br>- Trang `/student/exams` chỉ hiển thị các `Exam` ở trạng thái `PUBLISHED` do giảng viên phát hành (và chỉ được làm 1 lần). |

---

## 2. Đánh giá quy trình tích hợp AI (Google Gemini)

| Thành phần quy trình | Trạng thái | Bằng chứng & Nhận xét kỹ thuật |
|---|---|---|
| **Trích xuất PDF bằng Apache PDFBox** | **Đã hoàn thành** | - `PdfExtractorServiceImpl.java` dùng `PDDocument.load()` và `PDFTextStripper` (PDFBox 2.0.31), hỗ trợ chọn `startPage`–`endPage` tối đa `40` trang/lần (`pdf.extract.max-pages`), từ chối PDF mã hóa, lọc ký tự điều khiển và phát hiện PDF scan ít text (`MIN_TEXT_LENGTH = 50`, `MIN_CHARS_PER_PAGE_SCAN_THRESHOLD = 20`) — chưa hỗ trợ OCR. |
| **Chia nhỏ tài liệu xử lý** | **Đã hoàn thành** | - `GeminiAiServiceImpl.generateQuestions()` (`#L39-L103`) chia theo đoạn văn (`12.000` ký tự/chunk cho Gemini, `6.000` cho Ollama), phân bổ quota câu hỏi theo tỷ lệ độ dài (`allocateQuotaByChunkLength`), khử trùng lặp và chạy tối đa `2` lượt backfill nếu thiếu số lượng yêu cầu. |
| **Sinh JSON có cấu trúc & sửa lỗi JSON** | **Đã hoàn thành** | - Ép `responseMimeType: "application/json"` (`GeminiAiServiceImpl.java#L301`), `temperature = 0.2`, retry 1 lần khi parse lỗi (`MAX_PARSE_RETRIES = 1`).<br>- `cleanJsonContainer()`, `repairJsonArray()` (cắt bỏ object dở dang cuối mảng bị truncate do token limit), `normalizeParsedQuestions()`, `filterValidQuestions()` kiểm tra câu hỏi hợp lệ trước khi trả về preview. |
| **Đa dạng loại câu hỏi & độ khó** | **Đã hoàn thành** | - `buildPrompt()` hướng dẫn rõ cấu trúc cho `SINGLE_CHOICE`, `MULTIPLE_CHOICE`, `TRUE_FALSE` và mức độ `EASY`, `MEDIUM`, `HARD` cùng `explanation` bám sát tài liệu. |
| **Giảng viên xem trước, chỉnh sửa, duyệt trước khi lưu** | **Đã hoàn thành (tách bạch bản nháp AI và câu đã lưu; cần lưu ý metadata duyệt)** | - `/api/teacher/ai/generate` chỉ trả về `List<AiQuestionPreviewDTO>` **chưa ghi CSDL**.<br>- Trên `teacher/ai-generator.html`, giảng viên chỉnh sửa nội dung, đáp án, chọn/bỏ chọn rồi mới gọi `POST /api/teacher/ai/save`.<br>- `AiQuestionBankServiceImpl.saveAiGeneratedQuestions()` (`#L32-L98`) xác thực IDOR môn/chương, validate số đáp án đúng theo `QuestionType` rồi mới lưu vào `questions` với `isAiGenerated = true`.<br>- *Hạn chế:* `Question` mới chỉ có cờ `isAiGenerated` (đánh dấu nguồn gốc AI) và `isActive`, chưa có trường `reviewStatus` hay `reviewedBy`/`reviewedAt` để phân biệt rạch ròi giữa câu AI chờ duyệt trong DB (nếu sau này cho phép lưu nháp) với câu đã kiểm duyệt chính thức. |
| **Đa nhà cung cấp & bảo mật API key** | **Đã hoàn thành** | - `AiConfigServiceImpl` + `GeminiConfig`: mặc định Google Gemini (`gemini-2.5-flash` fallback `gemini-2.5-flash-lite`), hỗ trợ OpenAI-compatible (Groq, OpenRouter, Ollama) tại `/admin/settings`. API key lưu DB được mã hóa AES-GCM (`enc:v1:`), bắt buộc `AI_ENCRYPTION_SECRET` khi chạy profile ngoài `dev/h2/test`, và redact key trong log lỗi. |

---

## 3. Đánh giá Bảo mật, Phân quyền, Toàn vẹn dữ liệu & Kiểm thử

- **Phân quyền URL & Method (`SecurityConfig.java`):**
  - `@EnableMethodSecurity` + phân quyền chặt chẽ: `/admin/**`, `/api/admin/**` → `ROLE_ADMIN`; `/teacher/exams/*/results*`, `/teacher/exams/*/attempts/*` → `TEACHER` hoặc `ADMIN`; `/teacher/**`, `/api/teacher/**` → `ROLE_TEACHER`; `/student/**`, `/api/student/**` → `ROLE_STUDENT`; `/api/ai/**` → authenticated.
  - CSRF bật mặc định (chỉ miễn `/h2-console/**` ở profile `h2`/`dev`; profile khác `denyAll()`).
- **Chống IDOR (Insecure Direct Object Reference):**
  - Các service nghiệp vụ đều kiểm tra quyền sở hữu: `subjectService.getSubjectByIdAndTeacher`, `chapterService.getChapterByIdAndTeacher`, `QuestionServiceImpl.getQuestionAndVerifyOwner`, `ExamServiceImpl.getExamAndVerifyOwner`, `ExamStatisticsServiceImpl.getExamAndVerifyPermission`, `StudentExamServiceImpl.getAttemptAndVerifyOwner`.
- **Toàn vẹn dữ liệu & đồng thời:**
  - `attempt_lock_key` unique + pessimistic lock ngăn 1 sinh viên tạo nhiều `ExamAttempt` cho cùng 1 `Exam` khi bấm song song.
  - `uk_attempt_question_option` (`V3`) hỗ trợ lưu nhiều đáp án cho `MULTIPLE_CHOICE` và `deleteByAttempt_IdAndQuestion_Id` + `flush()` trước khi insert lại.
  - `V2`–`V5` đều có script `rollback_V*` đối ứng và được kiểm tra bởi `MigrationScriptsLintTests.java`.
- **Hiện trạng bộ kiểm thử tự động:**
  - Đã chạy `mvn test` trên source hiện tại: **281 tests run, 0 failures, 0 errors, 0 skipped** (gồm Unit Test, MockMvc Security/Auth/Controller Test, Repository Test và Migration Lint Test).
- **Điểm cần lưu ý về bảo mật/toàn vẹn hiện tại:**
  1. `StudentExamController` (`listExams`, `viewExamHistory`, `viewMistakeNotebook`, `viewStudentAnalytics`) gọi `subjectRepository.findAll()` để đổ dropdown lọc môn học — có thể làm lộ danh sách tên/mã các môn học chưa có đề thi nào được công bố cho sinh viên.
  2. `AttemptAnswer.correctOptionLabelSnapshot` đã khai báo ở DB/Entity nhưng chưa được gán trong `StudentExamServiceImpl.saveAnswer()`.
  3. Chưa có rate-limiting cho các endpoint AI (`/api/teacher/ai/generate`, `/api/student/attempts/*/ai-practice`, `/api/ai/assistant/chat`) để tránh spam API quota.
  4. Khi triển khai tính năng **sinh viên tự tạo đề luyện tập từ ngân hàng câu hỏi**, bắt buộc phải lọc loại trừ các câu hỏi đang thuộc đề thi ở trạng thái `PUBLISHED` (hoặc chưa kết thúc) để không làm lộ đề thi thật đang mở.
