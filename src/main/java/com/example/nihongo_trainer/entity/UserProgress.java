package com.example.nihongo_trainer.entity;

import jakarta.persistence.*;
import java.time.LocalDate;

@Entity
@Table(name = "user_progress")
public class UserProgress {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "owner_id", nullable = false)
    private AppUser owner;

    private String username;
    private Integer xp = 0;
    private Integer level = 1; // 1=beginner, 2=intermediate, 3=advanced
    private Integer cardsReviewed = 0;
    private Integer quizzesCompleted = 0;
    private Integer perfectQuizzes = 0;
    private Integer kanjiDrawn = 0;
    private Integer streakDays = 0;
    private LocalDate lastStudyDate;
    private String unlockedAchievements = ""; // comma-separated IDs
    private String preferredTheme = "standard";

    @Column(name = "daily_xp")
    private Integer dailyXp = 0;
    @Column(name = "daily_goal")
    private Integer dailyGoal = 30;
    @Column(name = "daily_xp_date")
    private LocalDate dailyXpDate;

    public UserProgress() {}

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    public String getUsername() { return username; }
    public void setUsername(String username) { this.username = username; }
    public Integer getXp() { return xp; }
    public void setXp(Integer xp) { this.xp = xp; }
    public Integer getLevel() { return level; }
    public void setLevel(Integer level) { this.level = level; }
    public Integer getCardsReviewed() { return cardsReviewed; }
    public void setCardsReviewed(Integer cardsReviewed) { this.cardsReviewed = cardsReviewed; }
    public Integer getQuizzesCompleted() { return quizzesCompleted; }
    public void setQuizzesCompleted(Integer quizzesCompleted) { this.quizzesCompleted = quizzesCompleted; }
    public Integer getPerfectQuizzes() { return perfectQuizzes; }
    public void setPerfectQuizzes(Integer perfectQuizzes) { this.perfectQuizzes = perfectQuizzes; }
    public Integer getKanjiDrawn() { return kanjiDrawn; }
    public void setKanjiDrawn(Integer kanjiDrawn) { this.kanjiDrawn = kanjiDrawn; }
    public Integer getStreakDays() { return streakDays; }
    public void setStreakDays(Integer streakDays) { this.streakDays = streakDays; }
    public LocalDate getLastStudyDate() { return lastStudyDate; }
    public void setLastStudyDate(LocalDate lastStudyDate) { this.lastStudyDate = lastStudyDate; }
    public String getUnlockedAchievements() { return unlockedAchievements; }
    public void setUnlockedAchievements(String unlockedAchievements) { this.unlockedAchievements = unlockedAchievements; }
    public String getPreferredTheme() { return preferredTheme; }
    public void setPreferredTheme(String preferredTheme) { this.preferredTheme = preferredTheme; }
    public Integer getDailyXp() { return dailyXp; }
    public void setDailyXp(Integer dailyXp) { this.dailyXp = dailyXp; }
    public Integer getDailyGoal() { return dailyGoal; }
    public void setDailyGoal(Integer dailyGoal) { this.dailyGoal = dailyGoal; }
    public LocalDate getDailyXpDate() { return dailyXpDate; }
    public void setDailyXpDate(LocalDate dailyXpDate) { this.dailyXpDate = dailyXpDate; }
    public AppUser getOwner() { return owner; }
    public void setOwner(AppUser owner) { this.owner = owner; }
}
