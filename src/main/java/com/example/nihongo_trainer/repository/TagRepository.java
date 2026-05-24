package com.example.nihongo_trainer.repository;

import com.example.nihongo_trainer.entity.AppUser;
import com.example.nihongo_trainer.entity.Tag;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface TagRepository extends JpaRepository<Tag, Long> {

    // ===== owner-aware =====

    Optional<Tag> findByOwnerAndNameIgnoreCase(AppUser owner, String name);

    List<Tag> findAllByOwnerOrderByNameAsc(AppUser owner);

    List<Tag> findByOwnerAndNameStartingWithIgnoreCaseOrderByNameAsc(AppUser owner, String prefix, Pageable pageable);

    @Query("SELECT t FROM Tag t WHERE t.owner = :owner AND LOWER(t.name) LIKE LOWER(CONCAT(:term, '%')) ORDER BY t.name ASC")
    List<Tag> findByOwnerAndNamePrefix(@Param("owner") AppUser owner, @Param("term") String term, Pageable pageable);
}
