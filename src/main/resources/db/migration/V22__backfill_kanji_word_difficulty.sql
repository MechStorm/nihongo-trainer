UPDATE word AS w
SET difficulty_level = CASE k.jlpt_level
        WHEN 5 THEN 1
        WHEN 4 THEN 1
        WHEN 3 THEN 2
        WHEN 2 THEN 2
        WHEN 1 THEN 3
    END
FROM kanji k, category c
WHERE w.category_id = c.id
  AND LOWER(c.name) = 'kanji'
  AND k.kanji_char = w.japanese
  AND k.jlpt_level IS NOT NULL
  AND w.difficulty_level IS DISTINCT FROM
      (CASE k.jlpt_level WHEN 5 THEN 1 WHEN 4 THEN 1 WHEN 3 THEN 2 WHEN 2 THEN 2 WHEN 1 THEN 3 END);
