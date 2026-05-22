package com.example.nihongo_trainer.service.grammar;

import jakarta.annotation.PostConstruct;
import org.commonmark.ext.front.matter.YamlFrontMatterExtension;
import org.commonmark.ext.front.matter.YamlFrontMatterVisitor;
import org.commonmark.node.Node;
import org.commonmark.parser.Parser;
import org.commonmark.renderer.html.HtmlRenderer;
import org.springframework.core.io.Resource;
import org.springframework.core.io.support.PathMatchingResourcePatternResolver;
import org.springframework.stereotype.Service;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.stream.Collectors;

@Service
public class GrammarService {

    public static final List<String> LEVELS = List.of("n5", "n4", "n3", "n2", "n1");

    private static final List<org.commonmark.Extension> EXTENSIONS = List.of(YamlFrontMatterExtension.create());
    private static final Parser PARSER = Parser.builder().extensions(EXTENSIONS).build();
    private static final HtmlRenderer RENDERER = HtmlRenderer.builder()
            .extensions(EXTENSIONS)
            .escapeHtml(true)
            .sanitizeUrls(true)
            .build();

    private final Map<String, Map<String, GrammarArticle>> byLevel = new LinkedHashMap<>();
    private final List<GrammarArticle> flat = new ArrayList<>();

    @PostConstruct
    public void load() throws IOException {
        var resolver = new PathMatchingResourcePatternResolver(getClass().getClassLoader());
        Resource[] resources = resolver.getResources("classpath:grammar/**/*.md");

        Map<String, List<GrammarArticle>> draft = new LinkedHashMap<>();
        for (String lvl : LEVELS) draft.put(lvl, new ArrayList<>());

        for (Resource resource : resources) {
            GrammarArticle article = parse(resource);
            if (article == null) continue;
            if (!LEVELS.contains(article.level())) continue;
            draft.get(article.level()).add(article);
        }

        for (String lvl : LEVELS) {
            List<GrammarArticle> list = draft.get(lvl);
            list.sort(Comparator.comparingInt(GrammarArticle::order)
                    .thenComparing(GrammarArticle::title, String.CASE_INSENSITIVE_ORDER));
            Map<String, GrammarArticle> bySlug = new LinkedHashMap<>();
            for (GrammarArticle a : list) {
                bySlug.put(a.slug(), a);
                flat.add(a);
            }
            byLevel.put(lvl, bySlug);
        }
    }

    public List<String> levels() {
        return LEVELS;
    }

    public List<GrammarArticle> byLevel(String level) {
        Map<String, GrammarArticle> map = byLevel.get(normalize(level));
        if (map == null) return Collections.emptyList();
        return new ArrayList<>(map.values());
    }

    public Optional<GrammarArticle> find(String level, String slug) {
        Map<String, GrammarArticle> map = byLevel.get(normalize(level));
        if (map == null) return Optional.empty();
        return Optional.ofNullable(map.get(slug));
    }

    public List<GrammarArticle> all() {
        return Collections.unmodifiableList(flat);
    }

    public boolean isLevel(String candidate) {
        return candidate != null && LEVELS.contains(candidate.toLowerCase());
    }

    private static String normalize(String level) {
        return level == null ? "" : level.toLowerCase();
    }

    private GrammarArticle parse(Resource resource) throws IOException {
        String body;
        try (var in = resource.getInputStream();
             var reader = new BufferedReader(new InputStreamReader(in, StandardCharsets.UTF_8))) {
            body = reader.lines().collect(Collectors.joining("\n"));
        }

        String level = extractLevelFromPath(resource);
        String slug = extractSlugFromFilename(resource);
        if (level == null || slug == null) return null;

        Node document = PARSER.parse(body);
        YamlFrontMatterVisitor visitor = new YamlFrontMatterVisitor();
        document.accept(visitor);
        Map<String, List<String>> meta = visitor.getData();

        String title = firstOr(meta.get("title"), slug);
        String summary = firstOr(meta.get("summary"), "");
        int order = parseIntSafe(firstOr(meta.get("order"), "9999"), 9999);
        List<String> tags = meta.getOrDefault("tags", List.of());

        String html = RENDERER.render(document);
        String plain = body
                .replaceAll("(?ms)^---.*?^---\\s*", "")
                .replaceAll("[#*`_>\\[\\]()]", " ")
                .replaceAll("\\s+", " ")
                .trim();

        return new GrammarArticle(slug, level, title, summary, order, tags, html, plain);
    }

    private static String firstOr(List<String> values, String fallback) {
        if (values == null || values.isEmpty()) return fallback;
        return values.get(0);
    }

    private static int parseIntSafe(String s, int fallback) {
        try { return Integer.parseInt(s.trim()); } catch (Exception e) { return fallback; }
    }

    private static String extractLevelFromPath(Resource resource) {
        try {
            String uri = resource.getURI().toString().replace('\\', '/');
            // Expect …/grammar/<level>/<file>.md
            int idx = uri.indexOf("/grammar/");
            if (idx < 0) return null;
            String tail = uri.substring(idx + "/grammar/".length());
            int slash = tail.indexOf('/');
            if (slash <= 0) return null;
            return tail.substring(0, slash).toLowerCase();
        } catch (IOException e) {
            return null;
        }
    }

    private static String extractSlugFromFilename(Resource resource) {
        String name = resource.getFilename();
        if (name == null) return null;
        if (!name.toLowerCase().endsWith(".md")) return null;
        return name.substring(0, name.length() - 3).toLowerCase();
    }
}
