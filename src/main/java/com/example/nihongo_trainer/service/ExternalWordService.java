package com.example.nihongo_trainer.service;

import com.example.nihongo_trainer.entity.AppUser;
import com.example.nihongo_trainer.entity.Category;
import com.example.nihongo_trainer.entity.ExternalWord;
import com.example.nihongo_trainer.entity.Word;
import com.example.nihongo_trainer.repository.CategoryRepository;
import com.example.nihongo_trainer.repository.ExternalWordRepository;
import com.example.nihongo_trainer.repository.WordRepository;
import com.example.nihongo_trainer.utility.LlmJsonUtil;
import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.databind.ObjectMapper;
import jakarta.transaction.Transactional;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;

import java.time.LocalDate;
import java.time.ZoneId;
import java.util.List;
import java.util.Optional;

@Service
public class ExternalWordService {
    private static final Logger log = LoggerFactory.getLogger(ExternalWordService.class);
    private static final ZoneId ZONE = ZoneId.of("Europe/Moscow");
    private static final String[] JLPT_LEVELS = {"N5", "N4", "N3", "N2", "N1"};

    private static final String WOTD_SYSTEM_PROMPT = """
            You are a Japanese vocabulary curator. Generate ONE Japanese vocabulary word appropriate for JLPT {level} learners.
            Respond with STRICT JSON only, no markdown fences, no commentary. Use exactly these keys:
            {
              "japanese": "<kanji or kana, 1–4 characters>",
              "romaji":   "<hepburn romanisation>",
              "translation": "<1–3 English words>",
              "example":  "<short Japanese sentence using the word, ≤20 characters>",
              "category": "<single English noun, lowercase, e.g. food, nature, work, family, travel, body, time>"
            }
            Avoid overused words like sakura, neko, inu, arigatou. Choose something less common but level-appropriate.
            """;

    private final ExternalWordRepository externalWordRepository;
    private final WordRepository wordRepository;
    private final CategoryRepository categoryRepository;
    private final LlmClient llmClient;
    private final ObjectMapper objectMapper;
    private final CurrentUserService currentUserService;

    public ExternalWordService(ExternalWordRepository externalWordRepository,
                               WordRepository wordRepository,
                               CategoryRepository categoryRepository,
                               LlmClient llmClient,
                               ObjectMapper objectMapper,
                               CurrentUserService currentUserService) {
        this.externalWordRepository = externalWordRepository;
        this.wordRepository = wordRepository;
        this.categoryRepository = categoryRepository;
        this.llmClient = llmClient;
        this.objectMapper = objectMapper;
        this.currentUserService = currentUserService;
    }

    @Transactional
    public Optional<ExternalWord> getWordOfDay() {
        LocalDate today = LocalDate.now(ZONE);

        // 1) Cache-hit: any row with generated_date = today
        Optional<ExternalWord> cached = externalWordRepository.findFirstByGeneratedDate(today);
        if (cached.isPresent()) {
            log.info("WOTD cache-hit for {}", today);
            return cached;
        }

        // 2) Try AI generation
        try {
            String level = pickLevelForDay(today);
            GeneratedWordDto dto = generateViaLlm(level);
            ExternalWord saved = persistAiWord(dto, level, today);
            log.info("WOTD generated via AI for {} level={} japanese={}", today, level, saved.getJapanese());
            return Optional.of(saved);
        } catch (Exception ex) {
            log.warn("WOTD AI generation failed, falling back to seed: {}", ex.getMessage());
        }

        // 3) Fallback: seed rotation (source='seed' only, so AI rows don't skew the offset)
        long seedCount = externalWordRepository.countBySource("seed");
        if (seedCount == 0) return Optional.empty();
        long dayIndex = today.toEpochDay();
        int offset = (int) (((dayIndex % seedCount) + seedCount) % seedCount);
        return externalWordRepository.findAllBySource("seed", PageRequest.of(offset, 1)).stream().findFirst();
    }

    public boolean alreadyInDictionary(ExternalWord ext) {
        return wordRepository.findFirstByOwnerAndJapanese(currentUserService.current(), ext.getJapanese()).isPresent();
    }

    @Transactional
    public Word addToUserDictionary(Long externalWordId) {
        AppUser owner = currentUserService.current();
        ExternalWord ext = externalWordRepository.findById(externalWordId)
                .orElseThrow(() -> new RuntimeException("External word not found"));

        Optional<Word> existing = wordRepository.findFirstByOwnerAndJapanese(owner, ext.getJapanese());
        if (existing.isPresent()) {
            // Word already in dictionary — sync JLPT level and fill blank romaji from ext (AI data is more precise)
            Word w = existing.get();
            boolean changed = false;
            if (ext.getDifficultyLevel() != null && !ext.getDifficultyLevel().equals(w.getDifficultyLevel())) {
                w.setDifficultyLevel(ext.getDifficultyLevel());
                changed = true;
            }
            if ((w.getRomaji() == null || w.getRomaji().isBlank()) && ext.getRomaji() != null && !ext.getRomaji().isBlank()) {
                w.setRomaji(ext.getRomaji());
                changed = true;
            }
            if (changed) wordRepository.save(w);
            return w;
        }

        Category category = null;
        if (ext.getCategoryName() != null && !ext.getCategoryName().isBlank()) {
            String catName = ext.getCategoryName().trim().toLowerCase(java.util.Locale.ROOT);
            category = categoryRepository.findByOwnerAndNameIgnoreCase(owner, catName)
                    .orElseGet(() -> {
                        Category c = new Category(catName, null);
                        c.setOwner(owner);
                        return categoryRepository.save(c);
                    });
        }

        Word word = new Word();
        word.setJapanese(ext.getJapanese());
        word.setRomaji(ext.getRomaji());
        word.setTranslation(ext.getTranslation());
        word.setExample(ext.getExample());
        word.setDifficultyLevel(ext.getDifficultyLevel());
        word.setCategory(category);
        word.setOwner(owner);
        return wordRepository.save(word);
    }

    private String pickLevelForDay(LocalDate d) {
        int idx = (int) (((d.toEpochDay() % 5) + 5) % 5);
        return JLPT_LEVELS[idx];
    }

    private GeneratedWordDto generateViaLlm(String level) throws Exception {
        String system = WOTD_SYSTEM_PROMPT.replace("{level}", level);
        LlmClient.ChatResponse resp = llmClient.chat(system, List.of(), "Generate now.");
        String json = LlmJsonUtil.stripMarkdownFence(resp.text());
        GeneratedWordDto dto = objectMapper.readValue(json, GeneratedWordDto.class);
        if (dto.japanese() == null || dto.japanese().isBlank()
                || dto.translation() == null || dto.translation().isBlank()) {
            throw new IllegalStateException("LLM returned incomplete WOTD JSON");
        }
        return dto;
    }

    private ExternalWord persistAiWord(GeneratedWordDto dto, String level, LocalDate today) {
        // Deduplicate by japanese to avoid breaking the unique index
        ExternalWord ew = externalWordRepository.findFirstByJapanese(dto.japanese())
                .orElseGet(ExternalWord::new);
        ew.setJapanese(dto.japanese());
        ew.setRomaji(dto.romaji());
        ew.setTranslation(dto.translation());
        ew.setExample(dto.example());
        ew.setCategoryName(dto.category());
        ew.setDifficultyLevel(mapJlptToDifficulty(level));
        ew.setJlptLevel(level);
        ew.setSource("ai");
        ew.setGeneratedDate(today);
        return externalWordRepository.save(ew);
    }

    private static int mapJlptToDifficulty(String level) {
        return switch (level) {
            case "N5" -> 1;
            case "N4" -> 2;
            case "N3" -> 3;
            case "N2" -> 4;
            case "N1" -> 5;
            default   -> 1;
        };
    }

    @JsonIgnoreProperties(ignoreUnknown = true)
    private record GeneratedWordDto(String japanese, String romaji, String translation,
                                    String example, String category) {}
}
