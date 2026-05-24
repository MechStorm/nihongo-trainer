package com.example.nihongo_trainer.service;

import com.example.nihongo_trainer.dto.ConversationMessageDto;
import com.example.nihongo_trainer.dto.ScenarioDto;
import com.example.nihongo_trainer.entity.AppUser;
import com.example.nihongo_trainer.entity.Conversation;
import com.example.nihongo_trainer.entity.ConversationMessage;
import com.example.nihongo_trainer.repository.ConversationMessageRepository;
import com.example.nihongo_trainer.repository.ConversationRepository;
import jakarta.transaction.Transactional;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

@Service
public class ConversationService {

    private static final Logger log = LoggerFactory.getLogger(ConversationService.class);

    private static final int MAX_HISTORY = 20;
    private static final int MAX_USER_TEXT = 2000;

    private static final String TRANSLATE_SYSTEM =
            "Translate the following Japanese sentence to Russian. " +
            "Reply with just the translation, no preface or explanation.";

    private static final String SUGGEST_SYSTEM =
            "The user is practicing Japanese conversation. Based on the conversation history, " +
            "suggest exactly 2 short replies the user could say next, using JLPT N5 vocabulary. " +
            "Format each suggestion as a single line: 日本語テキスト — Russian translation. " +
            "Output only the 2 lines, nothing else.";

    private final LlmClient llmClient;
    private final ScenarioService scenarioService;
    private final ConversationRepository conversationRepository;
    private final ConversationMessageRepository messageRepository;
    private final CurrentUserService currentUserService;

    public ConversationService(LlmClient llmClient,
                               ScenarioService scenarioService,
                               ConversationRepository conversationRepository,
                               ConversationMessageRepository messageRepository,
                               CurrentUserService currentUserService) {
        this.llmClient = llmClient;
        this.scenarioService = scenarioService;
        this.conversationRepository = conversationRepository;
        this.messageRepository = messageRepository;
        this.currentUserService = currentUserService;
    }

    @Transactional
    public Long startConversation(String scenarioId) {
        scenarioService.findById(scenarioId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.BAD_REQUEST,
                        "Unknown scenario: " + scenarioId));
        AppUser owner = currentUserService.current();
        Conversation conv = new Conversation(scenarioId);
        conv.setOwner(owner);
        conv = conversationRepository.save(conv);
        return conv.getId();
    }

    @Transactional
    public ConversationMessageDto sendMessage(Long convId, String userText) {
        if (userText == null || userText.isBlank()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Message cannot be empty");
        }
        if (userText.length() > MAX_USER_TEXT) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                    "Message too long (max " + MAX_USER_TEXT + " chars)");
        }
        AppUser owner = currentUserService.current();
        Conversation conv = conversationRepository.findWithMessagesByOwnerAndId(owner, convId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND,
                        "Conversation not found: " + convId));

        ScenarioDto scenario = scenarioService.findById(conv.getScenarioId())
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.INTERNAL_SERVER_ERROR,
                        "Scenario not found: " + conv.getScenarioId()));

        List<LlmClient.Message> history = buildHistory(conv.getMessages());

        LlmClient.ChatResponse response = llmClient.chat(scenario.getSystemPrompt(), history, userText);
        log.info("conversation={} input={} output={} cached={}",
                convId, response.inputTokens(), response.outputTokens(), response.cachedTokens());

        ConversationMessage userMsg = messageRepository.save(
                new ConversationMessage(conv, "user", userText));
        ConversationMessage assistantMsg = messageRepository.save(
                new ConversationMessage(conv, "assistant", response.text()));

        return toDto(assistantMsg);
    }

    @Transactional
    public String translateMessage(Long messageId) {
        AppUser owner = currentUserService.current();
        ConversationMessage msg = messageRepository.findById(messageId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND,
                        "Message not found: " + messageId));

        // Owner-check via parent conversation (404 if not the current user's).
        Conversation parent = msg.getConversation();
        if (parent == null || parent.getOwner() == null
                || !parent.getOwner().getId().equals(owner.getId())) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Message not found: " + messageId);
        }

        LlmClient.ChatResponse response = llmClient.chat(
                TRANSLATE_SYSTEM, List.of(), msg.getContent());
        return response.text().trim();
    }

    @Transactional
    public List<String> suggestForConversation(Long convId) {
        AppUser owner = currentUserService.current();
        Conversation conv = conversationRepository.findWithMessagesByOwnerAndId(owner, convId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND,
                        "Conversation not found: " + convId));

        List<LlmClient.Message> history = buildHistory(conv.getMessages());
        LlmClient.ChatResponse response = llmClient.chat(SUGGEST_SYSTEM, history,
                "Please suggest 2 short replies I could say next.");

        return Arrays.stream(response.text().split("\n"))
                .map(String::trim)
                .filter(line -> !line.isBlank())
                .limit(2)
                .toList();
    }

    @Transactional
    public List<ConversationMessage> getMessages(Long convId) {
        AppUser owner = currentUserService.current();
        // Verify the conversation belongs to the current user before reading its messages.
        conversationRepository.findByOwnerAndId(owner, convId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND,
                        "Conversation not found: " + convId));
        return messageRepository.findByConversationIdOrderByCreatedAtAsc(convId);
    }

    public String getScenarioId(Long convId) {
        AppUser owner = currentUserService.current();
        return conversationRepository.findByOwnerAndId(owner, convId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND,
                        "Conversation not found: " + convId))
                .getScenarioId();
    }

    private List<LlmClient.Message> buildHistory(List<ConversationMessage> messages) {
        List<ConversationMessage> tail = messages.subList(
                Math.max(0, messages.size() - MAX_HISTORY), messages.size());
        List<LlmClient.Message> history = new ArrayList<>();
        for (ConversationMessage m : tail) {
            history.add(new LlmClient.Message(m.getRole(), m.getContent()));
        }
        return history;
    }

    private ConversationMessageDto toDto(ConversationMessage msg) {
        return new ConversationMessageDto(msg.getId(), msg.getRole(),
                msg.getContent(), msg.getCreatedAt());
    }
}
