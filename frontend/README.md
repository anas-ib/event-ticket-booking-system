# Event Ticket Booking — Frontend

React + Vite + TypeScript + Tailwind CSS (v4) frontend for the event ticket
booking backend.

## Run

```bash
npm install
npm run dev     # http://localhost:5173
npm test        # Vitest + React Testing Library + MSW
npm run build   # type-check + production build
```

## API connection

The API base URL is `VITE_API_BASE_URL`, defaulting to `/api`. In dev, Vite
proxies `/api/*` to `http://localhost:8080/*` (see `vite.config.ts`), so start
the backend on port 8080 or set `VITE_API_BASE_URL` (see `.env.example`).

Auth: the JWT is stored in localStorage as `ticketing_token` and the signed-in
user JSON as `ticketing_user`; requests send `Authorization: Bearer <token>`.

## Pages

- `/login`, `/register` — validated auth forms
- `/` — events dashboard with search/filter and ticket booking (login required)
- `/my-bookings` — own bookings, cancel while confirmed and not started
- `/admin` — event create/edit/delete and add-seats (ADMIN role only)
