package com.example.nihongo_trainer.service.search;

import com.example.nihongo_trainer.service.grammar.GrammarArticle;
import com.example.nihongo_trainer.service.grammar.GrammarService;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Locale;
import java.util.stream.Collectors;

@Component
public class GrammarSearchSource implements SearchSource {

    private final GrammarService grammarService;

    public GrammarSearchSource(GrammarService grammarService) {
        this.grammarService = grammarService;
    }

    @Override
    public String name() { return "grammar"; }

    @Override
    public List<SearchHit> search(String query, int limit) {
        if (query == null || query.isBlank()) return List.of();
        final String needle = query.toLowerCase(Locale.ROOT);
        return grammarService.all().stream()
                .filter(a -> matches(a, needle))
                .limit(Math.max(1, limit))
                .map(this::toHit)
                .collect(Collectors.toList());
    }

    private boolean matches(GrammarArticle a, String needle) {
        if (contains(a.title(), needle)) return true;
        if (contains(a.summary(), needle)) return true;
        if (contains(a.plainText(), needle)) return true;
        for (String tag : a.tags()) {
            if (contains(tag, needle)) return true;
        }
        return false;
    }

    private static boolean contains(String haystack, String needle) {
        return haystack != null && haystack.toLowerCase(Locale.ROOT).contains(needle);
    }

    private SearchHit toHit(GrammarArticle a) {
        String title = a.title();
        String subtitle = "JLPT " + a.levelUpper();
        String url = "/grammar/" + a.level() + "/" + a.slug();
        String snippet = a.summary() != null && !a.summary().isBlank()
                ? a.summary()
                : trimSnippet(a.plainText(), 140);
        return new SearchHit("grammar", title, subtitle, url, snippet);
    }

    private static String trimSnippet(String text, int max) {
        if (text == null) return "";
        if (text.length() <= max) return text;
        return text.substring(0, max).trim() + "…";
    }
}
