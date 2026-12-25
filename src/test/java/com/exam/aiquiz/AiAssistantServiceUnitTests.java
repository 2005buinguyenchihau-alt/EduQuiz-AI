package com.exam.aiquiz;

import com.exam.aiquiz.config.GeminiConfig;
import com.exam.aiquiz.enums.RoleName;
import com.exam.aiquiz.exception.BusinessRuleException;
import com.exam.aiquiz.service.AiConfigService;
import com.exam.aiquiz.service.impl.AiAssistantServiceImpl;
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

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.hamcrest.Matchers.containsString;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.*;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withStatus;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withSuccess;

@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class AiAssistantServiceUnitTests {

    @Mock
    private AiConfigService aiConfigService;

    private RestClient restClient;
    private MockRestServiceServer mockServer;
    private ObjectMapper objectMapper;
    private AiAssistantServiceImpl aiAssistantService;

    private static final String DEFAULT_TEST_KEY = "AIzaSyTestAssistantKey";
    private static final String EXPECTED_URL =
            "https://generativelanguage.googleapis.com/v1beta/models/gemini-2.5-flash:generateContent?key=" + DEFAULT_TEST_KEY;

    @BeforeEach
    void setUp() {
        objectMapper = new ObjectMapper();
        RestClient.Builder builder = RestClient.builder();
        mockServer = MockRestServiceServer.bindTo(builder).build();
        restClient = builder.build();

        aiAssistantService = new AiAssistantServiceImpl(restClient, objectMapper, aiConfigService);
        when(aiConfigService.getEffectiveApiKey()).thenReturn(DEFAULT_TEST_KEY);
        when(aiConfigService.getEffectiveModel()).thenReturn("gemini-2.5-flash");
        when(aiConfigService.getEffectiveBaseUrl()).thenReturn("https://generativelanguage.googleapis.com/v1beta/models");
    }

    private String wrapGeminiReply(String text) {
        return """
                {
                  "candidates": [
                    {
                      "content": {
                        "parts": [
                          { "text": %s }
                        ],
                        "role": "model"
                      }
                    }
                  ]
                }
                """.formatted(objectMapper.valueToTree(text).toString());
    }

    @Test
    @DisplayName("1. Thiếu GEMINI_API_KEY -> ném BusinessRuleException thân thiện")
    void testChat_MissingApiKey() {
        when(aiConfigService.getEffectiveApiKey()).thenReturn(null);

        assertThatThrownBy(() -> aiAssistantService.chat("Xin chào", RoleName.ROLE_TEACHER))
                .isInstanceOf(BusinessRuleException.class)
                .hasMessageContaining("GEMINI_API_KEY");

        mockServer.verify();
    }

    @Test
    @DisplayName("2. Tin nhắn rỗng -> ném BusinessRuleException")
    void testChat_BlankMessage() {
        assertThatThrownBy(() -> aiAssistantService.chat("   ", RoleName.ROLE_STUDENT))
                .isInstanceOf(BusinessRuleException.class)
                .hasMessageContaining("Vui lòng nhập nội dung");
    }

    @Test
    @DisplayName("3. Vai trò TEACHER -> gửi System Prompt giảng viên, hỗ trợ octet-stream và ?key=")
    void testChat_TeacherSuccess() {
        String apiJson = wrapGeminiReply("Gợi ý câu hỏi trắc nghiệm về Index trong SQL...");
        mockServer.expect(requestTo(EXPECTED_URL))
                .andExpect(method(HttpMethod.POST))
                .andExpect(header(HttpHeaders.ACCEPT, MediaType.APPLICATION_JSON_VALUE))
                .andExpect(header(HttpHeaders.ACCEPT_ENCODING, "identity"))
                .andExpect(content().string(containsString("Giảng viên")))
                .andRespond(withSuccess(apiJson.getBytes(StandardCharsets.UTF_8), MediaType.APPLICATION_OCTET_STREAM));

        String reply = aiAssistantService.chat("Gợi ý câu hỏi SQL", RoleName.ROLE_TEACHER);

        assertThat(reply).isEqualTo("Gợi ý câu hỏi trắc nghiệm về Index trong SQL...");
        mockServer.verify();
    }

    @Test
    @DisplayName("4. Vai trò STUDENT -> System Prompt chứa quy tắc không giải hộ bài đang thi")
    void testChat_StudentSystemPrompt() {
        mockServer.expect(requestTo(EXPECTED_URL))
                .andExpect(method(HttpMethod.POST))
                .andExpect(content().string(containsString("Sinh viên")))
                .andExpect(content().string(containsString("từ chối giải hộ")))
                .andRespond(withSuccess(wrapGeminiReply("Khóa chính dùng để định danh duy nhất mỗi bản ghi."), MediaType.APPLICATION_JSON));

        String reply = aiAssistantService.chat("Khóa chính là gì?", RoleName.ROLE_STUDENT);

        assertThat(reply).contains("Khóa chính");
        mockServer.verify();
    }

    @Test
    @DisplayName("5. Vai trò ADMIN -> System Prompt hỗ trợ quản trị hệ thống")
    void testChat_AdminSystemPrompt() {
        mockServer.expect(requestTo(EXPECTED_URL))
                .andExpect(method(HttpMethod.POST))
                .andExpect(content().string(containsString("Quản trị viên")))
                .andRespond(withSuccess(wrapGeminiReply("Vào Quản lý người dùng để đặt lại mật khẩu."), MediaType.APPLICATION_JSON));

        String reply = aiAssistantService.chat("Cách reset mật khẩu?", RoleName.ROLE_ADMIN);

        assertThat(reply).contains("đặt lại mật khẩu");
        mockServer.verify();
    }

    @Test
    @DisplayName("6. Gemini API trả về lỗi 401/403 -> ném BusinessRuleException kèm chi tiết Google")
    void testChat_InvalidApiKeyError() {
        mockServer.expect(requestTo(EXPECTED_URL))
                .andExpect(method(HttpMethod.POST))
                .andRespond(withStatus(HttpStatus.UNAUTHORIZED)
                        .contentType(MediaType.APPLICATION_JSON)
                        .body("{\"error\":{\"code\":401,\"message\":\"Request had invalid authentication credentials\"}}"));

        assertThatThrownBy(() -> aiAssistantService.chat("Xin chào", RoleName.ROLE_TEACHER))
                .isInstanceOf(BusinessRuleException.class)
                .hasMessageContaining("API Key không hợp lệ")
                .hasMessageContaining("invalid authentication credentials");
    }

    @Test
    @DisplayName("7. Lỗi Timeout mạng -> ném BusinessRuleException thân thiện và không lộ key")
    void testChat_TimeoutError() {
        mockServer.expect(requestTo(EXPECTED_URL))
                .andExpect(method(HttpMethod.POST))
                .andRespond(request -> {
                    throw new SocketTimeoutException("Read timed out");
                });

        assertThatThrownBy(() -> aiAssistantService.chat("Xin chào", RoleName.ROLE_STUDENT))
                .isInstanceOf(BusinessRuleException.class)
                .hasMessageContaining("Quá thời gian kết nối")
                .hasMessageNotContaining(DEFAULT_TEST_KEY);
    }

    @Test
    @DisplayName("8. Phản hồi Gemini rỗng candidates -> ném BusinessRuleException")
    void testChat_EmptyCandidates() {
        mockServer.expect(requestTo(EXPECTED_URL))
                .andExpect(method(HttpMethod.POST))
                .andRespond(withSuccess("{\"candidates\": []}", MediaType.APPLICATION_JSON));

        assertThatThrownBy(() -> aiAssistantService.chat("Xin chào", RoleName.ROLE_TEACHER))
                .isInstanceOf(BusinessRuleException.class)
                .hasMessageContaining("không tạo được câu trả lời");
    }

    @Test
    @DisplayName("9. Khi Admin cập nhật API Key mới (dạng AQ.Ab8...) -> dùng key mới ngay trên ?key=")
    void testChat_UsesDynamicKeyFromAiConfigService() {
        String dynamicAqKey = "AQ.Ab8DynamicNewKeyFromDb";
        when(aiConfigService.getEffectiveApiKey()).thenReturn(dynamicAqKey);

        mockServer.expect(requestTo("https://generativelanguage.googleapis.com/v1beta/models/gemini-2.5-flash:generateContent?key=" + dynamicAqKey))
                .andExpect(method(HttpMethod.POST))
                .andRespond(withSuccess(wrapGeminiReply("Xin chào giảng viên!"), MediaType.APPLICATION_OCTET_STREAM));

        String reply = aiAssistantService.chat("Hướng dẫn tạo đề", RoleName.ROLE_TEACHER);

        assertThat(reply).isEqualTo("Xin chào giảng viên!");
        mockServer.verify();
    }

    @Test
    @DisplayName("10. Lỗi HTTP 429 và 404 từ Gemini -> thông báo rõ mã lỗi và nguyên nhân")
    void testChat_SpecificHttpErrorReasons() {
        mockServer.expect(requestTo(EXPECTED_URL))
                .andExpect(method(HttpMethod.POST))
                .andRespond(withStatus(HttpStatus.TOO_MANY_REQUESTS)
                        .contentType(MediaType.APPLICATION_JSON)
                        .body("{\"error\":{\"code\":429,\"message\":\"Resource exhausted\"}}"));

        assertThatThrownBy(() -> aiAssistantService.chat("Xin chào", RoleName.ROLE_TEACHER))
                .isInstanceOf(BusinessRuleException.class)
                .hasMessageContaining("429")
                .hasMessageContaining("Resource exhausted");
        mockServer.reset();

        mockServer.expect(requestTo(EXPECTED_URL))
                .andExpect(method(HttpMethod.POST))
                .andRespond(withStatus(HttpStatus.NOT_FOUND)
                        .contentType(MediaType.APPLICATION_JSON)
                        .body("{\"error\":{\"code\":404,\"message\":\"Model not found\"}}"));

        assertThatThrownBy(() -> aiAssistantService.chat("Xin chào", RoleName.ROLE_TEACHER))
                .isInstanceOf(BusinessRuleException.class)
                .hasMessageContaining("404")
                .hasMessageContaining("Model not found");

        assertThat(GeminiConfig.normalizeApiKey(" 'AIzaTest' ")).isEqualTo("AIzaTest");
        assertThat(GeminiConfig.normalizeApiKey("your_google_gemini_api_key_here")).isNull();
        assertThat(GeminiConfig.normalizeApiKey("AIzaSyYour...")).isNull();
    }

    @Test
    @DisplayName("11. Chat trợ lý AI hoạt động với Ollama Local (không cần API key)")
    void testChat_OllamaLocalWithoutKey() {
        when(aiConfigService.getEffectiveProvider()).thenReturn(AiConfigService.PROVIDER_OLLAMA);
        when(aiConfigService.getEffectiveApiKey()).thenReturn(null);
        when(aiConfigService.getEffectiveModel()).thenReturn("qwen2.5:7b");
        when(aiConfigService.getEffectiveBaseUrl()).thenReturn(AiConfigService.OLLAMA_BASE_URL);

        mockServer.expect(requestTo("http://localhost:11434/v1/chat/completions"))
                .andExpect(method(HttpMethod.POST))
                .andRespond(withSuccess("{\"choices\":[{\"message\":{\"content\":\"Chào bạn, tôi đang chạy local!\"}}]}",
                        MediaType.APPLICATION_JSON));

        String reply = aiAssistantService.chat("Xin chào", RoleName.ROLE_STUDENT);

        assertThat(reply).contains("chạy local");
        mockServer.verify();
    }
}
