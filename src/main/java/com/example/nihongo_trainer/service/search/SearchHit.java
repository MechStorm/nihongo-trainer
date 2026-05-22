package com.example.nihongo_trainer.service.search;

public record SearchHit(
        String source,
        String title,
        String subtitle,
        String url,
        String snippet
) {}
