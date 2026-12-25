package com.exam.aiquiz.service;

import org.springframework.web.multipart.MultipartFile;

import java.util.List;

public interface PdfExtractorService {

    /**
     * Trích xuất nội dung văn bản từ tệp tin PDF trong khoảng trang chỉ định.
     * Chỉ hỗ trợ PDF có lớp văn bản (chưa hỗ trợ OCR cho PDF scan dạng ảnh).
     *
     * @param file      Tệp PDF tải lên
     * @param startPage Trang bắt đầu (tính từ 1)
     * @param endPage   Trang kết thúc (tính từ 1)
     * @return Chuỗi văn bản đã được làm sạch
     */
    String extractText(MultipartFile file, int startPage, int endPage);

    int getMaxPageRange();

    List<String> splitTextIntoChunks(String text, int maxCharsPerChunk);
}
