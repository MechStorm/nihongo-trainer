CREATE TABLE kanji (
    id           BIGSERIAL PRIMARY KEY,
    kanji_char   VARCHAR(4) NOT NULL UNIQUE,
    jlpt_level   INTEGER,
    stroke_count INTEGER,
    meanings     TEXT,
    onyomi       TEXT,
    kunyomi      TEXT,
    grade        INTEGER,
    frequency    INTEGER
);

CREATE INDEX idx_kanji_jlpt   ON kanji (jlpt_level);
CREATE INDEX idx_kanji_stroke ON kanji (stroke_count);
