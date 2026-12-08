// Guscio, navigazione e accessibilità: guscio.js, mostra-password.js, benvenuto.js (#237, avversariale).
const { test, expect } = require('@playwright/test');
const { ACCOUNTS, DEMO_PASSWORD, login, expectNoHorizontalScroll } = require('./helpers');

const PHONE = { width: 375, height: 700 };
const NARROW = { width: 320, height: 640 };

async function openAccount(page) {
  await page.locator('details.account > summary').click();
  await expect(page.locator('details.account')).toHaveJSProperty('open', true);
}

test.describe('menu account e «Altro»', () => {
  test('Esc chiude il menu account e riporta il focus sul summary; aria coerente col solo stato open', async ({ page }) => {
    await login(page, ACCOUNTS.banco);
    const account = page.locator('details.account');
    await page.locator('details.account > summary').focus();
    await page.keyboard.press('Enter');
    await expect(account).toHaveJSProperty('open', true);
    await expect(page.getByRole('link', { name: 'Cambia password' })).toBeVisible();
    await page.keyboard.press('Escape');
    await expect(account).toHaveJSProperty('open', false);
    await expect(page.locator('details.account > summary')).toBeFocused();
    // Spazio lo riapre, e riesce a richiuderlo anche premendolo di nuovo.
    await page.keyboard.press('Space');
    await expect(account).toHaveJSProperty('open', true);
    await page.keyboard.press('Space');
    await expect(account).toHaveJSProperty('open', false);
  });

  test('clic fuori chiude; clic dentro il pannello (sul testo) non lo chiude; aprire «Altro» chiude l’account', async ({ page }) => {
    await page.setViewportSize(PHONE);
    await login(page, ACCOUNTS.banco);
    await openAccount(page);
    await page.locator('.account-id').click();
    await expect(page.locator('details.account')).toHaveJSProperty('open', true);
    // Aprendo «Altro» l'account si chiude (un solo menu aperto alla volta).
    await page.locator('details.tab-more > summary').click();
    await expect(page.locator('details.tab-more')).toHaveJSProperty('open', true);
    await expect(page.locator('details.account')).toHaveJSProperty('open', false);
    // E il contrario.
    await page.locator('details.account > summary').click();
    await expect(page.locator('details.account')).toHaveJSProperty('open', true);
    await expect(page.locator('details.tab-more')).toHaveJSProperty('open', false);
    // Clic fuori, sul bordo sinistro della pagina (il pannello copre la parte destra).
    await page.mouse.click(3, 400);
    await expect(page.locator('details.account')).toHaveJSProperty('open', false);
  });

  for (const size of [PHONE, NARROW]) {
    test(`a ${size.width}px senza scroll orizzontale, pannelli dentro lo schermo e voci raggiungibili (ogni ruolo)`, async ({ page }) => {
      await page.setViewportSize(size);
      for (const username of Object.values(ACCOUNTS)) {
        await page.context().clearCookies();
        await login(page, username);
        await expectNoHorizontalScroll(page);

        // Menu account: tutto il pannello nello schermo, "Esci" cliccabile (non coperto dalla barra in basso).
        await openAccount(page);
        const panel = await page.locator('.account-panel').boundingBox();
        expect(panel.x, `${username}: pannello account a sinistra`).toBeGreaterThanOrEqual(0);
        expect(panel.x + panel.width, `${username}: pannello account a destra`).toBeLessThanOrEqual(size.width);
        await expectNoHorizontalScroll(page);
        await expect(page.locator('.account-panel').getByRole('button', { name: 'Esci' })).toBeInViewport();
        await page.keyboard.press('Escape');

        // «Altro»: ogni voce dell'area, anche l'ultima, deve poter essere scrollata in vista e non finire sotto la barra.
        const more = page.locator('details.tab-more');
        if (await more.count()) {
          await more.locator('> summary').click();
          const links = more.locator('.more-panel a.nav-link');
          const n = await links.count();
          expect(n, `${username}: «Altro» senza voci`).toBeGreaterThan(0);
          await links.last().scrollIntoViewIfNeeded();
          await expect(links.last()).toBeInViewport();
          const box = await more.locator('.more-panel').boundingBox();
          expect(box.x).toBeGreaterThanOrEqual(0);
          expect(box.x + box.width).toBeLessThanOrEqual(size.width);
          await expectNoHorizontalScroll(page);
          await page.keyboard.press('Escape');
          await expect(more).toHaveJSProperty('open', false);
        }
      }
    });
  }

  test('ridimensionare a desktop con menu aperti non lascia pannelli sparsi né scroll orizzontale', async ({ page }) => {
    await page.setViewportSize(PHONE);
    await login(page, ACCOUNTS.opt);
    await page.locator('details.tab-more > summary').click();
    await page.setViewportSize({ width: 1280, height: 800 });
    // A desktop la barra in basso sparisce: il pannello «Altro» non deve restare visibile a coprire la pagina.
    await expect(page.locator('.more-panel')).toBeHidden();
    await expectNoHorizontalScroll(page);
    await openAccount(page);
    await page.setViewportSize(NARROW);
    await expectNoHorizontalScroll(page);
    const panel = await page.locator('.account-panel').boundingBox();
    expect(panel.x).toBeGreaterThanOrEqual(0);
    expect(panel.x + panel.width).toBeLessThanOrEqual(NARROW.width);
  });

  test('Tab fuori dal menu aperto non perde il focus nel nulla e Esc dal link dentro il pannello torna al summary', async ({ page }) => {
    await login(page, ACCOUNTS.admin);
    await openAccount(page);
    await page.keyboard.press('Tab');
    await expect(page.getByRole('link', { name: 'Cambia password' })).toBeFocused();
    await page.keyboard.press('Tab');
    await expect(page.locator('.account-panel').getByRole('button', { name: 'Esci' })).toBeFocused();
    await page.keyboard.press('Escape');
    await expect(page.locator('details.account')).toHaveJSProperty('open', false);
    await expect(page.locator('details.account > summary')).toBeFocused();
    // Con il menu chiuso Esc non deve spostare il focus altrove.
    await page.getByRole('link', { name: 'Vai al contenuto' }).focus();
    await page.keyboard.press('Escape');
    await expect(page.getByRole('link', { name: 'Vai al contenuto' })).toBeFocused();
  });

  test('navigando indietro dopo aver aperto il menu, la pagina ripristinata non ha menu fantasma a schermo', async ({ page }) => {
    await login(page, ACCOUNTS.banco);
    await openAccount(page);
    await page.getByRole('link', { name: 'Cambia password' }).click();
    await expect(page).toHaveURL(/\/account\/password/);
    await page.goBack();
    // Tornando indietro il menu, se ripristinato aperto, deve almeno chiudersi con Esc o con un clic fuori.
    await page.locator('h1').first().click();
    await expect(page.locator('details.account')).toHaveJSProperty('open', false);
    await expectNoHorizontalScroll(page);
  });
});

test.describe('modifiche non salvate e scorciatoia «/»', () => {
  test('annullare la conferma di salvataggio non deve far dimenticare le modifiche non salvate', async ({ page }) => {
    test.fail(true, 'BUG: guscio.js azzera «dirty» sul submit anche se confirm.js lo blocca (Annulla), poi Esci non avvisa più');
    await login(page, ACCOUNTS.admin);
    await page.goto('/admin');
    const edit = page.locator('a[href^="/admin/organizations/"][href$="/edit"]').first();
    await page.goto(await edit.getAttribute('href'));
    await page.locator('#contactPerson').fill('Modifica non salvata');
    await page.getByRole('main').getByRole('button', { name: 'Salva' }).click();
    const dialog = page.getByRole('dialog', { name: 'Confermi?' });
    await expect(dialog).toBeVisible();
    await dialog.getByRole('button', { name: 'Annulla' }).click();
    await expect(dialog).toBeHidden();

    // Il form è ancora sporco: uscire deve chiedere conferma.
    let asked = false;
    page.once('dialog', (d) => { asked = true; d.dismiss(); });
    await openAccount(page);
    await page.locator('.account-panel').getByRole('button', { name: 'Esci' }).click();
    await expect.poll(() => asked).toBe(true);
    await expect(page).toHaveURL(/\/edit$/);
  });

  test('uscire con modifiche non salvate chiede conferma e, rifiutando, resta nella pagina con il valore', async ({ page }) => {
    await login(page, ACCOUNTS.admin);
    await page.goto('/admin');
    await page.goto(await page.locator('a[href^="/admin/organizations/"][href$="/edit"]').first().getAttribute('href'));
    await page.locator('#address').fill('Via Provvisoria 1');
    let message = '';
    page.once('dialog', (d) => { message = d.message(); d.dismiss(); });
    await openAccount(page);
    await page.locator('.account-panel').getByRole('button', { name: 'Esci' }).click();
    await expect.poll(() => message).toContain('modifiche non salvate');
    await expect(page.locator('#address')).toHaveValue('Via Provvisoria 1');
    await expect(page).toHaveURL(/\/edit$/);
  });

  test('«/» non ruba il carattere mentre si scrive in un campo e non fa nulla senza ricerca', async ({ page }) => {
    await login(page, ACCOUNTS.admin);
    await page.goto('/admin');
    await page.goto(await page.locator('a[href^="/admin/organizations/"][href$="/edit"]').first().getAttribute('href'));
    await page.locator('#name').fill('A');
    await page.keyboard.type('/B');
    await expect(page.locator('#name')).toHaveValue('A/B');
    // Fuori dai campi, in una pagina senza ricerca, «/» non lancia errori JS.
    const errors = [];
    page.on('pageerror', (e) => errors.push(e.message));
    await page.locator('h1').click();
    await page.keyboard.press('/');
    expect(errors).toEqual([]);
  });
});

test.describe('mostra-password.js', () => {
  test('mostra/nascondi conserva valore, tasto ripetuto non rompe lo stato, invio con campo in chiaro torna nascosto', async ({ page }) => {
    await page.goto('/login');
    const input = page.locator('#password');
    const toggle = page.locator('.password-toggle');
    await page.locator('input[name="username"]').fill('operatore-banco');
    await input.fill('segreta con spazi e àè');
    await expect(toggle).toHaveAccessibleName('Mostra password');
    await expect(toggle).toHaveAttribute('aria-controls', 'password');

    // Spazio ed Invio sul pulsante: due attivazioni = due inversioni, il valore non cambia mai.
    await toggle.focus();
    await page.keyboard.press('Space');
    await expect(input).toHaveAttribute('type', 'text');
    await expect(toggle).toHaveAccessibleName('Nascondi password');
    await expect(input).toHaveValue('segreta con spazi e àè');
    await page.keyboard.press('Enter');
    await expect(input).toHaveAttribute('type', 'password');
    await expect(input).toHaveValue('segreta con spazi e àè');
    // Raffica di clic (numero dispari): finisce in chiaro, coerente con l'etichetta.
    for (let i = 0; i < 5; i++) { await toggle.click(); }
    await expect(input).toHaveAttribute('type', 'text');
    await expect(toggle).toHaveText('Nascondi');
    await expect(toggle).toHaveAccessibleName('Nascondi password');

    // Invio dalla tastiera nel campo in chiaro: al submit il campo torna password (prima della navigazione).
    await input.fill(DEMO_PASSWORD);
    const typeAtSubmit = page.evaluate(() => new Promise((resolve) => {
      document.querySelector('#password').form.addEventListener('submit', () => {
        setTimeout(() => resolve(document.querySelector('#password').type), 0);
      });
    }));
    await input.press('Enter');
    expect(await typeAtSubmit).toBe('password');
  });

  test('un solo pulsante per campo, nessun duplicato dopo ritorno indietro, e il campo vuoto non si invia', async ({ page }) => {
    await page.goto('/login');
    await expect(page.locator('.password-toggle')).toHaveCount(1);
    await expect(page.locator('.password-field input#password')).toHaveCount(1);
    await page.locator('input[name="username"]').fill('operatore-banco');
    // Mostra attivo + password vuota: il form non parte (required) e il campo resta in chiaro, quindi coerente con l'etichetta.
    await page.locator('.password-toggle').click();
    await page.locator('#password').press('Enter');
    await expect(page).toHaveURL(/\/login$/);
    await expect(page.locator('#password')).toBeFocused();
    await expect(page.locator('.password-toggle')).toHaveText('Nascondi');
    // Login errato: la nuova pagina riparte con campo nascosto e pulsante «Mostra».
    await page.locator('#password').fill('sbagliata');
    await page.locator('#password').press('Enter');
    await expect(page).toHaveURL(/error/);
    await expect(page.locator('#password')).toHaveAttribute('type', 'password');
    await expect(page.locator('.password-toggle')).toHaveText('Mostra');
    await expect(page.locator('.password-toggle')).toHaveCount(1);
    // Indietro (bfcache o ricarica): mai una password in chiaro.
    await page.goBack();
    await expect(page.locator('#password')).toHaveAttribute('type', 'password');
  });

  test('a 320px il pulsante Mostra non copre il testo della password né genera scroll', async ({ page }) => {
    await page.setViewportSize(NARROW);
    await page.goto('/login');
    await expectNoHorizontalScroll(page);
    const input = await page.locator('#password').boundingBox();
    const toggle = await page.locator('.password-toggle').boundingBox();
    expect(toggle.x).toBeGreaterThanOrEqual(input.x);
    expect(toggle.x + toggle.width).toBeLessThanOrEqual(input.x + input.width + 1);
    expect(input.x + input.width).toBeLessThanOrEqual(NARROW.width);
    // Il pulsante deve essere cliccabile a mano (target >= 24px per WCAG 2.2).
    expect(toggle.height).toBeGreaterThanOrEqual(24);
  });
});

test.describe('benvenuto', () => {
  test('GET /benvenuto è visibile a ogni ruolo, il titolo resta leggibile per intero e / porta all’area', async ({ page }) => {
    const errors = [];
    page.on('pageerror', (e) => errors.push(e.message));
    // Anonimo.
    await page.goto('/benvenuto');
    const h1 = page.locator('h1');
    const expected = 'Una rete per chi ha bisogno, in tutta la Campania.';
    await expect(h1).toHaveText(expected);
    // Il titolo diviso in parole non perde né duplica testo e la parola evidenziata resta una sola.
    await expect(h1.locator('.w').first()).toBeVisible();
    await expect(h1.locator('.hl')).toHaveCount(1);
    await expect(page.locator('#map-stage')).toHaveClass(/lit/);

    for (const username of Object.values(ACCOUNTS)) {
      await page.context().clearCookies();
      await login(page, username);
      await page.goto('/benvenuto');
      await expect(page).toHaveURL(/\/benvenuto$/);
      await expect(h1, username).toHaveText(expected);
      await expect(page.getByRole('link', { name: 'Accedi' }).first()).toBeVisible();
      await expectNoHorizontalScroll(page);
    }
    expect(errors).toEqual([]);
  });

  for (const size of [PHONE, NARROW]) {
    test(`a ${size.width}px senza scroll orizzontale; i link interni portano alle sezioni e Indietro torna alla pagina`, async ({ page }) => {
      await page.setViewportSize(size);
      await page.goto('/benvenuto');
      await expectNoHorizontalScroll(page);
      await page.getByRole('link', { name: 'Perché PICUS' }).last().click();
      await expect(page).toHaveURL(/#perche$/);
      await expect(page.locator('#perche-title')).toBeInViewport();
      await page.goBack();
      await expect(page).toHaveURL(/\/benvenuto$/);
      await expectNoHorizontalScroll(page);
      // Il salto "Vai al contenuto" da tastiera arriva a main.
      await page.keyboard.press('Tab');
      await expect(page.getByRole('link', { name: 'Vai al contenuto' })).toBeFocused();
    });
  }
});
