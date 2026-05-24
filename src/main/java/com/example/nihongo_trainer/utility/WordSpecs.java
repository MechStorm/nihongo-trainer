package com.example.nihongo_trainer.utility;

import com.example.nihongo_trainer.entity.AppUser;
import com.example.nihongo_trainer.entity.Word;
import jakarta.persistence.criteria.Join;
import org.springframework.data.jpa.domain.Specification;

public final class WordSpecs {

    private WordSpecs() {}

    public static Specification<Word> byOwner(AppUser owner) {
        return (root, query, cb) ->
                cb.equal(root.get("owner"), owner);
    }

    public static Specification<Word> byCategory(Long categoryId) {
        return (root, query, cb) ->
                cb.equal(root.get("category").get("id"), categoryId);
    }

    public static Specification<Word> noCategory() {
        return (root, query, cb) ->
                cb.isNull(root.get("category"));
    }

    public static Specification<Word> byLevel(Integer level) {
        return (root, query, cb) ->
                cb.equal(root.get("difficultyLevel"), level);
    }

    public static Specification<Word> byTagName(String name) {
        return (root, query, cb) -> {
            query.distinct(true);
            Join<Object, Object> tags = root.join("tags");
            return cb.equal(cb.lower(tags.get("name")), name.toLowerCase(java.util.Locale.ROOT));
        };
    }
}
