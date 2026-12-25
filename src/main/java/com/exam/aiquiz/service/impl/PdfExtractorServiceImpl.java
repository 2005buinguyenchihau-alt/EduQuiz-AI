package com.exam.aiquiz.service.impl;

import com.exam.aiquiz.exception.BusinessRuleException;
import com.exam.aiquiz.service.PdfExtractorService;
import lombok.extern.slf4j.Slf4j;
import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.text.PDFTextStripper;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.util.ArrayList;
import java.util.List;

@Service
@Slf4j
public class PdfExtractorServiceImpl implements PdfExtractorService {

    public static final int DEFAULT_MAX_PAGE_RANGE = 40;
    private static final int MIN_TEXT_LENGTH = 50;
    private static final int MIN_CHARS_PER_PAGE_SCAN_THRESHOLD = 20;

    private final int maxPageRange;

    public PdfExtractorServiceImpl() {
        this(DEFAULT_MAX_PAGE_RANGE);
    }

    @Autowired
    public PdfExtractorServiceImpl(@Value("${pdf.extract.max-pages:" + DEFAULT_MAX_PAGE_RANGE + "}") int maxPageRange) {
        this.maxPageRange = maxPageRange > 0 ? maxPageRange : DEFAULT_MAX_PAGE_RANGE;
    }

    @Override
    public int getMaxPageRange() {
        return maxPageRange;
    }

    @Override
    public String extractText(MultipartFile file, int startPage, int endPage) {
        if (file == null || file.isEmpty()) {
            throw new BusinessRuleException("Vui lòng chọn tệp tin PDF cần bóc tách!");
        }

        String filename = file.getOriginalFilename();
        if (filename == null || !filename.toLowerCase().endsWith(".pdf")) {
            throw new BusinessRuleException("Định dạng tệp không hợp lệ! Vui lòng chỉ tải lên tệp tin PDF (.pdf).");
        }

        try (PDDocument document = PDDocument.load(file.getInputStream())) {
            if (document.isEncrypted()) {
                throw new BusinessRuleException("Tệp tin PDF đã được mã hóa hoặc bảo vệ bằng mật khẩu! Vui lòng mở khóa trước khi tải lên.");
            }

            int totalPages = document.getNumberOfPages();
            if (totalPages <= 0) {
                throw new BusinessRuleException("Tệp tin PDF rỗng, không có trang nào!");
            }

            if (startPage < 1) {
                throw new BusinessRuleException("Trang bắt đầu (" + startPage + ") phải từ trang 1 trở lên!");
            }

            if (startPage > endPage) {
                throw new BusinessRuleException("Trang bắt đầu (" + startPage + ") không được lớn hơn trang kết thúc (" + endPage + ")!");
            }

            if (endPage > totalPages) {
                throw new BusinessRuleException("Trang kết thúc (" + endPage + ") vượt quá tổng số trang của tài liệu (" + totalPages + " trang)!");
            }

            int requestedPages = endPage - startPage + 1;
            if (requestedPages > maxPageRange) {
                throw new BusinessRuleException("Chỉ được trích xuất tối đa " + maxPageRange
                        + " trang mỗi lần (bạn đang chọn " + requestedPages + " trang) để đảm bảo hiệu năng và giới hạn dữ liệu AI!");
            }

            PDFTextStripper stripper = new PDFTextStripper();
            stripper.setStartPage(startPage);
            stripper.setEndPage(endPage);
            String text = stripper.getText(document);

            if (text == null) {
                text = "";
            }

            // Làm sạch các ký tự điều khiển ASCII không in được (trừ xuống dòng, tab)
            text = text.replaceAll("[\\x00-\\x08\\x0B\\x0C\\x0E-\\x1F]", "");
            text = text.trim();

            if (text.length() < MIN_TEXT_LENGTH
                    || (requestedPages >= 3 && (text.length() / requestedPages) < MIN_CHARS_PER_PAGE_SCAN_THRESHOLD)) {
                throw new BusinessRuleException("Không thể trích xuất văn bản từ tài liệu PDF (nội dung trích xuất quá ngắn hoặc rỗng, chỉ có "
                        + text.length() + " ký tự trên " + requestedPages + " trang). File PDF có thể là tài liệu scan dạng hình ảnh — hệ thống hiện chưa hỗ trợ OCR cho PDF scan!");
            }

            log.info("Trích xuất thành công {} ký tự từ trang {} đến {} của file '{}'",
                    text.length(), startPage, endPage, filename);
            return text;

        } catch (IOException e) {
            log.error("Lỗi khi đọc file PDF '{}': {}", filename, e.getMessage(), e);
            throw new BusinessRuleException("Lỗi khi đọc tệp tin PDF: " + e.getMessage());
        }
    }

    @Override
    public List<String> splitTextIntoChunks(String text, int maxCharsPerChunk) {
        if (text == null || text.isBlank()) {
            return List.of();
        }
        int budget = Math.max(500, maxCharsPerChunk);
        String normalized = text.trim();
        if (normalized.length() <= budget) {
            return List.of(normalized);
        }

        List<String> chunks = new ArrayList<>();
        String[] paragraphs = normalized.split("\\R{2,}");
        StringBuilder current = new StringBuilder();

        for (String para : paragraphs) {
            String trimmedPara = para.trim();
            if (trimmedPara.isEmpty()) {
                continue;
            }
            if (trimmedPara.length() > budget) {
                if (!current.isEmpty()) {
                    chunks.add(current.toString().trim());
                    current.setLength(0);
                }
                int idx = 0;
                while (idx < trimmedPara.length()) {
                    int end = Math.min(trimmedPara.length(), idx + budget);
                    if (end < trimmedPara.length()) {
                        int lastSpace = trimmedPara.lastIndexOf(' ', end);
                        if (lastSpace > idx + (budget / 2)) {
                            end = lastSpace;
                        }
                    }
                    chunks.add(trimmedPara.substring(idx, end).trim());
                    idx = end;
                }
                continue;
            }

            if (current.length() + trimmedPara.length() + 2 > budget && !current.isEmpty()) {
                chunks.add(current.toString().trim());
                current.setLength(0);
            }
            if (!current.isEmpty()) {
                current.append("\n\n");
            }
            current.append(trimmedPara);
        }

        if (!current.isEmpty()) {
            chunks.add(current.toString().trim());
        }
        return chunks;
    }
}
