// Supporto comune ai test dell'interfaccia (#237).
const { expect } = require('@playwright/test');

/** Password degli account demo (picus.security.demo-password in application.yml). */
const DEMO_PASSWORD = 'picus-demo';

/** Account demo per ruolo, creati da DemoUsersInitializer. */
const ACCOUNTS = {
  banco: 'operatore-banco',
  opt: 'operatore-opt',
  opt2: 'operatore-opt-2',
  operatore: 'operatore-pagato-dal-banco',
  admin: 'amministratore-account',
};

/** Accede dal form di login e aspetta di lasciare la pagina /login. */
async function login(page, username) {
  await page.goto('/login');
  await page.locator('input[name="username"]').fill(username);
  await page.locator('input[name="password"]').fill(DEMO_PASSWORD);
  await Promise.all([
    page.waitForURL((url) => !url.pathname.startsWith('/login')),
    page.locator('form').filter({ has: page.locator('input[name="password"]') }).locator('button[type="submit"], button:not([type])').first().click(),
  ]);
}

/** Nessuno scroll orizzontale: la pagina sta nella larghezza della finestra. */
async function expectNoHorizontalScroll(page) {
  const { scrollWidth, clientWidth } = await page.evaluate(() => ({
    scrollWidth: document.documentElement.scrollWidth,
    clientWidth: document.documentElement.clientWidth,
  }));
  expect(scrollWidth).toBeLessThanOrEqual(clientWidth);
}

/**
 * Crea una richiesta Inviata come OPT Alpha, in un contesto separato, così il test non dipende dalle richieste
 * demo ancora in coda (altri test le consumano). @returns l'id della richiesta
 */
async function submitRequestAsOpt(browser, note = "Richiesta creata dal test dell'interfaccia") {
  const context = await browser.newContext();
  const page = await context.newPage();
  try {
    await login(page, ACCOUNTS.opt);
    await page.goto('/opt/requests/new');
    await page.locator('#measureId').selectOption({ index: 1 });
    await page.locator('#recipientType').selectOption('NUCLEO');
    await page.locator('#note').fill(note);
    await Promise.all([
      page.waitForURL(/\/opt\/requests\/[0-9a-f-]{36}$/),
      page.getByRole('button', { name: 'Invia al Banco' }).click(),
    ]);
    return page.url().split('/').pop();
  } finally {
    await context.close();
  }
}

module.exports = { ACCOUNTS, DEMO_PASSWORD, login, submitRequestAsOpt, expectNoHorizontalScroll };
