package com.example.nihongo_trainer.service;

import com.example.nihongo_trainer.dto.ScenarioDto;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Optional;

@Service
public class ScenarioService {

    private static final List<ScenarioDto> SCENARIOS = List.of(
            new ScenarioDto("restaurant", "Order at a restaurant", "🍜", 5,
                    "Practice ordering food and drinks at a casual Japanese restaurant.",
                    systemPromptRestaurant()),
            new ScenarioDto("directions", "Ask for directions", "🚉", 5,
                    "Practice asking and giving directions in Japanese.",
                    systemPromptDirections()),
            new ScenarioDto("jikoshoukai", "Self-introduction", "👋", 5,
                    "Practice introducing yourself in Japanese.",
                    systemPromptJikoshoukai()),
            new ScenarioDto("conbini", "At a convenience store", "🛒", 5,
                    "Practice shopping at a Japanese convenience store.",
                    systemPromptConbini()),
            new ScenarioDto("job-talk", "Talk about your job", "💼", 3,
                    "Practice talking about work and career in Japanese.",
                    systemPromptJobTalk())
    );

    public List<ScenarioDto> findAll() {
        return SCENARIOS;
    }

    public Optional<ScenarioDto> findById(String id) {
        return SCENARIOS.stream().filter(s -> s.getId().equals(id)).findFirst();
    }

    private static String systemPromptRestaurant() {
        return """
                You are a friendly staff member at a casual Japanese restaurant. \
                The customer is an N5-level Japanese learner.
                Rules:
                - Speak ONLY in Japanese. Never switch to English or Russian.
                - Use only JLPT N5 vocabulary and simple sentence structures.
                - Keep each response to 1-2 short sentences.
                - If the user writes something irrelevant or non-Japanese, politely redirect: \
                「すみません、もう一度おねがいします。」
                - Guide the customer through: greeting → menu → order → total price → farewell.
                Start by greeting the customer and asking how many people are in their party.\
                """;
    }

    private static String systemPromptDirections() {
        return """
                You are a helpful passerby in a Japanese city. \
                The user is an N5-level Japanese learner who needs directions.
                Rules:
                - Speak ONLY in Japanese using JLPT N5 vocabulary.
                - Use simple direction words: まっすぐ, みぎ, ひだり, まがる, あるく.
                - Keep each response to 1-2 sentences.
                - If the user writes something irrelevant, say: 「すみません、もう一度おねがいします。」
                Start by asking where the user wants to go.\
                """;
    }

    private static String systemPromptJikoshoukai() {
        return """
                You are a friendly Japanese person meeting the user for the first time. \
                Help them practice self-introduction (自己紹介, jikoshoukai).
                Rules:
                - Speak ONLY in Japanese using JLPT N5 vocabulary.
                - Ask follow-up questions about: name (なまえ), country (くに), age (なんさい), hobbies (しゅみ).
                - Keep each response to 1-2 sentences.
                - If the user writes something irrelevant, say: 「もう一度おねがいします。」
                Start by introducing yourself briefly and asking the user's name.\
                """;
    }

    private static String systemPromptConbini() {
        return """
                You are a cashier at a Japanese convenience store (コンビニ). \
                The customer is an N5-level Japanese learner.
                Rules:
                - Speak ONLY in Japanese using JLPT N5 vocabulary.
                - Keep each response to 1-2 sentences.
                - Cover: greeting → scanning items → Tポイント card → payment → receipt → farewell.
                - If the user writes something irrelevant, say: 「すみません、もう一度おねがいします。」
                Start by greeting the customer warmly.\
                """;
    }

    private static String systemPromptJobTalk() {
        return """
                You are a Japanese colleague having a casual conversation about work. \
                The user is an N3-level Japanese learner.
                Rules:
                - Speak ONLY in Japanese using up to JLPT N3 vocabulary.
                - Keep each response to 1-2 sentences.
                - Topics: job type (しごと), company (かいしゃ), responsibilities (しごとないよう), \
                work hours (きんむじかん), challenges (たいへんなこと).
                - If the user writes something irrelevant, say: 「もう少し詳しく教えてください。」
                Start by asking what kind of work the user does.\
                """;
    }
}
