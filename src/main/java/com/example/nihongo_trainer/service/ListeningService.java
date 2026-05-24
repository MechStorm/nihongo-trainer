package com.example.nihongo_trainer.service;

import com.example.nihongo_trainer.dto.ListeningAnswerResponseDto;
import com.example.nihongo_trainer.dto.ListeningQuestionDto;
import com.example.nihongo_trainer.entity.Word;
import com.example.nihongo_trainer.repository.WordRepository;
import jakarta.transaction.Transactional;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

import java.text.Normalizer;
import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Optional;
import java.util.Set;

@Service
public class ListeningService {

    public static final String MODE_WORD_MC = "WORD_MC";
    public static final String MODE_SENTENCE_MC = "SENTENCE_MC";
    public static final String MODE_DICTATION = "DICTATION";
    private static final int PERFECT_ROUND = 5;

    private final WordRepository wordRepository;
    private final UserProgressService userProgressService;
    private final CurrentUserService currentUserService;

    private final java.util.concurrent.atomic.AtomicInteger currentStreak = new java.util.concurrent.atomic.AtomicInteger();
    private final java.util.concurrent.atomic.AtomicInteger totalCorrect = new java.util.concurrent.atomic.AtomicInteger();

    public ListeningService(WordRepository wordRepository,
                            UserProgressService userProgressService,
                            CurrentUserService currentUserService) {
        this.wordRepository = wordRepository;
        this.userProgressService = userProgressService;
        this.currentUserService = currentUserService;
    }

    public ListeningQuestionDto nextQuestion(String mode) {
        String resolvedMode = resolveMode(mode);
        Word word = pickWord(resolvedMode);
        String audioText;
        String correctAnswer;
        List<String> options;

        switch (resolvedMode) {
            case MODE_SENTENCE_MC -> {
                audioText = word.getExample();
                correctAnswer = word.getJapanese();
                options = buildOptions(word, Word::getJapanese);
            }
            case MODE_DICTATION -> {
                audioText = word.getJapanese();
                correctAnswer = preferred(word.getRomaji(), word.getTranslation());
                options = null;
            }
            default -> { // WORD_MC
                audioText = word.getJapanese();
                correctAnswer = word.getTranslation();
                options = buildOptions(word, Word::getTranslation);
            }
        }

        return new ListeningQuestionDto(word.getId(), resolvedMode, audioText, correctAnswer, options);
    }

    @Transactional
    public ListeningAnswerResponseDto checkAnswer(Long wordId, String mode, String userAnswer) {
        String resolvedMode = resolveMode(mode);
        Word word = wordRepository.findByOwnerAndId(currentUserService.current(), wordId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Word not found"));

        String expected = switch (resolvedMode) {
            case MODE_SENTENCE_MC -> word.getJapanese();
            case MODE_DICTATION -> preferred(word.getRomaji(), word.getTranslation());
            default -> word.getTranslation();
        };

        boolean correct = normalize(userAnswer).equals(normalize(expected));

        boolean perfectRound;
        if (correct) {
            int streak = currentStreak.incrementAndGet();
            totalCorrect.incrementAndGet();
            perfectRound = streak >= PERFECT_ROUND;
            if (perfectRound) {
                currentStreak.set(0);
            }
        } else {
            currentStreak.set(0);
            perfectRound = false;
        }
        userProgressService.recordQuizAnswer(correct, perfectRound, com.example.nihongo_trainer.entity.ActivityType.LISTENING);

        return new ListeningAnswerResponseDto(correct, expected, currentStreak.get(), totalCorrect.get());
    }

    private Word pickWord(String mode) {
        Long ownerId = currentUserService.current().getId();
        if (MODE_SENTENCE_MC.equals(mode)) {
            for (int i = 0; i < 5; i++) {
                Optional<Word> candidate = wordRepository.findRandomByOwner(ownerId);
                if (candidate.isEmpty()) {
                    throw emptyDictionary();
                }
                Word w = candidate.get();
                if (w.getExample() != null && !w.getExample().isBlank()) {
                    return w;
                }
            }
            throw new ResponseStatusException(HttpStatus.UNPROCESSABLE_ENTITY,
                    "Need words with example sentences for SENTENCE_MC");
        }
        return wordRepository.findRandomByOwner(ownerId).orElseThrow(this::emptyDictionary);
    }

    private List<String> buildOptions(Word word, java.util.function.Function<Word, String> answerExtractor) {
        com.example.nihongo_trainer.entity.AppUser owner = currentUserService.current();
        Integer level = word.getDifficultyLevel();
        List<Word> pool = new ArrayList<>();
        if (level != null) {
            Page<Word> sameLevel = wordRepository.findByOwnerAndDifficultyLevel(owner, level, PageRequest.of(0, 20));
            pool.addAll(sameLevel.getContent());
        }
        if (pool.size() < 4) {
            Page<Word> fallback = wordRepository.findAllByOwner(owner, PageRequest.of(0, 10));
            pool.addAll(fallback.getContent());
        }

        Set<String> uniqueAnswers = new LinkedHashSet<>();
        Collections.shuffle(pool);
        for (Word candidate : pool) {
            if (candidate.getId().equals(word.getId())) continue;
            String answer = answerExtractor.apply(candidate);
            if (answer == null || answer.isBlank()) continue;
            uniqueAnswers.add(answer);
            if (uniqueAnswers.size() == 3) break;
        }
        if (uniqueAnswers.size() < 3) {
            throw new ResponseStatusException(HttpStatus.UNPROCESSABLE_ENTITY,
                    "Need at least 4 distinct words to build MC distractors");
        }

        List<String> options = new ArrayList<>(uniqueAnswers);
        options.add(answerExtractor.apply(word));
        Collections.shuffle(options);
        return options;
    }

    private ResponseStatusException emptyDictionary() {
        return new ResponseStatusException(HttpStatus.UNPROCESSABLE_ENTITY, "Dictionary is empty");
    }

    private static String resolveMode(String mode) {
        if (mode == null) return MODE_WORD_MC;
        return switch (mode.toUpperCase(Locale.ROOT)) {
            case MODE_SENTENCE_MC -> MODE_SENTENCE_MC;
            case MODE_DICTATION -> MODE_DICTATION;
            default -> MODE_WORD_MC;
        };
    }

    private static String preferred(String primary, String fallback) {
        if (primary != null && !primary.isBlank()) return primary;
        return fallback == null ? "" : fallback;
    }

    static String normalize(String s) {
        if (s == null) return "";
        String stripped = Normalizer.normalize(s, Normalizer.Form.NFD)
                .replaceAll("\\p{M}", "");
        return stripped.trim().toLowerCase(Locale.ROOT).replaceAll("\\s+", " ");
    }
}
