import { fireEvent, screen } from '@testing-library/react';
import userEvent from '@testing-library/user-event';
import { http, HttpResponse } from 'msw';
import { describe, expect, it } from 'vitest';
import { server } from '../test/server';
import { makeEvent, renderApp, seedAuth } from '../test/helpers';

describe('admin page', () => {
  it('creates an event from the form', async () => {
    seedAuth('ADMIN');
    let created: Record<string, unknown> | undefined;
    server.use(
      http.post('*/api/events', async ({ request }) => {
        created = (await request.json()) as Record<string, unknown>;
        return HttpResponse.json(makeEvent({ name: 'New Show' }), { status: 201 });
      }),
    );
    const user = userEvent.setup();
    renderApp('/admin');

    await user.type(await screen.findByLabelText('Code'), 'EVT-9');
    await user.type(screen.getByLabelText('Name'), 'New Show');
    await user.type(screen.getByLabelText('Venue'), 'Grand Hall');
    await user.type(screen.getByLabelText('Category'), 'Theatre');
    // datetime-local inputs are awkward to type into under jsdom; set directly.
    fireEvent.change(screen.getByLabelText('Starts At'), {
      target: { value: '2030-01-01T10:00' },
    });
    await user.type(screen.getByLabelText('Ticket Price'), '750');
    await user.type(screen.getByLabelText('Seats Available'), '100');
    await user.click(screen.getByRole('button', { name: 'Create Event' }));

    expect(await screen.findByText('Event "New Show" created')).toBeInTheDocument();
    expect(created).toMatchObject({
      code: 'EVT-9',
      name: 'New Show',
      venue: 'Grand Hall',
      category: 'Theatre',
      startsAt: '2030-01-01T10:00:00',
      ticketPrice: 750,
      seatsAvailable: 100,
    });
  });

  it('deletes an event only after inline confirmation', async () => {
    seedAuth('ADMIN');
    let deleted = false;
    server.use(
      http.get('*/api/events', () => HttpResponse.json(deleted ? [] : [makeEvent()])),
      http.delete('*/api/events/1', () => {
        deleted = true;
        return new HttpResponse(null, { status: 204 });
      }),
    );
    const user = userEvent.setup();
    renderApp('/admin');

    await user.click(await screen.findByRole('button', { name: 'Delete' }));
    // Not deleted yet — confirmation is required first.
    expect(deleted).toBe(false);
    await user.click(screen.getByRole('button', { name: 'Confirm delete' }));

    expect(await screen.findByText('Event "Rock Night" deleted')).toBeInTheDocument();
    expect(deleted).toBe(true);
  });

  it('adds seats to an event', async () => {
    seedAuth('ADMIN');
    let addedSeats: number | undefined;
    server.use(
      http.get('*/api/events', () => HttpResponse.json([makeEvent()])),
      http.post('*/api/events/1/add-seats', async ({ request }) => {
        const body = (await request.json()) as { seats: number };
        addedSeats = body.seats;
        return HttpResponse.json(makeEvent({ seatsAvailable: 10 + body.seats }));
      }),
    );
    const user = userEvent.setup();
    renderApp('/admin');

    await user.type(await screen.findByLabelText('Add seats'), '5');
    await user.click(screen.getByRole('button', { name: 'Add Seats' }));

    expect(await screen.findByText('Added 5 seats to "Rock Night"')).toBeInTheDocument();
    expect(addedSeats).toBe(5);
  });
});
