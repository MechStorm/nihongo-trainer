CREATE TABLE activity_event (
    id            BIGSERIAL PRIMARY KEY,
    activity_type VARCHAR(32) NOT NULL,
    xp_delta      INTEGER     NOT NULL,
    created_at    TIMESTAMP   NOT NULL DEFAULT NOW()
);

CREATE INDEX idx_activity_event_created_at ON activity_event (created_at);
CREATE INDEX idx_activity_event_type_date  ON activity_event (activity_type, created_at);
