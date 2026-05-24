package com.example.nihongo_trainer.service;

import com.example.nihongo_trainer.dto.*;
import com.example.nihongo_trainer.entity.*;
import com.example.nihongo_trainer.repository.*;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.DeserializationFeature;
import com.fasterxml.jackson.databind.ObjectMapper;
import jakarta.transaction.Transactional;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

@Service
public class StoryService {

    private static final Logger log = LoggerFactory.getLogger(StoryService.class);

    private static final int MAX_TOPIC_LENGTH = 64;

    private static final String SYSTEM_TEMPLATE =
            "You are a Japanese language teacher. Generate a short reading exercise on level N{level}.\n" +
            "Topic: {topic}.\n" +
            "Rules:\n" +
            "- Use only vocabulary appropriate for N{level}.\n" +
            "- Output ONLY a raw JSON object, no markdown fences, no explanation.\n" +
            "- The JSON must have EXACTLY this structure:\n" +
            "{\n" +
            "  \"title\": \"<short Japanese title>\",\n" +
            "  \"body\": \"<story text in Japanese, {bodyLength}>\",\n" +
            "  \"vocabulary\": [\n" +
            "    {\"japanese\":\"食べ物\", \"romaji\":\"tabemono\", \"translation\":\"food\"}\n" +
            "  ],\n" +
            "  \"questions\": [\n" +
            "    {\n" +
            "      \"question\": \"<comprehension question in English or Russian>\",\n" +
            "      \"options\": [\"<choice 1>\", \"<choice 2>\", \"<choice 3>\", \"<choice 4>\"],\n" +
            "      \"correct\": \"<exact text of the correct choice, must match one of options>\"\n" +
            "    }\n" +
            "  ],\n" +
            "  \"furigana\": [\n" +
            "    {\"kanji\":\"食\", \"reading\":\"た\"}\n" +
            "  ]\n" +
            "}\n" +
            "Vocabulary: 5-10 items taken from body. Questions: exactly 3 comprehension questions. " +
            "For each question, 'correct' MUST be the exact string of one of the 4 options. " +
            "Furigana: every kanji or kanji-containing word in body.";

    private final LlmClient llmClient;
    private final StoryRepository storyRepository;
    private final StoryVocabRepository storyVocabRepository;
    private final WordRepository wordRepository;
    private final CategoryRepository categoryRepository;
    private final UserProgressService userProgressService;
    private final CurrentUserService currentUserService;
    private final ObjectMapper objectMapper;

    public StoryService(LlmClient llmClient,
                        StoryRepository storyRepository,
                        StoryVocabRepository storyVocabRepository,
                        WordRepository wordRepository,
                        CategoryRepository categoryRepository,
                        UserProgressService userProgressService,
                        CurrentUserService currentUserService,
                        ObjectMapper objectMapper) {
        this.llmClient = llmClient;
        this.storyRepository = storyRepository;
        this.storyVocabRepository = storyVocabRepository;
        this.wordRepository = wordRepository;
        this.categoryRepository = categoryRepository;
        this.userProgressService = userProgressService;
        this.currentUserService = currentUserService;
        this.objectMapper = objectMapper.copy()
                .configure(DeserializationFeature.FAIL_ON_UNKNOWN_PROPERTIES, false);
    }

    @Transactional
    public Long generate(String topic, int level) {
        if (topic == null || topic.isBlank()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Topic is required");
        }
        if (topic.length() > MAX_TOPIC_LENGTH) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                    "Topic too long (max " + MAX_TOPIC_LENGTH + " chars)");
        }
        if (level < 1 || level > 3) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Level must be 1 (N5), 2 (N4), or 3 (N3)");
        }

        String jlpt = level == 1 ? "N5" : (level == 2 ? "N4" : "N3");
        String bodyLength = level == 1 ? "80-150 Japanese characters"
                : (level == 2 ? "150-300 Japanese characters" : "250-400 Japanese characters");

        String systemPrompt = SYSTEM_TEMPLATE
                .replace("{level}", jlpt)
                .replace("{topic}", topic)
                .replace("{bodyLength}", bodyLength);

        LlmClient.ChatResponse response = llmClient.chat(systemPrompt, List.of(), "Generate now.");

        GeneratedStoryDto dto;
        try {
            String rawJson = stripMarkdownFence(response.text());
            log.debug("LLM raw JSON (first 500 chars): {}", rawJson.length() > 500 ? rawJson.substring(0, 500) : rawJson);
            dto = objectMapper.readValue(rawJson, GeneratedStoryDto.class);
        } catch (JsonProcessingException e) {
            log.warn("LLM returned invalid JSON for topic={} level={}: {}", topic, level, e.getMessage());
            throw new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE,
                    "LLM returned invalid JSON; try regenerating");
        }

        validateDto(dto);

        AppUser owner = currentUserService.current();

        Story story = new Story();
        story.setOwner(owner);
        story.setTitle(dto.getTitle());
        story.setBody(dto.getBody());
        story.setTopic(topic);
        story.setDifficultyLevel(level);

        if (dto.getVocabulary() != null) {
            for (GeneratedVocabDto v : dto.getVocabulary()) {
                StoryVocab sv = new StoryVocab();
                sv.setStory(story);
                sv.setJapanese(v.getJapanese());
                sv.setRomaji(v.getRomaji());
                sv.setTranslation(v.getTranslation());
                story.getVocab().add(sv);
            }
        }

        if (dto.getQuestions() != null) {
            for (GeneratedQuestionDto q : dto.getQuestions()) {
                StoryQuestion sq = new StoryQuestion();
                sq.setStory(story);
                sq.setQuestion(q.getQuestion());
                sq.setCorrectAnswer(q.getCorrect());
                try {
                    sq.setOptions(objectMapper.writeValueAsString(q.getOptions()));
                } catch (JsonProcessingException e) {
                    sq.setOptions("[]");
                }
                story.getQuestions().add(sq);
            }
        }

        if (dto.getFurigana() != null) {
            for (GeneratedFuriganaDto f : dto.getFurigana()) {
                StoryFurigana sf = new StoryFurigana();
                sf.setStory(story);
                sf.setKanji(f.getKanji());
                sf.setReading(f.getReading());
                story.getFurigana().add(sf);
            }
        }

        storyRepository.save(story);
        log.info("story generated id={} topic={} level={} input={} output={}",
                story.getId(), topic, level, response.inputTokens(), response.outputTokens());
        return story.getId();
    }

    @Transactional
    public List<StoryListItemDto> list() {
        AppUser owner = currentUserService.current();
        return storyRepository.findAllByOwnerOrderByGeneratedAtDesc(owner).stream()
                .map(s -> new StoryListItemDto(s.getId(), s.getTitle(), s.getTopic(),
                        s.getDifficultyLevel(), s.getGeneratedAt()))
                .toList();
    }

    @Transactional
    public Story findOne(Long id) {
        AppUser owner = currentUserService.current();
        Story story = storyRepository.findByOwnerAndId(owner, id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND,
                        "Story not found: " + id));
        // Force-init lazy List collections under @Transactional (multiple @OneToMany List<>
        // → cannot use @EntityGraph: MultipleBagFetchException).
        story.getVocab().size();
        story.getQuestions().size();
        story.getFurigana().size();
        return story;
    }

    @Transactional
    public QuizResultDto submitQuiz(Long storyId, QuizSubmissionDto submission) {
        AppUser owner = currentUserService.current();
        Story story = storyRepository.findByOwnerAndId(owner, storyId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND,
                        "Story not found: " + storyId));
        story.getQuestions().size();

        Map<Long, Boolean> perQuestion = new LinkedHashMap<>();
        int correctCount = 0;
        for (StoryQuestion q : story.getQuestions()) {
            String selected = submission.getAnswers() != null
                    ? submission.getAnswers().get(q.getId()) : null;
            boolean correct = q.getCorrectAnswer() != null && q.getCorrectAnswer().equals(selected);
            perQuestion.put(q.getId(), correct);
            if (correct) correctCount++;
        }

        int total = story.getQuestions().size();
        boolean perfect = correctCount == total && total > 0;

        for (boolean correct : perQuestion.values()) {
            userProgressService.recordQuizAnswer(correct, perfect && correct, com.example.nihongo_trainer.entity.ActivityType.STORY);
        }

        return new QuizResultDto(correctCount, total, perQuestion);
    }

    @Transactional
    public void deleteStory(Long id) {
        AppUser owner = currentUserService.current();
        Story story = storyRepository.findByOwnerAndId(owner, id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND,
                        "Story not found: " + id));
        storyRepository.delete(story);
    }

    @Transactional
    public Long regenerate(Long oldId, String topic, int level) {
        AppUser owner = currentUserService.current();
        storyRepository.findByOwnerAndId(owner, oldId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND,
                        "Story not found: " + oldId));

        Long newId = generate(topic, level);

        storyRepository.findByOwnerAndId(owner, oldId).ifPresent(storyRepository::delete);

        return newId;
    }

    @Transactional
    public Long addVocabToDictionary(Long vocabId) {
        AppUser owner = currentUserService.current();

        StoryVocab vocab = storyVocabRepository.findById(vocabId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND,
                        "Vocab not found: " + vocabId));

        // Owner-check the parent story (404 if not the current user's — do not leak existence).
        Story parent = vocab.getStory();
        if (parent == null || parent.getOwner() == null
                || !parent.getOwner().getId().equals(owner.getId())) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Vocab not found: " + vocabId);
        }

        Optional<Word> existing = wordRepository.findFirstByOwnerAndJapanese(owner, vocab.getJapanese());
        if (existing.isPresent()) return null;

        Category category = categoryRepository.findByOwnerAndNameIgnoreCase(owner, "Stories")
                .orElseGet(() -> {
                    Category c = new Category("Stories", null);
                    c.setOwner(owner);
                    return categoryRepository.save(c);
                });

        // Story.difficultyLevel uses the same 1=N5..3=N3 numbering as the first three
        // slots of Word.difficulty_level (5-level JLPT scale), so it carries over directly.
        // Clamp to the valid Word range as a defensive guard against malformed stories.
        int storyDiff = parent.getDifficultyLevel();
        if (storyDiff < 1 || storyDiff > 5) storyDiff = 1;

        Word word = new Word();
        word.setOwner(owner);
        word.setJapanese(vocab.getJapanese());
        word.setRomaji(vocab.getRomaji());
        word.setTranslation(vocab.getTranslation());
        word.setDifficultyLevel(storyDiff);
        word.setCategory(category);
        word = wordRepository.save(word);
        return word.getId();
    }

    private static String stripMarkdownFence(String text) {
        if (text == null) return "";
        String t = text.trim();
        if (t.startsWith("```")) {
            t = t.replaceFirst("^```[a-zA-Z]*\\r?\\n?", "");
            int end = t.lastIndexOf("```");
            if (end > 0) t = t.substring(0, end);
            t = t.trim();
        }
        return t;
    }

    private void validateDto(GeneratedStoryDto dto) {
        if (dto.getTitle() == null || dto.getTitle().isBlank()
                || dto.getBody() == null || dto.getBody().isBlank()) {
            throw new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE,
                    "LLM returned incomplete story; try regenerating");
        }
        if (dto.getQuestions() == null || dto.getQuestions().isEmpty()) {
            throw new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE,
                    "LLM returned no questions; try regenerating");
        }
        for (GeneratedQuestionDto q : dto.getQuestions()) {
            if (q.getOptions() != null && q.getCorrect() != null
                    && !q.getOptions().contains(q.getCorrect())) {
                log.warn("question '{}' correct='{}' not in options={}", q.getQuestion(), q.getCorrect(), q.getOptions());
            }
        }
    }
}
