package com.example.nihongo_trainer.service.llm;

import com.example.nihongo_trainer.service.LlmClient;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;
import org.springframework.web.server.ResponseStatusException;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

import static org.springframework.http.HttpStatus.SERVICE_UNAVAILABLE;

@Component
@ConditionalOnProperty(name = "llm.provider", havingValue = "gemini", matchIfMissing = true)
public class GeminiLlmClient implements LlmClient {

    private static final Logger log = LoggerFactory.getLogger(GeminiLlmClient.class);

    private static final String BASE_URL =
            "https://generativelanguage.googleapis.com/v1beta/models/";

    @Value("${llm.api-key:}")
    private String apiKey;

    @Value("${llm.model:gemini-2.5-flash}")
    private String model;

    @Value("${llm.max-tokens:512}")
    private int maxTokens;

    private final RestClient restClient = RestClient.create();

    @Override
    public ChatResponse chat(String systemPrompt, List<Message> history, String userMessage) {
        if (apiKey == null || apiKey.isBlank()) {
            throw new IllegalStateException(
                    "Set LLM_API_KEY in .env — get a free Gemini key at https://aistudio.google.com/app/apikey");
        }

        List<Map<String, Object>> contents = new ArrayList<>();
        for (Message msg : history) {
            String geminiRole = "assistant".equals(msg.role()) ? "model" : "user";
            contents.add(Map.of("role", geminiRole,
                    "parts", List.of(Map.of("text", msg.content()))));
        }
        if (!userMessage.isBlank()) {
            contents.add(Map.of("role", "user",
                    "parts", List.of(Map.of("text", userMessage))));
        }

        Map<String, Object> body = Map.of(
                "systemInstruction", Map.of("parts", List.of(Map.of("text", systemPrompt))),
                "contents", contents,
                "generationConfig", Map.of("maxOutputTokens", maxTokens)
        );

        String url = BASE_URL + model + ":generateContent";

        @SuppressWarnings("unchecked")
        Map<String, Object> response = restClient.post()
                .uri(url)
                .header("x-goog-api-key", apiKey)
                .contentType(org.springframework.http.MediaType.APPLICATION_JSON)
                .body(body)
                .retrieve()
                .onStatus(status -> status.value() == 429,
                        (req, res) -> { throw new ResponseStatusException(SERVICE_UNAVAILABLE,
                                "LLM rate limited, try again in a minute"); })
                .onStatus(status -> status.value() == 503,
                        (req, res) -> { throw new ResponseStatusException(SERVICE_UNAVAILABLE,
                                "Gemini is temporarily overloaded, please try again in a moment"); })
                .body(Map.class);

        if (response == null) {
            throw new ResponseStatusException(SERVICE_UNAVAILABLE, "Empty response from Gemini");
        }

        String text = extractText(response);
        int[] usage = extractUsage(response);

        log.info("gemini usage input={} output={} cached={}", usage[0], usage[1], usage[2]);

        return new ChatResponse(text, usage[0], usage[1], usage[2]);
    }

    @SuppressWarnings("unchecked")
    private String extractText(Map<String, Object> response) {
        try {
            List<Map<String, Object>> candidates =
                    (List<Map<String, Object>>) response.get("candidates");
            Map<String, Object> content = (Map<String, Object>) candidates.get(0).get("content");
            List<Map<String, Object>> parts = (List<Map<String, Object>>) content.get("parts");
            return (String) parts.get(0).get("text");
        } catch (Exception e) {
            log.warn("Failed to extract text from Gemini response: {}", e.getMessage());
            throw new ResponseStatusException(SERVICE_UNAVAILABLE, "Unexpected Gemini response format");
        }
    }

    @SuppressWarnings("unchecked")
    private int[] extractUsage(Map<String, Object> response) {
        try {
            Map<String, Object> meta = (Map<String, Object>) response.get("usageMetadata");
            if (meta == null) return new int[]{0, 0, 0};
            int input = toInt(meta.get("promptTokenCount"));
            int output = toInt(meta.get("candidatesTokenCount"));
            int cached = toInt(meta.get("cachedContentTokenCount"));
            return new int[]{input, output, cached};
        } catch (Exception e) {
            return new int[]{0, 0, 0};
        }
    }

    private int toInt(Object val) {
        if (val instanceof Number n) return n.intValue();
        return 0;
    }
}
