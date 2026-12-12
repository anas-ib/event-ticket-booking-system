import { useCallback, useEffect, useState } from 'react';
import type { FormEvent } from 'react';
import { api } from '../api';
import type { EventDto } from '../api';
import {
  ErrorBanner,
  Field,
  PageShell,
  SuccessBanner,
  formatDateTime,
  formatPrice,
  inputClass,
  primaryButtonClass,
  secondaryButtonClass,
} from '../components/ui';

interface Filters {
  name: string;
  venue: string;
  category: string;
  from: string;
  to: string;
  minPrice: string;
  maxPrice: string;
}

const EMPTY_FILTERS: Filters = {
  name: '',
  venue: '',
  category: '',
  from: '',
  to: '',
  minPrice: '',
  maxPrice: '',
};

export default function DashboardPage() {
  const [events, setEvents] = useState<EventDto[]>([]);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState('');
  const [notice, setNotice] = useState('');
  const [filters, setFilters] = useState<Filters>(EMPTY_FILTERS);
  // Which event's ticket picker is open, and the chosen ticket count.
  const [bookingEventId, setBookingEventId] = useState<number | null>(null);
  const [ticketCount, setTicketCount] = useState(1);
  const [bookingError, setBookingError] = useState('');
  const [bookingBusy, setBookingBusy] = useState(false);

  const loadEvents = useCallback(async () => {
    setLoading(true);
    setError('');
    try {
      setEvents(await api.listEvents());
    } catch (err) {
      setError(err instanceof Error ? err.message : 'Could not load events');
    } finally {
      setLoading(false);
    }
  }, []);

  useEffect(() => {
    void loadEvents();
  }, [loadEvents]);

  async function handleSearch(event: FormEvent) {
    event.preventDefault();
    setLoading(true);
    setError('');
    try {
      // Date inputs give yyyy-MM-dd; widen them to full-day ISO date-times
      // so the backend's from/to bounds include the whole selected days.
      setEvents(
        await api.searchEvents({
          name: filters.name,
          venue: filters.venue,
          category: filters.category,
          from: filters.from ? `${filters.from}T00:00:00` : '',
          to: filters.to ? `${filters.to}T23:59:59` : '',
          minPrice: filters.minPrice,
          maxPrice: filters.maxPrice,
        }),
      );
    } catch (err) {
      setError(err instanceof Error ? err.message : 'Search failed');
    } finally {
      setLoading(false);
    }
  }

  function handleClear() {
    setFilters(EMPTY_FILTERS);
    void loadEvents();
  }

  function openPicker(eventId: number) {
    setBookingEventId(eventId);
    setTicketCount(1);
    setBookingError('');
    setNotice('');
  }

  async function confirmBooking(eventItem: EventDto) {
    if (ticketCount < 1 || ticketCount > eventItem.seatsAvailable) {
      setBookingError(`Choose between 1 and ${eventItem.seatsAvailable} tickets`);
      return;
    }
    setBookingBusy(true);
    setBookingError('');
    try {
      await api.bookEvent(eventItem.id, ticketCount);
      setBookingEventId(null);
      setNotice(`Booking confirmed for ${eventItem.name}`);
      await loadEvents(); // refresh seat counts
    } catch (err) {
      setBookingError(err instanceof Error ? err.message : 'Booking failed');
    } finally {
      setBookingBusy(false);
    }
  }

  const setFilter = (key: keyof Filters) => (e: { target: { value: string } }) =>
    setFilters((prev) => ({ ...prev, [key]: e.target.value }));

  return (
    <PageShell title="Upcoming Events">
      <form
        onSubmit={handleSearch}
        className="mb-6 grid grid-cols-1 gap-4 rounded-lg bg-white p-4 shadow sm:grid-cols-2 lg:grid-cols-4"
      >
        <Field label="Name" value={filters.name} onChange={setFilter('name')} />
        <Field label="Venue" value={filters.venue} onChange={setFilter('venue')} />
        <Field label="Category" value={filters.category} onChange={setFilter('category')} />
        <Field label="From" type="date" value={filters.from} onChange={setFilter('from')} />
        <Field label="To" type="date" value={filters.to} onChange={setFilter('to')} />
        <Field
          label="Min Price"
          type="number"
          min={0}
          value={filters.minPrice}
          onChange={setFilter('minPrice')}
        />
        <Field
          label="Max Price"
          type="number"
          min={0}
          value={filters.maxPrice}
          onChange={setFilter('maxPrice')}
        />
        <div className="flex items-end gap-2">
          <button type="submit" className={primaryButtonClass}>
            Search
          </button>
          <button type="button" onClick={handleClear} className={secondaryButtonClass}>
            Clear
          </button>
        </div>
      </form>

      {notice && (
        <div className="mb-4">
          <SuccessBanner message={notice} />
        </div>
      )}
      {error && (
        <div className="mb-4">
          <ErrorBanner message={error} />
        </div>
      )}

      {loading ? (
        <p className="text-slate-600">Loading events...</p>
      ) : events.length === 0 && !error ? (
        <p className="text-slate-600">No events found</p>
      ) : (
        <ul className="grid grid-cols-1 gap-4 sm:grid-cols-2 lg:grid-cols-3">
          {events.map((eventItem) => {
            const started = new Date(eventItem.startsAt).getTime() <= Date.now();
            const soldOut = eventItem.seatsAvailable === 0;
            const bookDisabled = started || soldOut;
            const bookLabel = started ? 'Started' : soldOut ? 'Sold out' : 'Book';
            return (
              <li key={eventItem.id} className="flex flex-col rounded-lg bg-white p-5 shadow">
                <h2 className="text-lg font-semibold">{eventItem.name}</h2>
                <p className="mt-1 text-sm text-slate-600">{eventItem.venue}</p>
                <p className="text-sm text-slate-600">{eventItem.category}</p>
                <p className="text-sm text-slate-600">{formatDateTime(eventItem.startsAt)}</p>
                <p className="mt-2 text-sm">
                  <span className="font-semibold">{formatPrice(eventItem.ticketPrice)}</span>
                  {' · '}
                  {soldOut ? 'Sold out' : `${eventItem.seatsAvailable} seats available`}
                </p>

                {bookingEventId === eventItem.id ? (
                  <div className="mt-4 space-y-3 border-t border-slate-200 pt-4">
                    <div>
                      <label
                        htmlFor={`tickets-${eventItem.id}`}
                        className="mb-1 block text-sm font-medium text-slate-700"
                      >
                        Tickets
                      </label>
                      <input
                        id={`tickets-${eventItem.id}`}
                        type="number"
                        min={1}
                        max={eventItem.seatsAvailable}
                        value={ticketCount}
                        onChange={(e) => setTicketCount(Number(e.target.value))}
                        className={inputClass}
                      />
                    </div>
                    {bookingError && <ErrorBanner message={bookingError} />}
                    <div className="flex gap-2">
                      <button
                        type="button"
                        disabled={bookingBusy}
                        onClick={() => void confirmBooking(eventItem)}
                        className={primaryButtonClass}
                      >
                        Confirm booking
                      </button>
                      <button
                        type="button"
                        onClick={() => setBookingEventId(null)}
                        className={secondaryButtonClass}
                      >
                        Cancel
                      </button>
                    </div>
                  </div>
                ) : (
                  <button
                    type="button"
                    disabled={bookDisabled}
                    onClick={() => openPicker(eventItem.id)}
                    className={`${primaryButtonClass} mt-4 self-start`}
                  >
                    {bookLabel}
                  </button>
                )}
              </li>
            );
          })}
        </ul>
      )}
    </PageShell>
  );
}
