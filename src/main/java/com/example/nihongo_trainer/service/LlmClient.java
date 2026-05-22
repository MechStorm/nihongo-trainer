package com.example.nihongo_trainer.service;

import java.util.List;

public interface LlmClient {

    ChatResponse chat(String systemPrompt, List<Message> history, String userMessage);

    record Message(String role, String content) {}

    record ChatResponse(String text, int inputTokens, int outputTokens, int cachedTokens) {}
}
