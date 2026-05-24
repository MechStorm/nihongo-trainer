package com.example.nihongo_trainer.service;

import com.example.nihongo_trainer.entity.ActivityEvent;
import com.example.nihongo_trainer.entity.ActivityType;
import com.example.nihongo_trainer.entity.AppUser;
import com.example.nihongo_trainer.entity.UserProgress;
import com.example.nihongo_trainer.repository.ActivityEventRepository;
import com.example.nihongo_trainer.repository.UserProgressRepository;
import jakarta.transaction.Transactional;
import org.springframework.stereotype.Service;

import java.time.LocalDate;
import java.time.ZoneId;
import java.util.Set;

@Service
public class UserProgressService {
    public static final String DEFAULT_USERNAME = "default";
    public static final int DEFAULT_DAILY_GOAL = 30;
    public static final int MIN_DAILY_GOAL = 1;
    public static final int MAX_DAILY_GOAL = 500;
    private static final ZoneId ZONE = ZoneId.of("Europe/Moscow");

    private final UserProgressRepository repo;
    private final AchievementService achievementService;
    private final ActivityEventRepository activityRepo;
    private final CurrentUserService currentUserService;

    public UserProgressService(UserProgressRepository repo,
                               AchievementService achievementService,
                               ActivityEventRepository activityRepo,
                               CurrentUserService currentUserService) {
        this.repo = repo;
        this.achievementService = achievementService;
        this.activityRepo = activityRepo;
        this.currentUserService = currentUserService;
    }

    /**
     * Progress row for the current authenticated user. Lazily creates one
     * (via {@link #initializeForUser(AppUser)}) if the user has none yet.
     */
    @Transactional
    public UserProgress getSingleton() {
        AppUser owner = currentUserService.current();
        return repo.findByOwner(owner).orElseGet(() -> initializeForUser(owner));
    }

    /**
     * Create a fresh progress row with defaults for {@code owner}. Used both for
     * lazy on-demand creation and at registration time (when there is no security
     * context yet) — therefore it must NOT call {@code currentUserService.current()}.
     */
    @Transactional
    public UserProgress initializeForUser(AppUser owner) {
        UserProgress p = new UserProgress();
        p.setOwner(owner);
        // user_progress.username is nullable in the schema, but keep it populated
        // (and unique-ish) to be safe against any legacy constraint expectations.
        p.setUsername(owner.getEmail() != null ? owner.getEmail()
                : (owner.getId() != null ? owner.getId().toString() : DEFAULT_USERNAME));
        return repo.save(p);
    }

    @Transactional
    public UserProgress recordStudy(int grade) {
        UserProgress p = getSingleton();
        p.setCardsReviewed(p.getCardsReviewed() + 1);
        return finalizeProgress(p, xpFor(grade), ActivityType.SRS);
    }

    @Transactional
    public UserProgress recordQuizAnswer(boolean correct, boolean fullPerfectRound, ActivityType source) {
        UserProgress p = getSingleton();
        p.setQuizzesCompleted(p.getQuizzesCompleted() + 1);
        if (fullPerfectRound) {
            p.setPerfectQuizzes(p.getPerfectQuizzes() + 1);
        }
        return finalizeProgress(p, correct ? 3 : 0, source);
    }

    @Transactional
    public UserProgress recordKanjiDrawn() {
        UserProgress p = getSingleton();
        p.setKanjiDrawn(p.getKanjiDrawn() + 1);
        return finalizeProgress(p, 5, ActivityType.KANJI);
    }

    /** @deprecated username is ignored — operates on the current user. */
    @Deprecated
    @Transactional
    public UserProgress setTheme(String username, String theme) {
        return setTheme(theme);
    }

    @Transactional
    public UserProgress setTheme(String theme) {
        UserProgress p = getSingleton();
        p.setPreferredTheme(theme);
        return repo.save(p);
    }

    /** @deprecated username is ignored — operates on the current user. */
    @Deprecated
    @Transactional
    public UserProgress setLevel(String username, int level) {
        return setLevel(level);
    }

    @Transactional
    public UserProgress setLevel(int level) {
        UserProgress p = getSingleton();
        p.setLevel(level);
        return repo.save(p);
    }

    /** @deprecated username is ignored — operates on the current user. */
    @Deprecated
    @Transactional
    public UserProgress setDailyGoal(String username, int goal) {
        return setDailyGoal(goal);
    }

    @Transactional
    public UserProgress setDailyGoal(int goal) {
        if (goal < MIN_DAILY_GOAL) goal = MIN_DAILY_GOAL;
        if (goal > MAX_DAILY_GOAL) goal = MAX_DAILY_GOAL;
        UserProgress p = getSingleton();
        p.setDailyGoal(goal);
        return repo.save(p);
    }

    public static int dailyXpToday(UserProgress p, LocalDate today) {
        if (p == null) return 0;
        if (p.getDailyXpDate() == null || !p.getDailyXpDate().equals(today)) return 0;
        return p.getDailyXp() == null ? 0 : p.getDailyXp();
    }

    public static int dailyGoalOf(UserProgress p) {
        if (p == null || p.getDailyGoal() == null || p.getDailyGoal() <= 0) return DEFAULT_DAILY_GOAL;
        return p.getDailyGoal();
    }

    public static LocalDate today() {
        return LocalDate.now(ZONE);
    }

    public static int xpFor(int grade) {
        if (grade >= 5) return 8;
        if (grade >= 3) return 5;
        return 1;
    }

    public static int levelFor(int xp) {
        if (xp < 0) xp = 0;
        return 1 + (int) Math.floor(Math.sqrt(xp / 50.0));
    }

    public static int xpForLevel(int level) {
        if (level <= 1) return 0;
        int n = level - 1;
        return 50 * n * n;
    }

    private UserProgress finalizeProgress(UserProgress p, int xpDelta, ActivityType source) {
        p.setXp(p.getXp() + xpDelta);
        updateStreak(p);
        rollDailyXp(p, xpDelta);
        p.setLevel(levelFor(p.getXp()));
        Set<String> newlyUnlocked = achievementService.check(p);
        if (!newlyUnlocked.isEmpty()) {
            p.setUnlockedAchievements(
                    achievementService.appendUnlocked(p.getUnlockedAchievements(), newlyUnlocked));
        }
        UserProgress saved = repo.save(p);
        if (xpDelta > 0) {
            ActivityEvent event = new ActivityEvent(source == null ? ActivityType.OTHER : source, xpDelta);
            event.setOwner(p.getOwner()); // owner_id is NOT NULL (V26)
            activityRepo.save(event);
        }
        return saved;
    }

    private void rollDailyXp(UserProgress p, int xpDelta) {
        LocalDate today = LocalDate.now(ZONE);
        LocalDate stored = p.getDailyXpDate();
        int current = (stored != null && stored.equals(today) && p.getDailyXp() != null) ? p.getDailyXp() : 0;
        p.setDailyXp(current + Math.max(0, xpDelta));
        p.setDailyXpDate(today);
    }

    private void updateStreak(UserProgress p) {
        LocalDate today = LocalDate.now(ZONE);
        LocalDate last = p.getLastStudyDate();
        if (last == null) {
            p.setStreakDays(1);
        } else if (last.equals(today)) {
            // already counted today
        } else if (last.equals(today.minusDays(1))) {
            p.setStreakDays((p.getStreakDays() == null ? 0 : p.getStreakDays()) + 1);
        } else {
            p.setStreakDays(1);
        }
        p.setLastStudyDate(today);
    }
}
