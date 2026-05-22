CREATE EXTENSION IF NOT EXISTS pg_trgm;

CREATE INDEX idx_word_japanese_trgm
    ON word USING gin (LOWER(japanese) gin_trgm_ops);

CREATE INDEX idx_word_translation_trgm
    ON word USING gin (LOWER(translation) gin_trgm_ops);

CREATE INDEX idx_word_example_trgm
    ON word USING gin (LOWER(example) gin_trgm_ops);

CREATE INDEX idx_word_category_id ON word (category_id);
