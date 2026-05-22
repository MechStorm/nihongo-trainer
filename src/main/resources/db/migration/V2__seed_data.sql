INSERT INTO category (name, description) VALUES
    ('Food',      'Words about food and drinks'),
    ('Greetings', 'Common greetings and polite expressions'),
    ('Nature',    'Nature and elements'),
    ('Verbs',     'Common everyday verbs');

INSERT INTO word (japanese, romaji, translation, example, difficulty_level, category_id, created_at) VALUES
    ('水',         'mizu',       'Water',          '水を飲む',                  1, (SELECT id FROM category WHERE name = 'Food'),      NOW()),
    ('ご飯',       'gohan',      'Rice/Meal',      'ご飯を食べる',              1, (SELECT id FROM category WHERE name = 'Food'),      NOW()),
    ('お茶',       'ocha',       'Tea',            'お茶が好きです',            1, (SELECT id FROM category WHERE name = 'Food'),      NOW()),
    ('こんにちは', 'konnichiwa', 'Hello',          'こんにちは、元気ですか？',  1, (SELECT id FROM category WHERE name = 'Greetings'), NOW()),
    ('ありがとう', 'arigatou',   'Thank you',      'ありがとうございます',      1, (SELECT id FROM category WHERE name = 'Greetings'), NOW()),
    ('さようなら', 'sayounara',  'Goodbye',        'さようなら、また明日',      1, (SELECT id FROM category WHERE name = 'Greetings'), NOW()),
    ('山',         'yama',       'Mountain',       '富士山は高いです',          1, (SELECT id FROM category WHERE name = 'Nature'),    NOW()),
    ('桜',         'sakura',     'Cherry blossom', '桜が咲いています',          2, (SELECT id FROM category WHERE name = 'Nature'),    NOW()),
    ('会う',       'au',         'Meet',           '先生と会います。',          1, (SELECT id FROM category WHERE name = 'Verbs'),     NOW()),
    ('買う',       'kau',        'Buy',            '店に野菜を買いました',      1, (SELECT id FROM category WHERE name = 'Verbs'),     NOW());
