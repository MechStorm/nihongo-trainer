package com.example.nihongo_trainer.dto;

import java.util.Map;

public class QuizResultDto {
    private int correct;
    private int total;
    private Map<Long, Boolean> perQuestion;

    public QuizResultDto() {}

    public QuizResultDto(int correct, int total, Map<Long, Boolean> perQuestion) {
        this.correct = correct;
        this.total = total;
        this.perQuestion = perQuestion;
    }

    public int getCorrect() { return correct; }
    public void setCorrect(int correct) { this.correct = correct; }
    public int getTotal() { return total; }
    public void setTotal(int total) { this.total = total; }
    public Map<Long, Boolean> getPerQuestion() { return perQuestion; }
    public void setPerQuestion(Map<Long, Boolean> perQuestion) { this.perQuestion = perQuestion; }
}
