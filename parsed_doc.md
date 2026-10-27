| TÀI LIỆU ĐẶC TẢ KỸ THUẬT & LỘ TRÌNH TRIỂN KHAI DỰ ÁN (MASTER PLAN) XÂY DỰNG HỆ THỐNG SỐ HÓA NGÂN HÀNG CÂU HỎIVÀ THI TRỰC TUYẾN TÍCH HỢP AI Tech Stack: Java Spring Boot • Spring Security • Thymeleaf • MySQL • Apache PDFBox • Gemini API |
| --- |


PHẦN 1. HỒ SƠ ĐỀ CƯƠNG ĐỀ TÀI CHUẨN HÓA

1.1. Tóm tắt nội dung đề tài

Đề tài tập trung xây dựng hệ thống phần mềm nền tảng web hỗ trợ số hóa, chuẩn hóa và quản lý ngân hàng câu hỏi trắc nghiệm, giúp giảng viên tự động hóa quy trình tạo đề thi và tổ chức các kỳ thi trực tuyến. Hệ thống cung cấp đầy đủ các phân hệ nghiệp vụ từ quản lý tài khoản, phân quyền người dùng theo vai trò (Role-Based Access Control), quản lý danh mục môn học - chương mục, phân loại câu hỏi theo cấp độ nhận thức, cấu hình ma trận đề thi, kiểm soát thời gian làm bài thực tế, chấm điểm tự động ngay khi nộp bài, đến lưu trữ lịch sử bài làm và thống kê phổ điểm.

Điểm nhấn công nghệ của đề tài là việc tích hợp Trí tuệ nhân tạo (Gemini API) kết hợp cùng thư viện xử lý văn bản Apache PDFBox nhằm hỗ trợ giảng viên bóc tách và sinh tự động câu hỏi trắc nghiệm từ tài liệu học tập định dạng PDF hoặc văn bản thô. Hệ thống áp dụng mô hình Human-in-the-loop (Con người kiểm duyệt trong quy trình): AI tự động đề xuất nội dung câu hỏi, 4 phương án lựa chọn, đáp án đúng, mức độ khó và lời giải thích chi tiết trên giao diện xem trước (Preview); giảng viên thực hiện rà soát, hiệu chỉnh trước khi lưu chính thức vào ngân hàng câu hỏi MySQL.

1.2. Hệ sinh thái Công nghệ thực hiện (Tech Stack)

| Hạng mục | Công nghệ sử dụng | Vai trò & Giải pháp kỹ thuật trong dự án |
| --- | --- | --- |
| Ngôn ngữ lập trình | Java (JDK 17 / 21 LTS) | Ngôn ngữ cốt lõi đảm bảo tính hướng đối tượng, an toàn kiểu dữ liệu và hiệu năng xử lý đa luồng. |
| Backend Framework | Spring Boot 3.x, Spring MVC, RESTful API | Xử lý logic nghiệp vụ, điều hướng Controller (SSR) kết hợp REST API cho Auto-save bài thi và gọi AI bất đồng bộ. |
| Frontend & UI | Thymeleaf, HTML5, CSS3, JS (Fetch API), Bootstrap 5 | Render giao diện động từ phía Server, kết hợp JavaScript xử lý bộ đếm ngược thời gian thi và thao tác DOM mượt mà. |
| Cơ sở dữ liệu | MySQL 8.0 | Lưu trữ dữ liệu có cấu trúc, đảm bảo tính toàn vẹn tham chiếu (Foreign Key) và giao dịch (ACID) khi nộp bài. |
| ORM & Data Access | Spring Data JPA, Hibernate | Ánh xạ bảng MySQL sang các lớp Entity Java, tối ưu truy vấn bằng JPQL và phân trang dữ liệu lớn. |
| Bảo mật hệ thống | Spring Security 6 | Mã hóa mật khẩu (BCrypt), quản lý phiên đăng nhập và phân quyền truy cập theo 3 vai trò: ADMIN, TEACHER, STUDENT. |
| Xử lý PDF & AI | Apache PDFBox + Google Gemini API | PDFBox trích xuất văn bản thô theo trang từ giáo trình PDF; Gemini API phân tích ngữ cảnh và trả về danh sách câu hỏi chuẩn JSON. |
| Công cụ phát triển | IntelliJ IDEA / Antigravity, Maven, Git, GitHub, Postman | Quản lý thư viện phụ thuộc (Maven), kiểm thử API (Postman), quản lý mã nguồn (Git) và tăng tốc lập trình với AI IDE. |


1.3. Phân rã Chức năng theo Tác nhân (Actors)

| Tác nhân | Nhóm chức năng chính | Chi tiết nghiệp vụ xử lý |
| --- | --- | --- |
| Quản trị viên (Admin) | Quản trị người dùng & Hệ thống | • Quản lý danh sách tài khoản (Thêm mới, khóa/mở khóa, cấp lại mật khẩu).• Phân quyền người dùng (ADMIN, TEACHER, STUDENT).• Quản lý danh mục Khoa/Bộ môn và giám sát nhật ký hoạt động hệ thống. |
| Giảng viên (Teacher) | Quản lý Ngân hàng câu hỏi, AI Số hóa & Đề thi | • Quản lý Môn học và Chương/Chủ đề thuộc phạm vi phụ trách.• Thêm/sửa/xóa câu hỏi thủ công hoặc tải file PDF để AI tự động sinh câu hỏi kèm lời giải.• Kiểm duyệt, chỉnh sửa câu hỏi do AI đề xuất trước khi lưu vào Database.• Thiết lập đề thi (thời gian, số câu, trộn câu hỏi/đáp án, mật khẩu ca thi) và xuất báo cáo điểm. |
| Sinh viên (Student) | Làm bài thi trực tuyến & Tra cứu | • Tham gia ca thi theo mã đề/lớp học phần trong khung giờ quy định.• Làm bài thi với đồng hồ đếm ngược, tự động lưu đáp án tạm thời (Auto-save).• Nộp bài, xem điểm số tức thì và xem lại lịch sử bài làm (khi giảng viên cho phép). |
| Hệ thống & AI Engine | Tự động hóa & Xử lý ngầm | • Bóc tách văn bản PDF, gửi Prompt cấu trúc JSON sang Gemini API và parse dữ liệu.• Tự động thu bài khi hết giờ, chấm điểm trắc nghiệm chính xác và thống kê phổ điểm. |


PHẦN 2. KIẾN TRÚC HỆ THỐNG & CẤU TRÚC MÃ NGUỒN SPRING BOOT

2.1. Luồng xử lý Số hóa Câu hỏi bằng Apache PDFBox và Gemini API

Để đảm bảo hệ thống không gặp lỗi định dạng khi giao tiếp với mô hình ngôn ngữ lớn (LLM), luồng số hóa câu hỏi được thiết kế qua 5 bước khép kín:

Bước 1 - Upload & Chọn phạm vi trang: Giảng viên tải tệp giáo trình PDF lên hệ thống, nhập số trang bắt đầu - kết thúc (ví dụ: trang 5 đến trang 12), chọn mức độ khó (Nhận biết, Thông hiểu, Vận dụng) và số lượng câu hỏi cần tạo.

Bước 2 - Trích xuất văn bản (Apache PDFBox): Class PdfExtractorService sử dụng PDDocument và PDFTextStripper để đọc nội dung văn bản đúng khoảng trang đã chọn, sau đó làm sạch khoảng trắng thừa và ký tự điều khiển.

Bước 3 - Kỹ thuật Prompting ép kiểu JSON (Gemini API): Class GeminiAiService đóng gói văn bản trích xuất vào Prompt hệ thống, yêu cầu Gemini trả về kết quả tuân thủ nghiêm ngặt JSON Schema (chứa mảng các đối tượng gồm: content, optionA, optionB, optionC, optionD, correctOption, explanation, difficultyLevel).

Bước 4 - Ánh xạ DTO & Hiển thị Preview: Jackson ObjectMapper chuyển đổi chuỗi JSON từ Gemini thành List<AiQuestionPreviewDTO> và trả về giao diện Thymeleaf để giảng viên kiểm tra, chỉnh sửa trực tiếp trên form.

Bước 5 - Lưu trữ bền vững (Persistence): Sau khi giảng viên xác nhận duyệt, dữ liệu mới được chuyển thành các Entity Question và QuestionOption để lưu vào MySQL trong một Transaction.

2.2. Cấu trúc Package chuẩn trong Spring Boot (Khi dựng trên Antigravity / IntelliJ)

| Cấu trúc thư mục chuẩn MVC + Service Layer (com.exam.aiquiz) ├── config/          # Cấu hình Spring Security (SecurityConfig), Gemini RestClient, WebMvcConfig ├── controller/      # Chia theo phân quyền: AdminController, TeacherController, StudentExamController │   └── api/         # REST Controllers: AiGenerationRestController, ExamAutoSaveRestController ├── dto/             # Các lớp truyền tải dữ liệu: AiQuestionRequest, AiQuestionPreviewDTO, ExamSubmitDTO ├── entity/          # Các lớp JPA Entity ánh xạ bảng MySQL: User, Role, Subject, Chapter, Question, Option, Exam, ExamAttempt... ├── enums/           # Định nghĩa hằng số: DifficultyLevel (EASY, MEDIUM, HARD), AttemptStatus (IN_PROGRESS, SUBMITTED) ├── repository/      # Các interface kế thừa JpaRepository phục vụ truy vấn CSDL ├── service/         # Giao diện và lớp thực thi nghiệp vụ: PdfExtractorService, GeminiAiService, ExamGradingService └── resources/       # Chứa application.properties, static/ (css, js) và templates/ (các file giao diện Thymeleaf .html) |
| --- |


PHẦN 3. THIẾT KẾ CƠ SỞ DỮ LIỆU (MYSQL) CHUẨN HÓA

Cơ sở dữ liệu của hệ thống bao gồm 9 bảng cốt lõi, được thiết kế đạt chuẩn 3NF nhằm đảm bảo tính toàn vẹn dữ liệu, tránh dư thừa và đặc biệt bảo vệ lịch sử bài thi của sinh viên khi giảng viên cập nhật nội dung câu hỏi.

| STT | Tên bảng (Table) | Khóa chính / Khóa ngoại | Các trường dữ liệu chính & Mô tả vai trò |
| --- | --- | --- | --- |
| 1 | roles | PK: id | name (ROLE_ADMIN, ROLE_TEACHER, ROLE_STUDENT). Lưu danh mục quyền hạn trong hệ thống. |
| 2 | users | PK: idFK: role_id | username, password_hash, full_name, email, status (ACTIVE/LOCKED), created_at. Lưu thông tin tài khoản người dùng. |
| 3 | subjects | PK: idFK: teacher_id | subject_code, subject_name, description, credit_hours. Quản lý danh mục các môn học. |
| 4 | chapters | PK: idFK: subject_id | chapter_number, chapter_title, description. Phân chia môn học thành các chương/chủ đề để phân loại câu hỏi. |
| 5 | questions | PK: idFK: chapter_id, created_by | content (TEXT), difficulty_level (EASY/MEDIUM/HARD), explanation (TEXT), is_ai_generated (BOOLEAN), is_active (BOOLEAN). Bảng trung tâm lưu câu hỏi. |
| 6 | question_options | PK: idFK: question_id | option_label (A/B/C/D), option_content (TEXT), is_correct (BOOLEAN). Lưu các phương án trả lời của từng câu hỏi. |
| 7 | exams | PK: idFK: subject_id, created_by | title, duration_minutes, start_time, end_time, total_questions, shuffle_questions (BOOLEAN), pass_score, status. |
| 8 | exam_questions | PK: idFK: exam_id, question_id | question_order, points. Bảng trung gian ánh xạ danh sách câu hỏi được đưa vào đề thi và thang điểm từng câu. |
| 9 | exam_attempts | PK: idFK: exam_id, student_id | started_at, submitted_at, total_score, correct_count, status (IN_PROGRESS, SUBMITTED, TIMEOUT). Lưu phiên thi của sinh viên. |
| 10 | attempt_answers | PK: idFK: attempt_id, question_id, selected_option_id | is_correct (BOOLEAN), answered_at. Lưu vết chi tiết từng đáp án sinh viên đã chọn phục vụ Auto-save và phúc khảo. |


PHẦN 4. LỘ TRÌNH TRIỂN KHAI TỪNG NƯỚC ĐI (8 GIAI ĐOẠN THỰC CHIẾN)

Đây là kịch bản hành động chi tiết từng bước (Step-by-step Action Plan) được tối ưu để bạn triển khai trên môi trường phát triển Antigravity hoặc IntelliJ IDEA. Hãy hoàn thành dứt điểm từng bước theo đúng thứ tự dưới đây để tránh xung đột mã nguồn.

Nước đi 1: Khởi tạo Khung dự án (Project Skeleton) & Kết nối MySQL

Mục tiêu: Dựng thành công project Spring Boot chạy được ở cổng 8080 và tự động sinh bảng trong MySQL.

Các thư viện Maven (pom.xml) cần khai báo ngay: spring-boot-starter-web, spring-boot-starter-thymeleaf, spring-boot-starter-data-jpa, spring-boot-starter-security, mysql-connector-j, lombok, apache pdfbox (version 2.0.30 hoặc 3.0.x), jackson-databind.

Cấu hình application.properties: Thiết lập kết nối MySQL (spring.datasource.url, username, password), bật chế độ tự động cập nhật bảng (spring.jpa.hibernate.ddl-auto=update), cấu hình giới hạn dung lượng upload file PDF tối đa 20MB (spring.servlet.multipart.max-file-size=20MB) và khai báo biến môi trường gemini.api.key.

Sản phẩm nghiệm thu Bước 1: Chạy ứng dụng không báo lỗi, kiểm tra trong MySQL Workbench thấy đầy đủ 10 bảng dữ liệu được Hibernate tự động khởi tạo.

Nước đi 2: Xây dựng Phân hệ Xác thực, Phân quyền (Spring Security) & Quản trị

Mục tiêu: Hoàn thiện đăng nhập, đăng xuất và chia luồng giao diện riêng biệt cho Admin, Giảng viên, Sinh viên.

Việc cần làm: Viết CustomUserDetailsService nạp thông tin từ bảng users; cấu hình SecurityFilterChain chặn đường dẫn (/admin/** chỉ cho ROLE_ADMIN, /teacher/** cho ROLE_TEACHER, /student/** cho ROLE_STUDENT). Tạo sẵn một class DataSeeder (implements CommandLineRunner) để tự động tạo 1 tài khoản Admin, 1 Giảng viên và 2 Sinh viên mẫu ngay lần chạy đầu tiên.

Sản phẩm nghiệm thu Bước 2: Đăng nhập đúng vai trò nào hệ thống tự động chuyển hướng (Redirect) về trang Dashboard của vai trò đó.

Nước đi 3: Xây dựng Phân hệ Quản lý Môn học, Chương và Ngân hàng Câu hỏi Thủ công

Mục tiêu: Giảng viên quản lý được cây thư mục Môn học -> Chương và thực hiện CRUD câu hỏi truyền thống.

Việc cần làm: Xây dựng giao diện quản lý Môn học và Chương. Tiếp theo, thiết kế Form thêm câu hỏi trắc nghiệm (nhập nội dung câu hỏi, 4 đáp án A/B/C/D, tích chọn đáp án đúng, chọn độ khó và nhập giải thích). Hỗ trợ bộ lọc tìm kiếm câu hỏi theo chương và mức độ khó.

Sản phẩm nghiệm thu Bước 3: Giảng viên tạo, sửa, xóa được câu hỏi và xem danh sách câu hỏi phân trang rõ ràng trên giao diện Bootstrap 5.

Nước đi 4: Tích hợp Apache PDFBox & Gemini API (Trái tim của Đề tài)

Mục tiêu: Chuyển đổi file giáo trình PDF thành danh sách câu hỏi trắc nghiệm thông qua AI kèm màn hình kiểm duyệt.

Kỹ thuật xử lý PDFBox: Sử dụng PDDocument.load(file.getInputStream()) và PDFTextStripper. Thiết lập setStartPage(start) và setEndPage(end) để chỉ trích xuất đúng phần nội dung giảng viên yêu cầu, tránh làm tràn ngữ cảnh (Token Limit) của AI.

Kỹ thuật gọi Gemini API: Sử dụng RestClient hoặc RestTemplate của Spring gửi POST request tới endpoint của Gemini (model gemini-2.5-flash). Thiết lập generationConfig với responseMimeType = 'application/json' để ép Gemini trả về mảng JSON thuần túy, không lẫn ký tự Markdown.

Giao diện Kiểm duyệt (Review & Approve UI): Hiển thị danh sách câu hỏi AI vừa sinh ra dưới dạng các thẻ (Card) cho phép chỉnh sửa trực tiếp từng ô input. Giảng viên có thể bỏ tích những câu chưa ưng ý và bấm 'Lưu các câu đã chọn vào Ngân hàng'.

Sản phẩm nghiệm thu Bước 4: Upload 1 file PDF bài giảng bất kỳ -> Sau 5-8 giây màn hình hiện ra 10 câu hỏi trắc nghiệm sát nội dung bài -> Sửa thử 1 câu -> Bấm Lưu thành công vào MySQL.

Nước đi 5: Xây dựng Phân hệ Tạo Đề thi & Cấu hình Ma trận Đề

Mục tiêu: Giảng viên đóng gói câu hỏi từ Ngân hàng thành một Đề thi hoàn chỉnh.

Việc cần làm: Hỗ trợ 2 chế độ tạo đề: (1) Chọn thủ công từng câu hỏi từ ngân hàng đưa vào đề; (2) Bốc ngẫu nhiên tự động theo ma trận (ví dụ: yêu cầu hệ thống bốc ngẫu nhiên 10 câu Dễ + 6 câu Trung bình + 4 câu Khó thuộc Chương 1 & Chương 2). Thiết lập thời gian làm bài (phút), thời gian mở/đóng đề và tùy chọn đảo câu hỏi.

Sản phẩm nghiệm thu Bước 5: Tạo được đề thi trong chưa đầy 1 phút, xem trước được cấu trúc đề thi.

Nước đi 6: Xây dựng Phòng thi Trực tuyến, Đồng hồ Đếm ngược & Auto-Save

Mục tiêu: Sinh viên làm bài thi mượt mà, không mất bài khi rớt mạng hoặc vô tình tải lại trang.

Cơ chế bảo mật đề thi: Khi truyền dữ liệu đề thi xuống giao diện làm bài của sinh viên, tuyệt đối chỉ truyền nội dung câu hỏi và nội dung đáp án A, B, C, D; KHÔNG truyền trường isCorrect hoặc explanation xuống mã nguồn HTML/JS.

Cơ chế tính giờ & Auto-save: Khi sinh viên bấm 'Bắt đầu làm bài', hệ thống tạo bản ghi exam_attempts với thời điểm started_at. Thời gian còn lại được tính bằng (started_at + duration) - current_server_time. Mỗi khi sinh viên click chọn một đáp án, JavaScript gọi Fetch API ngầm (AJAX POST) về Server để cập nhật ngay vào bảng attempt_answers.

Sản phẩm nghiệm thu Bước 6: Sinh viên đang làm bài ở câu 10, thử nhấn F5 tải lại trang hoặc tắt trình duyệt mở lại: đồng hồ vẫn chạy đúng giờ thực tế và 10 câu đã chọn vẫn được giữ nguyên.

Nước đi 7: Chấm điểm Tự động, Xem Kết quả & Thống kê Báo cáo

Mục tiêu: Chấm điểm tức thì ngay khi nộp bài và cung cấp biểu đồ thống kê cho giảng viên.

Việc cần làm: Viết ExamGradingService đối chiếu bảng attempt_answers với bảng question_options (nơi is_correct = true), tính tổng điểm theo thang điểm 10, cập nhật trạng thái SUBMITTED. Xây dựng trang kết quả cho sinh viên (hiển thị điểm số, số câu đúng/sai, lời giải thích của từng câu) và trang Dashboard thống kê cho giảng viên (biểu đồ phân bố điểm, điểm trung bình, tỷ lệ đạt).

Sản phẩm nghiệm thu Bước 7: Nộp bài xong hiển thị điểm ngay lập tức (< 1 giây); giảng viên xem được bảng điểm tổng hợp và xuất file báo cáo.

Nước đi 8: Kiểm thử Toàn diện, Chuẩn bị Dữ liệu Demo & Viết Báo cáo

Mục tiêu: Hoàn thiện sản phẩm không lỗi vặt và sẵn sàng kịch bản bảo vệ trước hội đồng.

Việc cần làm: Kiểm thử các tình huống biên (file PDF rỗng, file PDF quá lớn, mất kết nối API, hết giờ làm bài tự động thu bài). Nhập sẵn bộ dữ liệu mẫu đẹp mắt (ít nhất 2 môn học, 100 câu hỏi, 3 đề thi và 15 lượt làm bài của sinh viên) để biểu đồ thống kê hiển thị trực quan khi demo.

PHẦN 5. MẪU PROMPT CHUẨN ĐỂ TÍCH HỢP GEMINI API & LÀM VIỆC VỚI ANTIGRAVITY

5.1. Mẫu System Prompt nhúng trong code Java (GeminiAiService.java)

Khi lập trình class GeminiAiService, bạn hãy sử dụng mẫu Prompt dưới đây để đảm bảo Gemini API luôn đóng vai chuyên gia khảo thí và trả về đúng cấu trúc JSON mà code Java của bạn có thể parse tự động:

| System Prompt mẫu gửi tới Gemini API Bạn là một chuyên gia khảo thí và biên soạn đề thi đại học. Dựa hoàn toàn vào nội dung văn bản tài liệu học tập được cung cấp dưới đây, hãy biên soạn {numQuestions} câu hỏi trắc nghiệm khách quan ở mức độ nhận thức '{difficulty}'. Yêu cầu bắt buộc: 1. Mỗi câu hỏi có đúng 4 phương án lựa chọn (A, B, C, D) và chỉ có duy nhất 1 đáp án đúng. 2. Các phương án nhiễu phải có tính hợp lý, không quá lộ liễu. 3. Cung cấp lời giải thích (explanation) ngắn gọn, trích dẫn ý trong tài liệu giải thích vì sao đáp án đó đúng. 4. Trả về KẾT QUẢ DUY NHẤT dưới định dạng mảng JSON theo đúng cấu trúc sau, không kèm theo bất kỳ lời dẫn hay ký tự markdown nào: [{"content": "Nội dung câu hỏi?", "optionA": "...", "optionB": "...", "optionC": "...", "optionD": "...", "correctOption": "A", "difficultyLevel": "MEDIUM", "explanation": "Giải thích chi tiết..."}] |
| --- |


5.2. Cách giao việc hiệu quả cho AI Agent trên Antigravity

Khi sử dụng Antigravity để hỗ trợ viết code, bạn không nên yêu cầu AI 'hãy code cả dự án cho tôi' trong một câu lệnh vì AI sẽ sinh mã nguồn thiếu đồng bộ. Thay vào đó, hãy chia nhỏ từng câu lệnh tương ứng với 8 Nước đi ở Phần 4:

Lệnh 1 (Khởi tạo Entity): "Dựa trên danh sách 10 bảng CSDL đã thiết kế (roles, users, subjects, chapters, questions, question_options, exams, exam_questions, exam_attempts, attempt_answers), hãy tạo đầy đủ các class JPA Entity trong package com.exam.aiquiz.entity sử dụng Lombok và cấu hình chuẩn mối quan hệ @OneToMany, @ManyToOne."

Lệnh 2 (Xử lý PDF & AI): "Hãy viết class PdfExtractorService dùng Apache PDFBox để đọc text từ trang startPage đến endPage của MultipartFile. Sau đó viết GeminiAiService gọi Gemini REST API với JSON Schema để trả về List<AiQuestionPreviewDTO>."

Lệnh 3 (Giao diện Preview): "Hãy tạo trang Thymeleaf teacher/ai-question-generator.html với Bootstrap 5 cho phép upload file PDF, hiển thị спиdanh sách câu hỏi AI sinh ra trong một form có thể chỉnh sửa được từng câu và nút Lưu vào ngân hàng câu hỏi."

PHẦN 6. CẤU TRÚC QUYỂN BÁO CÁO ĐỒ ÁN (DÀNH CHO NỘP TRƯỜNG)

| Chương | Tên chương | Nội dung trọng tâm cần trình bày trong báo cáo |
| --- | --- | --- |
| Mở đầu | Tổng quan đề tài | Lý do chọn đề tài, mục tiêu nghiên cứu, đối tượng và phạm vi nghiên cứu, phương pháp thực hiện và bố cục đồ án. |
| Chương 1 | Cơ sở lý thuyết & Công nghệ | • Lý thuyết khảo thí hiện đại và thang đo nhận thức Bloom.• Kiến trúc Spring Boot, Spring MVC, Spring Data JPA, Spring Security.• Cơ chế trích xuất văn bản của Apache PDFBox và mô hình ngôn ngữ lớn Gemini API. |
| Chương 2 | Phân tích & Thiết kế hệ thống | • Khảo sát hiện trạng và xác định yêu cầu chức năng / phi chức năng.• Biểu đồ Use Case tổng quát và phân rã Use Case theo 3 tác nhân.• Biểu đồ hoạt động (Activity Diagram) và Biểu đồ tuần tự (Sequence Diagram) cho luồng AI sinh câu hỏi & luồng Thi trực tuyến.• Thiết kế Cơ sở dữ liệu (Sơ đồ thực thể liên kết ERD và đặc tả 10 bảng vật lý). |
| Chương 3 | Triển khai & Kết quả đạt được | • Cài đặt môi trường và tổ chức mã nguồn dự án.• Trình bày kết quả các màn hình chính: Trang sinh câu hỏi bằng AI từ PDF, Trang quản lý ngân hàng câu hỏi, Trang phòng thi trực tuyến của sinh viên, Trang kết quả và thống kê.• Kiểm thử phần mềm (Test Cases cho các chức năng cốt lõi). |
| Kết luận | Đánh giá & Hướng phát triển | • Tổng kết các kết quả đã hoàn thành so với đề cương.• Hướng mở rộng: hỗ trợ công thức Toán/Lý/Hóa phức tạp (MathJax), nhận diện ảnh trong PDF (OCR), ứng dụng di động. |

