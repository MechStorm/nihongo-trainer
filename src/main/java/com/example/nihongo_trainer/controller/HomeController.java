package com.example.nihongo_trainer.controller;

import com.example.nihongo_trainer.entity.UserProgress;
import com.example.nihongo_trainer.service.ExternalWordService;
import com.example.nihongo_trainer.service.UserProgressService;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.ResponseBody;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.util.Map;

@Controller
public class HomeController {
    private final ExternalWordService externalWordService;
    private final UserProgressService userProgressService;

    public HomeController(ExternalWordService externalWordService,
                          UserProgressService userProgressService) {
        this.externalWordService = externalWordService;
        this.userProgressService = userProgressService;
    }

    @GetMapping("/")
    public String home(Model model) {
        externalWordService.getWordOfDay().ifPresent(w -> {
            model.addAttribute("wordOfDay", w);
            model.addAttribute("wordOfDayAlreadyAdded", externalWordService.alreadyInDictionary(w));
        });
        UserProgress p = userProgressService.getSingleton();
        int dailyXp = UserProgressService.dailyXpToday(p, UserProgressService.today());
        int dailyGoal = UserProgressService.dailyGoalOf(p);
        int dailyPercent = Math.min(100, (int) Math.round(dailyXp * 100.0 / Math.max(1, dailyGoal)));
        model.addAttribute("progressStreak", p.getStreakDays() == null ? 0 : p.getStreakDays());
        model.addAttribute("progressLevel", p.getLevel() == null ? 1 : p.getLevel());
        model.addAttribute("progressActive",
                (p.getCardsReviewed() != null && p.getCardsReviewed() > 0)
                || (p.getStreakDays() != null && p.getStreakDays() > 0));
        model.addAttribute("dailyXp", dailyXp);
        model.addAttribute("dailyGoal", dailyGoal);
        model.addAttribute("dailyPercent", dailyPercent);
        model.addAttribute("dailyDone", dailyXp >= dailyGoal);
        return "index";
    }

    @PostMapping("/wotd/{id}/add")
    public String addWordOfDay(@PathVariable Long id, RedirectAttributes redirect) {
        try {
            externalWordService.addToUserDictionary(id);
            redirect.addFlashAttribute("flashSuccess", "Added to your dictionary");
        } catch (RuntimeException e) {
            redirect.addFlashAttribute("flashError", e.getMessage());
        }
        return "redirect:/";
    }

    @PostMapping(value = "/wotd/{id}/add", produces = MediaType.APPLICATION_JSON_VALUE)
    @ResponseBody
    public Map<String, Object> addWordOfDayJson(@PathVariable Long id) {
        try {
            externalWordService.addToUserDictionary(id);
            return Map.of("ok", true, "message", "Added to your dictionary");
        } catch (RuntimeException e) {
            return Map.of("ok", false, "message", e.getMessage());
        }
    }
}
