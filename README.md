# EduQuiz AI — Hệ Thống Số Hóa Ngân Hàng Câu Hỏi & Thi Trực Tuyến Tích Hợp AI

Dự án đồ án tốt nghiệp công nghệ thông tin xây dựng nền tảng web quản lý ngân hàng câu hỏi, bóc tách tài liệu bài giảng PDF để sinh câu hỏi trắc nghiệm tự động bằng Google Gemini API và tổ chức phòng thi trực tuyến có bảo mật và chống mất bài.

---

## 1. Công Nghệ Sử Dụng (Tech Stack)
* **Ngôn ngữ:** Java (JDK 21 LTS / 22)
* **Khung ứng dụng:** Spring Boot 3.3.5 (Spring MVC, Spring Data JPA, Spring Security 6)
* **Giao diện:** Thymeleaf (Server-Side Rendering) kết hợp Bootstrap 5.3 & JavaScript (Fetch API)
* **Cơ sở dữ liệu:** MySQL 8.0+ (InnoDB, UTF-8 MB4)
* **Xử lý tài liệu:** Apache PDFBox 2.0.31
* **Trí tuệ nhân tạo:** Google Gemini API (model `gemini-2.5-flash`)
* **Công cụ build & quản lý:** Apache Maven 3.9+, Git

---

## 2. Yêu Cầu Môi Trường
* **JDK:** Java 21 hoặc 22 (đã cấu hình `JAVA_HOME`).
* **Maven:** Apache Maven 3.9+ (đã có trong PATH).
* **MySQL:** MySQL Server đang chạy tại cổng `3306` (có thể dùng Laragon hoặc MySQL Community Server).
  * Database name: `aiquiz_db`
  * Username mặc định: `root`
  * Password mặc định: *(để trống)*

---

## 3. Hướng Dẫn Cài Đặt & Chạy Ứng Dụng

### Bước 1: Khởi động MySQL Database
Mở Laragon và nhấn **"Start All"** (hoặc mở MySQL Service). Đảm bảo cổng `3306` đang lắng nghe.

### Bước 2: Tạo Cơ Sở Dữ Liệu (nếu chưa có)
```sql
CREATE DATABASE IF NOT EXISTS aiquiz_db CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;
```

### Bước 3: Biên dịch và chạy kiểm thử
Mở terminal tại thư mục gốc của dự án (`D:\EduQuiz AI`):
```bash
mvn clean test
```

### Bước 4: Chạy ứng dụng Spring Boot
```bash
mvn spring-boot:run
```
Ứng dụng sẽ khởi động tại địa chỉ:
👉 **http://localhost:8080**

---

## 4. Cấu Trúc Thư Mục Chuẩn (com.exam.aiquiz)
```text
src/
├── main/
│   ├── java/com/exam/aiquiz/
│   │   ├── config/         # Cấu hình Spring Security, Web, Gemini RestClient
│   │   ├── controller/     # Điều hướng giao diện Thymeleaf
│   │   │   └── api/        # REST APIs (Auto-save, AI Preview)
│   │   ├── dto/            # Data Transfer Objects
│   │   ├── entity/         # 10 JPA Entities ánh xạ CSDL MySQL
│   │   ├── enums/          # DifficultyLevel, RoleName, AttemptStatus...
│   │   ├── repository/     # Spring Data JPA Repositories
│   │   ├── service/        # Business Services (PDFBox, Gemini, Grading)
│   │   └── AiQuizApplication.java
│   └── resources/
│       ├── static/         # CSS, JS, Images
│       ├── templates/      # Giao diện Thymeleaf HTML
│       └── application.properties
└── test/                   # Kiểm thử tự động JUnit 5 & MockMvc
```
