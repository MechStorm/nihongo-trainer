ALTER TABLE kanji
    ADD COLUMN times_drawn   INTEGER   NOT NULL DEFAULT 0,
    ADD COLUMN last_score    REAL,
    ADD COLUMN last_drawn_at TIMESTAMP;

CREATE INDEX idx_kanji_times_drawn ON kanji (times_drawn);
