UPDATE tag SET name = REPLACE(name, '-', '') WHERE name LIKE '%-%';
