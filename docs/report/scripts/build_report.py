# -*- coding: utf-8 -*-
"""Build the complete EduQuiz AI HUTECH Academic Report (.docx + .pdf)."""

import os
import sys
import subprocess
from docx.shared import Pt
from docx.text.paragraph import Paragraph

sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))

import ooxml_helpers as ox
import report_front_and_ch1_3 as part1
import report_ch4_6 as part2

OUT_DIR = r"D:\EduQuiz AI\docs\report"
DOCX_PATH = os.path.join(OUT_DIR, "Bao_cao_Do_an_EduQuiz_AI_BuiNguyenChiHau_2380600609.docx")
PDF_PATH = os.path.join(OUT_DIR, "Bao_cao_Do_an_EduQuiz_AI_BuiNguyenChiHau_2380600609.pdf")


class ReportBuilder:
    def __init__(self):
        self.doc = ox.create_base_document()
        self.toc_items = []  # (level, title, anchor)
        self.lof_items = []  # (caption, anchor)
        self.lot_items = []  # (caption, anchor)
        self.toc_insert_marker = None
        self.lof_insert_marker = None
        self.lot_insert_marker = None

    def add_h1(self, title: str, bm_name: str, page_break_before: bool = True):
        self.toc_items.append((1, title, bm_name))
        return ox.add_bookmarked_heading(self.doc, title, level=1, bm_name=bm_name, page_break_before=page_break_before)

    def add_h2(self, title: str, bm_name: str, page_break_before: bool = None):
        self.toc_items.append((2, title, bm_name))
        return ox.add_bookmarked_heading(self.doc, title, level=2, bm_name=bm_name, page_break_before=page_break_before)

    def add_h3(self, title: str, bm_name: str):
        self.toc_items.append((3, title, bm_name))
        return ox.add_bookmarked_heading(self.doc, title, level=3, bm_name=bm_name)

    def add_table(self, caption: str, bm_name: str, headers, rows, col_widths_dxa, font_size_pt=10.5, center_cols=None, cell_pad_v=65, add_trailing_space=True):
        self.lot_items.append((caption, bm_name))
        ox.add_styled_table(
            self.doc,
            caption=caption,
            bm_name=bm_name,
            headers=headers,
            rows=rows,
            col_widths_dxa=col_widths_dxa,
            font_size_pt=font_size_pt,
            center_cols=center_cols,
            cell_pad_v=cell_pad_v,
            add_trailing_space=add_trailing_space,
        )

    def add_figure(self, img_path: str, caption: str, bm_name: str, max_width_cm=15.2, max_height_cm=10.2, add_border=False):
        self.lof_items.append((caption, bm_name))
        ox.add_figure(
            self.doc,
            img_path=img_path,
            caption=caption,
            bm_name=bm_name,
            max_width_cm=max_width_cm,
            max_height_cm=max_height_cm,
            add_border=add_border,
        )

    def populate_front_lists(self):
        # Populate TOC before toc_insert_marker
        for level, title, anchor in self.toc_items:
            p = self.toc_insert_marker.insert_paragraph_before("")
            if level == 1:
                ox.add_toc_hyperlink_line(p, title, anchor, font_size_pt=12.0, bold=True, indent_cm=0.0)
            elif level == 2:
                ox.add_toc_hyperlink_line(p, title, anchor, font_size_pt=11.5, bold=False, indent_cm=0.6)
            else:
                ox.add_toc_hyperlink_line(p, title, anchor, font_size_pt=11.0, italic=True, indent_cm=1.1)
        self._remove_paragraph(self.toc_insert_marker)

        # Populate List of Figures (compact 10.0pt + hanging indent so all 32 figures fit cleanly on 1 page iv)
        for caption, anchor in self.lof_items:
            p = self.lof_insert_marker.insert_paragraph_before("")
            ox.add_toc_hyperlink_line(p, caption, anchor, font_size_pt=10.0, bold=False, indent_cm=1.55, hanging_cm=1.55)
            p.paragraph_format.space_before = Pt(0.5)
            p.paragraph_format.space_after = Pt(0.5)
            p.paragraph_format.line_spacing = 1.05
        self._remove_paragraph(self.lof_insert_marker)

        # Populate List of Tables (hanging indent so wrapped titles align cleanly)
        for caption, anchor in self.lot_items:
            p = self.lot_insert_marker.insert_paragraph_before("")
            ox.add_toc_hyperlink_line(p, caption, anchor, font_size_pt=10.5, bold=False, indent_cm=1.65, hanging_cm=1.65)
        self._remove_paragraph(self.lot_insert_marker)

    @staticmethod
    def _remove_paragraph(p: Paragraph):
        el = p._element
        parent = el.getparent()
        if parent is not None:
            parent.remove(el)


def update_fields_and_export_pdf(docx_path: str, pdf_path: str):
    ps_script = f"""
$ErrorActionPreference = 'Stop'
$word = New-Object -ComObject Word.Application
$word.Visible = $false
$word.DisplayAlerts = 0
try {{
    $doc = $word.Documents.Open("{docx_path}")
    $doc.Repaginate()
    $doc.Fields.Update() | Out-Null
    foreach ($sec in $doc.Sections) {{
        foreach ($hdr in $sec.Headers) {{ $hdr.Range.Fields.Update() | Out-Null }}
        foreach ($ftr in $sec.Footers) {{ $ftr.Range.Fields.Update() | Out-Null }}
    }}
    $doc.Repaginate()
    $doc.Fields.Update() | Out-Null
    $pages = $doc.ComputeStatistics(2)
    $doc.Save()
    # ExportAsFixedFormat: wdExportFormatPDF=17, OptimizeFor=0 (Print), CreateBookmarks=1 (Heading)
    $doc.ExportAsFixedFormat("{pdf_path}", 17, $false, 0, 0, 1, 1, 0, $true, $true, 1, $true, $true, $false)
    $doc.Close($false)
    Write-Output "WORD_EXPORT_OK PAGES=$pages"
}} finally {{
    $word.Quit()
    [System.Runtime.InteropServices.Marshal]::ReleaseComObject($word) | Out-Null
}}
"""
    res = subprocess.run(
        ["powershell", "-NoProfile", "-Command", ps_script],
        capture_output=True,
        text=True,
        check=True,
    )
    print(res.stdout.strip())
    if res.stderr.strip():
        print("STDERR:", res.stderr.strip())


def main():
    os.makedirs(OUT_DIR, exist_ok=True)
    builder = ReportBuilder()

    # Section 1: Cover + blank verso
    part1.build_cover_section(builder.doc)

    # Section 2: Front matter (Roman numerals i..vi)
    part1.build_front_matter(builder)

    # Section 3: Main Body (Arabic numerals 1..N)
    sec3 = builder.doc.add_section()
    ox.configure_section_geometry(sec3)
    ox.clear_section_borders(sec3)
    ox.set_section_page_numbering(sec3, fmt="decimal", start=1)
    ox.set_centered_page_number_footer(sec3)

    part1.build_chapter_1(builder)
    part1.build_chapter_2(builder)
    part1.build_chapter_3(builder)
    part2.build_chapter_4(builder)
    part2.build_chapter_5(builder)
    part2.build_chapter_6_and_refs(builder)

    # Populate clickable TOC, LOF, LOT
    builder.populate_front_lists()

    builder.doc.save(DOCX_PATH)
    print(f"Saved initial DOCX: {DOCX_PATH}")
    print(f"TOC items: {len(builder.toc_items)}, LOF items: {len(builder.lof_items)}, LOT items: {len(builder.lot_items)}")

    # Update PAGEREF fields & export PDF via Microsoft Word COM
    update_fields_and_export_pdf(DOCX_PATH, PDF_PATH)


if __name__ == "__main__":
    main()
