-- Demo data. Run only right after a fresh schema.sql (ids start from 1).
-- Booking dates are relative to today (IST), so the demo never goes stale.
-- created_at is 40 days ago so seed bookings do not use anyone's daily quota.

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

-- day = days from today (-1 yesterday, 1 tomorrow)
WITH d AS (SELECT (now() AT TIME ZONE 'Asia/Kolkata')::date AS today)
INSERT INTO bookings (resource_id, user_id, during, seats, status, created_at)
SELECT v.resource_id, v.user_id,
       tstzrange(((d.today + v.day) + v.start_t) AT TIME ZONE 'Asia/Kolkata',
                 ((d.today + v.day) + v.end_t)   AT TIME ZONE 'Asia/Kolkata', '[)'),
       v.seats, v.status, now() - interval '40 days'
FROM d, (VALUES
    (1, 4,  1, TIME '10:00', TIME '12:00', 40,  'CONFIRMED'),  -- Dr. Meena: whole lab tomorrow
    (1, 3,  1, TIME '14:00', TIME '15:00', 5,   'CONFIRMED'),  -- Priya: 5 seats tomorrow
    (3, 4,  2, TIME '09:00', TIME '11:00', 200, 'CONFIRMED'),  -- Dr. Meena: whole hall
    (5, 2, -1, TIME '17:00', TIME '18:00', 10,  'CONFIRMED'),  -- Aarav: yesterday (ended)
    (1, 3,  1, TIME '10:00', TIME '12:00', 5,   'CANCELLED')   -- Priya: cancelled earlier
) AS v(resource_id, user_id, day, start_t, end_t, seats, status);

-- Karthik waits for the lab slot Dr. Meena holds. Cancelling her booking promotes him.
WITH d AS (SELECT (now() AT TIME ZONE 'Asia/Kolkata')::date AS today)
INSERT INTO waitlist (resource_id, user_id, during, seats, status)
SELECT 1, 5,
       tstzrange(((d.today + 1) + TIME '10:00') AT TIME ZONE 'Asia/Kolkata',
                 ((d.today + 1) + TIME '12:00') AT TIME ZONE 'Asia/Kolkata', '[)'),
       5, 'WAITING'
FROM d;
