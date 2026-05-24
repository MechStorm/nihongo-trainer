package com.example.nihongo_trainer.repository;

import com.example.nihongo_trainer.entity.AppUser;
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

    @Override
    @EntityGraph(attributePaths = "category")
    Page<Word> findAll(Specification<Word> spec, Pageable pageable);

    // ===== owner-aware =====

    @EntityGraph(attributePaths = "category")
    Page<Word> findAllByOwner(AppUser owner, Pageable pageable);

    @EntityGraph(attributePaths = "category")
    List<Word> findAllByOwner(AppUser owner);

    @EntityGraph(attributePaths = "category")
    Optional<Word> findByOwnerAndId(AppUser owner, Long id);

    @EntityGraph(attributePaths = "category")
    List<Word> findByOwnerAndNextReviewAtLessThanEqualOrderByNextReviewAtAsc(AppUser owner, LocalDateTime cutoff);

    @EntityGraph(attributePaths = "category")
    Page<Word> findByOwnerAndCategoryId(AppUser owner, Long categoryId, Pageable pageable);

    @EntityGraph(attributePaths = "category")
    Page<Word> findByOwnerAndCategoryIsNull(AppUser owner, Pageable pageable);

    @EntityGraph(attributePaths = "category")
    Page<Word> findByOwnerAndDifficultyLevel(AppUser owner, Integer difficultyLevel, Pageable pageable);

    @EntityGraph(attributePaths = "category")
    Page<Word> findByOwnerAndCategoryIdAndDifficultyLevel(AppUser owner, Long categoryId, Integer difficultyLevel, Pageable pageable);

    @EntityGraph(attributePaths = "category")
    Page<Word> findByOwnerAndCategoryIsNullAndDifficultyLevel(AppUser owner, Integer difficultyLevel, Pageable pageable);

    Optional<Word> findFirstByOwnerAndJapanese(AppUser owner, String japanese);

    @Query(value = "SELECT * FROM word WHERE owner_id = :ownerId ORDER BY RANDOM() LIMIT 1", nativeQuery = true)
    Optional<Word> findRandomByOwner(@Param("ownerId") Long ownerId);

    @Query(value = "SELECT * FROM word WHERE owner_id = :ownerId AND CHAR_LENGTH(japanese) = 1 ORDER BY RANDOM() LIMIT 1", nativeQuery = true)
    Optional<Word> findRandomSingleKanjiByOwner(@Param("ownerId") Long ownerId);

    @Query(value = "SELECT * FROM word WHERE owner_id = :ownerId AND difficulty_level = :level ORDER BY RANDOM() LIMIT 50", nativeQuery = true)
    List<Word> findRandomByOwnerAndDifficultyLevel(@Param("ownerId") Long ownerId, @Param("level") int level);

    @EntityGraph(attributePaths = "category")
    @Query("SELECT w FROM Word w WHERE w.owner = :owner AND (" +
            "LOWER(w.japanese) LIKE LOWER(CONCAT('%', :query, '%')) OR " +
            "LOWER(w.translation) LIKE LOWER(CONCAT('%', :query, '%')) OR " +
            "LOWER(w.example) LIKE LOWER(CONCAT('%', :query, '%')))")
    Page<Word> searchWordsByOwner(@Param("owner") AppUser owner, @Param("query") String query, Pageable pageable);

    @EntityGraph(attributePaths = "category")
    @Query("SELECT w FROM Word w WHERE w.owner = :owner AND (" +
            "LOWER(w.japanese) LIKE LOWER(CONCAT(:term, '%')) " +
            "OR LOWER(w.translation) LIKE LOWER(CONCAT(:term, '%')) " +
            "OR LOWER(w.example) LIKE LOWER(CONCAT(:term, '%')))")
    List<Word> findWordByOwnerAndTerm(@Param("owner") AppUser owner, @Param("term") String term);
}
