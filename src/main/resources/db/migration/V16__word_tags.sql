CREATE TABLE tag (
    id   BIGSERIAL PRIMARY KEY,
    name VARCHAR(64) NOT NULL
);
CREATE UNIQUE INDEX idx_tag_name_lower ON tag (LOWER(name));

CREATE TABLE word_tag (
    word_id BIGINT NOT NULL REFERENCES word(id) ON DELETE CASCADE,
    tag_id  BIGINT NOT NULL REFERENCES tag(id)  ON DELETE CASCADE,
    PRIMARY KEY (word_id, tag_id)
);
CREATE INDEX idx_word_tag_tag ON word_tag (tag_id);
