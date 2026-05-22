package com.example.nihongo_trainer.dto;

import java.util.List;

public class GeneratedStoryDto {
    private String title;
    private String body;
    private String topic;
    private int level;
    private List<GeneratedVocabDto> vocabulary;
    private List<GeneratedQuestionDto> questions;
    private List<GeneratedFuriganaDto> furigana;

    public GeneratedStoryDto() {}

    public String getTitle() { return title; }
    public void setTitle(String title) { this.title = title; }
    public String getBody() { return body; }
    public void setBody(String body) { this.body = body; }
    public String getTopic() { return topic; }
    public void setTopic(String topic) { this.topic = topic; }
    public int getLevel() { return level; }
    public void setLevel(int level) { this.level = level; }
    public List<GeneratedVocabDto> getVocabulary() { return vocabulary; }
    public void setVocabulary(List<GeneratedVocabDto> vocabulary) { this.vocabulary = vocabulary; }
    public List<GeneratedQuestionDto> getQuestions() { return questions; }
    public void setQuestions(List<GeneratedQuestionDto> questions) { this.questions = questions; }
    public List<GeneratedFuriganaDto> getFurigana() { return furigana; }
    public void setFurigana(List<GeneratedFuriganaDto> furigana) { this.furigana = furigana; }
}
