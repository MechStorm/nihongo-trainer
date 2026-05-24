package com.example.nihongo_trainer.controller;

import com.example.nihongo_trainer.entity.UserProgress;
import com.example.nihongo_trainer.service.UserProgressService;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/progress")
public class UserProgressController {
    private final UserProgressService service;

    public UserProgressController(UserProgressService service) {
        this.service = service;
    }

    // NOTE: the {username} path variable is retained only for URL backward-compat
    // (frontend JS still calls these paths). It is intentionally IGNORED — every
    // request now operates on the authenticated current user via getSingleton().

    @GetMapping("/{username}")
    public ResponseEntity<UserProgress> getProgress(@PathVariable String username) {
        return ResponseEntity.ok(service.getSingleton());
    }

    @PostMapping("/{username}/theme")
    public ResponseEntity<UserProgress> setTheme(
            @PathVariable String username,
            @RequestParam String theme) {
        return ResponseEntity.ok(service.setTheme(theme));
    }

    @PostMapping("/{username}/level")
    public ResponseEntity<UserProgress> setLevel(
            @PathVariable String username,
            @RequestParam int level) {
        return ResponseEntity.ok(service.setLevel(level));
    }
}
