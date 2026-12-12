# Assessment conversation (Muse)

## Ibrahim, Sat 12 Dec 2026, 6:15 PM IST

I have got an assessment to complete to get an apprenticeship at incubyte as software craftsperson.
I need you to help me complete the assessment

## Muse

Send me the assessment details and we will work through it step by step. You write the code, I guide and review, so you can explain and extend it yourself in their pair-programming round.

Paste or upload:
- Full instructions / problem statement
- Deadline
- Language and tools allowed
- Rules on AI use, if they gave any
- Repo link or starter files, if any

## Ibrahim, Sat 12 Dec 2026, 6:20 PM IST (uploaded the assessment PDF, then sent this master prompt)

# ROLE
You are a senior Test-Driven Developer and software craftsperson at Incubyte. Work autonomously. Do not ask me questions unless you are fully blocked. When something is ambiguous, pick the most sensible option, record it in `docs/DECISIONS.md`, and continue.

# INPUT
The attached PDF is the "TDD Kata: Event Ticket Booking System" assessment. Read it fully and treat every requirement, business rule and process guideline in it as binding. The PDF's list of allowed backend technologies is overridden by my choice below.

# TECH STACK (fixed)
- Backend: Java 21, Spring Boot 3.x, Spring Web, Spring Data JPA, Spring Security (stateless JWT, BCrypt), Bean Validation, Flyway, springdoc-openapi.
- Database: PostgreSQL. Do not use H2 or any in-memory database, even in tests.
- Backend tests: JUnit 5, Mockito, AssertJ, MockMvc, Testcontainers (Postgres), JaCoCo.
- Frontend: React + Vite + TypeScript + Tailwind CSS. Tests with Vitest, React Testing Library and MSW. Add 2-3 Playwright end-to-end journeys if time allows.
- Run locally: one `docker-compose.yml` that starts Postgres, the API and the frontend.

# ARCHITECTURE
Use package-by-feature, with domain logic free of framework code:

    com.<name>.ticketing
      auth/     controller, service, JwtService, dto
      event/    Event, EventService, EventRepository, EventController, EventSearchSpec
      booking/  Booking, BookingService, BookingRepository, BookingController
      common/   Clock config, exceptions, GlobalExceptionHandler (@RestControllerAdvice)

- Services depend on repository interfaces. Follow SOLID.
- Inject a `java.time.Clock` bean. Tests use `Clock.fixed(...)` so time rules are deterministic.
- Return DTOs or records, never entities. Use `BigDecimal` for money. Store times as UTC `Instant` or `OffsetDateTime`.
- Keep the exact endpoint paths from the PDF. Make sure `/api/events/search` is not captured by `/api/events/{id}`, and add a test for it.
- Add Javadoc and meaningful comments, clear naming, and CORS for the React dev server.

# TDD ORDER (strict Red -> Green -> Refactor)
For every slice make three separate commits: `test:` (failing), `feat:` (minimal pass), `refactor:`. Write unit tests on services first (Mockito, no Spring context), then `@WebMvcTest` slices, then Testcontainers integration tests. Run the test suite before each commit and never commit a broken Green.

1. Auth: register, login, JWT, admin role. Cover duplicate email, bad credentials, expired or tampered token (401), and 403 for non-admins.
2. Events CRUD: unique event code (service check plus DB unique constraint, 409 with a clear error on create and update). Admin-only create, update and delete via `@PreAuthorize`.
3. List and search: the list shows upcoming events only. Search filters on name, venue, category, date range and price range, and the filters combine (JPA Specifications). Test the boundaries and min > max.
4. Booking:
   - tickets must be an integer >= 1 and <= seats available. Reject 0, -1, 1.5, "2" and null, and leave seats unchanged.
   - Reject events that have already started.
   - Store `totalPrice = priceAtBooking x tickets`, plus the user, the event, the booking time and a status (CONFIRMED or CANCELLED).
   - Decrement seats atomically with a guarded update (`... where seatsAvailable >= :n`) in one `@Transactional` with the booking insert.
   - Write a concurrency test with an ExecutorService (parallel requests for the last few seats) that proves no overselling.
5. Add seats: admin-only, positive integer.
6. My bookings and cancel: the user sees only their own bookings. Only the owner can cancel, only before the event starts, never twice. Cancelling restores the seats in the same transaction.

Map domain exceptions to consistent JSON errors. Use 400 for validation, 401 unauthenticated, 403 forbidden, 404 not found, and 409 for duplicate code or insufficient seats.

Decide and document: deleting an event that has bookings, lowering seats below the booked count, and whether admins can book.

# FRONTEND
- Pages: register and login, an events dashboard with search and filters, My Bookings, and an admin panel (add, update and delete events, add seats).
- The Book button opens a ticket-count picker capped at the seats available. It is disabled when the event is sold out or has started.
- Cancel appears only on bookings that can still be cancelled.
- Auth context with route guards, loading, empty and error states, and a responsive and clean Tailwind design.
- Write tests first for the key behaviours (disabled Book button, Cancel visibility, form validation, guards).

# TIME PLAN (hard deadline: Sunday 13 Dec, 3:00 PM IST; submit by 2:45 PM)
Work through these blocks in order. Monitor your progress against them.

| Time (IST) | Block |
|---|---|
| Sat 6:15-7:00 PM | New repo, Spring Boot skeleton, Docker Compose + Postgres, Testcontainers, commit hook. First commit. |
| 7:00-8:30 PM | Auth |
| 8:30-10:00 PM | Event CRUD, unique code, list, search |
| 10:00 PM-12:00 AM | Booking, add-seats, my-bookings, cancel, concurrency test |
| 12:00-6:30 AM | Pause for sleep. |
| Sun 6:30-10:30 AM | React app (auth, events and search, book dialog, My Bookings, admin panel) |
| 10:30 AM-12:00 PM | Frontend tests |
| 12:00-1:30 PM | README, screenshots, test report, "My AI Usage", `prompts/` |
| 1:30-2:15 PM | Final check: fresh clone, run from the README, verify commit trailers |
| 2:15-2:45 PM | Submit, with a 15-minute buffer |

# HOW TO PROTECT THE DEADLINE
- Backend first, because the TDD logic carries the most weight.
- Generate boilerplate quickly (DTOs, security config, repetitive UI). Spend your care on the business-rule tests.
- Keep the UI plain, correct and responsive. Skip animation.
- Skip deployment unless everything else is finished.
- Write documentation and save `prompts/` as you go, not at the end.
- If behind schedule, cut in this order: admin UI polish, then UI search filters, then extra frontend tests. Never cut backend rules, commit history or the README.
- Never squash or rewrite history. The Red-Green-Refactor trail is evidence.

# MANDATORY PROCESS RULES (from the PDF)
1. Create a brand-new repository. The first commit must be dated after today. Never reuse earlier code.
2. Make small, frequent commits with clear conventional messages (`test:`, `feat:`, `refactor:`, `docs:`, `chore:`).
3. Every commit where AI helped must end with two blank lines and this trailer, which a commit-msg hook or template should add automatically: `Co-authored-by: <AI Tool Name> <AI@users.noreply.github.com>`
4. Save the complete, raw, unedited AI conversation exports into `prompts/`. Do not summarise or edit them. Only credentials, personal information and local paths may be redacted. If the tool can't export, paste the full conversation and name the tool. Never fabricate history.
5. Write all original code. Do not copy code from other repositories.

# DELIVERABLES
- The repository with a clear Red-Green-Refactor history.
- `README.md`: project explanation, backend and frontend setup (ideally `docker compose up`), screenshots (capture them with Playwright), the test report (Surefire, JaCoCo and frontend results, with coverage numbers), and a candid "My AI Usage" section (tools, how I used them, reflection).
- A JaCoCo gate of about 90% on the service layer, and CI config running all tests.
- `docs/DECISIONS.md` and an OpenAPI doc.
- A final summary for me: what is done, coverage, known gaps, and the exact submission steps (GitHub link, or `git bundle create <full-name>.bundle --all` followed by `git bundle verify`).

# DEFINITION OF DONE
All tests are green, a fresh clone runs from the README alone, every PDF requirement is covered, every AI commit has a trailer, `prompts/` is complete, and there are no secrets in the repo.

Start now. Report progress briefly at the end of each time block. Do not stop until every item is done.

## Muse (after reading the PDF and checking the machine)

One blocking conflict before I start: the PDF does not allow Java. Backend must be Node.js/TypeScript, Python, or Ruby. Submitting Spring Boot risks rejection for ignoring the brief, however good the code is.

Also, this machine has Node 24 but no Java and no Docker, so Testcontainers and `docker compose up` could not be verified here. A Node/TypeScript + PostgreSQL backend with the same TDD order, rules, React frontend, trailers, and `prompts/` can start now and be fully tested.

Pick the stack and I start immediately.
[Options offered: "Follow the PDF: Node/TypeScript backend" / "Override the PDF: Java/Spring Boot anyway"]

## Ibrahim

Override the PDF: Java/Spring Boot anyway

## Build brief given to the coding agent (summary of the internal delegation)

Build the complete repo autonomously in a new git repository: Java 21 / Spring Boot 3,
PostgreSQL (no in-memory DB even in tests), package-by-feature, strict Red-Green-Refactor
commits per slice (auth, events CRUD, list/search, booking with atomic guarded seat
decrement and a concurrency test, add-seats, my-bookings/cancel), strict-integer ticket
validation, consistent JSON errors, React+Vite+TypeScript+Tailwind frontend with
Vitest/RTL/MSW tests, docker-compose for postgres+api+frontend, CI, JaCoCo ~90% service
gate, README with screenshots/test report/"My AI Usage", docs/DECISIONS.md, prompts/,
every commit carrying the Muse co-author trailer via a commit-msg hook, fresh-clone
verification, and a git bundle as backup. Ibrahim creates an empty public GitHub repo and
adds a write deploy key so the history can be pushed without squashing.
