import { screen } from '@testing-library/react';
import userEvent from '@testing-library/user-event';
import { http, HttpResponse } from 'msw';
import { describe, expect, it } from 'vitest';
import { server } from '../test/server';
import { daysFromNow, makeBooking, makeEvent, renderApp, seedAuth } from '../test/helpers';

describe('events dashboard', () => {
  it('renders events returned by the API with an enabled Book button', async () => {
    seedAuth();
    server.use(
      http.get('*/api/events', () =>
        HttpResponse.json([makeEvent(), makeEvent({ id: 2, code: 'EVT-2', name: 'Jazz Evening' })]),
      ),
    );
    renderApp('/');

    expect(await screen.findByText('Rock Night')).toBeInTheDocument();
    expect(screen.getByText('Jazz Evening')).toBeInTheDocument();
    expect(screen.getAllByRole('button', { name: 'Book' })).toHaveLength(2);
    screen.getAllByRole('button', { name: 'Book' }).forEach((b) => expect(b).toBeEnabled());
  });

  it('disables booking and shows "Sold out" when no seats remain', async () => {
    seedAuth();
    server.use(
      http.get('*/api/events', () => HttpResponse.json([makeEvent({ seatsAvailable: 0 })])),
    );
    renderApp('/');

    const button = await screen.findByRole('button', { name: 'Sold out' });
    expect(button).toBeDisabled();
  });

  it('disables booking and shows "Started" when the event is in the past', async () => {
    seedAuth();
    server.use(
      http.get('*/api/events', () =>
        HttpResponse.json([makeEvent({ startsAt: daysFromNow(-1), seatsAvailable: 5 })]),
      ),
    );
    renderApp('/');

    const button = await screen.findByRole('button', { name: 'Started' });
    expect(button).toBeDisabled();
  });

  it('shows an empty state when there are no events', async () => {
    seedAuth();
    renderApp('/'); // default MSW handler returns []
    expect(await screen.findByText('No events found')).toBeInTheDocument();
  });

  it('shows the backend error message when loading fails', async () => {
    seedAuth();
    server.use(
      http.get('*/api/events', () =>
        HttpResponse.json({ message: 'Events unavailable' }, { status: 500 }),
      ),
    );
    renderApp('/');
    expect(await screen.findByText('Events unavailable')).toBeInTheDocument();
  });

  it('books tickets through the picker and refreshes seat counts', async () => {
    seedAuth();
    let seats = 10;
    let bookedTickets: number | undefined;
    server.use(
      http.get('*/api/events', () => HttpResponse.json([makeEvent({ seatsAvailable: seats })])),
      http.post('*/api/events/1/book', async ({ request }) => {
        const body = (await request.json()) as { tickets: number };
        bookedTickets = body.tickets;
        seats -= body.tickets;
        return HttpResponse.json(makeBooking({ tickets: body.tickets }), { status: 201 });
      }),
    );
    const user = userEvent.setup();
    renderApp('/');

    await user.click(await screen.findByRole('button', { name: 'Book' }));
    const picker = screen.getByLabelText('Tickets');
    await user.clear(picker);
    await user.type(picker, '2');
    await user.click(screen.getByRole('button', { name: 'Confirm booking' }));

    expect(await screen.findByText('Booking confirmed for Rock Night')).toBeInTheDocument();
    expect(bookedTickets).toBe(2);
    expect(await screen.findByText(/8 seats available/)).toBeInTheDocument();
  });

  it('searches with the filter form and renders only matching events', async () => {
    seedAuth();
    let searchUrl = '';
    server.use(
      http.get('*/api/events', () =>
        HttpResponse.json([makeEvent(), makeEvent({ id: 2, code: 'EVT-2', name: 'Jazz Evening' })]),
      ),
      http.get('*/api/events/search', ({ request }) => {
        searchUrl = request.url;
        return HttpResponse.json([makeEvent()]);
      }),
    );
    const user = userEvent.setup();
    renderApp('/');

    expect(await screen.findByText('Jazz Evening')).toBeInTheDocument();
    await user.type(screen.getByLabelText('Name'), 'Rock');
    await user.click(screen.getByRole('button', { name: 'Search' }));

    expect(await screen.findByText('Rock Night')).toBeInTheDocument();
    expect(screen.queryByText('Jazz Evening')).not.toBeInTheDocument();
    expect(new URL(searchUrl).searchParams.get('name')).toBe('Rock');
  });
});
