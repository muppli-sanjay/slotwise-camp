<p align="center">
  <img src="docs/logo.png" alt="SlotWise-Camp" width="420" />
</p>

# SlotWise-Camp

**Smart Slots. Seamless Campus.**

Campus resource booking for labs, halls, sports turf, equipment and reference books.
**React (Vite) + Spring Boot 3 + PostgreSQL**, with JWT login and role-based rules.

The main idea: **overbooking is prevented by PostgreSQL, not by Java `if` checks.**
Each booking uses a number of `seats` of a resource. A `BEFORE INSERT` trigger locks the
resource row and rejects the booking if the peak seat usage in that time range would exceed
the capacity. PostgreSQL raises SQLState `23P01`, the repository converts it into a
`BookingConflictException`, and the API answers **HTTP 409**.

## Resource types

| Kind | Examples | Capacity | Booking |
|---|---|---|---|
| Shareable spaces | Labs, halls, turf | many seats | students book seats, staff book seats or the whole room |
| Exclusive items | Projector, camera, reference book copy | 1 | one holder at a time |

Items are reserved for hours within a day. Multi-day loans are not supported.

## Features

- JWT login (BCrypt hashes) and roles: STUDENT, STAFF, ADMIN
- Seat-based booking with a capacity-aware trigger (shared rooms, whole-room bookings, items)
- Free-slot search showing free seats, hiding time that already passed
- Soft cancel with a confirmation dialog; cancellation closes 1 hour before the start (ADMIN exempt)
- Recurring weekly bookings in ONE transaction (`@Transactional` + savepoints), rolled back with a list of failed dates
- Waitlist with auto-promotion on cancellation, in the same transaction (`FOR UPDATE SKIP LOCKED`)
- Per-role daily and monthly booking limits, and a booking window (30 days, 90 for admins)
- Role-based rules panel and a live usage counter in the header
- "My bookings" and "All bookings" views
- Reports (ADMIN only) using CTEs and window functions: utilization, peak hours, top users, cancellation rate
- 50 JUnit 5 / MockMvc tests, including concurrency tests (10 threads)

## Role rules

| Rule | STUDENT | STAFF | ADMIN |
|---|---|---|---|
| Seats per booking | 1 to min(10, half the capacity) | 1 to capacity, or the whole room | same as staff |
| Whole room | no (contact Staff) | yes | yes |
| Max booking length | 2 h | 4 h | 4 h |
| Bookings you can make per day | 2 | 4 | no limit |
| Bookings you can make per month | 20 | 30 | no limit |
| Book ahead | 30 days | 30 days | 90 days |
| Cancel | own, up to 1 h before start | own, up to 1 h before start | any, until the booking ends |
| Manage users and resources, reports | no | no | yes |

- Limits count bookings by **when they were made**, not the slot date, so booking next week doesn't bypass the daily limit.
- A recurring series counts as one booking. Cancelled bookings still count.
- A waitlist promotion counts towards the promoted user's quota; a user at a limit stays on the waitlist.
- The caller is always taken from the verified JWT. A `userId` in a request body is ignored.

## Tech stack

| Layer | Choice |
|---|---|
| Frontend | React (Vite), plain `fetch` |
| Backend | Java 17, Spring Boot 3.5, Spring Web, Spring Security, `JdbcTemplate` |
| Auth | JWT (jjwt), BCrypt |
| Database | PostgreSQL 16+ (`tstzrange`, trigger, CTEs, window functions) |
| Tests | JUnit 5, Spring Boot Test, MockMvc |

`JdbcTemplate` is used instead of JPA on purpose: the core logic relies on range types, triggers, savepoints and window functions, which are plain SQL.

## ER diagram

```mermaid
erDiagram
    USERS {
        int user_id PK
        varchar name
        varchar email UK
        varchar role "STUDENT, STAFF, ADMIN"
        varchar password_hash "BCrypt"
    }
    RESOURCES {
        int resource_id PK
        varchar name UK
        varchar type "LAB, HALL, TURF, EQUIPMENT, BOOK"
        int capacity
        boolean active
    }
    RECURRENCE_GROUPS {
        int recurrence_id PK
        varchar rule
        int occurrences
    }
    BOOKINGS {
        int booking_id PK
        int resource_id FK
        int user_id FK
        tstzrange during
        int seats
        varchar status "CONFIRMED, CANCELLED"
        int recurrence_id FK
        timestamptz created_at
    }
    WAITLIST {
        int waitlist_id PK
        int resource_id FK
        int user_id FK
        tstzrange during
        int seats
        varchar status "WAITING, PROMOTED, EXPIRED"
        timestamptz created_at
    }

    USERS ||--o{ BOOKINGS : makes
    RESOURCES ||--o{ BOOKINGS : "is booked in"
    RECURRENCE_GROUPS ||--o{ BOOKINGS : groups
    USERS ||--o{ WAITLIST : joins
    RESOURCES ||--o{ WAITLIST : "has queue for"
```

The rule lives in the database (`sql/schema.sql`): the `peak_seats_used()` function measures peak usage inside a time range, and the `check_booking_capacity()` trigger locks the resource row (`FOR NO KEY UPDATE`) so bookings of one resource are checked one at a time.

## Architecture

```
React  --HTTP + JSON + JWT-->  Controller -> Service -> Repository (JdbcTemplate) --> PostgreSQL
```

SQL exists only in repositories, business rules only in services, HTTP details only in controllers and `GlobalExceptionHandler`.

| Situation | HTTP |
|---|---|
| Not enough free seats (SQLState 23P01) | 409 |
| Recurring series with a conflicting date | 409 (nothing saved) |
| Rule broken (limits, hours, window, cancel cutoff) | 400 |
| Missing, invalid or expired token | 401 |
| Wrong role or not your booking | 403 |
| Row not found | 404 |

## Project structure

```
slotwise-camp/
├── docs/                logo.png, screenshots/
├── sql/                 schema.sql, seed.sql
├── backend/src/main/java/com/booking/
│   ├── controller/      REST endpoints
│   ├── service/         rules, limits, transactions
│   ├── repository/      SQL with JdbcTemplate
│   ├── security/        JWT service and filter
│   ├── config/          security, CORS, demo passwords
│   └── model/ dto/ exception/
└── frontend/            React app (src/pages, src/components, src/api.js)
```

## Setup

### 1. Requirements
JDK 17+, Maven 3.9+, Node 20.19+ (or 22 LTS), PostgreSQL 16+ (with the contrib package for `btree_gist`).

### 2. Create the database
In psql as the superuser:

```sql
CREATE ROLE campus_app WITH LOGIN PASSWORD 'choose_a_password';
CREATE DATABASE campus_booking OWNER campus_app;
\c campus_booking
CREATE EXTENSION IF NOT EXISTS btree_gist;
```

### 3. Create tables and sample data
```
psql -h localhost -U campus_app -d campus_booking -f sql/schema.sql -f sql/seed.sql
```

### 4. Configure the backend secrets
Copy `backend/src/main/resources/application-local.properties.example` to `application-local.properties`:

```properties
spring.datasource.password=YOUR_DB_PASSWORD
app.jwt.secret=A_RANDOM_STRING_OF_AT_LEAST_32_CHARACTERS
app.seed-password=Campus@123
```

This file is in `.gitignore`. `app.seed-password` is a demo-only feature: users without a password get it at startup.

### 5. Run
```
cd backend && mvn spring-boot:run -Dspring-boot.run.profiles=local
```
```
cd frontend && npm install && npm run dev
```
Open http://localhost:5173

### 6. Tests
```
cd backend && mvn clean test
```
Tests use the real database and clean up after themselves. `schema.sql` must be applied first.

## Demo accounts (password `Campus@123`)

| Email | Role |
|---|---|
| ravi@campus.edu | ADMIN |
| meena@campus.edu | STAFF |
| aarav@campus.edu | STUDENT |

## Known limitations

- No registration, refresh tokens, password reset or login rate limiting (an admin creates users)
- The token lives in memory, so a page refresh means logging in again
- Two simultaneous requests from one user could slip one booking past a daily or monthly limit (the seat capacity rule is not affected)
- No notification when someone is promoted from the waitlist
- `GET /api/users` exposes names and emails to any logged-in user
- The demo password initializer is for local use only

## Screenshots

| Screen | Image |
|---|---|
| Login | ![Login](docs/screenshots/01-login.png) |
| Book with seats and free slots | ![Book](docs/screenshots/02-book-seats.png) |
| Several students sharing one lab | ![Sharing](docs/screenshots/03-seat-sharing.png) |
| Conflict with the resource name | ![Conflict](docs/screenshots/04-conflict.png) |
| Recurring booking rolled back | ![Recurring](docs/screenshots/05-recurring-rollback.png) |
| Cancel confirmation | ![Confirm](docs/screenshots/06-cancel-confirm.png) |
| Cancel with waitlist promotion | ![Promotion](docs/screenshots/07-cancel-promotion.png) |
| Staff whole-room booking | ![Staff](docs/screenshots/08-staff-whole-room.png) |
| Reports (admin) | ![Reports](docs/screenshots/09-reports.png) |
| Student view | ![Student](docs/screenshots/10-student-view.png) |
| Tests passing | ![Tests](docs/screenshots/11-tests.png) |
| Cancellation blocked | ![Blocked](docs/screenshots/12-cancel-blocked.png) |
| Equipment booking (no seats) | ![Equipment](docs/screenshots/13-equipment-booking.png) |
| Rules panel (student) | ![Rules](docs/screenshots/14-rules-student.png) |
| Daily limit reached | ![Limit](docs/screenshots/15-limit-reached.png) |
| Capacity badge | ![Badge](docs/screenshots/16-capacity-badge.png) |
| My bookings / All bookings | ![My bookings](docs/screenshots/17-my-bookings.png) |
| Header with logo, usage chips and role badge | ![Header](docs/screenshots/18-user-badge.png) |

## Author

P.Mupplisanjay - B.Tech AI & Data Science