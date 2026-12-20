import { defineConfig, devices } from '@playwright/test';

const emCI = !!process.env.CI;

export default defineConfig({
  testDir: './src/tests',
  fullyParallel: true,
  forbidOnly: emCI,
  retries: emCI ? 2 : 0,
  reporter: [['list'], ['html', { open: 'never' }]],
  use: {
    baseURL: 'http://127.0.0.1:5174',
    locale: 'pt-PT',
    trace: 'on-first-retry',
  },
  projects: [
    { name: 'chromium', use: { ...devices['Desktop Chrome'] } },
    { name: 'firefox', use: { ...devices['Desktop Firefox'] } },
    { name: 'telemovel', use: { ...devices['Pixel 5'] } },
  ],
  // Porta própria, para não usar por engano um servidor ligado ao backend real.
  // 127.0.0.1 e não localhost: no Windows, o Firefox tenta primeiro o IPv6 (::1).
  webServer: {
    command: 'npm run dev -- --host 127.0.0.1 --port 5174 --strictPort',
    url: 'http://127.0.0.1:5174',
    env: { VITE_MOCK_API: 'true' },
    reuseExistingServer: false,
  },
});
