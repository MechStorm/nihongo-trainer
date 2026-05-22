UPDATE word AS w
SET difficulty_level = src.story_diff
FROM (
    SELECT sv.japanese, MAX(s.difficulty_level) AS story_diff
    FROM story_vocab sv
    JOIN story s ON s.id = sv.story_id
    GROUP BY sv.japanese
) AS src
JOIN category c ON LOWER(c.name) = 'stories'
WHERE w.category_id = c.id
  AND w.japanese = src.japanese
  AND w.difficulty_level = 1
  AND src.story_diff BETWEEN 1 AND 5;
