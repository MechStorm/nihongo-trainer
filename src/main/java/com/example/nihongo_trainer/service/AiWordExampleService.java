package com.example.nihongo_trainer.service;

import com.example.nihongo_trainer.entity.Word;
import com.example.nihongo_trainer.repository.WordRepository;
import com.example.nihongo_trainer.utility.LlmJsonUtil;
import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;

@Service
public class AiWordExampleService {
    private static final Logger log = LoggerFactory.getLogger(AiWordExampleService.class);

    private static final String SYSTEM_PROMPT = """
            You are a Japanese language teacher. Generate ONE fresh, natural example sentence for the given Japanese word,
            together with its English translation. The two fields are in DIFFERENT languages.

            Field "example":
            - Japanese only (kanji + kana). NO romaji, NO English.
            - Use the target word naturally in context. Do NOT just repeat the word alone.
            - Match the JLPT level: N5 → simple; N3 → intermediate; N1 → advanced.
            - Keep it short, ideally ≤ 20 characters.
            - MUST differ from any previous example shown below.

            Field "exampleTranslation":
            - English only, Latin letters only. ABSOLUTELY NO Japanese characters (no kanji, no hiragana, no katakana).
            - Must be a natural English rendering of "example", not literal word-for-word.
            - MUST NOT be identical to or a transliteration of "example".

            Respond with STRICT JSON only — no markdown fences, no commentary, no surrounding text. Use exactly these keys:
            {
              "example": "<Japanese sentence using the target word>",
              "exampleTranslation": "<natural English translation of that sentence, English letters only>"
            }
            """;

    private final WordRepository wordRepository;
    private final LlmClient llmClient;
    private final ObjectMapper objectMapper;
    private final CurrentUserService currentUserService;

    public AiWordExampleService(WordRepository wordRepository,
                                LlmClient llmClient,
                                ObjectMapper objectMapper,
                                CurrentUserService currentUserService) {
        this.wordRepository = wordRepository;
        this.llmClient = llmClient;
        this.objectMapper = objectMapper;
        this.currentUserService = currentUserService;
    }

    public ExampleResult regenerateExample(Long wordId) {
        Word word = wordRepository.findByOwnerAndId(currentUserService.current(), wordId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Word not found"));

        String userMessage = buildUserMessage(word);
        LlmClient.ChatResponse resp = llmClient.chat(SYSTEM_PROMPT, List.of(), userMessage);
        String json = LlmJsonUtil.stripMarkdownFence(resp.text());

        GeneratedExampleDto dto;
        try {
            dto = objectMapper.readValue(json, GeneratedExampleDto.class);
        } catch (Exception e) {
            log.warn("AI example regeneration: malformed JSON for wordId={}: {}", wordId, e.getMessage());
            throw new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE, "LLM returned malformed JSON");
        }

        String example = dto.example() == null ? "" : dto.example().trim();
        String translation = dto.exampleTranslation() == null ? "" : dto.exampleTranslation().trim();
        if (example.isEmpty() || translation.isEmpty()) {
            throw new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE, "LLM returned incomplete example");
        }
        if (containsCjk(translation)) {
            log.warn("AI example regeneration: translation contains CJK for wordId={}, raw='{}'", wordId, translation);
            throw new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE,
                    "LLM returned non-English translation");
        }
        if (example.equals(translation)) {
            log.warn("AI example regeneration: example == translation for wordId={}", wordId);
            throw new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE,
                    "LLM returned identical example and translation");
        }

        word.setExample(example);
        word.setExampleTranslation(translation);
        wordRepository.save(word);
        log.info("AI example regenerated wordId={} japanese={}", wordId, word.getJapanese());
        return new ExampleResult(example, translation);
    }

    private static String buildUserMessage(Word word) {
        String jlpt = jlptLabel(word.getDifficultyLevel());
        StringBuilder sb = new StringBuilder();
        sb.append("Target word: ").append(word.getJapanese());
        if (word.getRomaji() != null && !word.getRomaji().isBlank()) {
            sb.append(" (").append(word.getRomaji()).append(")");
        }
        sb.append("\nMeaning: ").append(word.getTranslation() == null ? "" : word.getTranslation());
        sb.append("\nJLPT level: ").append(jlpt);
        if (word.getExample() != null && !word.getExample().isBlank()) {
            sb.append("\nPrevious example (do NOT repeat this verbatim): ").append(word.getExample());
        }
        sb.append("\nGenerate a fresh example now.");
        return sb.toString();
    }

    private static boolean containsCjk(String text) {
        if (text == null) return false;
        for (int i = 0; i < text.length(); ) {
            int cp = text.codePointAt(i);
            Character.UnicodeBlock block = Character.UnicodeBlock.of(cp);
            if (block == Character.UnicodeBlock.CJK_UNIFIED_IDEOGRAPHS
                    || block == Character.UnicodeBlock.CJK_UNIFIED_IDEOGRAPHS_EXTENSION_A
                    || block == Character.UnicodeBlock.HIRAGANA
                    || block == Character.UnicodeBlock.KATAKANA
                    || block == Character.UnicodeBlock.KATAKANA_PHONETIC_EXTENSIONS) {
                return true;
            }
            i += Character.charCount(cp);
        }
        return false;
    }

    private static String jlptLabel(Integer difficulty) {
        if (difficulty == null) return "N5";
        return switch (difficulty) {
            case 1 -> "N5";
            case 2 -> "N4";
            case 3 -> "N3";
            case 4 -> "N2";
            case 5 -> "N1";
            default -> "N5";
        };
    }

    public record ExampleResult(String example, String exampleTranslation) {}

    @JsonIgnoreProperties(ignoreUnknown = true)
    private record GeneratedExampleDto(String example, String exampleTranslation) {}
}
