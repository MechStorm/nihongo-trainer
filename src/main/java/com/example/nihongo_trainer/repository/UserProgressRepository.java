package com.example.nihongo_trainer.repository;

import com.example.nihongo_trainer.entity.AppUser;
import com.example.nihongo_trainer.entity.UserProgress;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface UserProgressRepository extends JpaRepository<UserProgress, Long> {

    // ===== owner-aware =====

    Optional<UserProgress> findByOwner(AppUser owner);
}
