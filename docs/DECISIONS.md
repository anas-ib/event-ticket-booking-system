# Decisions

## Stack choice (candid note)
The assessment PDF lists Node.js/TypeScript, Python, or Ruby for the backend. Ibrahim
explicitly chose Java 21 / Spring Boot instead, because Java and Spring Boot are his
strength and the stack he can explain and extend in a pair-programming round. The risk
that this deviates from the PDF list was flagged to him before building and he confirmed
the override. Everything else in the PDF (endpoints, business rules, React + Tailwind
frontend, TDD commit history, AI transparency) is followed as written.

## Ambiguities and the options chosen
- **Deleting an event that has bookings:** rejected with 409. Booking history is preserved;
  an admin must not silently erase records users may rely on.
- **Lowering seats below the booked count:** `seatsAvailable` is the *remaining* seat count.
  Updating it sets the remaining count directly and must be >= 0. Already-booked tickets are
  unaffected, so an admin cannot take seats away from confirmed bookings through this field.
- **Can admins book?** Yes. Booking only requires an authenticated user; the admin role adds
  event-management permissions, it does not remove booking rights.
- **Past events:** an admin may create/update an event whose start time is in the past (data
  entry and correction stay possible), but it cannot be booked, it is excluded from list and
  search, and its bookings can no longer be cancelled.
- **Search scope:** search returns upcoming events only, like the list endpoint, so users are
  never offered events they cannot book. Boundaries are inclusive: an event starting exactly
  at `from`/`to`, or priced exactly at `minPrice`/`maxPrice`, matches. `min > max` (price or
  date) is a 400, not an empty result, so client bugs surface clearly.
- **Upcoming definition:** `startsAt` strictly after now. An event starting exactly now has
  started and cannot be booked.
- **Registration role:** registration always creates a `USER`. There is no way to self-assign
  `ADMIN` through the API. The first admin is seeded on startup from the `ADMIN_EMAIL` /
  `ADMIN_PASSWORD` environment variables when both are set.
- **Duplicate checks are case-insensitive:** event codes and emails are unique ignoring case
  (service check plus a database unique index on `LOWER(...)`), so `CONF-1` and `conf-1`
  cannot both exist.
- **Cancelling someone else's booking:** 403 (the booking exists but is not yours), rather
  than hiding it behind 404. Double cancellation is 409. Cancelling after the event has
  started is 409.
- **Insufficient seats:** 409 (state conflict), while a malformed ticket count (0, negative,
  1.5, "2", null) is 400.
- **Money and time:** `BigDecimal` for prices, `Instant` in UTC for all timestamps.
- **Concurrency:** seats are decremented with a single guarded UPDATE
  (`... WHERE seats_available >= :n`) inside the same transaction as the booking insert, so
  parallel requests cannot oversell. Cancellation uses a guarded status transition so seats
  are restored exactly once.

## AI co-author trailer email
The PDF's example trailer email, `AI@users.noreply.github.com`, maps on GitHub to an
unrelated user (@ai), who was incorrectly credited as co-author on the first commits.
The trailer was changed to `Co-authored-by: Muse <noreply@muse.ai>` and the existing
commit messages were rewritten to match. AI transparency is unchanged: AI-assisted
commits carry the Muse co-author trailer, with one exception, docs commit `84bea40`
(appending the conversation to `prompts/`), where the hook did not run and Ibrahim
chose to leave the commit as is rather than rewrite history again. `prompts/` still
quotes the original instructions verbatim.
