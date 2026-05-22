package com.example.nihongo_trainer.dto;

import java.util.List;

public record QuizQuestionDto(
        Long wordId,
        String direction,
        String prompt,
        String correctAnswer,
        List<String> options
) {}
