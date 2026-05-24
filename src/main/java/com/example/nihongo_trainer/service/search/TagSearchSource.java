package com.example.nihongo_trainer.service.search;

import com.example.nihongo_trainer.repository.TagRepository;
import com.example.nihongo_trainer.service.CurrentUserService;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Locale;

@Component
public class TagSearchSource implements SearchSource {

    private final TagRepository tagRepository;
    private final CurrentUserService currentUserService;

    public TagSearchSource(TagRepository tagRepository, CurrentUserService currentUserService) {
        this.tagRepository = tagRepository;
        this.currentUserService = currentUserService;
    }

    @Override
    public String name() { return "tags"; }

    @Override
    public List<SearchHit> search(String query, int limit) {
        if (query == null || query.isBlank()) return List.of();
        String term = query.trim().toLowerCase(Locale.ROOT);
        return tagRepository.findByOwnerAndNamePrefix(currentUserService.current(), term, PageRequest.of(0, Math.max(1, limit)))
                .stream()
                .map(t -> new SearchHit(
                        "tags",
                        "#" + t.getName(),
                        "Tag",
                        "/api/words/words-list?tag=" + t.getName(),
                        ""))
                .toList();
    }
}
