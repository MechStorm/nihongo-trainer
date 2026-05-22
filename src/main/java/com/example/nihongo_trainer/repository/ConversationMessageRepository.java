package com.example.nihongo_trainer.repository;

import com.example.nihongo_trainer.entity.ConversationMessage;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface ConversationMessageRepository extends JpaRepository<ConversationMessage, Long> {

    List<ConversationMessage> findByConversationIdOrderByCreatedAtAsc(Long conversationId);

    @EntityGraph(attributePaths = "conversation")
    List<ConversationMessage> findByContentContainingIgnoreCase(String query, Pageable pageable);
}
