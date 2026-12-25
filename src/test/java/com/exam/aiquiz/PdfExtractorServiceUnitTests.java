package com.exam.aiquiz;

import com.exam.aiquiz.exception.BusinessRuleException;
import com.exam.aiquiz.service.impl.PdfExtractorServiceImpl;
import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.pdmodel.PDPage;
import org.apache.pdfbox.pdmodel.PDPageContentStream;
import org.apache.pdfbox.pdmodel.font.PDType1Font;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockMultipartFile;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class PdfExtractorServiceUnitTests {

    private PdfExtractorServiceImpl pdfExtractorService;

    @BeforeEach
    void setUp() {
        pdfExtractorService = new PdfExtractorServiceImpl();
    }

    private byte[] createSamplePdfBytes(int numberOfPages, String pageContent) throws IOException {
        try (PDDocument document = new PDDocument();
             ByteArrayOutputStream baos = new ByteArrayOutputStream()) {

            for (int i = 0; i < numberOfPages; i++) {
                PDPage page = new PDPage();
                document.addPage(page);

                try (PDPageContentStream stream = new PDPageContentStream(document, page)) {
                    stream.beginText();
                    stream.setFont(PDType1Font.HELVETICA_BOLD, 12);
                    stream.newLineAtOffset(50, 700);
                    stream.showText(pageContent + " - Page " + (i + 1));
                    stream.endText();
                }
            }
            document.save(baos);
            return baos.toByteArray();
        }
    }

    @Test
    @DisplayName("1. Trích xuất PDF hợp lệ thành công")
    void testExtractText_Success() throws IOException {
        String longText = "Day la doan van ban giao trinh chuyen sau dung de kiem thu chuc nang trich xuat noi dung PDF";
        byte[] pdfBytes = createSamplePdfBytes(3, longText);
        MockMultipartFile file = new MockMultipartFile("file", "sample.pdf", "application/pdf", pdfBytes);

        String result = pdfExtractorService.extractText(file, 1, 2);

        assertThat(result).isNotBlank();
        assertThat(result).contains("Day la doan van ban");
        assertThat(result.length()).isGreaterThanOrEqualTo(50);
    }

    @Test
    @DisplayName("2. Tệp PDF null hoặc rỗng -> ném BusinessRuleException")
    void testExtractText_NullOrEmptyFile() {
        assertThatThrownBy(() -> pdfExtractorService.extractText(null, 1, 2))
                .isInstanceOf(BusinessRuleException.class)
                .hasMessageContaining("Vui lòng chọn tệp tin PDF");

        MockMultipartFile emptyFile = new MockMultipartFile("file", "empty.pdf", "application/pdf", new byte[0]);
        assertThatThrownBy(() -> pdfExtractorService.extractText(emptyFile, 1, 2))
                .isInstanceOf(BusinessRuleException.class)
                .hasMessageContaining("Vui lòng chọn tệp tin PDF");
    }

    @Test
    @DisplayName("3. Tệp không có đuôi .pdf -> ném BusinessRuleException")
    void testExtractText_InvalidExtension() {
        MockMultipartFile file = new MockMultipartFile("file", "document.docx", "application/msword", "test content".getBytes());
        assertThatThrownBy(() -> pdfExtractorService.extractText(file, 1, 2))
                .isInstanceOf(BusinessRuleException.class)
                .hasMessageContaining("Định dạng tệp không hợp lệ");
    }

    @Test
    @DisplayName("4. Trang bắt đầu < 1 -> ném BusinessRuleException")
    void testExtractText_StartPageLessThanOne() throws IOException {
        byte[] pdfBytes = createSamplePdfBytes(2, "Test content exceeding fifty characters minimum requirement for test");
        MockMultipartFile file = new MockMultipartFile("file", "sample.pdf", "application/pdf", pdfBytes);

        assertThatThrownBy(() -> pdfExtractorService.extractText(file, 0, 1))
                .isInstanceOf(BusinessRuleException.class)
                .hasMessageContaining("Trang bắt đầu (0) phải từ trang 1 trở lên");
    }

    @Test
    @DisplayName("5. Trang bắt đầu > trang kết thúc -> ném BusinessRuleException")
    void testExtractText_StartPageGreaterThanEndPage() throws IOException {
        byte[] pdfBytes = createSamplePdfBytes(3, "Test content exceeding fifty characters minimum requirement for test");
        MockMultipartFile file = new MockMultipartFile("file", "sample.pdf", "application/pdf", pdfBytes);

        assertThatThrownBy(() -> pdfExtractorService.extractText(file, 3, 1))
                .isInstanceOf(BusinessRuleException.class)
                .hasMessageContaining("không được lớn hơn trang kết thúc");
    }

    @Test
    @DisplayName("6. Trang kết thúc > tổng số trang -> ném BusinessRuleException")
    void testExtractText_EndPageGreaterThanTotalPages() throws IOException {
        byte[] pdfBytes = createSamplePdfBytes(2, "Test content exceeding fifty characters minimum requirement for test");
        MockMultipartFile file = new MockMultipartFile("file", "sample.pdf", "application/pdf", pdfBytes);

        assertThatThrownBy(() -> pdfExtractorService.extractText(file, 1, 10))
                .isInstanceOf(BusinessRuleException.class)
                .hasMessageContaining("vượt quá tổng số trang");
    }

    @Test
    @DisplayName("7. Khoảng trang trích xuất > giới hạn cấu hình (mặc định 40 trang) -> ném BusinessRuleException")
    void testExtractText_PageRangeExceedsLimit() throws IOException {
        byte[] pdfBytes = createSamplePdfBytes(45, "Test content exceeding fifty characters minimum requirement for test");
        MockMultipartFile file = new MockMultipartFile("file", "large.pdf", "application/pdf", pdfBytes);

        assertThatThrownBy(() -> pdfExtractorService.extractText(file, 1, 41))
                .isInstanceOf(BusinessRuleException.class)
                .hasMessageContaining("Chỉ được trích xuất tối đa 40 trang mỗi lần");
    }

    @Test
    @DisplayName("8. Nội dung trích xuất quá ngắn (< 50 ký tự hoặc mật độ thấp như PDF scan) -> ném BusinessRuleException kèm ghi chú OCR")
    void testExtractText_TooShortContent() throws IOException {
        byte[] pdfBytes = createSamplePdfBytes(1, "Ngan");
        MockMultipartFile file = new MockMultipartFile("file", "short.pdf", "application/pdf", pdfBytes);

        assertThatThrownBy(() -> pdfExtractorService.extractText(file, 1, 1))
                .isInstanceOf(BusinessRuleException.class)
                .hasMessageContaining("chưa hỗ trợ OCR");
    }

    @Test
    @DisplayName("9. splitTextIntoChunks chia văn bản dài theo ranh giới đoạn văn bản")
    void testSplitTextIntoChunks() {
        String p1 = "Doan mot ".repeat(60);
        String p2 = "Doan hai ".repeat(60);
        String full = p1 + "\n\n" + p2;

        List<String> chunks = pdfExtractorService.splitTextIntoChunks(full, 600);
        assertThat(chunks).hasSizeGreaterThanOrEqualTo(2);
        assertThat(chunks.get(0)).contains("Doan mot");
    }
}
