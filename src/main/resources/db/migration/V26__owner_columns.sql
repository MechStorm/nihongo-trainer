ALTER TABLE word ADD COLUMN owner_id BIGINT;
UPDATE word SET owner_id = 1;
ALTER TABLE word ALTER COLUMN owner_id SET NOT NULL;
ALTER TABLE word ADD CONSTRAINT fk_word_owner
    FOREIGN KEY (owner_id) REFERENCES app_user(id) ON DELETE CASCADE;
CREATE INDEX idx_word_owner ON word (owner_id);

ALTER TABLE category ADD COLUMN owner_id BIGINT;
UPDATE category SET owner_id = 1;
ALTER TABLE category ALTER COLUMN owner_id SET NOT NULL;
ALTER TABLE category ADD CONSTRAINT fk_category_owner
    FOREIGN KEY (owner_id) REFERENCES app_user(id) ON DELETE CASCADE;
CREATE INDEX idx_category_owner ON category (owner_id);

ALTER TABLE user_progress ADD COLUMN owner_id BIGINT;
UPDATE user_progress SET owner_id = 1;
ALTER TABLE user_progress ALTER COLUMN owner_id SET NOT NULL;
ALTER TABLE user_progress ADD CONSTRAINT fk_user_progress_owner
    FOREIGN KEY (owner_id) REFERENCES app_user(id) ON DELETE CASCADE;
ALTER TABLE user_progress ADD CONSTRAINT uq_user_progress_owner UNIQUE (owner_id);

ALTER TABLE conversation ADD COLUMN owner_id BIGINT;
UPDATE conversation SET owner_id = 1;
ALTER TABLE conversation ALTER COLUMN owner_id SET NOT NULL;
ALTER TABLE conversation ADD CONSTRAINT fk_conversation_owner
    FOREIGN KEY (owner_id) REFERENCES app_user(id) ON DELETE CASCADE;
CREATE INDEX idx_conversation_owner ON conversation (owner_id);

ALTER TABLE story ADD COLUMN owner_id BIGINT;
UPDATE story SET owner_id = 1;
ALTER TABLE story ALTER COLUMN owner_id SET NOT NULL;
ALTER TABLE story ADD CONSTRAINT fk_story_owner
    FOREIGN KEY (owner_id) REFERENCES app_user(id) ON DELETE CASCADE;
CREATE INDEX idx_story_owner ON story (owner_id);

ALTER TABLE activity_event ADD COLUMN owner_id BIGINT;
UPDATE activity_event SET owner_id = 1;
ALTER TABLE activity_event ALTER COLUMN owner_id SET NOT NULL;
ALTER TABLE activity_event ADD CONSTRAINT fk_activity_event_owner
    FOREIGN KEY (owner_id) REFERENCES app_user(id) ON DELETE CASCADE;
CREATE INDEX idx_activity_event_owner ON activity_event (owner_id);

ALTER TABLE tag ADD COLUMN owner_id BIGINT;
UPDATE tag SET owner_id = 1;
ALTER TABLE tag ALTER COLUMN owner_id SET NOT NULL;
ALTER TABLE tag ADD CONSTRAINT fk_tag_owner
    FOREIGN KEY (owner_id) REFERENCES app_user(id) ON DELETE CASCADE;
CREATE INDEX idx_tag_owner ON tag (owner_id);
