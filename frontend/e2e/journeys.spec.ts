import { expect, test } from '@playwright/test';

// These journeys expect the full stack running (docker compose up) with the
// seeded local admin admin@example.com / Admin@12345.

test('visitor is redirected to login and can register', async ({ page }) => {
  await page.goto('/');
  await expect(page).toHaveURL(/\/login/);
  await page.getByRole('link', { name: /register/i }).click();
  const email = `user-${Date.now()}@example.com`;
  await page.getByLabel(/name/i).fill('Test User');
  await page.getByLabel(/email/i).fill(email);
  await page.getByLabel(/password/i).fill('password123');
  await page.getByRole('button', { name: /register|create/i }).click();
  await expect(page.getByText(/events/i).first()).toBeVisible();
});

test('admin can log in and see the admin panel', async ({ page }) => {
  await page.goto('/login');
  await page.getByLabel(/email/i).fill('admin@example.com');
  await page.getByLabel(/password/i).fill('Admin@12345');
  await page.getByRole('button', { name: /log in|login/i }).click();
  await page.getByRole('link', { name: /admin/i }).click();
  await expect(page.getByText(/add event|create event|admin/i).first()).toBeVisible();
});
