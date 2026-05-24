package com.example.nihongo_trainer.controller;

import com.example.nihongo_trainer.dto.MeResponse;
import com.example.nihongo_trainer.dto.RegisterRequest;
import com.example.nihongo_trainer.service.AppUserService;
import com.example.nihongo_trainer.service.CurrentUserService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/v1/auth")
@RequiredArgsConstructor
public class AuthController {

    private final AppUserService appUserService;
    private final CurrentUserService currentUserService;

    @PostMapping("/register")
    public ResponseEntity<MeResponse> register(@RequestBody @Valid RegisterRequest req) {
        var user = appUserService.register(req.email(), req.password(), req.displayName());
        return ResponseEntity.ok(new MeResponse(user.getId(), user.getEmail(), user.getDisplayName(), user.getRole()));
    }

    @GetMapping("/me")
    public MeResponse me() {
        var u = currentUserService.current();
        return new MeResponse(u.getId(), u.getEmail(), u.getDisplayName(), u.getRole());
    }
}
