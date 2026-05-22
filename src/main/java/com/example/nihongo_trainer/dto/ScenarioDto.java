package com.example.nihongo_trainer.dto;

public class ScenarioDto {

    private String id;
    private String title;
    private String emoji;
    private int jlptLevel;
    private String description;
    private String systemPrompt;

    public ScenarioDto() {}

    public ScenarioDto(String id, String title, String emoji, int jlptLevel,
                       String description, String systemPrompt) {
        this.id = id;
        this.title = title;
        this.emoji = emoji;
        this.jlptLevel = jlptLevel;
        this.description = description;
        this.systemPrompt = systemPrompt;
    }

    public String getId() { return id; }
    public void setId(String id) { this.id = id; }
    public String getTitle() { return title; }
    public void setTitle(String title) { this.title = title; }
    public String getEmoji() { return emoji; }
    public void setEmoji(String emoji) { this.emoji = emoji; }
    public int getJlptLevel() { return jlptLevel; }
    public void setJlptLevel(int jlptLevel) { this.jlptLevel = jlptLevel; }
    public String getDescription() { return description; }
    public void setDescription(String description) { this.description = description; }
    public String getSystemPrompt() { return systemPrompt; }
    public void setSystemPrompt(String systemPrompt) { this.systemPrompt = systemPrompt; }
}
