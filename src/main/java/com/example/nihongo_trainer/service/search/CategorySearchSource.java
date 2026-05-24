package com.example.nihongo_trainer.service.search;

import com.example.nihongo_trainer.entity.Category;
import com.example.nihongo_trainer.repository.CategoryRepository;
import com.example.nihongo_trainer.service.CurrentUserService;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.stream.Collectors;

@Component
public class CategorySearchSource implements SearchSource {

    private final CategoryRepository categoryRepository;
    private final CurrentUserService currentUserService;

    public CategorySearchSource(CategoryRepository categoryRepository, CurrentUserService currentUserService) {
        this.categoryRepository = categoryRepository;
        this.currentUserService = currentUserService;
    }

    @Override
    public String name() { return "categories"; }

    @Override
    public List<SearchHit> search(String query, int limit) {
        if (query == null || query.isBlank()) return List.of();
        return categoryRepository.searchByOwnerAndNameOrDescription(currentUserService.current(), query).stream()
                .limit(Math.max(1, limit))
                .map(this::toHit)
                .collect(Collectors.toList());
    }

    private SearchHit toHit(Category c) {
        String title = c.getName() != null ? c.getName() : "(unnamed)";
        String subtitle = "Category";
        String snippet = c.getDescription() != null ? c.getDescription() : "";
        String url = "/api/words/words-list?categoryId=" + c.getId();
        return new SearchHit("categories", title, subtitle, url, snippet);
    }
}
