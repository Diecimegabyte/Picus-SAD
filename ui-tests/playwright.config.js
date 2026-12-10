// Test nel browser dell'interfaccia (#237). Avviano il jar già compilato (mvn package) con il profilo demo, l'unico
// che carica i dati demo (#254). L'SMTP locale della demo usa una porta propria, così non urta un'app demo già avviata.
const { defineConfig, devices } = require('@playwright/test');

const port = Number(process.env.UI_PORT || 8095);
const baseURL = `http://localhost:${port}`;

module.exports = defineConfig({
  testDir: './tests',
  // Un solo server con il database in memoria condiviso: i test in sequenza non si rubano i dati demo.
  workers: 1,
  fullyParallel: false,
  forbidOnly: !!process.env.CI,
  retries: process.env.CI ? 1 : 0,
  reporter: process.env.CI ? [['list'], ['html', { open: 'never' }]] : 'list',
  use: {
    baseURL,
    locale: 'it-IT',
    timezoneId: 'Europe/Rome',
    trace: 'retain-on-failure',
    contextOptions: { reducedMotion: 'reduce' },
  },
  projects: [{ name: 'chromium', use: { ...devices['Desktop Chrome'] } }],
  webServer: {
    command: `java -jar ../target/picus-0.0.1-SNAPSHOT.jar --spring.profiles.active=demo --server.port=${port} --spring.mail.port=${port + 1000}`,
    url: `${baseURL}/login`,
    reuseExistingServer: !process.env.CI,
    timeout: 120 * 1000,
    stdout: 'ignore',
    stderr: 'pipe',
  },
});
