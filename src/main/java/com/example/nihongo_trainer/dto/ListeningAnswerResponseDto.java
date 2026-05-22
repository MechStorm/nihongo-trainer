package com.example.nihongo_trainer.dto;

public class ListeningAnswerResponseDto {
    private boolean correct;
    private String expected;
    private int streak;
    private int totalCorrect;

    public ListeningAnswerResponseDto() {}

    public ListeningAnswerResponseDto(boolean correct, String expected, int streak, int totalCorrect) {
        this.correct = correct;
        this.expected = expected;
        this.streak = streak;
        this.totalCorrect = totalCorrect;
    }

    public boolean isCorrect() { return correct; }
    public void setCorrect(boolean correct) { this.correct = correct; }
    public String getExpected() { return expected; }
    public void setExpected(String expected) { this.expected = expected; }
    public int getStreak() { return streak; }
    public void setStreak(int streak) { this.streak = streak; }
    public int getTotalCorrect() { return totalCorrect; }
    public void setTotalCorrect(int totalCorrect) { this.totalCorrect = totalCorrect; }
}
