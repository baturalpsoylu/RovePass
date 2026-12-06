INSERT INTO users (username, password, email, role) VALUES
('admin', '$2a$10$PHqDljyUnr6hZFyWxBXp3.2cbf4IbvSKTkX2JWs/L1e8fJROO0B3C', 'admin@rovepass.com', 'ADMIN'),
('alice', '$2a$10$jBz.QyaE4k/4yQ2F0vTG.eNdxMjJ71dq3ta.8RevGvED/nZSETOAq', 'alice@rovepass.com', 'USER'),
('bob', '$2a$10$jBz.QyaE4k/4yQ2F0vTG.eNdxMjJ71dq3ta.8RevGvED/nZSETOAq', 'bob@rovepass.com', 'USER');

INSERT INTO venue (name, city, capacity) VALUES
('Grand Hall', 'Istanbul', 40),
('Riverside Arena', 'Ankara', 60),
('Harbor Theatre', 'Izmir', 30);

INSERT INTO event (title, start_time, ticket_price, status, venue_id) VALUES
('Jazz Night', CURRENT_TIMESTAMP + INTERVAL '7 days', 25.0, 'AVAILABLE', (SELECT id FROM venue WHERE name = 'Grand Hall')),
('Rock Festival', CURRENT_TIMESTAMP + INTERVAL '14 days', 60.0, 'AVAILABLE', (SELECT id FROM venue WHERE name = 'Riverside Arena')),
('Classical Evening', CURRENT_TIMESTAMP + INTERVAL '21 days', 40.0, 'AVAILABLE', (SELECT id FROM venue WHERE name = 'Harbor Theatre')),
('Stand-up Comedy', CURRENT_TIMESTAMP + INTERVAL '30 days', 20.0, 'AVAILABLE', (SELECT id FROM venue WHERE name = 'Grand Hall')),
('Electronic Beats', CURRENT_TIMESTAMP + INTERVAL '45 days', 35.0, 'AVAILABLE', (SELECT id FROM venue WHERE name = 'Riverside Arena'));

INSERT INTO ticket (seat_number, event_id)
SELECT CAST(s.n AS VARCHAR), e.id
FROM event e
JOIN venue v ON v.id = e.venue_id
JOIN generate_series(1, 60) AS s(n) ON s.n <= v.capacity;
