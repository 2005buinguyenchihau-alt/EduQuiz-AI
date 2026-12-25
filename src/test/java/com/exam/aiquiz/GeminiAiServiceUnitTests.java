package com.exam.aiquiz;

import com.exam.aiquiz.dto.AiQuestionPreviewDTO;
import com.exam.aiquiz.dto.AiWeakSpotPracticeResponseDTO;
import com.exam.aiquiz.dto.ExamResultResponseDTO;
import com.exam.aiquiz.dto.OptionResultDetailDTO;
import com.exam.aiquiz.dto.QuestionResultDetailDTO;
import com.exam.aiquiz.enums.DifficultyLevel;
import com.exam.aiquiz.enums.OptionLabel;
import com.exam.aiquiz.enums.QuestionType;
import com.exam.aiquiz.exception.BusinessRuleException;
import com.exam.aiquiz.service.AiConfigService;
import com.exam.aiquiz.service.impl.GeminiAiServiceImpl;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.test.web.client.MockRestServiceServer;
import org.springframework.web.client.RestClient;

import java.net.SocketTimeoutException;
import java.nio.charset.StandardCharsets;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.*;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withStatus;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withSuccess;

@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class GeminiAiServiceUnitTests {

    @Mock
    private AiConfigService aiConfigService;

    private RestClient restClient;
    private MockRestServiceServer mockServer;
    private ObjectMapper objectMapper;
    private GeminiAiServiceImpl geminiAiService;

    private static final String DEFAULT_TEST_KEY = "AIzaSyTestApiKey";
    private static final String EXPECTED_URL =
            "https://generativelanguage.googleapis.com/v1beta/models/gemini-2.5-flash:generateContent?key=" + DEFAULT_TEST_KEY;

    @BeforeEach
    void setUp() {
        objectMapper = new ObjectMapper();
        RestClient.Builder builder = RestClient.builder();
        mockServer = MockRestServiceServer.bindTo(builder).build();
        restClient = builder.build();

        geminiAiService = new GeminiAiServiceImpl(restClient, objectMapper, aiConfigService);
        when(aiConfigService.getEffectiveApiKey()).thenReturn(DEFAULT_TEST_KEY);
        when(aiConfigService.getEffectiveModel()).thenReturn("gemini-2.5-flash");
        when(aiConfigService.getEffectiveBaseUrl()).thenReturn("https://generativelanguage.googleapis.com/v1beta/models");
    }

    private void expectGeminiSuccess(String questionsJsonArray, MediaType responseMediaType) {
        String apiJson = """
                {
                  "candidates": [
                    {
                      "content": {
                        "parts": [
                          {
                            "text": %s
                          }
                        ],
                        "role": "model"
                      },
                      "finishReason": "STOP"
                    }
                  ]
                }
                """.formatted(objectMapper.valueToTree(questionsJsonArray).toString());

        mockServer.expect(requestTo(EXPECTED_URL))
                .andExpect(method(HttpMethod.POST))
                .andExpect(header(HttpHeaders.ACCEPT, MediaType.APPLICATION_JSON_VALUE))
                .andExpect(header(HttpHeaders.ACCEPT_ENCODING, "identity"))
                .andRespond(withSuccess(apiJson.getBytes(StandardCharsets.UTF_8), responseMediaType));
    }

    @Test
    @DisplayName("1. Chưa cấu hình API Key -> ném BusinessRuleException")
    void testGenerateQuestions_MissingApiKey() {
        when(aiConfigService.getEffectiveApiKey()).thenReturn(null);

        assertThatThrownBy(() -> geminiAiService.generateQuestions("sample text", 5, DifficultyLevel.MEDIUM, QuestionType.SINGLE_CHOICE))
                .isInstanceOf(BusinessRuleException.class)
                .hasMessageContaining("Chưa cấu hình Google Gemini API Key");
    }

    @Test
    @DisplayName("2. Nội dung văn bản trích xuất rỗng -> ném BusinessRuleException")
    void testGenerateQuestions_EmptyExtractedText() {
        assertThatThrownBy(() -> geminiAiService.generateQuestions("   ", 5, DifficultyLevel.MEDIUM, QuestionType.SINGLE_CHOICE))
                .isInstanceOf(BusinessRuleException.class)
                .hasMessageContaining("Nội dung tài liệu rỗng");
    }

    @Test
    @DisplayName("3. Sinh câu hỏi SINGLE_CHOICE thành công và phân tích đúng")
    void testGenerateQuestions_SingleChoiceSuccess() {
        String jsonPayload = """
                [
                  {
                    "content": "Giao thức nào hoạt động ở tầng Transport trong mô hình TCP/IP?",
                    "questionType": "SINGLE_CHOICE",
                    "difficultyLevel": "MEDIUM",
                    "explanation": "TCP và UDP là 2 giao thức cốt lõi của tầng Giao vận.",
                    "options": [
                      {"optionLabel": "A", "optionContent": "TCP", "isCorrect": true},
                      {"optionLabel": "B", "optionContent": "IP", "isCorrect": false},
                      {"optionLabel": "C", "optionContent": "HTTP", "isCorrect": false},
                      {"optionLabel": "D", "optionContent": "Ethernet", "isCorrect": false}
                    ]
                  }
                ]
                """;

        expectGeminiSuccess(jsonPayload, MediaType.APPLICATION_JSON);

        List<AiQuestionPreviewDTO> result = geminiAiService.generateQuestions(
                "Noi dung bai hoc ve mang may tinh...", 1, DifficultyLevel.MEDIUM, QuestionType.SINGLE_CHOICE
        );

        assertThat(result).hasSize(1);
        AiQuestionPreviewDTO q = result.get(0);
        assertThat(q.getContent()).contains("Giao thức nào hoạt động ở tầng Transport");
        assertThat(q.getQuestionType()).isEqualTo(QuestionType.SINGLE_CHOICE);
        assertThat(q.getDifficultyLevel()).isEqualTo(DifficultyLevel.MEDIUM);
        assertThat(q.isSelected()).isTrue();
        assertThat(q.getOptions()).hasSize(4);
        assertThat(q.getOptions().stream().filter(o -> o.isCorrect()).count()).isEqualTo(1);
        mockServer.verify();
    }

    @Test
    @DisplayName("4. Sinh câu hỏi MULTIPLE_CHOICE thành công (nhiều đáp án đúng)")
    void testGenerateQuestions_MultipleChoiceSuccess() {
        String jsonPayload = """
                [
                  {
                    "content": "Những ngôn ngữ nào hỗ trợ hướng đối tượng (OOP)?",
                    "questionType": "MULTIPLE_CHOICE",
                    "difficultyLevel": "EASY",
                    "explanation": "Java và C++ đều là OOP.",
                    "options": [
                      {"optionLabel": "A", "optionContent": "Java", "isCorrect": true},
                      {"optionLabel": "B", "optionContent": "C++", "isCorrect": true},
                      {"optionLabel": "C", "optionContent": "Assembly", "isCorrect": false},
                      {"optionLabel": "D", "optionContent": "HTML", "isCorrect": false}
                    ]
                  }
                ]
                """;

        expectGeminiSuccess(jsonPayload, MediaType.APPLICATION_JSON);

        List<AiQuestionPreviewDTO> result = geminiAiService.generateQuestions(
                "Lap trinh huong doi tuong...", 1, DifficultyLevel.EASY, QuestionType.MULTIPLE_CHOICE
        );

        assertThat(result).hasSize(1);
        assertThat(result.get(0).getOptions().stream().filter(o -> o.isCorrect()).count()).isEqualTo(2);
    }

    @Test
    @DisplayName("5. Sinh câu hỏi TRUE_FALSE thành công")
    void testGenerateQuestions_TrueFalseSuccess() {
        String jsonPayload = """
                [
                  {
                    "content": "Spring Boot yêu cầu bắt buộc phải có máy chủ bên ngoài để chạy.",
                    "questionType": "TRUE_FALSE",
                    "difficultyLevel": "EASY",
                    "explanation": "Spring Boot có sẵn embedded server như Tomcat.",
                    "options": [
                      {"optionLabel": "A", "optionContent": "Đúng", "isCorrect": false},
                      {"optionLabel": "B", "optionContent": "Sai", "isCorrect": true}
                    ]
                  }
                ]
                """;

        expectGeminiSuccess(jsonPayload, MediaType.APPLICATION_JSON);

        List<AiQuestionPreviewDTO> result = geminiAiService.generateQuestions(
                "Kien truc Spring Boot...", 1, DifficultyLevel.EASY, QuestionType.TRUE_FALSE
        );

        assertThat(result).hasSize(1);
        assertThat(result.get(0).getOptions()).hasSize(2);
        assertThat(result.get(0).getOptions().get(1).isCorrect()).isTrue();
    }

    @Test
    @DisplayName("6. Xử lý phản hồi có bọc markdown code block ```json ... ``` và content-type octet-stream")
    void testGenerateQuestions_HandlesMarkdownFence() {
        String jsonWithFence = "```json\n" + """
                [
                  {
                    "content": "Cau hoi co boc code fence",
                    "questionType": "SINGLE_CHOICE",
                    "difficultyLevel": "MEDIUM",
                    "explanation": "Giai thich",
                    "options": [
                      {"optionLabel": "A", "optionContent": "Dap an dung", "isCorrect": true},
                      {"optionLabel": "B", "optionContent": "Dap an sai", "isCorrect": false}
                    ]
                  }
                ]
                """ + "\n```";

        expectGeminiSuccess(jsonWithFence, MediaType.APPLICATION_OCTET_STREAM);

        List<AiQuestionPreviewDTO> result = geminiAiService.generateQuestions(
                "Sample context", 1, DifficultyLevel.MEDIUM, QuestionType.SINGLE_CHOICE
        );

        assertThat(result).hasSize(1);
        assertThat(result.get(0).getContent()).isEqualTo("Cau hoi co boc code fence");
    }

    @Test
    @DisplayName("7. Lỗi HTTP 400 từ Gemini -> ném BusinessRuleException phù hợp")
    void testGenerateQuestions_Http400Error() {
        mockServer.expect(requestTo(EXPECTED_URL))
                .andExpect(method(HttpMethod.POST))
                .andRespond(withStatus(HttpStatus.BAD_REQUEST)
                        .contentType(MediaType.APPLICATION_JSON)
                        .body("{\"error\":{\"code\":400,\"message\":\"Invalid token limit\"}}"));

        assertThatThrownBy(() -> geminiAiService.generateQuestions("context", 1, DifficultyLevel.MEDIUM, QuestionType.SINGLE_CHOICE))
                .isInstanceOf(BusinessRuleException.class)
                .hasMessageContaining("Yêu cầu gửi tới Gemini API không hợp lệ")
                .hasMessageContaining("Invalid token limit");
    }

    @Test
    @DisplayName("8. Lỗi HTTP 401 hoặc 403 (Sai API key) -> ném BusinessRuleException")
    void testGenerateQuestions_Http401Error() {
        mockServer.expect(requestTo(EXPECTED_URL))
                .andExpect(method(HttpMethod.POST))
                .andRespond(withStatus(HttpStatus.UNAUTHORIZED)
                        .contentType(MediaType.APPLICATION_OCTET_STREAM)
                        .body("{\"error\":{\"code\":401,\"message\":\"API key not valid\"}}".getBytes(StandardCharsets.UTF_8)));

        assertThatThrownBy(() -> geminiAiService.generateQuestions("context", 1, DifficultyLevel.MEDIUM, QuestionType.SINGLE_CHOICE))
                .isInstanceOf(BusinessRuleException.class)
                .hasMessageContaining("Google Gemini API Key không hợp lệ");
    }

    @Test
    @DisplayName("9. Lỗi HTTP 429 (Hết Quota/Rate limit) -> ném BusinessRuleException")
    void testGenerateQuestions_Http429Error() {
        mockServer.expect(requestTo(EXPECTED_URL))
                .andExpect(method(HttpMethod.POST))
                .andRespond(withStatus(HttpStatus.TOO_MANY_REQUESTS)
                        .contentType(MediaType.APPLICATION_JSON)
                        .body("{\"error\":{\"code\":429,\"message\":\"Quota exceeded\"}}"));

        assertThatThrownBy(() -> geminiAiService.generateQuestions("context", 1, DifficultyLevel.MEDIUM, QuestionType.SINGLE_CHOICE))
                .isInstanceOf(BusinessRuleException.class)
                .hasMessageContaining("vượt quá hạn mức truy vấn");
    }

    @Test
    @DisplayName("10. Lỗi Timeout/Mạng -> ném BusinessRuleException")
    void testGenerateQuestions_TimeoutError() {
        mockServer.expect(requestTo(EXPECTED_URL))
                .andExpect(method(HttpMethod.POST))
                .andRespond(request -> {
                    throw new SocketTimeoutException("Connection timed out");
                });

        assertThatThrownBy(() -> geminiAiService.generateQuestions("context", 1, DifficultyLevel.MEDIUM, QuestionType.SINGLE_CHOICE))
                .isInstanceOf(BusinessRuleException.class)
                .hasMessageContaining("Quá thời gian kết nối tới máy chủ Google Gemini");
    }

    @Test
    @DisplayName("11. Lấy key động dạng AQ.Ab8... từ AiConfigService và gọi đúng query param ?key=")
    void testGenerateQuestions_UsesDynamicKeyFromAiConfigService() {
        String aqKey = "AQ.Ab8DynamicGeneratorKey";
        when(aiConfigService.getEffectiveApiKey()).thenReturn(aqKey);
        String singleQuestionJson = """
                [
                  {
                    "content": "Java 21 thuộc loại ngôn ngữ nào?",
                    "explanation": "Java là ngôn ngữ lập trình hướng đối tượng.",
                    "options": [
                      { "optionLabel": "A", "optionContent": "Hướng đối tượng", "isCorrect": true },
                      { "optionLabel": "B", "optionContent": "Thuần CSS", "isCorrect": false },
                      { "optionLabel": "C", "optionContent": "Markup", "isCorrect": false },
                      { "optionLabel": "D", "optionContent": "Shell", "isCorrect": false }
                    ]
                  }
                ]
                """;
        String apiJson = """
                {"candidates":[{"content":{"parts":[{"text":%s}],"role":"model"},"finishReason":"STOP"}]}
                """.formatted(objectMapper.valueToTree(singleQuestionJson).toString());

        mockServer.expect(requestTo("https://generativelanguage.googleapis.com/v1beta/models/gemini-2.5-flash:generateContent?key=" + aqKey))
                .andExpect(method(HttpMethod.POST))
                .andRespond(withSuccess(apiJson.getBytes(StandardCharsets.UTF_8), MediaType.APPLICATION_OCTET_STREAM));

        List<AiQuestionPreviewDTO> results = geminiAiService.generateQuestions(
                "Java 21", 1, DifficultyLevel.EASY, QuestionType.SINGLE_CHOICE);

        assertThat(results).hasSize(1);
        mockServer.verify();
    }

    @Test
    @DisplayName("12. Khi AiConfigService trả null -> không gọi HTTP tới Gemini")
    void testGenerateQuestions_NullEffectiveKeyRejected() {
        when(aiConfigService.getEffectiveApiKey()).thenReturn(null);

        assertThatThrownBy(() -> geminiAiService.generateQuestions("sample text", 2, DifficultyLevel.MEDIUM, QuestionType.SINGLE_CHOICE))
                .isInstanceOf(BusinessRuleException.class)
                .hasMessageContaining("Chưa cấu hình Google Gemini API Key");

        mockServer.verify();
    }

    @Test
    @DisplayName("13. Dùng Groq/OpenAI-compatible sinh câu hỏi PDF thành công qua /chat/completions")
    void testGenerateQuestions_GroqOpenAiCompatible() {
        when(aiConfigService.getEffectiveProvider()).thenReturn(AiConfigService.PROVIDER_GROQ);
        when(aiConfigService.getEffectiveApiKey()).thenReturn("gsk_live_test_key");
        when(aiConfigService.getEffectiveModel()).thenReturn("llama-3.3-70b-versatile");
        when(aiConfigService.getEffectiveBaseUrl()).thenReturn(AiConfigService.GROQ_BASE_URL);

        String questionsJson = """
                [
                  {
                    "content": "HTTP hoạt động ở tầng nào?",
                    "explanation": "HTTP là giao thức tầng Ứng dụng.",
                    "options": [
                      { "optionLabel": "A", "optionContent": "Application", "isCorrect": true },
                      { "optionLabel": "B", "optionContent": "Network", "isCorrect": false }
                    ]
                  }
                ]
                """;
        String openAiPayload = """
                {"choices":[{"message":{"content":%s}}]}
                """.formatted(objectMapper.valueToTree(questionsJson).toString());

        mockServer.expect(requestTo("https://api.groq.com/openai/v1/chat/completions"))
                .andExpect(method(HttpMethod.POST))
                .andExpect(header(HttpHeaders.AUTHORIZATION, "Bearer gsk_live_test_key"))
                .andRespond(withSuccess(openAiPayload, MediaType.APPLICATION_JSON));

        List<AiQuestionPreviewDTO> results = geminiAiService.generateQuestions(
                "HTTP protocol", 1, DifficultyLevel.EASY, QuestionType.SINGLE_CHOICE);

        assertThat(results).hasSize(1);
        assertThat(results.get(0).getContent()).isEqualTo("HTTP hoạt động ở tầng nào?");
        mockServer.verify();
    }

    @Test
    @DisplayName("14. generateWeakSpotPractice phân tích câu sai và tạo bộ câu luyện tập đúng cấu trúc")
    void testGenerateWeakSpotPractice_WithWrongQuestions_Success() {
        String practiceJson = """
                {
                  "diagnosis": "Bạn cần ôn lại cách dùng HAVING và LEFT JOIN trong SQL.",
                  "weakTopics": ["HAVING vs WHERE", "LEFT JOIN"],
                  "questions": [
                    {
                      "content": "Mệnh đề nào lọc kết quả sau GROUP BY?",
                      "questionType": "SINGLE_CHOICE",
                      "difficultyLevel": "MEDIUM",
                      "explanation": "HAVING lọc theo nhóm sau GROUP BY.",
                      "options": [
                        {"optionLabel": "A", "optionContent": "WHERE", "isCorrect": false},
                        {"optionLabel": "B", "optionContent": "HAVING", "isCorrect": true},
                        {"optionLabel": "C", "optionContent": "ORDER BY", "isCorrect": false},
                        {"optionLabel": "D", "optionContent": "LIMIT", "isCorrect": false}
                      ]
                    }
                  ]
                }
                """;
        expectGeminiSuccess(practiceJson, MediaType.APPLICATION_JSON);

        ExamResultResponseDTO examResult = ExamResultResponseDTO.builder()
                .attemptId(1L)
                .examTitle("Kiểm tra CSDL")
                .subjectCode("CS201")
                .subjectName("Cơ sở dữ liệu")
                .totalScore(5.0)
                .correctCount(1)
                .totalQuestions(2)
                .questions(List.of(
                        QuestionResultDetailDTO.builder()
                                .questionId(10L)
                                .questionOrder(1)
                                .content("Mệnh đề nào lọc sau khi gom nhóm?")
                                .isCorrect(false)
                                .explanation("HAVING lọc sau GROUP BY.")
                                .options(List.of(
                                        OptionResultDetailDTO.builder().optionLabel(OptionLabel.A).optionContent("WHERE").selectedByStudent(true).isCorrectOption(false).build(),
                                        OptionResultDetailDTO.builder().optionLabel(OptionLabel.B).optionContent("HAVING").selectedByStudent(false).isCorrectOption(true).build()
                                ))
                                .build(),
                        QuestionResultDetailDTO.builder()
                                .questionId(11L)
                                .questionOrder(2)
                                .content("Khóa chính có được NULL không?")
                                .isCorrect(true)
                                .options(List.of(
                                        OptionResultDetailDTO.builder().optionLabel(OptionLabel.A).optionContent("Không").selectedByStudent(true).isCorrectOption(true).build()
                                ))
                                .build()
                ))
                .build();

        AiWeakSpotPracticeResponseDTO response = geminiAiService.generateWeakSpotPractice(examResult);

        assertThat(response.isSuccess()).isTrue();
        assertThat(response.isChallengeMode()).isFalse();
        assertThat(response.getDiagnosis()).contains("HAVING");
        assertThat(response.getWeakTopics()).containsExactly("HAVING vs WHERE", "LEFT JOIN");
        assertThat(response.getQuestions()).hasSize(1);
        assertThat(response.getQuestions().get(0).getOptions()).hasSize(4);
        mockServer.verify();
    }

    @Test
    @DisplayName("15. generateWeakSpotPractice chuyển sang chế độ nâng cao khi làm đúng 100%")
    void testGenerateWeakSpotPractice_AllCorrect_EntersChallengeMode() {
        String practiceJson = """
                {
                  "diagnosis": "Bạn đã làm đúng 100%.",
                  "weakTopics": ["Tối ưu truy vấn"],
                  "questions": [
                    {
                      "content": "Tình huống nào cần Composite Index?",
                      "questionType": "SINGLE_CHOICE",
                      "difficultyLevel": "HARD",
                      "explanation": "Composite Index tối ưu truy vấn nhiều cột.",
                      "options": [
                        {"optionLabel": "A", "optionContent": "Truy vấn lọc đồng thời theo (A, B)", "isCorrect": true},
                        {"optionLabel": "B", "optionContent": "Bảng chỉ có 5 dòng", "isCorrect": false}
                      ]
                    }
                  ]
                }
                """;
        expectGeminiSuccess(practiceJson, MediaType.APPLICATION_JSON);

        ExamResultResponseDTO examResult = ExamResultResponseDTO.builder()
                .attemptId(2L)
                .examTitle("Kiểm tra CSDL")
                .subjectCode("CS201")
                .subjectName("Cơ sở dữ liệu")
                .totalScore(10.0)
                .correctCount(1)
                .totalQuestions(1)
                .questions(List.of(
                        QuestionResultDetailDTO.builder()
                                .questionId(11L)
                                .questionOrder(1)
                                .content("Khóa chính có được NULL không?")
                                .isCorrect(true)
                                .options(List.of(
                                        OptionResultDetailDTO.builder().optionLabel(OptionLabel.A).optionContent("Không").selectedByStudent(true).isCorrectOption(true).build()
                                ))
                                .build()
                ))
                .build();

        AiWeakSpotPracticeResponseDTO response = geminiAiService.generateWeakSpotPractice(examResult);

        assertThat(response.isSuccess()).isTrue();
        assertThat(response.isChallengeMode()).isTrue();
        assertThat(response.getQuestions()).hasSize(1);
        mockServer.verify();
    }

    @Test
    @DisplayName("16. Tự động sửa JSON lỗi trailing comma / bị cắt cụt ở cuối mảng và vẫn parse được câu hoàn chỉnh")
    void testGenerateQuestions_RepairsTrailingCommaAndTruncatedArray() {
        String truncatedJson = """
                [
                  {
                    "content": "Câu hoàn chỉnh thứ 1?",
                    "explanation": "Giải thích 1",
                    "options": [
                      {"optionLabel": "A", "optionContent": "Đúng", "isCorrect": true,},
                      {"optionLabel": "B", "optionContent": "Sai", "isCorrect": false,}
                    ],
                  },
                  {
                    "content": "Câu bị cắt cụt giữa chừng
                """;
        expectGeminiSuccess(truncatedJson, MediaType.APPLICATION_JSON);

        List<AiQuestionPreviewDTO> result = geminiAiService.generateQuestions(
                "Tài liệu ngắn", 2, DifficultyLevel.MEDIUM, QuestionType.SINGLE_CHOICE
        );

        assertThat(result).hasSize(1);
        assertThat(result.get(0).getContent()).isEqualTo("Câu hoàn chỉnh thứ 1?");
        mockServer.verify();
    }

    @Test
    @DisplayName("17. Retry 1 lần khi phản hồi AI lần đầu hỏng hoàn toàn JSON rồi thành công ở lần 2")
    void testGenerateQuestions_RetriesOnceOnMalformedJson() {
        expectGeminiSuccess("Đây không phải JSON hợp lệ chút nào!", MediaType.APPLICATION_JSON);
        String validJson = """
                [
                  {
                    "content": "Câu hỏi sau khi retry",
                    "explanation": "Giải thích",
                    "options": [
                      {"optionLabel": "A", "optionContent": "Phương án A", "isCorrect": true},
                      {"optionLabel": "B", "optionContent": "Phương án B", "isCorrect": false}
                    ]
                  }
                ]
                """;
        expectGeminiSuccess(validJson, MediaType.APPLICATION_JSON);

        List<AiQuestionPreviewDTO> result = geminiAiService.generateQuestions(
                "Nội dung tài liệu", 1, DifficultyLevel.EASY, QuestionType.SINGLE_CHOICE
        );

        assertThat(result).hasSize(1);
        assertThat(result.get(0).getContent()).isEqualTo("Câu hỏi sau khi retry");
        mockServer.verify();
    }

    @Test
    @DisplayName("18. Tài liệu dài vượt ngưỡng 12.000 ký tự tự động chia chunk và gộp câu hỏi")
    void testGenerateQuestions_ChunksLongDocument() {
        String para = "Chương về kiến trúc phân tán và giao dịch cơ sở dữ liệu quan hệ. ".repeat(120);
        String longDoc = para + "\n\n" + para + "\n\n" + para; // > 20,000 chars -> 2+ chunks

        expectGeminiSuccess("""
                [
                  {"content": "Câu hỏi chunk 1", "explanation": "GT1", "options": [
                    {"optionLabel": "A", "optionContent": "A1", "isCorrect": true},
                    {"optionLabel": "B", "optionContent": "B1", "isCorrect": false}
                  ]}
                ]
                """, MediaType.APPLICATION_JSON);
        expectGeminiSuccess("""
                [
                  {"content": "Câu hỏi chunk 2", "explanation": "GT2", "options": [
                    {"optionLabel": "A", "optionContent": "A2", "isCorrect": true},
                    {"optionLabel": "B", "optionContent": "B2", "isCorrect": false}
                  ]}
                ]
                """, MediaType.APPLICATION_JSON);

        List<AiQuestionPreviewDTO> result = geminiAiService.generateQuestions(
                longDoc, 2, DifficultyLevel.MEDIUM, QuestionType.SINGLE_CHOICE
        );

        assertThat(result).hasSize(2);
        assertThat(result).extracting(AiQuestionPreviewDTO::getContent)
                .containsExactly("Câu hỏi chunk 1", "Câu hỏi chunk 2");
        mockServer.verify();
    }

    @Test
    @DisplayName("19. Multi-chunk bù quota tự động + dedup câu trùng để đạt đủ 4/4 câu yêu cầu")
    void testGenerateQuestions_MultiChunkBackfillAndDedup() {
        String p1 = "Nội dung chi tiết chương 1 về chuẩn hóa cơ sở dữ liệu quan hệ 1NF 2NF 3NF. ".repeat(145);
        String p2 = "Nội dung bổ sung chương 2 về chỉ mục B-Tree và giao dịch ACID. ".repeat(45);
        String longDoc = p1 + "\n\n" + p2; // ~14,500 chars -> 2 chunks

        // Chunk 1 (được giao theo tỷ lệ lớn hơn) chỉ trả về 1 câu
        expectGeminiSuccess("""
                [
                  {"content": "Câu hỏi chuẩn 3NF?", "explanation": "GT1", "options": [
                    {"optionLabel": "A", "optionContent": "Đáp án A", "isCorrect": true},
                    {"optionLabel": "B", "optionContent": "Đáp án B", "isCorrect": false}
                  ]}
                ]
                """, MediaType.APPLICATION_JSON);

        // Chunk 2 (tự động nâng target lên 3) trả 2 câu nhưng 1 câu bị trùng nội dung với chunk 1
        expectGeminiSuccess("""
                [
                  {"content": "Câu hỏi chuẩn 3NF?", "explanation": "Trùng", "options": [
                    {"optionLabel": "A", "optionContent": "Đáp án A", "isCorrect": true},
                    {"optionLabel": "B", "optionContent": "Đáp án B", "isCorrect": false}
                  ]},
                  {"content": "Câu hỏi B-Tree Index?", "explanation": "GT2", "options": [
                    {"optionLabel": "A", "optionContent": "Đáp án A", "isCorrect": true},
                    {"optionLabel": "B", "optionContent": "Đáp án B", "isCorrect": false}
                  ]}
                ]
                """, MediaType.APPLICATION_JSON);

        // Backfill pass bổ sung đúng 2 câu còn thiếu trên chunk dài nhất
        expectGeminiSuccess("""
                [
                  {"content": "Câu hỏi ACID Atomicity?", "explanation": "GT3", "options": [
                    {"optionLabel": "A", "optionContent": "Đáp án A", "isCorrect": true},
                    {"optionLabel": "B", "optionContent": "Đáp án B", "isCorrect": false}
                  ]},
                  {"content": "Câu hỏi Isolation Level?", "explanation": "GT4", "options": [
                    {"optionLabel": "A", "optionContent": "Đáp án A", "isCorrect": true},
                    {"optionLabel": "B", "optionContent": "Đáp án B", "isCorrect": false}
                  ]}
                ]
                """, MediaType.APPLICATION_JSON);

        List<AiQuestionPreviewDTO> result = geminiAiService.generateQuestions(
                longDoc, 4, DifficultyLevel.MEDIUM, QuestionType.SINGLE_CHOICE
        );

        assertThat(result).hasSize(4);
        assertThat(result).extracting(AiQuestionPreviewDTO::getContent)
                .containsExactly("Câu hỏi chuẩn 3NF?", "Câu hỏi B-Tree Index?", "Câu hỏi ACID Atomicity?", "Câu hỏi Isolation Level?");
        mockServer.verify();
    }

    @Test
    @DisplayName("20. Mở khóa phản hồi JSON bọc object {\"questions\": [...]} thay vì array thuần")
    void testGenerateQuestions_UnwrapsQuestionsObjectWrapper() {
        String wrappedJson = """
                {
                  "questions": [
                    {
                      "content": "Câu hỏi được bọc trong object?",
                      "explanation": "Giải thích hợp lệ",
                      "options": [
                        {"optionLabel": "A", "optionContent": "Đúng", "isCorrect": true},
                        {"optionLabel": "B", "optionContent": "Sai", "isCorrect": false}
                      ]
                    }
                  ]
                }
                """;
        expectGeminiSuccess(wrappedJson, MediaType.APPLICATION_JSON);

        List<AiQuestionPreviewDTO> result = geminiAiService.generateQuestions(
                "Tài liệu ngắn", 1, DifficultyLevel.EASY, QuestionType.SINGLE_CHOICE
        );

        assertThat(result).hasSize(1);
        assertThat(result.get(0).getContent()).isEqualTo("Câu hỏi được bọc trong object?");
        mockServer.verify();
    }
}
