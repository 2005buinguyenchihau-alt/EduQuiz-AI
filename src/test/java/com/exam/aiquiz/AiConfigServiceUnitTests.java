package com.exam.aiquiz;

import com.exam.aiquiz.dto.AiConnectionTestResultDTO;
import com.exam.aiquiz.entity.SystemSetting;
import com.exam.aiquiz.exception.BusinessRuleException;
import com.exam.aiquiz.repository.SystemSettingRepository;
import com.exam.aiquiz.service.AiConfigService;
import com.exam.aiquiz.service.impl.AiConfigServiceImpl;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.api.io.TempDir;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.mock.env.MockEnvironment;
import org.springframework.test.web.client.MockRestServiceServer;
import org.springframework.web.client.RestClient;

import java.net.SocketTimeoutException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.not;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.*;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.*;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withStatus;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withSuccess;

@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class AiConfigServiceUnitTests {

    @Mock
    private SystemSettingRepository systemSettingRepository;

    private RestClient restClient;
    private MockRestServiceServer mockServer;
    private ObjectMapper objectMapper;
    private MockEnvironment environment;

    @BeforeEach
    void setUp() {
        objectMapper = new ObjectMapper();
        environment = new MockEnvironment();
        RestClient.Builder builder = RestClient.builder();
        mockServer = MockRestServiceServer.bindTo(builder).build();
        restClient = builder.build();
        when(systemSettingRepository.findById(anyString())).thenReturn(Optional.empty());
    }

    private AiConfigServiceImpl buildService(String configuredKey, String osEnvValue, List<Path> envPaths) {
        return new AiConfigServiceImpl(
                systemSettingRepository,
                environment,
                restClient,
                objectMapper,
                configuredKey,
                AiConfigService.DEFAULT_MODEL,
                AiConfigService.DEFAULT_BASE_URL,
                key -> "GEMINI_API_KEY".equals(key) ? osEnvValue : null,
                envPaths
        );
    }

    @Test
    @DisplayName("1. Ưu tiên DB > biến môi trường OS > file .env")
    void testPriority_DatabaseOverridesEnvironmentAndDotenv(@TempDir Path tempDir) throws Exception {
        Path envFile = tempDir.resolve(".env");
        Files.writeString(envFile, "GEMINI_API_KEY=AIzaSyFromDotenvFile\n", StandardCharsets.UTF_8);

        when(systemSettingRepository.findById(AiConfigService.KEY_GEMINI_API_KEY))
                .thenReturn(Optional.of(SystemSetting.builder()
                        .settingKey(AiConfigService.KEY_GEMINI_API_KEY)
                        .settingValue("AIzaSyDatabasePriorityKey")
                        .build()));

        AiConfigServiceImpl service = buildService("AIzaSyPropKey", "AIzaSyOsEnvKey", List.of(envFile));

        assertThat(service.getEffectiveApiKey()).isEqualTo("AIzaSyDatabasePriorityKey");
        assertThat(service.getEffectiveModel()).isEqualTo("gemini-2.5-flash");
        assertThat(service.getKeySource()).contains("Cơ sở dữ liệu");
        assertThat(service.isAiConfigured()).isTrue();
    }

    @Test
    @DisplayName("2. Khi DB chưa có key -> rơi xuống OS env / properties / file .env")
    void testPriority_FallsBackToDotenvFile(@TempDir Path tempDir) throws Exception {
        Path envFile = tempDir.resolve(".env");
        Files.writeString(envFile, "# comment\nGEMINI_API_KEY=\"AIzaSyLoadedFromDotenv\"\n", StandardCharsets.UTF_8);

        AiConfigServiceImpl serviceFromEnv = buildService("", "AIzaSyOsEnvKey", List.of(envFile));
        assertThat(serviceFromEnv.getEffectiveApiKey()).isEqualTo("AIzaSyOsEnvKey");

        AiConfigServiceImpl serviceFromFile = buildService("", null, List.of(envFile));
        assertThat(serviceFromFile.getEffectiveApiKey()).isEqualTo("AIzaSyLoadedFromDotenv");
    }

    @Test
    @DisplayName("3. Tự động bỏ qua mọi giá trị placeholder rác nhưng chấp nhận key AQ.Ab8...")
    void testRejectsPlaceholderValuesAndAcceptsAqKey() {
        when(systemSettingRepository.findById(AiConfigService.KEY_GEMINI_API_KEY))
                .thenReturn(Optional.of(SystemSetting.builder()
                        .settingKey(AiConfigService.KEY_GEMINI_API_KEY)
                        .settingValue("your_google_gemini_api_key_here")
                        .build()));

        AiConfigServiceImpl service = buildService("AIzaSyYour...", "  ", List.of());

        assertThat(service.getEffectiveApiKey()).isNull();
        assertThat(service.isAiConfigured()).isFalse();
        assertThat(service.getMaskedApiKey()).isNull();

        when(systemSettingRepository.findById(AiConfigService.KEY_GEMINI_API_KEY))
                .thenReturn(Optional.of(SystemSetting.builder()
                        .settingKey(AiConfigService.KEY_GEMINI_API_KEY)
                        .settingValue("AQ.Ab8RN6ExampleToken1234")
                        .build()));
        assertThat(service.getEffectiveApiKey()).isEqualTo("AQ.Ab8RN6ExampleToken1234");
        assertThat(service.getMaskedApiKey()).isEqualTo("AQ.Ab8••••••••1234");
    }

    @Test
    @DisplayName("4. Che bớt API key an toàn (ví dụ AIzaSy••••••••abcd)")
    void testMaskApiKey() {
        when(systemSettingRepository.findById(AiConfigService.KEY_GEMINI_API_KEY))
                .thenReturn(Optional.of(SystemSetting.builder()
                        .settingKey(AiConfigService.KEY_GEMINI_API_KEY)
                        .settingValue("AIzaSyDemo123456abcd")
                        .build()));

        AiConfigServiceImpl service = buildService("", null, List.of());

        String masked = service.getMaskedApiKey();
        assertThat(masked).isEqualTo("AIzaSy••••••••abcd");
        assertThat(masked).doesNotContain("Demo123456");
    }

    @Test
    @DisplayName("5. Lưu API key hợp lệ -> trim khoảng trắng, lưu DB; từ chối nếu là placeholder")
    void testSaveGeminiSettings() {
        AiConfigServiceImpl service = buildService("", null, List.of());

        assertThatThrownBy(() -> service.saveGeminiSettings("your_google_gemini_api_key_here", "gemini-2.5-flash"))
                .isInstanceOf(BusinessRuleException.class);
        verify(systemSettingRepository, never()).save(any());

        service.saveGeminiSettings("  \"AIzaSyValidSavedKey9999\"  ", "gemini-2.5-flash");

        ArgumentCaptor<SystemSetting> captor = ArgumentCaptor.forClass(SystemSetting.class);
        verify(systemSettingRepository, times(2)).save(captor.capture());
        assertThat(captor.getAllValues())
                .anySatisfy(s -> {
                    assertThat(s.getSettingKey()).isEqualTo(AiConfigService.KEY_GEMINI_API_KEY);
                    assertThat(s.getSettingValue()).startsWith("enc:v1:");
                    assertThat(s.getSettingValue()).doesNotContain("AIzaSyValidSavedKey9999");
                })
                .anySatisfy(s -> {
                    assertThat(s.getSettingKey()).isEqualTo(AiConfigService.KEY_GEMINI_MODEL);
                    assertThat(s.getSettingValue()).isEqualTo("gemini-2.5-flash");
                });
    }

    @Test
    @DisplayName("5b. Mã hóa AES-GCM API Key khi lưu DB, giải mã đúng với cùng secret và đọc được key plaintext cũ")
    void testApiKeyAesGcmEncryptionAndBackwardCompatibility() {
        AiConfigServiceImpl service = new AiConfigServiceImpl(
                systemSettingRepository,
                environment,
                restClient,
                objectMapper,
                "",
                AiConfigService.DEFAULT_MODEL,
                AiConfigService.DEFAULT_BASE_URL,
                "unit-test-strong-secret-key-2026",
                key -> null,
                List.of()
        );

        java.util.Map<String, SystemSetting> inMemoryStore = new java.util.HashMap<>();
        when(systemSettingRepository.findById(anyString())).thenAnswer(inv -> Optional.ofNullable(inMemoryStore.get(inv.getArgument(0))));
        when(systemSettingRepository.save(any(SystemSetting.class))).thenAnswer(inv -> {
            SystemSetting s = inv.getArgument(0);
            inMemoryStore.put(s.getSettingKey(), s);
            return s;
        });

        service.saveAiSettings(AiConfigService.PROVIDER_GEMINI, "AIzaSyTopSecretKey999", "gemini-2.5-flash", null);
        String storedCipher = inMemoryStore.get(AiConfigService.KEY_GEMINI_API_KEY).getSettingValue();
        assertThat(storedCipher).startsWith("enc:v1:");
        assertThat(storedCipher).doesNotContain("AIzaSyTopSecretKey999");
        assertThat(service.getEffectiveApiKey()).isEqualTo("AIzaSyTopSecretKey999");
        assertThat(service.hasDatabaseApiKey()).isTrue();
        assertThat(service.getMaskedApiKey()).isEqualTo("AIzaSy••••••••y999");

        // Backward-compatibility: legacy plaintext row still readable
        inMemoryStore.put(AiConfigService.KEY_GEMINI_API_KEY, SystemSetting.builder()
                .settingKey(AiConfigService.KEY_GEMINI_API_KEY)
                .settingValue("AIzaSyLegacyPlaintextKey11")
                .build());
        assertThat(service.getEffectiveApiKey()).isEqualTo("AIzaSyLegacyPlaintextKey11");
    }

    @Test
    @DisplayName("5c. Fail-fast khi chạy profile ngoài dev/h2/test (ví dụ mysql) mà thiếu AI_ENCRYPTION_SECRET")
    void testStrictProfileRequiresEncryptionSecretFailFast() {
        MockEnvironment mysqlEnv = new MockEnvironment();
        mysqlEnv.setActiveProfiles("mysql");

        AiConfigServiceImpl strictServiceMissingSecret = new AiConfigServiceImpl(
                systemSettingRepository,
                mysqlEnv,
                restClient,
                objectMapper,
                "",
                AiConfigService.DEFAULT_MODEL,
                AiConfigService.DEFAULT_BASE_URL,
                "",
                key -> null,
                List.of()
        );

        assertThatThrownBy(strictServiceMissingSecret::validateEncryptionConfiguration)
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("AI_ENCRYPTION_SECRET");

        assertThatThrownBy(() -> strictServiceMissingSecret.saveAiSettings(
                AiConfigService.PROVIDER_GEMINI, "AIzaSyProdKey12345", "gemini-2.5-flash", null))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("AI_ENCRYPTION_SECRET");

        // Khi có secret thì profile mysql chạy bình thường
        AiConfigServiceImpl strictServiceWithSecret = new AiConfigServiceImpl(
                systemSettingRepository,
                mysqlEnv,
                restClient,
                objectMapper,
                "",
                AiConfigService.DEFAULT_MODEL,
                AiConfigService.DEFAULT_BASE_URL,
                "prod-strong-secret-2026",
                key -> null,
                List.of()
        );
        strictServiceWithSecret.validateEncryptionConfiguration();
        strictServiceWithSecret.saveAiSettings(
                AiConfigService.PROVIDER_GEMINI, "AIzaSyProdKey12345", "gemini-2.5-flash", null);
        verify(systemSettingRepository, atLeastOnce()).save(argThat(s ->
                AiConfigService.KEY_GEMINI_API_KEY.equals(s.getSettingKey())
                        && s.getSettingValue().startsWith("enc:v1:")));
    }

    @Test
    @DisplayName("6. Xử lý Content-Type: application/octet-stream (key AQ.Ab8...) + query ?key= + mã lỗi 400/404/429/Timeout")
    void testConnectionPingScenariosWithRealRestClientExchange() {
        AiConfigServiceImpl service = buildService("", null, List.of());
        String aqKey = "AQ.Ab8RN6LiveKey9876";
        String expectedUrl = "https://generativelanguage.googleapis.com/v1beta/models/gemini-2.5-flash:generateContent?key=" + aqKey;

        // 200 OK trả về dưới dạng application/octet-stream (lỗi thực tế trước đây)
        mockServer.expect(requestTo(expectedUrl))
                .andExpect(method(HttpMethod.POST))
                .andExpect(header(HttpHeaders.CONTENT_TYPE, MediaType.APPLICATION_JSON_VALUE))
                .andExpect(header(HttpHeaders.ACCEPT, MediaType.APPLICATION_JSON_VALUE))
                .andExpect(header(HttpHeaders.ACCEPT_ENCODING, "identity"))
                .andExpect(content().string(not(containsString("candidateCount"))))
                .andExpect(content().string(not(containsString("presencePenalty"))))
                .andExpect(content().string(not(containsString("frequencyPenalty"))))
                .andRespond(withSuccess(
                        "{\"candidates\":[{\"content\":{\"parts\":[{\"text\":\"OK\"}]}}]}".getBytes(StandardCharsets.UTF_8),
                        MediaType.APPLICATION_OCTET_STREAM
                ));

        AiConnectionTestResultDTO okResult = service.testGeminiConnection(aqKey, "gemini-2.5-flash");
        assertThat(okResult.isSuccess()).isTrue();
        assertThat(okResult.getStatusCode()).isEqualTo(200);
        assertThat(okResult.getReply()).isEqualTo("OK");
        mockServer.verify();
        mockServer.reset();

        // 400 Invalid key kèm error.message từ Google (content-type octet-stream)
        mockServer.expect(requestTo("https://generativelanguage.googleapis.com/v1beta/models/gemini-2.5-flash:generateContent?key=AIzaSyBadKey"))
                .andExpect(method(HttpMethod.POST))
                .andRespond(withStatus(HttpStatus.BAD_REQUEST)
                        .contentType(MediaType.APPLICATION_OCTET_STREAM)
                        .body("{\"error\":{\"code\":400,\"message\":\"API key not valid. Please pass a valid API key.\"}}".getBytes(StandardCharsets.UTF_8)));

        AiConnectionTestResultDTO badKeyResult = service.testGeminiConnection("AIzaSyBadKey", "gemini-2.5-flash");
        assertThat(badKeyResult.isSuccess()).isFalse();
        assertThat(badKeyResult.getStatusCode()).isEqualTo(400);
        assertThat(badKeyResult.getMessage())
                .contains("không hợp lệ")
                .contains("400")
                .contains("API key not valid");
        mockServer.verify();
        mockServer.reset();

        // 404 Wrong model
        mockServer.expect(requestTo("https://generativelanguage.googleapis.com/v1beta/models/gemini-unknown-9:generateContent?key=" + aqKey))
                .andExpect(method(HttpMethod.POST))
                .andRespond(withStatus(HttpStatus.NOT_FOUND)
                        .contentType(MediaType.APPLICATION_JSON)
                        .body("{\"error\":{\"code\":404,\"message\":\"models/gemini-unknown-9 is not found\"}}"));

        AiConnectionTestResultDTO badModelResult = service.testGeminiConnection(aqKey, "gemini-unknown-9");
        assertThat(badModelResult.isSuccess()).isFalse();
        assertThat(badModelResult.getStatusCode()).isEqualTo(404);
        assertThat(badModelResult.getMessage())
                .contains("gemini-unknown-9")
                .contains("404")
                .contains("is not found");
        mockServer.verify();
        mockServer.reset();

        // 429 Quota exceeded
        mockServer.expect(requestTo(expectedUrl))
                .andExpect(method(HttpMethod.POST))
                .andRespond(withStatus(HttpStatus.TOO_MANY_REQUESTS)
                        .contentType(MediaType.APPLICATION_JSON)
                        .body("{\"error\":{\"code\":429,\"message\":\"Quota exceeded for quota metric\"}}"));

        AiConnectionTestResultDTO quotaResult = service.testGeminiConnection(aqKey, "gemini-2.5-flash");
        assertThat(quotaResult.isSuccess()).isFalse();
        assertThat(quotaResult.getStatusCode()).isEqualTo(429);
        assertThat(quotaResult.getMessage()).contains("429").contains("Quota exceeded");
        mockServer.verify();
        mockServer.reset();

        // Timeout
        mockServer.expect(requestTo(expectedUrl))
                .andExpect(method(HttpMethod.POST))
                .andRespond(request -> {
                    throw new SocketTimeoutException("Read timed out");
                });

        AiConnectionTestResultDTO timeoutResult = service.testGeminiConnection(aqKey, "gemini-2.5-flash");
        assertThat(timeoutResult.isSuccess()).isFalse();
        assertThat(timeoutResult.getStatusCode()).isEqualTo(504);
        assertThat(timeoutResult.getMessage()).contains("Timeout").doesNotContain(aqKey);
        mockServer.verify();
    }

    @Test
    @DisplayName("7. Khi model chính Gemini trả về HTTP 503 -> tự động fallback sang gemini-2.5-flash-lite")
    void testGemini503AutoFallback() {
        AiConfigServiceImpl service = buildService("", null, List.of());
        String aqKey = "AQ.Ab8RN6LiveKey9876";

        mockServer.expect(requestTo("https://generativelanguage.googleapis.com/v1beta/models/gemini-2.5-flash:generateContent?key=" + aqKey))
                .andExpect(method(HttpMethod.POST))
                .andRespond(withStatus(HttpStatus.SERVICE_UNAVAILABLE)
                        .contentType(MediaType.APPLICATION_JSON)
                        .body("{\"error\":{\"code\":503,\"message\":\"This model is currently experiencing high demand.\"}}"));

        mockServer.expect(requestTo("https://generativelanguage.googleapis.com/v1beta/models/gemini-2.5-flash-lite:generateContent?key=" + aqKey))
                .andExpect(method(HttpMethod.POST))
                .andRespond(withSuccess(
                        "{\"candidates\":[{\"content\":{\"parts\":[{\"text\":\"OK\"}]}}]}",
                        MediaType.APPLICATION_JSON
                ));

        AiConnectionTestResultDTO result = service.testGeminiConnection(aqKey, "gemini-2.5-flash");
        assertThat(result.isSuccess()).isTrue();
        assertThat(result.getModel()).isEqualTo("gemini-2.5-flash-lite");
        assertThat(result.getMessage()).contains("dự phòng").contains("gemini-2.5-flash-lite");
        mockServer.verify();
    }

    @Test
    @DisplayName("8. Hỗ trợ Groq và Ollama Local (không cần API Key cho Ollama)")
    void testOpenAiCompatibleGroqAndOllama() {
        AiConfigServiceImpl service = buildService("", null, List.of());

        // Groq ping với Bearer token
        mockServer.expect(requestTo("https://api.groq.com/openai/v1/chat/completions"))
                .andExpect(method(HttpMethod.POST))
                .andExpect(header(HttpHeaders.AUTHORIZATION, "Bearer gsk_test_groq_1234"))
                .andRespond(withSuccess(
                        "{\"choices\":[{\"message\":{\"content\":\"OK\"}}]}",
                        MediaType.APPLICATION_JSON
                ));

        AiConnectionTestResultDTO groqResult = service.testAiConnection(
                AiConfigService.PROVIDER_GROQ, "gsk_test_groq_1234", "llama-3.3-70b-versatile", AiConfigService.GROQ_BASE_URL);
        assertThat(groqResult.isSuccess()).isTrue();
        assertThat(groqResult.getModel()).isEqualTo("llama-3.3-70b-versatile");
        mockServer.verify();
        mockServer.reset();

        // Ollama Local không cần API key
        service.saveAiSettings(AiConfigService.PROVIDER_OLLAMA, "", "qwen2.5:7b", AiConfigService.OLLAMA_BASE_URL);
        verify(systemSettingRepository).save(argThat(s ->
                AiConfigService.KEY_AI_PROVIDER.equals(s.getSettingKey()) && AiConfigService.PROVIDER_OLLAMA.equals(s.getSettingValue())));

        mockServer.expect(requestTo("http://localhost:11434/v1/chat/completions"))
                .andExpect(method(HttpMethod.POST))
                .andRespond(withSuccess(
                        "{\"choices\":[{\"message\":{\"content\":\"OK\"}}]}",
                        MediaType.APPLICATION_JSON
                ));

        AiConnectionTestResultDTO ollamaResult = service.testAiConnection(
                AiConfigService.PROVIDER_OLLAMA, "", "qwen2.5:7b", AiConfigService.OLLAMA_BASE_URL);
        assertThat(ollamaResult.isSuccess()).isTrue();
        mockServer.verify();
    }
}
