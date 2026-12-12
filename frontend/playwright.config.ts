import { defineConfig } from '@playwright/test';

// End-to-end journeys run against a locally running stack (docker compose up).
// Set CHROME_PATH if Playwright's bundled Chromium is not installed.
export default defineConfig({
  testDir: './e2e',
  timeout: 30_000,
  use: {
    baseURL: process.env.E2E_BASE_URL ?? 'http://localhost:3000',
    launchOptions: process.env.CHROME_PATH
      ? { executablePath: process.env.CHROME_PATH }
      : undefined,
  },
});
