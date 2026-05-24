package com.example.nihongo_trainer.dto;

public record MeResponse(
    Long id,
    String email,
    String displayName,
    String role
) {}
