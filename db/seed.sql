USE library_system;

INSERT IGNORE INTO item_types (type, loan_period_days, daily_fine) VALUES
    ('BOOK', 14, 2.00),
    ('MAGAZINE', 7, 1.00),
    ('DVD', 3, 5.00);

INSERT IGNORE INTO users (name, phone, username, `password`, role, active) VALUES
    ('Mahmoud Matouk', '01146263393', 'Matouk',
    '$2a$12$1aZSumLvEwxX01M/qnoNNOEWtEV1cxx/s8iSuybWHerbnTEYkPkqm',
    'ADMIN', TRUE);
