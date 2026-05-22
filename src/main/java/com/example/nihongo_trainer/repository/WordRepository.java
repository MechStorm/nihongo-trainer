package com.example.nihongo_trainer.repository;

import com.example.nihongo_trainer.entity.Word;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

@Repository
public interface WordRepository extends JpaRepository<Word, Long>, JpaSpecificationExecutor<Word> {

    @EntityGraph(attributePaths = "category")
    List<Word> findByNextReviewAtLessThanEqualOrderByNextReviewAtAsc(LocalDateTime cutoff);


    @EntityGraph(attributePaths = "category")
    @Query("SELECT w FROM Word w WHERE " +
            "LOWER(w.japanese) LIKE LOWER(CONCAT('%', :query, '%')) OR " +
            "LOWER(w.translation) LIKE LOWER(CONCAT('%', :query, '%')) OR " +
            "LOWER(w.example) LIKE LOWER(CONCAT('%', :query, '%'))")
    Page<Word> searchWords(@Param("query") String query, Pageable pageable);

    @EntityGraph(attributePaths = "category")
    @Query("SELECT w FROM Word w WHERE " +
            "LOWER(w.japanese) LIKE LOWER(CONCAT(:term, '%')) " +
            "OR LOWER(w.translation) LIKE LOWER(CONCAT(:term, '%')) " +
            "OR LOWER(w.example) LIKE LOWER(CONCAT(:term, '%'))")
    List<Word> findWordByTerm(@Param("term") String term);

    @EntityGraph(attributePaths = "category")
    Page<Word> findByCategoryId(Long categoryId, Pageable pageable);

    @EntityGraph(attributePaths = "category")
    Page<Word> findByCategoryIsNull(Pageable pageable);

    @Override
    @EntityGraph(attributePaths = "category")
    Page<Word> findAll(Pageable pageable);

    @Override
    @EntityGraph(attributePaths = "category")
    Page<Word> findAll(Specification<Word> spec, Pageable pageable);

    @Override
    @EntityGraph(attributePaths = "category")
    List<Word> findAll();

    @Query(value = "SELECT * FROM word ORDER BY RANDOM() LIMIT 1", nativeQuery = true)
    Optional<Word> findRandom();

    @Query(value = "SELECT * FROM word WHERE CHAR_LENGTH(japanese) = 1 ORDER BY RANDOM() LIMIT 1", nativeQuery = true)
    Optional<Word> findRandomSingleKanji();

    @EntityGraph(attributePaths = "category")
    Page<Word> findByDifficultyLevel(Integer difficultyLevel, Pageable pageable);

    @EntityGraph(attributePaths = "category")
    Page<Word> findByCategoryIdAndDifficultyLevel(Long categoryId, Integer difficultyLevel, Pageable pageable);

    @EntityGraph(attributePaths = "category")
    Page<Word> findByCategoryIsNullAndDifficultyLevel(Integer difficultyLevel, Pageable pageable);

    Optional<Word> findFirstByJapanese(String japanese);
}
