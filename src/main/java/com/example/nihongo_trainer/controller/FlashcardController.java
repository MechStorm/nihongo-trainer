package com.example.nihongo_trainer.controller;

import com.example.nihongo_trainer.dto.WordDto;
import com.example.nihongo_trainer.service.WordService;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@Controller
@RequestMapping("/flashcards")
public class FlashcardController {
    private final WordService wordService;
    private final ObjectMapper objectMapper;

    @Autowired
    public FlashcardController(WordService wordService, ObjectMapper objectMapper) {
        this.wordService = wordService;
        this.objectMapper = objectMapper;
    }

    @GetMapping
    public String showFlashcards(Model model) throws JsonProcessingException {
        List<WordDto> words = wordService.getDueForFlashcards();
        model.addAttribute("words", words);
        model.addAttribute("wordsJson", objectMapper.writeValueAsString(words));
        return "flashcard";
    }

    @PostMapping("/{id}/review")
    @ResponseBody
    public ResponseEntity<Map<String, Object>> reviewWord(
            @PathVariable Long id,
            @RequestParam("grade") int grade) {
        if (grade != 0 && grade != 3 && grade != 5) {
            return ResponseEntity.badRequest()
                    .body(Map.of("error", "grade must be 0, 3 or 5"));
        }
        var word = wordService.recordReview(id, grade);
        return ResponseEntity.ok(Map.of(
                "status", "ok",
                "intervalDays", word.getIntervalDays(),
                "nextReviewAt", word.getNextReviewAt().toString(),
                "easeFactor", word.getEaseFactor()));
    }
}
