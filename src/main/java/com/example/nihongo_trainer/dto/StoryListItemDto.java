package com.example.nihongo_trainer.dto;

import java.time.LocalDateTime;

public class StoryListItemDto {
    private Long id;
    private String title;
    private String topic;
    private int level;
    private LocalDateTime generatedAt;

    public StoryListItemDto() {}

    public StoryListItemDto(Long id, String title, String topic, int level, LocalDateTime generatedAt) {
        this.id = id;
        this.title = title;
        this.topic = topic;
        this.level = level;
        this.generatedAt = generatedAt;
    }

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    public String getTitle() { return title; }
    public void setTitle(String title) { this.title = title; }
    public String getTopic() { return topic; }
    public void setTopic(String topic) { this.topic = topic; }
    public int getLevel() { return level; }
    public void setLevel(int level) { this.level = level; }
    public LocalDateTime getGeneratedAt() { return generatedAt; }
    public void setGeneratedAt(LocalDateTime generatedAt) { this.generatedAt = generatedAt; }
}
