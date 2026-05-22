package com.example.nihongo_trainer.entity;

import jakarta.persistence.*;

import java.time.LocalDateTime;

@Entity
@Table(name = "kanji")
public class Kanji {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "kanji_char", nullable = false, unique = true, length = 4)
    private String character;

    @Column(name = "jlpt_level")
    private Integer jlptLevel;

    @Column(name = "stroke_count")
    private Integer strokeCount;

    @Column(columnDefinition = "TEXT")
    private String meanings;

    @Column(columnDefinition = "TEXT")
    private String onyomi;

    @Column(columnDefinition = "TEXT")
    private String kunyomi;

    private Integer grade;

    private Integer frequency;

    @Column(name = "times_drawn", nullable = false)
    private Integer timesDrawn = 0;

    @Column(name = "last_score")
    private Float lastScore;

    @Column(name = "last_drawn_at")
    private LocalDateTime lastDrawnAt;

    public Kanji() {}

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public String getCharacter() { return character; }
    public void setCharacter(String character) { this.character = character; }

    public Integer getJlptLevel() { return jlptLevel; }
    public void setJlptLevel(Integer jlptLevel) { this.jlptLevel = jlptLevel; }

    public Integer getStrokeCount() { return strokeCount; }
    public void setStrokeCount(Integer strokeCount) { this.strokeCount = strokeCount; }

    public String getMeanings() { return meanings; }
    public void setMeanings(String meanings) { this.meanings = meanings; }

    public String getOnyomi() { return onyomi; }
    public void setOnyomi(String onyomi) { this.onyomi = onyomi; }

    public String getKunyomi() { return kunyomi; }
    public void setKunyomi(String kunyomi) { this.kunyomi = kunyomi; }

    public Integer getGrade() { return grade; }
    public void setGrade(Integer grade) { this.grade = grade; }

    public Integer getFrequency() { return frequency; }
    public void setFrequency(Integer frequency) { this.frequency = frequency; }

    public Integer getTimesDrawn() { return timesDrawn; }
    public void setTimesDrawn(Integer timesDrawn) { this.timesDrawn = timesDrawn; }

    public Float getLastScore() { return lastScore; }
    public void setLastScore(Float lastScore) { this.lastScore = lastScore; }

    public LocalDateTime getLastDrawnAt() { return lastDrawnAt; }
    public void setLastDrawnAt(LocalDateTime lastDrawnAt) { this.lastDrawnAt = lastDrawnAt; }
}
