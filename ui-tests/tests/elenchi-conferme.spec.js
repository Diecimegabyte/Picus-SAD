// Test avversariali su confirm.js ed elenchi.js (#237). I casi con test.fail documentano bug reali del JavaScript.
const { test, expect } = require('@playwright/test');
const { ACCOUNTS, login, submitRequestAsOpt, expectNoHorizontalScroll } = require('./helpers');

/** Pagina sintetica servita dallo stesso origin: carica i veri script e il CSS dell'app, ma i dati li scrive il test. */
async function apriProva(page, html) {
  await page.route('**/__post/**', (route) => route.fulfill({ status: 200, contentType: 'text/html', body: '<p>inviato</p>' }));
  await page.route('**/__prova', (route) => route.fulfill({
    status: 200,
    contentType: 'text/html',
    body: '<!doctype html><html lang="it"><head><meta charset="utf-8"><meta name="viewport" content="width=device-width,initial-scale=1">'
      + '<link rel="stylesheet" href="/css/picus.css"><script defer src="/js/confirm.js"></script><script defer src="/js/elenchi.js"></script></head>'
      + '<body><main>' + html + '</main></body></html>',
  }));
  await page.goto('/__prova');
}

function contaPost(page) {
  const posts = [];
  page.on('request', (r) => {
    if (r.method() === 'POST') { posts.push({ path: new URL(r.url()).pathname, body: r.postData() || '' }); }
  });
  return posts;
}

/** Tabella sintetica: intestazioni e righe (ogni cella è HTML). */
function tabella(intestazioni, righe, { caption = '', attrs = '' } = {}) {
  return `<table ${attrs}>${caption ? `<caption>${caption}</caption>` : ''}<thead><tr>${intestazioni.map((h) => `<th scope="col">${h}</th>`).join('')}</tr></thead>`
    + `<tbody>${righe.map((r) => `<tr>${r.map((c) => `<td>${c}</td>`).join('')}</tr>`).join('')}</tbody></table>`;
}

const righeVisibili = (scope) => scope.locator('tbody tr:not([data-list-out="1"])');
const colonna = (page, n) => page.locator(`tbody tr td:nth-child(${n})`).allTextContents().then((t) => t.map((x) => x.replace(/\s+/g, ' ').trim()));

const FORM_SEMPLICE = '<form method="post" action="/__post/uno" data-confirm="Testo di prova"><button>Vai</button></form>';

test.describe('confirm.js: sequenze insolite', () => {
  test('doppio clic su Conferma e Invio ripetuto inviano una sola POST', async ({ page }) => {
    const posts = contaPost(page);
    await apriProva(page, FORM_SEMPLICE);
    await page.getByRole('button', { name: 'Vai' }).click();
    await page.getByRole('dialog').getByRole('button', { name: 'Conferma' }).dblclick();
    await page.waitForURL('**/__post/uno');
    expect(posts.filter((p) => p.path === '/__post/uno')).toHaveLength(1);

    // Solo tastiera: Invio sul pulsante, Tab fino a Conferma, Invio due volte di seguito.
    await apriProva(page, FORM_SEMPLICE);
    await page.getByRole('button', { name: 'Vai' }).focus();
    await page.keyboard.press('Enter');
    await expect(page.getByRole('button', { name: 'Annulla' })).toBeFocused();
    await page.keyboard.press('Tab');
    await expect(page.getByRole('button', { name: 'Conferma' })).toBeFocused();
    await page.keyboard.press('Enter');
    await page.keyboard.press('Enter');
    await page.waitForURL('**/__post/uno');
    expect(posts.filter((p) => p.path === '/__post/uno')).toHaveLength(2); // una per ciascuna delle due prove
  });

  test('pulsante premuto: name, value, formaction e formnovalidate sopravvivono alla conferma', async ({ page }) => {
    const posts = contaPost(page);
    const form = '<form method="post" action="/__post/base" data-confirm="Salvi?" data-confirm-ok="Salva">'
      + '<input name="titolo" required>'
      + '<button type="submit" name="azione" value="a">Pubblica</button>'
      + '<button type="submit" name="azione" value="b" formaction="/__post/altro">Altro</button>'
      + '<button type="submit" name="azione" value="bozza" formaction="/__post/bozza" formnovalidate>Bozza</button></form>';
    await apriProva(page, form);
    await page.locator('input[name="titolo"]').fill('x');
    await page.getByRole('button', { name: 'Altro' }).click();
    await page.getByRole('dialog').getByRole('button', { name: 'Salva' }).click();
    await page.waitForURL('**/__post/altro');
    expect(posts).toHaveLength(1);
    expect(posts[0].body).toContain('azione=b');
    expect(posts[0].body).toContain('titolo=x');

    // Campo obbligatorio vuoto: Pubblica non apre nemmeno la conferma, Bozza (formnovalidate) sì e poi invia.
    await apriProva(page, form);
    await page.getByRole('button', { name: 'Pubblica' }).click();
    await expect(page.getByRole('dialog')).toBeHidden();
    await page.getByRole('button', { name: 'Bozza' }).click();
    await page.getByRole('dialog').getByRole('button', { name: 'Salva' }).click();
    await page.waitForURL('**/__post/bozza');
    expect(posts[1].body).toContain('azione=bozza');
  });

  test('BUG: se il form diventa non valido dopo la conferma, il consenso resta attivo e il clic successivo salta la finestra', async ({ page }) => {
    test.fail(true, 'BUG: confirm.js:15 lascia data-confirmed=1 se requestSubmit() non emette submit (validazione fallita)');
    const posts = contaPost(page);
    await apriProva(page, '<form method="post" action="/__post/val" data-confirm="Sicuro?"><input id="c" name="c" value="ok" required><button>Vai</button></form>');
    await page.getByRole('button', { name: 'Vai' }).click();
    const dialog = page.getByRole('dialog');
    await expect(dialog).toBeVisible();
    await page.locator('#c').evaluate((el) => { el.value = ''; });   // lo stato cambia mentre la finestra è aperta
    await dialog.getByRole('button', { name: 'Conferma' }).click();
    await expect(dialog).toBeHidden();
    expect(posts).toHaveLength(0);                                    // la validazione ferma l'invio: giusto

    await page.locator('#c').fill('di nuovo valido');
    await page.getByRole('button', { name: 'Vai' }).click();
    // Atteso: la conferma si chiede di nuovo. Osservato: la POST parte senza chiedere nulla.
    await expect(dialog).toBeVisible({ timeout: 2000 });
    expect(posts).toHaveLength(0);
  });

  test('due form nella stessa pagina: testo, etichetta e destinazione sono quelli del form premuto', async ({ page }) => {
    const posts = contaPost(page);
    await apriProva(page,
      '<form method="post" action="/__post/a" data-confirm="Elimina A?" data-confirm-ok="Elimina"><button>Azione A</button></form>'
      + '<form method="post" action="/__post/b" data-confirm="&lt;b&gt;Rimuovi&lt;/b&gt; B &amp;amp; co"><button>Azione B</button></form>');
    const dialog = page.getByRole('dialog');
    await page.getByRole('button', { name: 'Azione A' }).click();
    await expect(dialog).toContainText('Elimina A?');
    await expect(dialog.getByRole('button', { name: 'Elimina' })).toBeVisible();
    await dialog.getByRole('button', { name: 'Annulla' }).click();
    await expect(page.getByRole('button', { name: 'Azione A' })).toBeFocused();

    await page.getByRole('button', { name: 'Azione B' }).click();
    // Il testo è testo: nessun HTML interpretato; l'etichetta torna a quella predefinita.
    await expect(dialog.locator('.confirm-text')).toHaveText('<b>Rimuovi</b> B &amp; co');
    await expect(dialog.locator('b')).toHaveCount(0);
    await expect(dialog.getByRole('button', { name: 'Conferma', exact: true })).toBeVisible();
    await dialog.getByRole('button', { name: 'Conferma', exact: true }).click();
    await page.waitForURL('**/__post/b');
    expect(posts.map((p) => p.path)).toEqual(['/__post/b']);
  });

  test('Esc con il pulsante rimosso dal DOM non genera errori', async ({ page }) => {
    const errori = [];
    page.on('pageerror', (e) => errori.push(e.message));
    await apriProva(page, FORM_SEMPLICE);
    await page.getByRole('button', { name: 'Vai' }).click();
    await expect(page.getByRole('dialog')).toBeVisible();
    await page.evaluate(() => document.querySelector('form button').remove());
    await page.keyboard.press('Escape');
    await expect(page.getByRole('dialog')).toBeHidden();
    expect(errori).toEqual([]);
  });

  test('BUG: Conferma dopo che il pulsante è sparito dal DOM non invia il form', async ({ page }) => {
    test.fail(true, 'BUG: confirm.js:17 requestSubmit(submitter) lancia NotFoundError se il pulsante non è più nel form');
    const posts = contaPost(page);
    await apriProva(page, FORM_SEMPLICE);
    await page.getByRole('button', { name: 'Vai' }).click();
    await expect(page.getByRole('dialog')).toBeVisible();
    await page.evaluate(() => document.querySelector('form button').remove());
    await page.getByRole('dialog').getByRole('button', { name: 'Conferma' }).click();
    await expect.poll(() => posts.length, { timeout: 2000 }).toBe(1);
  });
});

test.describe('confirm.js: pagine reali', () => {
  test('account admin: ogni form di revoca ha la sua finestra e Conferma invia al form giusto', async ({ page }) => {
    await login(page, ACCOUNTS.admin);
    await page.goto('/admin');
    // Intercetto la POST: non voglio revocare davvero gli account demo.
    await page.route('**/admin/accounts/*/revoke', (route) => route.fulfill({ status: 200, contentType: 'text/html', body: '<p>ok</p>' }));
    const posts = contaPost(page);
    const forms = page.locator('main form[data-confirm]');
    const n = await forms.count();
    expect(n).toBeGreaterThanOrEqual(2);
    const dialog = page.getByRole('dialog');
    for (let i = 0; i < n; i++) {
      const f = forms.nth(i);
      await f.getByRole('button').click();
      await expect(dialog).toContainText(await f.getAttribute('data-confirm'));
      await expect(dialog.getByRole('button', { name: await f.getAttribute('data-confirm-ok') })).toBeVisible();
      await dialog.getByRole('button', { name: 'Annulla' }).click();
      await expect(f.getByRole('button')).toBeFocused();
    }
    expect(posts).toHaveLength(0);

    // L'ultimo form di revoca, non l'ultimo in assoluto: altri test lasciano account revocati con «Anonimizza», che qui
    // non è intercettato e anonimizzerebbe davvero.
    const ultimo = page.locator('main form[data-confirm][action$="/revoke"]').last();
    const action = await ultimo.getAttribute('action');
    await ultimo.getByRole('button').click();
    await dialog.getByRole('button', { name: 'Revoca account' }).click();
    await page.waitForURL((u) => u.pathname === action);
    expect(posts.map((p) => p.path)).toEqual([action]);
  });

  test('richiesta in lavorazione: proposta e rifiuto hanno ciascuno il suo testo e Annulla non perde la motivazione', async ({ page, browser }) => {
    await submitRequestAsOpt(browser);
    await login(page, ACCOUNTS.banco);
    await page.goto('/banco/requests');
    await page.locator('form[data-confirm]').filter({ hasText: 'Prendi in carico' }).first().getByRole('button').click();
    await page.getByRole('dialog').getByRole('button', { name: 'Prendi in carico' }).click();
    await page.waitForURL((u) => !u.pathname.endsWith('/banco/requests'));

    const posts = contaPost(page);
    const dialog = page.getByRole('dialog');
    const main = page.locator('main');
    const motivo = 'Motivo è <non valido> & "test"';
    await main.locator('#reason').fill(motivo);

    const propose = main.locator('form[action$="/propose"]');
    if (await propose.count()) {
      await propose.getByRole('button', { name: 'Registra proposta' }).click();
      await expect(dialog).toContainText('proposta all\'erogatore selezionato');
      await dialog.getByRole('button', { name: 'Annulla' }).click();
      await expect(dialog).toBeHidden();
    }

    await main.getByRole('button', { name: 'Rifiuta definitivamente' }).click();
    await expect(dialog).toContainText('rifiutata definitivamente');
    await expect(dialog.getByRole('button', { name: 'Rifiuta definitivamente' })).toBeVisible();
    await page.keyboard.press('Escape');
    await expect(dialog).toBeHidden();
    await expect(main.locator('#reason')).toHaveValue(motivo);
    expect(posts.filter((p) => p.path.endsWith('/reject'))).toHaveLength(0);

    await main.getByRole('button', { name: 'Rifiuta definitivamente' }).click();
    await dialog.getByRole('button', { name: 'Rifiuta definitivamente' }).click();
    await page.waitForURL((u) => !u.pathname.endsWith('/reject'));
    const rifiuti = posts.filter((p) => p.path.endsWith('/reject'));
    expect(rifiuti).toHaveLength(1);
    expect(decodeURIComponent(rifiuti[0].body.replace(/\+/g, ' '))).toContain(motivo);
  });

  test('BUG: Invio nel campo di ricerca dei destinatari fa partire (o tenta) l\'invio della comunicazione', async ({ page }) => {
    test.fail(true, 'BUG: la ricerca di elenchi.js sta dentro il form data-confirm delle comunicazioni: Invio è un invio implicito');
    await login(page, ACCOUNTS.banco);
    await page.goto('/banco/communications');
    await page.locator('input[data-audience][value="TUTTE_LE_OPT"]').check();
    const ricerca = page.locator('fieldset[data-choice="TUTTE_LE_OPT"] .list-search input');
    await expect(ricerca).toBeVisible();
    await page.locator('#title').fill('Oggetto');
    await page.locator('#content').evaluate((el) => { el.value = 'Testo'; });
    await ricerca.fill('a');
    await ricerca.press('Enter');
    // Atteso: Invio in un campo di ricerca non invia il modulo. Osservato: si apre «La comunicazione sarà inviata subito…».
    await expect(page.getByRole('dialog')).toBeHidden({ timeout: 2000 });
    await expect(ricerca).toBeFocused();
  });
});

test.describe('elenchi.js: ricerca e ordinamento', () => {
  const nomi = [["O'Brien (Mario)", '100% sicuro'], ['Città + Più', 'a\\b [x]'], ['ÈRCOLE', '  spazi   multipli  '], ['Zeta', 'fine']];

  test('ricerca: maiuscole, accenti, spazi, simboli e regex non interpretate, conteggio e stato vuoto', async ({ page }) => {
    await apriProva(page, tabella(['Nome', 'Nota'], nomi, { caption: 'Prova' }));
    const cerca = page.getByRole('searchbox', { name: 'Cerca Prova' });
    const conta = page.locator('.list-count');
    await expect(conta).toHaveText('4 elementi');
    await expect(page.locator('.list-empty')).toBeHidden();
    await expect(page.locator('.list-reset')).toBeHidden();

    for (const q of ["O'BRIEN", '(mario)', '100%', 'CITTÀ', '+ pi', '[x]', 'a\\b', '  ÈRCOLE  ', 'zeta']) {
      await cerca.fill(q);
      await expect(conta, `query ${q}`).toHaveText('1 di 4');
      await expect(righeVisibili(page)).toHaveCount(1);
    }
    for (const q of ['.', '*', '((', 'zzz']) {   // niente regex: nessuna di queste corrisponde
      await cerca.fill(q);
      await expect(conta, `query ${q}`).toHaveText('0 di 4');
      await expect(page.locator('.list-empty')).toBeVisible();
      await expect(page.locator('.list-reset')).toBeVisible();
    }
    await cerca.fill('   ');   // solo spazi = nessun filtro
    await expect(conta).toHaveText('4 elementi');
    await cerca.fill('zzz');
    await cerca.press('Escape');   // Esc svuota il campo di tipo search
    await expect(cerca).toHaveValue('');
    await expect(conta).toHaveText('4 elementi');
    await expect(page.locator('.list-empty')).toBeHidden();
  });

  test('BUG: la ricerca non normalizza gli a capo e gli spazi nel testo delle celle', async ({ page }) => {
    test.fail(true, 'BUG: elenchi.js:96 cerca in row.textContent grezzo (cellText, che normalizza, serve solo all\'ordinamento)');
    await apriProva(page, tabella(['Nome', 'Nota'], [['Mario\n      Rossi', 'x'], ['Anna Verdi', 'y'], ['Luca Neri', 'z']]));
    await page.getByRole('searchbox').fill('mario rossi');
    await expect(page.locator('.list-count')).toHaveText('1 di 3', { timeout: 2000 });
  });

  test('BUG: la ricerca trova anche le etichette dei pulsanti d\'azione', async ({ page }) => {
    test.fail(true, 'BUG: elenchi.js:96 row.textContent include «Prendi in carico», «Revoca», «Modifica» delle azioni: cercare «revoca» mostra ogni riga');
    const azione = '<form method="post" action="/__post/x"><button>Prendi in carico</button></form>';
    await apriProva(page, tabella(['Nome', 'Azione'], [['Alfa', azione], ['Beta', azione], ['Gamma', azione]]));
    await page.getByRole('searchbox').fill('prendi');
    await expect(page.locator('.list-count')).toHaveText('0 di 3', { timeout: 2000 });
  });

  test('ordinamento: numeri, date italiane, testo, parità stabili, aria-sort e aria-pressed', async ({ page }) => {
    await apriProva(page, tabella(['Num', 'Data', 'Nome'], [
      ['9', '10/01/2026 09:05', 'b'], ['10', '9/1/2026 18:30', 'a'], ['100', '15/01/2026', 'c'],
      ['1.000', '01/02/2026 00:00', 'B'], ['2', '31/12/2025', 'd'],
    ]));
    const btn = (c) => page.locator(`th .sort-btn[data-col="${c}"]`);
    const th = (c) => page.locator('thead th').nth(c);

    await btn(0).click();
    expect(await colonna(page, 1)).toEqual(['2', '9', '10', '100', '1.000']);
    await expect(th(0)).toHaveAttribute('aria-sort', 'ascending');
    await expect(btn(0)).toHaveAttribute('aria-pressed', 'true');
    await expect(page.locator('.sort-group .sort-btn[data-col="0"]')).toHaveAttribute('aria-pressed', 'true');
    await btn(0).click();
    expect(await colonna(page, 1)).toEqual(['1.000', '100', '10', '9', '2']);
    await expect(th(0)).toHaveAttribute('aria-sort', 'descending');

    await btn(1).click();   // cambiare colonna riparte da crescente e spegne la precedente
    expect(await colonna(page, 2)).toEqual(['31/12/2025', '9/1/2026 18:30', '10/01/2026 09:05', '15/01/2026', '01/02/2026 00:00']);
    await expect(th(0)).toHaveAttribute('aria-sort', 'none');
    await expect(btn(0)).toHaveAttribute('aria-pressed', 'false');

    await btn(2).click();   // «b» e «B» sono pari: restano nell'ordine originale
    expect(await colonna(page, 3)).toEqual(['a', 'b', 'B', 'c', 'd']);
    await btn(2).click();
    expect(await colonna(page, 3)).toEqual(['d', 'c', 'b', 'B', 'a']);
  });

  test('BUG: l\'ordinamento del testo non rispetta gli accenti italiani', async ({ page }) => {
    test.fail(true, 'BUG: elenchi.js:105 confronta con < e > sulle stringhe: «Èrcole» e «Àncora» finiscono dopo «Zeta» (serve localeCompare(\'it\'))');
    await apriProva(page, tabella(['Nome', 'Nota'], [['Zeta', '1'], ['Èrcole', '2'], ['Alfa', '3'], ['Àncora', '4']]));
    await page.locator('th .sort-btn[data-col="0"]').click();
    expect(await colonna(page, 1)).toEqual(['Alfa', 'Àncora', 'Èrcole', 'Zeta']);
  });

  test('Azzera filtri riporta ricerca, ordine e stato aria all\'inizio', async ({ page }) => {
    await apriProva(page, tabella(['Nome', 'Nota'], [['Zeta', '1'], ['Alfa', '2'], ['Beta', '3']]));
    await page.getByRole('searchbox').fill('a');
    await page.locator('th .sort-btn[data-col="0"]').click();
    expect(await colonna(page, 1)).toEqual(['Alfa', 'Beta', 'Zeta']);
    await page.locator('.list-reset').click();
    await expect(page.getByRole('searchbox')).toHaveValue('');
    expect(await colonna(page, 1)).toEqual(['Zeta', 'Alfa', 'Beta']);
    await expect(page.locator('.list-count')).toHaveText('3 elementi');
    await expect(page.locator('thead th').first()).toHaveAttribute('aria-sort', 'none');
    await expect(page.locator('.sort-btn[aria-pressed="true"]')).toHaveCount(0);
    await expect(page.locator('.list-reset')).toBeHidden();
  });

  test('BUG: dopo Azzera filtri da tastiera il focus finisce sul body', async ({ page }) => {
    test.fail(true, 'BUG: elenchi.js:121 nasconde .list-reset mentre ha il focus: chi usa la tastiera perde la posizione');
    await apriProva(page, tabella(['Nome', 'Nota'], [['Zeta', '1'], ['Alfa', '2'], ['Beta', '3']]));
    await page.getByRole('searchbox').fill('a');
    await page.locator('.list-reset').focus();
    await page.keyboard.press('Enter');
    await expect(page.locator('.list-reset')).toBeHidden();
    await expect(page.locator('.list-tools *:focus')).toHaveCount(1);
  });

  test('più tabelle: strumenti indipendenti, soglia di 3 righe, liste di caselle senza ordinamento, righe segnaposto ignorate', async ({ page }) => {
    const segnaposto = '<tr><td colspan="2">Nessun altro</td></tr>';
    const t1 = tabella(['Nome', 'Nota'], [['Zeta', '1'], ['Alfa', '2'], ['Beta', '3']], { caption: 'Alfabeto' }).replace('</tbody>', segnaposto + '</tbody>');
    const t2 = tabella(['Nome', 'Nota'], [['Uno', '1'], ['Due', '2'], ['Tre', '3'], ['Quattro', '4']], { caption: 'Numeri' });
    const t3 = tabella(['Nome', 'Nota'], [['Solo', '1'], ['Due', '2']], { caption: 'Corta' });
    const casella = (n) => `<input type="checkbox" name="s" value="${n}" id="s${n}"><label for="s${n}">${n}</label>`;
    const t4 = tabella(['Scegli', 'Nome'], [[casella(1), 'Rosso'], [casella(2), 'Verde'], [casella(3), 'Blu']], { caption: 'Colori', attrs: 'data-list-search' });
    const t5 = tabella(['Campo', 'Nome'], [['<input name="q1">', 'a'], ['<input name="q2">', 'b'], ['<input name="q3">', 'c']], { caption: 'Griglia' });
    await apriProva(page, t1 + t2 + t3 + t4 + t5);

    await expect(page.locator('.list-tools')).toHaveCount(3);   // Alfabeto, Numeri, Colori: né Corta (2 righe) né Griglia (campi)
    await expect(page.getByRole('searchbox', { name: 'Cerca Alfabeto' })).toBeVisible();
    await expect(page.getByRole('searchbox', { name: 'Cerca Numeri' })).toBeVisible();
    await expect(page.getByRole('searchbox', { name: 'Cerca Colori' })).toBeVisible();
    await expect(page.locator('.list-count').first()).toHaveText('3 elementi');   // il segnaposto non conta

    await page.getByRole('searchbox', { name: 'Cerca Alfabeto' }).fill('beta');
    await expect(page.locator('.list-count').first()).toHaveText('1 di 3');
    await expect(page.locator('.list-count').nth(1)).toHaveText('4 elementi');    // l'altra tabella non si muove
    await expect(righeVisibili(page.locator('table').nth(1))).toHaveCount(4);

    // La lista di caselle: solo ricerca, nessuna scheda, la spunta sopravvive al filtro.
    const colori = page.locator('table[data-list-search]');
    await expect(colori.locator('.sort-btn')).toHaveCount(0);
    await expect(colori).not.toHaveClass(/stack/);
    await page.locator('#s2').check();
    await page.getByRole('searchbox', { name: 'Cerca Colori' }).fill('rosso');
    await expect(page.locator('#s2')).toBeHidden();
    await page.getByRole('searchbox', { name: 'Cerca Colori' }).fill('');
    await expect(page.locator('#s2')).toBeChecked();
  });
});

test.describe('elenchi.js: pagina reale', () => {
  test('account admin: da tastiera, a 320 e 375 px senza scroll orizzontale, coerente dopo ricarica e indietro', async ({ page }) => {
    await login(page, ACCOUNTS.admin);
    for (const width of [375, 320]) {
      await page.setViewportSize({ width, height: 800 });
      await page.goto('/admin');
      await expectNoHorizontalScroll(page);
      await expect(page.locator('.list-tools .sort-group')).toBeVisible();     // su telefono l'ordinamento è nel gruppo «Ordina»
      await expect(page.locator('main tbody td').first()).toHaveAttribute('data-label', /.+/);
    }

    // Solo tastiera: Tab fino al campo di ricerca, scrivo, poi Tab sul primo pulsante di ordinamento.
    const ricerca = page.getByRole('searchbox', { name: /Cerca/ });
    for (let i = 0; i < 40 && !(await ricerca.evaluate((el) => el === document.activeElement)); i++) { await page.keyboard.press('Tab'); }
    await expect(ricerca).toBeFocused();
    await page.keyboard.type('operatore');
    const totale = await page.locator('main tbody tr[data-list-index]').count();
    await expect(page.locator('.list-count')).toHaveText(new RegExp(`^(\\d+ di ${totale}|${totale} elementi)$`));
    await page.keyboard.press('Tab');
    const primo = page.locator('.sort-group .sort-btn').first();
    await expect(primo).toBeFocused();
    await page.keyboard.press('Enter');
    await expect(primo).toHaveAttribute('aria-pressed', 'true');
    await page.keyboard.press('Space');
    await expect(page.locator('main thead th').first()).toHaveAttribute('aria-sort', 'descending');
    await expectNoHorizontalScroll(page);

    // Ricarica e indietro: il campo e le righe restano coerenti fra loro.
    const coerente = async () => {
      const q = (await ricerca.inputValue()).trim().toLocaleLowerCase('it');
      const attese = await page.locator('main tbody tr[data-list-index]').evaluateAll((rows, query) => rows.filter((r) => !query || r.textContent.toLocaleLowerCase('it').includes(query)).length, q);
      await expect(righeVisibili(page.locator('main'))).toHaveCount(attese);
    };
    await page.reload();
    await coerente();
    await page.getByRole('link', { name: /Nuovo account OPT/ }).click();
    await page.goBack();
    await expect(ricerca).toBeVisible();
    await coerente();
    await expectNoHorizontalScroll(page);
  });
});
