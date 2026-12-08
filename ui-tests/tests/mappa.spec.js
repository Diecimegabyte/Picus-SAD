// Mappa dei candidati nel dettaglio Banco (mappa-candidati.js, filtro-mappa.js): attacchi con cambi rapidi,
// Centro PICUS, filtri ostili, navigazione indietro, tastiera, schermi stretti e movimento ridotto.
const { test, expect } = require('@playwright/test');
const { ACCOUNTS, login, expectNoHorizontalScroll } = require('./helpers');

let dettaglio; // percorso del dettaglio di una richiesta In lavorazione, con candidati e Centro PICUS

/** Crea una richiesta per «Altro da definire» (la offre anche il Centro PICUS) e la porta In lavorazione. */
async function preparaRichiesta(browser) {
  const ctx = await browser.newContext();
  const page = await ctx.newPage();
  try {
    await login(page, ACCOUNTS.opt);
    await page.goto('/opt/requests/new');
    await page.locator('#measureId').selectOption({ label: 'Altro da definire' });
    await page.locator('#recipientType').selectOption('NUCLEO');
    await page.locator('#note').fill('Richiesta per i test della mappa');
    await Promise.all([
      page.waitForURL(/\/opt\/requests\/[0-9a-f-]{36}$/),
      page.getByRole('button', { name: 'Invia al Banco' }).click(),
    ]);
    const id = page.url().split('/').pop();
    await login(page, ACCOUNTS.banco);
    for (let i = 0; i < 30; i++) {
      await page.goto(`/banco/requests/${id}`);
      const presa = page.locator('form[data-confirm]').filter({ hasText: 'Prendi in carico' }).first();
      if (page.url().endsWith(id) && !(await presa.count())) { break; }
      if (!page.url().endsWith(id)) { await page.goto('/banco/requests'); }
      await page.locator('form[data-confirm]').filter({ hasText: 'Prendi in carico' }).first().getByRole('button').click();
      await page.getByRole('dialog').getByRole('button', { name: 'Prendi in carico' }).click();
      await page.waitForLoadState();
    }
    return `/banco/requests/${id}`;
  } finally {
    await ctx.close();
  }
}

test.beforeAll(async ({ browser }) => { dettaglio = await preparaRichiesta(browser); });

test.beforeEach(async ({ page }) => {
  page.errori = [];
  page.on('pageerror', (e) => page.errori.push(e.message));
  await login(page, ACCOUNTS.banco);
});
test.afterEach(async ({ page }) => { expect(page.errori, 'errori JavaScript nella pagina').toEqual([]); });

const radio = (page, filtro) => page.locator(`input[name="providerId"]${filtro}`);
const lontano = (page) => radio(page, '[data-remoto="false"]:not([data-comune="Napoli"])').first();

/** Stato della mappa, letto dal DOM: riquadro, centri, linea, punti, comune evidenziato, testo letto dagli screen reader. */
function stato(page) {
  return page.evaluate(() => {
    const svg = document.querySelector('.mappa-candidati svg');
    const centro = (a) => { const b = a.getBBox(); return [b.x + b.width / 2, b.y + b.height / 2]; };
    const rich = svg.querySelector('a.richiesta');
    const cur = svg.querySelectorAll('a[aria-current]');
    const linee = [...svg.querySelectorAll('.segni line.collegamento')].map((l) => ['x1', 'y1', 'x2', 'y2'].map((k) => +l.getAttribute(k)));
    return {
      vb: svg.getAttribute('viewBox').split(/[\s,]+/).map(Number),
      rich: rich && centro(rich),
      nCur: cur.length,
      cur: cur[0] ? { nome: cur[0].querySelector('title').textContent.split(':')[0], c: centro(cur[0]) } : null,
      linee,
      puntiCandidato: svg.querySelectorAll('.segni .punto-candidato').length,
      puntiRichiesta: svg.querySelectorAll('.segni .punto-richiesta').length,
      testo: document.getElementById('mappa-comune').textContent,
    };
  });
}

/** Differenza massima tra il viewBox attuale e quello che l'algoritmo dello script darebbe per richiesta (+ comune). */
function scartoDalRiquadro(page) {
  return page.evaluate(() => {
    const svg = document.querySelector('.mappa-candidati svg');
    const comuni = [svg.querySelector('a.richiesta'), svg.querySelector('a[aria-current]')].filter(Boolean);
    let x1 = Infinity, y1 = Infinity, x2 = -Infinity, y2 = -Infinity;
    comuni.forEach((a) => { const b = a.getBBox(); x1 = Math.min(x1, b.x); y1 = Math.min(y1, b.y); x2 = Math.max(x2, b.x + b.width); y2 = Math.max(y2, b.y + b.height); });
    const w = Math.max(x2 - x1 + 60, 200), h = Math.max(y2 - y1 + 60, 200);
    const atteso = [(x1 + x2) / 2 - w / 2, (y1 + y2) / 2 - h / 2, w, h];
    const vb = svg.getAttribute('viewBox').split(/[\s,]+/).map(Number);
    return Math.max(...atteso.map((v, i) => Math.abs(v - vb[i])));
  });
}

test('un candidato in un altro comune: riquadro, linea, punti e testo coerenti', async ({ page }) => {
  await page.goto(dettaglio);
  await lontano(page).check();
  const nome = await lontano(page).getAttribute('data-comune');
  await expect.poll(() => scartoDalRiquadro(page)).toBeLessThan(0.01);
  const s = await stato(page);
  expect(s.vb.every(Number.isFinite)).toBe(true);
  expect(s.nCur).toBe(1);
  expect(s.cur.nome).toBe(nome);
  expect(s.linee).toHaveLength(1);
  expect(s.linee[0]).toEqual([...s.rich, ...s.cur.c]);
  expect([s.puntiCandidato, s.puntiRichiesta]).toEqual([1, 1]);
  expect(s.testo).toBe(`Comune del candidato scelto: ${nome}`);
  // Entrambi i comuni restano dentro il riquadro.
  for (const [x, y] of [s.rich, s.cur.c]) {
    expect(x).toBeGreaterThan(s.vb[0]); expect(x).toBeLessThan(s.vb[0] + s.vb[2]);
    expect(y).toBeGreaterThan(s.vb[1]); expect(y).toBeLessThan(s.vb[1] + s.vb[3]);
  }
});

test('Centro PICUS da remoto: nessun comune evidenziato né linea, e nessun residuo del candidato precedente', async ({ page }) => {
  await page.goto(dettaglio);
  const centro = radio(page, '[data-remoto="true"]');
  await expect(centro).toHaveCount(1);
  await lontano(page).check();
  await expect.poll(async () => (await stato(page)).linee.length).toBe(1);
  await centro.check();
  await expect.poll(async () => (await stato(page)).testo).toBe('Il Centro PICUS lavora da remoto: la sua sede non conta.');
  const s = await stato(page);
  expect([s.nCur, s.linee.length, s.puntiCandidato, s.puntiRichiesta]).toEqual([0, 0, 0, 1]);
  await expect.poll(() => scartoDalRiquadro(page)).toBeLessThan(0.01);
  // E si può tornare a un candidato normale.
  await lontano(page).check();
  await expect.poll(async () => (await stato(page)).linee.length).toBe(1);
  expect((await stato(page)).nCur).toBe(1);
});

test('cambi rapidi con animazione e frecce: lo stato finale è quello dell\'ultima scelta', async ({ page }) => {
  await page.emulateMedia({ reducedMotion: 'no-preference' });
  await page.goto(dettaglio);
  const tutti = radio(page, '');
  const n = await tutti.count();
  expect(n).toBeGreaterThan(3);
  await tutti.first().focus();
  // Una raffica di frecce, senza attendere l'animazione da 450 ms.
  for (let i = 0; i < n + 3; i++) { await page.keyboard.press('ArrowDown'); }
  const scelto = radio(page, ':checked');
  await expect(scelto).toHaveCount(1);
  const remoto = (await scelto.getAttribute('data-remoto')) === 'true';
  const nome = await scelto.getAttribute('data-comune');
  await expect.poll(() => scartoDalRiquadro(page)).toBeLessThan(0.01);
  const s = await stato(page);
  expect(s.vb.every(Number.isFinite)).toBe(true);
  expect(s.nCur).toBe(remoto ? 0 : 1);
  if (!remoto) { expect(s.cur.nome).toBe(nome); }
  expect(s.linee.length).toBeLessThanOrEqual(1);
  expect(s.puntiRichiesta).toBe(1);
});

test('prefers-reduced-motion: il riquadro cambia subito; senza preferenza si anima', async ({ page }) => {
  await page.emulateMedia({ reducedMotion: 'reduce' });
  await page.goto(dettaglio);
  const subito = await page.evaluate(() => {
    const svg = document.querySelector('.mappa-candidati svg');
    const prima = svg.getAttribute('viewBox');
    document.querySelector('input[name="providerId"][data-remoto="false"]:not([data-comune="Napoli"])').click();
    return { prima, dopo: svg.getAttribute('viewBox') };
  });
  expect(subito.dopo).not.toBe(subito.prima);
  expect(await scartoDalRiquadro(page)).toBeLessThan(0.01);

  await page.emulateMedia({ reducedMotion: 'no-preference' });
  await page.goto(dettaglio);
  const animato = await page.evaluate(() => {
    const svg = document.querySelector('.mappa-candidati svg');
    const prima = svg.getAttribute('viewBox');
    document.querySelector('input[name="providerId"][data-remoto="false"]:not([data-comune="Napoli"])').click();
    return { prima, dopo: svg.getAttribute('viewBox') };
  });
  expect(animato.dopo).toBe(animato.prima); // al primo fotogramma non si è ancora mosso
  await expect.poll(() => scartoDalRiquadro(page)).toBeLessThan(0.01);
});

const FILTRI_OSTILI = [
  ['napoli', 'minuscolo'],
  ['  Napoli  ', 'spazi attorno'],
  ["Cava de' Tirreni", 'apostrofo'],
  ['a&b=c#d', 'e commerciale, uguale e cancelletto'],
  ['100%', 'percentuale'],
  ['Napòli', 'accento'],
  ['<img src=x onerror="window.__xss=1">', 'markup'],
  ['A'.repeat(300), 'lunghissimo'],
];
for (const [valore, descrizione] of FILTRI_OSTILI) {
  test(`filtro comune ostile (${descrizione}): pagina intatta, nessuna iniezione, valore conservato dal form`, async ({ page }) => {
    const risposta = await page.goto(`${dettaglio}?comune=${encodeURIComponent(valore)}`);
    expect(risposta.status()).toBeLessThan(500);
    await expect(page.locator('svg.mappa')).toBeVisible();
    expect(await page.evaluate(() => window.__xss)).toBeUndefined();
    await expect(page.locator('img[src="x"]')).toHaveCount(0);
    await expect(page.locator('p', { hasText: 'Dalla mappa' }).locator('strong')).toHaveText(valore.trim());
    // Il campo nascosto del filtro riporta lo stesso valore, anche dopo «Filtra».
    await expect(page.locator('form.filter input[name="comune"]')).toHaveValue(valore.trim());
    await page.locator('form.filter').getByRole('button', { name: 'Filtra' }).click();
    await expect(page.locator('svg.mappa')).toBeVisible();
    expect(new URL(page.url()).searchParams.get('comune')).toBe(valore.trim());
    // Con nome minuscolo il filtro è insensibile alle maiuscole; altrimenti nessun candidato, non un errore.
    const righe = await radio(page, '').count();
    if (valore === 'napoli' || valore === '  Napoli  ') { expect(righe).toBeGreaterThan(0); }
    else if (valore !== "Cava de' Tirreni") { expect(righe).toBe(0); await expect(page.getByText('Nessun erogatore corrisponde alla ricerca.')).toBeVisible(); }
  });
}

test('un clic su un comune della mappa filtra per quel nome, anche con apostrofo o spazi', async ({ page }) => {
  await page.goto(dettaglio);
  const nomi = await page.locator('svg.mappa a').evaluateAll((as) => as
    .map((a) => ({ nome: a.querySelector('title').textContent.split(':')[0], n: a.querySelector('title').textContent }))
    .filter((c) => !c.n.includes('nessun candidato') && /['\s]/.test(c.nome)).map((c) => c.nome));
  expect(nomi.length).toBeGreaterThan(0);
  const nome = nomi.find((c) => c.includes("'")) || nomi[0];
  await page.locator('svg.mappa a', { has: page.locator('title', { hasText: new RegExp(`^${nome.replace(/[.*+?^${}()|[\]\\]/g, '\\$&')}:`) }) }).dispatchEvent('click');
  await expect(page).toHaveURL(/comune=/);
  expect(new URL(page.url()).searchParams.get('comune')).toBe(nome);
  const comuni = await radio(page, '').evaluateAll((els) => els.map((e) => e.dataset.comune));
  expect(comuni.length).toBeGreaterThan(0);
  expect(new Set(comuni)).toEqual(new Set([nome]));
});

test('filtri che escludono il suggerito o tutti i candidati: mappa sul solo comune della richiesta, senza errori', async ({ page }) => {
  for (const q of ['?comune=Benevento', '?comune=Inesistente', '?q=zzzzzz&tipo=CENTRO_PICUS&comune=%20']) {
    await page.goto(dettaglio + q);
    const s = await stato(page);
    expect(s.nCur, q).toBe(0);
    expect(s.linee, q).toHaveLength(0);
    expect(s.puntiRichiesta, q).toBe(1);
    expect(s.testo, q).toBe('');
    expect(s.vb.every(Number.isFinite), q).toBe(true);
    await expect.poll(() => scartoDalRiquadro(page)).toBeLessThan(0.01);
  }
});

test('navigazione indietro: la mappa corrisponde al candidato selezionato dal browser', async ({ page }) => {
  test.fail(true, 'BUG: al ritorno con Indietro il browser ripristina il radio scelto ma non emette change: la mappa resta sul suggerito');
  await page.goto(dettaglio);
  await lontano(page).check();
  await page.locator('svg.mappa a:not(.richiesta)').first().dispatchEvent('click');
  await expect(page).toHaveURL(/comune=/);
  await page.goBack();
  await expect(page.locator('svg.mappa')).toBeVisible();
  const scelto = radio(page, ':checked');
  await expect(scelto).toHaveCount(1);
  const nome = await scelto.getAttribute('data-comune');
  // La mappa deve mostrare il comune del radio che risulta selezionato, qualunque esso sia dopo il ripristino.
  await expect.poll(async () => (await stato(page)).cur?.nome).toBe(nome);
  await expect.poll(async () => (await stato(page)).linee.length).toBe(nome === 'Napoli' ? 0 : 1);
});

test('dati manomessi: comune ignoto o con maiuscole diverse non rompe la mappa', async ({ page }) => {
  await page.goto(dettaglio);
  const r = lontano(page);
  await r.evaluate((el) => { el.dataset.comune = 'Comune Che Non Esiste'; el.checked = true; el.dispatchEvent(new Event('change', { bubbles: true })); });
  let s = await stato(page);
  expect([s.nCur, s.linee.length, s.puntiCandidato, s.testo]).toEqual([0, 0, 0, '']);
  expect(s.vb.every(Number.isFinite)).toBe(true);
  await r.evaluate((el) => { el.dataset.comune = 'BENEVENTO'; el.dispatchEvent(new Event('change', { bubbles: true })); });
  s = await stato(page);
  expect(s.nCur).toBe(1);
  expect(s.linee).toHaveLength(1);
});

test('viewBox di partenza non valido: la mappa si riprende alla scelta successiva', async ({ page }) => {
  test.fail(true, 'BUG: l\'animazione parte dal viewBox corrente e propaga NaN, la mappa resta vuota');
  await page.emulateMedia({ reducedMotion: 'no-preference' });
  await page.goto(dettaglio);
  // Prima si lascia finire l'inquadratura iniziale, che altrimenti sovrascriverebbe il valore manomesso.
  await expect.poll(() => scartoDalRiquadro(page)).toBeLessThan(0.01);
  await page.locator('.mappa-candidati svg').evaluate((svg) => svg.setAttribute('viewBox', '0 0 NaN 784'));
  await lontano(page).check();
  await expect.poll(() => scartoDalRiquadro(page)).toBeLessThan(0.01);
});

const SCHERMI = [
  ['', 'con un candidato selezionato'],
  ['?comune=Benevento', 'con il filtro dalla mappa'],
  [`?comune=${'A'.repeat(120)}`, 'con un comune lunghissimo nel filtro'],
  [`?q=${'B'.repeat(120)}`, 'con una ricerca lunghissima'],
];
for (const larghezza of [320, 375]) {
  for (const [q, descrizione] of SCHERMI) {
    test(`a ${larghezza}px niente scroll orizzontale ${descrizione}`, async ({ page }) => {
      if (q.includes('AAAA')) { test.fail(true, 'BUG: «Dalla mappa: erogatori che lavorano a <nome>» non va a capo con un nome lungo e allarga la pagina'); }
      await page.setViewportSize({ width: larghezza, height: 700 });
      await page.goto(dettaglio + q);
      if (!q) { await lontano(page).check(); }
      await expectNoHorizontalScroll(page);
      const mappa = await page.locator('svg.mappa').boundingBox();
      expect(mappa.x).toBeGreaterThanOrEqual(0);
      expect(mappa.x + mappa.width).toBeLessThanOrEqual(larghezza);
    });
  }
}

test('tastiera: i comuni della mappa sono link con nome e Invio applica il filtro', async ({ page }) => {
  await page.goto(dettaglio);
  const senzaNome = await page.locator('svg.mappa a').evaluateAll((as) => as.filter((a) => !a.querySelector('title')?.textContent.trim() || !a.getAttribute('href')).length);
  expect(senzaNome).toBe(0);
  const link = page.locator('svg.mappa a', { has: page.locator('title', { hasText: /: [1-9]\d* candidat/ }) }).first();
  await link.focus();
  await expect(link).toBeFocused();
  await page.keyboard.press('Enter');
  await expect(page).toHaveURL(/[?&]comune=/);
  await expect(page.getByText('Dalla mappa: erogatori che lavorano a')).toBeVisible();
});
