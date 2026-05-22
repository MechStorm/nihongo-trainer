package com.example.nihongo_trainer.entity;

import jakarta.persistence.*;

@Entity
public class StoryVocab {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "story_id")
    private Story story;

    private String japanese;
    private String romaji;
    private String translation;

    public StoryVocab() {}

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    public Story getStory() { return story; }
    public void setStory(Story story) { this.story = story; }
    public String getJapanese() { return japanese; }
    public void setJapanese(String japanese) { this.japanese = japanese; }
    public String getRomaji() { return romaji; }
    public void setRomaji(String romaji) { this.romaji = romaji; }
    public String getTranslation() { return translation; }
    public void setTranslation(String translation) { this.translation = translation; }
}
