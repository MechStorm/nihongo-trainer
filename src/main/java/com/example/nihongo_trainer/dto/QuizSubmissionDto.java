package com.example.nihongo_trainer.dto;

import java.util.Map;

public class QuizSubmissionDto {
    private Map<Long, String> answers;

    public QuizSubmissionDto() {}

    public Map<Long, String> getAnswers() { return answers; }
    public void setAnswers(Map<Long, String> answers) { this.answers = answers; }
}
