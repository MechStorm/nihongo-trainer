package com.example.nihongo_trainer.service.search;

import com.example.nihongo_trainer.entity.Word;
import com.example.nihongo_trainer.repository.WordRepository;
import com.example.nihongo_trainer.service.CurrentUserService;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Component;

import java.util.List;

@Component
public class WordSearchSource implements SearchSource {

    private final WordRepository wordRepository;
    private final CurrentUserService currentUserService;

    public WordSearchSource(WordRepository wordRepository, CurrentUserService currentUserService) {
        this.wordRepository = wordRepository;
        this.currentUserService = currentUserService;
    }

    @Override
    public String name() { return "words"; }

    @Override
    public List<SearchHit> search(String query, int limit) {
        if (query == null || query.isBlank()) return List.of();
        return wordRepository.searchWordsByOwner(currentUserService.current(), query, PageRequest.of(0, Math.max(1, limit)))
                .map(this::toHit)
                .getContent();
    }

    private SearchHit toHit(Word w) {
        String title = w.getJapanese() != null ? w.getJapanese() : "(no japanese)";
        String subtitle = (w.getRomaji() != null ? w.getRomaji() + " · " : "") +
                (w.getTranslation() != null ? w.getTranslation() : "");
        String snippet = w.getExample() != null ? w.getExample() : "";
        String url = "/api/words/words-list/edit/" + w.getId();
        return new SearchHit("words", title, subtitle, url, snippet);
    }
}
