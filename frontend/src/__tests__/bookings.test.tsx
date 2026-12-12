import { screen } from '@testing-library/react';
import userEvent from '@testing-library/user-event';
import { http, HttpResponse } from 'msw';
import { describe, expect, it } from 'vitest';
import { server } from '../test/server';
import { daysFromNow, makeBooking, renderApp, seedAuth } from '../test/helpers';

describe('my bookings', () => {
  it('shows Cancel only for confirmed bookings whose event has not started', async () => {
    seedAuth();
    server.use(
      http.get('*/api/bookings/me', () =>
        HttpResponse.json([
          makeBooking({ id: 1, eventName: 'Future Confirmed' }),
          makeBooking({ id: 2, eventName: 'Future Cancelled', status: 'CANCELLED' }),
          makeBooking({ id: 3, eventName: 'Past Confirmed', startsAt: daysFromNow(-2) }),
        ]),
      ),
    );
    renderApp('/my-bookings');

    expect(await screen.findByText('Future Confirmed')).toBeInTheDocument();
    expect(screen.getByText('Future Cancelled')).toBeInTheDocument();
    expect(screen.getByText('Past Confirmed')).toBeInTheDocument();
    // Exactly one of the three bookings is cancellable.
    expect(screen.getAllByRole('button', { name: 'Cancel booking' })).toHaveLength(1);
  });

  it('cancels a booking and marks it cancelled without a reload', async () => {
    seedAuth();
    server.use(
      http.get('*/api/bookings/me', () => HttpResponse.json([makeBooking()])),
      http.post('*/api/bookings/1/cancel', () =>
        HttpResponse.json(makeBooking({ status: 'CANCELLED' })),
      ),
    );
    const user = userEvent.setup();
    renderApp('/my-bookings');

    await user.click(await screen.findByRole('button', { name: 'Cancel booking' }));

    expect(await screen.findByText('Booking for Rock Night cancelled')).toBeInTheDocument();
    expect(screen.getByText('CANCELLED')).toBeInTheDocument();
    expect(screen.queryByRole('button', { name: 'Cancel booking' })).not.toBeInTheDocument();
  });

  it('shows an empty state when the user has no bookings', async () => {
    seedAuth();
    renderApp('/my-bookings'); // default MSW handler returns []
    expect(await screen.findByText('No bookings yet')).toBeInTheDocument();
  });
});
