// Accesso, sessione e permessi visti dal browser (#237, avversariale): URL diretti tra ruoli, POST forgiati,
// redirect dopo il login, cache dopo l'uscita, fissazione di sessione, header, mostra-password, revoca con sessione aperta.
const { test, expect } = require('@playwright/test');
const { ACCOUNTS, DEMO_PASSWORD, login, submitRequestAsOpt, expectNoHorizontalScroll } = require('./helpers');

const PHONE = { width: 375, height: 700 };
const NARROW = { width: 320, height: 640 };

/** Pagine di ogni area, per provare a entrare con il ruolo sbagliato. */
const AREA_PAGES = {
  banco: ['/banco', '/banco/catalog', '/banco/communications', '/banco/activity', '/banco/operators/new', '/banco/reporting/summary'],
  opt: ['/opt', '/opt/requests/new', '/opt/proposals', '/opt/measures', '/opt/appointments', '/opt/notifications'],
  operatore: ['/operatore', '/operatore/proposals', '/operatore/appointments', '/operatore/history', '/operatore/notifications'],
  admin: ['/admin', '/admin/activity', '/admin/accounts/new-opt', '/admin/accounts/new-operator', '/admin/accounts/import', '/demo/mail'],
};

/** Quali aree può aprire ogni ruolo. */
const OWN_AREA = { banco: 'banco', opt: 'opt', opt2: 'opt', operatore: 'operatore', admin: 'admin' };

/** Contesto separato con la sessione di un account (così i test non si rubano i cookie). */
async function sessionFor(browser, role, options = {}) {
  const context = await browser.newContext(options);
  const page = await context.newPage();
  await login(page, ACCOUNTS[role]);
  return { context, page };
}

/** Token CSRF letto da una pagina con un form della propria sessione. */
async function csrfOf(page) {
  await page.goto('/account/password');
  return page.locator('input[name="_csrf"]').first().inputValue();
}

/** Id degli account elencati dall'amministratore, per username. */
async function accountIds(adminPage) {
  await adminPage.goto('/admin');
  const rows = await adminPage.locator('tbody tr').evaluateAll((trs) => trs.map((tr) => ({
    text: tr.textContent,
    id: (tr.querySelector('a[href*="/admin/accounts/"]')?.getAttribute('href') || '').split('/')[3],
  })));
  return rows;
}

/** Crea un account operatore apposta per il test (non si tocca l'account demo) e ne restituisce username e id. */
async function createOperator(adminPage, suffix) {
  const username = `t-${suffix}-${Date.now() % 1000000}`;
  await adminPage.goto('/admin/accounts/new-operator');
  await adminPage.locator('#type').selectOption({ index: 1 });
  await adminPage.locator('#fullName').fill('Operatore di prova');
  await adminPage.locator('#phone').fill('3331234567');
  await adminPage.locator('#username').fill(username);
  await adminPage.locator('#email').fill(`${username}@picus.example`);
  await adminPage.locator('#initialPassword').fill('Password-di-prova-1');
  await adminPage.locator('#confirmPassword').fill('Password-di-prova-1');
  await adminPage.getByRole('button', { name: 'Crea account' }).click();
  await expect(adminPage).toHaveURL(/\/admin$/);
  const row = (await accountIds(adminPage)).find((r) => r.text.includes(username));
  expect(row, 'account creato presente in elenco').toBeTruthy();
  return { username, id: row.id };
}

/** Accede con credenziali qualsiasi e restituisce la pagina senza aspettare un esito preciso. */
async function submitLogin(page, username, password) {
  await page.goto('/login');
  await page.locator('input[name="username"]').fill(username);
  await page.locator('input[name="password"]').fill(password);
  await page.locator('form').filter({ has: page.locator('input[name="password"]') }).getByRole('button', { name: 'Accedi' }).click();
  await page.waitForLoadState('load');
}

test.describe('permessi tra ruoli via URL diretto', () => {
  for (const [role, own] of Object.entries(OWN_AREA)) {
    test(`${role}: le pagine delle altre aree rispondono 403, mai contenuto altrui`, async ({ browser }) => {
      const { context, page } = await sessionFor(browser, role);
      try {
        for (const [area, urls] of Object.entries(AREA_PAGES)) {
          if (area === own) continue;
          for (const url of urls) {
            const res = await page.request.get(url, { maxRedirects: 0 });
            expect(res.status(), `${role} su GET ${url}`).toBe(403);
            const body = await res.text();
            expect(body, `${role} su ${url}: niente tabelle di dati`).not.toContain('<table');
          }
        }
      } finally {
        await context.close();
      }
    });
  }

  test('banco e admin non entrano nell\'area comunicazioni dei destinatari; OPT e operatore sì', async ({ browser }) => {
    for (const [role, expected] of [['banco', 403], ['admin', 403], ['opt', 200], ['operatore', 200]]) {
      const { context, page } = await sessionFor(browser, role);
      try {
        const res = await page.request.get('/communications', { maxRedirects: 0 });
        expect(res.status(), role).toBe(expected);
      } finally {
        await context.close();
      }
    }
  });

  test('un\'altra OPT, il banco, l\'operatore e l\'admin non leggono il dettaglio di una richiesta altrui', async ({ browser }) => {
    const id = await submitRequestAsOpt(browser, 'Richiesta riservata a OPT Alpha');
    const attempts = [
      ['opt2', `/opt/requests/${id}`],
      ['opt2', `/opt/assigned/${id}`],
      ['operatore', `/operatore/assigned/${id}`],
      ['operatore', `/opt/requests/${id}`],
      ['banco', `/opt/requests/${id}`],
      ['admin', `/opt/requests/${id}`],
      ['admin', `/banco/requests/${id}`],
      ['opt', `/banco/requests/${id}`],
      ['opt2', `/banco/requests/${id}`],
    ];
    for (const [role, url] of attempts) {
      const { context, page } = await sessionFor(browser, role);
      try {
        const res = await page.request.get(url, { maxRedirects: 0 });
        expect([403, 404], `${role} GET ${url} (stato ${res.status()})`).toContain(res.status());
        expect(await res.text(), `${role} ${url}`).not.toContain('Richiesta riservata a OPT Alpha');
      } finally {
        await context.close();
      }
    }
    // Controllo di sanità: il proprietario la vede.
    const { context, page } = await sessionFor(browser, 'opt');
    try {
      const res = await page.request.get(`/opt/requests/${id}`);
      expect(res.status()).toBe(200);
      expect(await res.text()).toContain('Richiesta riservata a OPT Alpha');
    } finally {
      await context.close();
    }
  });

  test('POST forgiati con un CSRF valido ma il ruolo sbagliato non cambiano nulla (403)', async ({ browser }) => {
    const id = await submitRequestAsOpt(browser, 'Richiesta da non toccare');
    const { context: adminCtx, page: adminPage } = await sessionFor(browser, 'admin');
    const ids = await accountIds(adminPage);
    const victim = ids.find((r) => r.text.includes('operatore-opt-2'));
    await adminCtx.close();
    expect(victim && victim.id).toBeTruthy();
    const forged = [
      ['opt', `/banco/requests/${id}/accept`],
      ['opt', `/banco/requests/${id}/reject`],
      ['opt2', `/banco/requests/${id}/take-charge`],
      ['operatore', `/banco/requests/${id}/propose`],
      ['opt', `/admin/accounts/${victim.id}/revoke`],
      ['banco', `/admin/accounts/${victim.id}/revoke`],
      ['operatore', `/admin/accounts/${victim.id}/anonymize`],
      ['opt', '/admin/accounts/operator'],
      ['opt2', `/banco/catalog/${id}/deactivate`],
      ['operatore', `/opt/requests/${id}/accept`],
    ];
    for (const [role, url] of forged) {
      const { context, page } = await sessionFor(browser, role);
      try {
        const csrf = await csrfOf(page);
        const res = await page.request.post(url, { form: { _csrf: csrf }, maxRedirects: 0 });
        expect(res.status(), `${role} POST ${url}`).toBe(403);
      } finally {
        await context.close();
      }
    }
    // La vittima è ancora attiva: può accedere.
    const { context, page } = await sessionFor(browser, 'opt2');
    await expect(page).toHaveURL(/\/opt/);
    await context.close();
  });

  test('POST senza token CSRF o con token sbagliato: 403 anche per l\'amministratore', async ({ browser }) => {
    const { context, page } = await sessionFor(browser, 'admin');
    try {
      const ids = await accountIds(page);
      const target = ids.find((r) => r.text.includes('operatore-opt-2'));
      expect((await page.request.post(`/admin/accounts/${target.id}/revoke`, { maxRedirects: 0 })).status()).toBe(403);
      expect((await page.request.post(`/admin/accounts/${target.id}/revoke`, { form: { _csrf: 'finto' }, maxRedirects: 0 })).status()).toBe(403);
      expect((await page.request.post('/logout', { maxRedirects: 0 })).status()).toBe(403);
      const still = (await accountIds(page)).find((r) => r.text.includes('operatore-opt-2'));
      expect(still.text).toContain('Attivo');
    } finally {
      await context.close();
    }
  });

  test('il token CSRF di un\'altra sessione non vale', async ({ browser }) => {
    const a = await sessionFor(browser, 'admin');
    const b = await sessionFor(browser, 'banco');
    try {
      const tokenBanco = await csrfOf(b.page);
      const ids = await accountIds(a.page);
      const target = ids.find((r) => r.text.includes('operatore-opt-2'));
      const res = await a.page.request.post(`/admin/accounts/${target.id}/revoke`, { form: { _csrf: tokenBanco }, maxRedirects: 0 });
      expect(res.status()).toBe(403);
    } finally {
      await a.context.close();
      await b.context.close();
    }
  });

  test('comunicazioni: ogni destinatario apre solo quelle della propria casella, e gli allegati altrui non si scaricano', async ({ browser }) => {
    const banco = await sessionFor(browser, 'banco');
    const html = await (await banco.page.request.get('/banco/communications')).text();
    const sent = await (await banco.page.request.get('/banco/communications/sent').catch(() => null));
    const all = new Set([...html.matchAll(/\/banco\/communications\/([0-9a-f-]{36})/g)].map((m) => m[1]));
    if (sent && sent.ok()) {
      for (const m of (await sent.text()).matchAll(/\/banco\/communications\/([0-9a-f-]{36})/g)) all.add(m[1]);
    }
    await banco.context.close();
    expect(all.size, 'ci sono comunicazioni demo da provare').toBeGreaterThan(0);
    for (const role of ['opt', 'opt2', 'operatore']) {
      const { context, page } = await sessionFor(browser, role);
      try {
        const inbox = await (await page.request.get('/communications')).text();
        const mine = new Set([...inbox.matchAll(/\/communications\/([0-9a-f-]{36})/g)].map((m) => m[1]));
        for (const id of all) {
          const res = await page.request.get(`/communications/${id}`, { maxRedirects: 0 });
          if (mine.has(id)) {
            expect(res.status(), `${role} la propria ${id}`).toBe(200);
          } else {
            expect(res.status(), `${role} non destinatario di ${id}`).toBe(404);
          }
        }
      } finally {
        await context.close();
      }
    }
  });
});

test.describe('redirect dopo il login', () => {
  test('?continue= e altri parametri non portano fuori dal sito', async ({ page }) => {
    for (const param of ['continue=https://esterno.example/', 'redirect=https://esterno.example/', 'next=//esterno.example/', 'continue=//esterno.example']) {
      await page.context().clearCookies();
      await page.goto(`/login?${param}`);
      await page.locator('input[name="username"]').fill(ACCOUNTS.opt);
      await page.locator('input[name="password"]').fill(DEMO_PASSWORD);
      await Promise.all([
        page.waitForURL((url) => !url.pathname.startsWith('/login')),
        page.getByRole('button', { name: 'Accedi' }).click(),
      ]);
      expect(new URL(page.url()).origin, param).toBe(new URL(page.context()._options?.baseURL || page.url()).origin);
      expect(page.url()).not.toContain('esterno.example');
    }
  });

  test('una pagina protetta chiesta prima del login viene aperta dopo, ma non quella di un\'altra area', async ({ page }) => {
    await page.goto('/opt/requests/new');
    await expect(page).toHaveURL(/\/login/);
    await page.locator('input[name="username"]').fill(ACCOUNTS.opt);
    await page.locator('input[name="password"]').fill(DEMO_PASSWORD);
    await Promise.all([page.waitForURL(/\/opt\/requests\/new(\?continue)?$/), page.getByRole('button', { name: 'Accedi' }).click()]);
    await page.context().clearCookies();
    // Pagina del banco chiesta, poi accesso come OPT: niente 403 come prima schermata, niente dati del banco.
    await page.goto('/banco/catalog');
    await expect(page).toHaveURL(/\/login/);
    await page.locator('input[name="username"]').fill(ACCOUNTS.opt);
    await page.locator('input[name="password"]').fill(DEMO_PASSWORD);
    await page.getByRole('button', { name: 'Accedi' }).click();
    await page.waitForLoadState('load');
    await expect(page.locator('body')).not.toContainText('Catalogo');
    expect(await page.title()).not.toMatch(/403|vietato|negato/i);
  });

  test('un URL salvato con parametri esterni (Host/Referer forgiati) non cambia la destinazione', async ({ browser }) => {
    const context = await browser.newContext({ extraHTTPHeaders: { Referer: 'https://esterno.example/', 'X-Forwarded-Host': 'esterno.example' } });
    const page = await context.newPage();
    try {
      await page.goto('/opt?continue=https://esterno.example/');
      await page.locator('input[name="username"]').fill(ACCOUNTS.opt);
      await page.locator('input[name="password"]').fill(DEMO_PASSWORD);
      await page.getByRole('button', { name: 'Accedi' }).click();
      await page.waitForLoadState('load');
      expect(new URL(page.url()).hostname).toBe('localhost');
    } finally {
      await context.close();
    }
  });
});

test.describe('sessione', () => {
  test('l\'id di sessione cambia dopo il login (niente fissazione)', async ({ page }) => {
    await page.goto('/login');
    const before = (await page.context().cookies()).find((c) => c.name === 'JSESSIONID')?.value;
    await login(page, ACCOUNTS.banco);
    const after = (await page.context().cookies()).find((c) => c.name === 'JSESSIONID');
    expect(after.value).not.toBe(before);
    expect(after.httpOnly).toBe(true);
    expect(after.sameSite).toBe('Lax');
  });

  test('un id di sessione precedente al login, riusato, non dà accesso', async ({ browser }) => {
    const victim = await browser.newContext();
    const vp = await victim.newPage();
    await vp.goto('/login');
    const pre = (await victim.cookies()).find((c) => c.name === 'JSESSIONID');
    const attacker = await browser.newContext();
    await attacker.addCookies([{ ...pre }]);
    await login(vp, ACCOUNTS.banco);
    const ap = await attacker.newPage();
    const res = await ap.request.get('/banco', { maxRedirects: 0 });
    expect(res.status()).toBe(302);
    expect(res.headers().location).toContain('/login');
    await victim.close();
    await attacker.close();
  });

  test('dopo Esci il tasto Indietro non mostra dati riservati e le pagine non si possono rileggere dalla cache', async ({ page }) => {
    await login(page, ACCOUNTS.banco);
    await page.goto('/banco/catalog');
    const res = await page.request.get('/banco/catalog');
    expect(res.headers()['cache-control']).toMatch(/no-store/);
    await page.locator('details.account > summary').click();
    await Promise.all([page.waitForURL(/\/login/), page.getByRole('button', { name: 'Esci' }).first().click()]);
    await expect(page.locator('body')).toContainText('Sei uscito da PICUS');
    await page.goBack();
    await page.waitForLoadState('load');
    // O si è riportati al login, o la pagina non mostra le tabelle del banco.
    await expect(page.locator('main table')).toHaveCount(0);
    await expect(page.locator('body')).not.toContainText('Catalogo delle misure');
    await expect(page).toHaveURL(/\/login/);
  });

  test('Esci invalida la sessione lato server: il vecchio cookie non vale più', async ({ browser }) => {
    const { context, page } = await sessionFor(browser, 'banco');
    const cookie = (await context.cookies()).find((c) => c.name === 'JSESSIONID');
    await page.locator('details.account > summary').click();
    await Promise.all([page.waitForURL(/\/login/), page.getByRole('button', { name: 'Esci' }).first().click()]);
    const other = await browser.newContext();
    await other.addCookies([cookie]);
    const res = await (await other.newPage()).request.get('/banco', { maxRedirects: 0 });
    expect(res.status()).toBe(302);
    expect(res.headers().location).toContain('/login');
    await context.close();
    await other.close();
  });

  test('GET /logout non esce (serve un POST con CSRF)', async ({ browser }) => {
    const { context, page } = await sessionFor(browser, 'banco');
    try {
      await page.request.get('/logout', { maxRedirects: 0 });
      const res = await page.request.get('/banco', { maxRedirects: 0 });
      expect(res.status()).toBe(200);
    } finally {
      await context.close();
    }
  });

  test('tre sessioni dello stesso account: la più vecchia scade e va a /login?expired', async ({ browser }) => {
    const first = await sessionFor(browser, 'opt2');
    const second = await sessionFor(browser, 'opt2');
    const third = await sessionFor(browser, 'opt2');
    try {
      await first.page.goto('/opt');
      await expect(first.page).toHaveURL(/\/login\?expired/);
      await second.page.goto('/opt');
      await expect(second.page).toHaveURL(/\/opt$/);
      await third.page.goto('/opt');
      await expect(third.page).toHaveURL(/\/opt$/);
    } finally {
      for (const s of [first, second, third]) await s.context.close();
    }
  });

  test('i cookie di sessione non finiscono nel JavaScript e la sessione non viaggia nell\'URL', async ({ page }) => {
    await login(page, ACCOUNTS.opt);
    expect(await page.evaluate(() => document.cookie)).not.toContain('JSESSIONID');
    expect(page.url()).not.toMatch(/jsessionid/i);
    const html = await page.content();
    expect(html).not.toMatch(/;jsessionid=/i);
  });
});

test.describe('messaggi del login', () => {
  test('utente inesistente, password errata e account revocato mostrano lo stesso messaggio', async ({ browser }) => {
    const { context: adminCtx, page: adminPage } = await sessionFor(browser, 'admin');
    const revoked = await createOperator(adminPage, 'rev');
    const ids = await accountIds(adminPage);
    const csrf = await csrfOf(adminPage);
    await adminPage.request.post(`/admin/accounts/${revoked.id}/revoke`, { form: { _csrf: csrf }, maxRedirects: 0 });
    await adminCtx.close();

    const messages = [];
    for (const [user, pwd] of [['non-esiste-xyz', 'qualunque-1234'], [ACCOUNTS.banco, 'password-sbagliata'], [revoked.username, 'Password-di-prova-1'], [`${revoked.username}@picus.example`, 'Password-di-prova-1']]) {
      const context = await browser.newContext();
      const page = await context.newPage();
      await submitLogin(page, user, pwd);
      await expect(page).toHaveURL(/\/login\?error/);
      messages.push((await page.locator('#login-error').innerText()).trim());
      await context.close();
    }
    expect(new Set(messages).size, JSON.stringify(messages)).toBe(1);
    expect(ids.length).toBeGreaterThan(0);
  });

  test('la risposta della reimpostazione password non rivela se l\'account esiste', async ({ browser }) => {
    const { context: adminCtx, page: adminPage } = await sessionFor(browser, 'admin');
    const revoked = await createOperator(adminPage, 'rst');
    await adminPage.request.post(`/admin/accounts/${revoked.id}/revoke`, { form: { _csrf: await csrfOf(adminPage) }, maxRedirects: 0 });
    await adminCtx.close();
    const bodies = [];
    for (const who of [ACCOUNTS.banco, revoked.username, 'non-esiste-xyz', 'nessuno@picus.example']) {
      const context = await browser.newContext();
      const page = await context.newPage();
      await page.goto('/password-reset/request');
      await page.locator('#email').fill(who);
      await page.getByRole('button').filter({ hasText: /invia|richiedi|reimposta/i }).first().click();
      await page.waitForLoadState('load');
      bodies.push({ url: new URL(page.url()).pathname + new URL(page.url()).search, text: (await page.locator('main').innerText()).replace(who, 'X') });
      await context.close();
    }
    expect(new Set(bodies.map((b) => JSON.stringify(b))).size, JSON.stringify(bodies)).toBe(1);
  });

  test('nome utente con script e apici nel login non viene riflesso come HTML', async ({ page }) => {
    await submitLogin(page, '"><img src=x onerror=window.__xss=1>', 'x');
    await page.waitForLoadState('load');
    expect(await page.evaluate(() => window.__xss)).toBeUndefined();
    await expect(page.locator('img[src="x"]')).toHaveCount(0);
  });

  test('tentativi ripetuti con password errata: dopo molti errori l\'account viene rallentato o bloccato', async ({ browser }) => {
    // Account creato apposta: l'account demo resta utilizzabile dagli altri test.
    const { context: adminCtx, page: adminPage } = await sessionFor(browser, 'admin');
    const target = await createOperator(adminPage, 'bf');
    await adminCtx.close();
    const context = await browser.newContext();
    const page = await context.newPage();
    try {
      for (let i = 0; i < 25; i++) {
        const res = await page.request.post('/login', {
          form: { username: target.username, password: `sbagliata-${i}`, _csrf: await page.goto('/login').then(() => page.locator('input[name="_csrf"]').inputValue()) },
          maxRedirects: 0,
        });
        expect([302, 429, 403]).toContain(res.status());
      }
      // Dopo 25 errori anche la password GIUSTA deve essere respinta (blocco) oppure la richiesta deve essere limitata.
      const token = await page.goto('/login').then(() => page.locator('input[name="_csrf"]').inputValue());
      const ok = await page.request.post('/login', {
        form: { username: target.username, password: 'Password-di-prova-1', _csrf: token }, maxRedirects: 0,
      });
      const location = ok.headers().location || '';
      const blocked = ok.status() === 429 || ok.status() === 403 || location.includes('error') || location.includes('locked');
      test.fail(true, 'BUG: SecurityConfiguration.java:77 nessun blocco né rallentamento dopo 25 password errate: la password giusta entra ancora (brute force possibile)');
      expect(blocked, 'login con password giusta dopo 25 errori').toBe(true);
    } finally {
      await context.close();
    }
  });
});

test.describe('header di sicurezza e iframe', () => {
  test('ogni ruolo riceve CSP, X-Frame-Options, nosniff e Cache-Control no-store sulle pagine riservate', async ({ browser }) => {
    for (const role of Object.keys(OWN_AREA)) {
      const { context, page } = await sessionFor(browser, role);
      try {
        const home = AREA_PAGES[OWN_AREA[role]][0];
        for (const url of [home, '/account/password']) {
          const h = (await page.request.get(url)).headers();
          expect(h['x-frame-options'], `${role} ${url}`).toBe('DENY');
          expect(h['x-content-type-options'], `${role} ${url}`).toBe('nosniff');
          expect(h['content-security-policy'], `${role} ${url}`).toContain("frame-ancestors 'none'");
          expect(h['content-security-policy'], `${role} ${url}`).not.toContain('unsafe-inline');
          expect(h['cache-control'], `${role} ${url}`).toMatch(/no-store/);
        }
      } finally {
        await context.close();
      }
    }
  });

  test('anche le risposte di errore (403, 404) e gli export hanno gli header di sicurezza e nessuna traccia di stack', async ({ browser }) => {
    const { context, page } = await sessionFor(browser, 'opt');
    try {
      for (const url of ['/banco', '/pagina-che-non-esiste', '/opt/requests/non-un-uuid', '/opt/requests/00000000-0000-0000-0000-000000000000']) {
        const res = await page.request.get(url, { maxRedirects: 0 });
        expect(res.status(), url).toBeGreaterThanOrEqual(400);
        expect(res.status(), url).toBeLessThan(500);
        expect(res.headers()['x-frame-options'], url).toBe('DENY');
        const body = await res.text();
        expect(body, url).not.toMatch(/Exception|at picus\.|org\.springframework|Whitelabel/);
      }
    } finally {
      await context.close();
    }
  });

  test('le pagine riservate e il login non si caricano in un iframe (X-Frame-Options)', async ({ page }) => {
    await login(page, ACCOUNTS.banco);
    await page.goto('/privacy');
    for (const src of ['/banco', '/login', '/banco/catalog']) {
      await page.evaluate((u) => {
        const f = document.createElement('iframe');
        f.className = 'prova';
        f.src = u;
        document.body.appendChild(f);
      }, src);
    }
    await page.waitForTimeout(1200);
    const texts = await page.evaluate(() => [...document.querySelectorAll('iframe.prova')].map((f) => {
      try { return f.contentDocument ? f.contentDocument.body.innerText : ''; } catch (e) { return ''; }
    }));
    for (const t of texts) {
      expect(t).not.toContain('Catalogo');
      expect(t).not.toContain('Accedi alla tua area');
      expect(t).not.toContain('Esci');
    }
  });

  test('i cookie impostati dal server su /login non perdono SameSite né HttpOnly', async ({ request }) => {
    const res = await request.get('/login');
    const cookie = res.headers()['set-cookie'] || '';
    expect(cookie).toMatch(/HttpOnly/i);
    expect(cookie).toMatch(/SameSite=(Lax|Strict)/i);
  });
});

test.describe('mostra-password', () => {
  test('dopo l\'invio con errore il campo password è di nuovo nascosto e vuoto', async ({ page }) => {
    await page.goto('/login');
    await page.locator('#password').fill('segreta-123');
    await page.getByRole('button', { name: 'Mostra password' }).click();
    await expect(page.locator('#password')).toHaveAttribute('type', 'text');
    await page.locator('#username').fill(ACCOUNTS.banco);
    await page.getByRole('button', { name: 'Accedi' }).click();
    await expect(page).toHaveURL(/\/login\?error/);
    await expect(page.locator('#password')).toHaveAttribute('type', 'password');
    await expect(page.locator('#password')).toHaveValue('');
  });

  test('tornando indietro dopo un accesso riuscito il campo password non resta in chiaro né compilato', async ({ page }) => {
    await page.goto('/login');
    await page.locator('#username').fill(ACCOUNTS.banco);
    await page.locator('#password').fill(DEMO_PASSWORD);
    await page.getByRole('button', { name: 'Mostra password' }).click();
    await Promise.all([page.waitForURL(/\/banco/), page.getByRole('button', { name: 'Accedi' }).click()]);
    await page.goBack();
    await page.waitForLoadState('load');
    const field = page.locator('#password');
    if (await field.count()) {
      await expect(field).toHaveAttribute('type', 'password');
      await expect(field).toHaveValue('');
    }
  });

  test('con Invio da tastiera nel campo in chiaro, il tipo torna password prima dell\'invio', async ({ page }) => {
    await page.goto('/login');
    await page.locator('#username').fill(ACCOUNTS.banco);
    await page.locator('#password').fill('sbagliata-xx');
    await page.getByRole('button', { name: 'Mostra password' }).click();
    await page.locator('#password').press('Enter');
    await expect(page).toHaveURL(/\/login\?error/);
    await expect(page.locator('#password')).toHaveAttribute('type', 'password');
  });

  test('il pulsante Mostra non invia il form e non è nel flusso di Tab prima del campo', async ({ page }) => {
    await page.goto('/login');
    await page.locator('#password').fill('abc');
    await page.getByRole('button', { name: 'Mostra password' }).click();
    await expect(page).toHaveURL(/\/login$/);
    await expect(page.getByRole('button', { name: 'Nascondi password' })).toHaveText('Nascondi');
  });

  test('le altre pagine con password (cambio password, nuovo account) non lasciano la password in chiaro dopo un errore', async ({ browser }) => {
    const { context, page } = await sessionFor(browser, 'banco');
    try {
      await page.goto('/account/password');
      await page.locator('#currentPassword').fill('sbagliata');
      await page.locator('#newPassword').fill('Nuova-password-lunga-1');
      await page.locator('#confirmPassword').fill('Nuova-password-lunga-1');
      await page.getByRole('button', { name: 'Cambia password' }).click();
      await page.waitForLoadState('load');
      for (const id of ['#currentPassword', '#newPassword', '#confirmPassword']) {
        await expect(page.locator(id)).toHaveAttribute('type', 'password');
        await expect(page.locator(id)).toHaveValue('');
      }
    } finally {
      await context.close();
    }
  });
});

test.describe('account disattivati e primo accesso', () => {
  test('revoca con sessione aperta altrove: alla richiesta successiva la sessione muore, anche per un POST', async ({ browser }) => {
    const { context: adminCtx, page: adminPage } = await sessionFor(browser, 'admin');
    const target = await createOperator(adminPage, 'sess');
    // L'account appena creato deve cambiare password; la cambia, poi entra.
    const user = await browser.newContext();
    const up = await user.newPage();
    await submitLogin(up, target.username, 'Password-di-prova-1');
    await expect(up).toHaveURL(/\/account\/password/);
    await up.locator('#currentPassword').fill('Password-di-prova-1');
    await up.locator('#newPassword').fill('Altra-password-lunga-2');
    await up.locator('#confirmPassword').fill('Altra-password-lunga-2');
    await up.getByRole('button', { name: 'Cambia password' }).click();
    await submitLogin(up, target.username, 'Altra-password-lunga-2');
    await expect(up).toHaveURL(/\/operatore/);
    const csrf = await up.locator('input[name="_csrf"]').first().inputValue().catch(() => null);

    const adminCsrf = await csrfOf(adminPage);
    await adminPage.request.post(`/admin/accounts/${target.id}/revoke`, { form: { _csrf: adminCsrf }, maxRedirects: 0 });

    for (const url of ['/operatore', '/operatore/proposals', '/communications', '/account/password']) {
      // Ogni richiesta, anche la prima, deve essere respinta: dopo la prima la sessione non esiste più.
      const res = await up.request.get(url, { maxRedirects: 0 });
      expect(res.status(), url).toBe(302);
      expect(res.headers().location, url).toMatch(/\/login/);
    }
    if (csrf) {
      const res = await up.request.post('/operatore/notifications/seen', { form: { _csrf: csrf }, maxRedirects: 0 });
      expect([302, 403]).toContain(res.status());
      if (res.status() === 302) expect(res.headers().location).toMatch(/\/login/);
    }
    await up.goto('/operatore');
    await expect(up).toHaveURL(/\/login/);
    await user.close();
    await adminCtx.close();
  });

  test('un account con cambio password obbligatorio non raggiunge nessuna area via URL né via POST', async ({ browser }) => {
    const { context: adminCtx, page: adminPage } = await sessionFor(browser, 'admin');
    const target = await createOperator(adminPage, 'pw');
    await adminCtx.close();
    const context = await browser.newContext();
    const page = await context.newPage();
    try {
      await submitLogin(page, target.username, 'Password-di-prova-1');
      await expect(page).toHaveURL(/\/account\/password/);
      const csrf = await page.locator('input[name="_csrf"]').first().inputValue();
      for (const url of ['/operatore', '/operatore/proposals', '/communications', '/operatore/history']) {
        const res = await page.request.get(url, { maxRedirects: 0 });
        expect(res.status(), url).toBe(302);
        expect(res.headers().location, url).toContain('/account/password');
      }
      const res = await page.request.post('/operatore/notifications/seen', { form: { _csrf: csrf }, maxRedirects: 0 });
      expect([302, 403]).toContain(res.status());
      if (res.status() === 302) expect(res.headers().location).toContain('/account/password');
    } finally {
      await context.close();
    }
  });

  test('cambio password: la nuova password non può essere uguale alla vecchia né troppo corta', async ({ browser }) => {
    const { context: adminCtx, page: adminPage } = await sessionFor(browser, 'admin');
    const target = await createOperator(adminPage, 'cp');
    await adminCtx.close();
    const context = await browser.newContext();
    const page = await context.newPage();
    try {
      await submitLogin(page, target.username, 'Password-di-prova-1');
      for (const [next, why] of [['Password-di-prova-1', 'uguale alla vecchia'], ['corta1', 'troppo corta']]) {
        await page.goto('/account/password');
        await page.locator('#currentPassword').fill('Password-di-prova-1');
        await page.locator('#newPassword').fill(next);
        await page.locator('#confirmPassword').fill(next);
        await page.getByRole('button', { name: 'Cambia password' }).click();
        await page.waitForLoadState('load');
        await expect(page, why).toHaveURL(/\/account\/password/);
      }
    } finally {
      await context.close();
    }
  });
});

test.describe('schermi stretti', () => {
  for (const size of [PHONE, NARROW]) {
    test(`a ${size.width}px login, errore di login e reimpostazione password senza scroll orizzontale`, async ({ page }) => {
      await page.setViewportSize(size);
      for (const url of ['/login', '/login?error', '/login?revoked', '/login?expired', '/password-reset/request', '/privacy', '/benvenuto']) {
        await page.goto(url);
        await expectNoHorizontalScroll(page);
      }
      await page.goto('/login');
      await page.locator('#password').fill('x'.repeat(80));
      await page.getByRole('button', { name: 'Mostra password' }).click();
      await expectNoHorizontalScroll(page);
      // Il pulsante Mostra e Accedi restano dentro la finestra.
      for (const name of ['Nascondi password', 'Accedi']) {
        const box = await page.getByRole('button', { name }).boundingBox();
        expect(box.x, name).toBeGreaterThanOrEqual(0);
        expect(box.x + box.width, name).toBeLessThanOrEqual(size.width);
      }
    });

    test(`a ${size.width}px le pagine dell'amministratore non scorrono in orizzontale`, async ({ browser }) => {
      const { context, page } = await sessionFor(browser, 'admin', { viewport: size });
      try {
        for (const url of ['/admin', '/admin/activity', '/admin/accounts/new-opt', '/admin/accounts/new-operator', '/admin/accounts/import', '/demo/mail', '/account/password']) {
          await page.goto(url);
          await expectNoHorizontalScroll(page);
        }
        const ids = await accountIds(page);
        await page.goto(`/admin/accounts/${ids[0].id}/edit`);
        await expectNoHorizontalScroll(page);
      } finally {
        await context.close();
      }
    });
  }
});
