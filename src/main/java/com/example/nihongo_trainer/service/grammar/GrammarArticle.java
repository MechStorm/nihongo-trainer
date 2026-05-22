package com.example.nihongo_trainer.service.grammar;

import java.util.List;

public record GrammarArticle(
        String slug,
        String level,
        String title,
        String summary,
        int order,
        List<String> tags,
        String html,
        String plainText
) {
    public String levelUpper() {
        return level == null ? "" : level.toUpperCase();
    }
}
