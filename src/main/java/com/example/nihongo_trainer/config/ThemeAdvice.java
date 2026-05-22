package com.example.nihongo_trainer.config;

import com.example.nihongo_trainer.service.UserProgressService;
import org.springframework.web.bind.annotation.ControllerAdvice;
import org.springframework.web.bind.annotation.ModelAttribute;

@ControllerAdvice
public class ThemeAdvice {

    public static final String DEFAULT_THEME = "sakura";

    private final UserProgressService progressService;

    public ThemeAdvice(UserProgressService progressService) {
        this.progressService = progressService;
    }

    @ModelAttribute("currentTheme")
    public String currentTheme() {
        String theme = progressService.getSingleton().getPreferredTheme();
        if (theme == null || theme.isBlank() || "standard".equals(theme)) {
            return DEFAULT_THEME;
        }
        return switch (theme) {
            case "sakura", "dark", "light" -> theme;
            default -> DEFAULT_THEME;
        };
    }
}
