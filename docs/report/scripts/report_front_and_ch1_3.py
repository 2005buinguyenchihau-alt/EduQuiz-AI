# -*- coding: utf-8 -*-
"""Cover, Front Matter (Section 2), and Chapters I-III for EduQuiz AI Report."""

import os
from docx.shared import Pt, Cm, RGBColor, Emu
from docx.enum.text import WD_ALIGN_PARAGRAPH
from docx.enum.table import WD_TABLE_ALIGNMENT
from docx.oxml import parse_xml
from docx.oxml.ns import nsdecls
import ooxml_helpers as ox

ASSETS_DIR = r"D:\EduQuiz AI\docs\report\assets"


def build_cover_section(doc):
    sec1 = doc.sections[0]
    ox.configure_section_geometry(sec1)
    ox.apply_cover_double_border(sec1)
    ox.clear_header_footer(sec1)

    # Top header table: HUTECH Logo left (3175 dxa) + School info right (5896 dxa)
    tbl = doc.add_table(rows=1, cols=2)
    tbl.alignment = WD_TABLE_ALIGNMENT.CENTER
    tbl.autofit = False
    tbl_pr = tbl._tbl.tblPr
    tbl_pr.append(parse_xml(f'<w:tblW {nsdecls("w")} w:w="9071" w:type="dxa"/>'))
    tbl_pr.append(parse_xml(f'<w:tblLayout {nsdecls("w")} w:type="fixed"/>'))
    tbl_pr.append(parse_xml(
        f'<w:tblBorders {nsdecls("w")}>'
        f'<w:top w:val="none"/><w:left w:val="none"/><w:bottom w:val="none"/>'
        f'<w:right w:val="none"/><w:insideH w:val="none"/><w:insideV w:val="none"/>'
        f'</w:tblBorders>'
    ))
    tbl_grid = tbl._tbl.tblGrid
    for old_gc in list(tbl_grid):
        tbl_grid.remove(old_gc)
    tbl_grid.append(parse_xml(f'<w:gridCol {nsdecls("w")} w:w="3175"/>'))
    tbl_grid.append(parse_xml(f'<w:gridCol {nsdecls("w")} w:w="5896"/>'))

    c_left = tbl.cell(0, 0)
    c_left._tc.get_or_add_tcPr().append(parse_xml(f'<w:tcW {nsdecls("w")} w:w="3175" w:type="dxa"/>'))
    p_logo = c_left.paragraphs[0]
    p_logo.alignment = WD_ALIGN_PARAGRAPH.CENTER
    p_logo.paragraph_format.space_before = Pt(4)
    p_logo.paragraph_format.space_after = Pt(0)
    r_logo = p_logo.add_run()
    r_logo.add_picture(os.path.join(ASSETS_DIR, "hutech_logo.png"), width=Cm(5.2))

    c_right = tbl.cell(0, 1)
    c_right._tc.get_or_add_tcPr().append(parse_xml(f'<w:tcW {nsdecls("w")} w:w="5896" w:type="dxa"/>'))

    p_r1 = c_right.paragraphs[0]
    p_r1.alignment = WD_ALIGN_PARAGRAPH.CENTER
    p_r1.paragraph_format.space_before = Pt(4)
    p_r1.paragraph_format.space_after = Pt(2)
    r = p_r1.add_run("BỘ GIÁO DỤC VÀ ĐÀO TẠO")
    r.font.name = "Times New Roman"
    r.font.size = Pt(12)

    p_r2 = c_right.add_paragraph()
    p_r2.alignment = WD_ALIGN_PARAGRAPH.CENTER
    p_r2.paragraph_format.space_after = Pt(2)
    r = p_r2.add_run("TRƯỜNG ĐẠI HỌC CÔNG NGHỆ TP. HCM")
    r.font.name = "Times New Roman"
    r.font.size = Pt(13)
    r.font.bold = True

    p_r3 = c_right.add_paragraph()
    p_r3.alignment = WD_ALIGN_PARAGRAPH.CENTER
    p_r3.paragraph_format.space_after = Pt(0)
    r = p_r3.add_run("KHOA CÔNG NGHỆ THÔNG TIN")
    r.font.name = "Times New Roman"
    r.font.size = Pt(12.5)
    r.font.bold = True

    # Spacer before report type
    sp1 = doc.add_paragraph()
    sp1.paragraph_format.space_before = Pt(38)
    sp1.paragraph_format.space_after = Pt(16)

    p_type = doc.add_paragraph()
    p_type.alignment = WD_ALIGN_PARAGRAPH.CENTER
    p_type.paragraph_format.space_after = Pt(18)
    rt = p_type.add_run("BÁO CÁO ĐỒ ÁN CHUYÊN NGÀNH")
    rt.font.name = "Times New Roman"
    rt.font.size = Pt(18)
    rt.font.bold = True

    p_title = doc.add_paragraph()
    p_title.alignment = WD_ALIGN_PARAGRAPH.CENTER
    p_title.paragraph_format.line_spacing = 1.35
    p_title.paragraph_format.space_after = Pt(14)
    rtitle = p_title.add_run(
        "HỆ THỐNG SỐ HÓA NGÂN HÀNG CÂU HỎI\nVÀ THI TRỰC TUYẾN TÍCH HỢP AI (EDUQUIZ AI)"
    )
    rtitle.font.name = "Times New Roman"
    rtitle.font.size = Pt(15)
    rtitle.font.bold = True
    rtitle.font.color.rgb = RGBColor(0x0F, 0x17, 0x2A)

    p_major = doc.add_paragraph()
    p_major.alignment = WD_ALIGN_PARAGRAPH.CENTER
    p_major.paragraph_format.space_after = Pt(60)
    rm = p_major.add_run("Ngành: CÔNG NGHỆ THÔNG TIN")
    rm.font.name = "Times New Roman"
    rm.font.size = Pt(13.5)
    rm.font.bold = True

    # Identity block
    for label, val in [
        ("Giảng viên hướng dẫn: ", "Thầy Trịnh Trần Thạch Trúc"),
        ("Sinh viên thực hiện: ", "BÙI NGUYỄN CHÍ HẬU   (MSSV: 2380600609)"),
        ("Lớp: ", "23DTHC3"),
    ]:
        p_id = doc.add_paragraph()
        p_id.paragraph_format.left_indent = Cm(2.4)
        p_id.paragraph_format.space_before = Pt(3)
        p_id.paragraph_format.space_after = Pt(4)
        p_id.paragraph_format.line_spacing = 1.25
        rl = p_id.add_run(label)
        rl.font.name = "Times New Roman"
        rl.font.size = Pt(13)
        rl.font.bold = True
        rv = p_id.add_run(val)
        rv.font.name = "Times New Roman"
        rv.font.size = Pt(13)

    sp2 = doc.add_paragraph()
    sp2.paragraph_format.space_before = Pt(128)
    sp2.paragraph_format.space_after = Pt(0)

    p_loc = doc.add_paragraph()
    p_loc.alignment = WD_ALIGN_PARAGRAPH.CENTER
    p_loc.paragraph_format.space_after = Pt(0)
    rloc = p_loc.add_run("TP. Hồ Chí Minh, năm 2026")
    rloc.font.name = "Times New Roman"
    rloc.font.size = Pt(13)
    rloc.font.bold = True

    # Ensure Cover header table row cannot split
    tbl.rows[0]._tr.get_or_add_trPr().append(parse_xml(f'<w:cantSplit {nsdecls("w")}/>'))


def build_front_matter(builder):
    doc = builder.doc

    # Start Section 2 (Next page, lowerRoman starting at i)
    sec2 = doc.add_section()
    ox.configure_section_geometry(sec2)
    ox.clear_section_borders(sec2)
    ox.set_section_page_numbering(sec2, fmt="lowerRoman", start=1)
    ox.set_centered_page_number_footer(sec2)

    # 1. LỜI CAM ĐOAN
    ox.add_front_heading(doc, "LỜI CAM ĐOAN", "_Toc_LoiCamDoan", page_break_before=False)
    builder.toc_items.append((1, "LỜI CAM ĐOAN", "_Toc_LoiCamDoan"))

    ox.add_body_para(
        doc,
        "Em tên là Bùi Nguyễn Chí Hậu, mã số sinh viên 2380600609, sinh viên lớp 23DTHC3, "
        "Khoa Công nghệ Thông tin, Trường Đại học Công nghệ TP. Hồ Chí Minh (HUTECH). "
        "Em xin cam đoan báo cáo Đồ án Chuyên ngành với đề tài “Hệ thống Số hóa Ngân hàng Câu hỏi "
        "và Thi Trực tuyến Tích hợp AI (EduQuiz AI)” là kết quả nghiên cứu, thiết kế, lập trình "
        "và kiểm thử do chính em thực hiện dưới sự hướng dẫn của Thầy Trịnh Trần Thạch Trúc.",
        indent_first=0.8,
        space_after=8,
    )
    ox.add_body_para(
        doc,
        "Mọi số liệu kiểm thử tự động (304/304 test cases thuộc 32 test suites), lược đồ cơ sở dữ liệu "
        "17 bảng, kịch bản nâng cấp SQL V2–V9, số liệu thực nghiệm AI trên Ollama qwen2.5:3b, sơ đồ "
        "kiến trúc kỹ thuật và toàn bộ ảnh chụp màn hình giao diện trong báo cáo đều được trích xuất "
        "trực tiếp từ mã nguồn thực tế của dự án EduQuiz AI. Các tài liệu tham khảo và thư viện mã nguồn "
        "mở sử dụng trong đồ án đều được trích dẫn minh bạch. Nếu có bất kỳ sai lệch nào về tính trung "
        "thực học thuật, em xin hoàn toàn chịu trách nhiệm trước Hội đồng bảo vệ và Nhà trường.",
        indent_first=0.8,
        space_after=24,
    )

    p_sign = doc.add_paragraph()
    p_sign.alignment = WD_ALIGN_PARAGRAPH.RIGHT
    p_sign.paragraph_format.space_before = Pt(12)
    p_sign.paragraph_format.right_indent = Cm(0.8)
    rs1 = p_sign.add_run("TP. Hồ Chí Minh, năm 2026\n")
    rs1.font.name = "Times New Roman"
    rs1.font.size = Pt(13)
    rs1.font.italic = True
    rs2 = p_sign.add_run("Sinh viên thực hiện\n\n\n")
    rs2.font.name = "Times New Roman"
    rs2.font.size = Pt(13)
    rs2.font.bold = True
    rs3 = p_sign.add_run("Bùi Nguyễn Chí Hậu")
    rs3.font.name = "Times New Roman"
    rs3.font.size = Pt(13)
    rs3.font.bold = True

    # 2. LỜI CẢM ƠN
    ox.add_front_heading(doc, "LỜI CẢM ƠN", "_Toc_LoiCamOn", page_break_before=True)
    builder.toc_items.append((1, "LỜI CẢM ƠN", "_Toc_LoiCamOn"))

    ox.add_body_para(
        doc,
        "Trong suốt quá trình học tập tại Khoa Công nghệ Thông tin, Trường Đại học Công nghệ TP. Hồ Chí Minh "
        "(HUTECH) và thời gian triển khai Đồ án Chuyên ngành, em đã nhận được nhiều sự dìu dắt quý báu về "
        "nền tảng kiến thức chuyên môn cũng như phương pháp tiếp cận kỹ thuật phần mềm bài bản.",
        indent_first=0.8,
        space_after=8,
    )
    ox.add_body_para(
        doc,
        "Em xin gửi lời tri ân sâu sắc tới quý Thầy, Cô Khoa Công nghệ Thông tin đã tận tình giảng dạy các "
        "học phần Lập trình Hướng đối tượng, Cơ sở Dữ liệu, Phát triển Ứng dụng Web, Công nghệ Phần mềm "
        "và An toàn Thông tin — những nền tảng trực tiếp giúp em hoàn thiện kiến trúc bảo mật, toàn vẹn "
        "khảo thí và xử lý dữ liệu của hệ thống EduQuiz AI.",
        indent_first=0.8,
        space_after=8,
    )
    ox.add_body_para(
        doc,
        "Đặc biệt, em xin trân trọng cảm ơn Thầy Trịnh Trần Thạch Trúc, giảng viên hướng dẫn trực tiếp, "
        "đã định hướng đề tài sát với thực tiễn khảo thí đại học, góp ý chi tiết về mô hình Human-in-the-loop, "
        "cơ chế chống gian lận phòng thi và phương pháp kiểm chứng thực nghiệm nghiêm ngặt.",
        indent_first=0.8,
        space_after=8,
    )
    ox.add_body_para(
        doc,
        "Cuối cùng, em xin cảm ơn gia đình và bạn bè đã luôn động viên, hỗ trợ điều kiện học tập và thử nghiệm "
        "để em hoàn thành báo cáo đồ án này.",
        indent_first=0.8,
        space_after=12,
    )

    # 3. MỤC LỤC (Container paragraph populated later)
    ox.add_front_heading(doc, "MỤC LỤC", "_Toc_MucLuc", page_break_before=True)
    builder.toc_container_idx = len(doc.paragraphs) - 1
    p_toc_anchor = doc.add_paragraph()
    p_toc_anchor.paragraph_format.space_after = Pt(0)
    builder.toc_insert_marker = p_toc_anchor

    # 4. DANH MỤC HÌNH ẢNH & SƠ ĐỒ
    ox.add_front_heading(doc, "DANH MỤC HÌNH ẢNH & SƠ ĐỒ", "_Toc_DM_Hinh", page_break_before=True)
    builder.toc_items.append((1, "DANH MỤC HÌNH ẢNH & SƠ ĐỒ", "_Toc_DM_Hinh"))
    p_lof_anchor = doc.add_paragraph()
    p_lof_anchor.paragraph_format.space_after = Pt(0)
    builder.lof_insert_marker = p_lof_anchor

    # 5. DANH MỤC BẢNG BIỂU
    ox.add_front_heading(doc, "DANH MỤC BẢNG BIỂU", "_Toc_DM_Bang", page_break_before=True)
    builder.toc_items.append((1, "DANH MỤC BẢNG BIỂU", "_Toc_DM_Bang"))
    p_lot_anchor = doc.add_paragraph()
    p_lot_anchor.paragraph_format.space_after = Pt(0)
    builder.lot_insert_marker = p_lot_anchor

    # 6. DANH MỤC TỪ VIẾT TẮT
    ox.add_front_heading(doc, "DANH MỤC TỪ VIẾT TẮT", "_Toc_DM_VietTat", page_break_before=True)
    builder.toc_items.append((1, "DANH MỤC TỪ VIẾT TẮT", "_Toc_DM_VietTat"))
    ox.add_body_para(
        doc,
        "Bảng dưới đây tổng hợp các thuật ngữ và từ viết tắt kỹ thuật được sử dụng xuyên suốt trong "
        "báo cáo kiến trúc và triển khai hệ thống EduQuiz AI.",
        space_after=6,
    )
    builder.add_table(
        caption="Bảng 0.1: Danh mục từ viết tắt và thuật ngữ kỹ thuật sử dụng trong báo cáo",
        bm_name="_Lot_Bang_0_1",
        headers=["Từ viết tắt", "Thuật ngữ đầy đủ", "Ý nghĩa tiếng Việt", "Ngữ cảnh trong đề tài"],
        rows=[
            ["RBAC", "Role-Based Access Control", "Kiểm soát truy cập theo vai trò", "Phân quyền `ROLE_ADMIN`, `ROLE_TEACHER`, `ROLE_STUDENT` trong `SecurityConfig`."],
            ["IDOR", "Insecure Direct Object Reference", "Tham chiếu đối tượng trực tiếp không an toàn", "Kiểm tra quyền sở hữu bản ghi theo `teacherId`/`studentId` tại Service."],
            ["CSRF", "Cross-Site Request Forgery", "Tấn công giả mạo yêu cầu liên trang", "Bật Spring Security CSRF token cho toàn bộ form HTML và Fetch API."],
            ["XSS", "Cross-Site Scripting", "Tấn công chèn mã độc phía trình khách", "Escape HTML qua `th:text`, dùng `textContent` và chặn Formula Injection CSV."],
            ["DTO", "Data Transfer Object", "Đối tượng truyền tải dữ liệu", "73 lớp DTO tách biệt Entity CSDL với dữ liệu hiển thị (ẩn `isCorrect` khi thi)."],
            ["JPA / ORM", "Jakarta Persistence API / ORM", "Ánh xạ đối tượng – quan hệ", "Ánh xạ 17 Entities sang MySQL 8.0 / H2 thông qua 18 `JpaRepository`."],
            ["ERD", "Entity Relationship Diagram", "Sơ đồ thực thể – liên kết", "Thiết kế chuẩn 3NF 17 bảng dữ liệu chia theo 4 vùng nghiệp vụ."],
            ["LLM", "Large Language Model", "Mô hình ngôn ngữ lớn", "Google Gemini (`gemini-2.5-flash`), Groq, OpenRouter và Ollama (`qwen2.5:3b`)."],
            ["PDFBox / OCR", "Apache PDFBox / OCR", "Trích xuất PDF / Nhận dạng ký tự", "PDFBox 2.0.31 bóc tách text đến 40 trang/lần; chặn PDF scan thuần ảnh."],
            ["BOM", "Byte Order Mark (UTF-8)", "Dấu thứ tự byte đầu tệp UTF-8", "Ghi tiền tố `0xEF 0xBB 0xBF` (`\\uFEFF`) để Excel mở CSV tiếng Việt đúng font."],
            ["AES-GCM", "AES – Galois/Counter Mode", "Chuẩn mã hóa đối xứng có xác thực", "Mã hóa API Key (`enc:v1:...`) trước khi lưu vào bảng `system_settings`."],
            ["BCrypt", "Blowfish Cryptographic Hash", "Thuật toán băm mật khẩu một chiều", "`BCryptPasswordEncoder` bảo vệ `password_hash` trong bảng `users`."],
            ["SSR / MVC", "Server-Side Rendering / MVC", "Kết xuất phía máy chủ", "Spring MVC kết hợp 35 template Thymeleaf và Bootstrap 5.3."],
            ["REST", "Representational State Transfer", "Kiến trúc giao tiếp API qua HTTP", "Các endpoint REST cho Auto-save, Heartbeat, Giám sát live, AI PDF, AI Chat và Ma trận đề."],
            ["DDL / DML", "Data Definition / Manipulation", "Ngôn ngữ định nghĩa / thao tác SQL", "Chuỗi migration tiến–lùi `V2–V9` tương thích MySQL 8.0 InnoDB `utf8mb4`."],
        ],
        col_widths_dxa=[1400, 2250, 2321, 3100],
        font_size_pt=9.6,
        center_cols={0},
        cell_pad_v=42,
    )


def build_chapter_1(builder):
    doc = builder.doc
    builder.add_h1("CHƯƠNG I: TỔNG QUAN ĐỀ TÀI", "_Toc_Ch_I", page_break_before=False)

    builder.add_h2("1.1 Đặt vấn đề và giải pháp đề xuất", "_Toc_Sec_1_1")
    ox.add_body_para(
        doc,
        "Trong công tác đào tạo bậc đại học, đặc biệt ở nhóm ngành Công nghệ Thông tin có lượng tri thức "
        "cập nhật nhanh và nhiều khái niệm kỹ thuật chuyên sâu, việc biên soạn ngân hàng câu hỏi trắc nghiệm "
        "chất lượng cao từ tài liệu bài giảng, giáo trình PDF tốn rất nhiều thời gian của giảng viên. "
        "Nếu chỉ sử dụng các công cụ chatbot AI rời rạc để hỏi đáp văn bản thô, giảng viên phải sao chép thủ công "
        "từng câu hỏi, dễ gặp tình trạng sai định dạng cấu trúc (thiếu đáp án đúng, lệch mức độ khó), thiếu "
        "gắn kết với cây phân cấp Môn học – Chương mục và không có bước kiểm duyệt trước khi lưu trữ.",
        indent_first=0.8,
    )
    ox.add_body_para(
        doc,
        "Bên cạnh bài toán số hóa học liệu, công tác tổ chức thi trắc nghiệm trực tuyến cũng đối mặt với nhiều "
        "rủi ro kỹ thuật: thí sinh sao chép bài do dùng chung một thứ tự câu hỏi và đáp án, chuyển sang tab "
        "trình duyệt hoặc gọi công cụ AI bên ngoài để tìm đáp án trong giờ thi, xung đột đồng thời (race condition) "
        "khi thí sinh nhấn bắt đầu/nộp bài nhiều lần, sai số điểm thập phân khi chia đều thang 10.00, cũng như "
        "tình trạng truy vấn `N+1` gây chậm khi tổng hợp phổ điểm trên lớp học phần đông sinh viên. "
        "Hệ thống **EduQuiz AI** được xây dựng nhằm giải quyết đồng bộ các vấn đề trên trong một nền tảng thống nhất.",
        indent_first=0.8,
    )

    builder.add_table(
        caption="Bảng 1.1: Đối chiếu bài toán thực tế, giải pháp EduQuiz AI và thành phần mã nguồn phụ trách",
        bm_name="_Lot_Bang_1_1",
        headers=["STT", "Bài toán thực tế trong khảo thí đại học", "Giải pháp kỹ thuật trong EduQuiz AI", "Thành phần mã nguồn phụ trách"],
        rows=[
            ["1", "Soạn câu hỏi từ PDF thủ công tốn nhiều giờ; chatbot rời rạc dễ sai JSON và thiếu kiểm duyệt.", "Pipeline PDFBox (<=40 trang) + chunk thích ứng + `repairJsonArray()` + duyệt Human-in-the-loop trước khi lưu.", "`PdfExtractorServiceImpl`, `GeminiAiServiceImpl`, `AiQuestionBankServiceImpl`, `ai-generator.html`"],
            ["2", "Gian lận do trùng đề, thuộc đáp án `A/B/C/D`, chuyển tab tra cứu hoặc hỏi AI trong giờ thi.", "Sinh `1–10` mã đề (`101..110`), đảo đáp án theo `(attemptId, questionId)`, Giám sát live 5s & Thu bài cưỡng bức, chặn AI `403`.", "`ExamServiceImpl`, `ExamProctoringServiceImpl`, `TeacherExamProctoringController`, `monitor.html`, `take.html`"],
            ["3", "Xung đột tạo nhiều lượt thi, sai số làm tròn chia 10 điểm và mất lịch sử khi sửa câu đã thi.", "Khóa bi quan `PESSIMISTIC_WRITE` + `uk_attempt_exam_student_lock`, chia `BigDecimal = 10.00`, khóa sửa/xóa + 3 cột Snapshot.", "`ExamAttemptRepository`, `QuestionServiceImpl`, `AttemptAnswer`, `ExamServiceImpl.distributePointsEvenly()`"],
            ["4", "Thống kê lớp đông chậm do `N+1` queries; thiếu phân tích lỗ hổng theo Chương và Độ khó.", "Batch fetch `findByAttempt_IdIn` & `findByVariant_IdIn`, tính `ChapterErrorStatDTO` + `DifficultyErrorStatDTO`, CSV UTF-8 BOM.", "`ExamStatisticsServiceImpl`, `TeacherExamStatisticsController`, `teacher/exams/results.html`"],
            ["5", "Khó tái sử dụng học liệu giữa giảng viên cùng bộ môn nhưng vẫn phải cô lập quyền sở hữu.", "Cờ `is_shared` (`V8`) với tab `SHARED`, cho phép xem/nhân bản về kho riêng (`cloneToSubjectChapter`) và khóa IDOR sửa/xóa.", "`QuestionSpecification`, `QuestionServiceImpl`, `TeacherQuestionController`, `teacher/question/list.html`"],
            ["6", "Sinh viên thiếu không gian chủ động tự tạo đề ôn tập theo chương mà không làm lộ đề đang mở.", "Phân hệ Tự luyện tập (`V9`) với 3 bảng `practice_sessions*` tách biệt `exam_attempts`, tự loại trừ câu thuộc đề `PUBLISHED`.", "`PracticeQuestionRepository`, `StudentPracticeServiceImpl`, `StudentPracticeController`, `student/practice/*`"],
        ],
        col_widths_dxa=[680, 2450, 3241, 2700],
        font_size_pt=9.6,
        center_cols={0},
        cell_pad_v=36,
    )

    builder.add_h2("1.2 Mục tiêu và phạm vi đề tài", "_Toc_Sec_1_2")
    ox.add_body_para(
        doc,
        "Mục tiêu tổng quát của đồ án là xây dựng hoàn chỉnh một ứng dụng web khảo thí trực tuyến tích hợp "
        "Trí tuệ nhân tạo trên nền Spring Boot 3.3.5, đáp ứng đồng thời năm trụ cột nghiệp vụ: (1) Quản trị và bảo mật hệ thống; "
        "(2) Chia sẻ ngân hàng câu hỏi có kiểm soát; (3) Số hóa PDF bằng AI; (4) Tổ chức thi chống gian lận & giám sát trực tiếp; và "
        "(5) Phân tích năng lực đa chiều kết hợp tự luyện tập. Hệ thống được hoàn thiện qua chuỗi nâng cấp `V2–V9` và kiểm chứng bởi 32 bộ kiểm thử (`304/304` PASS).",
        indent_first=0.8,
        space_after=4,
    )

    builder.add_table(
        caption="Bảng 1.2: Tổng hợp phạm vi chức năng hoàn thành (V2–V9) và giới hạn đề tài",
        bm_name="_Lot_Bang_1_2",
        headers=["Nhóm phạm vi", "Trạng thái", "Chi tiết các hạng mục thực hiện / Giới hạn đã xác định"],
        rows=[
            ["Trụ cột 1: Quản trị & Bảo mật hệ thống", "Hoàn thành 100%", "RBAC 3 vai trò (`ADMIN`, `TEACHER`, `STUDENT`), khóa `LOCKED`, import CSV, khóa `/h2-console/**`, CSRF toàn cục, AES-256-GCM (`V4`), chống IDOR."],
            ["Trụ cột 2: Ngân hàng câu hỏi & Chia sẻ (`V2, V8`)", "Hoàn thành 100%", "Môn học & Chương mục, 3 dạng câu (`SINGLE_CHOICE`, `MULTIPLE_CHOICE`, `TRUE_FALSE`), lọc Specification, Kho `is_shared`, Clone và khóa sửa/xóa."],
            ["Trụ cột 3: Số hóa PDF & Trợ lý AI Đa Provider", "Hoàn thành 100%", "Apache PDFBox (<=40 trang), Chunking (`6.000` Ollama / `12.000` Cloud), JSON Repair, Human-in-the-loop Preview, chuyển nóng Gemini/Groq/OpenRouter/Ollama."],
            ["Trụ cột 4: Thi trực tuyến, Đa mã đề & Giám sát Live", "Hoàn thành 100%", "Sinh `1–10` mã đề (`101..110`), đảo câu/đáp án theo seed, Auto-save + Snapshot, Giám sát trực tiếp 5s + Heartbeat 6s + Thu bài cưỡng bức (`TIMEOUT`), chặn AI `403`."],
            ["Trụ cột 5: Phân tích năng lực & Tự luyện (`V9`)", "Hoàn thành 100%", "Phổ điểm 5 khoảng, tỷ lệ sai Chương/Độ khó không `N+1`, CSV UTF-8 BOM, Bản đồ năng lực, Sổ tay câu sai, AI điểm yếu & Tự luyện cô lập `PUBLISHED`."],
            ["Ngoài phạm vi hiện tại (Giới hạn biết trước)", "Ghi nhận rõ", "Chưa tích hợp OCR (Tesseract) cho PDF scan thuần ảnh; giám sát live dùng HTTP polling 5s/6s thay vì WebSocket/Camera hai chiều; chưa chạy live MySQL 8.0/Gemini Cloud."],
        ],
        col_widths_dxa=[2350, 1400, 5321],
        font_size_pt=9.6,
        center_cols={1},
        cell_pad_v=36,
    )


def build_chapter_2(builder):
    doc = builder.doc
    builder.add_h1("CHƯƠNG II: PHÂN TÍCH VÀ ĐẶC TẢ YÊU CẦU", "_Toc_Ch_II", page_break_before=True)

    builder.add_h2("2.1 Mô hình tác nhân và sơ đồ Use Case tổng quát", "_Toc_Sec_2_1")
    ox.add_body_para(
        doc,
        "Hệ thống EduQuiz AI xác định 3 nhóm tác nhân người dùng nội bộ (`ADMIN`, `TEACHER`, `STUDENT`) "
        "tương tác qua giao diện web Spring MVC/Thymeleaf và 1 nhóm tác nhân dịch vụ ngoài là các nhà cung cấp "
        "mô hình ngôn ngữ lớn (AI Providers gồm Google Gemini, Groq, OpenRouter và Ollama Local). Mỗi tác nhân "
        "được cô lập không gian chức năng và dữ liệu ngay từ lớp `SecurityFilterChain` đến kiểm tra sở hữu tại Service.",
        indent_first=0.8,
    )
    builder.add_figure(
        img_path=os.path.join(ASSETS_DIR, "fig_2_1_usecase_overview.png"),
        caption="Hình 2.1: Sơ đồ tổng quan tác nhân và các phân hệ nghiệp vụ của EduQuiz AI",
        bm_name="_Lof_Hinh_2_1",
        max_width_cm=15.0,
        max_height_cm=8.8,
    )
    ox.add_bullet(doc, "Quản trị tài khoản (`LOCKED`, CSV), cấu hình AI động (`AES-256-GCM`) và đóng đề khẩn cấp.", bold_prefix="Quản trị viên (`ROLE_ADMIN`): ")
    ox.add_bullet(doc, "Quản lý Môn/Chương, Ngân hàng & Kho dùng chung (`V8`), số hóa PDF AI, Ma trận/Đa mã đề (`V7`), Giám sát phòng thi live & Thống kê.", bold_prefix="Giảng viên (`ROLE_TEACHER`): ")
    ox.add_bullet(doc, "Làm bài phòng thi độc lập (`take.html`), Auto-save, xem giải thích, Sổ tay câu sai và Tự luyện (`V9`).", bold_prefix="Sinh viên (`ROLE_STUDENT`): ")
    ox.add_bullet(doc, "Suy luận sinh JSON câu hỏi và hỏi đáp AI thông qua Gateway hợp nhất hỗ trợ Gemini, Groq, OpenRouter và Ollama.", bold_prefix="AI Providers (Dịch vụ ngoài): ")

    builder.add_h2("2.2 Đặc tả yêu cầu chức năng theo vai trò", "_Toc_Sec_2_2", page_break_before=True)
    ox.add_body_para(
        doc,
        "Các yêu cầu chức năng của hệ thống được đặc tả chi tiết theo từng phân hệ vai trò ở ba bảng dưới đây, "
        "phản ánh chính xác các luồng xử lý và ràng buộc đã được hiện thực trong mã nguồn.",
        indent_first=0.8,
    )

    builder.add_table(
        caption="Bảng 2.1: Đặc tả yêu cầu chức năng phân hệ Giảng viên và Số hóa PDF bằng AI",
        bm_name="_Lot_Bang_2_1",
        headers=["Mã UC", "Tên chức năng", "Mô tả nghiệp vụ & Ràng buộc kiểm soát"],
        rows=[
            ["UC-GV-01", "Quản lý Môn học & Chương mục", "Tạo/sửa/xóa Môn học (`subject_code` duy nhất) và Chương học (`uk_subject_chapter_number`). Chặn chuyển chương đã có câu hỏi sang môn khác để giữ bất biến `Question.subject == Chapter.subject`."],
            ["UC-GV-02", "Quản lý Ngân hàng Câu hỏi (`MINE`)", "Tạo/sửa/xóa/nhân bản câu hỏi thuộc 3 loại và 3 độ khó. Cấm sửa câu đã có bài làm (`AttemptAnswer > 0`) hoặc thuộc đề `PUBLISHED`/`CLOSED`; cấm xóa câu đang nằm trong đề chuẩn hoặc mã đề."],
            ["UC-GV-03", "Kho dùng chung & Clone (`V8`)", "Bật/tắt `is_shared` cho câu của mình. Tab `SHARED` cho phép giảng viên khác xem chi tiết câu đang `isActive=true`, tái sử dụng khi tạo đề hoặc nhân bản về Môn/Chương riêng (`clone-to-bank`)."],
            ["UC-GV-04", "Số hóa PDF bằng AI (Human-in-the-loop)", "Tải PDF (<=20MB), chọn khoảng trang (<=40 trang), số câu (1–20), loại câu và độ khó. Nhận danh sách `AiQuestionPreviewDTO` để sửa nội dung, đáp án và tick duyệt trước khi gọi `/api/teacher/ai/save`."],
            ["UC-GV-05", "Tạo đề Ma trận & Đa mã đề (`V6, V7`)", "Thiết lập thời lượng, khung giờ, `shuffleQuestions`, `shuffleOptions`. Bốc thủ công hoặc sinh `1–10` mã đề (`101..110`) qua `/variants-generate`, ưu tiên giảm trùng lặp câu giữa các mã và chia điểm `BigDecimal = 10.00`."],
            ["UC-GV-06", "Giám sát Live & Thống kê đa chiều", "Theo dõi live 5s tiến độ trả lời, cảnh báo rời tab tại `/monitor`, thu bài cưỡng bức (`force-submit` / quá giờ); xem 4 biểu đồ Chart.js & xuất CSV UTF-8 BOM."],
        ],
        col_widths_dxa=[1150, 2350, 5571],
        font_size_pt=9.8,
        center_cols={0},
        cell_pad_v=42,
    )

    builder.add_table(
        caption="Bảng 2.2: Đặc tả yêu cầu chức năng phân hệ Sinh viên (Thi chính thức & Tự luyện tập)",
        bm_name="_Lot_Bang_2_2",
        headers=["Mã UC", "Tên chức năng", "Mô tả nghiệp vụ & Ràng buộc kiểm soát"],
        rows=[
            ["UC-SV-01", "Tra cứu & Vào phòng thi", "Xem các đề `PUBLISHED` trong khung giờ hiệu lực. Mỗi sinh viên chỉ được tạo tối đa 1 `ExamAttempt` cho mỗi đề thi nhờ khóa bi quan trên `User` và `uk_attempt_exam_student_lock`."],
            ["UC-SV-02", "Làm bài thi trực tuyến & Auto-save", "Nhận đề theo mã đề phân bổ Round-Robin, thứ tự câu và đáp án xáo trộn cố định theo seed khi F5. Lưu từng câu qua `POST /answers` với `deadline + 10s` buffer; không hiển thị đáp án hay Trợ lý AI."],
            ["UC-SV-03", "Giám sát, Heartbeat & Tự nộp khi thu bài", "Client gửi `TAB_HIDDEN`/`WINDOW_BLUR` về `POST /violations`; đồng bộ `GET /status` mỗi 6s. Khi hết giờ hoặc bị thu bài cưỡng bức (`TIMEOUT`), chuyển thẳng sang `/result`."],
            ["UC-SV-04", "Xem kết quả, giải thích & Luyện điểm yếu AI", "Sau khi `SUBMITTED`/`TIMEOUT`, xem điểm thang 10, đáp án đúng, giải thích từng câu và gọi `POST /ai-practice` sinh 3–5 câu luyện lại lỗ hổng kiến thức (hoặc câu nâng cao nếu đạt 100%)."],
            ["UC-SV-05", "Sổ tay câu sai & Bản đồ năng lực", "Tổng hợp các câu làm sai/bỏ trống để ôn bằng 3 chế độ (Danh sách, Flashcard, Self-drill); theo dõi xu hướng điểm và mức độ thành thạo theo Chương/Độ khó trên `/student/analytics`."],
            ["UC-SV-06", "Tự tạo đề luyện tập (`V9`)", "Chọn Môn, nhiều Chương, Độ khó và 1–50 câu trên `/student/practice`. Hệ thống loại trừ toàn bộ câu thuộc đề `PUBLISHED` và khóa mọi route luyện tập nếu sinh viên đang có lượt thi `IN_PROGRESS`."],
        ],
        col_widths_dxa=[1150, 2350, 5571],
        font_size_pt=9.8,
        center_cols={0},
        cell_pad_v=42,
    )

    builder.add_table(
        caption="Bảng 2.3: Đặc tả yêu cầu chức năng phân hệ Quản trị viên và Trợ lý AI toàn cục",
        bm_name="_Lot_Bang_2_3",
        headers=["Mã UC", "Tên chức năng", "Mô tả nghiệp vụ & Ràng buộc kiểm soát"],
        rows=[
            ["UC-QT-01", "Bảng điều khiển & Quản lý tài khoản", "Xem KPI toàn hệ thống; tạo/sửa tài khoản, đặt lại mật khẩu, khóa/mở khóa (`ACTIVE`/`LOCKED`, chặn tự khóa chính mình) và import hàng loạt tài khoản từ file CSV theo mẫu tải sẵn."],
            ["UC-QT-02", "Giám sát Live & Đóng đề khẩn cấp", "Theo dõi danh sách tất cả đề thi trên `/admin/exams`, truy cập phòng giám sát live (`/monitor`) hoặc phổ điểm bất kỳ đề nào và đóng khẩn cấp đề `PUBLISHED` sang `CLOSED`."],
            ["UC-QT-03", "Cấu hình Multi-AI Provider động", "Chọn preset `GEMINI`, `GROQ`, `OPENROUTER`, `OLLAMA`; tự lấy danh sách model qua `/api/admin/settings/ai/models`, kiểm tra kết nối trực tiếp, lưu API Key mã hóa `AES-256-GCM` vào `system_settings`."],
            ["UC-AI-01", "Trợ lý EduQuiz AI nổi theo vai trò", "Hiển thị `#aiFloatingWidget` trên layout chung theo ngữ cảnh vai trò (`AiAssistantServiceImpl`). Bị loại bỏ khỏi DOM `take.html` và bị chặn `HTTP 403` tại API nếu sinh viên đang thi."],
        ],
        col_widths_dxa=[1150, 2350, 5571],
        font_size_pt=9.8,
        center_cols={0},
        cell_pad_v=42,
    )

    builder.add_h2("2.3 Luồng nghiệp vụ trọng tâm và yêu cầu phi chức năng", "_Toc_Sec_2_3")
    ox.add_body_para(
        doc,
        "Hai quy trình nghiệp vụ đóng vai trò xương sống trong EduQuiz AI là luồng **Số hóa PDF theo mô hình Human-in-the-loop** "
        "(giúp biến đổi học liệu thô thành câu hỏi có cấu trúc chuẩn nhưng vẫn bảo đảm quyền kiểm soát chuyên môn của giảng viên) "
        "và luồng **Vòng đời đề thi – Phòng thi trực tuyến** (bảo vệ công bằng, đồng bộ trạng thái và chống mất dữ liệu bài làm).",
        indent_first=0.8,
    )
    builder.add_figure(
        img_path=os.path.join(ASSETS_DIR, "fig_2_2_pdf_ai_sequence.png"),
        caption="Hình 2.2: Sơ đồ tuần tự luồng Số hóa PDF bằng AI theo mô hình Human-in-the-loop",
        bm_name="_Lof_Hinh_2_2",
        max_width_cm=14.6,
        max_height_cm=7.3,
    )
    builder.add_figure(
        img_path=os.path.join(ASSETS_DIR, "fig_2_3_exam_lifecycle.png"),
        caption="Hình 2.3: Vòng đời đề thi (DRAFT -> PUBLISHED -> CLOSED) và Phòng thi trực tuyến",
        bm_name="_Lof_Hinh_2_3",
        max_width_cm=14.6,
        max_height_cm=7.3,
    )

    builder.add_table(
        caption="Bảng 2.4: Đặc tả các yêu cầu phi chức năng của hệ thống EduQuiz AI",
        bm_name="_Lot_Bang_2_4",
        headers=["Nhóm yêu cầu", "Tiêu chí kỹ thuật", "Biện pháp hiện thực & Ngưỡng kiểm chứng trong dự án"],
        rows=[
            ["Bảo mật & Chống gian lận", "Xác thực, CSRF, IDOR, Secret & Khóa AI khi thi", "BCrypt password hash; CSRF token trên mọi POST/DELETE; từ chối user `LOCKED`; khóa `/h2-console/**`; mã hóa API Key `AES-256-GCM`; kiểm tra ownership ở tất cả Service; chặn `HTTP 403` AI Chat và `/student/practice/**` khi đang thi."],
            ["Toàn vẹn dữ liệu & Chấm điểm Server-side", "ACID, Pessimistic Lock, BigDecimal & Snapshot", "Mọi chấm điểm thực hiện phía server bằng `BigDecimal` tổng chuẩn `10.00`; khóa `PESSIMISTIC_WRITE` khi bắt đầu, ghi vi phạm và nộp bài; lưu 3 cột Snapshot Audit trên `attempt_answers` và cấm sửa câu đã thi."],
            ["Hiệu năng & Khử N+1 Queries", "Batch Fetch & Chunking thích ứng", "Dùng `findByAttempt_IdIn`, `findByVariant_IdInOrderByQuestionOrderAsc`, `countDistinctAnsweredQuestionsByAttemptIds` & `findByAttempt_IdInOrderByOccurredAtDesc`; chunk `6.000` ký tự cho Ollama local."],
            ["Khả năng tương thích & Bảo trì", "H2 / MySQL 8.0 Dual-Profile & Migration Rollback", "Chạy zero-config trên H2 `MODE=MySQL` hoặc triển khai MySQL 8.0 `InnoDB utf8mb4`; cung cấp đủ 8 cặp script tiến/lùi `V2–V9` kiểm tra tự động qua `MigrationScriptsLintTests` và 32 suite (`304/304` PASS)."],
        ],
        col_widths_dxa=[1900, 2200, 4971],
        font_size_pt=9.8,
        cell_pad_v=42,
    )


def build_chapter_3(builder):
    doc = builder.doc
    builder.add_h1("CHƯƠNG III: KIẾN TRÚC CÔNG NGHỆ VÀ THIẾT KẾ HỆ THỐNG", "_Toc_Ch_III", page_break_before=True)

    builder.add_h2("3.1 Kiến trúc tổng thể và Tech Stack", "_Toc_Sec_3_1")
    ox.add_body_para(
        doc,
        "EduQuiz AI được thiết kế theo kiến trúc phân tầng chuẩn **Spring Boot 3.3.5** (Presentation – Security/Controller – "
        "Business Service – Data Access/External Gateway) trên nền ngôn ngữ **Java 21**. Giao diện kết xuất phía máy chủ bằng "
        "Thymeleaf kết hợp Bootstrap 5.3 theo hệ thống thiết kế Swiss Editorial (`DESIGN.md`, `app.css`), đi cùng Vanilla JavaScript "
        "(Fetch API) cho các tác vụ phản hồi tức thời như Auto-save, ghi nhận vi phạm phòng thi, kiểm duyệt câu hỏi AI và vẽ biểu đồ "
        "tương tác với Chart.js 4.4.4.",
        indent_first=0.8,
    )
    builder.add_table(
        caption="Bảng 3.1: Hệ sinh thái công nghệ (Tech Stack) và vai trò từng thư viện trong pom.xml",
        bm_name="_Lot_Bang_3_1",
        headers=["Thành phần / Thư viện", "Phiên bản", "Vai trò & Giải pháp kỹ thuật trong EduQuiz AI"],
        rows=[
            ["Java LTS (Runtime JDK)", "Target 21 (JDK 22.0.2)", "Hỗ trợ `record`, `switch` expression, text blocks và tối ưu hiệu năng cho xử lý JSON/JPA."],
            ["Spring Boot Web & MVC", "3.3.5", "Khung ứng dụng web chính, phục vụ 20 Controllers (15 `@Controller` MVC + 5 `@RestController`)."],
            ["Spring Security 6", "6.x (Boot 3.3.5)", "Xác thực `DaoAuthenticationProvider`, mã hóa BCrypt, RBAC theo URL/Method (`@PreAuthorize`) và CSRF protection."],
            ["Spring Data JPA & Hibernate", "3.3.5 / Hibernate 6", "Ánh xạ 17 JPA Entities, `JpaSpecificationExecutor` (`Question/Exam/UserSpecification`) và khóa `PESSIMISTIC_WRITE`."],
            ["Thymeleaf + Bootstrap 5.3", "Thymeleaf 3 + BS 5.3", "35 template kết hợp `fragments/layout.html` & `monitor.html`; phòng thi `take.html` tách layout độc lập."],
            ["Chart.js", "4.4.4", "Vẽ 4 biểu đồ thống kê phía giảng viên (Phổ điểm, Đạt/Chưa đạt, Chương, Độ khó) và biểu đồ tiến bộ sinh viên."],
            ["Apache PDFBox", "2.0.31", "`PDDocument` và `PDFTextStripper` bóc tách văn bản PDF chính xác theo dải trang và kiểm tra tài liệu mã hóa/scan."],
            ["Jackson Databind & RestClient", "Boot 3.3.5", "Giao tiếp HTTP byte-level với Gemini/OpenAI-compatible API và phân tích `AiQuestionPreviewDTO`."],
            ["MySQL Connector/J & H2", "MySQL 8.0+ / H2", "Vận hành linh hoạt cả MySQL 8.0 `InnoDB utf8mb4` lẫn H2 `MODE=MySQL` phục vụ phát triển và kiểm thử."],
            ["JUnit 5, Mockito, Spring Test", "Boot Starter Test", "Thực thi 32 bộ kiểm thử (`304/304` PASS) gồm Unit Test, MockMvc Security, Live Proctoring, Repository Test và Migration Lint."],
        ],
        col_widths_dxa=[2650, 1750, 4671],
        font_size_pt=10.5,
        center_cols={1},
    )
    builder.add_figure(
        img_path=os.path.join(ASSETS_DIR, "fig_3_1_layered_architecture.png"),
        caption="Hình 3.1: Kiến trúc phân tầng Spring Boot 3.3.5 của hệ thống EduQuiz AI",
        bm_name="_Lof_Hinh_3_1",
        max_width_cm=15.4,
        max_height_cm=11.0,
    )

    builder.add_h2("3.2 Pipeline Số hóa tài liệu PDF và Điều phối Đa nhà cung cấp AI", "_Toc_Sec_3_2")
    ox.add_body_para(
        doc,
        "Pipeline số hóa học liệu PDF được tổ chức thành bốn bước xử lý độc lập nhằm đảm bảo tính ổn định trước "
        "biến động phản hồi của mô hình ngôn ngữ lớn:",
        indent_first=0.8,
    )
    ox.add_bullet(
        doc,
        "`PdfExtractorServiceImpl.extractText()` kiểm tra tệp không rỗng, đuôi `.pdf`, từ chối PDF mã hóa mật khẩu "
        "(`document.isEncrypted()`), giới hạn dải trang tối đa `pdf.extract.max-pages` (mặc định `40` trang/lần), "
        "loại bỏ ký tự điều khiển ASCII (`0x00–0x1F` ngoại trừ ký tự trắng) và phát hiện PDF scan ít ký tự "
        "(`MIN_TEXT_LENGTH = 50` hoặc trung bình dưới `20` ký tự/trang khi trích từ 3 trang trở lên).",
        bold_prefix="1. Trích xuất & Kiểm định đầu vào PDFBox: ",
    )
    ox.add_bullet(
        doc,
        "`GeminiAiServiceImpl.generateQuestions()` đọc provider hiện hành để chọn ngưỡng chia đoạn thích ứng: "
        "`6.000` ký tự/chunk cho Ollama local (tránh tràn ngữ cảnh 4K trên mô hình 3B) và `12.000` ký tự/chunk cho Cloud API. "
        "Số câu hỏi được phân bổ theo tỷ lệ độ dài (`allocateQuotaByChunkLength()`), khử trùng lặp qua tập `seenContents` "
        "và chạy tối đa `2` lượt bù (`MAX_BACKFILL_CALLS = 2`) nếu chunk trước trả thiếu số lượng.",
        bold_prefix="2. Chunking thích ứng & Phân bổ Quota: ",
    )
    ox.add_bullet(
        doc,
        "`GeminiConfig.executeGenerateContent()` và `executeOpenAiChatCompletion()` gọi `RestClient.exchange(...)` "
        "để đọc trực tiếp mảng byte thô UTF-8 (có giải nén GZIP nếu cần), khắc phục triệt để ngoại lệ "
        "`UnknownContentTypeException` khi server trả về `Content-Type: application/octet-stream`. Với chuỗi JSON trả về, "
        "`cleanJsonContainer()` bóc khung Markdown, `repairJsonArray()` cắt bỏ đối tượng bị cụt ở cuối mảng khi hết token, "
        "hỗ trợ unwrap object `{\"questions\": [...]}` và tự retry tối đa 1 lần (`MAX_PARSE_RETRIES = 1`) với prompt nhắc sửa cú pháp.",
        bold_prefix="3. Giao tiếp Byte-level & Sửa lỗi JSON: ",
    )
    ox.add_bullet(
        doc,
        "`AiConfigServiceImpl` phân giải cấu hình theo thứ tự ưu tiên: CSDL (`system_settings`) → Biến môi trường "
        "`GEMINI_API_KEY` → File `.env` và `application.properties`. Mọi API Key lưu xuống DB được mã hóa `AES/GCM/NoPadding` "
        "(tiền tố `enc:v1:`) kèm kiểm tra fail-fast ở `@PostConstruct` nếu chạy profile ngoài `dev`/`h2`/`test` mà thiếu `AI_ENCRYPTION_SECRET`. "
        "Quản trị viên chuyển đổi tức thời giữa Google Gemini (có fallback HTTP 503 sang `gemini-2.5-flash-lite`), Groq, "
        "OpenRouter và Ollama Local trên `/admin/settings` mà không cần khởi động lại ứng dụng.",
        bold_prefix="4. Điều phối Đa Provider & Mã hóa AES-GCM: ",
    )
    builder.add_figure(
        img_path=os.path.join(ASSETS_DIR, "fig_3_2_multi_ai_gateway.png"),
        caption="Hình 3.2: Sơ đồ điều phối Đa nhà cung cấp AI và cơ chế cấu hình động AES-GCM",
        bm_name="_Lof_Hinh_3_2",
        max_width_cm=15.4,
        max_height_cm=9.5,
    )
    ox.add_body_para(
        doc,
        "Nhờ kết hợp chuẩn hóa prompt khảo thí (bắt buộc đúng số phương án theo `QuestionType` và kèm trường `explanation` sư phạm), "
        "chỉ những câu hỏi vượt qua kiểm tra cấu trúc và không trùng nội dung mới được đưa sang danh sách `AiQuestionPreviewDTO` "
        "để giảng viên duyệt trước khi lưu.",
        indent_first=0.8,
    )

    builder.add_h2("3.3 Thiết kế Cơ sở dữ liệu 17 bảng và Hợp đồng Endpoints", "_Toc_Sec_3_3")
    ox.add_body_para(
        doc,
        "Lược đồ cơ sở dữ liệu của EduQuiz AI gồm **17 bảng** đạt chuẩn 3NF, ánh xạ 1-1 với 17 JPA Entities trong package "
        "`com.exam.aiquiz.entity`. Các bảng được tổ chức thành 4 vùng dữ liệu rõ ràng: vùng lõi người dùng & học phần, "
        "vùng ngân hàng câu hỏi & chia sẻ, vùng tổ chức thi đa mã đề & giám sát, và vùng tự luyện tập cùng cấu hình động.",
        indent_first=0.8,
    )
    builder.add_figure(
        img_path=os.path.join(ASSETS_DIR, "fig_3_3_erd_17_tables.png"),
        caption="Hình 3.3: Sơ đồ ERD tổng thể 17 bảng cơ sở dữ liệu của hệ thống EduQuiz AI",
        bm_name="_Lof_Hinh_3_3",
        max_width_cm=15.6,
        max_height_cm=11.5,
    )

    builder.add_table(
        caption="Bảng 3.2: Đặc tả chi tiết 17 bảng dữ liệu của hệ thống EduQuiz AI",
        bm_name="_Lot_Bang_3_2",
        headers=["STT", "Tên bảng", "Khóa chính / Khóa ngoại", "Ràng buộc UNIQUE & Mục đích nghiệp vụ"],
        rows=[
            ["1", "`roles`", "PK: `id`", "`UNIQUE(name)` — Lưu 3 vai trò `ROLE_ADMIN`, `ROLE_TEACHER`, `ROLE_STUDENT`."],
            ["2", "`users`", "PK: `id`; FK: `role_id`", "`UNIQUE(username)`, `UNIQUE(email)` — Tài khoản, `password_hash` BCrypt, trạng thái `ACTIVE`/`LOCKED`."],
            ["3", "`subjects`", "PK: `id`; FK: `teacher_id`", "`UNIQUE(subject_code)` — Danh mục môn học thuộc giảng viên phụ trách."],
            ["4", "`chapters`", "PK: `id`; FK: `subject_id`", "`uk_subject_chapter_number(subject_id, chapter_number)` — Phân chia chương mục theo môn học."],
            ["5", "`questions`", "PK: `id`; FK: `subject_id`, `chapter_id`, `created_by`", "`@PrePersist`/`@PreUpdate` đồng bộ `subject_id`; lưu loại câu (`V2`), độ khó, giải thích, `is_ai_generated`, `is_active`, `is_shared` (`V8`)."],
            ["6", "`question_options`", "PK: `id`; FK: `question_id`", "Lưu các phương án `A–F` (`OptionLabel`), nội dung và cờ `is_correct`."],
            ["7", "`exams`", "PK: `id`; FK: `subject_id`, `created_by`", "Cấu hình đề thi (`DRAFT`/`PUBLISHED`/`CLOSED`), thời lượng, khung giờ, điểm đạt, `shuffle_questions`, `shuffle_options` (`V6`)."],
            ["8", "`exam_questions`", "PK: `id`; FK: `exam_id`, `question_id`", "`UNIQUE(exam_id, question_id)` — Bộ câu hỏi, thứ tự và thang điểm của đề chuẩn."],
            ["9", "`exam_variants` (`V7`)", "PK: `id`; FK: `exam_id`", "`uk_exam_variant_code(exam_id, variant_code)` — Danh sách mã đề độc lập (`101`, `102`...) của đề thi."],
            ["10", "`exam_variant_questions` (`V7`)", "PK: `id`; FK: `variant_id`, `question_id`", "`uk_variant_question(variant_id, question_id)` — Danh sách câu hỏi, thứ tự và điểm riêng của từng mã đề."],
            ["11", "`exam_attempts`", "PK: `id`; FK: `exam_id`, `variant_id` (`V7`), `student_id`", "`uk_attempt_exam_student_lock(attempt_lock_key)` (`V5`) chống trùng lượt thi; `violation_count`, `status` (`IN_PROGRESS`/`SUBMITTED`/`TIMEOUT`)."],
            ["12", "`exam_attempt_violations` (`V5`)", "PK: `id`; FK: `attempt_id`", "Nhật ký kiểm toán giám sát (`TAB_HIDDEN`, `WINDOW_BLUR`, `TEACHER_FORCE_SUBMIT`, `details`, `occurred_at`)."],
            ["13", "`attempt_answers`", "PK: `id`; FK: `attempt_id`, `question_id`, `selected_option_id`", "`uk_attempt_question_option(attempt_id, question_id, selected_option_id)` (`V3`); lưu 3 cột Snapshot Audit bảo toàn lịch sử chấm điểm."],
            ["14", "`system_settings` (`V4`)", "PK: `setting_key`", "Lưu cấu hình AI động (`GEMINI_API_KEY` mã hóa `enc:v1:...`, `AI_PROVIDER`, `GEMINI_MODEL`, `AI_BASE_URL`)."],
            ["15", "`practice_sessions` (`V9`)", "PK: `id`; FK: `student_id`, `subject_id`", "Lưu phiên tự luyện tập độc lập (`IN_PROGRESS`/`COMPLETED`), tách biệt hoàn toàn với `exam_attempts`."],
            ["16", "`practice_session_questions` (`V9`)", "PK: `id`; FK: `session_id`, `question_id`", "`UNIQUE(session_id, question_order)`, `UNIQUE(session_id, question_id)` — Bộ câu hỏi được bốc cho phiên tự luyện."],
            ["17", "`practice_session_answers` (`V9`)", "PK: `id`; FK: `session_id`, `question_id`, `selected_option_id`", "`uk_practice_answer_session_q_opt` — Lưu phương án sinh viên chọn khi nộp phiên tự luyện."],
        ],
        col_widths_dxa=[550, 2250, 2350, 3921],
        font_size_pt=10.0,
        center_cols={0},
    )

    builder.add_table(
        caption="Bảng 3.3: Danh mục các nhóm Controller và hợp đồng Endpoints chính (20 Controllers)",
        bm_name="_Lot_Bang_3_3",
        headers=["Nhóm Controller", "Loại", "Base Path & Các Endpoint tiêu biểu", "Phân quyền"],
        rows=[
            ["`HomeController`, `AuthController`", "MVC", "`/`, `/home`, `/login`, `/access-denied`", "Public (`permitAll`)"],
            ["`AdminController`, `AdminSettingsController`", "MVC + REST", "`/admin/dashboard`, `/admin/users/**`, `/admin/exams/**`, `/admin/settings`, `POST /api/admin/settings/ai/test`, `/models`", "`ROLE_ADMIN`"],
            ["`TeacherController`, `TeacherSubjectController`, `TeacherChapterController`", "MVC + REST", "`/teacher/dashboard`, `/teacher/subjects/**`, `/teacher/chapters/**`, `GET /teacher/api/chapters`", "`ROLE_TEACHER`"],
            ["`TeacherQuestionController`", "MVC", "`/teacher/questions` (`bankScope=MINE/SHARED`), `/create`, `/{id}/edit`, `/{id}/toggle-share`, `/{id}/clone-to-bank`", "`ROLE_TEACHER`"],
            ["`TeacherAiQuestionController`, `AiGenerationRestController`", "MVC + REST", "`/teacher/ai-generator`, `POST /api/teacher/ai/generate`, `POST /api/teacher/ai/save`", "`ROLE_TEACHER`"],
            ["`TeacherExamController`, `TeacherExamRestController`", "MVC + REST", "`/teacher/exams/**`, `POST /api/teacher/exams/{id}/matrix-generate`, `/variants-generate`, `/manual-questions`", "`ROLE_TEACHER`"],
            ["`TeacherExamProctoringController`", "MVC + REST", "`/teacher/exams/{id}/monitor`, `GET /api/teacher/exams/{id}/proctoring`, `POST .../attempts/{aid}/force-submit`, `/force-submit-expired`", "`TEACHER` / `ADMIN`"],
            ["`TeacherExamStatisticsController`", "MVC", "`/teacher/exams/{id}/results`, `/attempts/{attemptId}`, `/results/export` (CSV UTF-8 BOM)", "`TEACHER` / `ADMIN`"],
            ["`StudentController`, `StudentExamController`", "MVC", "`/student/dashboard`, `/exams`, `/exams/{id}/start`, `/attempts/{id}/take`, `/submit`, `/result`, `/history`, `/mistakes`, `/analytics`", "`ROLE_STUDENT`"],
            ["`ExamAutoSaveRestController`, `StudentAiPracticeRestController`", "REST", "`GET /api/student/attempts/{id}/status`, `POST .../answers`, `/violations`, `POST .../ai-practice`", "`ROLE_STUDENT`"],
            ["`StudentPracticeController` (`V9`)", "MVC + REST", "`/student/practice`, `/api/chapters`, `POST /start`, `/{sid}/take`, `/{sid}/submit`, `/{sid}/result`", "`ROLE_STUDENT`"],
            ["`AiAssistantRestController`", "REST", "`POST /api/ai/assistant/chat` (bị chặn `HTTP 403` nếu sinh viên đang thi `IN_PROGRESS`)", "`isAuthenticated()`"],
        ],
        col_widths_dxa=[2250, 900, 4121, 1800],
        font_size_pt=9.6,
        center_cols={1, 3},
        cell_pad_v=40,
    )

    builder.add_h2("3.4 Kiến trúc Bảo mật, Phân quyền RBAC và Chống IDOR", "_Toc_Sec_3_4")
    ox.add_body_para(
        doc,
        "Kiến trúc bảo mật trong `SecurityConfig` và tầng Service áp dụng nguyên tắc phòng thủ nhiều lớp (Defense in Depth). "
        "Tại lớp HTTP FilterChain, mọi mật khẩu lưu dưới dạng `BCrypt`, tài khoản `UserStatus.LOCKED` bị `CustomUserDetails` "
        "từ chối đăng nhập, `/h2-console/**` bị `denyAll()` mặc định (chỉ mở khi `H2_CONSOLE_ENABLED=true` trên profile `h2`/`dev` "
        "và bắt buộc `ROLE_ADMIN`), đồng thời CSRF Token được kiểm tra trên toàn bộ form và `meta[name='_csrf']` trong các lời gọi Fetch API.",
        indent_first=0.8,
    )
    ox.add_body_para(
        doc,
        "Để phòng chống triệt để lỗ hổng **IDOR** (truy cập trái phép tài nguyên của người dùng khác qua ID trên URL/API), "
        "tất cả phương thức đọc/ghi tại `SubjectServiceImpl`, `ChapterServiceImpl`, `QuestionServiceImpl`, `ExamServiceImpl`, `ExamProctoringServiceImpl`, "
        "`ExamStatisticsServiceImpl`, `StudentExamServiceImpl` và `StudentPracticeServiceImpl` đều đối chiếu khóa ngoại sở hữu "
        "(`teacherId` hoặc `studentId`) trước khi thao tác và ném `AccessDeniedException` (`HTTP 403`) khi vi phạm. "
        "Riêng tại phòng thi trực tuyến (`take.html`), giao diện không kế thừa `fragments/layout.html` nên loại bỏ hoàn toàn "
        "`#aiFloatingWidget` khỏi cây DOM, kết hợp kiểm tra `hasActiveInProgressAttempt()` tại backend API để khóa cả Trợ lý AI lẫn Tự luyện tập.",
        indent_first=0.8,
    )
    builder.add_figure(
        img_path=os.path.join(ASSETS_DIR, "fig_3_4_security_architecture.png"),
        caption="Hình 3.4: Kiến trúc bảo mật đa lớp (RBAC, CSRF, chống IDOR và cô lập phòng thi)",
        bm_name="_Lof_Hinh_3_4",
        max_width_cm=15.4,
        max_height_cm=9.5,
    )

    builder.add_h2("3.5 Thiết kế Cơ chế Chống gian lận đa lớp (V5, V6, V7)", "_Toc_Sec_3_5")
    ox.add_body_para(
        doc,
        "Cơ chế chống gian lận trong phòng thi được thiết kế theo 4 lớp phối hợp giữa dữ liệu và nghiệp vụ:",
        indent_first=0.8,
    )
    ox.add_bullet(
        doc,
        "`ExamServiceImpl.generateVariantsByMatrix()` hỗ trợ sinh **1–10 mã đề** (`101`, `102`, ...). Khi chọn `>= 2` mã, "
        "hệ thống duy trì bộ đếm tần suất sử dụng `usageCountAcrossVariants` để ưu tiên chọn các câu chưa xuất hiện ở các mã trước, "
        "tối thiểu hóa trùng lặp giữa thí sinh ngồi cạnh nhau và cân bằng điểm `10.00` cho từng mã. Khi thí sinh bắt đầu thi, "
        "`startOrResumeExam()` phân bổ mã đề theo vòng `floorMod(existingAttemptsCount, variants.size())`, và `resolveQuestionForSaveAnswer()` "
        "chỉ cho phép lưu đáp án của các câu thuộc đúng `variant_id` đã phát.",
        bold_prefix="Đa mã đề độc lập & Phân bổ Round-Robin (`V7`): ",
    )
    ox.add_bullet(
        doc,
        "Khi bật `shuffle_questions` và `shuffle_options` (`V6`), `buildExamTakeResponseDTO()` xáo trộn câu hỏi theo seed "
        "`attemptId * 31L + 17L` và xáo trộn phương án theo seed `attemptId * 1009L + questionId * 53L` (tự động giữ nguyên thứ tự gốc `Đúng`/`Sai` "
        "cho câu `TRUE_FALSE`). Nhờ hạt giống tất định theo `attemptId`, thí sinh tải lại trang (F5) không bị xáo trộn lại vị trí, trong khi "
        "`saveAnswer()` ghi đồng thời `correct_option_label_snapshot` vào `attempt_answers`.",
        bold_prefix="Đảo đáp án tất định & Snapshot Audit (`V6`): ",
    )
    ox.add_bullet(
        doc,
        "`startOrResumeExam()`, `recordViolation()` và `submitExam()` sử dụng khóa bi quan `@Lock(LockModeType.PESSIMISTIC_WRITE)` "
        "kèm ràng buộc `uk_attempt_exam_student_lock` (`examId:studentId`) để ngăn tạo trùng lượt thi hoặc mất dữ liệu khi thao tác đồng thời. "
        "Trên phòng thi `take.html`, hai sự kiện `visibilitychange` (`TAB_HIDDEN`) và `window.blur` (`WINDOW_BLUR`) được debounce `1500ms` "
        "và ghi lại chi tiết vào bảng `exam_attempt_violations` (`V5`).",
        bold_prefix="Khóa đồng thời & Nhật ký giám sát (`V5`): ",
    )
    ox.add_bullet(
        doc,
        "`ExamProctoringServiceImpl` (không phát sinh bảng DB mới ngoài `V2–V9`) dùng truy vấn gom lô `countDistinctAnsweredQuestionsByAttemptIds()` "
        "và `findByAttempt_IdInOrderByOccurredAtDesc()` để hiển thị tiến độ và log vi phạm mỗi `5` giây trên `monitor.html`. Khi giám thị bấm "
        "thu bài cá nhân hoặc thu toàn bộ lượt quá giờ (`force-submit` / `force-submit-expired`), `StudentExamServiceImpl.forceFinalizeAttempt()` khóa "
        "bi quan `findByIdForUpdate`, chấm điểm `gradeAttempt()`, chuyển `TIMEOUT` và ghi audit `TEACHER_FORCE_SUBMIT`. Ở phía thí sinh, `take.html` "
        "đồng bộ heartbeat `GET /api/student/attempts/{attemptId}/status` mỗi `6` giây và tự chuyển hướng ngay về trang kết quả khi `active=false`.",
        bold_prefix="Giám sát Live 5s & Thu bài Cưỡng bức: ",
    )
    builder.add_figure(
        img_path=os.path.join(ASSETS_DIR, "fig_3_5_anti_cheat_multilayer.png"),
        caption="Hình 3.5: Cơ chế chống gian lận đa lớp trên nền migration V5, V6 và V7",
        bm_name="_Lof_Hinh_3_5",
        max_width_cm=15.4,
        max_height_cm=9.8,
    )

    builder.add_h2("3.6 Thiết kế Kho câu hỏi dùng chung (V8) và Quy tắc Bảo vệ Đề thi", "_Toc_Sec_3_6")
    ox.add_body_para(
        doc,
        "Ở bản nâng cấp `V8`, bảng `questions` bổ sung cột `is_shared` và chỉ mục `idx_question_shared`. "
        "`QuestionSpecification.filter()` xử lý rành mạch hai ngữ cảnh: tab `MINE` giới hạn nghiêm ngặt `createdBy.id == teacherId`, "
        "trong khi tab `SHARED` chỉ hiển thị các câu `isShared = true AND isActive = true`. Giảng viên khác (`teacher2`) chỉ được phép "
        "xem chi tiết, chọn vào đề thi (`findReusableQuestionsForExam()`) hoặc nhân bản về Môn/Chương riêng (`cloneToSubjectChapter()`), "
        "hoàn toàn không thể sửa, xóa hay tắt chia sẻ câu hỏi của tác giả gốc.",
        indent_first=0.8,
    )
    ox.add_body_para(
        doc,
        "Song song với cơ chế chia sẻ, `QuestionServiceImpl` thực thi **Quy tắc Bảo vệ Đề thi (Exam Protection Rules)** trên cả "
        "bảng `exam_questions` lẫn `exam_variant_questions`: khóa hoàn toàn thao tác `updateQuestion()` nếu câu hỏi đã có lượt làm bài "
        "(`attemptAnswerRepository.countByQuestion_Id > 0`) hoặc đang thuộc đề `PUBLISHED`/`CLOSED`; cấm `deleteQuestion()` khi câu đang "
        "được tham chiếu trong bất kỳ đề thi/mã đề nào; và cấm vô hiệu hóa câu đang thuộc đề `PUBLISHED`, định hướng giảng viên dùng "
        "tính năng Nhân bản (Clone) để tạo phiên bản câu hỏi mới.",
        indent_first=0.8,
    )
    builder.add_figure(
        img_path=os.path.join(ASSETS_DIR, "fig_3_6_question_sharing_protection.png"),
        caption="Hình 3.6: Cơ chế chia sẻ kho câu hỏi (V8) và quy tắc bảo vệ toàn vẹn đề thi",
        bm_name="_Lof_Hinh_3_6",
        max_width_cm=15.2,
        max_height_cm=7.8,
    )

    builder.add_h2("3.7 Thiết kế Phân tích năng lực theo Chương/Độ khó và Không gian Tự luyện tập (V9)", "_Toc_Sec_3_7")
    ox.add_body_para(
        doc,
        "`ExamStatisticsServiceImpl.computeAnalyticsBreakdown()` giải quyết đồng bộ bài toán thống kê trên cả đề đơn và đề đa mã đề. "
        "Thay vì truy vấn đáp án trong vòng lặp theo từng bài làm, hàm tải trước toàn bộ `ExamVariantQuestion` (qua `findByVariant_IdIn`) "
        "và thực hiện duy nhất **1 batch query** `attemptAnswerRepository.findByAttempt_IdIn(attemptIds)`. Kết quả được tổng hợp theo "
        "ba chiều: Phổ điểm 5 khoảng (`ScoreDistributionDTO`), Thống kê theo Chương (`ChapterErrorStatDTO` sắp xếp từ chương có tỷ lệ sai cao nhất) "
        "và Thống kê theo Độ khó (`DifficultyErrorStatDTO`), hỗ trợ lọc thí sinh vi phạm (`onlyViolations`) và xuất báo cáo CSV có tiền tố "
        "**UTF-8 BOM (`0xEF 0xBB 0xBF`)** kèm bảo vệ `escapeCsv()` chống Formula Injection.",
        indent_first=0.8,
    )
    builder.add_figure(
        img_path=os.path.join(ASSETS_DIR, "fig_3_7_analytics_pipeline.png"),
        caption="Hình 3.7: Kiến trúc phân tích năng lực theo Chương/Độ khó khử N+1 và xuất CSV UTF-8 BOM",
        bm_name="_Lof_Hinh_3_7",
        max_width_cm=15.2,
        max_height_cm=7.2,
    )
    ox.add_body_para(
        doc,
        "Phân hệ **Tự luyện tập (`V9`)** được cô lập trên bộ ba bảng chuyên biệt (`practice_sessions`, `practice_session_questions` "
        "và `practice_session_answers`), bảo đảm không ghi dữ liệu vào `exam_attempts` và không làm sai lệch điểm thi chính thức. "
        "`PracticeQuestionRepository` áp dụng truy vấn kép `NOT EXISTS` để loại trừ mọi câu hỏi đang nằm trong đề `PUBLISHED` "
        "(cả `ExamQuestion` lẫn `ExamVariantQuestion`), đồng thời `StudentPracticeController` và `StudentPracticeServiceImpl` khóa mọi "
        "truy cập vào `/student/practice/**` khi `hasActiveInProgressAttempt(studentId)` trả về `true`.",
        indent_first=0.8,
    )
    builder.add_figure(
        img_path=os.path.join(ASSETS_DIR, "fig_3_8_practice_mode_flow.png"),
        caption="Hình 3.8: Luồng sinh viên tự tạo đề luyện tập (V9) với 2 chốt chặn bảo mật khảo thí",
        bm_name="_Lof_Hinh_3_8",
        max_width_cm=15.2,
        max_height_cm=7.2,
    )
    ox.add_body_para(
        doc,
        "Ngoài tự luyện tập theo chương, hệ thống còn tích hợp **Sổ tay câu sai** (`/student/mistakes` cho phép ôn tập lại các câu trả lời sai "
        "hoặc bỏ trống theo ba chế độ: Danh sách, Flashcard lật thẻ và Self-drill tự kiểm tra) cùng trang **Bản đồ năng lực** (`/student/analytics`) "
        "phân loại mức độ thành thạo theo từng Chương/Độ khó để khép kín vòng phản hồi học tập cá nhân.",
        indent_first=0.8,
    )
