package com.example.nihongo_trainer.service;

import com.example.nihongo_trainer.dto.KanjiNeighborsDto;
import com.example.nihongo_trainer.entity.AppUser;
import com.example.nihongo_trainer.entity.Category;
import com.example.nihongo_trainer.entity.Kanji;
import com.example.nihongo_trainer.entity.Word;
import com.example.nihongo_trainer.repository.CategoryRepository;
import com.example.nihongo_trainer.repository.KanjiRepository;
import com.example.nihongo_trainer.repository.WordRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

@Service
public class KanjiService {

    public static final String DEFAULT_CATEGORY = "Kanji";

    private final KanjiRepository repo;
    private final WordRepository wordRepository;
    private final CategoryRepository categoryRepository;
    private final CurrentUserService currentUserService;

    public KanjiService(KanjiRepository repo,
                        WordRepository wordRepository,
                        CategoryRepository categoryRepository,
                        CurrentUserService currentUserService) {
        this.repo = repo;
        this.wordRepository = wordRepository;
        this.categoryRepository = categoryRepository;
        this.currentUserService = currentUserService;
    }

    public record AddToDictResult(Long wordId, boolean alreadyExisted) {}

    // NOTE: Kanji catalog (kanji table) and times_drawn / last_score / last_drawn_at are GLOBAL/shared
    // across all users by design for F0. listByLevel / findNeighbors / recordSuccessfulDraw stay owner-unaware.
    // TODO: per-user kanji progress (user_kanji_progress table) — F0+ if needed.
    @Transactional
    public Optional<Kanji> recordSuccessfulDraw(Long kanjiId, double score) {
        if (kanjiId == null) return Optional.empty();
        return repo.findById(kanjiId).map(k -> {
            int prev = k.getTimesDrawn() == null ? 0 : k.getTimesDrawn();
            k.setTimesDrawn(prev + 1);
            k.setLastScore((float) score);
            k.setLastDrawnAt(LocalDateTime.now());
            return repo.save(k);
        });
    }

    public List<Kanji> listByLevel(int jlptLevel) {
        return repo.findByJlptLevelOrderByStrokeCountAscCharacterAsc(jlptLevel);
    }

    public Optional<Kanji> findById(Long id) {
        return repo.findById(id);
    }

    public Optional<Kanji> findByCharacter(String character) {
        return repo.findByCharacter(character);
    }

    public long countByLevel(int jlptLevel) {
        return repo.countByJlptLevel(jlptLevel);
    }

    public Optional<KanjiNeighborsDto> findNeighbors(long kanjiId) {
        return repo.findById(kanjiId).flatMap(k -> {
            Integer level = k.getJlptLevel();
            if (level == null) return Optional.empty();
            List<Kanji> list = listByLevel(level);
            int idx = -1;
            for (int i = 0; i < list.size(); i++) {
                if (list.get(i).getId().equals(k.getId())) { idx = i; break; }
            }
            if (idx < 0) return Optional.empty();
            Long prevId = idx > 0 ? list.get(idx - 1).getId() : null;
            Long nextId = idx < list.size() - 1 ? list.get(idx + 1).getId() : null;
            return Optional.of(new KanjiNeighborsDto(
                    prevId, nextId, idx + 1, list.size(),
                    level, levelSlug(level), list));
        });
    }

    public static Integer parseLevelSlug(String slug) {
        if (slug == null) return null;
        String s = slug.trim().toLowerCase();
        if (s.length() == 2 && s.charAt(0) == 'n') {
            char d = s.charAt(1);
            if (d >= '1' && d <= '5') return d - '0';
        }
        return null;
    }

    public static String levelSlug(int jlptLevel) {
        return "n" + jlptLevel;
    }

    @Transactional
    public AddToDictResult addToUserDictionary(Long kanjiId) {
        AppUser owner = currentUserService.current();
        Kanji k = repo.findById(kanjiId)
                .orElseThrow(() -> new IllegalArgumentException("Kanji not found: " + kanjiId));

        Optional<Word> existing = wordRepository.findFirstByOwnerAndJapanese(owner, k.getCharacter());
        if (existing.isPresent()) {
            return new AddToDictResult(existing.get().getId(), true);
        }

        Category category = categoryRepository.findByOwnerAndNameIgnoreCase(owner, DEFAULT_CATEGORY)
                .orElseGet(() -> {
                    Category c = new Category(DEFAULT_CATEGORY, null);
                    c.setOwner(owner);
                    return categoryRepository.save(c);
                });

        Word w = new Word();
        w.setJapanese(k.getCharacter());
        w.setRomaji(combineReadings(k.getOnyomi(), k.getKunyomi()));
        w.setTranslation(k.getMeanings());
        w.setCategory(category);
        w.setDifficultyLevel(jlptToDifficulty(k.getJlptLevel()));
        w.setOwner(owner);
        Word saved = wordRepository.save(w);
        return new AddToDictResult(saved.getId(), false);
    }

    private static String combineReadings(String onyomi, String kunyomi) {
        boolean hasOn = onyomi != null && !onyomi.isBlank();
        boolean hasKun = kunyomi != null && !kunyomi.isBlank();
        if (hasOn && hasKun) return onyomi + "  ·  " + kunyomi;
        if (hasOn) return onyomi;
        if (hasKun) return kunyomi;
        return "";
    }

    private static int jlptToDifficulty(Integer jlptLevel) {
        if (jlptLevel == null) return 1;
        return switch (jlptLevel) {
            case 5 -> 1;
            case 4 -> 2;
            case 3 -> 3;
            case 2 -> 4;
            case 1 -> 5;
            default -> 1;
        };
    }
}
