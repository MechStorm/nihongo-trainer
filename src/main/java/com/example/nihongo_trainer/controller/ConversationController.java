package com.example.nihongo_trainer.controller;

import com.example.nihongo_trainer.dto.ConversationMessageDto;
import com.example.nihongo_trainer.dto.ScenarioDto;
import com.example.nihongo_trainer.entity.ConversationMessage;
import com.example.nihongo_trainer.service.ConversationService;
import com.example.nihongo_trainer.service.ScenarioService;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@Controller
@RequestMapping("/conversation")
public class ConversationController {

    private final ConversationService conversationService;
    private final ScenarioService scenarioService;

    public ConversationController(ConversationService conversationService,
                                  ScenarioService scenarioService) {
        this.conversationService = conversationService;
        this.scenarioService = scenarioService;
    }

    @GetMapping
    public String scenarioList(Model model) {
        model.addAttribute("scenarios", scenarioService.findAll());
        return "conversation";
    }

    @PostMapping("/start")
    public String startConversation(@RequestParam String scenarioId) {
        Long convId = conversationService.startConversation(scenarioId);
        return "redirect:/conversation/" + convId;
    }

    @GetMapping("/{id}")
    public String chatPage(@PathVariable Long id, Model model) {
        String scenarioId = conversationService.getScenarioId(id);
        ScenarioDto scenario = scenarioService.findById(scenarioId).orElse(null);
        List<ConversationMessage> messages = conversationService.getMessages(id);
        model.addAttribute("convId", id);
        model.addAttribute("scenario", scenario);
        model.addAttribute("messages", messages);
        return "conversation-chat";
    }

    @PostMapping("/{id}/message")
    @ResponseBody
    public ConversationMessageDto sendMessage(@PathVariable Long id,
                                              @RequestBody MessageRequest request) {
        return conversationService.sendMessage(id, request.userText());
    }

    @PostMapping("/message/{messageId}/translate")
    @ResponseBody
    public ResponseEntity<Map<String, String>> translateMessage(@PathVariable Long messageId) {
        String translation = conversationService.translateMessage(messageId);
        return ResponseEntity.ok(Map.of("translation", translation));
    }

    @PostMapping("/{id}/suggest")
    @ResponseBody
    public ResponseEntity<Map<String, List<String>>> suggest(@PathVariable Long id) {
        List<String> suggestions = conversationService.suggestForConversation(id);
        return ResponseEntity.ok(Map.of("suggestions", suggestions));
    }

    record MessageRequest(String userText) {}
}
