package com.example.nihongo_trainer.repository;

import com.example.nihongo_trainer.entity.StoryVocab;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface StoryVocabRepository extends JpaRepository<StoryVocab, Long> {

    List<StoryVocab> findByJapaneseContainingIgnoreCaseOrTranslationContainingIgnoreCase(
            String japanese, String translation, Pageable pageable);
}
