// Coda richieste del Banco (/banco/requests): presa in carico FIFO, ordinamento e ricerca di elenchi.js, CSV, contatori,
// pannello di dettaglio e schermi stretti. Test avversariali (#237): i casi con test.fail documentano bug reali.
// Le richieste demo ancora in coda sono di tutti: ogni test porta la propria richiesta in testa con portaInTesta().
const { test, expect } = require('@playwright/test');
const { ACCOUNTS, login, submitRequestAsOpt, expectNoHorizontalScroll } = require('./helpers');

const UUID_RE = '[0-9a-f-]{36}';
const inviate = (page) => page.locator('section[aria-labelledby="sez-inviate"]');
const righeInviate = (page) => inviate(page).locator('tbody tr');
const drawer = (page) => page.locator('aside.drawer');

/** Contesto separato con un Banco già autenticato (due operatori = due sessioni). */
async function apriBanco(browser, viewport) {
  const context = await browser.newContext(viewport ? { viewport } : {});
  const page = await context.newPage();
  await login(page, ACCOUNTS.banco);
  await page.goto('/banco/requests');
  return { context, page };
}

/** Numeri («Richiesta 00012») delle Inviate nell'ordine mostrato dal server (prima di elenchi.js: letti dal DOM iniziale). */
async function riferimentiInviate(page) {
  await page.goto('/banco/requests');
  return righeInviate(page).evaluateAll((rows) => rows.map((r) => r.cells[0].textContent.trim()));
}

/** Id della testa della coda (dal form di presa in carico) oppure null se la coda è vuota. */
async function idTesta(page) {
  await page.goto('/banco/requests');
  const action = await inviate(page).locator('form[action$="/take-charge"]').first().getAttribute('action').catch(() => null);
  return action ? action.split('/')[3] : null;
}

/** Token CSRF di un form della pagina corrente: serve per forgiare POST valide dalla stessa sessione. */
const csrf = (page) => page.locator('input[name="_csrf"]').first().getAttribute('value');

async function postPrendi(page, id, token) {
  return page.request.post(`/banco/requests/${id}/take-charge`, { form: { _csrf: token }, maxRedirects: 0 });
}

/**
 * Prende in carico le richieste più vecchie finché `id` non è la testa della coda. Va chiamata con un Banco già
 * connesso. Tocca solo il database di questo server (porta propria): le richieste demo non servono ad altri test.
 */
async function portaInTesta(page, id) {
  for (let i = 0; i < 40; i++) {
    const testa = await idTesta(page);
    if (testa === id) { return; }
    expect(testa, 'la richiesta del test deve essere in coda').not.toBeNull();
    const r = await postPrendi(page, testa, await csrf(page));
    expect([302, 303]).toContain(r.status());
  }
  throw new Error('la richiesta non è arrivata in testa');
}

/** Crea una richiesta e restituisce id e numero (letto dal dettaglio dell'OPT: la coda può ricevere altre richieste nel frattempo). */
async function nuovaRichiesta(browser, page, nota) {
  const id = await submitRequestAsOpt(browser, nota);
  const context = await browser.newContext();
  try {
    const opt = await context.newPage();
    await login(opt, ACCOUNTS.opt);
    await opt.goto(`/opt/requests/${id}`);
    const h1 = await opt.locator('main h1 span').first().textContent();
    const ref = h1.split('·')[0].trim();
    expect(ref).toMatch(/^Richiesta \d+$/);
    return { id, ref };
  } finally {
    await context.close();
  }
}

/** Riga della tabella Inviate con quel numero: testo dell'azione e presenza di Apri e del pulsante. */
const rigaDi = (page, ref) => righeInviate(page).filter({ has: page.locator('td:first-child', { hasText: ref }) });

test.describe('coda del Banco: FIFO e presa in carico', () => {
  let A, B, C;
  let banco;
  test.beforeEach(async ({ browser }) => {
    banco = await apriBanco(browser);
    A = await nuovaRichiesta(browser, banco.page, 'Coda A');
    B = await nuovaRichiesta(browser, banco.page, 'Coda B');
    C = await nuovaRichiesta(browser, banco.page, 'Coda C');
    await portaInTesta(banco.page, A.id);
  });
  test.afterEach(async () => { await banco.context.close(); });

  test('solo la prima ha «Apri» e «Prendi in carico»; le altre hanno la posizione consecutiva', async () => {
    const { page } = banco;
    await page.goto('/banco/requests');
    const dati = await righeInviate(page).evaluateAll((rows) => rows.map((r) => ({
      ref: r.cells[0].textContent.trim(),
      apri: r.querySelectorAll('a[href*="/banco/requests/"]').length,
      prendi: r.querySelectorAll('form[action$="/take-charge"]').length,
      azione: r.cells[5].textContent.replace(/\s+/g, ' ').trim(),
    })));
    expect(dati.length).toBeGreaterThanOrEqual(3);
    expect(dati[0]).toMatchObject({ ref: A.ref, apri: 1, prendi: 1 });
    dati.slice(1).forEach((d, i) => {
      expect(d.apri, d.ref).toBe(0);
      expect(d.prendi, d.ref).toBe(0);
      expect(d.azione, d.ref).toBe(`In coda, posizione ${i + 2}`);
    });
    expect(dati.slice(0, 3).map((d) => d.ref)).toEqual([A.ref, B.ref, C.ref]);
  });

  test('contatori: sezione, scrivania e menu laterale concordano con la tabella', async () => {
    const { page } = banco;
    await page.goto('/banco/requests');
    const n = await righeInviate(page).count();
    await expect(page.locator('nav.request-status-nav a[href="#sez-inviate"]')).toHaveText(`Inviate (${n})`);
    const badge = page.locator('nav.side a[href$="/banco/requests"] .badge [aria-hidden="true"]');
    await expect(badge).toHaveText(String(n));
    await page.goto('/banco');
    await expect(page.locator('ul.tally li').first().locator('strong')).toHaveText(String(n));
    await expect(page.locator('nav.side a[href$="/banco/requests"] .badge [aria-hidden="true"]')).toHaveText(String(n));
  });

  test('POST forgiata sulla seconda richiesta: 409, la coda non cambia e la prima resta in testa', async () => {
    const { page } = banco;
    await page.goto('/banco/requests');
    const prima = await riferimentiInviate(page);
    const token = await csrf(page);
    const r = await postPrendi(page, B.id, token);
    expect(r.status()).toBe(409);
    const dopo = await riferimentiInviate(page);
    expect(dopo).toEqual(prima);
    expect(await idTesta(page)).toBe(A.id);
    // La pagina di dettaglio della seconda non si apre: torna alla coda con il messaggio.
    await page.goto(`/banco/requests/${B.id}`);
    await expect(page).toHaveURL(/\/banco\/requests$/);
    await expect(page.locator('main')).toContainText('Si apre solo la prima richiesta in coda.');
  });

  test('POST forgiata: senza CSRF 403, come OPT 403, id inesistente 404, id non UUID 400, GET non cambia nulla', async ({ browser }) => {
    const { page } = banco;
    await page.goto('/banco/requests');
    const token = await csrf(page);
    const senza = await page.request.post(`/banco/requests/${A.id}/take-charge`, { maxRedirects: 0 });
    expect(senza.status()).toBe(403);
    const falso = await page.request.post(`/banco/requests/${A.id}/take-charge`, { form: { _csrf: 'sbagliato' }, maxRedirects: 0 });
    expect(falso.status()).toBe(403);
    const inesistente = await postPrendi(page, '00000000-0000-4000-8000-000000000000', token);
    expect(inesistente.status()).toBe(404);
    const nonUuid = await postPrendi(page, 'abc', token);
    expect(nonUuid.status()).toBe(400);
    const get = await page.request.get(`/banco/requests/${A.id}/take-charge`, { maxRedirects: 0 });
    expect([404, 405]).toContain(get.status());
    expect(await idTesta(page)).toBe(A.id);

    // Un OPT con la propria CSRF valida non può prendere in carico.
    const ctx = await browser.newContext();
    const opt = await ctx.newPage();
    await login(opt, ACCOUNTS.opt);
    await opt.goto('/opt/requests/new');
    const tokenOpt = await csrf(opt);
    const comeOpt = await opt.request.post(`/banco/requests/${A.id}/take-charge`, { form: { _csrf: tokenOpt }, maxRedirects: 0 });
    expect([403, 404]).toContain(comeOpt.status());
    await ctx.close();
    expect(await idTesta(page)).toBe(A.id);
  });

  test('due operatori contemporanei sulla stessa testa: una sola presa in carico, la seconda non scavalca', async ({ browser }) => {
    const { page } = banco;
    const secondo = await apriBanco(browser);
    await page.goto('/banco/requests');
    await secondo.page.goto('/banco/requests');
    const t1 = await csrf(page);
    const t2 = await csrf(secondo.page);
    const esiti = await Promise.all([postPrendi(page, A.id, t1), postPrendi(secondo.page, A.id, t2)]);
    const stati = esiti.map((r) => r.status()).sort();
    await secondo.context.close();
    expect(stati[0]).toBeLessThan(400);   // una è passata (redirect)
    expect(stati[1]).toBe(409);           // l'altra riceve il conflitto
    // B non è stata presa al posto di A: è la nuova testa, ancora Inviata.
    expect(await idTesta(page)).toBe(B.id);
    await expect(rigaDi(page, B.ref).locator('form[action$="/take-charge"]')).toHaveCount(1);
  });

  test('form rimasto aperto dopo che un altro operatore ha preso la prima: B non viene presa al suo posto', async ({ browser }) => {
    const { page } = banco;
    const secondo = await apriBanco(browser);
    await page.goto('/banco/requests');   // vecchio form: testa = A
    await expect(rigaDi(page, A.ref).locator('form[action$="/take-charge"]')).toHaveCount(1);
    await secondo.page.locator('form[action$="/take-charge"]').first().getByRole('button').click();
    await secondo.page.locator('dialog.confirm-dialog').getByRole('button', { name: 'Prendi in carico' }).click();
    await secondo.page.waitForURL(new RegExp(`/banco/requests/${A.id}$`));
    await secondo.context.close();
    await rigaDi(page, A.ref).locator('form[action$="/take-charge"]').getByRole('button').click();
    await page.locator('dialog.confirm-dialog').getByRole('button', { name: 'Prendi in carico' }).click();
    await page.waitForLoadState('load');
    expect(await idTesta(page)).toBe(B.id);
    await expect(page.locator('section[aria-labelledby="sez-lavorazione"]')).not.toContainText(B.ref);
  });

  test('form scaduto: la risposta alla conferma mantiene la navigazione dell\'area Banco', async ({ browser }) => {
    test.fail(true, 'BUG: BancoController.java:139-144 il conflitto della presa in carico esce da RequestErrorHandler come testo semplice (409), senza pagina né messaggio nella coda');
    const { page } = banco;
    const secondo = await apriBanco(browser);
    await page.goto('/banco/requests');
    await expect(rigaDi(page, A.ref).locator('form[action$="/take-charge"]')).toHaveCount(1);
    await secondo.page.locator('form[action$="/take-charge"]').first().getByRole('button').click();
    await secondo.page.locator('dialog.confirm-dialog').getByRole('button', { name: 'Prendi in carico' }).click();
    await secondo.page.waitForURL(new RegExp(`/banco/requests/${A.id}$`));
    await secondo.context.close();
    await rigaDi(page, A.ref).locator('form[action$="/take-charge"]').getByRole('button').click();
    await page.locator('dialog.confirm-dialog').getByRole('button', { name: 'Prendi in carico' }).click();
    await page.waitForLoadState('load');
    await expect(page.locator('nav.side')).toBeVisible({ timeout: 2000 });
  });

  test('presa in carico dal pulsante: A passa In lavorazione, B diventa la testa e le posizioni scalano', async () => {
    const { page } = banco;
    await page.goto('/banco/requests');
    const prima = await righeInviate(page).count();
    await rigaDi(page, A.ref).locator('form[action$="/take-charge"]').getByRole('button').click();
    await expect(page.getByRole('dialog')).toContainText('La richiesta passerà a In lavorazione.');
    await page.locator('dialog.confirm-dialog').getByRole('button', { name: 'Prendi in carico' }).click();
    await expect(page).toHaveURL(new RegExp(`/banco/requests/${A.id}$`));
    await expect(page.locator('main')).toContainText('Richiesta presa in carico.');
    await expect(page.locator('main h1 .state')).toHaveText('In lavorazione');

    await page.goto('/banco/requests');
    await expect(righeInviate(page)).toHaveCount(prima - 1);
    await expect(rigaDi(page, A.ref)).toHaveCount(0);
    await expect(page.locator('section[aria-labelledby="sez-lavorazione"]')).toContainText(A.ref);
    await expect(rigaDi(page, B.ref).locator('form[action$="/take-charge"]')).toHaveCount(1);
    await expect(rigaDi(page, C.ref).locator('td').last()).toHaveText('In coda, posizione 2');
    await expect(page.locator('nav.side a[href$="/banco/requests"] .badge [aria-hidden="true"]')).toHaveText(String(prima - 1));
    // Doppio invio con il form di A ormai vecchio: la POST ripetuta non cambia nulla.
    const r = await postPrendi(page, A.id, await csrf(page));
    expect(r.status()).toBe(409);
    expect(await idTesta(page)).toBe(B.id);
  });

  test('ordinamento e ricerca non spostano «Prendi in carico» su un\'altra riga e non scavalcano la FIFO', async () => {
    const { page } = banco;
    await page.goto('/banco/requests');
    const mappa = async () => righeInviate(page).evaluateAll((rows) => Object.fromEntries(rows.map((r) => [
      r.cells[0].textContent.trim(),
      (r.querySelector('form[action$="/take-charge"]') ? 'PRENDI' : r.cells[5].textContent.replace(/\s+/g, ' ').trim()),
    ])));
    const iniziale = await mappa();
    const sezione = inviate(page);
    for (const colonna of ['Numero', 'Misura', 'Destinatario', 'Arrivata il', 'Stato']) {
      const b = sezione.locator(`thead th .sort-btn[aria-label="Ordina per ${colonna}"]`);
      await b.click();
      expect(await mappa(), `${colonna} crescente`).toEqual(iniziale);
      await b.click();
      expect(await mappa(), `${colonna} decrescente`).toEqual(iniziale);
      await expect(sezione.locator('form[action$="/take-charge"]')).toHaveCount(1);
      await expect(righeInviate(page).filter({ has: page.locator('form[action$="/take-charge"]') }).locator('td').first()).toHaveText(A.ref);
    }
    // Ricerca per un'altra riga: il suo testo è «In coda, posizione N», mai un pulsante.
    await sezione.getByRole('searchbox').fill(C.ref);
    const visibili = sezione.locator('tbody tr:not([data-list-out="1"])');
    await expect(visibili).toHaveCount(1);
    await expect(visibili.locator('td').first()).toHaveText(C.ref);
    await expect(sezione.locator('tbody tr:not([data-list-out="1"]) form[action$="/take-charge"]')).toHaveCount(0);
    await sezione.getByRole('searchbox').fill('');
    // Ordina per numero decrescente e prendi in carico dalla riga con il pulsante: deve essere A, non la prima in vista.
    const b = sezione.locator('thead th .sort-btn[aria-label="Ordina per Numero"]');
    await b.click();
    await b.click();
    await righeInviate(page).filter({ has: page.locator('form[action$="/take-charge"]') }).getByRole('button').click();
    await page.locator('dialog.confirm-dialog').getByRole('button', { name: 'Prendi in carico' }).click();
    await expect(page).toHaveURL(new RegExp(`/banco/requests/${A.id}$`));
  });

  test('la ricerca nella coda non trova le etichette dei pulsanti d\'azione', async () => {
    test.fail(true, 'BUG: elenchi.js:96 la ricerca usa row.textContent: «prendi» o «in coda» mostrano righe per il testo dell\'azione, non per i dati');
    const { page } = banco;
    await page.goto('/banco/requests');
    await inviate(page).getByRole('searchbox').fill('prendi in carico');
    await expect(inviate(page).locator('.list-count')).toHaveText(new RegExp(`^0 di ${await righeInviate(page).count()}$`), { timeout: 2000 });
  });

  test('CSV della coda: stesso ordine della pagina, posizioni, nessuna nota, solo Banco', async ({ browser }) => {
    const { page } = banco;
    await page.goto('/banco/requests');
    const r = await page.request.get('/banco/requests/export.csv');
    expect(r.status()).toBe(200);
    expect(r.headers()['content-type']).toContain('text/csv');
    expect(r.headers()['content-disposition']).toContain('picus-richieste.csv');
    const testo = (await r.body()).toString('utf8');
    expect(testo.charCodeAt(0)).toBe(0xFEFF);
    const righe = testo.slice(1).split('\r\n').filter(Boolean).map((l) => l.split(';'));
    expect(righe[0]).toEqual(['Numero', 'Misura', 'Destinatario', 'Arrivata il', 'Stato', 'Posizione in coda', 'Giorni di attesa']);
    const csvInviate = righe.slice(1).filter((c) => c[4] === 'Inviata');
    const pagina = await riferimentiInviate(page);
    expect(csvInviate.map((c) => c[0])).toEqual(pagina);
    csvInviate.forEach((c, i) => expect(c[5], c[0]).toBe(String(i + 1)));
    expect(testo).not.toContain('Coda A');
    expect(testo).not.toContain('Coda B');
    // Tutte le righe del CSV hanno 7 colonne anche con le chiuse e le in lavorazione.
    righe.forEach((c) => expect(c).toHaveLength(7));

    const ctx = await browser.newContext();
    const opt = await ctx.newPage();
    await login(opt, ACCOUNTS.opt);
    const comeOpt = await opt.request.get('/banco/requests/export.csv', { maxRedirects: 0 });
    expect([302, 403]).toContain(comeOpt.status());
    const anonimo = await (await browser.newContext()).request.get('/banco/requests/export.csv', { maxRedirects: 0 });
    expect([302, 401, 403]).toContain(anonimo.status());
    await ctx.close();
  });
});

test.describe('pannello di dettaglio dal Banco', () => {
  let A, B;
  let banco;
  test.beforeEach(async ({ browser }) => {
    banco = await apriBanco(browser);
    A = await nuovaRichiesta(browser, banco.page, 'Pannello coda A');
    B = await nuovaRichiesta(browser, banco.page, 'Pannello coda B');
    await portaInTesta(banco.page, A.id);
  });
  test.afterEach(async () => { await banco.context.close(); });

  test('«Apri» sulla testa apre il pannello e la presa in carico dal pannello porta alla pagina intera', async () => {
    const { page } = banco;
    await page.goto('/banco/requests');
    await rigaDi(page, A.ref).getByRole('link', { name: `Apri ${A.ref}` }).click();
    await expect(drawer(page)).toBeVisible();
    await expect(drawer(page).locator('.drawer-body h1')).toContainText(A.ref);
    await expect(drawer(page).locator('.drawer-body')).toContainText('Pannello coda A');
    await expect(page).toHaveURL(/\/banco\/requests$/);
    await drawer(page).getByRole('button', { name: 'Prendi in carico' }).click();
    await page.locator('dialog.confirm-dialog').getByRole('button', { name: 'Prendi in carico' }).click();
    await expect(page).toHaveURL(new RegExp(`/banco/requests/${A.id}$`));
    await expect(page.locator('main h1 .state')).toHaveText('In lavorazione');
    await expect(page.locator('aside.drawer')).toHaveCount(0);
    expect(await idTesta(page)).toBe(B.id);
  });

  test('link forgiato verso una richiesta non prima: nessun pannello, si torna alla coda con il messaggio', async () => {
    const { page } = banco;
    await page.goto('/banco/requests');
    await page.evaluate((id) => {
      const a = document.createElement('a');
      a.href = `/banco/requests/${id}`;
      a.id = 'forgiato';
      a.textContent = 'forgiato';
      document.querySelector('main').appendChild(a);
    }, B.id);
    await page.locator('#forgiato').click();
    await expect(page).toHaveURL(/\/banco\/requests$/);
    await expect(page.locator('main')).toContainText('Si apre solo la prima richiesta in coda.');
    await expect(page.locator('body.drawer-open')).toHaveCount(0);
    await expect(drawer(page)).toHaveCount(0);
  });

  test('pannello aperto mentre un altro operatore prende la richiesta: il pulsante scaduto non scavalca', async ({ browser }) => {
    test.fail(true, 'BUG: BancoController.java:139-144 il conflitto della presa in carico dal pannello scaduto non viene gestito: pagina di solo testo 409');
    const { page } = banco;
    await page.goto('/banco/requests');
    await rigaDi(page, A.ref).getByRole('link', { name: `Apri ${A.ref}` }).click();
    await expect(drawer(page).getByRole('button', { name: 'Prendi in carico' })).toBeVisible();
    const altro = await apriBanco(browser);
    await altro.page.locator('form[action$="/take-charge"]').first().getByRole('button').click();
    await altro.page.locator('dialog.confirm-dialog').getByRole('button', { name: 'Prendi in carico' }).click();
    await altro.page.waitForURL(new RegExp(`/banco/requests/${A.id}$`));
    await altro.context.close();
    await drawer(page).getByRole('button', { name: 'Prendi in carico' }).click();
    await page.locator('dialog.confirm-dialog').getByRole('button', { name: 'Prendi in carico' }).click();
    await page.waitForLoadState('load');
    await expect(page.locator('nav.side')).toBeVisible({ timeout: 2000 });
  });

  test('pannello aperto: B non viene mai presa al posto di A neppure con il form scaduto', async ({ browser }) => {
    const { page } = banco;
    await page.goto('/banco/requests');
    await rigaDi(page, A.ref).getByRole('link', { name: `Apri ${A.ref}` }).click();
    await expect(drawer(page).getByRole('button', { name: 'Prendi in carico' })).toBeVisible();
    const altro = await apriBanco(browser);
    await altro.page.locator('form[action$="/take-charge"]').first().getByRole('button').click();
    await altro.page.locator('dialog.confirm-dialog').getByRole('button', { name: 'Prendi in carico' }).click();
    await altro.page.waitForURL(new RegExp(`/banco/requests/${A.id}$`));
    await altro.context.close();
    await drawer(page).getByRole('button', { name: 'Prendi in carico' }).click();
    await page.locator('dialog.confirm-dialog').getByRole('button', { name: 'Prendi in carico' }).click();
    await page.waitForLoadState('load');
    expect(await idTesta(page)).toBe(B.id);
  });
});

test.describe('coda del Banco su schermi stretti', () => {
  for (const w of [375, 320]) {
    test(`a ${w}px nessuno scroll orizzontale, il pulsante resta raggiungibile e il pannello sta nello schermo`, async ({ browser }) => {
      const banco = await apriBanco(browser, { width: w, height: 700 });
      const { page } = banco;
      const A = await nuovaRichiesta(browser, page, 'Stretto A');
      await nuovaRichiesta(browser, page, 'Stretto B');
      await nuovaRichiesta(browser, page, 'Stretto C');
      await portaInTesta(page, A.id);
      for (const url of ['/banco/requests', '/banco']) {
        await page.goto(url);
        await expectNoHorizontalScroll(page);
      }
      await page.goto('/banco/requests');
      await expect(inviate(page).locator('tbody td').first()).toHaveAttribute('data-label', 'Numero');
      const bottone = rigaDi(page, A.ref).locator('form[action$="/take-charge"] button');
      await expect(bottone).toBeVisible();
      const box = await bottone.boundingBox();
      expect(box.x).toBeGreaterThanOrEqual(0);
      expect(box.x + box.width).toBeLessThanOrEqual(w);
      // Il gruppo «Ordina» dello schermo stretto non toglie il pulsante dalla testa.
      await inviate(page).locator('.sort-group .sort-btn').first().click();
      await expect(inviate(page).locator('form[action$="/take-charge"]')).toHaveCount(1);
      await expectNoHorizontalScroll(page);

      await rigaDi(page, A.ref).getByRole('link', { name: `Apri ${A.ref}` }).click();
      await expect(drawer(page).locator('.drawer-body h1')).toBeVisible();
      await expectNoHorizontalScroll(page);
      const d = await drawer(page).boundingBox();
      expect(d.x).toBeGreaterThanOrEqual(0);
      expect(d.x + d.width).toBeLessThanOrEqual(w);
      expect(await drawer(page).locator('.drawer-body').evaluate((e) => e.scrollWidth <= e.clientWidth)).toBe(true);
      await page.keyboard.press('Escape');
      await expect(drawer(page)).toBeHidden();
      await banco.context.close();
    });
  }
});
