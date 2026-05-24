package com.example.nihongo_trainer.service;

import com.example.nihongo_trainer.dto.QuizQuestionDto;
import com.example.nihongo_trainer.entity.Word;
import com.example.nihongo_trainer.repository.WordRepository;
import org.springframework.data.domain.PageRequest;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import java.util.function.Function;

@Service
public class QuizService {
    public static final int DEFAULT_LENGTH = 10;
    public static final String DIRECTION_JP_EN = "JP_EN";
    public static final String DIRECTION_EN_JP = "EN_JP";

    private final WordRepository wordRepository;
    private final CurrentUserService currentUserService;

    public QuizService(WordRepository wordRepository, CurrentUserService currentUserService) {
        this.wordRepository = wordRepository;
        this.currentUserService = currentUserService;
    }

    public List<QuizQuestionDto> generate(int length) {
        if (length < 1) length = DEFAULT_LENGTH;

        List<Word> pool = new ArrayList<>(
                wordRepository.findAllByOwner(currentUserService.current(), PageRequest.of(0, 200)).getContent());
        if (pool.size() < 4) {
            throw new ResponseStatusException(HttpStatus.UNPROCESSABLE_ENTITY,
                    "Need at least 4 words in the dictionary to start a quiz");
        }
        Collections.shuffle(pool);

        List<QuizQuestionDto> result = new ArrayList<>(length);
        Set<Long> usedIds = new LinkedHashSet<>();
        for (Word target : pool) {
            if (result.size() == length) break;
            if (usedIds.contains(target.getId())) continue;

            String direction = result.size() % 2 == 0 ? DIRECTION_JP_EN : DIRECTION_EN_JP;
            QuizQuestionDto q = buildQuestion(target, direction, pool);
            if (q == null) continue;
            usedIds.add(target.getId());
            result.add(q);
        }
        if (result.size() < length) {
            throw new ResponseStatusException(HttpStatus.UNPROCESSABLE_ENTITY,
                    "Not enough usable words to build " + length + " distinct quiz questions");
        }
        return result;
    }

    private QuizQuestionDto buildQuestion(Word target, String direction, List<Word> pool) {
        Function<Word, String> promptOf;
        Function<Word, String> answerOf;
        if (DIRECTION_EN_JP.equals(direction)) {
            promptOf = Word::getTranslation;
            answerOf = Word::getJapanese;
        } else {
            promptOf = Word::getJapanese;
            answerOf = Word::getTranslation;
        }
        String prompt = promptOf.apply(target);
        String correct = answerOf.apply(target);
        if (prompt == null || prompt.isBlank() || correct == null || correct.isBlank()) {
            return null;
        }

        Set<String> distractors = new LinkedHashSet<>();
        for (Word other : pool) {
            if (other.getId().equals(target.getId())) continue;
            String a = answerOf.apply(other);
            if (a == null || a.isBlank()) continue;
            if (a.equalsIgnoreCase(correct)) continue;
            distractors.add(a);
            if (distractors.size() == 3) break;
        }
        if (distractors.size() < 3) return null;

        List<String> options = new ArrayList<>(distractors);
        options.add(correct);
        Collections.shuffle(options);
        return new QuizQuestionDto(target.getId(), direction, prompt, correct, options);
    }
}
