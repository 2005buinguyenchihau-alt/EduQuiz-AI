package com.exam.aiquiz.config;

import com.exam.aiquiz.service.AiConfigService;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.ApplicationRunner;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.web.client.RestClient;

import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.net.URI;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.regex.Pattern;
import java.util.zip.GZIPInputStream;

@Configuration
@Slf4j
public class GeminiConfig {

    private static final Pattern QUERY_KEY_PATTERN = Pattern.compile("(?i)([?&]key=)[^&\\s\"']+");

    public static final List<String> GEMINI_FALLBACK_MODELS = List.of(
            "gemini-2.5-flash",
            "gemini-2.5-flash-lite"
    );

    private static final Set<String> KNOWN_PLACEHOLDERS = Set.of(
            "your_google_gemini_api_key_here",
            "placeholder",
            "changeme",
            "replace_me",
            "<gemini_api_key>"
    );

    public record GeminiRawResponse(int statusCode, String body) {
        public boolean is2xxSuccessful() {
            return statusCode >= 200 && statusCode < 300;
        }
    }

    public record GeminiCallResult(GeminiRawResponse response, String usedModel, boolean usedFallback) {
    }

    /**
     * Chuẩn hóa và kiểm tra tính hợp lệ cơ bản của API Key.
     * Loại bỏ khoảng trắng, dấu ngoặc bọc và bỏ qua các giá trị mẫu placeholder.
     */
    public static String normalizeApiKey(String rawKey) {
        if (rawKey == null) {
            return null;
        }
        String trimmed = rawKey.trim();
        if (trimmed.length() >= 2
                && ((trimmed.startsWith("\"") && trimmed.endsWith("\""))
                || (trimmed.startsWith("'") && trimmed.endsWith("'")))) {
            trimmed = trimmed.substring(1, trimmed.length() - 1).trim();
        }
        if (trimmed.isEmpty() || isPlaceholderValue(trimmed)) {
            return null;
        }
        return trimmed;
    }

    private static boolean isPlaceholderValue(String value) {
        String lower = value.toLowerCase(Locale.ROOT);
        return KNOWN_PLACEHOLDERS.contains(lower)
                || lower.startsWith("your_")
                || lower.startsWith("aizasyyour")
                || value.contains("...")
                || value.contains("••");
    }

    /**
     * Tự nhận diện provider dựa theo tiền tố API key hoặc URL khi người dùng chưa chọn rõ.
     */
    public static String detectProviderFromKeyOrUrl(String apiKey, String baseUrl) {
        if (baseUrl != null && !baseUrl.isBlank()) {
            String lowerUrl = baseUrl.toLowerCase(Locale.ROOT);
            if (lowerUrl.contains("groq.com")) {
                return AiConfigService.PROVIDER_GROQ;
            }
            if (lowerUrl.contains("openrouter.ai")) {
                return AiConfigService.PROVIDER_OPENROUTER;
            }
            if (lowerUrl.contains("localhost:11434") || lowerUrl.contains("127.0.0.1:11434") || lowerUrl.contains("ollama")) {
                return AiConfigService.PROVIDER_OLLAMA;
            }
            if (!lowerUrl.contains("generativelanguage.googleapis.com")) {
                return AiConfigService.PROVIDER_OPENAI_COMPATIBLE;
            }
        }
        if (apiKey != null && !apiKey.isBlank()) {
            String trimmed = apiKey.trim();
            if (trimmed.startsWith("gsk_")) {
                return AiConfigService.PROVIDER_GROQ;
            }
            if (trimmed.startsWith("sk-or-")) {
                return AiConfigService.PROVIDER_OPENROUTER;
            }
            if (trimmed.startsWith("sk-")) {
                return AiConfigService.PROVIDER_OPENAI_COMPATIBLE;
            }
        }
        return AiConfigService.PROVIDER_GEMINI;
    }

    /**
     * Che bớt API key để hiển thị an toàn trên giao diện quản trị (ví dụ AIzaSy••••••••abcd).
     */
    public static String maskApiKey(String rawKey) {
        String normalized = normalizeApiKey(rawKey);
        if (normalized == null) {
            return null;
        }
        int len = normalized.length();
        if (len >= 10) {
            return normalized.substring(0, 6) + "••••••••" + normalized.substring(len - 4);
        }
        if (len >= 5) {
            return normalized.substring(0, 2) + "••••" + normalized.substring(len - 2);
        }
        return "••••";
    }

    /**
     * Che giá trị API Key nếu xuất hiện trong thông báo lỗi mạng/URL trước khi ghi log hoặc trả về UI.
     */
    public static String redactApiKeyFromText(String text, String apiKey) {
        if (text == null) {
            return "";
        }
        String sanitized = QUERY_KEY_PATTERN.matcher(text).replaceAll("$1***");
        if (apiKey != null && !apiKey.isBlank()) {
            sanitized = sanitized.replace(apiKey, "***");
            String encoded = URLEncoder.encode(apiKey, StandardCharsets.UTF_8);
            sanitized = sanitized.replace(encoded, "***");
        }
        return sanitized;
    }

    /**
     * Xây dựng native Gemini REST URL chuẩn:
     * https://generativelanguage.googleapis.com/v1beta/models/{model}:generateContent?key={apiKey}
     */
    public static URI buildGenerateContentUri(String baseUrl, String model, String apiKey) {
        String safeBase = (baseUrl == null || baseUrl.isBlank())
                ? AiConfigService.DEFAULT_BASE_URL
                : baseUrl.trim().replaceAll("/+$", "");
        String safeModel = (model == null || model.isBlank())
                ? AiConfigService.DEFAULT_MODEL
                : model.trim();
        String encodedKey = URLEncoder.encode(apiKey != null ? apiKey.trim() : "", StandardCharsets.UTF_8);
        return URI.create(safeBase + "/" + safeModel + ":generateContent?key=" + encodedKey);
    }

    public static URI buildOpenAiChatCompletionsUri(String baseUrl) {
        String safeBase = (baseUrl == null || baseUrl.isBlank())
                ? AiConfigService.GROQ_BASE_URL
                : baseUrl.trim().replaceAll("/+$", "");
        if (safeBase.endsWith("/chat/completions")) {
            return URI.create(safeBase);
        }
        return URI.create(safeBase + "/chat/completions");
    }

    /**
     * Gọi Google Gemini native generateContent qua RestClient.exchange(...) để đọc trực tiếp byte UTF-8,
     * tránh lỗi UnknownContentTypeException khi server trả về Content-Type: application/octet-stream.
     */
    public static GeminiRawResponse executeGenerateContent(
            RestClient restClient,
            String baseUrl,
            String model,
            String apiKey,
            Map<String, Object> payload) {

        URI endpointUri = buildGenerateContentUri(baseUrl, model, apiKey);
        return restClient.post()
                .uri(endpointUri)
                .contentType(MediaType.APPLICATION_JSON)
                .accept(MediaType.APPLICATION_JSON)
                .header(HttpHeaders.ACCEPT_ENCODING, "identity")
                .body(payload)
                .exchange((request, response) -> {
                    int statusCode = response.getStatusCode().value();
                    InputStream bodyStream = response.getBody();
                    byte[] rawBytes = bodyStream != null ? bodyStream.readAllBytes() : new byte[0];
                    String contentEncoding = response.getHeaders().getFirst(HttpHeaders.CONTENT_ENCODING);
                    String bodyText = decodeResponseBytes(rawBytes, contentEncoding);
                    return new GeminiRawResponse(statusCode, bodyText);
                });
    }

    /**
     * Gọi Gemini có tự động fallback model dự phòng khi model chính bị HTTP 503 (quá tải).
     */
    public static GeminiCallResult executeGenerateContentWithFallback(
            RestClient restClient,
            String baseUrl,
            String primaryModel,
            String apiKey,
            Map<String, Object> payload) {

        String safePrimary = (primaryModel == null || primaryModel.isBlank())
                ? AiConfigService.DEFAULT_MODEL
                : primaryModel.trim();
        GeminiRawResponse primaryResponse = executeGenerateContent(restClient, baseUrl, safePrimary, apiKey, payload);
        if (primaryResponse.is2xxSuccessful() || primaryResponse.statusCode() != 503) {
            return new GeminiCallResult(primaryResponse, safePrimary, false);
        }

        // Chỉ thử fallback sang các model Gemini ổn định khi model chính quá tải (503)
        for (String fallbackModel : GEMINI_FALLBACK_MODELS) {
            if (fallbackModel.equalsIgnoreCase(safePrimary)) {
                continue;
            }
            log.warn("Model Gemini {} đang quá tải (HTTP 503), tự động thử model dự phòng {}...", safePrimary, fallbackModel);
            GeminiRawResponse fallbackResp = executeGenerateContent(restClient, baseUrl, fallbackModel, apiKey, payload);
            if (fallbackResp.is2xxSuccessful()) {
                return new GeminiCallResult(fallbackResp, fallbackModel, true);
            }
            if (fallbackResp.statusCode() != 503 && fallbackResp.statusCode() != 404) {
                return new GeminiCallResult(fallbackResp, fallbackModel, true);
            }
        }
        return new GeminiCallResult(primaryResponse, safePrimary, false);
    }

    /**
     * Gọi API chuẩn OpenAI Chat Completions (/v1/chat/completions) dùng chung cho Groq, OpenRouter, Ollama Local.
     */
    public static GeminiRawResponse executeOpenAiChatCompletion(
            RestClient restClient,
            String baseUrl,
            String model,
            String apiKey,
            String systemPrompt,
            String userPrompt,
            double temperature,
            int maxTokens) {

        URI endpointUri = buildOpenAiChatCompletionsUri(baseUrl);
        List<Map<String, String>> messages = new ArrayList<>();
        if (systemPrompt != null && !systemPrompt.isBlank()) {
            messages.add(Map.of("role", "system", "content", systemPrompt));
        }
        messages.add(Map.of("role", "user", "content", userPrompt));

        Map<String, Object> payload = Map.of(
                "model", model,
                "messages", messages,
                "temperature", temperature,
                "max_tokens", maxTokens
        );

        RestClient.RequestBodySpec req = restClient.post()
                .uri(endpointUri)
                .contentType(MediaType.APPLICATION_JSON)
                .accept(MediaType.APPLICATION_JSON)
                .header(HttpHeaders.ACCEPT_ENCODING, "identity");

        if (apiKey != null && !apiKey.isBlank()) {
            req = req.header(HttpHeaders.AUTHORIZATION, "Bearer " + apiKey.trim());
        }

        return req.body(payload).exchange((request, response) -> {
            int statusCode = response.getStatusCode().value();
            InputStream bodyStream = response.getBody();
            byte[] rawBytes = bodyStream != null ? bodyStream.readAllBytes() : new byte[0];
            String contentEncoding = response.getHeaders().getFirst(HttpHeaders.CONTENT_ENCODING);
            String bodyText = decodeResponseBytes(rawBytes, contentEncoding);
            return new GeminiRawResponse(statusCode, bodyText);
        });
    }

    public static URI buildGeminiListModelsUri(String baseUrl, String apiKey) {
        String safeBase = (baseUrl == null || baseUrl.isBlank())
                ? AiConfigService.DEFAULT_BASE_URL
                : baseUrl.trim().replaceAll("/+$", "");
        String encodedKey = URLEncoder.encode(apiKey != null ? apiKey.trim() : "", StandardCharsets.UTF_8);
        return URI.create(safeBase + "?key=" + encodedKey);
    }

    public static URI buildOpenAiListModelsUri(String baseUrl) {
        String safeBase = (baseUrl == null || baseUrl.isBlank())
                ? AiConfigService.GROQ_BASE_URL
                : baseUrl.trim().replaceAll("/+$", "");
        if (safeBase.endsWith("/chat/completions")) {
            safeBase = safeBase.substring(0, safeBase.length() - "/chat/completions".length());
        }
        return URI.create(safeBase + "/models");
    }

    public static List<String> fetchAvailableModels(
            RestClient restClient,
            ObjectMapper objectMapper,
            String provider,
            String baseUrl,
            String apiKey) throws IOException {

        boolean isGemini = provider == null || AiConfigService.PROVIDER_GEMINI.equalsIgnoreCase(provider);
        URI uri = isGemini ? buildGeminiListModelsUri(baseUrl, apiKey) : buildOpenAiListModelsUri(baseUrl);

        RestClient.RequestHeadersSpec<?> req = restClient.get()
                .uri(uri)
                .accept(MediaType.APPLICATION_JSON)
                .header(HttpHeaders.ACCEPT_ENCODING, "identity");
        if (!isGemini && apiKey != null && !apiKey.isBlank()) {
            req = req.header(HttpHeaders.AUTHORIZATION, "Bearer " + apiKey.trim());
        }

        GeminiRawResponse raw = req.exchange((request, response) -> {
            int statusCode = response.getStatusCode().value();
            InputStream bodyStream = response.getBody();
            byte[] rawBytes = bodyStream != null ? bodyStream.readAllBytes() : new byte[0];
            String contentEncoding = response.getHeaders().getFirst(HttpHeaders.CONTENT_ENCODING);
            return new GeminiRawResponse(statusCode, decodeResponseBytes(rawBytes, contentEncoding));
        });

        if (!raw.is2xxSuccessful()) {
            String err = extractGoogleErrorMessage(raw.body(), objectMapper);
            throw new IllegalStateException("HTTP " + raw.statusCode() + (err != null ? ": " + err : ""));
        }

        JsonNode root = objectMapper.readTree(raw.body());
        List<String> models = new ArrayList<>();
        if (isGemini) {
            for (JsonNode m : root.path("models")) {
                boolean supportsGenerate = false;
                for (JsonNode method : m.path("supportedGenerationMethods")) {
                    if ("generateContent".equals(method.asText())) {
                        supportsGenerate = true;
                        break;
                    }
                }
                if (supportsGenerate) {
                    String name = m.path("name").asText("");
                    if (name.startsWith("models/")) {
                        name = name.substring("models/".length());
                    }
                    if (!name.isBlank()) {
                        models.add(name);
                    }
                }
            }
        } else {
            for (JsonNode m : root.path("data")) {
                String id = m.path("id").asText("").trim();
                if (!id.isBlank()) {
                    models.add(id);
                }
            }
        }
        return models;
    }

    public static String extractOpenAiReplyText(String rawBody, ObjectMapper objectMapper) {
        if (rawBody == null || rawBody.isBlank() || objectMapper == null) {
            return null;
        }
        try {
            JsonNode root = objectMapper.readTree(rawBody);
            String content = root.path("choices").path(0).path("message").path("content").asText("").trim();
            return content.isEmpty() ? null : content;
        } catch (Exception ex) {
            return null;
        }
    }

    private static String decodeResponseBytes(byte[] rawBytes, String contentEncoding) throws IOException {
        if (rawBytes == null || rawBytes.length == 0) {
            return "";
        }
        boolean hasGzipMagic = rawBytes.length >= 2
                && (rawBytes[0] & 0xFF) == 0x1F
                && (rawBytes[1] & 0xFF) == 0x8B;
        boolean hasGzipHeader = contentEncoding != null
                && contentEncoding.toLowerCase(Locale.ROOT).contains("gzip");

        if (hasGzipMagic || hasGzipHeader) {
            try (GZIPInputStream gzipStream = new GZIPInputStream(new ByteArrayInputStream(rawBytes))) {
                return new String(gzipStream.readAllBytes(), StandardCharsets.UTF_8);
            }
        }
        return new String(rawBytes, StandardCharsets.UTF_8);
    }

    /**
     * Trích xuất thông điệp lỗi từ JSON `error.message` do API trả về.
     */
    public static String extractGoogleErrorMessage(String rawBody, ObjectMapper objectMapper) {
        if (rawBody == null || rawBody.isBlank() || objectMapper == null) {
            return null;
        }
        try {
            JsonNode root = objectMapper.readTree(rawBody);
            String msg = root.path("error").path("message").asText("").trim();
            if (!msg.isEmpty()) {
                return msg;
            }
            String errText = root.path("error").asText("").trim();
            return errText.isEmpty() ? null : errText;
        } catch (Exception ex) {
            return null;
        }
    }

    public static String translateOpenAiHttpError(
            int statusCode,
            String responseBody,
            String errorMessage,
            String modelName,
            String provider) {

        String providerLabel = switch (provider == null ? "" : provider.toUpperCase(Locale.ROOT)) {
            case AiConfigService.PROVIDER_GROQ -> "Groq";
            case AiConfigService.PROVIDER_OPENROUTER -> "OpenRouter";
            case AiConfigService.PROVIDER_OLLAMA -> "Ollama Local";
            default -> "AI API";
        };
        String safeDetail = (errorMessage != null && !errorMessage.isBlank())
                ? " (Chi tiết: " + redactApiKeyFromText(errorMessage, null) + ")"
                : "";

        if (statusCode == 401 || statusCode == 403) {
            return "API Key của " + providerLabel + " không hợp lệ hoặc không có quyền truy cập (mã lỗi " + statusCode + ")." + safeDetail;
        }
        if (statusCode == 404) {
            if (AiConfigService.PROVIDER_OLLAMA.equalsIgnoreCase(provider)) {
                return "Không tìm thấy model '" + modelName + "' trên Ollama Local (mã lỗi 404). Hãy chạy 'ollama pull " + modelName + "' hoặc bấm nút 'Lấy model' để chọn model đã cài." + safeDetail;
            }
            return "Không tìm thấy model '" + modelName + "' trên " + providerLabel + " (mã lỗi 404)." + safeDetail;
        }
        if (statusCode == 429) {
            return providerLabel + " tạm thời vượt quá giới hạn truy vấn (429). Vui lòng thử lại sau giây lát." + safeDetail;
        }
        return providerLabel + " phản hồi lỗi (mã lỗi " + statusCode + ")." + safeDetail;
    }

    /**
     * Chuyển đổi mã lỗi HTTP và nội dung `error.message` từ Google Gemini API sang thông báo tiếng Việt rõ nguyên nhân.
     */
    public static String translateGeminiHttpError(
            int statusCode,
            String responseBody,
            String googleErrorMessage,
            String modelName,
            boolean isPdfContext) {

        String lowerBody = responseBody == null ? "" : responseBody.toLowerCase(Locale.ROOT);
        String safeModel = (modelName == null || modelName.isBlank()) ? AiConfigService.DEFAULT_MODEL : modelName.trim();
        String safeDetail = (googleErrorMessage != null && !googleErrorMessage.isBlank())
                ? " (Chi tiết từ Google: " + redactApiKeyFromText(googleErrorMessage, null) + ")"
                : "";

        if (statusCode == 400) {
            if (lowerBody.contains("api_key_invalid") || lowerBody.contains("api key not valid")) {
                return "Google Gemini API Key không hợp lệ (mã lỗi 400). Vui lòng kiểm tra lại key trong Cài đặt AI." + safeDetail;
            }
            String baseMsg = isPdfContext
                    ? "Yêu cầu gửi tới Gemini API không hợp lệ hoặc dữ liệu tài liệu vượt giới hạn token (mã lỗi 400)."
                    : "Yêu cầu gửi tới Gemini API không hợp lệ (mã lỗi 400). Vui lòng kiểm tra lại key hoặc tham số gửi lên.";
            return baseMsg + safeDetail;
        }
        if (statusCode == 401 || statusCode == 403) {
            return "Google Gemini API Key không hợp lệ hoặc không có quyền truy cập model (mã lỗi " + statusCode + ")." + safeDetail;
        }
        if (statusCode == 404) {
            return "Không tìm thấy model '" + safeModel + "' trên Google Gemini API (mã lỗi 404). Vui lòng kiểm tra tên model." + safeDetail;
        }
        if (statusCode == 429) {
            return "Hết hạn mức gọi API hoặc vượt quá hạn mức truy vấn (429). Vui lòng thử lại sau giây lát hoặc kiểm tra quota." + safeDetail;
        }
        if (statusCode >= 500) {
            return "Máy chủ Google Gemini đang gặp sự cố tạm thời (mã lỗi " + statusCode + "). Vui lòng thử lại sau." + safeDetail;
        }
        return "Dịch vụ Google Gemini phản hồi lỗi (mã lỗi " + statusCode + "). Vui lòng thử lại sau." + safeDetail;
    }

    @Bean
    public RestClient restClient() {
        SimpleClientHttpRequestFactory factory = new SimpleClientHttpRequestFactory();
        factory.setConnectTimeout(Duration.ofSeconds(25));
        factory.setReadTimeout(Duration.ofSeconds(180));

        return RestClient.builder()
                .requestFactory(factory)
                .build();
    }

    @Bean
    public ApplicationRunner geminiStartupDiagnosticRunner(AiConfigService aiConfigService) {
        return args -> {
            if (aiConfigService.isAiConfigured()) {
                log.info("AI Provider {} đã sẵn sàng (model: {}, nguồn: {}).",
                        aiConfigService.getEffectiveProvider(),
                        aiConfigService.getEffectiveModel(),
                        aiConfigService.getKeySource());
            } else {
                log.warn("Chưa cấu hình AI API Key. Hãy cấu hình tại /admin/settings (hỗ trợ Gemini, Groq, OpenRouter, Ollama Local) hoặc file .env.");
            }
        };
    }
}
