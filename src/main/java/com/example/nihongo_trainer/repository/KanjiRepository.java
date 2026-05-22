package com.example.nihongo_trainer.repository;

import com.example.nihongo_trainer.entity.Kanji;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

import java.util.List;
import java.util.Optional;

public interface KanjiRepository extends JpaRepository<Kanji, Long> {

    Optional<Kanji> findByCharacter(String character);

    List<Kanji> findByJlptLevelOrderByStrokeCountAscCharacterAsc(Integer jlptLevel);

    @Query("SELECT k FROM Kanji k WHERE k.jlptLevel = :level ORDER BY COALESCE(k.frequency, 9999) ASC, k.character ASC")
    List<Kanji> findByJlptLevelByFrequency(Integer level);

    long countByJlptLevel(Integer jlptLevel);
}
