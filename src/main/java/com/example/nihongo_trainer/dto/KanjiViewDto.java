package com.example.nihongo_trainer.dto;

import com.example.nihongo_trainer.entity.Kanji;
import com.example.nihongo_trainer.entity.Word;

public class KanjiViewDto {
    private final Long id;
    private final String japanese;
    private final String romaji;
    private final String translation;

    public KanjiViewDto(Long id, String japanese, String romaji, String translation) {
        this.id = id;
        this.japanese = japanese;
        this.romaji = romaji;
        this.translation = translation;
    }

    public static KanjiViewDto fromWord(Word w) {
        return new KanjiViewDto(w.getId(), w.getJapanese(), w.getRomaji(), w.getTranslation());
    }

    public static KanjiViewDto fromKanji(Kanji k) {
        String readings = combineReadings(k.getOnyomi(), k.getKunyomi());
        String meanings = trimList(k.getMeanings());
        return new KanjiViewDto(k.getId(), k.getCharacter(), readings, meanings);
    }

    private static String combineReadings(String onyomi, String kunyomi) {
        boolean hasOn = onyomi != null && !onyomi.isBlank();
        boolean hasKun = kunyomi != null && !kunyomi.isBlank();
        if (hasOn && hasKun) return onyomi + "  ·  " + kunyomi;
        if (hasOn) return onyomi;
        if (hasKun) return kunyomi;
        return "";
    }

    private static String trimList(String s) {
        return s == null ? "" : s;
    }

    public Long getId() { return id; }
    public String getJapanese() { return japanese; }
    public String getRomaji() { return romaji; }
    public String getTranslation() { return translation; }
}
