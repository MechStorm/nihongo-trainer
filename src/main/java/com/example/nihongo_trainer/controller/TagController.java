package com.example.nihongo_trainer.controller;

import com.example.nihongo_trainer.service.TagService;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/tags")
public class TagController {

    private final TagService tagService;

    public TagController(TagService tagService) {
        this.tagService = tagService;
    }

    @GetMapping("/autocomplete")
    public List<String> autocomplete(@RequestParam String term,
                                     @RequestParam(defaultValue = "10") int limit) {
        return tagService.autocomplete(term, limit);
    }
}
