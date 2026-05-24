package com.example.nihongo_trainer.config;

import com.example.nihongo_trainer.service.CurrentUserService;
import com.example.nihongo_trainer.service.UserProgressService;
import org.springframework.web.bind.annotation.ControllerAdvice;
import org.springframework.web.bind.annotation.ModelAttribute;

@ControllerAdvice
public class ThemeAdvice {

    public static final String DEFAULT_THEME = "sakura";

    private final UserProgressService progressService;
    private final CurrentUserService currentUserService;

    public ThemeAdvice(UserProgressService progressService, CurrentUserService currentUserService) {
        this.progressService = progressService;
        this.currentUserService = currentUserService;
    }

    @ModelAttribute("currentTheme")
    public String currentTheme() {
        // Anonymous requests (login/register, error pages) have no progress row —
        // getSingleton() → current() would throw. Fall back to the default theme.
        if (currentUserService.currentOptional().isEmpty()) {
            return DEFAULT_THEME;
        }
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
