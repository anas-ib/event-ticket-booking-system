// Captures README screenshots from the built frontend with sample API data
// intercepted at the network layer, so no backend/database is needed.
// Usage: npm run build && npx vite preview --port 4173 &
//        CHROME_PATH=/path/to/chrome node scripts/screenshots.mjs
import { chromium } from '@playwright/test';
import { mkdir } from 'node:fs/promises';

const base = process.env.SCREENSHOT_BASE_URL ?? 'http://localhost:4173';
const outDir = new URL('../../docs/screenshots/', import.meta.url).pathname;
await mkdir(outDir, { recursive: true });

const future = (days) => new Date(Date.now() + days * 86400000).toISOString();
const events = [
  { id: 1, code: 'CONF-1', name: 'Java Craftsmanship Conf', venue: 'Mumbai Hall', category: 'conference', startsAt: future(7), ticketPrice: 499, seatsAvailable: 42 },
  { id: 2, code: 'GIG-2', name: 'Indie Night Live', venue: 'Bandra Amphitheatre', category: 'concert', startsAt: future(14), ticketPrice: 999, seatsAvailable: 0 },
  { id: 3, code: 'MATCH-3', name: 'City Derby', venue: 'Wankhede Stadium', category: 'sports', startsAt: future(21), ticketPrice: 1499, seatsAvailable: 120 },
];
const bookings = [
  { id: 5, eventId: 1, eventCode: 'CONF-1', eventName: 'Java Craftsmanship Conf', venue: 'Mumbai Hall', startsAt: future(7), tickets: 2, totalPrice: 998, bookedAt: future(-1), status: 'CONFIRMED' },
];

const browser = await chromium.launch(
  process.env.CHROME_PATH ? { executablePath: process.env.CHROME_PATH } : {},
);
const page = await browser.newPage({ viewport: { width: 1280, height: 800 } });

await page.route('**/api/**', async (route) => {
  const url = route.request().url();
  const json = (body) => route.fulfill({ contentType: 'application/json', body: JSON.stringify(body) });
  if (url.includes('/api/bookings/me')) return json(bookings);
  if (url.includes('/api/events')) return json(events);
  return json({});
});

const shot = async (name) => {
  await page.waitForTimeout(600);
  await page.screenshot({ path: `${outDir}${name}.png`, fullPage: true });
  console.log('saved', name);
};

await page.goto(`${base}/login`);
await shot('login');

await page.evaluate(() => {
  localStorage.setItem('ticketing_token', 'screenshot-token');
  localStorage.setItem('ticketing_user', JSON.stringify(
    { id: 1, name: 'Ibrahim Anas', email: 'anas@example.com', role: 'USER' }));
});
await page.goto(`${base}/`);
await shot('dashboard');

await page.goto(`${base}/my-bookings`);
await shot('my-bookings');

await page.evaluate(() => {
  localStorage.setItem('ticketing_user', JSON.stringify(
    { id: 2, name: 'Admin', email: 'admin@example.com', role: 'ADMIN' }));
});
await page.goto(`${base}/admin`);
await shot('admin');

await browser.close();
