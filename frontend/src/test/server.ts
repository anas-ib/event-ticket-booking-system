import { http, HttpResponse } from 'msw';
import { setupServer } from 'msw/node';

// Default handlers keep every test hermetic; individual tests override the
// endpoints they care about with server.use(...). The "*/api" prefix matches
// whatever origin jsdom reports, since api.ts builds absolute URLs.
export const server = setupServer(
  http.get('*/api/events', () => HttpResponse.json([])),
  http.get('*/api/events/search', () => HttpResponse.json([])),
  http.get('*/api/bookings/me', () => HttpResponse.json([])),
);
