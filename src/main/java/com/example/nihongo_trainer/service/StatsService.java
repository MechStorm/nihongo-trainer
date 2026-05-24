package com.example.nihongo_trainer.service;

import com.example.nihongo_trainer.entity.ActivityType;
import com.example.nihongo_trainer.repository.ActivityEventRepository;
import org.springframework.stereotype.Service;

import java.sql.Date;
import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@Service
public class StatsService {
    private static final ZoneId ZONE = ZoneId.of("Europe/Moscow");

    private final ActivityEventRepository repo;
    private final CurrentUserService currentUserService;

    public StatsService(ActivityEventRepository repo, CurrentUserService currentUserService) {
        this.repo = repo;
        this.currentUserService = currentUserService;
    }

    public Map<LocalDate, Integer> dailyXp(int days) {
        if (days < 1) days = 1;
        Long ownerId = currentUserService.current().getId();
        LocalDate today = LocalDate.now(ZONE);
        LocalDate from = today.minusDays(days - 1L);
        Map<LocalDate, Integer> result = new LinkedHashMap<>();
        for (int i = 0; i < days; i++) {
            result.put(from.plusDays(i), 0);
        }
        for (Object[] row : repo.sumXpByDayByOwner(ownerId, from.atStartOfDay())) {
            LocalDate day = toLocalDate(row[0]);
            int sum = ((Number) row[1]).intValue();
            if (day != null && result.containsKey(day)) {
                result.put(day, sum);
            }
        }
        return result;
    }

    public Map<ActivityType, Integer> typeBreakdown(int days) {
        if (days < 1) days = 1;
        Long ownerId = currentUserService.current().getId();
        LocalDate today = LocalDate.now(ZONE);
        LocalDateTime since = today.minusDays(days - 1L).atStartOfDay();
        Map<ActivityType, Integer> result = new EnumMap<>(ActivityType.class);
        for (ActivityType t : ActivityType.values()) result.put(t, 0);
        for (Object[] row : repo.sumXpByTypeByOwner(ownerId, since)) {
            ActivityType t = parseType((String) row[0]);
            int sum = ((Number) row[1]).intValue();
            result.merge(t, sum, Integer::sum);
        }
        return result;
    }

    public List<List<DayCell>> heatmap(int weeks) {
        if (weeks < 1) weeks = 12;
        Long ownerId = currentUserService.current().getId();
        LocalDate today = LocalDate.now(ZONE);
        // Anchor the rightmost column on the current week's Monday so today
        // appears in the last column.
        LocalDate currentMonday = today.with(DayOfWeek.MONDAY);
        LocalDate firstMonday = currentMonday.minusWeeks(weeks - 1L);
        LocalDateTime since = firstMonday.atStartOfDay();

        Map<LocalDate, Integer> byDay = new HashMap<>();
        for (Object[] row : repo.sumXpByDayByOwner(ownerId, since)) {
            LocalDate day = toLocalDate(row[0]);
            int sum = ((Number) row[1]).intValue();
            if (day != null) byDay.put(day, sum);
        }
        int maxXp = byDay.values().stream().mapToInt(Integer::intValue).max().orElse(0);

        List<List<DayCell>> result = new ArrayList<>(weeks);
        for (int w = 0; w < weeks; w++) {
            LocalDate monday = firstMonday.plusWeeks(w);
            List<DayCell> week = new ArrayList<>(7);
            for (int d = 0; d < 7; d++) {
                LocalDate day = monday.plusDays(d);
                if (day.isAfter(today)) {
                    week.add(null);
                } else {
                    int xp = byDay.getOrDefault(day, 0);
                    week.add(new DayCell(day, xp, bucketFor(xp, maxXp)));
                }
            }
            result.add(week);
        }
        return result;
    }

    private static int bucketFor(int xp, int max) {
        if (xp <= 0) return 0;
        if (max <= 0) return 1;
        double ratio = xp / (double) max;
        if (ratio >= 0.75) return 4;
        if (ratio >= 0.50) return 3;
        if (ratio >= 0.25) return 2;
        return 1;
    }

    private static ActivityType parseType(String raw) {
        if (raw == null) return ActivityType.OTHER;
        try {
            return ActivityType.valueOf(raw);
        } catch (IllegalArgumentException e) {
            return ActivityType.OTHER;
        }
    }

    private static LocalDate toLocalDate(Object dbValue) {
        if (dbValue == null) return null;
        if (dbValue instanceof Date d) return d.toLocalDate();
        if (dbValue instanceof LocalDate ld) return ld;
        if (dbValue instanceof java.time.LocalDateTime dt) return dt.toLocalDate();
        return null;
    }

    public record DayCell(LocalDate date, int xp, int bucket) {
        public int dayOfMonth() { return date.getDayOfMonth(); }
    }

    public static LocalTime nowTime() { return LocalTime.now(ZONE); }
}
