package com.exam.aiquiz.service;

import com.exam.aiquiz.dto.AiConnectionTestResultDTO;

import java.time.LocalDateTime;

public interface AiConfigService {

    String KEY_GEMINI_API_KEY = "GEMINI_API_KEY";
    String KEY_GEMINI_MODEL = "GEMINI_MODEL";
    String KEY_AI_PROVIDER = "AI_PROVIDER";
    String KEY_AI_BASE_URL = "AI_BASE_URL";

    String PROVIDER_GEMINI = "GEMINI";
    String PROVIDER_GROQ = "GROQ";
    String PROVIDER_OPENROUTER = "OPENROUTER";
    String PROVIDER_OLLAMA = "OLLAMA";
    String PROVIDER_OPENAI_COMPATIBLE = "OPENAI_COMPATIBLE";

    String DEFAULT_MODEL = "gemini-2.5-flash";
    String DEFAULT_FALLBACK_MODEL = "gemini-2.5-flash-lite";
    String DEFAULT_BASE_URL = "https://generativelanguage.googleapis.com/v1beta/models";
    String GROQ_BASE_URL = "https://api.groq.com/openai/v1";
    String OPENROUTER_BASE_URL = "https://openrouter.ai/api/v1";
    String OLLAMA_BASE_URL = "http://localhost:11434/v1";

    String DEFAULT_GROQ_MODEL = "llama-3.3-70b-versatile";
    String DEFAULT_OPENROUTER_MODEL = "meta-llama/llama-3.3-70b-instruct:free";
    String DEFAULT_OLLAMA_MODEL = "qwen2.5:3b";

    String getEffectiveApiKey();

    String getEffectiveModel();

    String getEffectiveBaseUrl();

    default String getEffectiveProvider() {
        return PROVIDER_GEMINI;
    }

    default boolean isOpenAiCompatibleProvider() {
        String provider = getEffectiveProvider();
        return provider != null && !PROVIDER_GEMINI.equalsIgnoreCase(provider);
    }

    default boolean isApiKeyOptional() {
        return PROVIDER_OLLAMA.equalsIgnoreCase(getEffectiveProvider());
    }

    boolean isAiConfigured();

    boolean hasDatabaseApiKey();

    String getMaskedApiKey();

    String getKeySource();

    LocalDateTime getLastUpdatedAt();

    void saveGeminiSettings(String rawApiKey, String model);

    default void saveAiSettings(String provider, String rawApiKey, String model, String baseUrl) {
        saveGeminiSettings(rawApiKey, model);
    }

    void clearDatabaseApiKey();

    AiConnectionTestResultDTO testGeminiConnection(String candidateApiKey, String candidateModel);

    default AiConnectionTestResultDTO testAiConnection(String provider, String candidateApiKey, String candidateModel, String candidateBaseUrl) {
        return testGeminiConnection(candidateApiKey, candidateModel);
    }

    default java.util.List<String> listAvailableModels(String provider, String candidateApiKey, String candidateBaseUrl) {
        return java.util.List.of();
    }
}
