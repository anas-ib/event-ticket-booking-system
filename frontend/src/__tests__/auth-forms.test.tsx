import { screen } from '@testing-library/react';
import userEvent from '@testing-library/user-event';
import { http, HttpResponse } from 'msw';
import { describe, expect, it } from 'vitest';
import { server } from '../test/server';
import { makeUser, renderApp } from '../test/helpers';

describe('login form', () => {
  it('shows required errors when submitted empty', async () => {
    const user = userEvent.setup();
    renderApp('/login');

    await user.click(screen.getByRole('button', { name: 'Login' }));

    expect(await screen.findByText('Email is required')).toBeInTheDocument();
    expect(screen.getByText('Password is required')).toBeInTheDocument();
    // Still on the login page — no request was made.
    expect(screen.getByRole('heading', { name: 'Login' })).toBeInTheDocument();
  });

  it('rejects a malformed email and a short password', async () => {
    const user = userEvent.setup();
    renderApp('/login');

    await user.type(screen.getByLabelText('Email'), 'not-an-email');
    await user.type(screen.getByLabelText('Password'), 'short');
    await user.click(screen.getByRole('button', { name: 'Login' }));

    expect(await screen.findByText('Enter a valid email address')).toBeInTheDocument();
    expect(screen.getByText('Password must be at least 8 characters')).toBeInTheDocument();
  });

  it('logs in, stores the token, and lands on the dashboard', async () => {
    server.use(
      http.post('*/api/auth/login', () =>
        HttpResponse.json({ token: 'jwt-123', tokenType: 'Bearer', user: makeUser() }),
      ),
    );
    const user = userEvent.setup();
    renderApp('/login');

    await user.type(screen.getByLabelText('Email'), 'user@example.com');
    await user.type(screen.getByLabelText('Password'), 'password123');
    await user.click(screen.getByRole('button', { name: 'Login' }));

    expect(await screen.findByRole('heading', { name: 'Upcoming Events' })).toBeInTheDocument();
    expect(screen.getByText(/user@example\.com \(USER\)/)).toBeInTheDocument();
    expect(localStorage.getItem('ticketing_token')).toBe('jwt-123');
  });

  it('shows the backend message when credentials are rejected', async () => {
    server.use(
      http.post('*/api/auth/login', () =>
        HttpResponse.json({ message: 'Invalid email or password' }, { status: 401 }),
      ),
    );
    const user = userEvent.setup();
    renderApp('/login');

    await user.type(screen.getByLabelText('Email'), 'user@example.com');
    await user.type(screen.getByLabelText('Password'), 'password123');
    await user.click(screen.getByRole('button', { name: 'Login' }));

    expect(await screen.findByText('Invalid email or password')).toBeInTheDocument();
  });
});

describe('register form', () => {
  it('validates name, email format, and password length', async () => {
    const user = userEvent.setup();
    renderApp('/register');

    await user.type(screen.getByLabelText('Email'), 'bad@');
    await user.type(screen.getByLabelText('Password'), 'short');
    await user.click(screen.getByRole('button', { name: 'Register' }));

    expect(await screen.findByText('Name is required')).toBeInTheDocument();
    expect(screen.getByText('Enter a valid email address')).toBeInTheDocument();
    expect(screen.getByText('Password must be at least 8 characters')).toBeInTheDocument();
  });

  it('registers and lands on the dashboard', async () => {
    let sentBody: unknown;
    server.use(
      http.post('*/api/auth/register', async ({ request }) => {
        sentBody = await request.json();
        return HttpResponse.json(
          { token: 'jwt-456', tokenType: 'Bearer', user: makeUser() },
          { status: 201 },
        );
      }),
    );
    const user = userEvent.setup();
    renderApp('/register');

    await user.type(screen.getByLabelText('Name'), 'Test User');
    await user.type(screen.getByLabelText('Email'), 'user@example.com');
    await user.type(screen.getByLabelText('Password'), 'password123');
    await user.click(screen.getByRole('button', { name: 'Register' }));

    expect(await screen.findByRole('heading', { name: 'Upcoming Events' })).toBeInTheDocument();
    expect(sentBody).toEqual({
      name: 'Test User',
      email: 'user@example.com',
      password: 'password123',
    });
    expect(localStorage.getItem('ticketing_token')).toBe('jwt-456');
  });
});
