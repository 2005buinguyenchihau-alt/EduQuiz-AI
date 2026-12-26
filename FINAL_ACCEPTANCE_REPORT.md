# FINAL ACCEPTANCE REPORT — EDUQUIZ AI (PHASE 6)

**Dự án:** EduQuiz AI — Hệ thống Số hóa Ngân hàng Câu hỏi và Thi Trực tuyến Tích hợp AI
**Thư mục:** `D:\EduQuiz AI`
**Nhánh Git:** `feature/eduquiz-subject-chapter` (HEAD: `f77bd57`, tag `v1.0-defense` tại `9c78573`, working tree có thay đổi chưa commit sẵn sàng để rà soát và commit)
**Kết luận nghiệm thu:** **READY WITH LIMITATIONS** *(Đạt 100% tiêu chuẩn chạy demo & bảo vệ bằng H2 + Ollama `qwen2.5:3b`; còn 2 hạng mục môi trường ngoài là MySQL 8.0 và Google Gemini API live ở trạng thái `BLOCKED` do máy hiện tại không cài MySQL/Docker và chưa đặt `GEMINI_API_KEY`).*

---

## 1. Tổng số vấn đề phát hiện (Phase 1 + đợt Hardening trước)
- **10 vấn đề nền từ đợt hardening:** A1 (`violationCount` trên bảng điểm & CSV), A2 (nhật ký vi phạm tại `attempt-detail.html`), A3 (giữ `violationCount` sau F5), A4 (preset Ollama `qwen2.5:3b` & lấy danh sách model), A5 (`DataSeeder` an toàn + đề thi thứ 2), đồng bộ Swiss Editorial 3 trang, bỏ `alert()` ở `detail.html`, vá `innerHTML` XSS ở `result.html`, sửa `take.html` khi hết giờ, cải thiện UX ETA ở `ai-generator.html`, sửa log khởi động `DataSeeder`.
- **5 phát hiện mới trong Final Master Audit (Phase 1):**
  1. `[HIGH]` `submitExam` và `recordViolation` trong `StudentExamServiceImpl` chưa dùng khóa bi quan (`PESSIMISTIC_WRITE`), tiềm ẩn rủi ro chấm điểm trùng hoặc mất số lần vi phạm khi đồng thời nộp/rời tab.
  2. `[MEDIUM]` `ChapterServiceImpl.updateChapter` cho phép chuyển chương đang có câu hỏi sang môn học khác, có nguy cơ lệch `Question.subject` và ném `IllegalStateException` ở `Question.syncAndValidateSubject()`.
  3. `[MEDIUM]` `StudentExamServiceImpl` còn truy vấn N+1 (`findByAttempt_IdAndQuestion_Id` trong vòng lặp) ở `buildExamResultResponseDTO`, `gradeAttempt`, và `buildExamTakeResponseDTO`.
  4. `[LOW]` `take.html` hàm `onAnswerChanged` chưa chặn early-return khi `isSubmitting || hasTriggeredTimeout`.
  5. `[LOW]` `teacher/question/list.html` vẫn còn 2 icon `bi-stars`.
- **Giới hạn môi trường ghi nhận trung thực:** Không có `mysql`/`docker` để chạy migration thật (`V2..V5`), và `GEMINI_API_KEY` trống.

---

## 2. Tổng số vấn đề đã sửa
- **10/10** vấn đề hardening + **5/5** phát hiện mới trong Phase 1–2 đã được sửa trực tiếp trong mã nguồn và kiểm chứng bằng unit/integration tests hoặc browser E2E.
- **0** lỗi phá vỡ tính năng cũ; bảo toàn nguyên vẹn `./data/aiquiz_db.mv.db`.

---

## 3. Các file thay đổi
*(Gồm tập thay đổi trước commit trên nhánh `feature/eduquiz-subject-chapter`)*

### Backend Java & DTO & Repository
- `src/main/java/com/exam/aiquiz/dto/ExamViolationLogItemDTO.java` *(tạo mới)* — DTO nhật ký vi phạm (`violationType`, `details`, `occurredAt`).
- `src/main/java/com/exam/aiquiz/dto/ExamTakeResponseDTO.java` — bổ sung `violationCount`.
- `src/main/java/com/exam/aiquiz/dto/ExamResultResponseDTO.java` — bổ sung `violationCount`, `List<ExamViolationLogItemDTO> violations`.
- `src/main/java/com/exam/aiquiz/repository/ExamAttemptRepository.java` — thêm `findByIdForUpdate` (`@Lock(LockModeType.PESSIMISTIC_WRITE)`).
- `src/main/java/com/exam/aiquiz/service/impl/StudentExamServiceImpl.java` — dùng khóa `PESSIMISTIC_WRITE` cho `submitExam` và `recordViolation`; thay vòng lặp N+1 `findByAttempt_IdAndQuestion_Id` bằng 1 lần batch `findByAttempt_Id`; nạp `violationCount` & `violations` cho trang thi/chi tiết.
- `src/main/java/com/exam/aiquiz/service/impl/ChapterServiceImpl.java` — chặn chuyển chương sang môn khác khi chương đã có câu hỏi (`countByChapter_Id > 0`).
- `src/main/java/com/exam/aiquiz/service/impl/ExamStatisticsServiceImpl.java` — đồng bộ cột `Số lần rời màn hình` trong CSV export.
- `src/main/java/com/exam/aiquiz/service/AiConfigService.java` — đổi `DEFAULT_OLLAMA_MODEL` sang `qwen2.5:3b`.
- `src/main/java/com/exam/aiquiz/config/GeminiConfig.java` — cải thiện hướng dẫn sửa lỗi HTTP 404 Ollama (`ollama pull` / `'Lấy model'`).
- `src/main/java/com/exam/aiquiz/config/DataSeeder.java` — đổi log khởi động sang trung tính; bổ sung `ensureSecondDemoPublishedExam` idempotent.

### Frontend Templates (Thymeleaf / JS)
- `src/main/resources/templates/admin/settings.html` — preset `qwen2.5:3b`, tự tải danh sách model khi chọn Ollama Local.
- `src/main/resources/templates/student/exams/take.html` — giữ `violationCount` qua F5, khóa âm đồng hồ, khóa double-submit & timeout, guard `onAnswerChanged`.
- `src/main/resources/templates/student/exams/result.html` — đồng bộ Swiss Editorial (`DESIGN.md`), thay `box.innerHTML` chuỗi lỗi động bằng `textContent`.
- `src/main/resources/templates/teacher/exams/results.html` — đồng bộ `.editorial-page-head`, `.ledger-strip`, Chart.js Swiss Editorial, thêm cột `Số lần rời màn hình`.
- `src/main/resources/templates/teacher/exams/attempt-detail.html` — đồng bộ Swiss Editorial và bổ sung bảng `Nhật ký giám sát phòng thi`.
- `src/main/resources/templates/teacher/exams/detail.html` — thay toàn bộ `alert()` trong modal chọn câu hỏi bằng `#manualModalAlertBox`.
- `src/main/resources/templates/teacher/ai-generator.html` — hiển thị ETA 10–25s, cảnh báo 15–20 câu, khóa `isGenerating` chống bấm lặp.
- `src/main/resources/templates/teacher/question/list.html` — thay 2 icon `bi-stars` bằng `bi-cpu` và `bi-file-earmark-text`.

### Tests & Báo cáo Audit
- `src/test/java/com/exam/aiquiz/StudentExamServiceUnitTests.java` — cập nhật mock batch `findByAttempt_Id`, bổ sung test giữ `violationCount` & `violations`.
- `src/test/java/com/exam/aiquiz/ExamStatisticsServiceUnitTests.java` — xác minh cột `Số lần rời màn hình` trong CSV.
- `src/test/java/com/exam/aiquiz/SubjectAndChapterServiceUnitTests.java` — thêm `UNIT 15` chặn chuyển môn khi chương có câu hỏi.
- `src/test/java/com/exam/aiquiz/SecurityAndAuthTests.java` — xác minh luồng F5 badge, chặn nộp lần 2, IDOR 403 `attempt-detail` & kết quả, CSV giảng viên.
- `FINAL_AUDIT_REPORT.md`, `FINAL_ACCEPTANCE_REPORT.md`.

---

## 4. Kết quả test (Phase 5 — chạy sau chỉnh sửa cuối cùng)
- Lệnh: `mvn test -q` và `mvn clean package -q` (chạy đầy đủ test, **không dùng `-DskipTests`**)
- **Suites:** `27`
- **Tests run:** `281`
- **Passed:** `281`
- **Failed:** `0`
- **Errors:** `0`
- **Skipped:** `0`
- **Tăng từ baseline:** `280 -> 281` (nhờ bổ sung test kiểm tra đúng lỗi toàn vẹn dữ liệu ở `ChapterServiceImpl`, không tăng ảo số lượng test).

---

## 5. Kết quả build & kiểm tra diff
- `mvn clean package -q`: **BUILD SUCCESS**, đóng gói thành công `target/aiquiz-1.0.0-SNAPSHOT.jar` (`61,485,599` bytes).
- `git diff --check`: **Exit code `0`** (không có lỗi khoảng trắng thừa hay conflict marker).

---

## 6. Kết quả Browser E2E (`agent-browser` Chromium thật, cổng `8099`, `jdbc:h2:mem:browser_e2e_db`)
- **ADMIN (`admin`):** `PASS` — Đăng nhập `/admin/dashboard` -> `/admin/settings` -> bấm preset **Ollama Local** tự điền `qwen2.5:3b` và tải chip `qwen2.5:3b` -> bấm **Kiểm tra kết nối** thành công (`4329 ms`, reply `"OK"`) -> **Lưu cấu hình AI** (`Đã lưu cấu hình AI thành công`).
- **TEACHER (`teacher`):** `PASS` —
  - `/teacher/exams/3/results`: Chart.js 2 biểu đồ + `.ledger-strip` (16 lượt, `62.5%`, `5.47`, `9.5 / 1.0`) + cột `Số lần rời màn hình` hiển thị đúng.
  - `/teacher/exams/1` (DRAFT): mở modal chọn câu hỏi thủ công, bấm xác nhận khi chưa chọn -> hiện `#manualModalAlertBox` (`Vui lòng tích chọn ít nhất 1 câu hỏi để thêm vào đề!`), không dùng `window.alert()`.
  - `/teacher/ai-generator`: chọn 15 câu hiện đúng cảnh báo `40–90 giây`; tải `đề 1.pdf` (trang 1–2, 3 câu) qua Ollama `qwen2.5:3b` -> sinh đủ **3/3 câu** hiển thị ở vùng xem trước để giảng viên duyệt/sửa trước khi lưu (`PREVIEW_VISIBLE=true TOTAL="3"`).
  - `/teacher/exams/4/attempts/17`: hiển thị `Nhật ký giám sát phòng thi` kèm `WINDOW_BLUR` / `TAB_HIDDEN` và timestamp `dd/MM/yyyy HH:mm:ss`.
- **STUDENT (`student1`):** `PASS` —
  - Đề 1 (`attempt 17`): chọn đáp án tự lưu (`Đã lưu 01:20:36`), chuyển sang tab mới (`about:blank`) rồi quay lại -> badge tăng cảnh báo (`Rời màn hình: 2`); đóng/mở lại đúng trang thi -> giữ nguyên `violationCount=2` và đáp án đã chọn; nộp bài thành công qua `#submitModal` -> `/student/attempts/17/result` hiển thị Swiss Editorial đúng chuẩn.
  - Đề 2 (`attempt 18` — **Timeout thật**): chọn đáp án tự lưu, đẩy `remainingSeconds = 2` -> đồng hồ đếm về `00:00` -> bật `#timeoutModal` -> tự động submit `#autoTimeoutForm` không vướng `beforeunload` và không double-submit -> về `/student/attempts/18/result` với điểm `0.5 / 10.0`.
- **Responsive Mobile (`390x844`) & JS Console:** `PASS` — `scrollWidth - clientWidth == 0` trên cả `results.html` và `attempt-detail.html`; 0 lỗi console JS. *(Lưu ý nhỏ: `.app-sidebar` có `transition: transform 0.2s ease`, khi co nhanh cửa sổ từ desktop xuống 390px sẽ mất ~200ms để trượt hết ra ngoài màn hình.)*

---

## 7. Kết quả MySQL 8.0
- **Trạng thái:** `BLOCKED` (máy hiện tại không cài `mysql` CLI và không có `docker`).
- **Đã kiểm tra tĩnh:** Toàn bộ `V2__...` đến `V5__...` và `rollback_V2..V5` tương thích cú pháp MySQL 8.0 InnoDB `utf8mb4` (`BIGINT`, `DATETIME(6)`, `AFTER`, `DROP INDEX ... ON ...`).
- **Cách chạy khi có MySQL 8.0 / Docker:** Chạy `scripts/smoke-mysql-v5.ps1 -UseDocker -ApplyV2ToV4` (hoặc trỏ `-DbHost`, `-DbName`, `-DbUser`, `-DbPassword`).

---

## 8. Kết quả Google Gemini API
- **Trạng thái:** `BLOCKED` (biến môi trường `GEMINI_API_KEY` đang rỗng; không dùng key giả).
- **Ollama Local (đã test thay thế thực tế):** `PASS` với `qwen2.5:3b` (`127.0.0.1:11434`), cả Test Connection lẫn sinh 3/3 câu hỏi từ PDF thật.

---

## 9. Kết quả Bảo mật
- **Authentication & Authorization (`SecurityConfig` + `@PreAuthorize`):** `PASS` — `/h2-console/**` bị khóa khi chưa bật dev/h2 console hoặc không phải `ROLE_ADMIN`; `STUDENT`/`TEACHER` bị chặn `403` khi truy cập trái vai trò.
- **IDOR Guard:** `PASS` — `student2` bị chặn `403` khi xem kết quả/ghi vi phạm vào attempt của `student1`; giảng viên không sửa/xem đề thi, câu hỏi, chương, môn của giảng viên khác.
- **AI Gate khi thi:** `PASS` — `POST /api/ai/assistant/chat` trả `403 Forbidden` khi sinh viên đang có lượt thi `IN_PROGRESS`.
- **Chống gian lận/chấm điểm lại:** `PASS` — Đáp án đúng & lời giải thích không gửi xuống client khi thi; khóa `uk_attempt_exam_student_lock` + `PESSIMISTIC_WRITE` chống tạo 2 lượt thi hoặc chấm điểm trùng; lịch sử câu hỏi cũ được bảo vệ bởi `QuestionServiceImpl` (chặn sửa/xóa khi đã có bài làm -> bắt buộc Clone) + snapshot ở `AttemptAnswer`.
- **XSS & Secret:** `PASS` — Đã xử lý `innerHTML` lỗi ở `result.html` bằng `textContent`, các màn hình preview dùng `escapeHtml`/`textContent`; API key mã hóa AES-GCM trong DB (fail-fast nếu profile ngoài `dev`/`h2`/`test` thiếu `AI_ENCRYPTION_SECRET`), mask key trên UI/log.

---

## 10. Những giới hạn còn lại
1. **MySQL 8.0 live migration (`V2..V5`):** `BLOCKED` do thiếu `mysql`/`docker` trên máy này; cần chạy lại `scripts/smoke-mysql-v5.ps1` trên máy mục tiêu nếu bảo vệ bằng MySQL.
2. **Gemini API live:** `BLOCKED` do chưa cấu hình `GEMINI_API_KEY`; nếu bảo vệ bằng Gemini cần dán key thật tại `/admin/settings` và kiểm tra trước giờ lên hội đồng.
3. **Thay đổi Git chưa commit:** Hiện có 21 file sửa và 3 file mới chưa commit (`ExamViolationLogItemDTO.java`, `FINAL_AUDIT_REPORT.md`, `FINAL_ACCEPTANCE_REPORT.md`) trên nhánh `feature/eduquiz-subject-chapter`.

---

## 11. Hướng dẫn chạy ứng dụng
1. Đảm bảo Ollama đang bật (nếu demo AI offline không cần internet):
   ```powershell
   ollama serve
   ```
   *(Xác nhận có `qwen2.5:3b` bằng `ollama list`.)*
2. Khởi chạy ứng dụng (mặc định profile `h2`, dữ liệu lưu tại `./data/aiquiz_db`):
   ```powershell
   cd "D:\EduQuiz AI"
   mvn spring-boot:run
   ```
   *(Hoặc chạy từ JAR đã đóng gói: `java -jar target\aiquiz-1.0.0-SNAPSHOT.jar`.)*
3. Mở trình duyệt tại `http://localhost:8080/login`.

---

## 12. Hướng dẫn chuẩn bị & reset dữ liệu Demo an toàn
- **Không tự động xóa database hiện tại.** Khi muốn làm sạch dữ liệu để diễn tập lại từ đầu:
  1. Dừng hẳn ứng dụng Spring Boot đang chạy (tránh khóa file `.mv.db`).
  2. Sao lưu thư mục `./data` sang nơi an toàn (ví dụ copy thành `data_backup_<ngay>`).
  3. Xóa `./data/aiquiz_db.mv.db` và `./data/aiquiz_db.trace.db` (chỉ làm thủ công khi có chủ đích).
  4. Khởi động lại `mvn spring-boot:run` — `DataSeeder` sẽ tự tái tạo sạch 2 môn (`CS201`, `CS301`), 7 chương, ngân hàng câu hỏi, 4 đề thi mẫu (trong đó có **2 đề `PUBLISHED`** đang mở để demo cả nộp thủ công lẫn hết giờ) và 16 lượt thi mẫu phân bố đều 5 khoảng điểm.

---

## 13. Danh sách tài khoản Demo (sử dụng nút điền sẵn tại `/login`)
*(Không ghi mật khẩu trong tài liệu công khai; trên màn hình `/login` đã tích hợp sẵn thẻ bấm 1 chạm cho từng vai trò.)*

| Vai trò | Username | Mục đích trình diễn |
| --- | --- | --- |
| **ADMIN** | `admin` | Quản trị tài khoản, theo dõi kỳ thi, cấu hình AI (Ollama `qwen2.5:3b` / Gemini) |
| **TEACHER** | `teacher` | Quản lý môn/chương/ngân hàng câu hỏi, số hóa PDF AI, tạo đề, bảng điểm & nhật ký vi phạm, xuất CSV |
| **TEACHER (phụ)** | `teacher2` | Minh họa kiểm thử phân quyền & chống IDOR giữa các giảng viên |
| **STUDENT** | `student1` .. `student5` | Vào thi trực tuyến, auto-save, chuyển tab ghi vi phạm, F5, nộp bài & xem điểm yếu AI |
| **LOCKED** | `locked_user` | Minh họa Spring Security từ chối tài khoản bị khóa |

---

## 14. Kịch bản trình diễn 5 phút trước hội đồng & trọng tâm phản biện
1. **Phút 1 — Tổng quan & Quản trị (`admin`):** Mở `/login` -> điền nhanh `admin` -> vào `/admin/settings`, chọn **Ollama Local** -> **Lấy model** (`qwen2.5:3b`) -> **Kiểm tra kết nối** -> **Lưu cấu hình AI** (nhấn mạnh lưu AES-GCM, không lộ key, có fallback/chạy offline bằng Ollama).
2. **Phút 2 — Số hóa PDF bằng AI (`teacher`):** Đăng nhập `teacher` -> `/teacher/ai-generator` -> tải `đề 1.pdf` (1–2 trang, 3 câu) -> sinh câu hỏi -> minh họa **Human-in-the-loop** (giảng viên rà soát/chỉnh sửa ở màn hình xem trước trước khi lưu vào Ngân hàng câu hỏi).
3. **Phút 3 — Lập đề & Thi trực tuyến (`student1`):** Đăng nhập `student1` -> vào thi đề đang mở -> chọn 1 đáp án (chỉ góc phải hiện `Đã lưu HH:mm:ss`) -> mở Trợ lý AI bị chặn `403` khi đang thi -> chuyển tab sang cửa sổ khác rồi quay lại (hiện badge `Rời màn hình: 1`) -> nhấn **F5** (badge & đáp án vẫn giữ nguyên) -> nộp bài, xem trang kết quả Swiss Editorial.
4. **Phút 4 — Giảng viên giám sát & Xuất báo cáo (`teacher`):** Đăng nhập `teacher` -> mở `/teacher/exams/{id}/results` (chỉ biểu đồ Chart.js phổ điểm, cột `Số lần rời màn hình`, nút **Xuất báo cáo CSV** UTF-8 BOM chống CSV formula injection) -> bấm **Bài làm** xem bảng **Nhật ký giám sát phòng thi** (`TAB_HIDDEN`/`WINDOW_BLUR`, timestamp).
5. **Phút 5 — Chốt bảo mật & Câu hỏi hội đồng:** Nhấn mạnh các rào chắn kỹ thuật: `AttemptAnswer` snapshot + cấm sửa/xóa câu đã thi (chỉ Clone), `BigDecimal` làm tròn chính xác `10.00`, `PESSIMISTIC_WRITE` + `uk_attempt_exam_student_lock` chống thi/nộp trùng, và IDOR guard ở toàn bộ tầng service.
