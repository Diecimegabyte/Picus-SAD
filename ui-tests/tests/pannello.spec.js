// pannello.js: pannello laterale di dettaglio (Banco e OPT). Test avversariali.
// Girano sulla lista dell'OPT: nella coda del Banco solo la prima Inviata ha il link «Apri» (presa in carico FIFO).
const { test, expect } = require('@playwright/test');
const { ACCOUNTS, login, submitRequestAsOpt, expectNoHorizontalScroll } = require('./helpers');

const link = (page, id, area = 'opt') => page.locator(`main a[href$="/${area}/requests/${id}"]`).first();
const drawer = (page) => page.locator('aside.drawer');
const DETAIL_RE = /\/(banco|opt)\/requests\/[0-9a-f-]{36}$/;

test.describe('pannello di dettaglio', () => {
  let id, id2;
  test.beforeEach(async ({ page, browser }) => {
    id = await submitRequestAsOpt(browser, 'Pannello A');
    id2 = await submitRequestAsOpt(browser, 'Pannello B');
    await login(page, ACCOUNTS.opt);
    await page.goto('/opt/requests');
  });

  test('apertura da tastiera: Invio, focus nel pannello, Esc lo chiude e restituisce il focus al link', async ({ page }) => {
    const a = link(page, id);
    await a.focus();
    await page.keyboard.press('Enter');
    await expect(drawer(page)).toBeVisible();
    await expect(drawer(page).locator('.drawer-body')).not.toContainText('Carico il dettaglio');
    // Il focus va su «Chiudi» all'apertura e sul corpo a caricamento finito (pannello.js open()): basta che resti nel pannello.
    expect(await page.evaluate(() => !!document.activeElement.closest('aside.drawer'))).toBe(true);
    await page.keyboard.press('Escape');
    await expect(drawer(page)).toBeHidden();
    await expect(a).toBeFocused();
    await expect(page).toHaveURL(/\/opt\/requests$/);
  });

  test('il Tab resta intrappolato nel pannello e lo sfondo è inerte', async ({ page }) => {
    await link(page, id).click();
    await expect(drawer(page).locator('.drawer-body h1')).toBeVisible();
    for (let i = 0; i < 25; i++) {
      await page.keyboard.press('Tab');
      expect(await page.evaluate(() => !!document.activeElement.closest('aside.drawer'))).toBe(true);
    }
    for (let i = 0; i < 25; i++) {
      await page.keyboard.press('Shift+Tab');
      expect(await page.evaluate(() => !!document.activeElement.closest('aside.drawer'))).toBe(true);
    }
    expect(await page.evaluate(() => [...document.body.children].filter((e) => e.inert).length)).toBeGreaterThan(0);
    await page.keyboard.press('Escape');
    await expect(drawer(page)).toBeHidden();
    expect(await page.evaluate(() => [...document.body.children].filter((e) => e.inert).length)).toBe(0);
  });

  test('doppio clic rapido e riapertura ripetuta non duplicano pannello né scrim', async ({ page }) => {
    const a = link(page, id);
    await a.dblclick();
    await expect(drawer(page)).toBeVisible();
    await expect(page.locator('aside.drawer')).toHaveCount(1);
    await expect(page.locator('.scrim')).toHaveCount(1);
    for (let i = 0; i < 3; i++) {
      await page.keyboard.press('Escape');
      await expect(drawer(page)).toBeHidden();
      await a.click();
      await expect(drawer(page)).toBeVisible();
    }
    await expect(page.locator('aside.drawer')).toHaveCount(1);
  });

  test('clic sullo scrim chiude; Ctrl+clic non apre il pannello', async ({ page }) => {
    await link(page, id).click({ modifiers: ['Control'] }).catch(() => {});
    await expect(drawer(page)).toHaveCount(0);
    await page.goto('/opt/requests');
    await link(page, id).click();
    await expect(drawer(page)).toBeVisible();
    await page.locator('.scrim').click({ position: { x: 5, y: 200 } });
    await expect(drawer(page)).toBeHidden();
    await expect(link(page, id)).toBeFocused();
  });

  test('risposta in ritardo del primo dettaglio non sovrascrive il secondo aperto dopo', async ({ page }) => {
    test.fail(true, 'BUG: pannello.js open() non scarta le risposte obsolete, il contenuto lento della richiesta A finisce nel pannello della B');
    await page.route(`**/opt/requests/${id}`, async (route) => {
      await new Promise((r) => setTimeout(r, 1500));
      await route.continue();
    });
    await link(page, id).click();
    await expect(drawer(page)).toBeVisible();
    await page.keyboard.press('Escape');
    await expect(drawer(page)).toBeHidden();
    await link(page, id2).click();
    await expect(drawer(page).locator('.drawer-body h1')).toBeVisible();
    const n2 = await drawer(page).locator('#drawer-title').textContent();
    // aspetta che la risposta lenta arrivi
    await page.waitForResponse((r) => r.url().endsWith(`/opt/requests/${id}`));
    await page.waitForLoadState('networkidle');
    await expect(drawer(page).locator('#drawer-title')).toHaveText(n2);
    const bodyText = await drawer(page).locator('.drawer-body').innerText();
    expect(bodyText).toContain('Pannello B');
    expect(bodyText).not.toContain('Pannello A');
  });

  test('errore del caricamento dopo la chiusura non deve strappare via dalla pagina', async ({ page }) => {
    test.fail(true, 'BUG: il catch di open() fa window.location.href anche se l\'utente ha già chiuso il pannello');
    await page.route(`**/opt/requests/${id}`, async (route) => {
      await new Promise((r) => setTimeout(r, 1000));
      await route.fulfill({ status: 500, body: 'errore' });
    });
    await link(page, id).click();
    await expect(drawer(page)).toBeVisible();
    await page.keyboard.press('Escape');
    await expect(drawer(page)).toBeHidden();
    await page.waitForResponse((r) => r.url().endsWith(`/opt/requests/${id}`));
    await page.waitForLoadState('networkidle');
    await expect(page).toHaveURL(/\/opt\/requests$/);
  });

  test('se il caricamento fallisce con il pannello aperto si apre la pagina intera', async ({ page }) => {
    await page.route(`**/opt/requests/${id}`, (route) => route.fulfill({ status: 500, body: 'errore' }));
    await link(page, id).click();
    await expect(page).toHaveURL(new RegExp(`/opt/requests/${id}$`));
  });

  test('con il pannello aperto la rotellina non scorre la pagina sotto', async ({ page }) => {
    test.fail(true, 'BUG: pannello.js non blocca lo scroll del corpo, la pagina sotto lo scrim scorre');
    await page.setViewportSize({ width: 1280, height: 400 });
    await page.goto('/opt/requests');
    const max = await page.evaluate(() => document.documentElement.scrollHeight - innerHeight);
    test.skip(max < 50, 'pagina non scorrevole');
    await link(page, id).click();
    await expect(drawer(page).locator('.drawer-body h1')).toBeVisible();
    await page.mouse.move(100, 200);
    await page.mouse.wheel(0, 300);
    await expect.poll(() => page.evaluate(() => scrollY), { timeout: 1000 }).toBe(0);
  });

  for (const w of [320, 375]) {
    test(`a ${w}px il pannello aperto non genera scroll orizzontale e ridimensionare non lo rompe`, async ({ page }) => {
      await page.setViewportSize({ width: w, height: 700 });
      await page.goto('/opt/requests');
      await link(page, id).click();
      await expect(drawer(page).locator('.drawer-body h1')).toBeVisible();
      await expectNoHorizontalScroll(page);
      const box = await drawer(page).boundingBox();
      expect(box.x).toBeGreaterThanOrEqual(0);
      expect(box.width).toBeLessThanOrEqual(w);
      expect(await drawer(page).locator('.drawer-body').evaluate((e) => e.scrollWidth <= e.clientWidth)).toBe(true);
      await page.setViewportSize({ width: 1280, height: 800 });
      await expect(drawer(page)).toBeVisible();
      await page.keyboard.press('Escape');
      await expect(drawer(page)).toBeHidden();
      await expectNoHorizontalScroll(page);
    });
  }

  test('con prefers-reduced-motion il pannello si apre comunque e il tasto indietro non lo lascia a metà', async ({ page }) => {
    await page.emulateMedia({ reducedMotion: 'reduce' });
    await link(page, id).click();
    await expect(drawer(page).locator('.drawer-body h1')).toBeVisible();
    await page.goBack();
    // Il pannello non usa la cronologia: indietro lascia l'elenco, non deve restare uno scrim che blocca la pagina.
    await expect(page.locator('body.drawer-open')).toHaveCount(0);
    await expect(page.locator('main')).toBeVisible();
  });
});
