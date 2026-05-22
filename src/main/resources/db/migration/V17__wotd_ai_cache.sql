ALTER TABLE external_word ADD COLUMN generated_date DATE;
ALTER TABLE external_word ADD COLUMN source        VARCHAR(16) NOT NULL DEFAULT 'seed';
ALTER TABLE external_word ADD COLUMN jlpt_level    VARCHAR(2);

CREATE INDEX idx_external_word_generated_date ON external_word (generated_date);
CREATE INDEX idx_external_word_source         ON external_word (source);
