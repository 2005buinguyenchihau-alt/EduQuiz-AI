package com.exam.aiquiz.service.impl;

import com.exam.aiquiz.config.GeminiConfig;
import com.exam.aiquiz.dto.*;
import com.exam.aiquiz.enums.DifficultyLevel;
import com.exam.aiquiz.enums.OptionLabel;
import com.exam.aiquiz.enums.QuestionType;
import com.exam.aiquiz.exception.BusinessRuleException;
import com.exam.aiquiz.service.AiConfigService;
import com.exam.aiquiz.service.GeminiAiService;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.web.client.ResourceAccessException;
import org.springframework.web.client.RestClient;

import java.util.*;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
@Slf4j
public class GeminiAiServiceImpl implements GeminiAiService {

    private static final int MAX_CONTEXT_QUESTIONS = 8;
    private static final int MAX_CHALLENGE_CONTEXT = 6;
    private static final int DEFAULT_CHUNK_CHAR_BUDGET = 12_000;
    private static final int OLLAMA_CHUNK_CHAR_BUDGET = 6_000;
    private static final int MAX_PARSE_RETRIES = 1;
    private static final int MAX_BACKFILL_CALLS = 2;

    private final RestClient restClient;
    private final ObjectMapper objectMapper;
    private final AiConfigService aiConfigService;

    @Override
    public List<AiQuestionPreviewDTO> generateQuestions(String extractedText,
                                                         int numQuestions,
                                                         DifficultyLevel difficultyLevel,
                                                         QuestionType questionType) {
        if (extractedText == null || extractedText.trim().isEmpty()) {
            throw new BusinessRuleException("Nội dung tài liệu rỗng, không thể tạo câu hỏi!");
        }

        int chunkBudget = AiConfigService.PROVIDER_OLLAMA.equalsIgnoreCase(aiConfigService.getEffectiveProvider())
                ? OLLAMA_CHUNK_CHAR_BUDGET
                : DEFAULT_CHUNK_CHAR_BUDGET;
        List<String> chunks = splitTextIntoBudgetChunks(extractedText.trim(), chunkBudget);
        if (chunks.size() <= 1) {
            return generateQuestionsFromSingleChunk(chunks.get(0), numQuestions, difficultyLevel, questionType, null);
        }

        log.info("Tài liệu dài {} ký tự -> chia thành {} chunks (ngân sách {}/chunk) để sinh {} câu hỏi",
                extractedText.trim().length(), chunks.size(), chunkBudget, numQuestions);

        int[] proportionalTargets = allocateQuotaByChunkLength(chunks, numQuestions);
        List<AiQuestionPreviewDTO> merged = new ArrayList<>();
        Set<String> seenContents = new HashSet<>();

        for (int i = 0; i < chunks.size() && merged.size() < numQuestions; i++) {
            int remainingNeeded = numQuestions - merged.size();
            int remainingChunks = chunks.size() - i;
            int minBalanced = (int) Math.ceil((double) remainingNeeded / remainingChunks);
            int chunkTarget = Math.min(remainingNeeded, Math.max(proportionalTargets[i], minBalanced));
            if (chunkTarget <= 0) {
                continue;
            }
            List<AiQuestionPreviewDTO> chunkQuestions = generateQuestionsFromSingleChunk(
                    chunks.get(i), chunkTarget, difficultyLevel, questionType, null);
            appendUniqueQuestions(merged, seenContents, chunkQuestions, numQuestions);
        }

        // Backfill pass nếu sau khi đi hết các chunk vẫn hụt quota (do model trả thiếu hoặc câu bị dedup)
        if (merged.size() < numQuestions) {
            List<Integer> chunkOrderByLength = new ArrayList<>();
            for (int i = 0; i < chunks.size(); i++) {
                chunkOrderByLength.add(i);
            }
            chunkOrderByLength.sort((a, b) -> Integer.compare(chunks.get(b).length(), chunks.get(a).length()));

            int backfillAttempts = 0;
            for (int idx : chunkOrderByLength) {
                if (merged.size() >= numQuestions || backfillAttempts >= MAX_BACKFILL_CALLS) {
                    break;
                }
                backfillAttempts++;
                int missing = numQuestions - merged.size();
                String avoidanceNote = buildAvoidanceInstruction(merged);
                log.info("Chunk pass còn thiếu {} câu ({}/{}), chạy lượt bù #{} trên chunk {}",
                        missing, merged.size(), numQuestions, backfillAttempts, idx + 1);
                List<AiQuestionPreviewDTO> extra = generateQuestionsFromSingleChunk(
                        chunks.get(idx), missing, difficultyLevel, questionType, avoidanceNote);
                appendUniqueQuestions(merged, seenContents, extra, numQuestions);
            }
        }

        if (merged.isEmpty()) {
            throw new BusinessRuleException("Không thể trích xuất câu hỏi hợp lệ từ các đoạn tài liệu đã chia!");
        }
        return merged;
    }

    private int[] allocateQuotaByChunkLength(List<String> chunks, int totalQuestions) {
        int n = chunks.size();
        int[] targets = new int[n];
        long totalChars = 0;
        for (String c : chunks) {
            totalChars += Math.max(1, c.length());
        }

        if (totalQuestions >= n) {
            Arrays.fill(targets, 1);
            int remaining = totalQuestions - n;
            double[] remainders = new double[n];
            int distributed = 0;
            for (int i = 0; i < n; i++) {
                double exactExtra = remaining * ((double) Math.max(1, chunks.get(i).length()) / totalChars);
                int whole = (int) Math.floor(exactExtra);
                targets[i] += whole;
                distributed += whole;
                remainders[i] = exactExtra - whole;
            }
            while (distributed < remaining) {
                int bestIdx = 0;
                for (int i = 1; i < n; i++) {
                    if (remainders[i] > remainders[bestIdx]) {
                        bestIdx = i;
                    }
                }
                targets[bestIdx]++;
                remainders[bestIdx] = -1.0;
                distributed++;
            }
        } else {
            List<Integer> order = new ArrayList<>();
            for (int i = 0; i < n; i++) order.add(i);
            order.sort((a, b) -> Integer.compare(chunks.get(b).length(), chunks.get(a).length()));
            for (int i = 0; i < totalQuestions; i++) {
                targets[order.get(i)] = 1;
            }
        }
        return targets;
    }

    private void appendUniqueQuestions(List<AiQuestionPreviewDTO> target,
                                       Set<String> seenContents,
                                       List<AiQuestionPreviewDTO> incoming,
                                       int maxTotal) {
        for (AiQuestionPreviewDTO q : incoming) {
            String normKey = q.getContent() == null ? "" : q.getContent().trim().toLowerCase(Locale.ROOT);
            if (!normKey.isEmpty() && seenContents.add(normKey)) {
                target.add(q);
                if (target.size() >= maxTotal) {
                    break;
                }
            }
        }
    }

    private String buildAvoidanceInstruction(List<AiQuestionPreviewDTO> existing) {
        if (existing.isEmpty()) {
            return null;
        }
        StringBuilder sb = new StringBuilder("KHÔNG tạo trùng ý với các câu hỏi đã có sau:\n");
        int limit = Math.min(existing.size(), 6);
        for (int i = 0; i < limit; i++) {
            sb.append("- ").append(truncate(existing.get(i).getContent(), 120)).append("\n");
        }
        return sb.toString();
    }

    private List<AiQuestionPreviewDTO> generateQuestionsFromSingleChunk(String chunkText,
                                                                        int numQuestions,
                                                                        DifficultyLevel difficultyLevel,
                                                                        QuestionType questionType,
                                                                        String extraInstruction) {
        String prompt = buildPrompt(chunkText, numQuestions, difficultyLevel, questionType);
        if (extraInstruction != null && !extraInstruction.isBlank()) {
            prompt = prompt + "\n" + extraInstruction;
        }
        String systemPrompt = "Bạn là chuyên gia khảo thí đại học. Chỉ trả về duy nhất một JSON Array hợp lệ đúng cấu trúc yêu cầu, không thêm giải thích ngoài JSON.";
        log.info("Yêu cầu AI tạo {} câu hỏi loại {} độ khó {} (độ dài ngữ cảnh: {} ký tự)",
                numQuestions, questionType, difficultyLevel, chunkText.length());

        BusinessRuleException lastParseException = null;
        for (int attempt = 0; attempt <= MAX_PARSE_RETRIES; attempt++) {
            String activePrompt = (attempt == 0)
                    ? prompt
                    : prompt + "\n\nLƯU Ý SỬA LỖI ĐỊNH DẠNG: Phản hồi trước bị lỗi cú pháp JSON hoặc thiếu phương án. Hãy trả về DUY NHẤT JSON Array hợp lệ bắt đầu bằng '[' và kết thúc bằng ']', không kèm markdown hay chữ thừa.";

            // Lỗi HTTP/Timeout/Thiếu key sẽ ném BusinessRuleException ngay tại invokeStructuredJsonPrompt (không retry)
            int maxOutputTokens = Math.min(4096, Math.max(1536, numQuestions * 450));
            String rawContentText = invokeStructuredJsonPrompt(
                    systemPrompt,
                    activePrompt,
                    attempt == 0 ? 0.2 : 0.1,
                    maxOutputTokens,
                    true
            );

            try {
                return parseQuestionsJsonText(rawContentText, questionType, difficultyLevel);
            } catch (BusinessRuleException parseEx) {
                lastParseException = parseEx;
                log.warn("Phản hồi JSON từ AI chưa hợp lệ ở lần thử {}/{}: {}",
                        attempt + 1, MAX_PARSE_RETRIES + 1, parseEx.getMessage());
            }
        }
        throw lastParseException != null
                ? lastParseException
                : new BusinessRuleException("Không thể phân tích JSON câu hỏi từ AI!");
    }

    @Override
    public AiWeakSpotPracticeResponseDTO generateWeakSpotPractice(ExamResultResponseDTO examResult) {
        if (examResult == null || examResult.getQuestions() == null || examResult.getQuestions().isEmpty()) {
            throw new BusinessRuleException("Bài thi chưa có dữ liệu câu hỏi để phân tích.");
        }

        List<QuestionResultDetailDTO> wrongQuestions = examResult.getQuestions().stream()
                .filter(q -> !q.isCorrect())
                .limit(MAX_CONTEXT_QUESTIONS)
                .toList();

        boolean challengeMode = wrongQuestions.isEmpty();
        List<QuestionResultDetailDTO> focusQuestions = challengeMode
                ? examResult.getQuestions().stream().limit(MAX_CHALLENGE_CONTEXT).toList()
                : wrongQuestions;

        int targetCount = challengeMode ? 3 : Math.min(5, Math.max(3, wrongQuestions.size()));
        String prompt = buildWeakSpotPrompt(examResult, focusQuestions, challengeMode, targetCount);

        log.info("Yêu cầu AI phân tích {} câu ({}) cho attemptId={}",
                focusQuestions.size(), challengeMode ? "chế độ nâng cao" : "ôn tập điểm yếu", examResult.getAttemptId());

        String rawContentText = invokeStructuredJsonPrompt(
                "Bạn là gia sư AI đại học. Chỉ trả về duy nhất một JSON Object hợp lệ đúng cấu trúc yêu cầu, không thêm markdown hay lời dẫn ngoài JSON.",
                prompt,
                0.3,
                4096,
                false
        );

        return parseWeakSpotResponse(rawContentText, challengeMode);
    }

    private String invokeStructuredJsonPrompt(String systemPrompt,
                                              String userPrompt,
                                              double temperature,
                                              int maxTokens,
                                              boolean isPdfContext) {
        String provider = aiConfigService.getEffectiveProvider();
        if (provider == null || provider.isBlank()) {
            provider = AiConfigService.PROVIDER_GEMINI;
        }
        boolean isOpenAi = !AiConfigService.PROVIDER_GEMINI.equalsIgnoreCase(provider);
        boolean keyOptional = AiConfigService.PROVIDER_OLLAMA.equalsIgnoreCase(provider);

        String effectiveApiKey = aiConfigService.getEffectiveApiKey();
        if (!keyOptional && effectiveApiKey == null) {
            throw new BusinessRuleException("Chưa cấu hình Google Gemini API Key trong hệ thống (biến môi trường GEMINI_API_KEY hoặc Cài đặt AI của Admin)!");
        }

        String effectiveModel = aiConfigService.getEffectiveModel();
        String effectiveBaseUrl = aiConfigService.getEffectiveBaseUrl();

        try {
            if (isOpenAi) {
                GeminiConfig.GeminiRawResponse rawResponse = GeminiConfig.executeOpenAiChatCompletion(
                        restClient,
                        effectiveBaseUrl,
                        effectiveModel,
                        effectiveApiKey,
                        systemPrompt,
                        userPrompt,
                        temperature,
                        maxTokens
                );
                if (!rawResponse.is2xxSuccessful()) {
                    String errMsg = GeminiConfig.extractGoogleErrorMessage(rawResponse.body(), objectMapper);
                    log.error("{} API HTTP Error {} (model={}): {}",
                            provider, rawResponse.statusCode(), effectiveModel,
                            GeminiConfig.redactApiKeyFromText(rawResponse.body(), effectiveApiKey));
                    throw new BusinessRuleException(
                            GeminiConfig.translateOpenAiHttpError(rawResponse.statusCode(), rawResponse.body(), errMsg, effectiveModel, provider)
                    );
                }
                String reply = GeminiConfig.extractOpenAiReplyText(rawResponse.body(), objectMapper);
                if (reply == null || reply.isBlank()) {
                    throw new BusinessRuleException("Nội dung phản hồi từ " + provider + " bị rỗng!");
                }
                return reply;
            }

            Map<String, Object> textPart = Map.of("text", userPrompt);
            Map<String, Object> contentObj = Map.of("role", "user", "parts", List.of(textPart));
            Map<String, Object> genConfig = Map.of(
                    "responseMimeType", "application/json",
                    "temperature", temperature,
                    "maxOutputTokens", maxTokens
            );
            Map<String, Object> requestPayload = Map.of(
                    "contents", List.of(contentObj),
                    "generationConfig", genConfig
            );

            GeminiConfig.GeminiCallResult callResult = GeminiConfig.executeGenerateContentWithFallback(
                    restClient, effectiveBaseUrl, effectiveModel, effectiveApiKey, requestPayload);
            GeminiConfig.GeminiRawResponse rawResponse = callResult.response();

            if (!rawResponse.is2xxSuccessful()) {
                int statusCode = rawResponse.statusCode();
                String body = rawResponse.body();
                String googleMsg = GeminiConfig.extractGoogleErrorMessage(body, objectMapper);
                log.error("Gemini API HTTP Error {} (model={}): {}",
                        statusCode, callResult.usedModel(), GeminiConfig.redactApiKeyFromText(body, effectiveApiKey));
                throw new BusinessRuleException(
                        GeminiConfig.translateGeminiHttpError(statusCode, body, googleMsg, callResult.usedModel(), isPdfContext)
                );
            }
            return extractGeminiText(rawResponse.body());
        } catch (BusinessRuleException ex) {
            throw ex;
        } catch (ResourceAccessException ex) {
            log.error("AI API Network/Timeout (provider={}, model={}): {}",
                    provider, effectiveModel, GeminiConfig.redactApiKeyFromText(ex.getMessage(), effectiveApiKey));
            String msg = isPdfContext
                    ? "Quá thời gian kết nối tới máy chủ Google Gemini (Timeout). Vui lòng thử lại với khoảng trang ngắn hơn."
                    : "Quá thời gian kết nối tới máy chủ AI (Timeout). Vui lòng thử lại sau giây lát.";
            throw new BusinessRuleException(msg);
        } catch (Exception ex) {
            String safeErr = GeminiConfig.redactApiKeyFromText(ex.getMessage(), effectiveApiKey);
            log.error("Lỗi bất ngờ khi gọi AI API (provider={}, model={}): {}", provider, effectiveModel, safeErr, ex);
            throw new BusinessRuleException("Lỗi kết nối khi gọi AI API: " + safeErr);
        }
    }

    private String buildWeakSpotPrompt(ExamResultResponseDTO examResult,
                                       List<QuestionResultDetailDTO> focusQuestions,
                                       boolean challengeMode,
                                       int targetCount) {
        StringBuilder details = new StringBuilder();
        for (int i = 0; i < focusQuestions.size(); i++) {
            QuestionResultDetailDTO q = focusQuestions.get(i);
            String chosenText = q.getOptions() == null ? "" : q.getOptions().stream()
                    .filter(OptionResultDetailDTO::isSelectedByStudent)
                    .map(o -> o.getOptionLabel() + ". " + truncate(o.getOptionContent(), 120))
                    .collect(Collectors.joining("; "));
            String correctText = q.getOptions() == null ? "" : q.getOptions().stream()
                    .filter(OptionResultDetailDTO::isCorrectOption)
                    .map(o -> o.getOptionLabel() + ". " + truncate(o.getOptionContent(), 120))
                    .collect(Collectors.joining("; "));

            details.append(i + 1).append(". Câu: ").append(truncate(q.getContent(), 260)).append("\n");
            if (!challengeMode) {
                details.append("   - Sinh viên chọn: ").append(chosenText.isEmpty() ? "(Bỏ trống)" : chosenText).append("\n");
            }
            details.append("   - Đáp án đúng: ").append(correctText).append("\n");
            if (q.getExplanation() != null && !q.getExplanation().isBlank()) {
                details.append("   - Ghi chú: ").append(truncate(q.getExplanation(), 180)).append("\n");
            }
        }

        String modeGoal = challengeMode
                ? "Sinh viên đã làm ĐÚNG 100% bài thi này. Hãy khen ngợi ngắn gọn và tạo " + targetCount
                  + " câu hỏi NÂNG CAO (mức độ HARD, tình huống vận dụng sâu) xoay quanh các chủ đề của đề thi để sinh viên thử sức."
                : "Dựa trực tiếp vào các câu sinh viên vừa làm SAI dưới đây, hãy chỉ ra 2-3 lỗ hổng kiến thức trọng tâm trong trường 'diagnosis' và tạo "
                  + targetCount + " câu hỏi trắc nghiệm MỚI hoàn toàn (không chép y nguyên câu cũ) giúp sinh viên luyện lại đúng những điểm yếu đó.";

        return String.format("""
                Bạn là gia sư AI của hệ thống khảo thí đại học EduQuiz AI.
                Môn học: %s (%s) | Đề thi: %s | Điểm bài làm: %.2f/10 (%d/%d câu đúng).

                NHIỆM VỤ:
                %s

                YÊU CẦU ĐỊNH DẠNG JSON OBJECT DUY NHẤT (không markdown, không văn bản ngoài JSON):
                {
                  "diagnosis": "2-3 câu ngắn gọn bằng tiếng Việt chỉ rõ mảng kiến thức cần củng cố (hoặc điểm mạnh cần phát huy nếu đúng hết).",
                  "weakTopics": ["Chủ đề 1", "Chủ đề 2"],
                  "questions": [
                    {
                      "content": "Nội dung câu hỏi luyện tập mới",
                      "questionType": "SINGLE_CHOICE",
                      "difficultyLevel": "%s",
                      "explanation": "Giải thích ngắn gọn vì sao đáp án đúng",
                      "options": [
                        {"optionLabel": "A", "optionContent": "Phương án A", "isCorrect": true},
                        {"optionLabel": "B", "optionContent": "Phương án B", "isCorrect": false},
                        {"optionLabel": "C", "optionContent": "Phương án C", "isCorrect": false},
                        {"optionLabel": "D", "optionContent": "Phương án D", "isCorrect": false}
                      ]
                    }
                  ]
                }

                RÀNG BUỘC CÂU HỎI:
                - Mỗi câu hỏi SINGLE_CHOICE có đúng 4 phương án A-D và DUY NHẤT 1 phương án isCorrect = true.
                - Nếu dùng MULTIPLE_CHOICE phải có 4 phương án A-D và từ 2 phương án isCorrect = true trở lên.
                - Nếu dùng TRUE_FALSE phải có đúng 2 phương án A ('Đúng') và B ('Sai') với 1 phương án isCorrect = true.
                - Mọi trường text viết bằng tiếng Việt rõ ràng, sư phạm.

                DỮ LIỆU CÂU HỎI ĐỂ PHÂN TÍCH:
                ---
                %s
                ---
                """,
                examResult.getSubjectName(),
                examResult.getSubjectCode(),
                examResult.getExamTitle(),
                examResult.getTotalScore() != null ? examResult.getTotalScore() : 0.0,
                examResult.getCorrectCount() != null ? examResult.getCorrectCount() : 0,
                examResult.getTotalQuestions() != null ? examResult.getTotalQuestions() : focusQuestions.size(),
                modeGoal,
                challengeMode ? DifficultyLevel.HARD.name() : DifficultyLevel.MEDIUM.name(),
                details.toString()
        );
    }

    private AiWeakSpotPracticeResponseDTO parseWeakSpotResponse(String rawText, boolean challengeMode) {
        try {
            String jsonText = cleanJsonContainer(rawText, '{', '}');
            JsonNode root = objectMapper.readTree(jsonText);

            String diagnosis = root.path("diagnosis").asText("").trim();
            List<String> weakTopics = new ArrayList<>();
            JsonNode topicsNode = root.path("weakTopics");
            if (topicsNode.isArray()) {
                for (JsonNode t : topicsNode) {
                    String topic = t.asText("").trim();
                    if (!topic.isEmpty()) {
                        weakTopics.add(topic);
                    }
                }
            }

            JsonNode questionsNode = root.path("questions");
            if (!questionsNode.isArray() || questionsNode.isEmpty()) {
                throw new BusinessRuleException("AI không tạo được bộ câu hỏi luyện tập từ dữ liệu bài thi.");
            }

            List<AiQuestionPreviewDTO> parsedQuestions = objectMapper.convertValue(
                    questionsNode,
                    new TypeReference<List<AiQuestionPreviewDTO>>() {}
            );
            DifficultyLevel defaultDiff = challengeMode ? DifficultyLevel.HARD : DifficultyLevel.MEDIUM;
            List<AiQuestionPreviewDTO> validQuestions = normalizeAndFilterPracticeQuestions(parsedQuestions, defaultDiff);

            if (validQuestions.isEmpty()) {
                throw new BusinessRuleException("Bộ câu hỏi luyện tập do AI trả về chưa đạt cấu trúc hợp lệ. Vui lòng thử tạo lại.");
            }

            return AiWeakSpotPracticeResponseDTO.builder()
                    .success(true)
                    .challengeMode(challengeMode)
                    .diagnosis(diagnosis.isEmpty()
                            ? (challengeMode
                                ? "Bạn đã nắm vững toàn bộ kiến thức bài thi này. Hãy thử sức với các câu hỏi vận dụng nâng cao dưới đây!"
                                : "Dựa trên các câu trả lời chưa chính xác, AI đã tổng hợp các câu hỏi luyện tập để bạn củng cố lại kiến thức.")
                            : diagnosis)
                    .weakTopics(weakTopics)
                    .questions(validQuestions)
                    .message("Đã tạo thành công " + validQuestions.size() + " câu hỏi luyện tập.")
                    .build();
        } catch (BusinessRuleException ex) {
            throw ex;
        } catch (Exception ex) {
            log.error("Lỗi phân tích JSON luyện tập điểm yếu từ AI: {}", ex.getMessage(), ex);
            throw new BusinessRuleException("Không thể phân tích bài luyện tập từ AI. Vui lòng thử lại.");
        }
    }

    private List<AiQuestionPreviewDTO> normalizeAndFilterPracticeQuestions(List<AiQuestionPreviewDTO> rawList,
                                                                           DifficultyLevel defaultDiff) {
        if (rawList == null) {
            return List.of();
        }
        normalizeParsedQuestions(rawList, QuestionType.SINGLE_CHOICE, defaultDiff);
        List<AiQuestionPreviewDTO> valid = new ArrayList<>();
        for (AiQuestionPreviewDTO q : rawList) {
            if (q.getContent() == null || q.getContent().isBlank() || q.getOptions() == null || q.getOptions().size() < 2) {
                continue;
            }
            boolean hasEmptyOpt = q.getOptions().stream()
                    .anyMatch(o -> o.getOptionContent() == null || o.getOptionContent().isBlank());
            long correctCount = q.getOptions().stream().filter(AiOptionPreviewDTO::isCorrect).count();
            if (hasEmptyOpt || correctCount < 1) {
                continue;
            }
            if (q.getQuestionType() == QuestionType.MULTIPLE_CHOICE && correctCount == 1) {
                q.setQuestionType(QuestionType.SINGLE_CHOICE);
            } else if ((q.getQuestionType() == QuestionType.SINGLE_CHOICE || q.getQuestionType() == QuestionType.TRUE_FALSE)
                    && correctCount > 1) {
                q.setQuestionType(QuestionType.MULTIPLE_CHOICE);
            }
            valid.add(q);
        }
        return valid;
    }

    private String truncate(String text, int maxLen) {
        if (text == null) {
            return "";
        }
        String clean = text.replaceAll("\\s+", " ").trim();
        return clean.length() <= maxLen ? clean : clean.substring(0, maxLen) + "...";
    }

    private String buildPrompt(String extractedText, int numQuestions, DifficultyLevel difficultyLevel, QuestionType questionType) {
        String typeInstruction = switch (questionType) {
            case SINGLE_CHOICE -> """
                    - Mỗi câu hỏi BẮT BUỘC có 4 phương án trả lời với nhãn A, B, C, D.
                    - DUY NHẤT 1 phương án có isCorrect = true, 3 phương án còn lại có isCorrect = false.
                    """;
            case MULTIPLE_CHOICE -> """
                    - Mỗi câu hỏi BẮT BUỘC có 4 phương án trả lời với nhãn A, B, C, D.
                    - BẮT BUỘC có từ 2 phương án trở lên có isCorrect = true (nhiều đáp án đúng).
                    """;
            case TRUE_FALSE -> """
                    - Mỗi câu hỏi BẮT BUỘC có chính xác 2 phương án:
                      + Phương án A có optionContent là 'Đúng'
                      + Phương án B có optionContent là 'Sai'
                    - DUY NHẤT 1 phương án có isCorrect = true, phương án còn lại isCorrect = false.
                    """;
        };

        return String.format("""
                Bạn là một chuyên gia khảo thí và biên soạn đề thi trắc nghiệm đại học.
                Nhiệm vụ: Dựa hoàn toàn và duy nhất vào nội dung tài liệu trích xuất bên dưới, hãy tạo chính xác %d câu hỏi trắc nghiệm chất lượng cao.

                QUY TẮC BẮT BUỘC:
                1. Bám sát 100%% nội dung trong văn bản được cung cấp. Tuyệt đối không tự bịa đặt hay suy diễn thông tin ngoài tài liệu.
                2. Độ khó yêu cầu: %s
                   - EASY: Câu hỏi nhận biết, hỏi trực diện khái niệm, định nghĩa có trong bài.
                   - MEDIUM: Câu hỏi thông hiểu, đòi hỏi giải thích, phân biệt, so sánh thông tin.
                   - HARD: Câu hỏi vận dụng, tổng hợp, tình huống hoặc phân tích từ tài liệu.
                3. Loại câu hỏi: %s
                %s
                4. Mỗi câu hỏi phải có trường 'explanation' giải thích ngắn gọn, súc tích cơ sở của đáp án đúng dựa vào tài liệu.
                5. Kết quả trả về BẮT BUỘC là một JSON Array thuần túy (không thêm lời dẫn, không markdown), đúng cấu trúc sau:
                [
                  {
                    "content": "Nội dung câu hỏi rõ ràng, sư phạm",
                    "questionType": "%s",
                    "difficultyLevel": "%s",
                    "explanation": "Giải thích ngắn gọn căn cứ từ bài học",
                    "options": [
                      {"optionLabel": "A", "optionContent": "Nội dung đáp án A", "isCorrect": true},
                      {"optionLabel": "B", "optionContent": "Nội dung đáp án B", "isCorrect": false}
                    ]
                  }
                ]

                NỘI DUNG TÀI LIỆU TRÍCH XUẤT:
                ---
                %s
                ---
                """,
                numQuestions,
                difficultyLevel.name(),
                questionType.name(),
                typeInstruction,
                questionType.name(),
                difficultyLevel.name(),
                extractedText
        );
    }

    private String extractGeminiText(String responseBody) {
        try {
            JsonNode rootNode = objectMapper.readTree(responseBody);
            JsonNode candidatesNode = rootNode.path("candidates");
            if (candidatesNode.isMissingNode() || !candidatesNode.isArray() || candidatesNode.isEmpty()) {
                throw new BusinessRuleException("Gemini API không trả về bất kỳ kết quả ứng viên (candidates) nào!");
            }
            JsonNode textNode = candidatesNode.get(0).path("content").path("parts").get(0).path("text");
            if (textNode.isMissingNode() || textNode.asText().trim().isEmpty()) {
                throw new BusinessRuleException("Nội dung phản hồi từ Gemini API bị rỗng!");
            }
            return textNode.asText();
        } catch (BusinessRuleException ex) {
            throw ex;
        } catch (Exception ex) {
            log.error("Lỗi phân tích JSON từ phản hồi Gemini: {}", ex.getMessage(), ex);
            throw new BusinessRuleException("Lỗi phân tích cấu trúc JSON từ Gemini API: " + ex.getMessage());
        }
    }

    private List<AiQuestionPreviewDTO> parseQuestionsJsonText(String rawText, QuestionType expectedType, DifficultyLevel expectedDiff) {
        try {
            String trimmed = cleanJsonContainer(rawText, '[', ']');
            List<AiQuestionPreviewDTO> questions;
            if (trimmed.startsWith("{")) {
                JsonNode objNode = objectMapper.readTree(trimmed);
                if (objNode.has("questions") && objNode.path("questions").isArray()) {
                    questions = objectMapper.convertValue(
                            objNode.path("questions"),
                            new TypeReference<List<AiQuestionPreviewDTO>>() {}
                    );
                } else if (objNode.has("content") && objNode.has("options")) {
                    AiQuestionPreviewDTO single = objectMapper.convertValue(objNode, AiQuestionPreviewDTO.class);
                    questions = single != null ? List.of(single) : List.of();
                } else {
                    questions = List.of();
                }
            } else {
                String jsonText = repairJsonArray(trimmed);
                questions = objectMapper.readValue(
                        jsonText,
                        new TypeReference<List<AiQuestionPreviewDTO>>() {}
                );
            }

            if (questions == null || questions.isEmpty()) {
                throw new BusinessRuleException("Không thể phân tích dữ liệu câu hỏi từ Gemini API!");
            }

            normalizeParsedQuestions(questions, expectedType, expectedDiff);
            List<AiQuestionPreviewDTO> validated = filterValidQuestions(questions);
            if (validated.isEmpty()) {
                throw new BusinessRuleException("AI trả về câu hỏi không đạt cấu trúc tối thiểu (thiếu nội dung hoặc đáp án đúng).");
            }
            log.info("Phân tích thành công {}/{} câu hỏi hợp lệ từ AI API", validated.size(), questions.size());
            return validated;

        } catch (BusinessRuleException ex) {
            throw ex;
        } catch (Exception ex) {
            log.error("Lỗi phân tích cấu trúc JSON câu hỏi từ AI: {}", ex.getMessage(), ex);
            throw new BusinessRuleException("Lỗi phân tích cấu trúc JSON từ Gemini API: " + ex.getMessage());
        }
    }

    private List<AiQuestionPreviewDTO> filterValidQuestions(List<AiQuestionPreviewDTO> questions) {
        List<AiQuestionPreviewDTO> valid = new ArrayList<>();
        for (AiQuestionPreviewDTO q : questions) {
            if (q.getContent() == null || q.getContent().isBlank() || q.getOptions() == null || q.getOptions().size() < 2) {
                continue;
            }
            boolean hasBlankOption = q.getOptions().stream()
                    .anyMatch(o -> o.getOptionContent() == null || o.getOptionContent().isBlank());
            long correctCount = q.getOptions().stream().filter(AiOptionPreviewDTO::isCorrect).count();
            if (hasBlankOption || correctCount < 1) {
                continue;
            }
            if (q.getQuestionType() == QuestionType.MULTIPLE_CHOICE && correctCount == 1) {
                q.setQuestionType(QuestionType.SINGLE_CHOICE);
            } else if (q.getQuestionType() == QuestionType.SINGLE_CHOICE && correctCount > 1) {
                q.setQuestionType(QuestionType.MULTIPLE_CHOICE);
            }
            valid.add(q);
        }
        return valid;
    }

    private List<String> splitTextIntoBudgetChunks(String text, int maxCharsPerChunk) {
        if (text.length() <= maxCharsPerChunk) {
            return List.of(text);
        }
        List<String> chunks = new ArrayList<>();
        String[] paragraphs = text.split("\\R{2,}");
        StringBuilder current = new StringBuilder();
        for (String para : paragraphs) {
            String trimmed = para.trim();
            if (trimmed.isEmpty()) {
                continue;
            }
            if (trimmed.length() > maxCharsPerChunk) {
                if (!current.isEmpty()) {
                    chunks.add(current.toString().trim());
                    current.setLength(0);
                }
                for (int i = 0; i < trimmed.length(); i += maxCharsPerChunk) {
                    chunks.add(trimmed.substring(i, Math.min(trimmed.length(), i + maxCharsPerChunk)).trim());
                }
                continue;
            }
            if (current.length() + trimmed.length() + 2 > maxCharsPerChunk && !current.isEmpty()) {
                chunks.add(current.toString().trim());
                current.setLength(0);
            }
            if (!current.isEmpty()) {
                current.append("\n\n");
            }
            current.append(trimmed);
        }
        if (!current.isEmpty()) {
            chunks.add(current.toString().trim());
        }
        return chunks.isEmpty() ? List.of(text) : chunks;
    }

    private String repairJsonArray(String json) {
        if (json == null) {
            return "[]";
        }
        String cleaned = json.replaceAll(",\\s*([}\\]])", "$1").trim();
        if (cleaned.startsWith("[") && !cleaned.endsWith("]")) {
            int lastCompleteObjectEnd = findLastTopLevelArrayObjectEnd(cleaned);
            if (lastCompleteObjectEnd > 0) {
                cleaned = cleaned.substring(0, lastCompleteObjectEnd + 1)
                        .replaceAll(",\\s*$", "") + "]";
            }
        }
        return cleaned;
    }

    private int findLastTopLevelArrayObjectEnd(String text) {
        boolean inString = false;
        boolean escaped = false;
        int objDepth = 0;
        int lastEnd = -1;
        for (int i = 0; i < text.length(); i++) {
            char c = text.charAt(i);
            if (escaped) {
                escaped = false;
                continue;
            }
            if (c == '\\' && inString) {
                escaped = true;
                continue;
            }
            if (c == '"') {
                inString = !inString;
                continue;
            }
            if (inString) {
                continue;
            }
            if (c == '{') {
                objDepth++;
            } else if (c == '}') {
                objDepth--;
                if (objDepth == 0) {
                    lastEnd = i;
                }
            }
        }
        return lastEnd;
    }

    private void normalizeParsedQuestions(List<AiQuestionPreviewDTO> questions,
                                          QuestionType expectedType,
                                          DifficultyLevel expectedDiff) {
        OptionLabel[] labels = OptionLabel.values();
        for (AiQuestionPreviewDTO q : questions) {
            q.setSelected(true);
            if (q.getQuestionType() == null) {
                q.setQuestionType(expectedType);
            }
            if (q.getDifficultyLevel() == null) {
                q.setDifficultyLevel(expectedDiff);
            }
            if (q.getOptions() != null) {
                for (int i = 0; i < q.getOptions().size(); i++) {
                    AiOptionPreviewDTO opt = q.getOptions().get(i);
                    if (opt.getOptionLabel() == null && i < labels.length) {
                        opt.setOptionLabel(labels[i]);
                    }
                }
            }
        }
    }

    private String cleanJsonContainer(String raw, char openChar, char closeChar) {
        String trimmed = raw.trim();
        if (trimmed.startsWith("```json")) {
            trimmed = trimmed.substring(7);
        } else if (trimmed.startsWith("```")) {
            trimmed = trimmed.substring(3);
        }
        if (trimmed.endsWith("```")) {
            trimmed = trimmed.substring(0, trimmed.length() - 3);
        }
        trimmed = trimmed.trim();
        if (!trimmed.startsWith(String.valueOf(openChar))) {
            int first = trimmed.indexOf(openChar);
            int last = trimmed.lastIndexOf(closeChar);
            if (first >= 0 && last > first) {
                trimmed = trimmed.substring(first, last + 1);
            } else if (first >= 0) {
                trimmed = trimmed.substring(first);
            }
        }
        return trimmed;
    }
}
