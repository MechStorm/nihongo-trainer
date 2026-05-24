package com.example.nihongo_trainer.repository;

import com.example.nihongo_trainer.entity.AppUser;
import com.example.nihongo_trainer.entity.Conversation;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface ConversationRepository extends JpaRepository<Conversation, Long> {

    // ===== owner-aware =====

    List<Conversation> findAllByOwner(AppUser owner);

    Optional<Conversation> findByOwnerAndId(AppUser owner, Long id);

    @EntityGraph(attributePaths = "messages")
    Optional<Conversation> findWithMessagesByOwnerAndId(AppUser owner, Long id);
}
