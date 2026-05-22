package com.example.nihongo_trainer.utility;

import com.example.nihongo_trainer.dto.WordDto;
import com.example.nihongo_trainer.entity.Word;
import org.hibernate.Hibernate;

import java.time.ZoneId;
import java.util.List;

public class WordMapper {
    private static final ZoneId UTC = ZoneId.of("UTC");
    private static final ZoneId MOSCOW = ZoneId.of("Europe/Moscow");

    public static WordDto toDto(Word word) {
        WordDto dto = new WordDto();
        dto.setId(word.getId());
        dto.setJapanese(word.getJapanese());
        dto.setRomaji(word.getRomaji());
        dto.setTranslation(word.getTranslation());
        dto.setExample(word.getExample());
        dto.setExampleTranslation(word.getExampleTranslation());
        dto.setImagePath(word.getImagePath());
        dto.setLearned(word.isLearned());
        dto.setNeedsReview(word.isNeedsReview());
        dto.setDifficultyLevel(word.getDifficultyLevel());

        if (word.getCreatedAt() != null) {
            dto.setCreatedAt(word.getCreatedAt().atZone(UTC).withZoneSameInstant(MOSCOW).toLocalDateTime());
        }
        if (word.getUpdatedAt() != null) {
            dto.setUpdatedAt(word.getUpdatedAt().atZone(UTC).withZoneSameInstant(MOSCOW).toLocalDateTime());
        }

        if (word.getCategory() != null) {
            dto.setCategoryId(word.getCategory().getId());
            dto.setCategoryName(word.getCategory().getName());
        }

        if (Hibernate.isInitialized(word.getTags()) && !word.getTags().isEmpty()) {
            List<String> names = word.getTags().stream()
                    .map(t -> t.getName())
                    .sorted()
                    .toList();
            dto.setTagNames(names);
            dto.setTagsCsv(String.join(",", names));
        }

        return dto;
    }

    public static Word toEntity(WordDto dto) {
        Word word = new Word();
        word.setId(dto.getId());
        word.setJapanese(dto.getJapanese());
        word.setRomaji(dto.getRomaji());
        word.setTranslation(dto.getTranslation());
        word.setExample(dto.getExample());
        word.setExampleTranslation(dto.getExampleTranslation());
        word.setImagePath(dto.getImagePath());
        word.setLearned(dto.isLearned());
        word.setNeedsReview(dto.isNeedsReview());
        word.setDifficultyLevel(dto.getDifficultyLevel());
        return word;
    }
}
