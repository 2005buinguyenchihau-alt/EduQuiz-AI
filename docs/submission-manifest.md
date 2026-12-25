# Submission & Demo Manifest — EduQuiz AI

> **Nhánh chính:** `feature/eduquiz-subject-chapter`  
> **Baseline kiểm thử:** `27/27` test suites, `279/279` tests pass (`mvn test -q`).

---

## 1. Danh Sách Tài Liệu Cốt Lõi Cần Nộp / Mang Theo Khi Bảo Vệ

| Tài liệu / Script | Đường dẫn | Mục đích sử dụng |
| :--- | :--- | :--- |
| Hướng dẫn tổng quan & cài đặt | [README.md](../README.md) | Tài khoản demo, cấu hình `.env`, cách chạy H2 & MySQL 8.0 |
| Quy chuẩn thiết kế giao diện | [DESIGN.md](../DESIGN.md) | Giải thích ngôn ngữ thiết kế Swiss Editorial & WCAG AA |
| Báo cáo Benchmark & Smoke Test | [benchmark-ai.md](benchmark-ai.md) | Số liệu thật: `279/279` tests, Ollama `qwen2.5:3b`, HTTP smoke `8099` |
| Checklist bảo vệ & Kịch bản 5 phút | [defense-checklist.md](defense-checklist.md) | 8 lớp gia cố, ranh giới kiểm chứng và flow demo 5 chặng |
| Bộ thẻ phản biện nhanh (1–2 trang) | [defense-qa-sheet.md](defense-qa-sheet.md) | Bảng Trước–Sau 9 hạng mục, 6 câu hỏi 30s, giới hạn đã biết |
| Dàn ý 9 Slides bảo vệ | [defense-slides-outline.md](defense-slides-outline.md) | Cấu trúc từng slide + kịch bản dự phòng sự cố |
| Lời thuyết trình chi tiết 9 Slides | [defense-slide-deck-script.md](defense-slide-deck-script.md) | Speaker notes 30–45s/slide + câu hỏi hóc búa |
| Runbook thao tác trước giờ demo | [pre-demo-runbook.md](pre-demo-runbook.md) | Lệnh bật app, bật Ollama, checklist 5 chặng demo |
| Checklist MySQL 8.0 & `V2`–`V5` | [mysql-migration-checklist.md](mysql-migration-checklist.md) | Khác biệt H2 vs MySQL 8.0 và thứ tự lệnh migration |
| Script Smoke Test MySQL 8.0 `V5` | [smoke-mysql-v5.ps1](../scripts/smoke-mysql-v5.ps1) | Tự động `V5 -> verify -> rollback dry-run -> re-apply` |
| Script Benchmark Gemini Live | [benchmark-gemini-live.ps1](../scripts/benchmark-gemini-live.ps1) | Chạy `gemini-2.5-flash` khi có `GEMINI_API_KEY` và ghi vào `benchmark-ai.md` |

*(Ghi chú: File nháp cá nhân nằm trong `docs/archive/` và DB cục bộ `data/`, `.env` đều đã nằm trong `.gitignore`, không đưa lên Git).*

---

## 2. Trạng Thái Tag `v1.0-defense` & Lệnh Push Git An Toàn

Hiện tại repo local **chưa gắn `remote origin`**.
* Tag `v1.0-defense` hiện đang trỏ tại `1c142dd` (mốc chốt toàn bộ code, migration, 279/279 tests và `defense-qa-sheet.md`).
* Các commit tiếp theo (`20f6726` và commit hiện tại) chỉ bổ sung tài liệu thuyết trình và manifest trong `docs/`, không sửa bất kỳ dòng code Java/HTML/SQL nào.

### Chọn 1 trong 2 phương án trước khi push lần đầu lên `origin`:
* **Phương án A (Khuyên dùng — giữ bất biến mốc code/test):** Giữ `v1.0-defense` tại `1c142dd` và push toàn bộ nhánh `feature/eduquiz-subject-chapter` (`HEAD`) cùng tag:
  ```powershell
  git remote add origin <your_repo_url>
  git push -u origin feature/eduquiz-subject-chapter
  git push origin v1.0-defense
  ```
* **Phương án B (Chỉ dùng khi tag CHƯA từng push lên remote và muốn tag trỏ thẳng vào `HEAD` chứa đủ speaker notes/manifest):**
  ```powershell
  git tag -fa v1.0-defense -m "EduQuiz AI defense readiness milestone (code + full defense docs)"
  git remote add origin <your_repo_url>
  git push -u origin feature/eduquiz-subject-chapter
  git push origin v1.0-defense
  ```
  *(Tuyệt đối không chạy `git push --force` lên tag nếu tag đã từng được push lên remote chia sẻ).*

---

## 3. Checklist Trước Giờ Vào Phòng Bảo Vệ (T-10 Phút)

1. **Bật Ollama Local trước nếu demo offline (cổng `11434` hiện mặc định đang tắt):**
   ```powershell
   # Cửa sổ PowerShell 1 (giữ mở):
   ollama serve
   ```
   Kiểm tra lại model `qwen2.5:3b` đang lắng nghe:
   ```powershell
   Invoke-RestMethod -Uri "http://127.0.0.1:11434/api/tags" -TimeoutSec 3 | Select-Object -ExpandProperty models | Select-Object name
   ```
2. **Nếu có `GEMINI_API_KEY` thật và muốn dùng Gemini trên máy demo:**
   ```powershell
   $env:GEMINI_API_KEY = "<your_actual_gemini_api_key>"
   ```
3. **Khởi động ứng dụng (cửa sổ PowerShell 2):**
   ```powershell
   cd "D:\EduQuiz AI"
   mvn spring-boot:run
   ```
4. **Xác nhận trang chủ & đăng nhập sẵn sàng:** mở `http://localhost:8080/login` (tài khoản mẫu `admin`/`Admin@123`, `teacher`/`Teacher@123`, `student1`/`Student@123`, `locked_user`/`Locked@123`).
