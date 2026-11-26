import { defineConfig, devices } from '@playwright/test';

// Funkcijski testi po scenarijih iz SPEC.md. Tečejo proti aplikaciji v testnem okolju
// (v cevovodu: zgrajen .jar, zagnan v jobu »Testni deploy in funkcijski testi«).
export default defineConfig({
  testDir: './testi',
  timeout: 30_000,
  expect: { timeout: 7_000 },
  fullyParallel: false,
  workers: 1,
  retries: 0,
  forbidOnly: !!process.env.CI,
  reporter: [
    ['list'],
    ['json', { outputFile: 'rezultati/rezultati.json' }],
    ['html', { outputFolder: 'rezultati/porocilo', open: 'never' }],
  ],
  outputDir: 'rezultati/artefakti',
  use: {
    baseURL: process.env.BASE_URL ?? 'http://localhost:8000',
    locale: 'sl-SI',
    timezoneId: 'Europe/Ljubljana',
    actionTimeout: 10_000,
    screenshot: 'only-on-failure',
    trace: 'retain-on-failure',
    ...devices['Desktop Chrome'],
    viewport: { width: 1280, height: 800 },
    launchOptions: process.env.CHROME_PATH ? { executablePath: process.env.CHROME_PATH } : {},
  },
});
