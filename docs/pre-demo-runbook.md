# Pre-Demo Runbook — EduQuiz AI (`v1.0-defense`)

> Tài liệu thao tác nhanh trước giờ bảo vệ 10–15 phút trên Windows PowerShell.

---

## 1. Kiểm Tra Nhanh & Khởi Động Trước Giờ Demo

### Bước 1: Kiểm tra baseline & trạng thái máy
```powershell
cd "D:\EduQuiz AI"
git status -sb
mvn test -q
```
Kỳ vọng: `27/27` test suites, `279/279` tests pass, working tree sạch (`## feature/eduquiz-subject-chapter`).

### Bước 2: (Nếu demo AI offline) Bật Ollama Local trên cổng `11434`
Mở một cửa sổ PowerShell riêng và giữ chạy nền:
```powershell
ollama serve
```
Kiểm tra model `qwen2.5:3b` đã sẵn sàng:
```powershell
Invoke-RestMethod -Uri "http://127.0.0.1:11434/api/tags" -TimeoutSec 3 | Select-Object -ExpandProperty models | Select-Object name
```

### Bước 3: Khởi động ứng dụng Spring Boot (`http://localhost:8080`)
* **Cách A — Chạy mặc định H2 `MODE=MySQL` (khuyên dùng khi demo nhanh, zero-config):**
```powershell
cd "D:\EduQuiz AI"
mvn spring-boot:run
```
* **Cách B — Chạy với MySQL 8.0 thật (`SPRING_PROFILES_ACTIVE=mysql`):**
  *(Bắt buộc đặt `AI_ENCRYPTION_SECRET`, nếu thiếu ứng dụng sẽ fail-fast ngay khi khởi động)*
```powershell
cd "D:\EduQuiz AI"
$env:SPRING_PROFILES_ACTIVE = "mysql"
$env:DB_USERNAME = "root"
$env:DB_PASSWORD = "<your_mysql_password>"
$env:AI_ENCRYPTION_SECRET = "<random_secret_min_16_chars>"
mvn spring-boot:run
```

Kiểm tra nhanh cổng ứng dụng:
```powershell
(Invoke-WebRequest -Uri "http://127.0.0.1:8080/login" -UseBasicParsing).StatusCode
```
Kỳ vọng: `200`.

---

## 2. Checklist 5 Chặng Demo (Tài Khoản Mẫu & Kỳ Vọng)

| Chặng | Tài khoản | Thao tác thực hiện | Kỳ vọng UI / HTTP & Điểm nhấn |
| :---: | :--- | :--- | :--- |
| **1. Auth & Role** | `locked_user` / `Locked@123` | Mở `/login`, thử đăng nhập `locked_user` | Bị chặn đăng nhập (`?error=true`), chứng minh kiểm tra `UserStatus.LOCKED`. Thử `/h2-console/` -> redirect `/login` (không public). |
| **2. Admin AI & Monitor** | `admin` / `Admin@123` | Vào `/admin/settings`, kiểm tra kết nối AI (`Ollama Local` `qwen2.5:3b` hoặc `Gemini` `gemini-2.5-flash`) | API Key hiển thị dạng mask (`AIzaSy••••••••`), lưu DB dưới dạng `enc:v1:...` (AES-GCM). Vào `/admin/exams` xem giám sát kỳ thi. |
| **3. Teacher PDF & Matrix** | `teacher` / `Teacher@123` | Vào `/teacher/ai-generator`, tải `docs/archive/đề 1.pdf` (trang `1–2`, `3` câu); sửa nhẹ 1 câu rồi lưu. Tạo/mở đề `DRAFT` ở `/teacher/exams` | Sinh câu hỏi hợp lệ -> màn hình duyệt/sửa Human-in-the-loop -> lưu ngân hàng. Mở đề kiểm tra chia điểm `BigDecimal` tổng đúng `10.00`. |
| **4. Student Thi & Chống gian lận** | `student1` / `Student@123` | Vào `/student/exams`, bấm bắt đầu đề `PUBLISHED`. Chuyển tab trình duyệt 1 lần; mở tab thứ 2 gọi Trợ lý AI; chọn đáp án & Nộp bài | Phòng thi `take.html` không có `#aiFloatingWidget`; chuyển tab bật badge **Rời màn hình: 1** (`POST .../violations` -> `200`); tab 2 gọi `/api/ai/assistant/chat` bị chặn **`403`**; sau nộp bài xem điểm, giải thích & gợi ý luyện tập điểm yếu. |
| **5. Teacher Thống kê & CSV** | `teacher` / `Teacher@123` | Vào `/teacher/exams/{id}/results`, xem phổ điểm Chart.js & bấm Xuất CSV | Hiển thị phổ điểm 5 khoảng, tỷ lệ câu sai (batch query chống N+1), cột số lần rời màn hình, tải về file `.csv` mở Excel chuẩn UTF-8 BOM không lỗi font. |

---

## 3. Lệnh Tùy Chọn Khi Có Key / MySQL Thật

* **Chạy live benchmark Gemini (`gemini-2.5-flash`) và cập nhật `docs/benchmark-ai.md`:**
```powershell
cd "D:\EduQuiz AI"
$env:GEMINI_API_KEY = "<your_actual_gemini_api_key>"
powershell -NoProfile -ExecutionPolicy Bypass -File ".\scripts\benchmark-gemini-live.ps1"
```

* **Chạy smoke test MySQL 8.0 (`V5` apply -> verify -> rollback dry-run -> re-apply):**
```powershell
cd "D:\EduQuiz AI"
# Nếu dùng Docker trên máy có sẵn Docker:
powershell -NoProfile -ExecutionPolicy Bypass -File ".\scripts\smoke-mysql-v5.ps1" -UseDocker

# Hoặc nếu dùng MySQL Server cục bộ:
$env:DB_PASSWORD = "<your_mysql_password>"
powershell -NoProfile -ExecutionPolicy Bypass -File ".\scripts\smoke-mysql-v5.ps1"
```

* **Đẩy nhánh & tag bảo vệ `v1.0-defense` lên remote `origin` (sau khi gắn remote):**
```powershell
git remote add origin <your_repo_url>
git push -u origin feature/eduquiz-subject-chapter
git push origin v1.0-defense
```
