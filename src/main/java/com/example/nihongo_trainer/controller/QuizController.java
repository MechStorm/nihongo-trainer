package com.example.nihongo_trainer.controller;

import com.example.nihongo_trainer.dto.QuizQuestionDto;
import com.example.nihongo_trainer.entity.ActivityType;
import com.example.nihongo_trainer.service.QuizService;
import com.example.nihongo_trainer.service.UserProgressService;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseBody;

import java.util.List;
import java.util.Locale;
import java.util.Map;

@Controller
@RequestMapping("/quiz")
public class QuizController {

    private final QuizService quizService;
    private final UserProgressService userProgressService;

    public QuizController(QuizService quizService, UserProgressService userProgressService) {
        this.quizService = quizService;
        this.userProgressService = userProgressService;
    }

    @GetMapping
    public String show(Model model) {
        model.addAttribute("quizLength", QuizService.DEFAULT_LENGTH);
        return "quiz";
    }

    @GetMapping("/start")
    @ResponseBody
    public List<QuizQuestionDto> start() {
        return quizService.generate(QuizService.DEFAULT_LENGTH);
    }

    @PostMapping("/answer")
    @ResponseBody
    public Map<String, Object> answer(@RequestBody AnswerRequest req) {
        boolean correct = req.correctAnswer != null && req.userAnswer != null
                && normalize(req.userAnswer).equals(normalize(req.correctAnswer));
        boolean perfectRound = req.isLast && req.correctSoFar + (correct ? 1 : 0) == req.total;
        userProgressService.recordQuizAnswer(correct, perfectRound, ActivityType.QUIZ);
        return Map.of(
                "correct", correct,
                "correctAnswer", req.correctAnswer == null ? "" : req.correctAnswer
        );
    }

    private static String normalize(String s) {
        return s.trim().toLowerCase(Locale.ROOT);
    }

    public record AnswerRequest(
            Long wordId,
            String userAnswer,
            String correctAnswer,
            int correctSoFar,
            int total,
            boolean isLast
    ) {}
}
