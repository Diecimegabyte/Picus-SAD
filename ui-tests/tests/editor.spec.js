// editor.js e communication-form.js: editor del testo formattato delle comunicazioni (ADR-012), attaccato dal Banco.
const { test, expect } = require('@playwright/test');
const { ACCOUNTS, login, expectNoHorizontalScroll } = require('./helpers');

// Tracce spente: più agenti condividono test-results e i file della traccia si pestano a vicenda.
test.use({ trace: 'off' });

const uniq = (p) => `${p} ${Date.now()}-${Math.floor(Math.random() * 1e6)}`;

/** Apre il form del Banco con destinatari «Tutte le OPT» e l'oggetto dato. */
async function compose(page, title) {
  await page.goto('/banco/communications');
  await page.getByLabel('Tutte le OPT').check();
  await page.locator('#title').fill(title);
  await expect(page.locator('.rte-area')).toBeVisible();
}

const area = (page) => page.locator('.rte-area');

/** Inserisce testo nell'editor come farebbe la tastiera/incolla (un solo evento input). */
async function typeText(page, text) {
  await area(page).focus();
  await page.keyboard.insertText(text);
}

/** Preme «Invia» e conferma nella finestra di dialogo. */
async function send(page) {
  await page.getByRole('button', { name: 'Invia la comunicazione' }).click();
  await page.getByRole('dialog').getByRole('button', { name: 'Invia', exact: true }).click();
}

async function sendOk(page, title) {
  await send(page);
  await expect(page.locator('.flash, [role=status], .success').filter({ hasText: 'inviata' }).first()).toBeVisible();
  await expect(page).toHaveURL(/\/banco\/communications$/);
  expect(title).toBeTruthy();
}

/** Legge la comunicazione come OPT: restituisce html e testo del dettaglio più gli eventuali dialog JS aperti. */
async function readAsOpt(browser, title) {
  const context = await browser.newContext();
  const page = await context.newPage();
  const dialogs = [];
  page.on('dialog', (d) => { dialogs.push(d.message()); d.dismiss(); });
  await page.addInitScript(() => { window.__xss = 0; });
  await login(page, ACCOUNTS.opt);
  await page.goto('/communications');
  const card = page.locator('article').filter({ has: page.getByRole('heading', { name: title, exact: true }) });
  await card.getByRole('button').click();
  const box = page.locator('.rich-text').first();
  await expect(page.getByRole('heading', { level: 1, name: title })).toBeVisible();
  const html = await box.innerHTML();
  const text = await box.innerText();
  const xss = await page.evaluate(() => window.__xss);
  return { context, page, html, text, dialogs, xss };
}

/** Invia direttamente al server (senza il JavaScript dell'editor) un contenuto arbitrario. */
async function postRaw(page, title, content, contentFormat = 'HTML') {
  return page.evaluate(async ({ title, content, contentFormat }) => {
    const form = document.querySelector('form.communication-form');
    const fd = new FormData();
    fd.append('_csrf', form.querySelector('input[name="_csrf"]').value);
    fd.append('communicationId', crypto.randomUUID());
    fd.append('audience', 'TUTTE_LE_OPT');
    fd.append('title', title);
    fd.append('category', form.querySelector('#category').value);
    fd.append('contentFormat', contentFormat);
    fd.append('content', content);
    const r = await fetch('/banco/communications', { method: 'POST', body: fd });
    return { status: r.status, body: await r.text() };
  }, { title, content, contentFormat });
}

test.describe('Editor delle comunicazioni (Banco)', () => {
  test.beforeEach(async ({ page }) => {
    await login(page, ACCOUNTS.banco);
  });

  test('HTML ostile: né via server né via trascinamento arriva qualcosa di eseguibile all\'OPT', async ({ page, browser }) => {
    const hostile = '<p>inizio</p><script>window.__xss=1</script><img src=x onerror="window.__xss=1">'
      + '<a href="javascript:window.__xss=1">js</a><a href="data:text/html,<script>1</script>">dati</a>'
      + '<a href="https://esempio.it/ok" onclick="window.__xss=1" style="x:y">ok</a>'
      + '<span style="color:red" onmouseover="window.__xss=1" class="c-rosso x">col</span>'
      + '<table><tr><td>cella</td></tr></table><iframe src="//e.it"></iframe><form action="/x"><input name=a></form>'
      + '<svg onload="window.__xss=1"><circle/></svg><p onclick="window.__xss=1" style="position:fixed">fine</p>';

    // 1) Diretto al server, saltando l'editor.
    await page.goto('/banco/communications');
    const t1 = uniq('Ostile server');
    const res = await postRaw(page, t1, hostile);
    expect(res.status).toBe(200);
    // 2) Via editor: HTML nell'area come dopo un trascinamento (la paste è bloccata, il drop no).
    const t2 = uniq('Ostile drop');
    await compose(page, t2);
    await area(page).evaluate((el, h) => { el.innerHTML = h; el.dispatchEvent(new Event('input', { bubbles: true })); }, hostile);
    await sendOk(page, t2);

    for (const t of [t1, t2]) {
      const r = await readAsOpt(browser, t);
      expect(r.xss).toBe(0);
      expect(r.dialogs).toEqual([]);
      expect(r.html).not.toMatch(/<script|<img|<iframe|<form|<table|<svg|<input|onerror|onclick|onload|onmouseover|style=|javascript:|data:/i);
      expect(r.text).toContain('inizio');
      expect(r.text).toContain('fine');
      await expect(r.page.locator('.rich-text a[href^="https://esempio.it/ok"]')).toHaveCount(1);
      await expect(r.page.locator('.rich-text a')).toHaveCount(1);
      await r.context.close();
    }
  });

  test('Incolla: arriva solo il testo semplice, senza grassetti né tag, e si invia subito dopo l\'incolla', async ({ page, browser }) => {
    const title = uniq('Incolla');
    await compose(page, title);
    await area(page).focus();
    await area(page).evaluate((el) => {
      const dt = new DataTransfer();
      dt.setData('text/html', '<b>GRASSO</b><img src=x onerror="window.__xss=1"><script>window.__xss=1</script>');
      dt.setData('text/plain', 'solo testo <b>letterale</b> & "virgolette"');
      el.dispatchEvent(new ClipboardEvent('paste', { clipboardData: dt, bubbles: true, cancelable: true }));
    });
    await expect(area(page)).toContainText('solo testo <b>letterale</b> & "virgolette"');
    await expect(area(page).locator('b, strong, img, script')).toHaveCount(0);
    // Subito dopo l'incolla, senza altri eventi: il campo nascosto deve essere sincronizzato all'invio.
    await sendOk(page, title);
    const r = await readAsOpt(browser, title);
    expect(r.text).toContain('solo testo <b>letterale</b> & "virgolette"');
    expect(r.html).not.toMatch(/<b>|GRASSO|<img/);
    expect(r.xss).toBe(0);
    await r.context.close();
  });

  test('Grassetto, corsivo, elenco, titolo, colore, annulla e ripeti da barra e da scorciatoie', async ({ page, browser }) => {
    const title = uniq('Formattazione');
    await compose(page, title);
    await area(page).focus();
    await page.keyboard.press('Control+b');
    await page.keyboard.type('grasso');
    await expect(page.getByRole('button', { name: 'Grassetto' })).toHaveAttribute('aria-pressed', 'true');
    await page.keyboard.press('Control+b');
    await page.keyboard.press('Control+i');
    await page.keyboard.type(' corsivo');
    await page.keyboard.press('Control+i');
    await page.keyboard.press('Enter');
    await page.getByRole('button', { name: 'Elenco puntato' }).click();
    await page.keyboard.type('uno');
    await page.keyboard.press('Enter');
    await page.keyboard.type('due');
    await page.keyboard.press('Enter');
    await page.keyboard.press('Enter'); // esce dall'elenco
    await page.keyboard.type('titolo');
    await page.getByLabel('Stile del paragrafo').selectOption('h3');
    await expect(area(page).locator('h3')).toContainText('titolo');

    // Annulla / ripeti: un annulla toglie l'ultima azione, un ripeti la rimette.
    const before = await area(page).innerHTML();
    await area(page).focus();
    await page.getByRole('button', { name: 'Annulla' }).click();
    await expect.poll(() => area(page).innerHTML()).not.toBe(before);
    await page.getByRole('button', { name: 'Ripeti' }).click();
    await expect.poll(() => area(page).innerHTML()).toBe(before);
    await page.keyboard.press('Control+z');
    await page.keyboard.press('Control+y');
    await expect.poll(() => area(page).innerHTML()).toBe(before);

    // Il contatore e i caratteri speciali non rompono nulla.
    await expect(page.locator('[data-chars]')).toContainText('caratteri');
    await sendOk(page, title);
    const r = await readAsOpt(browser, title);
    expect(r.html).toMatch(/<(b|strong)>grasso<\/(b|strong)>/);
    expect(r.html).toMatch(/<(i|em)>(\s|&nbsp;)*corsivo<\/(i|em)>/);
    expect(r.html).toMatch(/<ul>[\s\S]*<li>uno<\/li>[\s\S]*<li>due<\/li>[\s\S]*<\/ul>/);
    expect(r.html).toMatch(/<h3>titolo<\/h3>/);
    expect(r.html).not.toMatch(/style=|rgb\(/);
    await r.context.close();
  });

  test("Colore del testo ed evidenziato scelti dalla barra arrivano all'OPT come classi della tavolozza", async ({ page, browser }) => {
    test.fail(true, "BUG: cleanHtml legge child.style.color in un documento createHTMLDocument, dove lo style inline non viene interpretato: colori ed evidenziato di execCommand si perdono sempre all'invio (editor.js:48-50)");
    const title = uniq('Colori');
    await compose(page, title);
    await area(page).focus();
    await page.getByRole('button', { name: 'Colore Rosso' }).click();
    await page.keyboard.type('rosso');
    await page.keyboard.press('Enter');
    await page.getByRole('button', { name: 'Evidenzia' }).click();
    await page.keyboard.type('giallo');
    await sendOk(page, title);
    const r = await readAsOpt(browser, title);
    expect(r.html).toMatch(/class="c-rosso"[^>]*>rosso/);
    expect(r.html).toMatch(/class="evidenziato"[^>]*>giallo/);
    await r.context.close();
  });

  test('Selezione vuota e comandi a vuoto non sporcano il testo; solo spazi non si invia e non perde nulla', async ({ page }) => {
    const title = uniq('Vuota');
    await compose(page, title);
    // Pulsanti con la selezione vuota e area vuota: nessun errore JS.
    const errors = [];
    page.on('pageerror', (e) => errors.push(e.message));
    for (const n of ['Grassetto', 'Corsivo', 'Sottolineato', 'Barrato', 'Elenco numerato', 'Evidenzia', 'Togli la formattazione', 'Annulla', 'Ripeti']) {
      await page.getByRole('button', { name: n, exact: true }).click();
    }
    expect(errors).toEqual([]);
    await typeText(page, '      ');
    await expect(page.locator('[data-chars]')).toHaveText('0 caratteri');
    await page.locator('#title').fill(title);
    await send(page);
    await expect(page.locator('.error').filter({ hasText: 'Scrivi il testo' }).first()).toBeVisible();
    // L'oggetto e i destinatari scelti non si perdono.
    await expect(page.locator('#title')).toHaveValue(title);
    await expect(page.getByLabel('Tutte le OPT')).toBeChecked();
    // Poi si può correggere e inviare.
    await typeText(page, 'ora sì');
    await sendOk(page, title);
  });

  test('Limiti: contano sul testo visibile (non sull\'HTML) e l\'errore del server non perde il testo scritto', async ({ page, browser }) => {
    const ok = uniq('Limite ok');
    await compose(page, ok);
    // 9.000 caratteri in grassetto, tutti in tag diversi: l'HTML supera di molto il testo ma resta sotto i limiti.
    await area(page).evaluate((el) => {
      el.innerHTML = '<p>' + Array.from({ length: 4500 }, () => '<b>a</b>b').join('') + '</p>';
      el.dispatchEvent(new Event('input', { bubbles: true }));
    });
    await expect(page.locator('[data-chars]')).toHaveText('9000 caratteri');
    await sendOk(page, ok);

    const bad = uniq('Limite troppo');
    await compose(page, bad);
    await page.getByLabel('Tutte le OPT').check();
    await typeText(page, 'x'.repeat(10001));
    await send(page);
    await expect(page.locator('.error').filter({ hasText: 'troppo lungo' }).first()).toBeVisible();
    // Il testo scritto è ancora lì (non solo l'oggetto).
    await expect(area(page)).toContainText('x'.repeat(10001));
    await expect(page.locator('#title')).toHaveValue(bad);
    // Ridotto a 10.000 si invia.
    await area(page).evaluate((el) => { el.textContent = 'x'.repeat(10000); el.dispatchEvent(new Event('input', { bubbles: true })); });
    await sendOk(page, bad);
    const r = await readAsOpt(browser, bad);
    expect(r.text.trim().length).toBe(10000);
    await r.context.close();
  });

  test('Il contatore dell\'editor non deve sottostimare il testo che il server conta (elenchi)', async ({ page }) => {
    test.fail(true, 'BUG: il contatore usa innerText (2 caratteri per voce d\'elenco) ma il server conta "• " + testo + a capo (4+): un elenco "9000 caratteri" viene rifiutato come troppo lungo');
    const title = uniq('Contatore');
    await compose(page, title);
    await area(page).evaluate((el) => {
      el.innerHTML = '<ul>' + '<li>ab</li>'.repeat(2800) + '</ul>';
      el.dispatchEvent(new Event('input', { bubbles: true }));
    });
    const shown = Number((await page.locator('[data-chars]').innerText()).split(' ')[0]);
    expect(shown).toBeLessThanOrEqual(10000);
    await send(page);
    // Atteso coerente: se il contatore dice ≤ 10000, il server non deve rifiutare per lunghezza.
    await expect(page.locator('.error').filter({ hasText: 'troppo lungo' })).toHaveCount(0);
  });

  test('Codice fiscale: avviso nell\'editor, rifiuto del server anche se spezzato dalla formattazione, testo conservato', async ({ page }) => {
    const title = uniq('CF');
    await compose(page, title);
    await area(page).focus();
    await page.keyboard.type('Dato RSSMRA85T10');
    await page.keyboard.press('Control+b');
    await page.keyboard.type('A562S');
    await page.keyboard.press('Control+b');
    const alert = page.getByRole('alert').filter({ hasText: 'codice fiscale' });
    await expect(alert).toBeVisible();
    await expect(area(page)).toHaveAttribute('aria-invalid', 'true');
    await send(page);
    await expect(page.locator('.error').filter({ hasText: 'codice fiscale' }).first()).toBeVisible();
    await expect(area(page)).toContainText('Dato RSSMRA85T10A562S');
    await expect(page.locator('#title')).toHaveValue(title);
    // Tolto il dato l'avviso sparisce.
    await area(page).evaluate((el) => { el.textContent = 'pulito'; el.dispatchEvent(new Event('input', { bubbles: true })); });
    await expect(page.getByRole('alert').filter({ hasText: 'codice fiscale' })).toBeHidden();
  });

  test('Doppio invio: due POST con lo stesso id creano una sola comunicazione', async ({ page }) => {
    const title = uniq('Doppio');
    await compose(page, title);
    await typeText(page, 'testo del doppio invio');
    let posts = 0;
    await page.route('**/banco/communications', async (route) => {
      if (route.request().method() === 'POST') {
        posts += 1;
        await new Promise((r) => setTimeout(r, 400)); // la prima risposta arriva tardi: il secondo invio parte prima
      }
      await route.continue();
    });
    await page.getByRole('button', { name: 'Invia la comunicazione' }).click();
    await page.getByRole('dialog').getByRole('button', { name: 'Invia', exact: true }).click();
    // Secondo invio mentre il primo è in volo.
    await page.evaluate(() => {
      const f = document.querySelector('form.communication-form');
      f.dataset.confirmed = '1';
      f.requestSubmit();
    });
    await page.waitForURL(/\/banco\/communications(\/sent)?$/);
    await page.goto('/banco/communications/sent');
    await expect(page.getByText(title, { exact: true }).first()).toBeVisible();
    await expect(page.getByText(title, { exact: true })).toHaveCount(1);
    expect(posts).toBeGreaterThanOrEqual(1);
  });

  test('Caratteri speciali, emoji e link: tutto resta testo letterale e i link non iniettano attributi', async ({ page, browser }) => {
    const title = uniq('Speciali');
    await compose(page, title);
    await typeText(page, '<script>window.__xss=1</script> &amp; &lt;b&gt; "q" \'s\' 😀👩‍💻 ñ è €');
    // Link: javascript: rifiutato con avviso, https accettato, https con virgolette non evade dall'attributo.
    const dialogs = [];
    page.on('dialog', async (d) => {
      dialogs.push(`${d.type()}:${d.message()}`);
      if (d.type() === 'prompt') { await d.accept(dialogs.filter((x) => x.startsWith('prompt')).length === 1 ? 'javascript:window.__xss=1' : 'https://e.it/"onmouseover="window.__xss=1'); } else { await d.accept(); }
    });
    await area(page).press('Control+a');
    await page.getByRole('button', { name: 'Inserisci un collegamento' }).click();
    await expect.poll(() => dialogs.some((d) => d.startsWith('alert:Sono ammessi solo'))).toBe(true);
    await expect(area(page).locator('a')).toHaveCount(0);
    await area(page).press('Control+a');
    await page.getByRole('button', { name: 'Inserisci un collegamento' }).click();
    await sendOk(page, title);
    const r = await readAsOpt(browser, title);
    expect(r.text).toContain('<script>window.__xss=1</script> &amp; &lt;b&gt; "q" \'s\' 😀👩‍💻 ñ è €');
    expect(r.xss).toBe(0);
    expect(r.html).not.toMatch(/<script|javascript:/i);
    // Le virgolette dell'indirizzo restano dentro l'attributo href: nessun attributo onmouseover vero.
    await expect(r.page.locator('.rich-text a[onmouseover]')).toHaveCount(0);
    await expect(r.page.locator('.rich-text a')).toHaveAttribute('href', 'https://e.it/"onmouseover="window.__xss=1');
    await r.context.close();
  });

  test('Solo tastiera: si raggiunge l\'editor con Tab, si scrive, si formatta e si invia con Invio', async ({ page, browser }) => {
    const title = uniq('Tastiera');
    await page.goto('/banco/communications');
    await page.getByLabel('Tutte le OPT').check();
    await page.locator('#title').fill(title);
    await page.locator('#category').focus();
    // L'editor ha un nome accessibile e un ruolo.
    await expect(page.getByRole('textbox', { name: 'Testo' })).toBeVisible();
    // Tab dalla tipologia: la barra degli strumenti, poi (dopo i suoi pulsanti) l'area di testo.
    let reached = false;
    for (let i = 0; i < 25 && !reached; i += 1) {
      await page.keyboard.press('Tab');
      reached = await page.evaluate(() => document.activeElement && document.activeElement.classList.contains('rte-area'));
    }
    expect(reached).toBe(true);
    await page.keyboard.press('Control+b');
    await page.keyboard.type('da tastiera');
    // Dall'area si va avanti con Tab fino al pulsante di invio e lo si preme con Invio.
    let onSubmit = false;
    for (let i = 0; i < 15 && !onSubmit; i += 1) {
      await page.keyboard.press('Tab');
      onSubmit = await page.evaluate(() => document.activeElement && document.activeElement.matches('.send-bar button[type=submit]'));
    }
    expect(onSubmit).toBe(true);
    await page.keyboard.press('Enter');
    await expect(page.getByRole('dialog')).toBeVisible();
    await page.getByRole('dialog').getByRole('button', { name: 'Invia', exact: true }).press('Enter');
    await expect(page.locator('.flash, [role=status], .success').filter({ hasText: 'inviata' }).first()).toBeVisible();
    const r = await readAsOpt(browser, title);
    expect(r.html).toMatch(/<(b|strong)>da tastiera<\/(b|strong)>/);
    await r.context.close();
  });

  test('Invio dal campo Oggetto con il tasto Invio: il testo dell\'editor arriva e non si perde', async ({ page, browser }) => {
    const title = uniq('Invio da oggetto');
    await compose(page, title);
    await typeText(page, 'scritto e poi Invio nel titolo');
    await page.locator('#title').press('Enter');
    await page.getByRole('dialog').getByRole('button', { name: 'Invia', exact: true }).click();
    await expect(page.locator('.flash, [role=status], .success').filter({ hasText: 'inviata' }).first()).toBeVisible();
    const r = await readAsOpt(browser, title);
    expect(r.text).toContain('scritto e poi Invio nel titolo');
    await r.context.close();
  });

  test('Telefono 375 px: nessuno scroll orizzontale, barra utilizzabile, si scrive e si invia', async ({ page, browser }) => {
    await page.setViewportSize({ width: 375, height: 800 });
    const title = uniq('Mobile');
    await compose(page, title);
    await expectNoHorizontalScroll(page);
    const bar = page.getByRole('toolbar');
    const box = await bar.boundingBox();
    expect(box.x + box.width).toBeLessThanOrEqual(375);
    for (const b of await bar.getByRole('button').all()) {
      const bb = await b.boundingBox();
      expect(bb.x).toBeGreaterThanOrEqual(0);
      expect(bb.x + bb.width).toBeLessThanOrEqual(375);
    }
    await typeText(page, 'testo ' + 'lunghissimo'.repeat(40));
    await expectNoHorizontalScroll(page);
    await page.getByRole('button', { name: 'Grassetto' }).click();
    await sendOk(page, title);
    await expectNoHorizontalScroll(page);
  });
});
