UPDATE user_progress SET kanji_drawn = 0 WHERE kanji_drawn IS NULL;
ALTER TABLE user_progress ALTER COLUMN kanji_drawn SET DEFAULT 0;
ALTER TABLE user_progress ALTER COLUMN kanji_drawn SET NOT NULL;
