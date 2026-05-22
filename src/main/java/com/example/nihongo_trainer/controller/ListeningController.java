package com.example.nihongo_trainer.controller;

import com.example.nihongo_trainer.dto.ListeningAnswerResponseDto;
import com.example.nihongo_trainer.dto.ListeningQuestionDto;
import com.example.nihongo_trainer.service.ListeningService;
import com.example.nihongo_trainer.service.WordService;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;

@Controller
@RequestMapping("/listening")
public class ListeningController {

    private final ListeningService listeningService;
    private final WordService wordService;

    public ListeningController(ListeningService listeningService, WordService wordService) {
        this.listeningService = listeningService;
        this.wordService = wordService;
    }

    @GetMapping
    public String show(Model model) {
        int wordCount = wordService.getAllWords().size();
        model.addAttribute("wordCount", wordCount);
        return "listening";
    }

    @GetMapping("/question")
    @ResponseBody
    public ListeningQuestionDto nextQuestion(@RequestParam(value = "mode", defaultValue = "WORD_MC") String mode) {
        return listeningService.nextQuestion(mode);
    }

    @PostMapping("/answer")
    @ResponseBody
    public ListeningAnswerResponseDto submitAnswer(@RequestBody AnswerRequest request) {
        return listeningService.checkAnswer(request.wordId(), request.mode(), request.answer());
    }

    public record AnswerRequest(Long wordId, String mode, String answer) {}
}
