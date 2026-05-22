package com.example.nihongo_trainer.service;

import com.example.nihongo_trainer.entity.UserProgress;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Predicate;
import java.util.stream.Collectors;

@Service
public class AchievementService {

    public record Achievement(String id, String name, String description, Predicate<UserProgress> condition) {}

    private static final List<Achievement> ALL = List.of(
            new Achievement("FIRST_REVIEW", "First review",  "Review your first flashcard.",
                    p -> p.getCardsReviewed() != null && p.getCardsReviewed() >= 1),
            new Achievement("STREAK_7",     "7-day streak",  "Study seven days in a row.",
                    p -> p.getStreakDays() != null && p.getStreakDays() >= 7),
            new Achievement("STREAK_30",    "30-day streak", "Study thirty days in a row.",
                    p -> p.getStreakDays() != null && p.getStreakDays() >= 30),
            new Achievement("REVIEWS_100",  "Centurion",     "Review one hundred flashcards.",
                    p -> p.getCardsReviewed() != null && p.getCardsReviewed() >= 100),
            new Achievement("LEVEL_5",      "Apprentice",    "Reach level 5.",
                    p -> p.getLevel() != null && p.getLevel() >= 5),
            new Achievement("LEVEL_10",     "Master",        "Reach level 10.",
                    p -> p.getLevel() != null && p.getLevel() >= 10),
            new Achievement("KANJI_10",     "Brush starter", "Draw ten kanji.",
                    p -> p.getKanjiDrawn() != null && p.getKanjiDrawn() >= 10),
            new Achievement("KANJI_100",    "Kanji scribe",  "Draw one hundred kanji.",
                    p -> p.getKanjiDrawn() != null && p.getKanjiDrawn() >= 100)
    );

    public List<Achievement> all() {
        return ALL;
    }

    public Set<String> check(UserProgress p) {
        Set<String> already = unlockedSet(p);
        return ALL.stream()
                .filter(a -> a.condition().test(p))
                .map(Achievement::id)
                .filter(id -> !already.contains(id))
                .collect(Collectors.toCollection(LinkedHashSet::new));
    }

    public Set<String> unlockedSet(UserProgress p) {
        String raw = p.getUnlockedAchievements();
        if (raw == null || raw.isBlank()) return new HashSet<>();
        return Arrays.stream(raw.split(","))
                .map(String::trim)
                .filter(s -> !s.isEmpty())
                .collect(Collectors.toCollection(HashSet::new));
    }

    public String appendUnlocked(String current, Set<String> newlyUnlocked) {
        if (newlyUnlocked.isEmpty()) return current == null ? "" : current;
        List<String> parts = new ArrayList<>();
        if (current != null && !current.isBlank()) {
            for (String s : current.split(",")) {
                String t = s.trim();
                if (!t.isEmpty()) parts.add(t);
            }
        }
        for (String id : newlyUnlocked) {
            if (!parts.contains(id)) parts.add(id);
        }
        return String.join(",", parts);
    }

    public Map<Achievement, Boolean> withState(UserProgress p) {
        Set<String> unlocked = unlockedSet(p);
        Map<Achievement, Boolean> result = new LinkedHashMap<>();
        for (Achievement a : ALL) {
            result.put(a, unlocked.contains(a.id()));
        }
        return result;
    }
}
