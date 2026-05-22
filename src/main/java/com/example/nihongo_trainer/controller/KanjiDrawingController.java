package com.example.nihongo_trainer.controller;

import com.example.nihongo_trainer.dto.KanjiViewDto;
import com.example.nihongo_trainer.entity.Kanji;
import com.example.nihongo_trainer.entity.UserProgress;
import com.example.nihongo_trainer.repository.WordRepository;
import com.example.nihongo_trainer.service.KanjiService;
import com.example.nihongo_trainer.service.UserProgressService;
import com.example.nihongo_trainer.utility.PaginationUtil;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.Optional;

@Controller
@RequestMapping("/kanji-draw")
public class KanjiDrawingController {

    private static final double IOU_THRESHOLD = 0.50;
    private static final int DEFAULT_LEVEL = 5;
    private static final int PAGE_SIZE = 60;
    private static final List<Integer> LEVELS = List.of(5, 4, 3, 2, 1);

    private final WordRepository wordRepo;
    private final KanjiService kanjiService;
    private final UserProgressService progressService;

    public KanjiDrawingController(WordRepository wordRepo,
                                  KanjiService kanjiService,
                                  UserProgressService progressService) {
        this.wordRepo = wordRepo;
        this.kanjiService = kanjiService;
        this.progressService = progressService;
    }

    @GetMapping
    public String show(@RequestParam(required = false) Long wordId,
                       @RequestParam(required = false) Long kanjiId,
                       @RequestParam(required = false) String level,
                       @RequestParam(required = false) Boolean random,
                       @RequestParam(required = false, defaultValue = "1") int page,
                       Model model) {

        if (Boolean.TRUE.equals(random)) {
            int lvl = resolveLevel(level);
            List<Kanji> list = kanjiService.listByLevel(lvl);
            if (!list.isEmpty()) {
                List<Kanji> shuffled = new ArrayList<>(list);
                Collections.shuffle(shuffled);
                return "redirect:/kanji-draw?kanjiId=" + shuffled.get(0).getId();
            }
        }

        if (kanjiId != null) {
            Optional<Kanji> kOpt = kanjiService.findById(kanjiId)
                    .filter(k -> k.getCharacter() != null && k.getCharacter().length() == 1);
            if (kOpt.isPresent()) {
                Kanji k = kOpt.get();
                model.addAttribute("mode", "trainer");
                model.addAttribute("kanji", KanjiViewDto.fromKanji(k));
                model.addAttribute("kanjiSource", "kanji");
                kanjiService.findNeighbors(kanjiId)
                        .ifPresent(n -> model.addAttribute("neighbors", n));
                model.addAttribute("levels", LEVELS);
                return "kanji-draw";
            }
        }

        if (wordId != null) {
            Optional<KanjiViewDto> dto = wordRepo.findById(wordId)
                    .filter(w -> w.getJapanese() != null && w.getJapanese().length() == 1)
                    .map(KanjiViewDto::fromWord);
            if (dto.isPresent()) {
                model.addAttribute("mode", "trainer");
                model.addAttribute("kanji", dto.get());
                model.addAttribute("kanjiSource", "word");
                return "kanji-draw";
            }
        }

        int lvl = resolveLevel(level);
        List<Kanji> all = kanjiService.listByLevel(lvl);
        PaginationUtil.apply(model, all, page, PAGE_SIZE, "kanjiList");
        model.addAttribute("mode", "hub");
        model.addAttribute("levels", LEVELS);
        model.addAttribute("currentLevel", lvl);
        model.addAttribute("currentLevelSlug", KanjiService.levelSlug(lvl));
        model.addAttribute("paginationBase", "/kanji-draw?level=" + KanjiService.levelSlug(lvl));
        return "kanji-draw";
    }

    private int resolveLevel(String slug) {
        Integer parsed = KanjiService.parseLevelSlug(slug);
        return parsed != null ? parsed : DEFAULT_LEVEL;
    }

    public record DoneRequest(Double score, Long kanjiId) {}

    @PostMapping("/done")
    @ResponseBody
    public Map<String, Object> done(@RequestBody(required = false) DoneRequest req) {
        double score = (req != null && req.score() != null) ? req.score() : 0.0;
        boolean awarded = score >= IOU_THRESHOLD;
        UserProgress p = awarded
                ? progressService.recordKanjiDrawn()
                : progressService.getSingleton();

        int timesDrawn = 0;
        if (awarded && req != null && req.kanjiId() != null) {
            timesDrawn = kanjiService.recordSuccessfulDraw(req.kanjiId(), score)
                    .map(k -> k.getTimesDrawn() == null ? 0 : k.getTimesDrawn())
                    .orElse(0);
        }

        return Map.of(
                "status", awarded ? "ok" : "low_score",
                "awarded", awarded,
                "score", score,
                "kanjiDrawn", p.getKanjiDrawn(),
                "kanjiTimesDrawn", timesDrawn,
                "xp", p.getXp(),
                "level", p.getLevel()
        );
    }
}
