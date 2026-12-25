# Hướng Dẫn Chụp Ảnh Màn Hình Minh Họa Slide — EduQuiz AI

> Khởi động ứng dụng bằng `mvn spring-boot:run` tại `http://localhost:8080`, chụp 6 ảnh màn hình dưới đây (khuyến nghị độ phân giải `1440x900`, zoom trình duyệt `100%`) để chèn vào slide bảo vệ.

---

| STT | Slide đích | Màn hình & URL | Tài khoản đăng nhập | Điểm kỹ thuật cần khoanh đỏ trên ảnh |
| :-: | :---: | :--- | :--- | :--- |
| **1** | **Slide 1 / 2** | Trang chủ & Cổng đăng nhập (`/`, `/login`) | Không cần (hoặc thử `locked_user` / `Locked@123`) | 1) Giao diện học thuật **Swiss Editorial** (`#F5F2EB`, `#B93822`)<br>2) Nút điền nhanh 3 Role + thông báo từ chối khi thử đăng nhập `locked_user` |
| **2** | **Slide 6** | Cài đặt AI đa Provider (`/admin/settings`) | `admin` / `Admin@123` | 1) API Key hiển thị dạng **mask** (`AIzaSy••••••••`) — lưu DB bằng `AES-GCM` (`enc:v1:...`)<br>2) Preset đa provider (`Gemini`, `Groq`, `OpenRouter`, `Ollama Local`) + model mặc định `gemini-2.5-flash` và kết quả **Kiểm tra kết nối** |
| **3** | **Slide 4** | Số hóa câu hỏi từ PDF bằng AI (`/teacher/ai-generator`) | `teacher` / `Teacher@123` | 1) Giới hạn cấu hình **tối đa 40 trang** (`pdf.extract.max-pages`) & ghi chú giới hạn OCR<br>2) Màn hình **xem trước & sửa trực tiếp** câu hỏi (Human-in-the-loop) trước khi bấm **Lưu vào ngân hàng** |
| **4** | **Slide 6** | Chi tiết Đề thi & Ma trận (`/teacher/exams/{id}`) | `teacher` / `Teacher@123` | 1) Danh sách câu hỏi trong đề chia điểm `BigDecimal` tổng chuẩn **`10.00`**<br>2) Khung tạo đề theo **Ma trận Chương / Độ khó** (`EASY`, `MEDIUM`, `HARD`) |
| **5** | **Slide 5** | Phòng thi Trực tuyến (`/student/attempts/{id}/take`) | `student1` / `Student@123` | 1) **Không có `#aiFloatingWidget`** trong phòng thi<br>2) Badge **Đã lưu** (Auto-save) + badge cảnh báo **Rời màn hình: 1** (bắt `visibilitychange`/`blur`)<br>3) Kèm ảnh phụ tab thứ 2 gọi Trợ lý AI bị chặn **HTTP `403`** |
| **6** | **Slide 7 / 8** | Thống kê Phổ điểm & Xuất CSV (`/teacher/exams/{id}/results`) | `teacher` / `Teacher@123` | 1) Biểu đồ Chart.js phổ điểm 5 khoảng + tỷ lệ đạt<br>2) Bảng tỷ lệ câu làm sai (tính bằng batch query chống N+1) & cột **Số lần rời màn hình**<br>3) Nút **Xuất CSV** (UTF-8 BOM + chống Formula Injection) |

---

## Lưu ý nhanh khi chụp ảnh số 5 (Chống gian lận)
1. Đăng nhập `student1` trên **Cửa sổ 1**, bắt đầu làm bài thi đang mở (`PUBLISHED`) để vào `/student/attempts/{id}/take`.
2. Chuyển sang **Tab khác** trong trình duyệt rồi quay lại -> badge đỏ **Rời màn hình: 1** hiện ngay cạnh đồng hồ đếm ngược.
3. Mở **Tab 2** tới `/student/dashboard`, mở widget Trợ lý AI và gửi thử `"Giải hộ câu 1"` -> hệ thống hiển thị thông báo chặn từ backend (**HTTP `403 Forbidden`**). Chụp lại cả 2 trạng thái để ghép thành 1 cặp minh họa trực quan trên Slide 5.
