package com.example.nihongo_trainer.controller;

import com.example.nihongo_trainer.dto.QuizResultDto;
import com.example.nihongo_trainer.dto.QuizSubmissionDto;
import com.example.nihongo_trainer.entity.Story;
import com.example.nihongo_trainer.entity.StoryQuestion;
import com.example.nihongo_trainer.service.StoryService;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@Controller
@RequestMapping("/stories")
public class StoryController {

    private static final List<String> TOPICS =
            List.of("work", "family", "school", "travel", "food", "shopping", "weather", "hobby");

    private final StoryService storyService;
    private final ObjectMapper objectMapper;

    public StoryController(StoryService storyService, ObjectMapper objectMapper) {
        this.storyService = storyService;
        this.objectMapper = objectMapper;
    }

    @GetMapping
    public String list(Model model) {
        model.addAttribute("stories", storyService.list());
        return "stories";
    }

    @GetMapping("/new")
    public String newForm(Model model) {
        model.addAttribute("topics", TOPICS);
        return "story-new";
    }

    @PostMapping("/generate")
    public String generate(@RequestParam String topic,
                           @RequestParam int level,
                           Model model) {
        try {
            Long id = storyService.generate(topic, level);
            return "redirect:/stories/" + id;
        } catch (ResponseStatusException e) {
            model.addAttribute("topics", TOPICS);
            model.addAttribute("errorMsg", e.getReason());
            model.addAttribute("selectedTopic", topic);
            model.addAttribute("selectedLevel", level);
            return "story-new";
        }
    }

    @GetMapping("/{id}")
    public String detail(@PathVariable Long id, Model model) {
        Story story = storyService.findOne(id);

        Map<Long, String> optionsJsonMap = new LinkedHashMap<>();
        for (StoryQuestion q : story.getQuestions()) {
            optionsJsonMap.put(q.getId(), q.getOptions());
        }

        String furiganaJson;
        try {
            furiganaJson = objectMapper.writeValueAsString(
                    story.getFurigana().stream()
                            .map(f -> Map.of("kanji", f.getKanji(), "reading", f.getReading()))
                            .toList()
            );
        } catch (JsonProcessingException e) {
            furiganaJson = "[]";
        }

        model.addAttribute("story", story);
        model.addAttribute("optionsJsonMap", optionsJsonMap);
        model.addAttribute("furiganaJson", furiganaJson);
        model.addAttribute("topics", TOPICS);
        return "story";
    }

    @PostMapping("/{id}/quiz")
    @ResponseBody
    public QuizResultDto submitQuiz(@PathVariable Long id,
                                    @RequestBody QuizSubmissionDto submission) {
        return storyService.submitQuiz(id, submission);
    }

    @PostMapping("/vocab/{vocabId}/add")
    @ResponseBody
    public ResponseEntity<Map<String, Object>> addVocab(@PathVariable Long vocabId) {
        Long wordId = storyService.addVocabToDictionary(vocabId);
        Map<String, Object> body = new LinkedHashMap<>();
        body.put("ok", wordId != null);
        body.put("wordId", wordId);
        return ResponseEntity.ok(body);
    }

    @PostMapping("/{id}/delete")
    public String delete(@PathVariable Long id) {
        storyService.deleteStory(id);
        return "redirect:/stories";
    }

    @PostMapping("/{id}/regenerate")
    public String regenerate(@PathVariable Long id,
                             @RequestParam String topic,
                             @RequestParam int level,
                             org.springframework.web.servlet.mvc.support.RedirectAttributes ra) {
        try {
            Long newId = storyService.regenerate(id, topic, level);
            return "redirect:/stories/" + newId;
        } catch (ResponseStatusException e) {
            ra.addFlashAttribute("errorMsg", e.getReason());
            return "redirect:/stories/" + id;
        }
    }
}
