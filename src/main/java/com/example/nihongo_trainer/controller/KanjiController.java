package com.example.nihongo_trainer.controller;

import com.example.nihongo_trainer.entity.Kanji;
import com.example.nihongo_trainer.service.KanjiService;
import com.example.nihongo_trainer.utility.PaginationUtil;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@Controller
@RequestMapping("/kanji")
public class KanjiController {

    private static final List<Integer> LEVELS = List.of(5, 4, 3, 2, 1);
    static final int PAGE_SIZE = 60;

    private final KanjiService service;

    public KanjiController(KanjiService service) {
        this.service = service;
    }

    @GetMapping
    public String index() {
        return "redirect:/kanji/n5";
    }

    @GetMapping("/{level}")
    public String byLevel(@PathVariable String level,
                          @RequestParam(required = false, defaultValue = "1") int page,
                          Model model) {
        Integer n = KanjiService.parseLevelSlug(level);
        if (n == null) {
            return "redirect:/kanji/n5";
        }
        List<Kanji> all = service.listByLevel(n);
        PaginationUtil.apply(model, all, page, PAGE_SIZE, "kanji");
        model.addAttribute("currentLevel", n);
        model.addAttribute("levels", LEVELS);
        model.addAttribute("paginationBase", "/kanji/" + KanjiService.levelSlug(n));
        return "kanji-list";
    }

    @PostMapping(value = "/{id}/add-to-dict", produces = MediaType.APPLICATION_JSON_VALUE)
    @ResponseBody
    public Map<String, Object> addToDictionary(@PathVariable Long id) {
        KanjiService.AddToDictResult res = service.addToUserDictionary(id);
        Map<String, Object> body = new LinkedHashMap<>();
        body.put("ok", true);
        body.put("wordId", res.wordId());
        body.put("alreadyExisted", res.alreadyExisted());
        return body;
    }
}
