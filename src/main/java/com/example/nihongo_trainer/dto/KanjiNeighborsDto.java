package com.example.nihongo_trainer.dto;

import com.example.nihongo_trainer.entity.Kanji;

import java.util.List;

public record KanjiNeighborsDto(
        Long prevId,
        Long nextId,
        int position,
        int total,
        int level,
        String levelSlug,
        List<Kanji> levelKanjiList) {
}
