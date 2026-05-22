package com.example.nihongo_trainer.dto;

import java.util.List;

public class ListeningQuestionDto {
    private Long wordId;
    private String mode;
    private String audioText;
    private String correctAnswer;
    private List<String> options;

    public ListeningQuestionDto() {}

    public ListeningQuestionDto(Long wordId, String mode, String audioText,
                                String correctAnswer, List<String> options) {
        this.wordId = wordId;
        this.mode = mode;
        this.audioText = audioText;
        this.correctAnswer = correctAnswer;
        this.options = options;
    }

    public Long getWordId() { return wordId; }
    public void setWordId(Long wordId) { this.wordId = wordId; }
    public String getMode() { return mode; }
    public void setMode(String mode) { this.mode = mode; }
    public String getAudioText() { return audioText; }
    public void setAudioText(String audioText) { this.audioText = audioText; }
    public String getCorrectAnswer() { return correctAnswer; }
    public void setCorrectAnswer(String correctAnswer) { this.correctAnswer = correctAnswer; }
    public List<String> getOptions() { return options; }
    public void setOptions(List<String> options) { this.options = options; }
}
