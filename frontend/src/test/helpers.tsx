import { render } from '@testing-library/react';
import { MemoryRouter } from 'react-router-dom';
import App from '../App';
import type { Booking, EventDto, Role, User } from '../api';

// Shared test fixtures. Dates are computed relative to "now" so the suite
// stays deterministic whenever it runs (future = bookable, past = started).

export function daysFromNow(days: number): string {
  const date = new Date();
  date.setDate(date.getDate() + days);
  return date.toISOString();
}

export function makeEvent(overrides: Partial<EventDto> = {}): EventDto {
  return {
    id: 1,
    code: 'EVT-1',
    name: 'Rock Night',
    venue: 'City Arena',
    category: 'Music',
    startsAt: daysFromNow(7),
    ticketPrice: 499,
    seatsAvailable: 10,
    ...overrides,
  };
}

export function makeBooking(overrides: Partial<Booking> = {}): Booking {
  return {
    id: 1,
    eventId: 1,
    eventCode: 'EVT-1',
    eventName: 'Rock Night',
    venue: 'City Arena',
    startsAt: daysFromNow(7),
    tickets: 2,
    totalPrice: 998,
    bookedAt: daysFromNow(-1),
    status: 'CONFIRMED',
    ...overrides,
  };
}

export function makeUser(role: Role = 'USER'): User {
  return { id: 1, name: 'Test User', email: 'user@example.com', role };
}

/** Pretend a user is already signed in (token + user JSON in localStorage). */
export function seedAuth(role: Role = 'USER'): User {
  const user = makeUser(role);
  localStorage.setItem('ticketing_token', 'test-token');
  localStorage.setItem('ticketing_user', JSON.stringify(user));
  return user;
}

/** Render the whole app at a route, exactly as main.tsx does (minus BrowserRouter). */
export function renderApp(route = '/') {
  return render(
    <MemoryRouter initialEntries={[route]}>
      <App />
    </MemoryRouter>,
  );
}
