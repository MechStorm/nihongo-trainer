package com.example.nihongo_trainer.controller;

import com.example.nihongo_trainer.service.grammar.GrammarArticle;
import com.example.nihongo_trainer.service.grammar.GrammarService;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.server.ResponseStatusException;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@Controller
@RequestMapping("/grammar")
public class GrammarController {

    private final GrammarService grammarService;

    public GrammarController(GrammarService grammarService) {
        this.grammarService = grammarService;
    }

    @GetMapping
    public String index(Model model) {
        Map<String, List<GrammarArticle>> grouped = new LinkedHashMap<>();
        for (String level : grammarService.levels()) {
            grouped.put(level, grammarService.byLevel(level));
        }
        model.addAttribute("levels", grammarService.levels());
        model.addAttribute("grouped", grouped);
        return "grammar-index";
    }

    @GetMapping("/{level}")
    public String level(@PathVariable String level, Model model) {
        if (!grammarService.isLevel(level)) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Unknown JLPT level");
        }
        String lvl = level.toLowerCase();
        model.addAttribute("level", lvl);
        model.addAttribute("levelUpper", lvl.toUpperCase());
        model.addAttribute("articles", grammarService.byLevel(lvl));
        return "grammar-level";
    }

    @GetMapping("/{level}/{slug}")
    public String article(@PathVariable String level, @PathVariable String slug, Model model) {
        if (!grammarService.isLevel(level)) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Unknown JLPT level");
        }
        GrammarArticle article = grammarService.find(level.toLowerCase(), slug.toLowerCase())
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Article not found"));
        model.addAttribute("article", article);
        model.addAttribute("level", level.toLowerCase());
        model.addAttribute("levelUpper", level.toUpperCase());
        return "grammar-article";
    }
}
