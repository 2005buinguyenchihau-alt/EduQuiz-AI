package com.exam.aiquiz.service.impl;

import com.exam.aiquiz.config.GeminiConfig;
import com.exam.aiquiz.enums.RoleName;
import com.exam.aiquiz.exception.BusinessRuleException;
import com.exam.aiquiz.service.AiAssistantService;
import com.exam.aiquiz.service.AiConfigService;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.web.client.ResourceAccessException;
import org.springframework.web.client.RestClient;

import java.util.List;
import java.util.Map;

@Service
@RequiredArgsConstructor
@Slf4j
public class AiAssistantServiceImpl implements AiAssistantService {

    private final RestClient restClient;
    private final ObjectMapper objectMapper;
    private final AiConfigService aiConfigService;

    @Override
    public String chat(String message, RoleName roleName) {
        String provider = aiConfigService.getEffectiveProvider();
        if (provider == null || provider.isBlank()) {
            provider = AiConfigService.PROVIDER_GEMINI;
        }
        boolean isOpenAi = !AiConfigService.PROVIDER_GEMINI.equalsIgnoreCase(provider);
        boolean keyOptional = AiConfigService.PROVIDER_OLLAMA.equalsIgnoreCase(provider);

        String effectiveApiKey = aiConfigService.getEffectiveApiKey();
        if (!keyOptional && effectiveApiKey == null) {
            throw new BusinessRuleException(
                    "Trợ lý AI chưa được cấu hình Google Gemini API Key (biến môi trường GEMINI_API_KEY). Vui lòng cấu hình trong Cài đặt AI (/admin/settings) hoặc liên hệ quản trị viên để kích hoạt."
            );
        }

        if (message == null || message.trim().isEmpty()) {
            throw new BusinessRuleException("Vui lòng nhập nội dung câu hỏi cho trợ lý AI.");
        }

        String trimmedMessage = message.trim();
        if (isOpenAi) {
            return callOpenAiCompatible(provider, buildSystemPrompt(roleName), trimmedMessage, effectiveApiKey);
        }

        Map<String, Object> payload = buildRequestPayload(trimmedMessage, roleName);
        String rawResponse = callGeminiApi(payload, effectiveApiKey);
        return extractReplyText(rawResponse);
    }

    private String buildSystemPrompt(RoleName roleName) {
        if (roleName == null) {
            return "Bạn là Trợ lý AI của hệ thống khảo thí trực tuyến EduQuiz AI. Hãy trả lời ngắn gọn, lịch sự bằng tiếng Việt.";
        }
        return switch (roleName) {
            case ROLE_TEACHER -> """
                    Bạn là Trợ lý AI học thuật dành cho Giảng viên trên hệ thống EduQuiz AI.
                    Nhiệm vụ: Hỗ trợ gợi ý câu hỏi trắc nghiệm theo mức độ nhận thức (Dễ, Trung bình, Khó), viết lời giải thích đáp án sư phạm, tư vấn cấu trúc ma trận đề thi và hướng dẫn sử dụng chức năng Số hóa câu hỏi từ file PDF bằng AI.
                    Phong cách: Trả lời bằng tiếng Việt rõ ràng, súc tích, chuyên nghiệp và đi thẳng vào trọng tâm.
                    """;
            case ROLE_STUDENT -> """
                    Bạn là Trợ lý AI học tập dành cho Sinh viên trên hệ thống EduQuiz AI.
                    Nhiệm vụ: Giải thích khái niệm môn học dễ hiểu, gợi ý phương pháp ôn tập và hướng dẫn thao tác trong hệ thống thi trực tuyến (lưu bài tự động, nộp bài, xem lại kết quả).
                    Quy tắc: Tuyệt đối từ chối giải hộ hoặc cung cấp đáp án trực tiếp nếu người dùng hỏi bài thi đang diễn ra.
                    Phong cách: Trả lời bằng tiếng Việt ngắn gọn, dễ hiểu, khích lệ học tập.
                    """;
            case ROLE_ADMIN -> """
                    Bạn là Trợ lý AI vận hành dành cho Quản trị viên trên hệ thống EduQuiz AI.
                    Nhiệm vụ: Hướng dẫn quản trị người dùng (tạo tài khoản, phân quyền Admin/Giảng viên/Sinh viên, khóa/mở khóa tài khoản, cấp lại mật khẩu), theo dõi số liệu Dashboard và hướng dẫn cấu hình API Key tại trang Cài đặt AI (/admin/settings) hoặc biến môi trường GEMINI_API_KEY.
                    Phong cách: Trả lời bằng tiếng Việt súc tích, chính xác.
                    """;
        };
    }

    private Map<String, Object> buildRequestPayload(String userMessage, RoleName roleName) {
        String systemPrompt = buildSystemPrompt(roleName);
        Map<String, Object> systemInstruction = Map.of(
                "parts", List.of(Map.of("text", systemPrompt))
        );
        Map<String, Object> userContent = Map.of(
                "role", "user",
                "parts", List.of(Map.of("text", userMessage))
        );
        Map<String, Object> generationConfig = Map.of(
                "temperature", 0.5,
                "maxOutputTokens", 1024
        );
        return Map.of(
                "systemInstruction", systemInstruction,
                "contents", List.of(userContent),
                "generationConfig", generationConfig
        );
    }

    private String callOpenAiCompatible(String provider, String systemPrompt, String userMessage, String apiKey) {
        String model = aiConfigService.getEffectiveModel();
        String baseUrl = aiConfigService.getEffectiveBaseUrl();
        try {
            GeminiConfig.GeminiRawResponse rawResponse = GeminiConfig.executeOpenAiChatCompletion(
                    restClient, baseUrl, model, apiKey, systemPrompt, userMessage, 0.5, 1024);

            if (!rawResponse.is2xxSuccessful()) {
                String errMsg = GeminiConfig.extractGoogleErrorMessage(rawResponse.body(), objectMapper);
                log.error("{} Assistant HTTP Error {} (model={}): {}",
                        provider, rawResponse.statusCode(), model,
                        GeminiConfig.redactApiKeyFromText(rawResponse.body(), apiKey));
                throw new BusinessRuleException(
                        GeminiConfig.translateOpenAiHttpError(rawResponse.statusCode(), rawResponse.body(), errMsg, model, provider)
                );
            }

            String reply = GeminiConfig.extractOpenAiReplyText(rawResponse.body(), objectMapper);
            if (reply == null || reply.isBlank()) {
                throw new BusinessRuleException("Phản hồi từ trợ lý AI bị trống.");
            }
            return reply;
        } catch (BusinessRuleException ex) {
            throw ex;
        } catch (ResourceAccessException ex) {
            throw new BusinessRuleException("Quá thời gian kết nối tới máy chủ " + provider + " (Timeout). Vui lòng thử lại.");
        } catch (Exception ex) {
            log.error("Lỗi khi gọi {} Assistant (model={}): {}",
                    provider, model, GeminiConfig.redactApiKeyFromText(ex.getMessage(), apiKey), ex);
            throw new BusinessRuleException("Không thể kết nối tới trợ lý AI lúc này. Vui lòng thử lại sau.");
        }
    }

    private String callGeminiApi(Map<String, Object> payload, String effectiveApiKey) {
        String effectiveModel = aiConfigService.getEffectiveModel();
        log.debug("Gửi tin nhắn Trợ lý AI tới Gemini model {}", effectiveModel);

        try {
            GeminiConfig.GeminiCallResult callResult = GeminiConfig.executeGenerateContentWithFallback(
                    restClient, aiConfigService.getEffectiveBaseUrl(), effectiveModel, effectiveApiKey, payload);
            GeminiConfig.GeminiRawResponse rawResponse = callResult.response();

            if (!rawResponse.is2xxSuccessful()) {
                int statusCode = rawResponse.statusCode();
                String body = rawResponse.body();
                String googleMsg = GeminiConfig.extractGoogleErrorMessage(body, objectMapper);
                log.error("Gemini Assistant HTTP Error {} (model={}): {}",
                        statusCode, callResult.usedModel(), GeminiConfig.redactApiKeyFromText(body, effectiveApiKey));
                throw new BusinessRuleException(
                        GeminiConfig.translateGeminiHttpError(statusCode, body, googleMsg, callResult.usedModel(), false)
                );
            }
            return rawResponse.body();
        } catch (BusinessRuleException ex) {
            throw ex;
        } catch (ResourceAccessException ex) {
            log.error("Gemini Assistant Timeout/Network error (model={}): {}",
                    effectiveModel, GeminiConfig.redactApiKeyFromText(ex.getMessage(), effectiveApiKey));
            throw new BusinessRuleException("Quá thời gian kết nối tới máy chủ Google Gemini (Timeout). Vui lòng thử lại.");
        } catch (Exception ex) {
            log.error("Lỗi không mong muốn khi gọi Gemini Assistant (model={}): {}",
                    effectiveModel, GeminiConfig.redactApiKeyFromText(ex.getMessage(), effectiveApiKey), ex);
            throw new BusinessRuleException("Không thể kết nối tới trợ lý AI lúc này. Vui lòng thử lại sau.");
        }
    }

    private String extractReplyText(String rawResponse) {
        if (rawResponse == null || rawResponse.trim().isEmpty()) {
            throw new BusinessRuleException("Trợ lý AI không nhận được phản hồi từ máy chủ.");
        }
        try {
            JsonNode root = objectMapper.readTree(rawResponse);
            JsonNode candidates = root.path("candidates");
            if (candidates.isMissingNode() || !candidates.isArray() || candidates.isEmpty()) {
                throw new BusinessRuleException("Trợ lý AI không tạo được câu trả lời cho yêu cầu này.");
            }
            JsonNode parts = candidates.get(0).path("content").path("parts");
            if (!parts.isArray() || parts.isEmpty()) {
                throw new BusinessRuleException("Phản hồi từ trợ lý AI bị trống.");
            }
            String text = parts.get(0).path("text").asText("").trim();
            if (text.isEmpty()) {
                throw new BusinessRuleException("Phản hồi từ trợ lý AI bị trống.");
            }
            return text;
        } catch (BusinessRuleException ex) {
            throw ex;
        } catch (Exception ex) {
            log.error("Lỗi đọc JSON phản hồi từ Gemini Assistant: {}", ex.getMessage(), ex);
            throw new BusinessRuleException("Không thể xử lý phản hồi từ trợ lý AI.");
        }
    }
}
