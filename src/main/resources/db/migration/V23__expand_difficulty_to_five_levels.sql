UPDATE word          SET difficulty_level = 5 WHERE difficulty_level = 3;
UPDATE external_word SET difficulty_level = 5 WHERE difficulty_level = 3;

UPDATE word          SET difficulty_level = 3 WHERE difficulty_level = 2;
UPDATE external_word SET difficulty_level = 3 WHERE difficulty_level = 2;

UPDATE word AS w
SET difficulty_level = 6 - k.jlpt_level
FROM kanji k, category c
WHERE w.category_id = c.id
  AND LOWER(c.name) = 'kanji'
  AND k.kanji_char = w.japanese
  AND k.jlpt_level IS NOT NULL;
