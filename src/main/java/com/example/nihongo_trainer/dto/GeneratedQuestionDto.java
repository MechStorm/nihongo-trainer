package com.example.nihongo_trainer.dto;

import java.util.List;

public class GeneratedQuestionDto {
    private String question;
    private List<String> options;
    private String correct;

    public GeneratedQuestionDto() {}

    public String getQuestion() { return question; }
    public void setQuestion(String question) { this.question = question; }
    public List<String> getOptions() { return options; }
    public void setOptions(List<String> options) { this.options = options; }
    public String getCorrect() { return correct; }
    public void setCorrect(String correct) { this.correct = correct; }
}
