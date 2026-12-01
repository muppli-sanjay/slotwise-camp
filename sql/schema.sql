-- Re-runnable: drops everything first (children before parents).
DROP TABLE IF EXISTS waitlist CASCADE;
DROP TABLE IF EXISTS bookings CASCADE;
DROP TABLE IF EXISTS recurrence_groups CASCADE;
DROP TABLE IF EXISTS resources CASCADE;
DROP TABLE IF EXISTS users CASCADE;
DROP FUNCTION IF EXISTS check_booking_capacity();
DROP FUNCTION IF EXISTS peak_seats_used(INT, TSTZRANGE);

CREATE TABLE users (
    user_id       INT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    name          VARCHAR(100) NOT NULL,
    email         VARCHAR(150) NOT NULL UNIQUE,
    role          VARCHAR(10)  NOT NULL
                  CHECK (role IN ('STUDENT', 'STAFF', 'ADMIN')),
    password_hash VARCHAR(100)
);

CREATE TABLE resources (
    resource_id INT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    name        VARCHAR(100) NOT NULL UNIQUE,
    type        VARCHAR(10)  NOT NULL
                CHECK (type IN ('LAB', 'HALL', 'TURF', 'EQUIPMENT', 'BOOK')),
    capacity    INT          NOT NULL CHECK (capacity > 0),
    active      BOOLEAN      NOT NULL DEFAULT TRUE
);

CREATE TABLE recurrence_groups (
    recurrence_id INT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    rule          VARCHAR(100) NOT NULL,
    occurrences   INT          NOT NULL CHECK (occurrences > 0)
);

-- seats = how many seats of the resource this booking uses.
-- A whole-room booking has seats = capacity.
-- The "no overbooking" rule is the trigger below (the old EXCLUDE constraint is gone,
-- because it cannot allow two bookings to share a room).
CREATE TABLE bookings (
    booking_id    INT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    resource_id   INT         NOT NULL REFERENCES resources(resource_id),
    user_id       INT         NOT NULL REFERENCES users(user_id),
    during        TSTZRANGE   NOT NULL,
    seats         INT         NOT NULL CHECK (seats > 0),
    status        VARCHAR(10) NOT NULL DEFAULT 'CONFIRMED'
                  CHECK (status IN ('CONFIRMED', 'CANCELLED')),
    recurrence_id INT         REFERENCES recurrence_groups(recurrence_id),
    created_at    TIMESTAMPTZ NOT NULL DEFAULT now(),

    CONSTRAINT valid_during CHECK (
        NOT isempty(during) AND NOT lower_inf(during) AND NOT upper_inf(during)
    )
);

CREATE TABLE waitlist (
    waitlist_id INT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    resource_id INT         NOT NULL REFERENCES resources(resource_id),
    user_id     INT         NOT NULL REFERENCES users(user_id),
    during      TSTZRANGE   NOT NULL,
    seats       INT         NOT NULL CHECK (seats > 0),
    status      VARCHAR(10) NOT NULL DEFAULT 'WAITING'
                CHECK (status IN ('WAITING', 'PROMOTED', 'EXPIRED')),
    created_at  TIMESTAMPTZ NOT NULL DEFAULT now(),
    CONSTRAINT valid_waitlist_during CHECK (
        NOT isempty(during) AND NOT lower_inf(during) AND NOT upper_inf(during)
    )
);

CREATE INDEX idx_bookings_user       ON bookings(user_id);
CREATE INDEX idx_bookings_recurrence ON bookings(recurrence_id);
CREATE INDEX idx_bookings_resource   ON bookings(resource_id);
CREATE INDEX idx_waitlist_lookup     ON waitlist(resource_id, status);

-- Highest number of seats in use at any moment inside p_during.
-- The maximum can only happen when some booking starts, so we measure at the start of
-- p_during and at the start of every booking that begins inside it.
-- (Deliberately NOT marked STABLE: it must see rows committed by other transactions.)
CREATE FUNCTION peak_seats_used(p_resource INT, p_during TSTZRANGE) RETURNS INT AS $$
    SELECT COALESCE(MAX(used), 0)::INT
    FROM (
        SELECT (SELECT COALESCE(SUM(b2.seats), 0)
                FROM bookings b2
                WHERE b2.resource_id = p_resource
                  AND b2.status = 'CONFIRMED'
                  AND b2.during @> pt.t) AS used
        FROM (
            SELECT lower(p_during) AS t
            UNION
            SELECT lower(b.during)
            FROM bookings b
            WHERE b.resource_id = p_resource
              AND b.status = 'CONFIRMED'
              AND b.during && p_during
              AND lower(b.during) > lower(p_during)
        ) pt
    ) x;
$$ LANGUAGE sql;

CREATE FUNCTION check_booking_capacity() RETURNS trigger AS $$
DECLARE
    cap  INT;
    peak INT;
BEGIN
    IF NEW.status <> 'CONFIRMED' THEN
        RETURN NEW;
    END IF;

    -- Lock the resource row. Bookings of the same resource are now checked one at a
    -- time, so two transactions cannot both see "seats free" and both insert.
    SELECT capacity INTO cap FROM resources
    WHERE resource_id = NEW.resource_id FOR NO KEY UPDATE;

    IF cap IS NULL THEN
        RETURN NEW;   -- unknown resource: the foreign key will reject it
    END IF;

    peak := peak_seats_used(NEW.resource_id, NEW.during);

    IF peak + NEW.seats > cap THEN
        -- 23P01 is the same SQLState the old exclusion constraint used
        RAISE EXCEPTION 'Not enough free seats (% of % taken, % requested)', peak, cap, NEW.seats
            USING ERRCODE = '23P01';
    END IF;
    RETURN NEW;
END;
$$ LANGUAGE plpgsql;

CREATE TRIGGER trg_check_booking_capacity
    BEFORE INSERT ON bookings
    FOR EACH ROW EXECUTE FUNCTION check_booking_capacity();