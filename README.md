# EduQuiz AI — Hệ Thống Số Hóa Ngân Hàng Câu Hỏi & Thi Trực Tuyến Tích Hợp AI

Dự án đồ án tốt nghiệp công nghệ thông tin xây dựng nền tảng web quản lý ngân hàng câu hỏi, bóc tách tài liệu bài giảng PDF để sinh câu hỏi trắc nghiệm tự động bằng Google Gemini API (`gemini-2.5-flash`), tổ chức phòng thi trực tuyến có giám sát rời màn hình và khóa trợ lý AI khi đang thi, trợ lý AI theo vai trò và bảng điều khiển thống kê phổ điểm trực quan với Chart.js.

---

## 1. Công Nghệ Sử Dụng (Tech Stack)
* **Ngôn ngữ:** Java 21 LTS
* **Khung ứng dụng:** Spring Boot 3.3.5 (Spring MVC, Spring Data JPA, Spring Security 6)
* **Giao diện:** Thymeleaf (Server-Side Rendering) kết hợp Bootstrap 5.3, Bootstrap Icons & Vanilla JS (Fetch API)
* **Trực quan hóa dữ liệu:** Chart.js 4.4.4 (Phổ điểm 5 khoảng & Tỷ lệ đạt)
* **Cơ sở dữ liệu:** MySQL 8.0+ (InnoDB, UTF-8 MB4) & H2 (`MODE=MySQL` dùng cho chạy thử nhanh / kiểm thử)
* **Xử lý tài liệu:** Apache PDFBox 2.0.31
* **Trí tuệ nhân tạo:** Google Gemini API (mặc định model `gemini-2.5-flash`, dự phòng `gemini-2.5-flash-lite`), hỗ trợ Groq, OpenRouter và Ollama Local (`qwen2.5:3b` / `qwen2.5:7b`)
* **Công cụ build & quản lý:** Apache Maven 3.9+, Git

---

## 2. Cơ Sở Dữ Liệu (11 Bảng Hệ Thống)

Hệ thống tự động khởi tạo sạch sẽ đầy đủ **11 bảng** qua Hibernate (`spring.jpa.hibernate.ddl-auto=update`) trên cả H2 và MySQL 8.0 (`aiquiz_db`), đồng thời có sẵn kịch bản SQL migration (`V2`, `V3`, `V4` kèm rollback) trong `src/main/resources/db/migration/`:

1. `roles` — Danh mục vai trò (`ROLE_ADMIN`, `ROLE_TEACHER`, `ROLE_STUDENT`)
2. `users` — Tài khoản người dùng, mật khẩu BCrypt và trạng thái (`ACTIVE` / `LOCKED`)
3. `subjects` — Môn học do giảng viên phụ trách
4. `chapters` — Chương/chủ đề thuộc môn học
5. `questions` — Ngân hàng câu hỏi (`SINGLE_CHOICE`, `MULTIPLE_CHOICE`, `TRUE_FALSE`, độ khó, lời giải thích)
6. `question_options` — Các phương án trả lời (`A`–`F`, cờ `is_correct`)
7. `exams` — Đề thi (`DRAFT` / `PUBLISHED` / `CLOSED`, thời lượng, khung giờ, điểm đạt)
8. `exam_questions` — Danh sách câu hỏi & thang điểm trong đề thi
9. `exam_attempts` — Phiên thi trực tuyến của sinh viên (`IN_PROGRESS` / `SUBMITTED` / `TIMEOUT`)
10. `attempt_answers` — Đáp án sinh viên đã chọn kèm Snapshot Audit (`uk_attempt_question_option`)
11. `system_settings` — Cấu hình động của hệ thống (lưu Google Gemini API Key & Model)

---

## 3. Danh Sách Tài Khoản Mẫu Phục Vụ Demo (`DataSeeder` & `/login`)

Hệ thống tích hợp bộ khởi tạo dữ liệu mẫu tự động (`DataSeeder`) chạy an toàn, idempotent và **khớp 100%** với các nút điền nhanh tại trang `/login`:

| STT | Vai trò (Role) | Tên đăng nhập (Username) | Mật khẩu mặc định | Họ và tên | Chức năng chính |
| :---: | :--- | :--- | :--- | :--- | :--- |
| **1** | **Quản Trị Viên (ADMIN)** | `admin` | `Admin@123` | Quản Trị Viên Hệ Thống | Quản trị tài khoản, phân quyền, khóa/mở khóa, reset mật khẩu, cấu hình Gemini AI (`/admin/settings`). |
| **2** | **Giảng Viên (TEACHER)** | `teacher` | `Teacher@123` | ThS. Nguyễn Văn Giảng | Quản lý Môn học, Chương, Ngân hàng câu hỏi, Số hóa PDF AI, Đề thi, Thống kê phổ điểm & Xuất CSV. |
| **3** | **Giảng Viên (TEACHER)** | `teacher2` | `Teacher@123` | TS. Lê Thị Hoa | Giảng viên thứ hai (phục vụ kiểm thử phân quyền và chống IDOR giữa các giảng viên). |
| **4** | **Sinh Viên (STUDENT)** | `student1` | `Student@123` | Trần Văn Sinh Viên 1 | Tham gia phòng thi trực tuyến, auto-save, nộp bài, xem điểm, giải thích & lịch sử thi. |
| **5** | **Sinh Viên (STUDENT)** | `student2` | `Student@123` | Lê Thị Sinh Viên 2 | Sinh viên làm bài thi và tra cứu bảng điểm. |
| **6** | **Sinh Viên (STUDENT)** | `student3` | `Student@123` | Phạm Văn Hoàng | Sinh viên có lượt thi mẫu sẵn trên hệ thống. |
| **7** | **Sinh Viên (STUDENT)** | `student4` | `Student@123` | Đỗ Thị Mai | Sinh viên có lượt thi mẫu sẵn trên hệ thống. |
| **8** | **Sinh Viên (STUDENT)** | `student5` | `Student@123` | Vũ Quốc Bảo | Sinh viên có lượt thi mẫu sẵn trên hệ thống. |
| **9** | **Tài khoản Khóa (LOCKED)** | `locked_user` | `Locked@123` | Tài Khoản Thử Nghiệm Bị Khóa | Kiểm thử cơ chế bảo mật: Spring Security từ chối đăng nhập khi tài khoản bị khóa. |

---

## 4. Cấu Hình Google Gemini API (`GEMINI_API_KEY`)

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
*(Nếu chưa cấu hình API Key, toàn bộ các chức năng quản lý môn học, câu hỏi thủ công, đề thi, phòng thi trực tuyến và thống kê vẫn hoạt động bình thường 100%).*

---

## 5. Hướng Dẫn Cài Đặt & Chạy Ứng Dụng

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
2. Thiết lập biến môi trường profile và thông tin kết nối (nếu khác mặc định `root` / mật khẩu rỗng):
   ```powershell
   $env:SPRING_PROFILES_ACTIVE="mysql"
   $env:DB_USERNAME="root"
   $env:DB_PASSWORD="your_mysql_password"
   mvn spring-boot:run
   ```
   *(Ứng dụng tự động tạo đủ 11 bảng trong `aiquiz_db` và nạp dữ liệu mẫu từ `DataSeeder`.)*

Sau khi khởi động thành công, truy cập ứng dụng tại:
👉 **http://localhost:8080**

---

## 6. Dữ Liệu Demo Sẵn Sàng (Ready for Presentation)

Khi ứng dụng khởi chạy lần đầu, `DataSeeder` tự động chuẩn bị:
1. **2 Môn học CNTT chuẩn:** `CS201` (Cơ Sở Dữ Liệu — 3 chương) và `CS301` (Lập Trình Java Web — 4 chương).
2. **108 Câu hỏi trắc nghiệm thực tế:** Phân bổ 3 độ khó (`EASY`, `MEDIUM`, `HARD`), 3 hình thức (`SINGLE_CHOICE`, `MULTIPLE_CHOICE`, `TRUE_FALSE`), kèm `explanation` và cờ `isAiGenerated`.
3. **3 Đề thi tiêu biểu ở các trạng thái vòng đời (`DRAFT`, `PUBLISHED`, `CLOSED`):** Có sẵn 1 đề `PUBLISHED` đang mở để đăng nhập `student1` vào thi thử ngay.
4. **16 Lượt thi mẫu phong phú:** Điểm số rải đều 5 khoảng `[0-2)`, `[2-4)`, `[4-6)`, `[6-8)`, `[8-10]` để biểu đồ Chart.js hiển thị trực quan và xuất báo cáo CSV chuẩn UTF-8 BOM.

---

## 7. Cấu Trúc Mã Nguồn (`com.exam.aiquiz`)

```text
src/
├── main/
│   ├── java/com/exam/aiquiz/
│   │   ├── config/         # Spring Security 6, GeminiConfig, DataSeeder, CustomUserDetails
│   │   ├── controller/     # Admin, AdminSettings, Teacher, Student MVC & REST Controllers
│   │   ├── dto/            # Data Transfer Objects (Validation, Form, Response)
│   │   ├── entity/         # 11 JPA Entities ánh xạ CSDL MySQL
│   │   ├── enums/          # QuestionType, DifficultyLevel, ExamStatus, AttemptStatus...
│   │   ├── exception/      # ResourceNotFoundException, BusinessRuleException
│   │   ├── repository/     # Spring Data JPA Repositories
│   │   ├── service/        # Business Logic Services & Implementations (gồm AiConfigService)
│   │   ├── specification/  # JPA Criteria Specifications (Question, Exam, User)
│   │   └── AiQuizApplication.java
│   └── resources/
│       ├── db/migration/   # Kịch bản SQL Migration (V2, V3, V4) & Rollback
│       ├── static/         # CSS, JS, Assets
│       ├── templates/      # Giao diện Thymeleaf HTML (admin, teacher, student, fragments)
│       ├── application.properties
│       ├── application-h2.properties
│       └── application-mysql.properties
└── test/                   # Bộ kiểm thử JUnit 5, Mockito & Spring Security MockMvc (241+ tests)
```

---

&copy; 2026 EduQuiz AI &bull; Đồ án Tốt nghiệp Công nghệ Thông tin.
