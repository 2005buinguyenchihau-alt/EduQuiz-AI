package com.exam.aiquiz.service.impl;

import com.exam.aiquiz.config.GeminiConfig;
import com.exam.aiquiz.dto.AiConnectionTestResultDTO;
import com.exam.aiquiz.entity.SystemSetting;
import com.exam.aiquiz.exception.BusinessRuleException;
import com.exam.aiquiz.repository.SystemSettingRepository;
import com.exam.aiquiz.service.AiConfigService;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import jakarta.annotation.PostConstruct;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.env.Environment;
import org.springframework.core.env.Profiles;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.client.ResourceAccessException;
import org.springframework.web.client.RestClient;

import java.io.IOException;
import java.nio.ByteBuffer;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.security.MessageDigest;
import java.security.SecureRandom;
import java.time.LocalDateTime;
import java.util.Base64;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.function.Function;
import javax.crypto.Cipher;
import javax.crypto.SecretKey;
import javax.crypto.spec.GCMParameterSpec;
import javax.crypto.spec.SecretKeySpec;

@Service
@Slf4j
public class AiConfigServiceImpl implements AiConfigService {

    private static final String ENC_PREFIX = "enc:v1:";
    private static final int GCM_IV_BYTES = 12;
    private static final int GCM_TAG_BITS = 128;
    private static final SecureRandom SECURE_RANDOM = new SecureRandom();

    private final SystemSettingRepository systemSettingRepository;
    private final Environment environment;
    private final RestClient restClient;
    private final ObjectMapper objectMapper;
    private final String configuredApiKey;
    private final String configuredModel;
    private final String configuredBaseUrl;
    private final String encryptionSecret;
    private final Function<String, String> systemEnvReader;
    private final List<Path> dotenvSearchPaths;

    @Autowired
    public AiConfigServiceImpl(
            SystemSettingRepository systemSettingRepository,
            Environment environment,
            RestClient restClient,
            ObjectMapper objectMapper,
            @Value("${gemini.api.key:}") String configuredApiKey,
            @Value("${gemini.api.model:" + DEFAULT_MODEL + "}") String configuredModel,
            @Value("${gemini.api.url:" + DEFAULT_BASE_URL + "}") String configuredBaseUrl,
            @Value("${ai.encryption.secret:}") String encryptionSecret) {
        this(
                systemSettingRepository,
                environment,
                restClient,
                objectMapper,
                configuredApiKey,
                configuredModel,
                configuredBaseUrl,
                encryptionSecret,
                System::getenv,
                List.of(Path.of(".env"), Path.of("..", ".env"))
        );
    }

    public AiConfigServiceImpl(
            SystemSettingRepository systemSettingRepository,
            Environment environment,
            RestClient restClient,
            ObjectMapper objectMapper,
            String configuredApiKey,
            String configuredModel,
            String configuredBaseUrl,
            Function<String, String> systemEnvReader,
            List<Path> dotenvSearchPaths) {
        this(
                systemSettingRepository,
                environment,
                restClient,
                objectMapper,
                configuredApiKey,
                configuredModel,
                configuredBaseUrl,
                null,
                systemEnvReader,
                dotenvSearchPaths
        );
    }

    public AiConfigServiceImpl(
            SystemSettingRepository systemSettingRepository,
            Environment environment,
            RestClient restClient,
            ObjectMapper objectMapper,
            String configuredApiKey,
            String configuredModel,
            String configuredBaseUrl,
            String encryptionSecret,
            Function<String, String> systemEnvReader,
            List<Path> dotenvSearchPaths) {
        this.systemSettingRepository = systemSettingRepository;
        this.environment = environment;
        this.restClient = restClient;
        this.objectMapper = objectMapper;
        this.configuredApiKey = configuredApiKey;
        this.configuredModel = configuredModel;
        this.configuredBaseUrl = configuredBaseUrl;
        this.encryptionSecret = encryptionSecret;
        this.systemEnvReader = systemEnvReader != null ? systemEnvReader : System::getenv;
        this.dotenvSearchPaths = dotenvSearchPaths != null ? dotenvSearchPaths : List.of();
    }

    @PostConstruct
    public void validateEncryptionConfiguration() {
        if (isStrictEncryptionProfile() && resolveConfiguredSecretValue() == null) {
            throw new IllegalStateException(
                    "Cấu hình bảo mật thiếu AI_ENCRYPTION_SECRET (bắt buộc khi chạy profile ngoài dev/h2/test)!");
        }
    }

    private record ResolvedApiKey(String apiKey, String source) {}

    private ResolvedApiKey resolveApiKeyWithSource() {
        Optional<SystemSetting> dbKey = systemSettingRepository.findById(KEY_GEMINI_API_KEY);
        if (dbKey.isPresent()) {
            String decryptedDbKey = decryptApiKeyIfNeeded(dbKey.get().getSettingValue());
            String normalizedDbKey = GeminiConfig.normalizeApiKey(decryptedDbKey);
            if (normalizedDbKey != null) {
                return new ResolvedApiKey(normalizedDbKey, "Cơ sở dữ liệu (Cài đặt Admin)");
            }
        }

        String osEnvKey = GeminiConfig.normalizeApiKey(systemEnvReader.apply(KEY_GEMINI_API_KEY));
        if (osEnvKey != null) {
            return new ResolvedApiKey(osEnvKey, "Biến môi trường hệ điều hành (GEMINI_API_KEY)");
        }

        String propKey = null;
        if (environment != null) {
            propKey = GeminiConfig.normalizeApiKey(environment.getProperty("gemini.api.key"));
            if (propKey == null) {
                propKey = GeminiConfig.normalizeApiKey(environment.getProperty(KEY_GEMINI_API_KEY));
            }
        }
        if (propKey == null) {
            propKey = GeminiConfig.normalizeApiKey(configuredApiKey);
        }
        if (propKey != null) {
            return new ResolvedApiKey(propKey, "Cấu hình ứng dụng (.env / properties)");
        }

        String dotenvKey = readKeyFromDotenvFiles();
        if (dotenvKey != null) {
            return new ResolvedApiKey(dotenvKey, "File .env cục bộ");
        }

        return new ResolvedApiKey(null, "Chưa cấu hình");
    }

    private String readKeyFromDotenvFiles() {
        for (Path path : dotenvSearchPaths) {
            if (path == null || !Files.isRegularFile(path)) {
                continue;
            }
            try {
                List<String> lines = Files.readAllLines(path, StandardCharsets.UTF_8);
                for (String rawLine : lines) {
                    String line = rawLine.trim();
                    if (line.isEmpty() || line.startsWith("#")) {
                        continue;
                    }
                    if (line.startsWith("export ")) {
                        line = line.substring("export ".length()).trim();
                    }
                    int eqIndex = line.indexOf('=');
                    if (eqIndex <= 0) {
                        continue;
                    }
                    String key = line.substring(0, eqIndex).trim();
                    if (KEY_GEMINI_API_KEY.equals(key) || "gemini.api.key".equals(key)) {
                        String val = GeminiConfig.normalizeApiKey(line.substring(eqIndex + 1));
                        if (val != null) {
                            return val;
                        }
                    }
                }
            } catch (IOException ex) {
                log.debug("Không thể đọc file .env tại {}: {}", path, ex.getMessage());
            }
        }
        return null;
    }

    private String normalizeProvider(String rawProvider) {
        if (rawProvider == null || rawProvider.isBlank()) {
            return null;
        }
        String upper = rawProvider.trim().toUpperCase(Locale.ROOT);
        return switch (upper) {
            case PROVIDER_GEMINI, PROVIDER_GROQ, PROVIDER_OPENROUTER, PROVIDER_OLLAMA, PROVIDER_OPENAI_COMPATIBLE -> upper;
            default -> null;
        };
    }

    private String defaultBaseUrlForProvider(String provider) {
        if (provider == null) {
            return DEFAULT_BASE_URL;
        }
        return switch (provider) {
            case PROVIDER_GROQ -> GROQ_BASE_URL;
            case PROVIDER_OPENROUTER -> OPENROUTER_BASE_URL;
            case PROVIDER_OLLAMA -> OLLAMA_BASE_URL;
            case PROVIDER_OPENAI_COMPATIBLE -> GROQ_BASE_URL;
            default -> (configuredBaseUrl != null && !configuredBaseUrl.trim().isEmpty())
                    ? configuredBaseUrl.trim()
                    : DEFAULT_BASE_URL;
        };
    }

    private String defaultModelForProvider(String provider) {
        if (provider == null) {
            return DEFAULT_MODEL;
        }
        return switch (provider) {
            case PROVIDER_GROQ -> DEFAULT_GROQ_MODEL;
            case PROVIDER_OPENROUTER -> DEFAULT_OPENROUTER_MODEL;
            case PROVIDER_OLLAMA -> DEFAULT_OLLAMA_MODEL;
            default -> DEFAULT_MODEL;
        };
    }

    @Override
    public String getEffectiveProvider() {
        Optional<SystemSetting> dbProvider = systemSettingRepository.findById(KEY_AI_PROVIDER);
        if (dbProvider.isPresent()) {
            String normalized = normalizeProvider(dbProvider.get().getSettingValue());
            if (normalized != null) {
                return normalized;
            }
        }
        String dbBaseUrl = systemSettingRepository.findById(KEY_AI_BASE_URL)
                .map(SystemSetting::getSettingValue)
                .orElse(null);
        return GeminiConfig.detectProviderFromKeyOrUrl(resolveApiKeyWithSource().apiKey(), dbBaseUrl);
    }

    @Override
    public String getEffectiveApiKey() {
        return resolveApiKeyWithSource().apiKey();
    }

    @Override
    public String getEffectiveModel() {
        Optional<SystemSetting> dbModel = systemSettingRepository.findById(KEY_GEMINI_MODEL);
        if (dbModel.isPresent() && dbModel.get().getSettingValue() != null) {
            String trimmedDbModel = dbModel.get().getSettingValue().trim();
            if (!trimmedDbModel.isEmpty()) {
                return trimmedDbModel;
            }
        }
        if (environment != null) {
            String envModel = environment.getProperty("gemini.api.model");
            if (envModel != null && !envModel.trim().isEmpty()) {
                return envModel.trim();
            }
        }
        String provider = getEffectiveProvider();
        if (!PROVIDER_GEMINI.equals(provider)) {
            return defaultModelForProvider(provider);
        }
        if (configuredModel != null && !configuredModel.trim().isEmpty()) {
            return configuredModel.trim();
        }
        return DEFAULT_MODEL;
    }

    @Override
    public String getEffectiveBaseUrl() {
        Optional<SystemSetting> dbBaseUrl = systemSettingRepository.findById(KEY_AI_BASE_URL);
        if (dbBaseUrl.isPresent() && dbBaseUrl.get().getSettingValue() != null) {
            String trimmed = dbBaseUrl.get().getSettingValue().trim();
            if (!trimmed.isEmpty()) {
                return trimmed;
            }
        }
        return defaultBaseUrlForProvider(getEffectiveProvider());
    }

    @Override
    public boolean isAiConfigured() {
        return PROVIDER_OLLAMA.equals(getEffectiveProvider()) || getEffectiveApiKey() != null;
    }

    @Override
    public boolean hasDatabaseApiKey() {
        return systemSettingRepository.findById(KEY_GEMINI_API_KEY)
                .map(s -> GeminiConfig.normalizeApiKey(decryptApiKeyIfNeeded(s.getSettingValue())) != null)
                .orElse(false);
    }

    @Override
    public String getMaskedApiKey() {
        return GeminiConfig.maskApiKey(getEffectiveApiKey());
    }

    @Override
    public String getKeySource() {
        if (PROVIDER_OLLAMA.equals(getEffectiveProvider()) && getEffectiveApiKey() == null) {
            return "Ollama Local (Không cần API Key)";
        }
        return resolveApiKeyWithSource().source();
    }

    @Override
    public LocalDateTime getLastUpdatedAt() {
        return systemSettingRepository.findById(KEY_GEMINI_API_KEY)
                .map(SystemSetting::getUpdatedAt)
                .orElseGet(() -> systemSettingRepository.findById(KEY_GEMINI_MODEL)
                        .map(SystemSetting::getUpdatedAt)
                        .orElse(null));
    }

    @Override
    @Transactional
    public void saveGeminiSettings(String rawApiKey, String model) {
        saveAiSettings(null, rawApiKey, model, null);
    }

    @Override
    @Transactional
    public void saveAiSettings(String provider, String rawApiKey, String model, String baseUrl) {
        String trimmedInputKey = rawApiKey == null ? "" : rawApiKey.trim();
        String normalizedKey = null;
        if (!trimmedInputKey.isEmpty()) {
            normalizedKey = GeminiConfig.normalizeApiKey(trimmedInputKey);
            if (normalizedKey == null) {
                throw new BusinessRuleException("API Key không hợp lệ hoặc đang là giá trị mẫu. Vui lòng dán key thật.");
            }
        }

        String resolvedProvider = normalizeProvider(provider);
        if (resolvedProvider == null) {
            String keyToInspect = normalizedKey != null ? normalizedKey : getEffectiveApiKey();
            resolvedProvider = GeminiConfig.detectProviderFromKeyOrUrl(keyToInspect, baseUrl);
        }

        boolean keyOptional = PROVIDER_OLLAMA.equals(resolvedProvider);
        if (normalizedKey != null) {
            upsertSetting(KEY_GEMINI_API_KEY, encryptApiKey(normalizedKey));
            log.info("Quản trị viên đã cập nhật API Key (đã mã hóa AES-GCM) cho {} ({}).",
                    resolvedProvider, GeminiConfig.maskApiKey(normalizedKey));
        } else if (!keyOptional && getEffectiveApiKey() == null) {
            throw new BusinessRuleException("Vui lòng nhập API Key hợp lệ cho nhà cung cấp " + resolvedProvider + ".");
        }

        String sanitizedModel = (model == null || model.trim().isEmpty())
                ? defaultModelForProvider(resolvedProvider)
                : model.trim();

        boolean explicitProvider = provider != null && !provider.isBlank();
        boolean explicitBaseUrl = baseUrl != null && !baseUrl.isBlank();

        if (explicitProvider) {
            upsertSetting(KEY_AI_PROVIDER, resolvedProvider);
        }
        if (explicitBaseUrl || explicitProvider) {
            String sanitizedBaseUrl = explicitBaseUrl
                    ? baseUrl.trim().replaceAll("/+$", "")
                    : defaultBaseUrlForProvider(resolvedProvider);
            upsertSetting(KEY_AI_BASE_URL, sanitizedBaseUrl);
        }
        upsertSetting(KEY_GEMINI_MODEL, sanitizedModel);
        log.info("Cấu hình AI hiện tại: provider={}, model={}", resolvedProvider, sanitizedModel);
    }

    @Override
    @Transactional
    public void clearDatabaseApiKey() {
        if (systemSettingRepository.existsById(KEY_GEMINI_API_KEY)) {
            systemSettingRepository.deleteById(KEY_GEMINI_API_KEY);
            log.info("Đã xóa API Key lưu trong cơ sở dữ liệu.");
        }
    }

    private void upsertSetting(String key, String value) {
        SystemSetting setting = systemSettingRepository.findById(key)
                .orElse(SystemSetting.builder().settingKey(key).build());
        setting.setSettingValue(value);
        systemSettingRepository.save(setting);
    }

    private boolean isStrictEncryptionProfile() {
        if (environment == null) {
            return false;
        }
        String[] activeProfiles = environment.getActiveProfiles();
        if (activeProfiles == null || activeProfiles.length == 0) {
            return false;
        }
        return !environment.acceptsProfiles(Profiles.of("dev", "h2", "test"));
    }

    private String resolveConfiguredSecretValue() {
        if (encryptionSecret != null && !encryptionSecret.isBlank()) {
            return encryptionSecret.trim();
        }
        if (environment != null) {
            String propSecret = environment.getProperty("ai.encryption.secret");
            if (propSecret != null && !propSecret.isBlank()) {
                return propSecret.trim();
            }
        }
        String envSecret = systemEnvReader.apply("AI_ENCRYPTION_SECRET");
        if (envSecret != null && !envSecret.isBlank()) {
            return envSecret.trim();
        }
        return null;
    }

    private SecretKey resolveAesKey() {
        String secret = resolveConfiguredSecretValue();
        if (secret == null) {
            if (isStrictEncryptionProfile()) {
                throw new IllegalStateException(
                        "AI_ENCRYPTION_SECRET bắt buộc phải được cấu hình khi chạy profile ngoài dev/h2/test!");
            }
            log.warn("AI_ENCRYPTION_SECRET chưa được thiết lập; đang dùng khóa dẫn xuất cục bộ cho chế độ dev/h2/test.");
            secret = "eduquiz-ai-local-dev-secret-v1";
        }
        try {
            byte[] keyBytes = MessageDigest.getInstance("SHA-256")
                    .digest(secret.getBytes(StandardCharsets.UTF_8));
            return new SecretKeySpec(keyBytes, "AES");
        } catch (Exception ex) {
            throw new IllegalStateException("Không thể khởi tạo khóa mã hóa AES-256", ex);
        }
    }

    private String encryptApiKey(String plainKey) {
        SecretKey aesKey = resolveAesKey();
        try {
            byte[] iv = new byte[GCM_IV_BYTES];
            SECURE_RANDOM.nextBytes(iv);
            Cipher cipher = Cipher.getInstance("AES/GCM/NoPadding");
            cipher.init(Cipher.ENCRYPT_MODE, aesKey, new GCMParameterSpec(GCM_TAG_BITS, iv));
            byte[] cipherBytes = cipher.doFinal(plainKey.getBytes(StandardCharsets.UTF_8));
            byte[] combined = ByteBuffer.allocate(iv.length + cipherBytes.length)
                    .put(iv)
                    .put(cipherBytes)
                    .array();
            return ENC_PREFIX + Base64.getEncoder().encodeToString(combined);
        } catch (Exception ex) {
            throw new IllegalStateException("Lỗi mã hóa API Key trước khi lưu CSDL", ex);
        }
    }

    private String decryptApiKeyIfNeeded(String storedValue) {
        if (storedValue == null) {
            return null;
        }
        String trimmed = storedValue.trim();
        if (!trimmed.startsWith(ENC_PREFIX)) {
            // Tương thích ngược với dữ liệu plaintext cũ trước khi bật mã hóa
            return trimmed;
        }
        try {
            byte[] combined = Base64.getDecoder().decode(trimmed.substring(ENC_PREFIX.length()));
            if (combined.length <= GCM_IV_BYTES) {
                return null;
            }
            byte[] iv = new byte[GCM_IV_BYTES];
            byte[] cipherBytes = new byte[combined.length - GCM_IV_BYTES];
            System.arraycopy(combined, 0, iv, 0, GCM_IV_BYTES);
            System.arraycopy(combined, GCM_IV_BYTES, cipherBytes, 0, cipherBytes.length);

            Cipher cipher = Cipher.getInstance("AES/GCM/NoPadding");
            cipher.init(Cipher.DECRYPT_MODE, resolveAesKey(), new GCMParameterSpec(GCM_TAG_BITS, iv));
            return new String(cipher.doFinal(cipherBytes), StandardCharsets.UTF_8);
        } catch (Exception ex) {
            log.warn("Không thể giải mã API Key đã lưu trong CSDL (có thể AI_ENCRYPTION_SECRET đã thay đổi): {}", ex.getMessage());
            return null;
        }
    }

    @Override
    public AiConnectionTestResultDTO testGeminiConnection(String candidateApiKey, String candidateModel) {
        return testAiConnection(null, candidateApiKey, candidateModel, null);
    }

    @Override
    public AiConnectionTestResultDTO testAiConnection(
            String provider,
            String candidateApiKey,
            String candidateModel,
            String candidateBaseUrl) {

        String trimmedCandidate = candidateApiKey == null ? "" : candidateApiKey.trim();
        String effectiveKey;
        if (!trimmedCandidate.isEmpty() && !trimmedCandidate.contains("••")) {
            effectiveKey = GeminiConfig.normalizeApiKey(trimmedCandidate);
            if (effectiveKey == null) {
                return AiConnectionTestResultDTO.builder()
                        .success(false)
                        .statusCode(400)
                        .model(candidateModel)
                        .message("API Key bạn vừa nhập là giá trị mẫu hoặc không hợp lệ.")
                        .latencyMs(0)
                        .build();
            }
        } else {
            effectiveKey = getEffectiveApiKey();
        }

        String resolvedProvider = normalizeProvider(provider);
        if (resolvedProvider == null) {
            boolean explicitBase = candidateBaseUrl != null && !candidateBaseUrl.isBlank();
            if (!trimmedCandidate.isEmpty() || explicitBase) {
                resolvedProvider = GeminiConfig.detectProviderFromKeyOrUrl(effectiveKey, candidateBaseUrl);
            } else {
                resolvedProvider = getEffectiveProvider();
            }
        }

        String modelToUse = (candidateModel != null && !candidateModel.trim().isEmpty())
                ? candidateModel.trim()
                : (!PROVIDER_GEMINI.equals(resolvedProvider) && PROVIDER_GEMINI.equals(getEffectiveProvider())
                        ? defaultModelForProvider(resolvedProvider)
                        : getEffectiveModel());

        String baseUrlToUse = (candidateBaseUrl != null && !candidateBaseUrl.trim().isEmpty())
                ? candidateBaseUrl.trim().replaceAll("/+$", "")
                : (resolvedProvider.equals(getEffectiveProvider())
                        ? getEffectiveBaseUrl()
                        : defaultBaseUrlForProvider(resolvedProvider));

        if (!PROVIDER_OLLAMA.equals(resolvedProvider) && effectiveKey == null) {
            return AiConnectionTestResultDTO.builder()
                    .success(false)
                    .statusCode(400)
                    .model(modelToUse)
                    .message("Chưa cấu hình API Key cho " + resolvedProvider + ". Hãy dán key vào ô nhập liệu hoặc chọn Ollama Local.")
                    .latencyMs(0)
                    .build();
        }

        if (!PROVIDER_GEMINI.equals(resolvedProvider)) {
            return testOpenAiCompatibleConnection(resolvedProvider, baseUrlToUse, modelToUse, effectiveKey);
        }

        Map<String, Object> payload = Map.of(
                "contents", List.of(Map.of(
                        "role", "user",
                        "parts", List.of(Map.of("text", "Trả lời ngắn gọn: OK"))
                )),
                "generationConfig", Map.of(
                        "temperature", 0.0,
                        "maxOutputTokens", 32
                )
        );

        long startMs = System.currentTimeMillis();
        try {
            GeminiConfig.GeminiCallResult callResult = GeminiConfig.executeGenerateContentWithFallback(
                    restClient, baseUrlToUse, modelToUse, effectiveKey, payload);
            GeminiConfig.GeminiRawResponse rawResponse = callResult.response();
            String usedModel = callResult.usedModel();
            long latency = System.currentTimeMillis() - startMs;

            if (!rawResponse.is2xxSuccessful()) {
                int statusCode = rawResponse.statusCode();
                String body = rawResponse.body();
                String googleMsg = GeminiConfig.extractGoogleErrorMessage(body, objectMapper);
                log.warn("Kiểm tra kết nối Gemini AI thất bại - HTTP {} (model={}): {}",
                        statusCode, usedModel, GeminiConfig.redactApiKeyFromText(body, effectiveKey));

                return AiConnectionTestResultDTO.builder()
                        .success(false)
                        .statusCode(statusCode)
                        .model(usedModel)
                        .message(GeminiConfig.translateGeminiHttpError(statusCode, body, googleMsg, usedModel, false))
                        .latencyMs(latency)
                        .build();
            }

            String replyText = extractPingReply(rawResponse.body());
            String okMessage = callResult.usedFallback()
                    ? "Kết nối thành công! Model chính đang quá tải (503), hệ thống đã tự chuyển sang model dự phòng " + usedModel + "."
                    : "Kết nối Google Gemini API thành công! Hệ thống đã sẵn sàng hoạt động.";

            return AiConnectionTestResultDTO.builder()
                    .success(true)
                    .statusCode(rawResponse.statusCode())
                    .model(usedModel)
                    .reply(replyText)
                    .message(okMessage)
                    .latencyMs(latency)
                    .build();
        } catch (ResourceAccessException ex) {
            long latency = System.currentTimeMillis() - startMs;
            log.warn("Kiểm tra kết nối Gemini AI timeout/mạng (model={}): {}",
                    modelToUse, GeminiConfig.redactApiKeyFromText(ex.getMessage(), effectiveKey));

            return AiConnectionTestResultDTO.builder()
                    .success(false)
                    .statusCode(504)
                    .model(modelToUse)
                    .message("Quá thời gian kết nối tới máy chủ Google Gemini (Timeout). Vui lòng kiểm tra kết nối Internet.")
                    .latencyMs(latency)
                    .build();
        } catch (Exception ex) {
            long latency = System.currentTimeMillis() - startMs;
            String safeErr = GeminiConfig.redactApiKeyFromText(ex.getMessage(), effectiveKey);
            log.error("Lỗi không xác định khi kiểm tra kết nối Gemini AI (model={}): {}", modelToUse, safeErr, ex);

            return AiConnectionTestResultDTO.builder()
                    .success(false)
                    .statusCode(500)
                    .model(modelToUse)
                    .message("Lỗi kết nối tới Google Gemini: " + safeErr)
                    .latencyMs(latency)
                    .build();
        }
    }

    private AiConnectionTestResultDTO testOpenAiCompatibleConnection(
            String provider,
            String baseUrl,
            String model,
            String apiKey) {

        long startMs = System.currentTimeMillis();
        try {
            GeminiConfig.GeminiRawResponse rawResponse = GeminiConfig.executeOpenAiChatCompletion(
                    restClient, baseUrl, model, apiKey, null, "Reply with just: OK", 0.0, 32);
            long latency = System.currentTimeMillis() - startMs;

            if (!rawResponse.is2xxSuccessful()) {
                int statusCode = rawResponse.statusCode();
                String body = rawResponse.body();
                String errMsg = GeminiConfig.extractGoogleErrorMessage(body, objectMapper);
                return AiConnectionTestResultDTO.builder()
                        .success(false)
                        .statusCode(statusCode)
                        .model(model)
                        .message(GeminiConfig.translateOpenAiHttpError(statusCode, body, errMsg, model, provider))
                        .latencyMs(latency)
                        .build();
            }

            String replyText = GeminiConfig.extractOpenAiReplyText(rawResponse.body(), objectMapper);
            return AiConnectionTestResultDTO.builder()
                    .success(true)
                    .statusCode(rawResponse.statusCode())
                    .model(model)
                    .reply(replyText != null ? replyText : "OK")
                    .message("Kết nối " + provider + " thành công! Hệ thống đã sẵn sàng hoạt động.")
                    .latencyMs(latency)
                    .build();
        } catch (ResourceAccessException ex) {
            long latency = System.currentTimeMillis() - startMs;
            String hint = PROVIDER_OLLAMA.equals(provider)
                    ? "Không kết nối được tới Ollama Local (" + baseUrl + "). Hãy kiểm tra bạn đã bật Ollama trên máy chưa."
                    : "Quá thời gian kết nối tới " + provider + " (Timeout). Vui lòng kiểm tra Internet hoặc Base URL.";
            return AiConnectionTestResultDTO.builder()
                    .success(false)
                    .statusCode(504)
                    .model(model)
                    .message(hint)
                    .latencyMs(latency)
                    .build();
        } catch (Exception ex) {
            long latency = System.currentTimeMillis() - startMs;
            String safeErr = GeminiConfig.redactApiKeyFromText(ex.getMessage(), apiKey);
            return AiConnectionTestResultDTO.builder()
                    .success(false)
                    .statusCode(500)
                    .model(model)
                    .message("Lỗi kết nối tới " + provider + ": " + safeErr)
                    .latencyMs(latency)
                    .build();
        }
    }

    @Override
    public List<String> listAvailableModels(String provider, String candidateApiKey, String candidateBaseUrl) {
        String trimmedCandidate = candidateApiKey == null ? "" : candidateApiKey.trim();
        String effectiveKey = (!trimmedCandidate.isEmpty() && !trimmedCandidate.contains("••"))
                ? GeminiConfig.normalizeApiKey(trimmedCandidate)
                : getEffectiveApiKey();

        String resolvedProvider = normalizeProvider(provider);
        if (resolvedProvider == null) {
            resolvedProvider = (!trimmedCandidate.isEmpty() || (candidateBaseUrl != null && !candidateBaseUrl.isBlank()))
                    ? GeminiConfig.detectProviderFromKeyOrUrl(effectiveKey, candidateBaseUrl)
                    : getEffectiveProvider();
        }

        String baseUrlToUse = (candidateBaseUrl != null && !candidateBaseUrl.trim().isEmpty())
                ? candidateBaseUrl.trim().replaceAll("/+$", "")
                : (resolvedProvider.equals(getEffectiveProvider())
                        ? getEffectiveBaseUrl()
                        : defaultBaseUrlForProvider(resolvedProvider));

        if (!PROVIDER_OLLAMA.equals(resolvedProvider) && effectiveKey == null) {
            throw new BusinessRuleException("Vui lòng nhập hoặc lưu API Key trước khi tải danh sách model.");
        }

        try {
            return GeminiConfig.fetchAvailableModels(restClient, objectMapper, resolvedProvider, baseUrlToUse, effectiveKey);
        } catch (Exception ex) {
            String safeMsg = GeminiConfig.redactApiKeyFromText(ex.getMessage(), effectiveKey);
            throw new BusinessRuleException("Không thể tải danh sách model từ " + resolvedProvider + ": " + safeMsg);
        }
    }

    private String extractPingReply(String rawResponse) {
        if (rawResponse == null || rawResponse.isBlank()) {
            return "OK";
        }
        try {
            JsonNode root = objectMapper.readTree(rawResponse);
            JsonNode textNode = root.path("candidates").path(0).path("content").path("parts").path(0).path("text");
            String text = textNode.asText("").trim();
            return text.isEmpty() ? "OK" : text;
        } catch (Exception ex) {
            return "OK";
        }
    }
}
