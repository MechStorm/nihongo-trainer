package com.example.nihongo_trainer.config;

import com.example.nihongo_trainer.service.LlmClient;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnMissingBean;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.util.List;

@Configuration
public class LlmConfig {

    private static final List<String> SUPPORTED =
            List.of("gemini", "anthropic", "openai", "groq", "deepseek", "ollama");

    @Bean
    @ConditionalOnMissingBean(LlmClient.class)
    public LlmClient unknownProviderFallback(
            @Value("${llm.provider:gemini}") String provider) {
        throw new IllegalStateException(
                "Unknown LLM_PROVIDER='" + provider + "'. Supported: " + SUPPORTED +
                "\nSet LLM_PROVIDER in .env to one of the supported values.");
    }
}
