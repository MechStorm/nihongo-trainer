package com.example.nihongo_trainer.repository;

import com.example.nihongo_trainer.entity.AppUser;
import com.example.nihongo_trainer.entity.Story;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface StoryRepository extends JpaRepository<Story, Long> {

    // ===== owner-aware =====

    List<Story> findAllByOwner(AppUser owner);

    List<Story> findAllByOwnerOrderByGeneratedAtDesc(AppUser owner);

    Optional<Story> findByOwnerAndId(AppUser owner, Long id);

    List<Story> findByOwnerAndTitleContainingIgnoreCaseOrOwnerAndBodyContainingIgnoreCase(
            AppUser ownerForTitle, String title, AppUser ownerForBody, String body, PageRequest pageable);
}
