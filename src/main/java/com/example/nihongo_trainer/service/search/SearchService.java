package com.example.nihongo_trainer.service.search;

import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

@Service
public class SearchService {

    public static final Set<String> KNOWN_TYPES = Set.of("all", "words", "grammar", "categories", "conversation", "stories", "tags");

    private static final int PER_SOURCE_LIMIT = 20;
    private static final int AUTOCOMPLETE_PER_SOURCE = 3;

    private final List<SearchSource> sources;

    public SearchService(List<SearchSource> sources) {
        this.sources = sources;
    }

    public Map<String, List<SearchHit>> search(String query, String type) {
        Map<String, List<SearchHit>> result = new LinkedHashMap<>();
        if (query == null || query.isBlank()) {
            for (SearchSource s : sources) result.put(s.name(), List.of());
            return result;
        }
        String filter = normalize(type);
        for (SearchSource s : sources) {
            if ("all".equals(filter) || s.name().equals(filter)) {
                result.put(s.name(), s.search(query, PER_SOURCE_LIMIT));
            } else {
                result.put(s.name(), List.of());
            }
        }
        return result;
    }

    public List<SearchHit> autocomplete(String query) {
        if (query == null || query.isBlank()) return List.of();
        List<SearchHit> flat = new ArrayList<>();
        for (SearchSource s : sources) {
            flat.addAll(s.search(query, AUTOCOMPLETE_PER_SOURCE));
        }
        return flat;
    }

    public List<String> sourceNames() {
        List<String> names = new ArrayList<>();
        for (SearchSource s : sources) names.add(s.name());
        return names;
    }

    private static String normalize(String t) {
        if (t == null) return "all";
        String s = t.trim().toLowerCase(Locale.ROOT);
        return KNOWN_TYPES.contains(s) ? s : "all";
    }
}
