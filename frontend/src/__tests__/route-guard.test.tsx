import { screen } from '@testing-library/react';
import userEvent from '@testing-library/user-event';
import { describe, expect, it } from 'vitest';
import { renderApp, seedAuth } from '../test/helpers';

describe('route guards', () => {
  it.each(['/', '/my-bookings', '/admin'])(
    'redirects unauthenticated visitors from %s to /login',
    async (route) => {
      renderApp(route);
      expect(await screen.findByRole('heading', { name: 'Login' })).toBeInTheDocument();
    },
  );

  it('keeps non-admins out of /admin and hides the Admin nav link', async () => {
    seedAuth('USER');
    renderApp('/admin');

    // Bounced to the dashboard.
    expect(await screen.findByRole('heading', { name: 'Upcoming Events' })).toBeInTheDocument();
    expect(screen.queryByRole('link', { name: 'Admin' })).not.toBeInTheDocument();
    expect(screen.getByRole('link', { name: 'My Bookings' })).toBeInTheDocument();
  });

  it('lets admins reach /admin and shows the Admin nav link', async () => {
    seedAuth('ADMIN');
    renderApp('/admin');

    expect(await screen.findByRole('heading', { name: 'Admin' })).toBeInTheDocument();
    expect(screen.getByRole('link', { name: 'Admin' })).toBeInTheDocument();
    expect(screen.getByText(/user@example\.com \(ADMIN\)/)).toBeInTheDocument();
  });

  it('logout clears the session and returns to /login', async () => {
    seedAuth();
    const user = userEvent.setup();
    renderApp('/');

    await user.click(await screen.findByRole('button', { name: 'Logout' }));

    expect(await screen.findByRole('heading', { name: 'Login' })).toBeInTheDocument();
    expect(localStorage.getItem('ticketing_token')).toBeNull();
    expect(localStorage.getItem('ticketing_user')).toBeNull();
  });
});
