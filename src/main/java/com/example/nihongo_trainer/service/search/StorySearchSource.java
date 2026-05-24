package com.example.nihongo_trainer.service.search;

import com.example.nihongo_trainer.entity.AppUser;
import com.example.nihongo_trainer.entity.Story;
import com.example.nihongo_trainer.entity.StoryVocab;
import com.example.nihongo_trainer.repository.StoryRepository;
import com.example.nihongo_trainer.repository.StoryVocabRepository;
import com.example.nihongo_trainer.service.CurrentUserService;
import jakarta.transaction.Transactional;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@Component
public class StorySearchSource implements SearchSource {

    private final StoryRepository storyRepository;
    private final StoryVocabRepository storyVocabRepository;
    private final CurrentUserService currentUserService;

    public StorySearchSource(StoryRepository storyRepository,
                              StoryVocabRepository storyVocabRepository,
                              CurrentUserService currentUserService) {
        this.storyRepository = storyRepository;
        this.storyVocabRepository = storyVocabRepository;
        this.currentUserService = currentUserService;
    }

    @Override
    public String name() { return "stories"; }

    @Override
    @Transactional
    public List<SearchHit> search(String query, int limit) {
        AppUser owner = currentUserService.current();
        Map<Long, SearchHit> seen = new LinkedHashMap<>();

        List<Story> byText = storyRepository
                .findByOwnerAndTitleContainingIgnoreCaseOrOwnerAndBodyContainingIgnoreCase(
                        owner, query, owner, query, PageRequest.of(0, limit));
        for (Story s : byText) {
            if (!seen.containsKey(s.getId())) {
                seen.put(s.getId(), toHit(s, snippet(s.getBody())));
            }
        }

        if (seen.size() < limit) {
            // StoryVocab has no owner-aware finder; filter by parent story owner in Java.
            List<StoryVocab> byVocab = storyVocabRepository
                    .findByJapaneseContainingIgnoreCaseOrTranslationContainingIgnoreCase(
                            query, query, PageRequest.of(0, limit));
            for (StoryVocab v : byVocab) {
                Story s = v.getStory();
                if (s == null || s.getOwner() == null
                        || !s.getOwner().getId().equals(owner.getId())) {
                    continue;
                }
                if (!seen.containsKey(s.getId())) {
                    String snip = v.getJapanese() + " — " + v.getTranslation();
                    seen.put(s.getId(), toHit(s, snip));
                }
                if (seen.size() >= limit) break;
            }
        }

        return new ArrayList<>(seen.values());
    }

    private SearchHit toHit(Story s, String snip) {
        String jlpt = s.getDifficultyLevel() == 1 ? "N5"
                : (s.getDifficultyLevel() == 2 ? "N4" : "N3");
        return new SearchHit("stories", s.getTitle(), jlpt, "/stories/" + s.getId(), snip);
    }

    private String snippet(String body) {
        if (body == null) return "";
        String t = body.trim();
        return t.length() > 120 ? t.substring(0, 120) + "…" : t;
    }
}
