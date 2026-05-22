package com.example.nihongo_trainer.controller;

import com.example.nihongo_trainer.entity.ActivityType;
import com.example.nihongo_trainer.entity.UserProgress;
import com.example.nihongo_trainer.service.AchievementService;
import com.example.nihongo_trainer.service.AchievementService.Achievement;
import com.example.nihongo_trainer.service.StatsService;
import com.example.nihongo_trainer.service.UserProgressService;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;

import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

@Controller
public class ProgressController {

    public record AchievementView(String id, String name, String description, boolean unlocked) {}
    public record BreakdownRow(String type, String label, int xp, int percent) {}

    private static final Set<String> ALLOWED_THEMES = Set.of("sakura", "dark", "light");
    private static final int STATS_RANGE_DAYS = 30;
    private static final int HEATMAP_WEEKS = 12;
    private static final int SPARK_WIDTH = 600;
    private static final int SPARK_HEIGHT = 90;
    private static final int SPARK_PAD = 4;
    private static final DateTimeFormatter SHORT_DAY = DateTimeFormatter.ofPattern("d MMM", Locale.ENGLISH);

    private static final Map<ActivityType, String> TYPE_LABEL = Map.of(
            ActivityType.SRS,       "Flashcards (SRS)",
            ActivityType.LISTENING, "Listening",
            ActivityType.KANJI,     "Kanji",
            ActivityType.STORY,     "Stories",
            ActivityType.QUIZ,      "Classic quiz",
            ActivityType.OTHER,     "Other"
    );

    private final UserProgressService progressService;
    private final AchievementService achievementService;
    private final StatsService statsService;

    public ProgressController(UserProgressService progressService,
                              AchievementService achievementService,
                              StatsService statsService) {
        this.progressService = progressService;
        this.achievementService = achievementService;
        this.statsService = statsService;
    }

    @GetMapping("/progress")
    public String showProgress(Model model) {
        UserProgress p = progressService.getSingleton();

        int xp = p.getXp() == null ? 0 : p.getXp();
        int level = p.getLevel() == null ? 1 : p.getLevel();
        int currentLevelMin = UserProgressService.xpForLevel(level);
        int nextLevelMin = UserProgressService.xpForLevel(level + 1);
        int span = Math.max(1, nextLevelMin - currentLevelMin);
        int progressInLevel = Math.max(0, xp - currentLevelMin);
        int percent = Math.min(100, (int) Math.round(progressInLevel * 100.0 / span));

        Map<Achievement, Boolean> state = achievementService.withState(p);
        List<AchievementView> achievements = new ArrayList<>(state.size());
        int unlockedCount = 0;
        for (Map.Entry<Achievement, Boolean> e : state.entrySet()) {
            Achievement a = e.getKey();
            boolean unlocked = e.getValue();
            if (unlocked) unlockedCount++;
            achievements.add(new AchievementView(a.id(), a.name(), a.description(), unlocked));
        }

        int dailyXp = UserProgressService.dailyXpToday(p, UserProgressService.today());
        int dailyGoal = UserProgressService.dailyGoalOf(p);
        int dailyPercent = Math.min(100, (int) Math.round(dailyXp * 100.0 / Math.max(1, dailyGoal)));
        boolean dailyDone = dailyXp >= dailyGoal;

        model.addAttribute("xp", xp);
        model.addAttribute("level", level);
        model.addAttribute("streakDays", p.getStreakDays() == null ? 0 : p.getStreakDays());
        model.addAttribute("cardsReviewed", p.getCardsReviewed() == null ? 0 : p.getCardsReviewed());
        model.addAttribute("currentLevelMin", currentLevelMin);
        model.addAttribute("nextLevelMin", nextLevelMin);
        model.addAttribute("progressInLevel", progressInLevel);
        model.addAttribute("xpToNext", Math.max(0, nextLevelMin - xp));
        model.addAttribute("levelPercent", percent);
        model.addAttribute("dailyXp", dailyXp);
        model.addAttribute("dailyGoal", dailyGoal);
        model.addAttribute("dailyPercent", dailyPercent);
        model.addAttribute("dailyDone", dailyDone);
        model.addAttribute("dailyMin", UserProgressService.MIN_DAILY_GOAL);
        model.addAttribute("dailyMax", UserProgressService.MAX_DAILY_GOAL);
        model.addAttribute("achievements", achievements);
        model.addAttribute("unlockedCount", unlockedCount);
        model.addAttribute("totalAchievements", achievements.size());
        model.addAttribute("activeTheme",
                ALLOWED_THEMES.contains(p.getPreferredTheme()) ? p.getPreferredTheme() : "sakura");

        addStatsToModel(model);
        return "progress";
    }

    private void addStatsToModel(Model model) {
        Map<LocalDate, Integer> daily = statsService.dailyXp(STATS_RANGE_DAYS);
        int max = daily.values().stream().mapToInt(Integer::intValue).max().orElse(0);
        int total = daily.values().stream().mapToInt(Integer::intValue).sum();
        long activeDays = daily.values().stream().filter(v -> v > 0).count();

        List<LocalDate> days = new ArrayList<>(daily.keySet());
        int n = days.size();
        StringBuilder polyline = new StringBuilder();
        StringBuilder area = new StringBuilder();
        int plotW = SPARK_WIDTH - 2 * SPARK_PAD;
        int plotH = SPARK_HEIGHT - 2 * SPARK_PAD;
        int baseline = SPARK_HEIGHT - SPARK_PAD;
        for (int i = 0; i < n; i++) {
            int xp = daily.get(days.get(i));
            double x = SPARK_PAD + (n == 1 ? plotW / 2.0 : i * (double) plotW / (n - 1));
            double y = max <= 0 ? baseline : baseline - (xp / (double) max) * plotH;
            String xs = fmt(x);
            String ys = fmt(y);
            if (i > 0) {
                polyline.append(' ');
                area.append(" L ");
            } else {
                area.append("M ").append(xs).append(',').append(baseline).append(" L ");
            }
            polyline.append(xs).append(',').append(ys);
            area.append(xs).append(',').append(ys);
        }
        if (n > 0) area.append(" L ").append(fmt(SPARK_PAD + plotW)).append(',').append(baseline).append(" Z");

        Map<ActivityType, Integer> typeMap = statsService.typeBreakdown(STATS_RANGE_DAYS);
        int typeMax = typeMap.values().stream().mapToInt(Integer::intValue).max().orElse(0);
        int typeTotal = typeMap.values().stream().mapToInt(Integer::intValue).sum();
        List<BreakdownRow> breakdown = new ArrayList<>();
        for (ActivityType t : List.of(ActivityType.SRS, ActivityType.LISTENING, ActivityType.KANJI, ActivityType.STORY, ActivityType.QUIZ, ActivityType.OTHER)) {
            int xp = typeMap.getOrDefault(t, 0);
            int pct = typeMax == 0 ? 0 : (int) Math.round(xp * 100.0 / typeMax);
            if (t == ActivityType.OTHER && xp == 0) continue; // hide noise
            breakdown.add(new BreakdownRow(t.name(), TYPE_LABEL.getOrDefault(t, t.name()), xp, pct));
        }

        Map<String, Integer> labelDays = new LinkedHashMap<>();
        labelDays.put("first", n == 0 ? 0 : -1);
        labelDays.put("last", n == 0 ? 0 : -1);

        model.addAttribute("statsRangeDays", STATS_RANGE_DAYS);
        model.addAttribute("statsTotalXp", total);
        model.addAttribute("statsActiveDays", activeDays);
        model.addAttribute("statsMaxDayXp", max);
        model.addAttribute("statsBestDay", findBestDay(daily));
        model.addAttribute("sparkWidth", SPARK_WIDTH);
        model.addAttribute("sparkHeight", SPARK_HEIGHT);
        model.addAttribute("sparkPolyline", polyline.toString());
        model.addAttribute("sparkArea", area.toString());
        model.addAttribute("sparkFirstDay", n == 0 ? "" : days.get(0).format(SHORT_DAY));
        model.addAttribute("sparkLastDay", n == 0 ? "" : days.get(n - 1).format(SHORT_DAY));
        model.addAttribute("breakdown", breakdown);
        model.addAttribute("breakdownTotal", typeTotal);
        model.addAttribute("heatmapWeeks", statsService.heatmap(HEATMAP_WEEKS));
        model.addAttribute("heatmapWeekCount", HEATMAP_WEEKS);
    }

    private static String findBestDay(Map<LocalDate, Integer> daily) {
        LocalDate best = null;
        int bestXp = 0;
        for (Map.Entry<LocalDate, Integer> e : daily.entrySet()) {
            if (e.getValue() > bestXp) { best = e.getKey(); bestXp = e.getValue(); }
        }
        return best == null ? "—" : best.format(SHORT_DAY) + " · " + bestXp + " XP";
    }

    private static String fmt(double v) {
        return String.format(Locale.ROOT, "%.1f", v);
    }

    @PostMapping("/progress/theme")
    public String updateTheme(@RequestParam("theme") String theme) {
        if (!ALLOWED_THEMES.contains(theme)) {
            theme = "sakura";
        }
        progressService.setTheme(UserProgressService.DEFAULT_USERNAME, theme);
        return "redirect:/progress";
    }

    @PostMapping("/progress/daily-goal")
    public String updateDailyGoal(@RequestParam("dailyGoal") int dailyGoal) {
        progressService.setDailyGoal(UserProgressService.DEFAULT_USERNAME, dailyGoal);
        return "redirect:/progress";
    }
}
