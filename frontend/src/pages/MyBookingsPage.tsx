import { useCallback, useEffect, useState } from 'react';
import { api } from '../api';
import type { Booking } from '../api';
import {
  ErrorBanner,
  PageShell,
  SuccessBanner,
  formatDateTime,
  formatPrice,
  secondaryButtonClass,
} from '../components/ui';

export default function MyBookingsPage() {
  const [bookings, setBookings] = useState<Booking[]>([]);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState('');
  const [notice, setNotice] = useState('');
  const [cancellingId, setCancellingId] = useState<number | null>(null);

  const loadBookings = useCallback(async () => {
    setLoading(true);
    setError('');
    try {
      setBookings(await api.myBookings());
    } catch (err) {
      setError(err instanceof Error ? err.message : 'Could not load bookings');
    } finally {
      setLoading(false);
    }
  }, []);

  useEffect(() => {
    void loadBookings();
  }, [loadBookings]);

  async function handleCancel(booking: Booking) {
    setCancellingId(booking.id);
    setError('');
    try {
      const updated = await api.cancelBooking(booking.id);
      // Mark just this booking cancelled using the server's response.
      setBookings((prev) => prev.map((b) => (b.id === updated.id ? updated : b)));
      setNotice(`Booking for ${booking.eventName} cancelled`);
    } catch (err) {
      setError(err instanceof Error ? err.message : 'Could not cancel booking');
    } finally {
      setCancellingId(null);
    }
  }

  return (
    <PageShell title="My Bookings">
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
        <p className="text-slate-600">Loading bookings...</p>
      ) : bookings.length === 0 && !error ? (
        <p className="text-slate-600">No bookings yet</p>
      ) : (
        <ul className="space-y-4">
          {bookings.map((booking) => {
            const eventStarted = new Date(booking.startsAt).getTime() <= Date.now();
            const canCancel = booking.status === 'CONFIRMED' && !eventStarted;
            return (
              <li
                key={booking.id}
                className="flex flex-wrap items-start justify-between gap-4 rounded-lg bg-white p-5 shadow"
              >
                <div>
                  <h2 className="text-lg font-semibold">{booking.eventName}</h2>
                  <p className="text-sm text-slate-600">{booking.venue}</p>
                  <p className="text-sm text-slate-600">{formatDateTime(booking.startsAt)}</p>
                  <p className="mt-1 text-sm">
                    {booking.tickets} ticket{booking.tickets === 1 ? '' : 's'} ·{' '}
                    {formatPrice(booking.totalPrice)}
                  </p>
                  <p className="mt-1 text-sm font-medium">
                    Status:{' '}
                    <span className={booking.status === 'CONFIRMED' ? 'text-emerald-600' : 'text-red-600'}>
                      {booking.status}
                    </span>
                  </p>
                </div>
                {canCancel && (
                  <button
                    type="button"
                    disabled={cancellingId === booking.id}
                    onClick={() => void handleCancel(booking)}
                    className={secondaryButtonClass}
                  >
                    {cancellingId === booking.id ? 'Cancelling...' : 'Cancel booking'}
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
