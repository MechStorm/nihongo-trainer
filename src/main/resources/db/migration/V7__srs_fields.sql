ALTER TABLE word
    ADD COLUMN ease_factor      REAL      NOT NULL DEFAULT 2.5,
    ADD COLUMN repetition_count INTEGER   NOT NULL DEFAULT 0,
    ADD COLUMN interval_days    INTEGER   NOT NULL DEFAULT 0,
    ADD COLUMN next_review_at   TIMESTAMP NOT NULL DEFAULT NOW();

CREATE INDEX idx_word_next_review_at ON word (next_review_at);
