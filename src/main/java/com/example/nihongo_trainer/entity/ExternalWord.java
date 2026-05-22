package com.example.nihongo_trainer.entity;

import jakarta.persistence.*;
import java.time.LocalDate;

@Entity
@Table(name = "external_word")
public class ExternalWord {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    private String japanese;
    private String romaji;
    private String translation;
    private String example;

    @Column(name = "category_name")
    private String categoryName;

    @Column(name = "difficulty_level")
    private Integer difficultyLevel;

    @Column(name = "generated_date")
    private LocalDate generatedDate;

    @Column(name = "source", nullable = false, length = 16)
    private String source = "seed";

    @Column(name = "jlpt_level", length = 2)
    private String jlptLevel;

    public ExternalWord() {}

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    public String getJapanese() { return japanese; }
    public void setJapanese(String japanese) { this.japanese = japanese; }
    public String getRomaji() { return romaji; }
    public void setRomaji(String romaji) { this.romaji = romaji; }
    public String getTranslation() { return translation; }
    public void setTranslation(String translation) { this.translation = translation; }
    public String getExample() { return example; }
    public void setExample(String example) { this.example = example; }
    public String getCategoryName() { return categoryName; }
    public void setCategoryName(String categoryName) { this.categoryName = categoryName; }
    public Integer getDifficultyLevel() { return difficultyLevel; }
    public void setDifficultyLevel(Integer difficultyLevel) { this.difficultyLevel = difficultyLevel; }
    public LocalDate getGeneratedDate() { return generatedDate; }
    public void setGeneratedDate(LocalDate generatedDate) { this.generatedDate = generatedDate; }
    public String getSource() { return source; }
    public void setSource(String source) { this.source = source; }
    public String getJlptLevel() { return jlptLevel; }
    public void setJlptLevel(String jlptLevel) { this.jlptLevel = jlptLevel; }
}
