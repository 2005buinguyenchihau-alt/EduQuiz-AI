# -*- coding: utf-8 -*-
"""Strict automated verifier for EduQuiz AI DOCX + PDF deliverables."""

import os
import re
import zipfile
import lxml.etree as ET

DOCX_PATH = r"D:\EduQuiz AI\docs\report\Bao_cao_Do_an_EduQuiz_AI_BuiNguyenChiHau_2380600609.docx"
PDF_PATH = r"D:\EduQuiz AI\docs\report\Bao_cao_Do_an_EduQuiz_AI_BuiNguyenChiHau_2380600609.pdf"

FORBIDDEN_STRINGS = [
    "ĐIỀN TÊN",
    "Nguyễn Văn A",
    "23DTHC1",
    "LƯU VĂN LƯƠNG",
    "Lưu Văn Lương",
    "2380601304",
    "AuraMotion",
    "muse2api",
    "TODO",
    "TBD",
    "PLACEHOLDER",
    "`",
    "&rarr;",
    "&amp;",
    "Error! Bookmark not defined",
    "Error! Reference source not found",
]


def verify_docx():
    assert os.path.exists(DOCX_PATH), f"Missing DOCX: {DOCX_PATH}"
    with zipfile.ZipFile(DOCX_PATH) as z:
        root = ET.fromstring(z.read("word/document.xml"))
        app_xml = z.read("docProps/app.xml").decode("utf-8", errors="ignore") if "docProps/app.xml" in z.namelist() else ""
        media = [n for n in z.namelist() if n.startswith("word/media/")]

    ns = {"w": "http://schemas.openxmlformats.org/wordprocessingml/2006/main"}
    sects = root.xpath(".//w:sectPr", namespaces=ns)
    print(f"DOCX sections: {len(sects)} (expected 3)")
    assert len(sects) == 3, f"Expected 3 sections, got {len(sects)}"

    # Check Section 1 double border firstPage
    pb1 = sects[0].find("w:pgBorders", ns)
    assert pb1 is not None and pb1.get(f"{{{ns['w']}}}display") == "firstPage", "Missing firstPage double border on Section 1"

    # Check Section 2 lowerRoman & Section 3 decimal
    pt2 = sects[1].find("w:pgNumType", ns)
    assert pt2 is not None and pt2.get(f"{{{ns['w']}}}fmt") == "lowerRoman", "Section 2 must be lowerRoman"
    pt3 = sects[2].find("w:pgNumType", ns)
    assert pt3 is not None and pt3.get(f"{{{ns['w']}}}start") == "1", "Section 3 must restart at 1"

    # Check bookmarks & hyperlinks
    bm_names = set(root.xpath(".//w:bookmarkStart/@w:name", namespaces=ns))
    hyperlinks = root.xpath(".//w:hyperlink", namespaces=ns)
    print(f"Bookmarks: {len(bm_names)}, Hyperlinks: {len(hyperlinks)}, Embedded media: {len(media)}")

    missing_anchors = []
    toc_entries = []
    for hl in hyperlinks:
        anchor = hl.get(f"{{{ns['w']}}}anchor")
        if not anchor:
            continue
        if anchor not in bm_names:
            missing_anchors.append(anchor)
        full_txt = "".join(hl.itertext()).strip()
        toc_entries.append((anchor, full_txt))

    assert not missing_anchors, f"Missing target bookmarks for hyperlinks: {missing_anchors}"
    print(f"All {len(toc_entries)} hyperlink anchors resolve to valid bookmarks!")

    # Check PAGEREF results inside hyperlinks
    empty_pagerefs = [e for e in toc_entries if not e[1] or not re.search(r"([ivxlcdm]+|\d+)$", e[1], re.I)]
    print("Sample TOC/LOF/LOT entries:")
    for anc, txt in toc_entries[:12]:
        print(f"  [{anc}] -> {txt}")
    print("Last 5 entries:")
    for anc, txt in toc_entries[-5:]:
        print(f"  [{anc}] -> {txt}")
    assert not empty_pagerefs, f"Entries missing evaluated PAGEREF page numbers: {empty_pagerefs[:5]}"

    # Check forbidden & stale strings across full text (strip ZWSP so CamelCase tokens match accurately)
    all_text = "".join(root.itertext())
    all_text_clean = all_text.replace("\u200b", "")
    for bad in FORBIDDEN_STRINGS + ["302/302", "31/31", "31 Test Suites", "19 Controllers", "69 DTOs", "18 ảnh chụp"]:
        assert bad not in all_text_clean, f"Forbidden or stale string found in DOCX: {bad}"

    # Check stray unrendered markdown bold '**' (ignore valid URL wildcard patterns like '/admin/users/**')
    stray_bold = re.findall(r"(?<![/*])\*\*(?=[^\s*])", all_text_clean)
    assert not stray_bold, f"Unrendered markdown bold marker '**' found: {stray_bold[:5]}"
    assert "(\u200b" not in all_text, "Found undesired ZWSP immediately after '('"
    assert "\\x1\u200bF" not in all_text, "Found broken hex escape ZWSP"

    # Check required identity & newly integrated Live Proctoring strings
    for req in [
        "BÙI NGUYỄN CHÍ HẬU", "2380600609", "23DTHC3", "Thầy Trịnh Trần Thạch Trúc", "TP. Hồ Chí Minh, năm 2026",
        "304/304", "TeacherExamProctoringController", "TEACHER_FORCE_SUBMIT", "monitor.html"
    ]:
        assert req in all_text_clean, f"Missing required string: {req}"

    m_pages = re.search(r"<Pages>(\d+)</Pages>", app_xml)
    if m_pages:
        print(f"DOCX app.xml Pages: {m_pages.group(1)}")


def verify_pdf():
    assert os.path.exists(PDF_PATH), f"Missing PDF: {PDF_PATH}"
    size_kb = os.path.getsize(PDF_PATH) / 1024
    with open(PDF_PATH, "rb") as f:
        raw = f.read()
    # Count PDF pages (/Type /Page excluding /Pages) and Link annotations
    page_objs = len(re.findall(rb"/Type\s*/Page\b(?!s)", raw))
    link_annots = len(re.findall(rb"/Subtype\s*/Link\b", raw))
    print(f"PDF size: {size_kb:.1f} KB | PDF /Page count: {page_objs} | Clickable /Link annotations: {link_annots}")
    assert link_annots >= 40, f"Expected clickable PDF link annotations from TOC/LOF/LOT, got {link_annots}"


if __name__ == "__main__":
    verify_docx()
    verify_pdf()
    print("ALL VERIFICATION CHECKS PASSED!")
