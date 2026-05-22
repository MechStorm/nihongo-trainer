package com.example.nihongo_trainer.repository;

import com.example.nihongo_trainer.entity.Story;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface StoryRepository extends JpaRepository<Story, Long> {

    List<Story> findAllByOrderByGeneratedAtDesc();

    List<Story> findByTitleContainingIgnoreCaseOrBodyContainingIgnoreCase(
            String title, String body, PageRequest pageable);
}
