package com.example.nihongo_trainer.service.search;

import com.example.nihongo_trainer.entity.AppUser;
import com.example.nihongo_trainer.entity.Conversation;
import com.example.nihongo_trainer.entity.ConversationMessage;
import com.example.nihongo_trainer.repository.ConversationMessageRepository;
import com.example.nihongo_trainer.service.CurrentUserService;
import jakarta.transaction.Transactional;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Component;

import java.util.List;

@Component
public class ConversationSearchSource implements SearchSource {

    private final ConversationMessageRepository messageRepository;
    private final CurrentUserService currentUserService;

    public ConversationSearchSource(ConversationMessageRepository messageRepository,
                                    CurrentUserService currentUserService) {
        this.messageRepository = messageRepository;
        this.currentUserService = currentUserService;
    }

    @Override
    public String name() { return "conversation"; }

    @Override
    @Transactional
    public List<SearchHit> search(String query, int limit) {
        AppUser owner = currentUserService.current();
        // ConversationMessage has no direct owner column; scope by parent conversation owner.
        // The conversation is fetched eagerly via @EntityGraph; owner is resolved lazily
        // inside this @Transactional method.
        return messageRepository
                .findByContentContainingIgnoreCase(query, PageRequest.of(0, limit))
                .stream()
                .filter(msg -> {
                    Conversation c = msg.getConversation();
                    return c != null && c.getOwner() != null
                            && c.getOwner().getId().equals(owner.getId());
                })
                .map(msg -> new SearchHit(
                        "conversation",
                        preview(msg.getContent()),
                        msg.getRole(),
                        "/conversation/" + msg.getConversation().getId(),
                        msg.getContent().length() > 120
                                ? msg.getContent().substring(0, 120) + "…"
                                : msg.getContent()
                ))
                .toList();
    }

    private String preview(String content) {
        String first = content.trim();
        int nl = first.indexOf('\n');
        if (nl > 0) first = first.substring(0, nl);
        return first.length() > 60 ? first.substring(0, 60) + "…" : first;
    }
}
