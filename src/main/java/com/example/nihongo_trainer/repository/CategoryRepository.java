package com.example.nihongo_trainer.repository;

import com.example.nihongo_trainer.dto.CategoryDto;
import com.example.nihongo_trainer.entity.AppUser;
import com.example.nihongo_trainer.entity.Category;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface CategoryRepository extends JpaRepository<Category, Long> {

    // ===== owner-aware =====

    List<Category> findAllByOwner(AppUser owner);

    Optional<Category> findByOwnerAndId(AppUser owner, Long id);

    Optional<Category> findByOwnerAndNameIgnoreCase(AppUser owner, String name);

    @Query("SELECT new com.example.nihongo_trainer.dto.CategoryDto(c.id, c.name, c.description, COUNT(w.id)) " +
            "FROM Category c LEFT JOIN c.words w " +
            "WHERE c.owner = :owner " +
            "GROUP BY c.id, c.name, c.description")
    List<CategoryDto> findAllWithWordCountByOwner(@Param("owner") AppUser owner);

    @Query("SELECT c FROM Category c WHERE c.owner = :owner AND (" +
            "LOWER(c.name) LIKE LOWER(CONCAT('%', :query, '%')) OR " +
            "LOWER(COALESCE(c.description, '')) LIKE LOWER(CONCAT('%', :query, '%')))")
    List<Category> searchByOwnerAndNameOrDescription(@Param("owner") AppUser owner, @Param("query") String query);
}
