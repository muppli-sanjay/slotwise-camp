-- Run only right after a fresh schema.sql (ids start from 1).
INSERT INTO users (name, email, role) VALUES
    ('Ravi Admin',   'ravi@campus.edu',   'ADMIN'),    -- 1
    ('Aarav Kumar',  'aarav@campus.edu',  'STUDENT'),  -- 2
    ('Priya Nair',   'priya@campus.edu',  'STUDENT'),  -- 3
    ('Dr. Meena',    'meena@campus.edu',  'STAFF'),    -- 4
    ('Karthik Raj',  'karthik@campus.edu','STUDENT');  -- 5

INSERT INTO resources (name, type, capacity, active) VALUES
    ('Computer Lab 1',     'LAB',  40,  TRUE),   -- 1
    ('AI Lab',             'LAB',  30,  TRUE),   -- 2
    ('Main Seminar Hall',  'HALL', 200, TRUE),   -- 3
    ('Mini Hall',          'HALL', 60,  TRUE),   -- 4
    ('Football Turf',      'TURF', 22,  TRUE),   -- 5
    ('Old Physics Lab',    'LAB',  20,  FALSE);  -- 6 (inactive)
INSERT INTO resources (name, type, capacity, active) VALUES
    ('Epson Projector',                       'EQUIPMENT', 1, TRUE),  -- 7
    ('Canon DSLR Camera',                     'EQUIPMENT', 1, TRUE),  -- 8
    ('Operating Systems Concepts (ref copy)', 'BOOK',      1, TRUE);  -- 9

INSERT INTO bookings (resource_id, user_id, during, seats, status, created_at) VALUES
    (1, 2, tstzrange('2026-12-01 10:00+05:30', '2026-12-01 12:00+05:30', '[)'), 40,  'CONFIRMED', now() - interval '40 days'),
    (1, 3, tstzrange('2026-12-01 14:00+05:30', '2026-12-01 15:00+05:30', '[)'), 40,  'CONFIRMED', now() - interval '40 days'),
    (3, 4, tstzrange('2026-12-02 09:00+05:30', '2026-12-02 11:00+05:30', '[)'), 200, 'CONFIRMED', now() - interval '40 days'),
    (5, 2, tstzrange('2026-12-01 17:00+05:30', '2026-12-01 18:00+05:30', '[)'), 22,  'CONFIRMED', now() - interval '40 days'),
    (1, 3, tstzrange('2026-12-01 10:00+05:30', '2026-12-01 12:00+05:30', '[)'), 40,  'CANCELLED', now() - interval '40 days');

INSERT INTO waitlist (resource_id, user_id, during, seats, status) VALUES
    (1, 5, tstzrange('2026-12-01 10:00+05:30', '2026-12-01 12:00+05:30', '[)'), 40, 'WAITING');