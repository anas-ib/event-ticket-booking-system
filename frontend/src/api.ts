// Thin typed wrapper around the backend REST API.
// Base URL comes from VITE_API_BASE_URL, defaulting to the relative "/api"
// (which Vite proxies to the backend in dev). The JWT is read from
// localStorage on every request so login/logout take effect immediately.

export type Role = 'USER' | 'ADMIN';

export interface User {
  id: number;
  name: string;
  email: string;
  role: Role;
}

export interface AuthResponse {
  token: string;
  tokenType: string;
  user: User;
}

export interface EventDto {
  id: number;
  code: string;
  name: string;
  venue: string;
  category: string;
  startsAt: string; // ISO date-time
  ticketPrice: number;
  seatsAvailable: number;
}

export interface Booking {
  id: number;
  eventId: number;
  eventCode: string;
  eventName: string;
  venue: string;
  startsAt: string; // ISO date-time
  tickets: number;
  totalPrice: number;
  bookedAt: string; // ISO date-time
  status: 'CONFIRMED' | 'CANCELLED';
}

export interface EventInput {
  code: string;
  name: string;
  venue: string;
  category: string;
  startsAt: string;
  ticketPrice: number;
  seatsAvailable: number;
}

export interface EventSearchParams {
  name?: string;
  venue?: string;
  category?: string;
  from?: string;
  to?: string;
  minPrice?: string;
  maxPrice?: string;
}

export const TOKEN_KEY = 'ticketing_token';
export const USER_KEY = 'ticketing_user';

const API_BASE = import.meta.env.VITE_API_BASE_URL ?? '/api';

/**
 * Resolve a request path to an absolute URL. A relative base like "/api" is
 * prefixed with the page origin so fetch (and MSW in tests) always see a
 * full URL.
 */
function urlFor(path: string): string {
  if (/^https?:\/\//.test(API_BASE)) return `${API_BASE}${path}`;
  const origin = typeof window !== 'undefined' ? window.location.origin : '';
  return `${origin}${API_BASE}${path}`;
}

async function request<T>(path: string, options: RequestInit = {}): Promise<T> {
  const token = localStorage.getItem(TOKEN_KEY);
  const headers: Record<string, string> = {
    'Content-Type': 'application/json',
    ...(options.headers as Record<string, string> | undefined),
  };
  if (token) headers.Authorization = `Bearer ${token}`;

  let response: Response;
  try {
    response = await fetch(urlFor(path), { ...options, headers });
  } catch {
    throw new Error('Could not reach the server. Please try again.');
  }

  if (!response.ok) {
    // Backend errors are JSON like { message: "...", ... } — surface message.
    let message = `Request failed (${response.status})`;
    try {
      const body = (await response.json()) as { message?: string };
      if (body?.message) message = body.message;
    } catch {
      // Non-JSON error body: keep the generic message above.
    }
    throw new Error(message);
  }

  // Tolerate empty bodies (204, or a bare 200 from DELETE) as well as JSON.
  const text = await response.text();
  return (text ? JSON.parse(text) : undefined) as T;
}

function jsonBody(data: unknown): RequestInit {
  return { method: 'POST', body: JSON.stringify(data) };
}

export const api = {
  register(name: string, email: string, password: string): Promise<AuthResponse> {
    return request<AuthResponse>('/auth/register', jsonBody({ name, email, password }));
  },

  login(email: string, password: string): Promise<AuthResponse> {
    return request<AuthResponse>('/auth/login', jsonBody({ email, password }));
  },

  listEvents(): Promise<EventDto[]> {
    return request<EventDto[]>('/events');
  },

  searchEvents(params: EventSearchParams): Promise<EventDto[]> {
    const query = new URLSearchParams();
    (Object.entries(params) as [string, string | undefined][]).forEach(([key, value]) => {
      if (value !== undefined && value.trim() !== '') query.set(key, value.trim());
    });
    const qs = query.toString();
    return request<EventDto[]>(`/events/search${qs ? `?${qs}` : ''}`);
  },

  createEvent(input: EventInput): Promise<EventDto> {
    return request<EventDto>('/events', jsonBody(input));
  },

  updateEvent(id: number, input: EventInput): Promise<EventDto> {
    return request<EventDto>(`/events/${id}`, {
      method: 'PUT',
      body: JSON.stringify(input),
    });
  },

  deleteEvent(id: number): Promise<void> {
    return request<void>(`/events/${id}`, { method: 'DELETE' });
  },

  bookEvent(eventId: number, tickets: number): Promise<Booking> {
    return request<Booking>(`/events/${eventId}/book`, jsonBody({ tickets }));
  },

  addSeats(eventId: number, seats: number): Promise<EventDto> {
    return request<EventDto>(`/events/${eventId}/add-seats`, jsonBody({ seats }));
  },

  myBookings(): Promise<Booking[]> {
    return request<Booking[]>('/bookings/me');
  },

  cancelBooking(bookingId: number): Promise<Booking> {
    return request<Booking>(`/bookings/${bookingId}/cancel`, { method: 'POST' });
  },
};
