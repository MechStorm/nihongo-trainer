ALTER TABLE user_progress
    ADD COLUMN daily_xp       INTEGER NOT NULL DEFAULT 0,
    ADD COLUMN daily_goal     INTEGER NOT NULL DEFAULT 30,
    ADD COLUMN daily_xp_date  DATE;
