// confirm.js: conferma prima delle azioni che non si annullano (#237, pilota).
const { test, expect } = require('@playwright/test');
const { ACCOUNTS, login, submitRequestAsOpt } = require('./helpers');

test.describe('confirm.js sulla presa in carico del Banco', () => {
  test.beforeEach(async ({ page, browser }) => {
    // Una richiesta in coda per ogni test: la presa in carico riguarda sempre la prima Inviata.
    await submitRequestAsOpt(browser);
    await login(page, ACCOUNTS.banco);
    await page.goto('/banco/requests');
  });

  test('Annulla non invia il form e riporta il focus al pulsante', async ({ page }) => {
    const form = page.locator('form[data-confirm]').filter({ hasText: 'Prendi in carico' }).first();
    const submit = form.getByRole('button');
    const action = await form.getAttribute('action');

    await submit.click();
    const dialog = page.getByRole('dialog', { name: 'Confermi?' });
    await expect(dialog).toBeVisible();
    await expect(dialog).toContainText('La richiesta passerà a In lavorazione.');
    await expect(dialog.getByRole('button', { name: 'Prendi in carico' })).toBeVisible();
    // Il default sicuro è annullare.
    await expect(dialog.getByRole('button', { name: 'Annulla' })).toBeFocused();

    await dialog.getByRole('button', { name: 'Annulla' }).click();
    await expect(dialog).toBeHidden();
    await expect(submit).toBeFocused();
    await expect(page).toHaveURL(/\/banco\/requests$/);
    // La richiesta è ancora in coda: il suo form di presa in carico c'è ancora.
    await expect(page.locator(`form[action="${action}"]`)).toHaveCount(1);
  });

  test('Esc chiude come Annulla', async ({ page }) => {
    const submit = page.locator('form[data-confirm]').filter({ hasText: 'Prendi in carico' }).first().getByRole('button');
    await submit.click();
    await expect(page.getByRole('dialog')).toBeVisible();
    await page.keyboard.press('Escape');
    await expect(page.getByRole('dialog')).toBeHidden();
    await expect(submit).toBeFocused();
  });

  test('Conferma invia il form una sola volta e la richiesta passa a In lavorazione', async ({ page }) => {
    const form = page.locator('form[data-confirm]').filter({ hasText: 'Prendi in carico' }).first();
    const action = await form.getAttribute('action');
    const posts = [];
    page.on('request', (request) => {
      if (request.method() === 'POST' && request.url().endsWith(action)) { posts.push(request.url()); }
    });

    await form.getByRole('button').click();
    await page.getByRole('dialog').getByRole('button', { name: 'Prendi in carico' }).click();

    await page.waitForURL((url) => !url.pathname.endsWith('/banco/requests'));
    await expect(page.locator('h1 .state')).toHaveText('In lavorazione');
    expect(posts).toHaveLength(1);
  });
});
