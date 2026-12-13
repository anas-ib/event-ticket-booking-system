# Event Ticket Booking System

Incubyte Software Craftsperson assessment (TDD Kata): a full-stack event ticket booking
system built test-first, with a clear Red-Green-Refactor commit history.

- **Backend:** Java 21, Spring Boot 3.4, Spring Web, Spring Data JPA, Spring Security
  (stateless JWT + BCrypt), Bean Validation, Flyway, springdoc-openapi, PostgreSQL.
- **Frontend:** React + Vite + TypeScript + Tailwind CSS.
- **Tests:** JUnit 5, Mockito, AssertJ, MockMvc, Testcontainers (PostgreSQL), JaCoCo;
  Vitest + React Testing Library + MSW; Playwright end-to-end journeys.

> **Stack note (candid):** the assessment PDF lists Node.js/TypeScript, Python, or Ruby
> for the backend. I chose Java/Spring Boot because it is my strength and the stack I can
> explain and extend in a pair-programming round. The deviation was a deliberate, recorded
> decision (see `docs/DECISIONS.md`); every other requirement — endpoints, business rules,
> React + Tailwind frontend, TDD history, AI transparency — follows the PDF.

## What it does

- Register and log in with JWT authentication. Registration always creates a `USER`;
  the first `ADMIN` is seeded from environment variables.
- Admins create, update, delete events and add seats. Event codes are unique
  case-insensitively (service check + database unique index), duplicates return 409.
- Everyone logged in can list upcoming events and search by name, venue, category,
  date range and price range (filters combine, bounds inclusive).
- Booking validates the ticket count strictly (whole number >= 1; `0`, `-1`, `1.5`,
  `"2"` and `null` are all rejected with 400 and seats do not move), rejects events that
  have already started, stores `totalPrice = price at booking x tickets`, and decrements
  seats with a single guarded UPDATE inside the same transaction as the booking insert,
  so parallel requests cannot oversell (proven by a concurrency test).
- Users see only their own bookings and can cancel only their own, only before the event
  starts, and never twice; cancelling returns the seats in the same transaction.
- Consistent JSON errors: `{timestamp, status, error, message, path}` plus
  `fieldErrors` for validation. 400 validation, 401 unauthenticated/bad credentials/
  expired or tampered token, 403 forbidden, 404 not found, 409 conflicts.

## Architecture

Package-by-feature, services depend on repository interfaces, DTO records at the API
boundary (entities are never returned), `BigDecimal` money, UTC `Instant` timestamps,
and an injected `java.time.Clock` so time rules are deterministic in tests.

```
backend/src/main/java/com/ibrahimanas/ticketing
  auth/     register/login, JwtService, security config, admin seeding
  event/    Event, CRUD, list/search (JPA Specifications), add-seats
  booking/  Booking, book / my-bookings / cancel
  common/   Clock config, exceptions, global error handler, strict-integer parsing
frontend/src
  pages/    Login, Register, Dashboard (search + book), My Bookings, Admin
  api.ts    typed API client;  auth.tsx  auth context + route guards
```

## Run it

### Docker Compose (Postgres + API + frontend)

```bash
docker compose up --build
```

- Frontend: http://localhost:3000
- API: http://localhost:8080 (Swagger UI at http://localhost:8080/swagger-ui.html)
- Seeded local admin: `admin@example.com` / `Admin@12345`
  (local demo credentials from `docker-compose.yml`; override `ADMIN_EMAIL`,
  `ADMIN_PASSWORD` and `JWT_SECRET` for any real deployment).

### Local development

```bash
# PostgreSQL (or: docker compose up postgres)
createdb ticketing   # user/password ticketing/ticketing by default, see .env.example

cd backend && mvn spring-boot:run        # API on :8080
cd frontend && npm ci && npm run dev     # UI on :5173, proxies /api to :8080
```

Configuration is via environment variables: `DB_URL`, `DB_USERNAME`, `DB_PASSWORD`,
`JWT_SECRET`, `ADMIN_EMAIL`, `ADMIN_PASSWORD`, `CORS_ALLOWED_ORIGINS` (see `.env.example`).
No real secrets are committed; defaults are local-development only.

## API

| Method | Path | Who | Purpose |
|---|---|---|---|
| POST | `/api/auth/register` | public | Register (always USER), returns JWT |
| POST | `/api/auth/login` | public | Log in, returns JWT |
| POST | `/api/events` | ADMIN | Add an event |
| GET | `/api/events` | logged in | List upcoming events |
| GET | `/api/events/search?name&venue&category&from&to&minPrice&maxPrice` | logged in | Search upcoming events |
| PUT | `/api/events/{id}` | ADMIN | Update an event |
| DELETE | `/api/events/{id}` | ADMIN | Delete (409 if it has bookings) |
| POST | `/api/events/{id}/book` | logged in | Book tickets `{ "tickets": 2 }` |
| POST | `/api/events/{id}/add-seats` | ADMIN | Add seats `{ "seats": 50 }` |
| GET | `/api/bookings/me` | logged in | My bookings |
| POST | `/api/bookings/{id}/cancel` | owner | Cancel a booking |

OpenAPI document: `/v3/api-docs`, Swagger UI: `/swagger-ui.html`.
Design decisions for every ambiguous rule are in `docs/DECISIONS.md`.

## Screenshots

Captured with Playwright from the built frontend using sample API data
(`frontend/scripts/screenshots.mjs`).

![Login](docs/screenshots/login.png)
![Events dashboard](docs/screenshots/dashboard.png)
![My bookings](docs/screenshots/my-bookings.png)
![Admin panel](docs/screenshots/admin.png)

## Tests

```bash
cd backend && mvn verify        # unit + MockMvc + Testcontainers integration + JaCoCo gate
cd frontend && npm test         # Vitest + React Testing Library + MSW
cd frontend && npm run build
cd frontend && npm run test:e2e # Playwright, needs the stack running
```

Integration tests use a real PostgreSQL: Testcontainers when Docker is available (CI),
or a local database when `TEST_DB_URL` is set, e.g.
`TEST_DB_URL=jdbc:postgresql://localhost:5432/ticketing_test mvn verify`.
No in-memory database is used anywhere. CI (`.github/workflows/ci.yml`) runs backend
`mvn verify` and frontend test + build on every push.

### Test report (12 Dec 2026)

- Backend: **92 tests passed** in `mvn verify` (service unit tests, MockMvc slice
  tests, and 6 PostgreSQL integration tests: full API flow + concurrency/no-oversell).
  Integration tests run under Testcontainers in CI, or locally with `TEST_DB_URL`
  pointing at a real PostgreSQL (TCP or Unix socket).
- JaCoCo service-layer line coverage (gate: 90%, enforced in `mvn verify`):
  AuthService 100%, JwtService 100%, EventService 98%, BookingService 100%.
  Overall backend line coverage 96%.
- Frontend: **25 tests passed** (5 files), production build succeeds.

## My AI Usage

**Tool used:** Muse (Muse Spark), throughout, as the assessment encourages. I was on
the free version, with no paid subscription. When I checked during the build, my usage
stood at only 2% of the free weekly limit.

**How I used it:** I used Muse as a fully autonomous coding agent, but I did not just
give one prompt and disappear. I wrote the master prompt myself, with the stack,
architecture, TDD order, business rules and time plan fixed in it, and after that I
stayed involved while it worked. Muse built the project slice by slice and reported
back after each block, and I kept checking the commits as they landed on GitHub, along
with the test results and the CI status. My part was the direction and the decisions.
When Muse flagged that the PDF does not list Java as a backend option, I took the call
to still go with Java and Spring Boot because that is my strongest stack. I created the
GitHub repo, added the deploy key, and sorted the network permissions so the commits
could be pushed with the full history. When I opened the repo page and saw a stranger
showing as co-author because of the trailer format in the PDF, I raised it and decided
to fix the trailer and rewrite those early commits. Later I also decided to leave one
docs commit (`84bea40`, appending the conversation to `prompts/`) as is when it missed
the trailer, instead of rewriting history again. So to be clear, Muse generated most
of the code, tests and documentation, and I did not write the code line by line. What I
did was set the brief, follow the work commit by commit, check the output that was
visible to me, and make every decision where there was a conflict. AI-assisted commits
carry the trailer `Co-authored-by: Muse <noreply@muse.ai>` (added by the
`.githooks/commit-msg` hook), apart from that one docs commit mentioned above. The raw
conversation is in `prompts/`.

**Reflection:** Honestly, the biggest help from AI was speed. DTOs, security config and
the repetitive parts of the UI would have taken me a lot of time, and because that part
was fast, I could spend my attention on the actual rules, like rejecting ticket counts
like 1.5 or "2", and making sure two people cannot book the same last seat. But I also
saw the other side of it. When I gave the brief, Muse first pointed out that the PDF
does not even list Java as a backend option. I still chose Java because that is where I
am strongest, and I know that is a risk I am taking. Later, when I opened the GitHub
page, I noticed a stranger was showing as co-author on my commits because of the trailer
format in the PDF. That one I caught myself, and we fixed it. So my learning is simple:
AI will do exactly what you tell it, even when the instruction itself has a mistake in
it. Checking the output is still my job. The other risk is code that I cannot explain.
I do not want to submit something and then go blank when someone asks me how the booking
flow works, so before the interview I am going through the main flows myself, especially
the atomic seat decrement and the cancel flow. Next time, I would also run the database
integration tests earlier instead of finding CI issues at the end.

## Submission

- GitHub: https://github.com/anas-ib/event-ticket-booking-system
- Or as a bundle: `git bundle create Ibrahim-Anas.bundle --all`, check with
  `git bundle verify Ibrahim-Anas.bundle`, and upload the bundle file.
