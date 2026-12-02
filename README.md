<p align="center">
  <img src="frontend/public/logo.png" alt="SlotWise-Camp" height="140" />
</p>

<h1 align="center">SlotWise-Camp</h1>
<p align="center"><em>Smart Slots. Seamless Campus.</em></p>

<p align="center">
  <img alt="React" src="https://img.shields.io/badge/React-19-61DAFB?logo=react&logoColor=white" />
  <img alt="Vite" src="https://img.shields.io/badge/Vite-8-646CFF?logo=vite&logoColor=white" />
  <img alt="Java" src="https://img.shields.io/badge/Java-17-ED8B00?logo=openjdk&logoColor=white" />
  <img alt="Spring Boot" src="https://img.shields.io/badge/Spring_Boot-3.5-6DB33F?logo=springboot&logoColor=white" />
  <img alt="PostgreSQL" src="https://img.shields.io/badge/PostgreSQL-16-4169E1?logo=postgresql&logoColor=white" />
  <img alt="JWT" src="https://img.shields.io/badge/Auth-JWT-000000?logo=jsonwebtokens&logoColor=white" />
</p>

SlotWise-Camp is a full-stack campus resource booking app built with React, Spring Boot and PostgreSQL. Students and staff book labs, halls, sports turf, equipment and reference books, share rooms by seat, set up recurring weekly bookings and join waitlists. Admins manage users and resources and read usage reports.

The main idea: **overbooking is prevented by PostgreSQL, not by Java `if` checks.** Each booking uses a number of `seats` of a resource. A `BEFORE INSERT` trigger locks the resource row and rejects the booking if the peak seat usage in that time range would exceed the capacity. PostgreSQL raises SQLState `23P01`, the repository converts it into a `BookingConflictException`, and the API answers **HTTP 409**.

## Live Demo

**[Open SlotWise-Camp](https://slotwise-camp.pages.dev/)**

> **Note:** the backend runs on Render's free tier, which sleeps after a period of inactivity. The first request after that can take **30–50 seconds** while the server wakes up. After that, the app responds normally.

**Demo accounts** (local setup, password `Campus@123`):

| Email | Role |
| --- | --- |
| ravi@campus.edu | ADMIN |
| meena@campus.edu | STAFF |
| aarav@campus.edu | STUDENT |

## Screenshots

### Getting in

<table>
  <tr>
    <td width="50%" align="center" valign="top"><img src="docs/screenshots/01-login.png" alt="Login" width="100%" /><br /><sub><b>Login</b></sub></td>
    <td width="50%" align="center" valign="top"><img src="docs/screenshots/10-student-view.png" alt="Student view" width="100%" /><br /><sub><b>Student view: only the tabs a student may use</b></sub></td>
  </tr>
  <tr>
    <td width="100%" align="center" valign="top" colspan="2"><img src="docs/screenshots/18-user-badge.png" alt="Header with logo, usage chips and role badge" width="100%" /><br /><sub><b>Header with logo, usage chips and role badge</b></sub></td>
  </tr>
  <tr>
    <td width="100%" align="center" valign="top" colspan="2"><img src="docs/screenshots/14-rules-student.png" alt="Instructions card for a student" width="100%" /><br /><sub><b>Instructions card for a student</b></sub></td>
  </tr>
</table>

### Booking

<table>
  <tr>
    <td width="50%" align="center" valign="top"><img src="docs/screenshots/02-book-seats.png" alt="Book with seats and free slots" width="100%" /><br /><sub><b>Book with seats and free slots</b></sub></td>
    <td width="50%" align="center" valign="top"><img src="docs/screenshots/03-seat-sharing.png" alt="Several users sharing one lab" width="100%" /><br /><sub><b>Several users sharing one lab</b></sub></td>
  </tr>
  <tr>
    <td width="50%" align="center" valign="top"><img src="docs/screenshots/04-conflict.png" alt="Conflict with the resource name" width="100%" /><br /><sub><b>Conflict with the resource name</b></sub></td>
    <td width="50%" align="center" valign="top"><img src="docs/screenshots/05-recurring-rollback.png" alt="Recurring booking rolled back" width="100%" /><br /><sub><b>Recurring booking rolled back</b></sub></td>
  </tr>
  <tr>
    <td width="50%" align="center" valign="top"><img src="docs/screenshots/08-staff-whole-room.png" alt="Staff whole-room booking" width="100%" /><br /><sub><b>Staff whole-room booking</b></sub></td>
    <td width="50%" align="center" valign="top"><img src="docs/screenshots/13-equipment-booking.png" alt="Equipment booking, no seats" width="100%" /><br /><sub><b>Equipment booking, no seats</b></sub></td>
  </tr>
  <tr>
    <td width="50%" align="center" valign="top"><img src="docs/screenshots/16-capacity-badge.png" alt="Resource picker with capacity badge" width="100%" /><br /><sub><b>Resource picker with capacity badge</b></sub></td>
    <td width="50%" align="center" valign="top"><img src="docs/screenshots/15-limit-reached.png" alt="Daily limit reached" width="100%" /><br /><sub><b>Daily limit reached</b></sub></td>
  </tr>
</table>

### Bookings, cancellation and waitlist

<table>
  <tr>
    <td width="50%" align="center" valign="top"><img src="docs/screenshots/17-my-bookings.png" alt="My bookings and All bookings" width="100%" /><br /><sub><b>My bookings and All bookings</b></sub></td>
    <td width="50%" align="center" valign="top"><img src="docs/screenshots/12-cancel-blocked.png" alt="Cancellation blocked" width="100%" /><br /><sub><b>Cancellation blocked</b></sub></td>
  </tr>
  <tr>
    <td width="50%" align="center" valign="top"><img src="docs/screenshots/06-cancel-confirm.png" alt="Cancel confirmation" width="100%" /><br /><sub><b>Cancel confirmation</b></sub></td>
    <td width="50%" align="center" valign="top"><img src="docs/screenshots/06b-cancel-confirmed.png" alt="Booking cancelled" width="100%" /><br /><sub><b>Booking cancelled</b></sub></td>
  </tr>
  <tr>
    <td width="50%" align="center" valign="top"><img src="docs/screenshots/07-cancel-promotion.png" alt="Cancel with waitlist promotion" width="100%" /><br /><sub><b>Cancel with waitlist promotion</b></sub></td>
    <td width="50%"></td>
  </tr>
</table>

### Admin and tests

<table>
  <tr>
    <td width="50%" align="center" valign="top"><img src="docs/screenshots/19-users-admin.png" alt="Users tab (admin)" width="100%" /><br /><sub><b>Users tab (admin)</b></sub></td>
    <td width="50%" align="center" valign="top"><img src="docs/screenshots/20-resource-page.png" alt="Resources tab (admin)" width="100%" /><br /><sub><b>Resources tab (admin)</b></sub></td>
  </tr>
  <tr>
    <td width="50%" align="center" valign="top"><img src="docs/screenshots/09-reports.png" alt="Reports (admin)" width="100%" /><br /><sub><b>Reports (admin)</b></sub></td>
    <td width="50%" align="center" valign="top"><img src="docs/screenshots/11-tests.png" alt="59 tests passing" width="100%" /><br /><sub><b>59 tests passing</b></sub></td>
  </tr>
</table>

## Features

- **Accounts:** JWT login with BCrypt-hashed passwords and three roles: STUDENT, STAFF and ADMIN
- **Booking:** seat-based booking with a capacity-aware trigger (shared rooms, whole-room bookings, single items)
- **Free-slot search:** shows free seats per slot and hides time that has already passed
- **Recurring bookings:** weekly series saved in ONE transaction (`@Transactional` + savepoints), all or nothing, with the failed dates listed
- **Waitlist:** auto-promotion on cancellation, in the same transaction (`FOR UPDATE SKIP LOCKED`)
- **Cancellation:** soft cancel with a confirmation dialog; closes 1 hour before the start (ADMIN exempt)
- **Limits:** per-role daily and monthly booking limits and a booking window (30 days, 90 for admins)
- **Live feedback:** a role-based instructions card and a usage counter in the header
- **Bookings views:** "My bookings" and "All bookings", with a Series column and an auto-promoted highlight
- **Users (admin):** create users and set a user's password
- **Resources (admin):** add resources and activate or deactivate them
- **Reports (admin):** utilization, peak hours, top users and cancellation rate, using CTEs and window functions
- **About page:** what the app is, how it is built and who built it
- **Tests:** 59 JUnit 5 / MockMvc tests, including concurrency tests (10 threads)

## Resource types

| Kind | Examples | Capacity | Booking |
| --- | --- | --- | --- |
| Shareable spaces | Labs, halls, turf | many seats | students book seats, staff book seats or the whole room |
| Exclusive items | Projector, camera, reference book copy | 1 | one holder at a time |

Items are reserved for hours within a day. Multi-day loans are not supported.

## Role rules

| Rule | STUDENT | STAFF | ADMIN |
| --- | --- | --- | --- |
| Seats per booking | 1 to min(10, half the capacity) | 1 to capacity, or the whole room | same as staff |
| Whole room | no (contact Staff) | yes | yes |
| Max booking length | 2 h | 4 h | 4 h |
| Bookings you can make per day | 2 | 4 | no limit |
| Bookings you can make per month | 20 | 30 | no limit |
| Book ahead | 30 days | 30 days | 90 days |
| Cancel | own, up to 1 h before start | own, up to 1 h before start | any, until the booking ends |
| Manage users, resources and reports | no | no | yes |

- Operating hours are 08:00 to 20:00 IST, same-day bookings only, no bookings in the past.
- Limits count bookings by **when they were made**, not the slot date, so booking next week doesn't bypass the daily limit.
- A recurring series counts as one booking. Cancelled bookings still count.
- A waitlist promotion counts towards the promoted user's quota; a user at a limit stays on the waitlist.
- The caller is always taken from the verified JWT. A `userId` in a request body is ignored.

## Tech stack

| Layer | Technology |
| --- | --- |
| Frontend | React (Vite), plain `fetch`, hand-written CSS |
| Backend | Java 17, Spring Boot 3.5, Spring Web, Spring Security, `JdbcTemplate` |
| Auth | JWT (jjwt), BCrypt |
| Database | PostgreSQL 16+ (`tstzrange`, trigger, CTEs, window functions) |
| Tests | JUnit 5, Spring Boot Test, MockMvc |

`JdbcTemplate` is used instead of JPA on purpose: the core logic relies on range types, triggers, savepoints and window functions, which are plain SQL.

## UI design

The interface follows a clean scheduling-SaaS style: white canvas, near-black primary buttons, Inter typography, 8/12/16px radii, hairline borders, a pill-style tab group and a dark footer. The tokens are written in `frontend/DESIGN.md` (a community-made spec that approximates the Cal.com marketing site, not an official Cal.com file) and applied in `frontend/src/index.css`, `frontend/src/App.css` and `frontend/src/pages/AboutPage.css`. 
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
| --- | --- |
| Not enough free seats (SQLState 23P01) | 409 |
| Recurring series with a conflicting date | 409 (nothing saved) |
| Duplicate email or resource name | 409 |
| Rule broken (limits, hours, window, cancel cutoff) or invalid input | 400 |
| Missing, invalid or expired token | 401 |
| Wrong role or not your booking | 403 |
| Row not found | 404 |

## Project structure

```
slotwise-camp/
├── docs/                    logo.png, screenshots/
├── sql/                     schema.sql, seed.sql
├── backend/                 Spring Boot API (http://localhost:8080)
│   └── src/main/java/com/booking/
│       ├── controller/      REST endpoints
│       ├── service/         rules, limits, transactions
│       ├── repository/      SQL with JdbcTemplate
│       ├── security/        JWT service and filter
│       ├── config/          security, CORS, demo passwords
│       └── model/ dto/ exception/
└── frontend/                React + Vite (http://localhost:5173)
    ├── DESIGN.md            design tokens used by the UI
    ├── public/              logo.png, icon.png
    └── src/
        ├── pages/           Login, Book, Recurring, Waitlist, Bookings,
        │                    Resources, Users, Reports, About
        ├── components/      Logo, Dialog, SeatsInput, ResourceSelect,
        │                    RulesPanel, UsageBar
        ├── api.js           fetch wrapper with the JWT
        ├── App.jsx          login gate, tabs and layout
        └── index.css, App.css
```

## Getting started

**Prerequisites:** JDK 17+, Maven 3.9+, Node 20.19+ (or 22 LTS), and PostgreSQL 16+ with the contrib package (for `btree_gist`).

**1. Clone the repository**

```bash
git clone https://github.com/muppli-sanjay/slotwise-camp.git
cd slotwise-camp
```

**2. Create the database** (in psql as the superuser)

```sql
CREATE ROLE campus_app WITH LOGIN PASSWORD 'choose_a_password';
CREATE DATABASE campus_booking OWNER campus_app;
\c campus_booking
CREATE EXTENSION IF NOT EXISTS btree_gist;
```

**3. Create the tables and sample data**

```bash
psql -h localhost -U campus_app -d campus_booking -f sql/schema.sql -f sql/seed.sql
```

**4. Configure the backend secrets**

Create `backend/src/main/resources/application-local.properties` (it is in `.gitignore`):

```properties
spring.datasource.password=YOUR_DB_PASSWORD
app.jwt.secret=A_RANDOM_STRING_OF_AT_LEAST_32_CHARACTERS
app.seed-password=Campus@123
```

`app.seed-password` is a demo-only feature: users without a password get it at startup.

**5. Start the backend**

```bash
cd backend
mvn spring-boot:run -Dspring-boot.run.profiles=local
```

**6. Start the frontend** (in a second terminal)

```bash
cd frontend
npm install
npm run dev
```

Open http://localhost:5173 and log in with a demo account.

**7. Run the tests** (the database from step 3 must exist)

```bash
cd backend
mvn clean test
```

Expected result: 59 tests pass. Tests use the real database and clean up after themselves.

### Configuration

| File | Setting | Purpose |
| --- | --- | --- |
| `application-local.properties` | `spring.datasource.password` | password of the `campus_app` database role |
| `application-local.properties` | `app.jwt.secret` | secret used to sign login tokens (at least 32 characters) |
| `application-local.properties` | `app.seed-password` | demo password given to users that have none |
| `application.properties` | `server.port` | API port (default 8080) |
| `application.properties` | `app.jwt.expiration-minutes` | token lifetime (default 60) |
| `frontend/.env` | `VITE_API_URL` | API address (default `http://localhost:8080`) |

## Known limitations

- No registration, refresh tokens, token revocation (a password change does not end existing sessions), password reset by email or login rate limiting; an admin creates users
- The token lives in memory, so a page refresh means logging in again
- Two simultaneous requests from one user could slip one booking past a daily or monthly limit (the seat capacity rule is not affected)
- No notification when someone is promoted from the waitlist
- `GET /api/users` exposes names and emails to any logged-in user
- The demo password initializer is for local use only

## Author

**Mupplisanjay P** - B.Tech AI & Data Science

## License

This project is released under the [MIT License](LICENSE).