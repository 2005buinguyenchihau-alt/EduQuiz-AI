# -*- coding: utf-8 -*-
"""Chapters IV-VI and References for EduQuiz AI Report."""

import os
from docx.shared import Pt
from docx.enum.text import WD_ALIGN_PARAGRAPH
import ooxml_helpers as ox

ASSETS_DIR = r"D:\EduQuiz AI\docs\report\assets"


def build_chapter_4(builder):
    doc = builder.doc
    builder.add_h1("CHƯƠNG IV: THIẾT KẾ GIAO DIỆN VÀ LUỒNG MÀN HÌNH", "_Toc_Ch_IV", page_break_before=True)

    builder.add_h2("4.1 Bản đồ điều hướng và danh mục màn hình", "_Toc_Sec_4_1")
    ox.add_body_para(
        doc,
        "Giao diện hệ thống EduQuiz AI được thiết kế đồng nhất theo phong cách học thuật **Swiss Editorial** "
        "(nền giấy sáng `#F5F2EB`, mực tối `#1A1918`, nhấn đỏ `#B93822`, tương phản đạt chuẩn WCAG AA), chia sẻ "
        "khung bố cục `fragments/layout.html` cho 3 cổng vai trò và tách riêng giao diện phòng thi `student/exams/take.html` "
        "để loại bỏ các thành phần gây xao nhãng hay trợ giúp AI.",
        indent_first=0.8,
    )
    builder.add_figure(
        img_path=os.path.join(ASSETS_DIR, "fig_4_1_sitemap.png"),
        caption="Hình 4.1: Bản đồ điều hướng màn hình tổng thể (Sitemap) của 3 cổng Admin, Giảng viên và Sinh viên",
        bm_name="_Lof_Hinh_4_1",
        max_width_cm=15.4,
        max_height_cm=9.5,
    )

    builder.add_table(
        caption="Bảng 4.1: Danh mục các màn hình chính theo vai trò, đường dẫn URL và template Thymeleaf",
        bm_name="_Lot_Bang_4_1",
        headers=["Vai trò", "URL Route", "Template Thymeleaf", "Chức năng nghiệp vụ chính"],
        rows=[
            ["Chung", "`/`, `/login`, `/access-denied`", "`index.html`, `login.html`, `access-denied.html`", "Trang giới thiệu, đăng nhập chọn nhanh tài khoản demo & báo từ chối quyền."],
            ["Admin", "`/admin/dashboard`", "`admin/dashboard.html`", "Thống kê KPI tổng quan hệ thống (tài khoản, môn học, câu hỏi, kỳ thi)."],
            ["Admin", "`/admin/users/**`", "`admin/users/list.html`, `form.html`", "Quản lý user, lọc vai trò/trạng thái, khóa/mở khóa, reset mật khẩu, import CSV."],
            ["Admin", "`/admin/exams`", "`admin/exams/list.html`", "Giám sát toàn bộ kỳ thi đang mở và đóng đề khẩn cấp khi cần."],
            ["Admin", "`/admin/settings`", "`admin/settings.html`", "Cấu hình nóng Gemini / Groq / OpenRouter / Ollama, lấy model và test kết nối."],
            ["Giảng viên", "`/teacher/dashboard`", "`teacher/dashboard.html`", "Tổng quan môn học phụ trách, quỹ câu hỏi và các đề thi gần đây."],
            ["Giảng viên", "`/teacher/subjects`, `/chapters`", "`teacher/subject/*`, `chapter/list.html`", "Quản lý cây Môn học – Chương mục và kiểm tra ràng buộc chuyển môn."],
            ["Giảng viên", "`/teacher/questions` (`MINE`/`SHARED`)", "`teacher/question/list.html`, `form.html`, `detail.html`", "Tìm kiếm đa tiêu chí, chia sẻ kho dùng chung (`V8`), nhân bản về kho riêng và khóa sửa."],
            ["Giảng viên", "`/teacher/ai-generator`", "`teacher/ai-generator.html`", "Tải PDF (tối đa 40 trang), sinh câu hỏi AI và chỉnh sửa duyệt Human-in-the-loop."],
            ["Giảng viên", "`/teacher/exams/{id}`", "`teacher/exams/list.html`, `form.html`, `detail.html`", "Tạo đề theo Ma trận, sinh 1–10 mã đề (`101..110`), phát hành/đóng đề thi."],
            ["Giảng viên", "`/teacher/exams/{id}/monitor`", "`teacher/exams/monitor.html`", "Giám sát phòng thi trực tiếp (5s), tiến độ, modal log & thu bài cưỡng bức."],
            ["Giảng viên", "`/teacher/exams/{id}/results`, `/attempts/{aid}`", "`teacher/exams/results.html`, `attempt-detail.html`", "4 biểu đồ Chart.js, lọc thí sinh vi phạm, xem nhật ký rời màn hình & xuất CSV."],
            ["Sinh viên", "`/student/dashboard`, `/exams`, `/history`", "`student/dashboard.html`, `exams/list.html`, `history.html`", "Danh sách kỳ thi đang mở, lịch sử thi và trạng thái hoàn thành."],
            ["Sinh viên", "`/student/attempts/{id}/take`", "`student/exams/take.html`", "Phòng thi độc lập: đồng hồ Server, mã đề, Auto-save, log vi phạm, ẩn AI widget."],
            ["Sinh viên", "`/student/attempts/{id}/result`", "`student/exams/result.html`", "Điểm số, đáp án đúng, giải thích từng câu và tạo câu luyện điểm yếu AI."],
            ["Sinh viên", "`/student/mistakes`, `/analytics`", "`student/mistakes.html`, `analytics.html`", "Sổ tay câu sai (Flashcard / Self-drill) và Bản đồ năng lực Chương/Độ khó."],
            ["Sinh viên", "`/student/practice/**`", "`student/practice/index.html`, `take.html`, `result.html`", "Tự tạo đề luyện tập (`V9`), làm bài, nộp điểm và xem giải thích tức thì."],
        ],
        col_widths_dxa=[1100, 2400, 2450, 3121],
        font_size_pt=9.8,
        center_cols={0},
    )

    builder.add_h2("4.2 Minh họa giao diện thực tế hệ thống EduQuiz AI", "_Toc_Sec_4_2")
    ox.add_body_para(
        doc,
        "Toàn bộ 20 ảnh chụp giao diện dưới đây được trích xuất trực tiếp từ phiên bản ứng dụng EduQuiz AI đang vận hành "
        "tại địa chỉ `http://localhost:8080` ở độ phân giải chuẩn máy tính bàn `1440×900` bằng trình duyệt Chromium tự động, "
        "minh chứng cho sự đồng bộ giữa thiết kế nghiệp vụ và trải nghiệm người dùng thực tế.",
        indent_first=0.8,
    )

    screenshots = [
        (
            "ui_01_login.png",
            "Hình 4.2: Cổng Đăng nhập EduQuiz AI (/login) kèm thẻ điền nhanh tài khoản thử nghiệm",
            "_Lof_Hinh_4_2",
            "Màn hình `/login` thiết kế theo bố cục hai cột tối giản, nhấn mạnh thông điệp xác thực bằng Spring Security 6 và BCrypt. "
            "Phía dưới biểu mẫu đăng nhập tích hợp các nút điền nhanh cho 3 vai trò chính (`teacher`, `student1`, `admin`) và nút kiểm thử "
            "tài khoản bị khóa (`locked_user`). Khi tài khoản ở trạng thái `LOCKED`, bộ lọc bảo mật từ chối khởi tạo phiên và hiển thị thông báo rõ ràng."
        ),
        (
            "ui_02_admin_dashboard.png",
            "Hình 4.3: Bảng điều khiển Quản trị viên (/admin/dashboard) với các thẻ KPI tổng quan",
            "_Lof_Hinh_4_3",
            "Sau khi đăng nhập bằng tài khoản `admin`, `CustomAuthenticationSuccessHandler` điều hướng thẳng tới `/admin/dashboard`. "
            "Giao diện hiển thị ngay các chỉ số vận hành cốt lõi toàn trường gồm tổng số người dùng, số môn học, quy mô ngân hàng câu hỏi "
            "và số lượng đề thi theo từng trạng thái, giúp quản trị viên nắm bắt nhanh sức khỏe hệ thống chỉ trong một màn hình."
        ),
        (
            "ui_03_admin_users.png",
            "Hình 4.4: Quản lý Người dùng (/admin/users) với bộ lọc vai trò, trạng thái và import CSV",
            "_Lof_Hinh_4_4",
            "Trang `/admin/users` cho phép tìm kiếm theo từ khóa, lọc theo vai trò (`ADMIN`, `TEACHER`, `STUDENT`) và trạng thái (`ACTIVE`/`LOCKED`). "
            "Mỗi dòng hỗ trợ khóa/mở khóa tài khoản một chạm, đặt lại mật khẩu và chỉnh sửa thông tin; tầng `AdminUserServiceImpl` đồng thời "
            "áp dụng ràng buộc chống tự khóa tài khoản quản trị đang đăng nhập nhằm ngăn nguy cơ tự tước quyền vận hành."
        ),
        (
            "ui_04_admin_settings.png",
            "Hình 4.5: Cài đặt Kết nối AI động (/admin/settings) và kết quả Kiểm tra kết nối trực tiếp",
            "_Lof_Hinh_4_5",
            "Quản trị viên có thể chuyển đổi tức thời giữa Google Gemini, Groq Cloud, OpenRouter và Ollama Local trên `/admin/settings` mà không cần khởi động lại server. "
            "Ảnh chụp minh họa thao tác chọn Ollama Local (`http://localhost:11434/v1`), tải danh sách model thực tế (`qwen2.5:3b`) và bấm *“Kiểm tra kết nối”* "
            "thành công với độ trễ `236 ms`. Mọi API Key của nhà cung cấp đám mây được hiển thị dạng che mờ (`AIzaSy••••••••`) và lưu DB bằng `AES-256-GCM`."
        ),
        (
            "ui_05a_teacher_dashboard.png",
            "Hình 4.6: Bảng điều khiển Giảng viên (/teacher/dashboard) tổng hợp môn và đề thi",
            "_Lof_Hinh_4_6",
            "Cổng Giảng viên cung cấp lối tắt nhanh tới quản lý Môn học, Ngân hàng câu hỏi, Số hóa PDF bằng AI và Quản lý đề thi. "
            "Mọi số liệu thống kê hiển thị trên trang đều được lọc chặt theo định danh giảng viên đang đăng nhập (`teacherId`), bảo đảm "
            "tính cô lập dữ liệu giảng dạy giữa các giảng viên trong cùng khoa."
        ),
        (
            "ui_05b_teacher_subjects.png",
            "Hình 4.7: Giao diện Quản lý Môn học và Chương mục (/teacher/subjects)",
            "_Lof_Hinh_4_7",
            "Giảng viên tổ chức cấu trúc học phần theo hai cấp Môn học (`CS201`, `CS301`) và Chương mục (`Chapter`). "
            "Các nút thao tác trên từng thẻ môn học dẫn trực tiếp tới danh sách chương mục tương ứng; hệ thống tự động ngăn xóa môn học "
            "khi còn câu hỏi hoặc đề thi tham chiếu và chặn chuyển chương đã có câu hỏi sang môn học khác."
        ),
        (
            "ui_06_teacher_questions_mine.png",
            "Hình 4.8: Ngân hàng Câu hỏi — Tab Kho cá nhân (/teacher/questions?bankScope=MINE)",
            "_Lof_Hinh_4_8",
            "Màn hình danh sách câu hỏi hỗ trợ lọc đa chiều theo Môn học, Chương, Loại câu (`SINGLE_CHOICE`, `MULTIPLE_CHOICE`, `TRUE_FALSE`), "
            "Độ khó, Nguồn AI và Trạng thái chia sẻ. Tác giả thấy rõ huy hiệu nguồn **AI**, trạng thái *“Đang chia sẻ”* (`V8`), nút khóa bảo vệ đối với "
            "câu hỏi đã đưa vào đề thi/bài làm và nút nhân bản nhanh để tạo biến thể câu hỏi mới."
        ),
        (
            "ui_07_teacher_questions_shared.png",
            "Hình 4.9: Kho dùng chung (/teacher/questions?bankScope=SHARED) dưới góc nhìn teacher2",
            "_Lof_Hinh_4_9",
            "Khi đăng nhập bằng giảng viên thứ hai (`teacher2`) và chuyển sang tab Kho dùng chung (`bankScope=SHARED`), hệ thống chỉ hiển thị "
            "các câu hỏi thỏa đồng thời `isShared = true` và `isActive = true`. Nhờ cơ chế chống IDOR trong `QuestionServiceImpl` và giao diện Thymeleaf, "
            "các nút Sửa/Xóa/Tắt chia sẻ bị ẩn hoàn toàn; `teacher2` chỉ được xem chi tiết hoặc bấm nút *“Về kho tôi”* để nhân bản về môn/chương riêng."
        ),
        (
            "ui_08_teacher_ai_generator.png",
            "Hình 4.10: Số hóa Câu hỏi từ PDF (/teacher/ai-generator) với danh sách xem trước AI",
            "_Lof_Hinh_4_10",
            "Ảnh chụp ghi nhận kết quả thực tế khi tải tệp mẫu *“đề 1.pdf”* từ thư mục `docs/archive/` (trang 1–2, 3 câu mức độ Trung bình) qua mô hình `qwen2.5:3b`. "
            "Giao diện cảnh báo rõ giới hạn tối đa 40 trang/lần, chưa hỗ trợ OCR cho PDF scan và ước lượng thời gian xử lý. Toàn bộ 3/3 câu hỏi do AI sinh "
            "được nạp vào vùng xem trước cho phép giảng viên sửa trực tiếp nội dung, phương án, lời giải thích và bỏ chọn trước khi lưu vào CSDL."
        ),
        (
            "ui_09_teacher_exam_variants.png",
            "Hình 4.11: Chi tiết Đề thi & Sinh nhiều Mã đề độc lập 101, 102 (/teacher/exams/{id})",
            "_Lof_Hinh_4_11",
            "Trên chi tiết đề thi bản nháp (`DRAFT`), giảng viên cấu hình ma trận Chương/Độ khó và số lượng mã đề cần sinh (`1–10`). "
            "Hệ thống tạo độc lập các tab **Mã đề 101**, **Mã đề 102** với huy hiệu số câu và tổng điểm cân bằng chuẩn `10.00` bằng `BigDecimal`, "
            "đồng thời hiển thị trạng thái cờ *“Đảo câu hỏi: Bật”* và *“Đảo đáp án: Bật”* (`V6, V7`)."
        ),
        (
            "ui_10_teacher_exam_results.png",
            "Hình 4.12: Thống kê Phổ điểm, Tỷ lệ Đạt và Bảng điểm kèm Bộ lọc Vi phạm",
            "_Lof_Hinh_4_12",
            "Đối với đề thi *“Thi Kết thúc Học phần Cơ sở dữ liệu”* (16 lượt nộp), trang thống kê tính toán qua batch query khử `N+1` và hiển thị "
            "4 chỉ số KPI tổng quan, biểu đồ cột Phổ điểm 5 khoảng, biểu đồ doughnut Tỷ lệ Đạt/Chưa đạt, công tắc lọc thí sinh có cảnh báo rời màn hình "
            "(`violationCount > 0`), cột *“Số lần rời màn hình”* và nút *“Xuất báo cáo CSV”* chuẩn UTF-8 BOM."
        ),
        (
            "ui_10b_teacher_exam_analytics.png",
            "Hình 4.13: Biểu đồ Phân tích tỷ lệ đúng/sai theo Chương và Độ khó (Chart.js)",
            "_Lof_Hinh_4_13",
            "Phần mở rộng phía dưới trang kết quả trình bày hai biểu đồ Chart.js phân tích năng lực theo từng Chương (`chapterErrorChart`, sắp xếp "
            "từ chương có tỷ lệ sai cao nhất) và theo Độ khó (`difficultyErrorChart`: Dễ, Trung bình, Khó), kèm bảng tỷ lệ sai chi tiết từng phần kiến thức "
            "giúp giảng viên xác định nhanh lỗ hổng chung của cả lớp để điều chỉnh giảng dạy."
        ),
        (
            "ui_10c_teacher_exam_monitor.png",
            "Hình 4.14: Giám sát phòng thi trực tiếp (/teacher/exams/{id}/monitor)",
            "_Lof_Hinh_4_14",
            "Màn hình giám sát trực tiếp tự đồng bộ `5` giây/lần hiển thị 4 thẻ KPI (*Đang làm bài*, *Đã hoàn thành*, *Cảnh báo rời màn hình*, *Quá giờ chưa chốt*) "
            "cùng bảng trạng thái từng thí sinh theo thời gian thực: tiến độ trả lời gom lô (`9/20 câu`), đồng hồ còn lại, huy hiệu cảnh báo đỏ (`4 cảnh báo` khi >=3 lần), "
            "trạng thái *Hết giờ / Thu bài* sau khi giám thị cưỡng bức và nút *“Thu bài ngay”* gắn trên dòng đang thi."
        ),
        (
            "ui_10d_teacher_proctoring_modal.png",
            "Hình 4.15: Modal Nhật ký giám sát hiển thị TAB_HIDDEN và TEACHER_FORCE_SUBMIT",
            "_Lof_Hinh_4_15",
            "Khi giảng viên bấm vào huy hiệu cảnh báo của thí sinh, hộp thoại *“Nhật ký giám sát phòng thi”* liệt kê trình tự thời gian từng sự kiện vi phạm (`TAB_HIDDEN`, `WINDOW_BLUR`) "
            "cùng bản ghi kiểm toán `TEACHER_FORCE_SUBMIT` kèm lý do cụ thể khi giám thị thu bài cưỡng bức; ở cửa sổ sinh viên, cơ chế heartbeat 6 giây tự động chuyển hướng sang `/result`."
        ),
        (
            "ui_11b_student_exams.png",
            "Hình 4.16: Cổng Sinh viên — Danh sách Kỳ thi trực tuyến (/student/exams)",
            "_Lof_Hinh_4_16",
            "Sinh viên theo dõi danh sách các kỳ thi đang ở trạng thái `PUBLISHED` kèm thời lượng, số câu hỏi, điểm đạt chuẩn và thời gian đóng phòng thi. "
            "Trạng thái từng ca thi (*“Chưa làm bài”*, *“Đang làm dở”*, *“Đã nộp”*, *“Hết giờ”*) được đồng bộ trực tiếp từ bảng `exam_attempts` và không cho phép "
            "vào lại sau khi đã hoàn thành."
        ),
        (
            "ui_12_student_exam_take.png",
            "Hình 4.17: Phòng thi Trực tuyến (/student/attempts/{id}/take) hiển thị Mã đề & Auto-save",
            "_Lof_Hinh_4_17",
            "Màn hình phòng thi sử dụng layout tối giản hoàn toàn độc lập: thanh trên hiển thị huy hiệu **Mã đề: 101**, cột phải là đồng hồ đếm ngược "
            "tính theo máy chủ (`29:58`), trạng thái lưu tự động (*“Đã lưu 22:02:50”*), bộ đếm cảnh báo *“Rời màn hình: 1”* (kèm log DB `V5`), đồng bộ heartbeat 6 giây và lưới điều hướng câu hỏi. "
            "Kiểm tra DOM trực tiếp xác nhận phần tử `#aiFloatingWidget` hoàn toàn vắng mặt trong phòng thi và API Trợ lý AI bị chặn `HTTP 403`."
        ),
        (
            "ui_13_student_exam_result.png",
            "Hình 4.18: Kết quả chi tiết bài thi, Đáp án đúng và Gia sư AI (/student/attempts/{id}/result)",
            "_Lof_Hinh_4_18",
            "Ngay sau khi nộp bài (`SUBMITTED`/`TIMEOUT`), sinh viên xem được điểm tổng kết thang `10.0`, mã đề đã làm, thời gian làm bài và khối "
            "Gia sư AI cá nhân hóa (*“Ôn lại các câu vừa làm sai với EduQuiz AI”*). Kéo xuống phía dưới là từng câu hỏi kèm phương án đã chọn, đáp án đúng "
            "và giải thích chuyên môn."
        ),
        (
            "ui_14a_student_practice_setup.png",
            "Hình 4.19: Không gian Sinh viên Tự tạo đề Luyện tập (/student/practice - V9)",
            "_Lof_Hinh_4_19",
            "Tại `/student/practice`, sinh viên chủ động chọn Môn học, một hoặc nhiều Chương kiến thức, Độ khó và số câu hỏi (`1–50`). "
            "Hệ thống hiển thị chính xác quỹ câu hỏi khả dụng sau khi đã tự động loại trừ toàn bộ câu nằm trong đề thi `PUBLISHED`, đi kèm bảng lịch sử "
            "các phiên luyện tập tách biệt hoàn toàn với bảng điểm chính thức."
        ),
        (
            "ui_14b_student_practice_result.png",
            "Hình 4.20: Kết quả Tự luyện tập và Giải thích đáp án (/student/practice/{id}/result)",
            "_Lof_Hinh_4_20",
            "Sau khi nộp bài tự luyện tập, hệ thống chấm điểm tức thì theo thang 10.0, ghi nhãn rõ điểm tự luyện không tính vào điểm thi chính thức, "
            "đồng thời hiển thị chi tiết phương án sinh viên đã chọn, đáp án đúng và lời giải thích của từng câu hỏi để sinh viên tự củng cố kiến thức."
        ),
        (
            "ui_15_floating_ai_widget.png",
            "Hình 4.21: Khung Trợ lý EduQuiz AI nổi đang hoạt động ngoài phòng thi (/student/dashboard)",
            "_Lof_Hinh_4_21",
            "Khi sinh viên không có lượt thi `IN_PROGRESS` nào đang diễn ra, nút Trợ lý EduQuiz AI nổi ở góc dưới phải cho phép mở khung hội thoại trực tiếp. "
            "Ảnh chụp ghi nhận Trợ lý AI (chạy Ollama `qwen2.5:3b`) giải đáp trực quan câu hỏi phân biệt `WHERE` và `HAVING` trong SQL ngay trên bảng điều khiển."
        ),
    ]

    for img_file, caption, bm_name, desc in screenshots:
        ox.add_body_para(doc, desc, indent_first=0.8, space_after=3)
        builder.add_figure(
            img_path=os.path.join(ASSETS_DIR, img_file),
            caption=caption,
            bm_name=bm_name,
            max_width_cm=13.5,
            max_height_cm=7.7,
            add_border=True,
        )


def build_chapter_5(builder):
    doc = builder.doc
    builder.add_h1("CHƯƠNG V: TRIỂN KHAI, THỰC NGHIỆM VÀ KIỂM THỬ", "_Toc_Ch_V", page_break_before=True)

    builder.add_h2("5.1 Mô hình triển khai H2 / MySQL 8.0 và Quản lý Migration V2–V9", "_Toc_Sec_5_1")
    ox.add_body_para(
        doc,
        "EduQuiz AI hỗ trợ hai chế độ cơ sở dữ liệu qua Spring Profiles trong `application.properties`: chế độ mặc định `h2` "
        "dùng chuỗi kết nối `jdbc:h2:file:./data/aiquiz_db;MODE=MySQL;DATABASE_TO_LOWER=TRUE` giúp khởi chạy demo tức thì không cần cấu hình ngoài, "
        "và chế độ sản xuất `mysql` (`SPRING_PROFILES_ACTIVE=mysql`) kết nối MySQL 8.0+ (`InnoDB`, `utf8mb4_unicode_ci`) "
        "kèm yêu cầu bắt buộc thiết lập khóa mã hóa `AI_ENCRYPTION_SECRET`. Với các CSDL MySQL đang vận hành có dữ liệu lịch sử, "
        "hệ thống cung cấp đầy đủ 8 cặp kịch bản nâng cấp tiến và hoàn nguyên (`V2–V9` và `rollback_V2–V9`) tại "
        "`src/main/resources/db/migration/`.",
        indent_first=0.8,
    )
    builder.add_figure(
        img_path=os.path.join(ASSETS_DIR, "fig_5_1_deployment_migrations.png"),
        caption="Hình 5.1: Sơ đồ triển khai kép H2 / MySQL 8.0 và chuỗi kịch bản Migration V2–V9",
        bm_name="_Lof_Hinh_5_1",
        max_width_cm=15.4,
        max_height_cm=9.2,
    )

    builder.add_table(
        caption="Bảng 5.1: Tổng hợp toàn bộ các cặp script Forward và Rollback Migration V2–V9",
        bm_name="_Lot_Bang_5_1",
        headers=["Phiên bản", "Script Forward", "Script Rollback", "Nội dung thay đổi lược đồ CSDL"],
        rows=[
            ["`V2`", "`V2__add_question_type_and_subject_id.sql`", "`rollback_V2__add_question_type_and_subject_id.sql`", "Thêm `question_type`, `subject_id` (backfill từ `chapters`), `fk_question_subject` và 4 index vào `questions`."],
            ["`V3`", "`V3__support_multiple_choice_attempt_answers.sql`", "`rollback_V3__support_multiple_choice_attempt_answers.sql`", "Chuyển ràng buộc duy nhất trên `attempt_answers` sang `uk_attempt_question_option` hỗ trợ `MULTIPLE_CHOICE`."],
            ["`V4`", "`V4__create_system_settings_table.sql`", "`rollback_V4__create_system_settings_table.sql`", "Tạo bảng `system_settings` lưu cấu hình AI động (`setting_key`, `setting_value`, `updated_at`)."],
            ["`V5`", "`V5__add_attempt_lock_and_violation_audit.sql`", "`rollback_V5__add_attempt_lock_and_violation_audit.sql`", "Thêm `attempt_lock_key` (`uk_attempt_exam_student_lock`), `violation_count` trên `exam_attempts` và tạo bảng `exam_attempt_violations`."],
            ["`V6`", "`V6__add_shuffle_options_to_exams.sql`", "`rollback_V6__add_shuffle_options_to_exams.sql`", "Thêm cột `shuffle_options` (`BOOLEAN NOT NULL DEFAULT TRUE`) vào bảng `exams`."],
            ["`V7`", "`V7__add_exam_variants.sql`", "`rollback_V7__add_exam_variants.sql`", "Tạo bảng `exam_variants`, `exam_variant_questions` và thêm `variant_id` (`fk_attempt_variant`) trên `exam_attempts`."],
            ["`V8`", "`V8__add_question_sharing.sql`", "`rollback_V8__add_question_sharing.sql`", "Thêm cột `is_shared` (`BOOLEAN NOT NULL DEFAULT FALSE`) và chỉ mục `idx_question_shared` vào bảng `questions`."],
            ["`V9`", "`V9__create_practice_sessions.sql`", "`rollback_V9__create_practice_sessions.sql`", "Tạo 3 bảng `practice_sessions`, `practice_session_questions`, `practice_session_answers` cho Tự luyện tập."],
        ],
        col_widths_dxa=[850, 2600, 2750, 2871],
        font_size_pt=9.4,
        center_cols={0},
        cell_pad_v=40,
    )

    builder.add_h2("5.2 Thực nghiệm hiệu năng và Benchmark AI", "_Toc_Sec_5_2")
    ox.add_body_para(
        doc,
        "Các phép đo thực nghiệm trong `docs/benchmark-ai.md` được thực thi trên môi trường Windows 11, Java 22.0.2 "
        "(biên dịch mục tiêu Java 21), Spring Boot 3.3.5 và Ollama `0.40.25` với mô hình cục bộ `qwen2.5:3b` (Q4_K_M) chạy tại "
        "`127.0.0.1:11434`. Kết quả minh chứng hiệu quả rõ rệt của việc giảm ngưỡng chunk xuống `6.000` ký tự cho Ollama "
        "(nâng tỷ lệ đạt số câu yêu cầu từ `2/4` lên `4/4` câu, `100%` JSON hợp lệ ngay lần gọi đầu tiên) và xác nhận "
        "cơ chế chặn Trợ lý AI `HTTP 403` hoạt động trong `62 ms` trên server thật.",
        indent_first=0.8,
    )
    builder.add_figure(
        img_path=os.path.join(ASSETS_DIR, "fig_5_2_benchmark_and_tests.png"),
        caption="Hình 5.2: Phân bố 304/304 tests PASS và Benchmark Ollama qwen2.5:3b",
        bm_name="_Lof_Hinh_5_2",
        max_width_cm=15.0,
        max_height_cm=7.0,
    )

    builder.add_table(
        caption="Bảng 5.2: Số liệu thực nghiệm Benchmark AI Pipeline (Ollama qwen2.5:3b) và HTTP Smoke Test",
        bm_name="_Lot_Bang_5_2",
        headers=["Kịch bản thực nghiệm", "Đầu vào / Điều kiện đo", "PDFBox", "AI / HTTP Latency", "Kết quả xác minh thực tế"],
        rows=[
            ["Case 1: PDF thật (`đề 1.pdf`)", "Trang 1–2, `4.074` ký tự, 3 câu `MEDIUM` (`OLLAMA`/`qwen2.5:3b`)", "`203 ms`", "`14.390 ms`", "JSON hợp lệ `100%` lần 1; sinh đủ **3/3 câu** bám sát nội dung ERD."],
            ["Case 2: Bài giảng CSDL", "1 trang, `975` ký tự, 5 câu `MEDIUM` (`OLLAMA`/`qwen2.5:3b`)", "`5 ms`", "`15.771 ms`", "JSON hợp lệ `100%` lần 1; sinh đủ **5/5 câu** (lỗi chính tả nhẹ ở model 3B được lọc ở bước duyệt)."],
            ["Case 3a: Trước tối ưu chunk", "`14.800` ký tự, budget `12.000` (2 chunks), 4 câu", "—", "`9.280 ms`", "Chỉ đạt **2/4 câu** do vượt cửa sổ ngữ cảnh hiệu dụng của model 3B và thiếu backfill."],
            ["Case 3b: Sau tối ưu chunk `6.000`", "`13.564` ký tự, budget `6.000` (3 chunks), 4 câu `MEDIUM`", "—", "`21.876 ms`", "JSON hợp lệ `100%` cả 3 chunks; đạt đủ **4/4 câu** (`2 + 1 + 1`)."],
            ["Case 4: Trợ lý AI (`ROLE_STUDENT`)", "Câu hỏi phân biệt `WHERE` và `HAVING` (`qwen2.5:3b`)", "—", "`4.288 ms`", "Trả lời `950` ký tự tiếng Việt chuẩn xác."],
            ["Smoke HTTP: Phòng thi & AI Gate (`8099`)", "`GET /take` -> `POST /api/ai/assistant/chat` khi `IN_PROGRESS`", "—", "`69 ms` / `62 ms`", "`GET /take` không chứa `#aiFloatingWidget`; AI Chat bị chặn **`HTTP 403`**; `POST /violations` trả **`200 OK`** (`11 ms`)."],
            ["Smoke HTTP: Kết nối Ollama Admin", "`POST /api/admin/settings/ai/test` (`qwen2.5:3b`)", "—", "`236 ms`", "Đo trực tiếp khi chụp Hình 4.5: trả về `OK`, `statusCode=200`."],
        ],
        col_widths_dxa=[1800, 2350, 1050, 1300, 2571],
        font_size_pt=9.8,
        center_cols={2, 3},
    )

    builder.add_h2("5.3 Tổ chức Bộ kiểm thử tự động (304/304 Tests PASS)", "_Toc_Sec_5_3")
    ox.add_body_para(
        doc,
        "Toàn bộ logic nghiệp vụ, bảo mật RBAC/IDOR, Giám sát phòng thi trực tiếp, migration SQL và các tính năng mới `V6–V9` đều được bảo vệ "
        "bằng bộ kiểm thử tự động JUnit 5, Mockito và Spring Security MockMvc tại `src/test/java/com/exam/aiquiz/`. Kết quả chạy thực tế lệnh `mvn clean test` "
        "đạt **32/32 test suites, 304/304 test cases PASS** (`0` failures, `0` errors, `0` skipped).",
        indent_first=0.8,
    )

    builder.add_table(
        caption="Bảng 5.3: Thống kê chi tiết 32 Test Suites và 304/304 Tests PASS (Maven Surefire)",
        bm_name="_Lot_Bang_5_3",
        headers=["Nhóm Test Suite", "Các lớp kiểm thử (Surefire XML)", "Số Suites", "Số Tests PASS", "Phạm vi kiểm chứng trọng tâm"],
        rows=[
            ["1. Bảo mật, Quản trị & Lint", "`SecurityAndAuthTests` (21), `AdminControllerUnitTests` (13), `AdminUserServiceUnitTests` (13), `AdminSettingsControllerUnitTests` (4), `MigrationScriptsLintTests` (1)", "5", "**52/52**", "RBAC, khóa `LOCKED`, `/h2-console`, CSRF, IDOR cross-role, chống tự khóa Admin, cặp forward/rollback `V2–V9`."],
            ["2. Ngân hàng Câu hỏi & Chia sẻ", "`QuestionServiceUnitTests` (23), `QuestionControllerUnitTests` (13), `QuestionSharingTests` (7)", "3", "**43/43**", "Validate 3 `QuestionType`, khóa sửa/xóa câu đã thi/thuộc `ExamVariantQuestion`, lọc `MINE`/`SHARED`, `cloneToSubjectChapter`."],
            ["3. AI & PDF Pipeline", "`GeminiAiServiceUnitTests` (20), `AiAssistantServiceUnitTests` (11), `AiConfigServiceUnitTests` (10), `AiQuestionBankAndControllerUnitTests` (9), `PdfExtractorServiceUnitTests` (9), `AiAssistantRestControllerUnitTests` (7)", "6", "**66/66**", "PDFBox 40 trang/chặn scan, AES-GCM fail-fast, JSON repair + fallback 503, lưu câu AI kiểm IDOR, chặn AI `403` khi đang thi."],
            ["4. Đề thi, Mã đề, Giám sát & Thống kê", "`ExamServiceUnitTests` (15), `ExamControllerUnitTests` (12), `ExamStatisticsServiceUnitTests` (9), `ExamVariantAndShuffleTests` (5), `ExamStatisticsUpgradeTests` (3), `TeacherExamStatisticsControllerUnitTests` (3), `ExamProctoringTests` (2)", "7", "**49/49**", "Ma trận đề, sinh 1–10 mã đề, Giám sát live 5s, Thu bài cưỡng bức (`TEACHER_FORCE_SUBMIT`) & heartbeat, thống kê không `N+1`, CSV BOM."],
            ["5. Phòng thi & Tự luyện (`V9`)", "`StudentExamServiceUnitTests` (24), `StudentExamControllerUnitTests` (12), `StudentPracticeTests` (6), `StudentWeakSpotPracticeAndBugfixTests` (5), `StudentAnalyticsTests` (2), `StudentMistakeNotebookTests` (2)", "6", "**51/51**", "Khóa `PESSIMISTIC_WRITE`, đảo đáp án seed + giữ `TRUE_FALSE`, log vi phạm, timeout, tự luyện loại đề `PUBLISHED` & khóa khi thi."],
            ["6. Môn học, Chương & Core", "`SubjectAndChapterServiceUnitTests` (15), `SubjectAndChapterModuleTests` (13), `SubjectAndChapterControllerUnitTests` (9), `EntityAndRepositoryTests` (3), `AiQuizApplicationTests` (3)", "5", "**43/43**", "CRUD môn/chương, chặn chuyển môn khi chương có câu hỏi, quan hệ 17 JPA entities & context load."],
            ["**TỔNG CỘNG TOÀN DỰ ÁN**", "**32 Test Suites (`target/surefire-reports/`)**", "**32**", "**304/304**", "**0 Failures, 0 Errors, 0 Skipped (Pass 100%)**"],
        ],
        col_widths_dxa=[1700, 3050, 680, 960, 2681],
        font_size_pt=9.6,
        center_cols={2, 3},
    )

    ox.add_body_para(
        doc,
        "Toàn bộ 32 báo cáo XML tại `target/surefire-reports/` xác nhận bộ kiểm thử chạy hoàn toàn độc lập trên cấu hình kiểm thử "
        "nội bộ (`H2`, Spring MockMvc và Mockito mock HTTP cho các provider AI ngoài), bảo đảm khả năng tái lập kiểm chứng 100% mỗi khi biên dịch dự án.",
        indent_first=0.8,
    )

    builder.add_h2("5.4 Các sự cố kỹ thuật thực tế và kinh nghiệm xử lý", "_Toc_Sec_5_4", page_break_before=True)
    ox.add_body_para(
        doc,
        "Trong quá trình phát triển, tích hợp AI và kiểm thử đa kịch bản cho EduQuiz AI, dự án đã đối mặt và xử lý dứt điểm "
        "6 sự cố kỹ thuật thực tế mang tính hệ thống được tổng hợp ở bảng sau:",
        indent_first=0.8,
    )

    builder.add_table(
        caption="Bảng 5.4: Phân tích 6 sự cố kỹ thuật thực tế đã xử lý triệt để trong dự án EduQuiz AI",
        bm_name="_Lot_Bang_5_4",
        headers=["STT", "Sự cố thực tế gặp phải", "Nguyên nhân gốc rễ (Root Cause)", "Giải pháp kỹ thuật đã áp dụng"],
        rows=[
            ["1", "Lỗi `UnknownContentTypeException` khi gọi API AI qua Spring `RestClient`.", "Một số endpoint hoặc proxy trả về header `Content-Type: application/octet-stream` thay vì `application/json`, khiến `HttpMessageConverter` mặc định từ chối giải mã.", "Dùng `RestClient.exchange()` trong `GeminiConfig` đọc trực tiếp mảng byte UTF-8 (kèm xử lý GZIP) rồi chuyển qua Jackson `ObjectMapper`."],
            ["2", "Timeout hoặc thiếu câu hỏi khi trích xuất tài liệu PDF dài trên Ollama.", "Đặt chunk cố định `12.000` ký tự vượt quá cửa sổ ngữ cảnh hiệu dụng của model 3B (4K tokens), dẫn đến trả thiếu câu (`2/4`) hoặc cắt cụt JSON.", "Giảm ngưỡng chunk xuống `6.000` ký tự cho `OLLAMA`, bổ sung `allocateQuotaByChunkLength()`, `repairJsonArray()`, lượt bù `MAX_BACKFILL_CALLS = 2` và retry 1 lần."],
            ["3", "Xung đột ràng buộc `UNIQUE` khi lưu nhiều đáp án câu `MULTIPLE_CHOICE`.", "Thiết kế ban đầu khóa unique theo `(attempt_id, question_id)` chỉ cho phép 1 dòng/câu; khi lưu nhiều lựa chọn hoặc cập nhật đáp án bị lỗi trùng khóa.", "Nâng cấp `V3` sang `uk_attempt_question_option(attempt_id, question_id, selected_option_id)` và gọi `deleteByAttempt_IdAndQuestion_Id` + `flush()` trước khi chèn lại."],
            ["4", "Lỗi hiển thị font tiếng Việt khi mở file CSV xuất điểm bằng Microsoft Excel.", "Excel trên Windows mặc định đọc file CSV không có BOM theo bảng mã ANSI/Windows-1252, làm biến dạng ký tự UTF-8 tiếng Việt; đồng thời tiềm ẩn CSV Formula Injection.", "Ghi 3 byte **UTF-8 BOM (`0xEF 0xBB 0xBF`)** ở đầu luồng xuất trong `exportExamResultsToCsv()` và thêm hàm `escapeCsv()` vô hiệu hóa tiền tố `=,+,-,@`."],
            ["5", "Truy vấn `N+1` gây chậm trang thống kê đề thi khi có nhiều thí sinh & đa mã đề.", "Hàm thống kê cũ gọi truy vấn lấy đáp án riêng cho từng cặp `(attempt, question)`, tạo hàng trăm câu SQL khi có lớp đông hoặc nhiều mã đề (`V7`).", "Chuyển sang batch fetch `findByAttempt_IdIn(attemptIds)` và `findByVariant_IdInOrderByQuestionOrderAsc(variantIds)`, gom nhóm bằng `Map` trong bộ nhớ."],
            ["6", "Đề thi mẫu `PUBLISHED` bị hết hạn `endTime` sau thời gian dài làm demo bị khóa.", "`DataSeeder` ban đầu chỉ gán `endTime` cố định lúc seed lần đầu, khiến sau vài tuần demo sinh viên không thể bấm vào thi.", "Bổ sung `refreshDemoPublishedExamWindow()` và `ensureSecondDemoPublishedExam()` chạy idempotent mỗi lần khởi động để tự gia hạn khung giờ mở thêm `90` ngày."],
        ],
        col_widths_dxa=[720, 2300, 2900, 3151],
        font_size_pt=9.8,
        center_cols={0},
    )


def build_chapter_6_and_refs(builder):
    doc = builder.doc
    builder.add_h1("CHƯƠNG VI: KẾT LUẬN VÀ HƯỚNG PHÁT TRIỂN", "_Toc_Ch_VI", page_break_before=True)

    builder.add_h2("6.1 Đánh giá kết quả đạt được, hạn chế và hướng mở rộng", "_Toc_Sec_6_1")
    ox.add_body_para(
        doc,
        "Sau quá trình phân tích, thiết kế kiến trúc, phát triển mã nguồn và kiểm thử nghiêm ngặt, hệ thống **EduQuiz AI** "
        "đã hoàn thành toàn bộ các mục tiêu trọng tâm đề ra của Đồ án Chuyên ngành Công nghệ Thông tin. Ứng dụng không dừng ở "
        "mức kết nối API AI đơn lẻ mà đã xây dựng trọn vẹn một quy trình khảo thí an toàn gồm 17 bảng CSDL chuẩn hóa, 20 Controllers, "
        "73 DTOs, 8 cặp migration tiến–lùi `V2–V9`, giao diện Swiss Editorial (35 templates) và đạt tỷ lệ vượt qua **304/304 tests (100%)**.",
        indent_first=0.8,
    )
    ox.add_body_para(
        doc,
        "Bên cạnh những kết quả đạt được, báo cáo thẳng thắn ghi nhận các giới hạn kỹ thuật hiện tại để làm cơ sở khoa học cho "
        "các giai đoạn nâng cấp tiếp theo: (1) Các tệp PDF scan dạng ảnh thuần chưa trích xuất được văn bản do chưa tích hợp OCR; "
        "(2) Giám sát rời màn hình và phòng thi trực tiếp hoạt động qua cơ chế HTTP polling 5s/6s (`monitor.html` và heartbeat `/status`) "
        "kết hợp audit DB, chưa sử dụng WebSocket đẩy hai chiều hay giám sát webcam; và (3) Trên máy phát triển hiện tại chưa thực thi trực tiếp "
        "migration trên daemon MySQL 8.0 thật và live Gemini Cloud API do thiếu dịch vụ ngoài và `GEMINI_API_KEY` (đã xác minh qua "
        "static lint và thực nghiệm thay thế bằng H2 + Ollama `qwen2.5:3b`).",
        indent_first=0.8,
    )

    builder.add_table(
        caption="Bảng 6.1: Đối chiếu mục tiêu đề ra với kết quả thực tế, hạn chế và hướng mở rộng",
        bm_name="_Lot_Bang_6_1",
        headers=["Hạng mục đánh giá", "Mục tiêu ban đầu", "Kết quả đạt được thực tế", "Hạn chế & Hướng phát triển tiếp theo"],
        rows=[
            ["Số hóa PDF & AI Pipeline", "Sinh câu hỏi tự động từ PDF có kiểm duyệt.", "Hoàn thành với PDFBox 2.0.31 (<=40 trang), Chunking `6k/12k`, `repairJsonArray()`, Human-in-the-loop và hỗ trợ 4 AI providers.", "Chưa hỗ trợ PDF scan ảnh thuần. Hướng phát triển: tích hợp **Tesseract OCR** / Vision LLM cho tài liệu scan."],
            ["Phòng thi & Giám sát Live", "Hạn chế sao chép, giám sát & chống hỏi AI.", "Đạt đa mã đề (`101..110`), đảo đáp án, khóa `PESSIMISTIC_WRITE`, Giám sát live 5s, Thu bài cưỡng bức (`TIMEOUT`), Heartbeat 6s, chặn AI `403`.", "Dùng HTTP polling 5s/6s thay vì push. Hướng phát triển: bổ sung **WebSocket / STOMP** và giám sát webcam."],
            ["Ngân hàng câu hỏi & Thống kê", "Tái sử dụng câu hỏi và phân tích điểm.", "Hoàn thành Kho dùng chung (`V8`), khóa sửa câu đã thi, Batch Fetch khử `N+1`, Chart.js Chương/Độ khó và CSV UTF-8 BOM.", "Chưa hỗ trợ import file Word/Excel QTI. Hướng phát triển: bổ sung **Apache POI** nhập/xuất bộ đề chuẩn QTI."],
            ["Tự luyện tập & Cá nhân hóa", "Hỗ trợ sinh viên tự ôn luyện.", "Hoàn thành Sổ tay câu sai, Flashcard, Bản đồ năng lực, AI điểm yếu và Tự tạo đề (`V9`) cô lập đề `PUBLISHED`.", "Chưa có lộ trình thích ứng dài hạn. Hướng phát triển: thuật toán lặp lại ngắt quãng (**Spaced Repetition**)."],
            ["Triển khai & Kiểm thử", "Chạy ổn định và kiểm thử tự động.", "Đạt **304/304 tests PASS** (32 suites), đóng gói JAR sạch, kịch bản `V2–V9` & benchmark `qwen2.5:3b` đầy đủ.", "Cần chạy `scripts/smoke-mysql-v5.ps1` và `benchmark-gemini-live.ps1` trên máy chủ triển khai có Docker/MySQL và API Key."],
        ],
        col_widths_dxa=[1800, 1700, 2750, 2821],
        font_size_pt=9.2,
        cell_pad_v=36,
        add_trailing_space=False,
    )

    # TÀI LIỆU THAM KHẢO
    builder.add_h1("TÀI LIỆU THAM KHẢO", "_Toc_TLTK", page_break_before=True)
    refs = [
        "[1] VMware / Broadcom (2024), *Spring Boot Reference Documentation (v3.3.5)*, https://docs.spring.io/spring-boot/index.html.",
        "[2] VMware / Broadcom (2024), *Spring Security 6 Architecture & Reference Guide*, https://docs.spring.io/spring-security/reference/index.html.",
        "[3] Jakarta EE & Red Hat (2024), *Hibernate ORM 6.x & Spring Data JPA Reference Documentation*, https://hibernate.org/orm/documentation/.",
        "[4] The Apache Software Foundation (2024), *Apache PDFBox 2.0.31 — A Java PDF Library*, https://pdfbox.apache.org/.",
        "[5] Google AI for Developers (2025), *Gemini API REST Reference (generateContent & Structured JSON Output)*, https://ai.google.dev/api.",
        "[6] Oracle Corporation (2024), *MySQL 8.0 Reference Manual — InnoDB Storage Engine & UTF8MB4 Character Sets*, https://dev.mysql.com/doc/refman/8.0/en/.",
        "[7] Chart.js Contributors (2024), *Chart.js v4.4.4 Documentation — Bar & Doughnut Visualizations*, https://www.chartjs.org/docs/latest/.",
        "[8] OWASP Foundation (2024), *OWASP Web Security Testing Guide (WSTG v4.2) — IDOR, CSRF, XSS & CSV Formula Injection Prevention*, https://owasp.org/www-project-web-security-testing-guide/.",
    ]
    for ref in refs:
        p = doc.add_paragraph()
        p.alignment = WD_ALIGN_PARAGRAPH.JUSTIFY
        p.paragraph_format.left_indent = ox.Cm(0.75)
        p.paragraph_format.first_line_indent = ox.Cm(-0.75)
        p.paragraph_format.line_spacing = 1.25
        p.paragraph_format.space_before = Pt(2)
        p.paragraph_format.space_after = Pt(6)
        ox.add_formatted_runs(p, ref, size_pt=12.5)
