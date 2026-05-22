package com.example.nihongo_trainer.service.search;

import com.example.nihongo_trainer.entity.ConversationMessage;
import com.example.nihongo_trainer.repository.ConversationMessageRepository;
import jakarta.transaction.Transactional;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Component;

import java.util.List;

@Component
public class ConversationSearchSource implements SearchSource {

    private final ConversationMessageRepository messageRepository;

    public ConversationSearchSource(ConversationMessageRepository messageRepository) {
        this.messageRepository = messageRepository;
    }

    @Override
    public String name() { return "conversation"; }

    @Override
    @Transactional
    public List<SearchHit> search(String query, int limit) {
        return messageRepository
                .findByContentContainingIgnoreCase(query, PageRequest.of(0, limit))
                .stream()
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
