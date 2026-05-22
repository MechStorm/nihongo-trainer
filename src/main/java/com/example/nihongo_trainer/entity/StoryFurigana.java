package com.example.nihongo_trainer.entity;

import jakarta.persistence.*;

@Entity
public class StoryFurigana {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "story_id")
    private Story story;

    private String kanji;
    private String reading;

    public StoryFurigana() {}

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    public Story getStory() { return story; }
    public void setStory(Story story) { this.story = story; }
    public String getKanji() { return kanji; }
    public void setKanji(String kanji) { this.kanji = kanji; }
    public String getReading() { return reading; }
    public void setReading(String reading) { this.reading = reading; }
}
