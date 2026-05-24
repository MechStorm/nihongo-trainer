package com.example.nihongo_trainer.service;

import com.example.nihongo_trainer.entity.AppUser;
import com.example.nihongo_trainer.entity.Tag;
import com.example.nihongo_trainer.repository.TagRepository;
import jakarta.transaction.Transactional;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;

import java.util.Arrays;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.stream.Collectors;

@Service
public class TagService {

    private final TagRepository tagRepository;
    private final CurrentUserService currentUserService;

    public TagService(TagRepository tagRepository, CurrentUserService currentUserService) {
        this.tagRepository = tagRepository;
        this.currentUserService = currentUserService;
    }

    public static String normalize(String raw) {
        if (raw == null) return null;
        String s = raw.trim();
        if (s.startsWith("#")) s = s.substring(1);
        s = s.trim().toLowerCase(Locale.ROOT);
        s = s.replaceAll("[,]+", "");
        s = s.replaceAll("\\s+", "-");
        if (s.length() > 64) s = s.substring(0, 64);
        return s.isEmpty() ? null : s;
    }

    @Transactional
    public Tag findOrCreate(String rawName) {
        String name = normalize(rawName);
        if (name == null) return null;
        return findOrCreateForOwner(currentUserService.current(), name);
    }

    @Transactional
    public Set<Tag> parseCsv(String csv) {
        if (csv == null || csv.isBlank()) return new HashSet<>();
        AppUser owner = currentUserService.current();
        return Arrays.stream(csv.split(","))
                .map(TagService::normalize)
                .filter(n -> n != null && !n.isBlank())
                .distinct()
                .map(n -> findOrCreateForOwner(owner, n))
                .collect(Collectors.toSet());
    }

    public List<String> autocomplete(String term, int limit) {
        if (term == null || term.isBlank()) return List.of();
        String normalized = term.trim().toLowerCase(Locale.ROOT);
        return tagRepository.findByOwnerAndNamePrefix(
                        currentUserService.current(), normalized, PageRequest.of(0, Math.max(1, limit)))
                .stream()
                .map(Tag::getName)
                .toList();
    }

    /** Owner-scoped get-or-create for an already-normalized tag name. */
    private Tag findOrCreateForOwner(AppUser owner, String normalizedName) {
        return tagRepository.findByOwnerAndNameIgnoreCase(owner, normalizedName)
                .orElseGet(() -> {
                    Tag t = new Tag(normalizedName);
                    t.setOwner(owner);
                    return tagRepository.save(t);
                });
    }
}
