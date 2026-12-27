# -*- coding: utf-8 -*-
"""OOXML helpers for generating HUTECH-standard academic Word (.docx) and PDF."""

import os
import re
from PIL import Image
from docx import Document
from docx.shared import Inches, Pt, Cm, RGBColor, Emu
from docx.enum.text import WD_ALIGN_PARAGRAPH
from docx.enum.table import WD_TABLE_ALIGNMENT, WD_ALIGN_VERTICAL
from docx.oxml import OxmlElement, parse_xml
from docx.oxml.ns import qn, nsdecls

# Page geometry constants (A4 in dxa: 1 cm = 567 dxa, 1 inch = 1440 dxa)
A4_W = 11906
A4_H = 16838
MAR_LEFT = 1701     # 3.0 cm
MAR_RIGHT = 1134    # 2.0 cm
MAR_TOP = 1134      # 2.0 cm
MAR_BOTTOM = 1417   # 2.5 cm
MAR_HEADER = 680    # ~1.2 cm
MAR_FOOTER = 709    # ~1.25 cm
CONTENT_W = A4_W - MAR_LEFT - MAR_RIGHT  # 9071 dxa (~16.0 cm)
TOC_TAB_POS = 8957

# Global bookmark ID counter
_BM_COUNTER = 100


def next_bm_id() -> str:
    global _BM_COUNTER
    _BM_COUNTER += 1
    return str(_BM_COUNTER)


def create_base_document() -> Document:
    doc = Document()
    styles = doc.styles

    # Configure docDefaults: Times New Roman 13pt (26 half-pt), line 1.15 (276)
    styles_el = styles.element
    doc_defaults = styles_el.find(qn("w:docDefaults"))
    if doc_defaults is None:
        doc_defaults = OxmlElement("w:docDefaults")
        styles_el.insert(0, doc_defaults)
    rpr_def = doc_defaults.find(qn("w:rPrDefault"))
    if rpr_def is None:
        rpr_def = OxmlElement("w:rPrDefault")
        doc_defaults.append(rpr_def)
    rpr = rpr_def.find(qn("w:rPr"))
    if rpr is None:
        rpr = OxmlElement("w:rPr")
        rpr_def.append(rpr)
    for child in list(rpr):
        rpr.remove(child)
    rpr.append(parse_xml(f'<w:rFonts {nsdecls("w")} w:ascii="Times New Roman" w:eastAsia="Times New Roman" w:hAnsi="Times New Roman" w:cs="Times New Roman"/>'))
    rpr.append(parse_xml(f'<w:sz {nsdecls("w")} w:val="26"/>'))
    rpr.append(parse_xml(f'<w:szCs {nsdecls("w")} w:val="26"/>'))

    ppr_def = doc_defaults.find(qn("w:pPrDefault"))
    if ppr_def is None:
        ppr_def = OxmlElement("w:pPrDefault")
        doc_defaults.append(ppr_def)
    ppr = ppr_def.find(qn("w:pPr"))
    if ppr is None:
        ppr = OxmlElement("w:pPr")
        ppr_def.append(ppr)
    for child in list(ppr):
        ppr.remove(child)
    ppr.append(parse_xml(f'<w:spacing {nsdecls("w")} w:after="100" w:line="276" w:lineRule="auto"/>'))

    # Normal style
    normal = styles["Normal"]
    normal.font.name = "Times New Roman"
    normal.font.size = Pt(13)
    normal.font.color.rgb = RGBColor(0x00, 0x00, 0x00)
    normal.paragraph_format.line_spacing = 1.2
    normal.paragraph_format.space_after = Pt(5)

    # Heading 1 (Chapter title, centered, 16pt bold, new page)
    h1 = styles["Heading 1"]
    h1.font.name = "Times New Roman"
    h1.font.size = Pt(16)
    h1.font.bold = True
    h1.font.color.rgb = RGBColor(0x0F, 0x17, 0x2A)
    h1.paragraph_format.alignment = WD_ALIGN_PARAGRAPH.CENTER
    h1.paragraph_format.page_break_before = True
    h1.paragraph_format.keep_with_next = True
    h1.paragraph_format.space_before = Pt(0)
    h1.paragraph_format.space_after = Pt(12)
    h1.paragraph_format.line_spacing = 1.2

    # Heading 2 (Section X.Y, 14pt bold)
    h2 = styles["Heading 2"]
    h2.font.name = "Times New Roman"
    h2.font.size = Pt(14)
    h2.font.bold = True
    h2.font.color.rgb = RGBColor(0x0F, 0x17, 0x2A)
    h2.paragraph_format.keep_with_next = True
    h2.paragraph_format.space_before = Pt(11)
    h2.paragraph_format.space_after = Pt(5)
    h2.paragraph_format.line_spacing = 1.2

    # Heading 3 (Subsection X.Y.Z, 13pt bold)
    h3 = styles["Heading 3"]
    h3.font.name = "Times New Roman"
    h3.font.size = Pt(13)
    h3.font.bold = True
    h3.font.color.rgb = RGBColor(0x1E, 0x29, 0x3B)
    h3.paragraph_format.keep_with_next = True
    h3.paragraph_format.space_before = Pt(8)
    h3.paragraph_format.space_after = Pt(4)
    h3.paragraph_format.line_spacing = 1.2

    return doc


def configure_section_geometry(section):
    section.page_width = Emu(A4_W * 635)
    section.page_height = Emu(A4_H * 635)
    sect_pr = section._sectPr

    # Ensure exact dxa pgSz & pgMar
    pg_sz = sect_pr.find(qn("w:pgSz"))
    if pg_sz is None:
        pg_sz = OxmlElement("w:pgSz")
        sect_pr.append(pg_sz)
    pg_sz.set(qn("w:w"), str(A4_W))
    pg_sz.set(qn("w:h"), str(A4_H))

    pg_mar = sect_pr.find(qn("w:pgMar"))
    if pg_mar is None:
        pg_mar = OxmlElement("w:pgMar")
        sect_pr.append(pg_mar)
    pg_mar.set(qn("w:top"), str(MAR_TOP))
    pg_mar.set(qn("w:right"), str(MAR_RIGHT))
    pg_mar.set(qn("w:bottom"), str(MAR_BOTTOM))
    pg_mar.set(qn("w:left"), str(MAR_LEFT))
    pg_mar.set(qn("w:header"), str(MAR_HEADER))
    pg_mar.set(qn("w:footer"), str(MAR_FOOTER))
    pg_mar.set(qn("w:gutter"), "0")


def clear_section_borders(section):
    sect_pr = section._sectPr
    existing = sect_pr.find(qn("w:pgBorders"))
    if existing is not None:
        sect_pr.remove(existing)
    sect_pr.append(parse_xml(
        f'<w:pgBorders {nsdecls("w")} w:offsetFrom="page">'
        f'<w:top w:val="none" w:sz="0" w:space="0" w:color="auto"/>'
        f'<w:left w:val="none" w:sz="0" w:space="0" w:color="auto"/>'
        f'<w:bottom w:val="none" w:sz="0" w:space="0" w:color="auto"/>'
        f'<w:right w:val="none" w:sz="0" w:space="0" w:color="auto"/>'
        f'</w:pgBorders>'
    ))


def apply_cover_double_border(section):
    sect_pr = section._sectPr
    existing = sect_pr.find(qn("w:pgBorders"))
    if existing is not None:
        sect_pr.remove(existing)
    borders_xml = f'''
    <w:pgBorders {nsdecls("w")} w:zOrder="back" w:display="firstPage" w:offsetFrom="page">
        <w:top w:val="double" w:sz="12" w:space="24" w:color="000000"/>
        <w:left w:val="double" w:sz="12" w:space="24" w:color="000000"/>
        <w:bottom w:val="double" w:sz="12" w:space="24" w:color="000000"/>
        <w:right w:val="double" w:sz="12" w:space="24" w:color="000000"/>
    </w:pgBorders>'''
    sect_pr.append(parse_xml(borders_xml))


def set_section_page_numbering(section, fmt: str = "decimal", start: int = 1):
    sect_pr = section._sectPr
    existing = sect_pr.find(qn("w:pgNumType"))
    if existing is not None:
        sect_pr.remove(existing)
    if fmt == "lowerRoman":
        el = parse_xml(f'<w:pgNumType {nsdecls("w")} w:fmt="lowerRoman" w:start="{start}"/>')
    else:
        el = parse_xml(f'<w:pgNumType {nsdecls("w")} w:start="{start}"/>')
    sect_pr.append(el)


def clear_header_footer(section):
    section.different_first_page_header_footer = False
    section.header.is_linked_to_previous = False
    section.footer.is_linked_to_previous = False
    for hp in list(section.header.paragraphs):
        hp.text = ""
    for fp in list(section.footer.paragraphs):
        fp.text = ""


def set_centered_page_number_footer(section):
    clear_header_footer(section)
    footer = section.footer
    p = footer.paragraphs[0]
    p.alignment = WD_ALIGN_PARAGRAPH.CENTER
    p.paragraph_format.space_before = Pt(0)
    p.paragraph_format.space_after = Pt(0)
    # Add PAGE field
    p_el = p._p
    for child in list(p_el):
        if child.tag != qn("w:pPr"):
            p_el.remove(child)
    for xml_str in [
        f'<w:r {nsdecls("w")}><w:rPr><w:rFonts w:ascii="Times New Roman" w:hAnsi="Times New Roman" w:cs="Times New Roman"/><w:sz w:val="22"/><w:szCs w:val="22"/></w:rPr><w:fldChar w:fldCharType="begin"/></w:r>',
        f'<w:r {nsdecls("w")}><w:rPr><w:rFonts w:ascii="Times New Roman" w:hAnsi="Times New Roman" w:cs="Times New Roman"/><w:sz w:val="22"/><w:szCs w:val="22"/></w:rPr><w:instrText xml:space="preserve"> PAGE </w:instrText></w:r>',
        f'<w:r {nsdecls("w")}><w:rPr><w:rFonts w:ascii="Times New Roman" w:hAnsi="Times New Roman" w:cs="Times New Roman"/><w:sz w:val="22"/><w:szCs w:val="22"/></w:rPr><w:fldChar w:fldCharType="separate"/></w:r>',
        f'<w:r {nsdecls("w")}><w:rPr><w:rFonts w:ascii="Times New Roman" w:hAnsi="Times New Roman" w:cs="Times New Roman"/><w:sz w:val="22"/><w:szCs w:val="22"/><w:color w:val="333333"/></w:rPr><w:t>1</w:t></w:r>',
        f'<w:r {nsdecls("w")}><w:rPr><w:rFonts w:ascii="Times New Roman" w:hAnsi="Times New Roman" w:cs="Times New Roman"/><w:sz w:val="22"/><w:szCs w:val="22"/></w:rPr><w:fldChar w:fldCharType="end"/></w:r>',
    ]:
        p_el.append(parse_xml(xml_str))


def wrap_paragraph_with_bookmark(p, bm_name: str):
    """Wrap all runs inside paragraph p with bookmarkStart and bookmarkEnd."""
    bm_id = next_bm_id()
    p_el = p._p
    ppr = p_el.find(qn("w:pPr"))
    start_el = parse_xml(f'<w:bookmarkStart {nsdecls("w")} w:id="{bm_id}" w:name="{bm_name}"/>')
    end_el = parse_xml(f'<w:bookmarkEnd {nsdecls("w")} w:id="{bm_id}"/>')
    if ppr is not None:
        idx = list(p_el).index(ppr) + 1
        p_el.insert(idx, start_el)
    else:
        p_el.insert(0, start_el)
    p_el.append(end_el)


def add_bookmarked_heading(doc, text: str, level: int, bm_name: str, page_break_before: bool = None):
    p = doc.add_paragraph(style=f"Heading {level}")
    if page_break_before is not None:
        p.paragraph_format.page_break_before = page_break_before
    r = p.add_run(text)
    r.font.name = "Times New Roman"
    wrap_paragraph_with_bookmark(p, bm_name)
    return p


def add_front_heading(doc, text: str, bm_name: str, page_break_before: bool = True):
    p = doc.add_paragraph()
    p.alignment = WD_ALIGN_PARAGRAPH.CENTER
    p.paragraph_format.page_break_before = page_break_before
    p.paragraph_format.keep_with_next = True
    p.paragraph_format.space_before = Pt(0)
    p.paragraph_format.space_after = Pt(12)
    r = p.add_run(text)
    r.font.name = "Times New Roman"
    r.font.size = Pt(15)
    r.font.bold = True
    r.font.color.rgb = RGBColor(0x0F, 0x17, 0x2A)
    wrap_paragraph_with_bookmark(p, bm_name)
    return p


def add_body_para(doc, text: str = "", bold_prefix: str = None, space_after: float = 5, indent_first: float = 0.0):
    p = doc.add_paragraph()
    p.alignment = WD_ALIGN_PARAGRAPH.JUSTIFY
    p.paragraph_format.line_spacing = 1.2
    p.paragraph_format.space_before = Pt(0)
    p.paragraph_format.space_after = Pt(space_after)
    if indent_first > 0:
        p.paragraph_format.first_line_indent = Cm(indent_first)
    if bold_prefix:
        add_formatted_runs(p, bold_prefix, size_pt=13, base_bold=True)
    if text:
        add_formatted_runs(p, text, size_pt=13)
    return p


def _inject_zwsp(code_str: str) -> str:
    """Insert zero-width spaces into long code identifiers so Word wraps cleanly without stretching justified prose."""
    if len(code_str) <= 14:
        return code_str
    s = re.sub(r"([./_;:,])(?=[A-Za-z0-9_])", lambda m: m.group(1) + "\u200b", code_str)
    s = re.sub(r"([a-z])([A-Z])", lambda m: m.group(1) + "\u200b" + m.group(2), s)
    return s


def add_formatted_runs(p, text: str, size_pt: float = 13, base_bold: bool = False, base_italic: bool = False, color_hex: str = "000000"):
    """Support lightweight **bold**, *italic*, and `code` inline markup cleanly."""
    tokens = re.split(r"(\*\*.*?\*\*|\*[^*]+\*|`[^`]+`)", text)
    for tok in tokens:
        if not tok:
            continue
        if tok.startswith("**") and tok.endswith("**"):
            inner = tok[2:-2]
            if "`" in inner:
                add_formatted_runs(p, inner, size_pt=size_pt, base_bold=True, base_italic=base_italic, color_hex=color_hex)
            else:
                r = p.add_run(inner)
                r.font.name = "Times New Roman"
                r.font.size = Pt(size_pt)
                r.font.bold = True
                r.font.italic = base_italic
        elif tok.startswith("*") and tok.endswith("*"):
            r = p.add_run(tok[1:-1])
            r.font.name = "Times New Roman"
            r.font.size = Pt(size_pt)
            r.font.bold = base_bold
            r.font.italic = True
        elif tok.startswith("`") and tok.endswith("`"):
            r = p.add_run(_inject_zwsp(tok[1:-1]))
            r.font.name = "Consolas"
            r.font.size = Pt(max(8.5, size_pt - 1.8))
            r.font.bold = base_bold
            r.font.color.rgb = RGBColor(0x1E, 0x3A, 0x8A)
        else:
            r = p.add_run(tok)
            r.font.name = "Times New Roman"
            r.font.size = Pt(size_pt)
            r.font.bold = base_bold
            r.font.italic = base_italic
            r.font.color.rgb = RGBColor.from_string(color_hex)


def add_bullet(doc, text: str, bold_prefix: str = None, level: int = 0):
    p = doc.add_paragraph()
    p.alignment = WD_ALIGN_PARAGRAPH.JUSTIFY
    left_cm = 0.85 + level * 0.55
    p.paragraph_format.left_indent = Cm(left_cm)
    p.paragraph_format.first_line_indent = Cm(-0.42)
    p.paragraph_format.tab_stops.add_tab_stop(Cm(left_cm))
    p.paragraph_format.line_spacing = 1.18
    p.paragraph_format.space_before = Pt(1)
    p.paragraph_format.space_after = Pt(3)
    bullet_char = "▪\t" if level > 0 else "•\t"
    rb_sym = p.add_run(bullet_char)
    rb_sym.font.name = "Times New Roman"
    rb_sym.font.size = Pt(13)
    if bold_prefix:
        add_formatted_runs(p, bold_prefix, size_pt=13, base_bold=True)
    if text:
        add_formatted_runs(p, text, size_pt=13)
    return p


def add_callout_box(doc, title: str, text: str, bg_hex: str = "F8FAFC", border_hex: str = "1E40AF"):
    tbl = doc.add_table(rows=1, cols=1)
    tbl.alignment = WD_TABLE_ALIGNMENT.CENTER
    tbl.autofit = False
    tbl_pr = tbl._tbl.tblPr
    tbl_pr.append(parse_xml(f'<w:tblW {nsdecls("w")} w:w="{CONTENT_W}" w:type="dxa"/>'))
    tbl_pr.append(parse_xml(f'<w:tblLayout {nsdecls("w")} w:type="fixed"/>'))
    cell = tbl.cell(0, 0)
    cell.width = Emu(CONTENT_W * 635)
    tc_pr = cell._tc.get_or_add_tcPr()
    tc_pr.append(parse_xml(f'<w:tcW {nsdecls("w")} w:w="{CONTENT_W}" w:type="dxa"/>'))
    tc_pr.append(parse_xml(f'<w:shd {nsdecls("w")} w:val="clear" w:color="auto" w:fill="{bg_hex}"/>'))
    tc_pr.append(parse_xml(
        f'<w:tcBorders {nsdecls("w")}>'
        f'<w:top w:val="single" w:sz="4" w:space="0" w:color="CBD5E1"/>'
        f'<w:left w:val="single" w:sz="24" w:space="0" w:color="{border_hex}"/>'
        f'<w:bottom w:val="single" w:sz="4" w:space="0" w:color="CBD5E1"/>'
        f'<w:right w:val="single" w:sz="4" w:space="0" w:color="CBD5E1"/>'
        f'</w:tcBorders>'
    ))
    tc_pr.append(parse_xml(
        f'<w:tcMar {nsdecls("w")}><w:top w:w="100" w:type="dxa"/><w:left w:w="180" w:type="dxa"/>'
        f'<w:bottom w:w="100" w:type="dxa"/><w:right w:w="150" w:type="dxa"/></w:tcMar>'
    ))
    tr_pr = tbl.rows[0]._tr.get_or_add_trPr()
    tr_pr.append(parse_xml(f'<w:cantSplit {nsdecls("w")}/>'))

    p = cell.paragraphs[0]
    p.alignment = WD_ALIGN_PARAGRAPH.JUSTIFY
    p.paragraph_format.space_before = Pt(0)
    p.paragraph_format.space_after = Pt(2)
    p.paragraph_format.line_spacing = 1.15
    rt = p.add_run(title + ": ")
    rt.font.name = "Times New Roman"
    rt.font.size = Pt(12)
    rt.font.bold = True
    rt.font.color.rgb = RGBColor.from_string(border_hex)
    add_formatted_runs(p, text, size_pt=12)

    sp = doc.add_paragraph()
    sp.paragraph_format.space_before = Pt(0)
    sp.paragraph_format.space_after = Pt(4)
    sp.paragraph_format.line_spacing = 1.0


def add_styled_table(
    doc,
    caption: str,
    bm_name: str,
    headers: list[str],
    rows: list[list[str]],
    col_widths_dxa: list[int],
    font_size_pt: float = 11.0,
    center_cols: set[int] | None = None,
    cell_pad_v: int = 70,
    add_trailing_space: bool = True,
):
    center_cols = center_cols or set()
    # Caption above table with keep_with_next
    cap_p = doc.add_paragraph()
    cap_p.alignment = WD_ALIGN_PARAGRAPH.CENTER
    cap_p.paragraph_format.keep_with_next = True
    cap_p.paragraph_format.space_before = Pt(7)
    cap_p.paragraph_format.space_after = Pt(4)
    cap_p.paragraph_format.line_spacing = 1.15
    cr = cap_p.add_run(caption)
    cr.font.name = "Times New Roman"
    cr.font.size = Pt(12)
    cr.font.bold = True
    cr.font.italic = True
    wrap_paragraph_with_bookmark(cap_p, bm_name)

    total_w = sum(col_widths_dxa)
    tbl = doc.add_table(rows=1 + len(rows), cols=len(headers))
    tbl.alignment = WD_TABLE_ALIGNMENT.CENTER
    tbl.autofit = False
    tbl_pr = tbl._tbl.tblPr
    for tag in ("w:tblW", "w:tblBorders", "w:tblLayout", "w:tblCellMar"):
        old = tbl_pr.find(qn(tag))
        if old is not None:
            tbl_pr.remove(old)

    tbl_pr.append(parse_xml(f'<w:tblW {nsdecls("w")} w:w="{total_w}" w:type="dxa"/>'))
    tbl_pr.append(parse_xml(
        f'<w:tblBorders {nsdecls("w")}>'
        f'<w:top w:val="single" w:sz="6" w:space="0" w:color="334155"/>'
        f'<w:left w:val="single" w:sz="4" w:space="0" w:color="64748B"/>'
        f'<w:bottom w:val="single" w:sz="6" w:space="0" w:color="334155"/>'
        f'<w:right w:val="single" w:sz="4" w:space="0" w:color="64748B"/>'
        f'<w:insideH w:val="single" w:sz="4" w:space="0" w:color="CBD5E1"/>'
        f'<w:insideV w:val="single" w:sz="4" w:space="0" w:color="CBD5E1"/>'
        f'</w:tblBorders>'
    ))
    tbl_pr.append(parse_xml(f'<w:tblLayout {nsdecls("w")} w:type="fixed"/>'))
    tbl_pr.append(parse_xml(
        f'<w:tblCellMar {nsdecls("w")}><w:top w:w="{cell_pad_v}" w:type="dxa"/><w:left w:w="80" w:type="dxa"/>'
        f'<w:bottom w:w="{cell_pad_v}" w:type="dxa"/><w:right w:w="80" w:type="dxa"/></w:tblCellMar>'
    ))

    # Set tblGrid exact widths
    tbl_grid = tbl._tbl.tblGrid
    for old_gc in list(tbl_grid):
        tbl_grid.remove(old_gc)
    for w in col_widths_dxa:
        tbl_grid.append(parse_xml(f'<w:gridCol {nsdecls("w")} w:w="{w}"/>'))

    # Header row (dark slate background + bold white text + keep_with_next so header never orphans)
    hdr_row = tbl.rows[0]
    hdr_tr_pr = hdr_row._tr.get_or_add_trPr()
    hdr_tr_pr.append(parse_xml(f'<w:cantSplit {nsdecls("w")}/>'))
    hdr_tr_pr.append(parse_xml(f'<w:tblHeader {nsdecls("w")}/>'))
    for c_idx, h_text in enumerate(headers):
        cell = hdr_row.cells[c_idx]
        cell.vertical_alignment = WD_ALIGN_VERTICAL.CENTER
        tc_pr = cell._tc.get_or_add_tcPr()
        tc_pr.append(parse_xml(f'<w:tcW {nsdecls("w")} w:w="{col_widths_dxa[c_idx]}" w:type="dxa"/>'))
        tc_pr.append(parse_xml(f'<w:shd {nsdecls("w")} w:val="clear" w:color="auto" w:fill="334155"/>'))
        p = cell.paragraphs[0]
        p.alignment = WD_ALIGN_PARAGRAPH.CENTER
        p.paragraph_format.keep_with_next = True
        p.paragraph_format.space_before = Pt(0)
        p.paragraph_format.space_after = Pt(0)
        p.paragraph_format.line_spacing = 1.08
        r = p.add_run(h_text)
        r.font.name = "Times New Roman"
        r.font.size = Pt(font_size_pt)
        r.font.bold = True
        r.font.color.rgb = RGBColor(0xFF, 0xFF, 0xFF)

    # Data rows
    for r_idx, row_vals in enumerate(rows):
        row = tbl.rows[r_idx + 1]
        tr_pr = row._tr.get_or_add_trPr()
        tr_pr.append(parse_xml(f'<w:cantSplit {nsdecls("w")}/>'))
        fill_hex = "FFFFFF" if r_idx % 2 == 0 else "F8FAFC"
        for c_idx, val in enumerate(row_vals):
            cell = row.cells[c_idx]
            cell.vertical_alignment = WD_ALIGN_VERTICAL.CENTER
            tc_pr = cell._tc.get_or_add_tcPr()
            tc_pr.append(parse_xml(f'<w:tcW {nsdecls("w")} w:w="{col_widths_dxa[c_idx]}" w:type="dxa"/>'))
            tc_pr.append(parse_xml(f'<w:shd {nsdecls("w")} w:val="clear" w:color="auto" w:fill="{fill_hex}"/>'))
            p = cell.paragraphs[0]
            p.alignment = WD_ALIGN_PARAGRAPH.CENTER if c_idx in center_cols else WD_ALIGN_PARAGRAPH.LEFT
            p.paragraph_format.space_before = Pt(0)
            p.paragraph_format.space_after = Pt(0)
            p.paragraph_format.line_spacing = 1.12
            add_formatted_runs(p, val, size_pt=font_size_pt)

    if add_trailing_space:
        sp = doc.add_paragraph()
        sp.paragraph_format.space_before = Pt(0)
        sp.paragraph_format.space_after = Pt(2)
        sp.paragraph_format.line_spacing = 1.0
        r_sp = sp.add_run()
        r_sp.font.size = Pt(2)


def add_figure(
    doc,
    img_path: str,
    caption: str,
    bm_name: str,
    max_width_cm: float = 15.2,
    max_height_cm: float = 10.5,
    add_border: bool = False,
):
    with Image.open(img_path) as im:
        px_w, px_h = im.size
    aspect = px_h / max(1, px_w)
    w_cm = max_width_cm
    h_cm = w_cm * aspect
    if h_cm > max_height_cm:
        h_cm = max_height_cm
        w_cm = h_cm / aspect

    p_img = doc.add_paragraph()
    p_img.alignment = WD_ALIGN_PARAGRAPH.CENTER
    p_img.paragraph_format.keep_with_next = True
    p_img.paragraph_format.space_before = Pt(4)
    p_img.paragraph_format.space_after = Pt(2)
    p_img.paragraph_format.line_spacing = 1.0
    run = p_img.add_run()
    run.add_picture(img_path, width=Cm(w_cm))

    if add_border:
        sp_pr = p_img._p.xpath(".//pic:spPr")
        if sp_pr:
            sp_pr[0].append(parse_xml(
                f'<a:ln {nsdecls("a")} w="9525"><a:solidFill><a:srgbClr val="CBD5E1"/></a:solidFill></a:ln>'
            ))

    cap_p = doc.add_paragraph()
    cap_p.alignment = WD_ALIGN_PARAGRAPH.CENTER
    cap_p.paragraph_format.space_before = Pt(1.5)
    cap_p.paragraph_format.space_after = Pt(5)
    cap_p.paragraph_format.line_spacing = 1.12
    cr = cap_p.add_run(caption)
    cr.font.name = "Times New Roman"
    cr.font.size = Pt(11.5)
    cr.font.italic = True
    wrap_paragraph_with_bookmark(cap_p, bm_name)


def add_toc_hyperlink_line(
    p,
    label: str,
    anchor: str,
    font_size_pt: float = 12.5,
    bold: bool = False,
    italic: bool = False,
    indent_cm: float = 0.0,
    hanging_cm: float = 0.0,
    placeholder_page: str = "1",
):
    """Build a clickable TOC/LOF/LOT line with right dot-leader tab and PAGEREF field."""
    p.alignment = WD_ALIGN_PARAGRAPH.LEFT
    p.paragraph_format.space_before = Pt(1.5)
    p.paragraph_format.space_after = Pt(2)
    p.paragraph_format.line_spacing = 1.12
    p.paragraph_format.right_indent = Cm(0.95)
    if indent_cm > 0:
        p.paragraph_format.left_indent = Cm(indent_cm)
    if hanging_cm > 0:
        p.paragraph_format.first_line_indent = Cm(-hanging_cm)

    p_el = p._p
    ppr = p_el.get_or_add_pPr()
    tabs = parse_xml(f'<w:tabs {nsdecls("w")}><w:tab w:val="right" w:leader="dot" w:pos="9050"/></w:tabs>')
    ppr.append(tabs)

    sz = str(int(font_size_pt * 2))
    b_tag = "<w:b/><w:bCs/>" if bold else ""
    i_tag = "<w:i/><w:iCs/>" if italic else ""
    rpr_xml = (
        f'<w:rPr><w:rFonts w:ascii="Times New Roman" w:eastAsia="Times New Roman" w:hAnsi="Times New Roman" w:cs="Times New Roman"/>'
        f'{b_tag}{i_tag}<w:color w:val="000000"/><w:u w:val="none"/><w:sz w:val="{sz}"/><w:szCs w:val="{sz}"/></w:rPr>'
    )

    hl = OxmlElement("w:hyperlink")
    hl.set(qn("w:anchor"), anchor)
    hl.set(qn("w:history"), "1")

    clean_label = label.rstrip() + " "
    # Label + tab
    hl.append(parse_xml(f'<w:r {nsdecls("w")}>{rpr_xml}<w:t xml:space="preserve">{_xml_escape(clean_label)}</w:t></w:r>'))
    hl.append(parse_xml(f'<w:r {nsdecls("w")}>{rpr_xml}<w:tab/></w:r>'))

    # PAGEREF field inside hyperlink so Word COM evaluates true page number and PDF preserves clickable link!
    hl.append(parse_xml(f'<w:r {nsdecls("w")}>{rpr_xml}<w:fldChar w:fldCharType="begin"/></w:r>'))
    hl.append(parse_xml(f'<w:r {nsdecls("w")}>{rpr_xml}<w:instrText xml:space="preserve"> PAGEREF {anchor} \\h </w:instrText></w:r>'))
    hl.append(parse_xml(f'<w:r {nsdecls("w")}>{rpr_xml}<w:fldChar w:fldCharType="separate"/></w:r>'))
    hl.append(parse_xml(f'<w:r {nsdecls("w")}>{rpr_xml}<w:t>{placeholder_page}</w:t></w:r>'))
    hl.append(parse_xml(f'<w:r {nsdecls("w")}>{rpr_xml}<w:fldChar w:fldCharType="end"/></w:r>'))

    p_el.append(hl)


def _xml_escape(s: str) -> str:
    return (
        s.replace("&", "&amp;")
         .replace("<", "&lt;")
         .replace(">", "&gt;")
         .replace('"', "&quot;")
    )
