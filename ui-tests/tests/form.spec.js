// Form con calcoli e controlli lato client (#237): scheda operatore, Sezione 1, gruppi, misure offerte, appuntamento.
// Test avversariali: input ostili, campi dipendenti, ricarica dopo errore del server, doppio invio, schermi stretti.
// Le schede trimestrali si salvano solo come bozza (una scheda inviata non si modifica più) e su trimestri passati.
const { test, expect } = require('@playwright/test');
const { ACCOUNTS, login, submitRequestAsOpt, expectNoHorizontalScroll } = require('./helpers');

/** Campi del form come li invierebbe il browser (i campi disabilitati non compaiono). */
const inviati = (form) => form.evaluate((f) => Array.from(new FormData(f)).map(([k, v]) => `${k}=${v}`));

/** Rileva un POST entro un tempo limite: serve a provare che un gesto NON invia il form. */
function seInvia(page) {
  return page.waitForRequest((r) => r.method() === 'POST', { timeout: 2500 }).then(() => true, () => false);
}

/** Data AAAA-MM-GG tra `giorni` giorni (fuso locale del browser, impostato su Europe/Rome dalla config). */
function fra(giorni) {
  const d = new Date(Date.now() + giorni * 86400000);
  return d.toLocaleDateString('sv-SE', { timeZone: 'Europe/Rome' });
}

/**
 * Richiesta «Accettata» senza appuntamento («Da fissare»): l'OPT Alpha la invia per una misura che OPT Beta eroga, il Banco
 * la prende in carico e la propone a Beta, Beta accetta. Ogni passo in un contesto separato. @returns il percorso della pagina
 * dell'appuntamento
 */
async function paginaAppuntamento(browser) {
  const alpha = await browser.newContext();
  let id;
  try {
    const page = await alpha.newPage();
    await login(page, ACCOUNTS.opt);
    await page.goto('/opt/requests/new');
    await page.locator('#measureId').selectOption({ label: 'Accoglienza e ascolto' });
    await page.locator('#recipientType').selectOption('NUCLEO');
    await page.locator('#note').fill("Richiesta per il test dell'appuntamento");
    await Promise.all([
      page.waitForURL(/\/opt\/requests\/[0-9a-f-]{36}$/),
      page.getByRole('button', { name: 'Invia al Banco' }).click(),
    ]);
    id = page.url().split('/').pop();
  } finally {
    await alpha.close();
  }
  const banco = await browser.newContext();
  try {
    const page = await banco.newPage();
    await login(page, ACCOUNTS.banco);
    // Presa in carico FIFO: si prende solo la prima Inviata, quindi si svuota la coda fino alla richiesta del test.
    for (let presa = ''; presa !== id;) {
      await page.goto('/banco/requests');
      const form = page.locator('main form[action$="/take-charge"]').first();
      presa = (await form.getAttribute('action')).split('/').at(-2);
      await form.getByRole('button', { name: 'Prendi in carico' }).click();
      await page.getByRole('dialog').getByRole('button', { name: 'Prendi in carico' }).click();
      await expect(page.locator('h1 .state')).toHaveText('In lavorazione');
    }
    await page.goto(`/banco/requests/${id}`);
    await page.locator('input[name="providerId"][value="55555555-5555-5555-5555-555555555555"]').check();
    await page.getByRole('button', { name: 'Registra proposta' }).click();
    await page.getByRole('dialog').getByRole('button', { name: 'Registra proposta' }).click();
    await expect(page.getByText('Proposta registrata.')).toBeVisible();
  } finally {
    await banco.close();
  }
  const beta = await browser.newContext();
  try {
    const page = await beta.newPage();
    await login(page, ACCOUNTS.opt2);
    await page.goto('/opt/proposals');
    await page.locator(`form[action*="/${id}/"][action$="/accept"]`).getByRole('button', { name: 'Accetta' }).click();
    await page.getByRole('dialog').locator('.confirm-ok').click();
    await expect(page.getByText('Proposta accettata.')).toBeVisible();
  } finally {
    await beta.close();
  }
  return `/banco/requests/${id}/appointment`;
}

// ---------------------------------------------------------------------------------------------------------------
// operator-sheet-form.js: scheda operatore del Banco
// ---------------------------------------------------------------------------------------------------------------
test.describe('operator-sheet-form.js', () => {
  test.beforeEach(async ({ page }) => {
    await login(page, ACCOUNTS.banco);
    await page.goto('/banco/operators/new?tipo=OPT');
  });

  test('ricerca comuni: maiuscole, spazi, caratteri speciali, nessun risultato e conteggio per provincia', async ({ page }) => {
    const cerca = page.locator('#cerca-comuni');
    const vuoto = page.locator('[data-nessun-risultato]');
    const province = page.locator('details[data-provincia]');
    const tutteLeProvince = await province.count();
    const voci = page.locator('li[data-nome]');
    const totale = await voci.count();

    // Il nome di un comune qualunque, scritto in maiuscolo e con spazi attorno, lo trova ancora.
    const nome = await voci.first().getAttribute('data-nome');
    await cerca.fill(`  ${nome.toUpperCase()}  `);
    await expect(page.locator('li[data-nome]:not([hidden])').first()).toHaveAttribute('data-nome', nome);
    await expect(vuoto).toBeHidden();

    // Caratteri da espressione regolare e tag non devono rompere il filtro né iniettare nulla.
    for (const ostile of ['.*', '(', '[a-z', '\\', '<img src=x onerror=alert(1)>', '%', "'; DROP TABLE comuni;--"]) {
      await cerca.fill(ostile);
      await expect(vuoto).toBeVisible();
      await expect(page.locator('li[data-nome]:not([hidden])')).toHaveCount(0);
      await expect(page.locator('details[data-provincia]:not([hidden])')).toHaveCount(0);
    }

    // Svuotare (anche con soli spazi) ripristina tutto e nasconde il messaggio.
    await cerca.fill('   ');
    await expect(vuoto).toBeHidden();
    await expect(page.locator('li[data-nome]:not([hidden])')).toHaveCount(totale);
    await expect(page.locator('details[data-provincia]:not([hidden])')).toHaveCount(tutteLeProvince);

    // Il conteggio segue le caselle anche se poi il filtro nasconde quelle spuntate.
    const prima = province.first();
    await prima.evaluate((d) => { d.open = true; });
    const caselle = prima.locator('input[type="checkbox"]');
    await caselle.nth(0).check();
    await caselle.nth(1).check();
    await expect(prima.locator('[data-conteggio]')).toHaveText('2 selezionati');
    await caselle.nth(1).uncheck();
    await expect(prima.locator('[data-conteggio]')).toHaveText('1 selezionato');
    await caselle.nth(0).uncheck();
    await expect(prima.locator('[data-conteggio]')).toHaveText('nessuno selezionato');
  });

  test('Invio nella casella di ricerca non deve inviare la scheda', async ({ page }) => {
    test.fail(true, 'BUG: operator-sheet-form.js non intercetta Invio nel campo «Cerca un comune» (a differenza di recipient-group-form.js): il form parte con la scheda a metà');
    // Il form è compilato quanto basta perché la validazione del browser non blocchi l'invio.
    await page.locator('#organizationId').selectOption({ index: 1 });
    await page.locator('#fullName').fill('Operatrice di prova');
    await page.locator('#phone').fill('0810000000');
    await page.locator('#email').fill('prova@example.org');
    await page.locator('#qualification').fill('Psicologo');
    await page.locator('#municipalityCode').selectOption({ index: 1 });

    const invia = seInvia(page);
    await page.locator('#cerca-comuni').fill('napoli');
    await page.locator('#cerca-comuni').press('Enter');
    expect(await invia, 'Invio nella ricerca ha inviato il form').toBe(false);
  });

  test('dopo un errore del server i conteggi per provincia coincidono con le caselle spuntate', async ({ page }) => {
    const form = page.locator('form.operator-sheet-form');
    // Senza validazione del browser, così arriva al server una scheda incompleta con alcuni comuni spuntati.
    await form.evaluate((f) => { f.noValidate = true; });
    const province = page.locator('details[data-provincia]');
    for (let p = 0; p < Math.min(3, await province.count()); p++) {
      await province.nth(p).evaluate((d) => { d.open = true; });
      const caselle = province.nth(p).locator('input[type="checkbox"]');
      for (let i = 0; i <= p; i++) { await caselle.nth(i).check(); }
    }
    await page.getByRole('button', { name: 'Salva la scheda' }).click();
    await expect(page.locator('.error').first()).toBeVisible();
    await expect(page).toHaveURL(/\/banco\/operators\/new$/);

    // Stato ricaricato: ogni provincia con caselle spuntate è aperta e il testo del conteggio dice il vero.
    const n = await province.count();
    for (let p = 0; p < n; p++) {
      const prov = province.nth(p);
      const spuntati = await prov.locator('input[type="checkbox"]:checked').count();
      const atteso = spuntati === 0 ? 'nessuno selezionato' : `${spuntati} ${spuntati === 1 ? 'selezionato' : 'selezionati'}`;
      await expect(prov.locator('[data-conteggio]')).toHaveText(atteso);
      if (spuntati > 0) { expect(await prov.evaluate((d) => d.open), 'provincia con caselle spuntate chiusa').toBe(true); }
    }
    // Il JS riparte pulito: la ricerca è visibile e vuota, il filtro funziona sul modulo ricaricato.
    await expect(page.locator('#cerca-comuni')).toBeVisible();
    await page.locator('#cerca-comuni').fill('zzzz');
    await expect(page.locator('[data-nessun-risultato]')).toBeVisible();
  });
});

// ---------------------------------------------------------------------------------------------------------------
// section-one-form.js e confirm.js: Sezione 1 dell'OPT
// ---------------------------------------------------------------------------------------------------------------
test.describe('section-one-form.js (Sezione 1)', () => {
  const trimestre = (q) => `/opt/reporting/section-one?quarter=${q}`;

  test.beforeEach(async ({ page }) => {
    await login(page, ACCOUNTS.opt);
  });

  test('Annulla nella conferma e poi Invio in un campo salva la bozza, senza finestra e senza inviare', async ({ page }) => {
    await page.goto(trimestre('2020-Q2'));
    const campo = page.locator('.reporting-grid input[type="number"]').first();
    const posts = [];
    page.on('request', (r) => { if (r.method() === 'POST') { posts.push(r.url()); } });

    // Doppio clic su «Invia»: una sola finestra, che non invia nulla se si annulla.
    await page.getByRole('button', { name: 'Invia dati al Banco' }).dblclick();
    const dialog = page.getByRole('dialog', { name: 'Confermi?' });
    await expect(dialog).toBeVisible();
    await expect(dialog).toContainText('non potranno più essere modificati');
    await expect(dialog.getByRole('button', { name: 'Invia dati al Banco' })).toBeVisible();
    await dialog.getByRole('button', { name: 'Annulla' }).click();
    await expect(dialog).toBeHidden();
    expect(posts).toEqual([]);

    // Il form ricorda ancora «invio definitivo»? Invio in un campo deve valere come «Salva bozza».
    await campo.fill('7');
    await campo.press('Enter');
    await expect(page.getByText(/Bozza dei dati quantitativi/)).toBeVisible();
    expect(posts.every((u) => u.endsWith('/section-one/draft'))).toBe(true);
    expect(posts).toHaveLength(1);

    // Esc chiude come Annulla, e anche dopo Esc il clic su «Salva bozza» non apre la finestra.
    await page.getByRole('button', { name: 'Invia dati al Banco' }).click();
    await expect(dialog).toBeVisible();
    await page.keyboard.press('Escape');
    await expect(dialog).toBeHidden();
    await page.getByRole('button', { name: 'Salva bozza' }).click();
    await expect(page.getByText(/Bozza dei dati quantitativi/)).toBeVisible();
    await expect(dialog).toBeHidden();
  });

  test('numeri ostili: negativi, enormi, decimali e testo sono bloccati dal browser e non partono', async ({ page }) => {
    await page.goto(trimestre('2020-Q3'));
    const campo = page.locator('.reporting-grid input[type="number"]').first();
    const posts = [];
    page.on('request', (r) => { if (r.method() === 'POST') { posts.push(r.url()); } });

    for (const ostile of ['-1', '1000001', '99999999999999999999', '1.5', '0.1']) {
      await campo.fill(ostile);
      expect(await campo.evaluate((i) => i.validity.valid), `«${ostile}» dovrebbe essere invalido`).toBe(false);
      await page.getByRole('button', { name: 'Salva bozza' }).click();
      await expect(campo).toBeFocused();
    }
    // Testo libero: il campo numerico lo scarta e resta vuoto (valido: campo facoltativo).
    await campo.fill('');
    await campo.pressSequentially('abc,;');
    await expect(campo).toHaveValue('');
    expect(posts).toEqual([]);

    // Gli estremi validi (0 e 1000000) si salvano e tornano uguali.
    await campo.fill('1000000');
    await page.locator('.reporting-grid input[type="number"]').nth(1).fill('0');
    await page.getByRole('button', { name: 'Salva bozza' }).click();
    await expect(page.getByText(/Bozza dei dati quantitativi/)).toBeVisible();
    await expect(page.locator('.reporting-grid input[type="number"]').first()).toHaveValue('1000000');
    await expect(page.locator('.reporting-grid input[type="number"]').nth(1)).toHaveValue('0');
  });

  test('un intero scritto come «5.0» o «1e3» passa il browser e deve passare anche il server', async ({ page }) => {
    test.fail(true, 'BUG: il campo type=number accetta «5.0» e «1e3» (validi con step=1) ma OptSectionOneController usa Integer.parseInt e rifiuta con «Inserisci solo numeri interi validi»');
    await page.goto(trimestre('2020-Q4'));
    const campo = page.locator('.reporting-grid input[type="number"]').first();
    await campo.fill('1e3');
    // Per il browser il valore è valido: nessun messaggio, il form parte.
    expect(await campo.evaluate((i) => i.validity.valid)).toBe(true);
    await page.getByRole('button', { name: 'Salva bozza' }).click();
    await expect(page.getByText(/Bozza dei dati quantitativi/)).toBeVisible();
    await expect(page.locator('[role="alert"] .error')).toHaveCount(0);
  });
});

// ---------------------------------------------------------------------------------------------------------------
// Scheda trimestrale dell'operatore: stessa logica di section-one-form.js, più il costo stimato calcolato dal server
// ---------------------------------------------------------------------------------------------------------------
test.describe('scheda trimestrale operatore', () => {
  const trimestre = (q) => `/operatore/reporting/sheet?quarter=${q}`;

  test.beforeEach(async ({ page }) => {
    await login(page, ACCOUNTS.operatore);
  });

  test('costo orario × ore: estremi, zero e arrotondamento coincidono con il server', async ({ page }) => {
    await page.goto(trimestre('2021-Q1'));
    const costo = page.locator('#hourlyGrossCost');
    const ore = page.locator('#hoursWorked');

    // [costo digitato, ore digitate, totale atteso]: 28,50 × 120,25 = 3427,125 -> 3427.13 (HALF_UP)
    const casi = [
      ['28.50', '120.25', '3427.13'],
      ['10000', '2500', '25000000.00'],
      ['0.01', '0.01', '0.00'],
      ['0', '2500', '0.00'],
      ['33.33', '0.07', '2.33'],
    ];
    for (const [c, h, atteso] of casi) {
      await costo.fill('');
      await costo.pressSequentially(c);
      await ore.fill('');
      await ore.pressSequentially(h);
      expect(await costo.evaluate((i) => i.validity.valid), `costo «${c}» non valido per il browser`).toBe(true);
      await page.getByRole('button', { name: 'Salva bozza' }).click();
      await expect(page.getByText(/Bozza della scheda trimestrale/)).toBeVisible();
      await expect(page.locator('strong').filter({ hasText: /^€\s*[\d.]+$/ }).first()).toHaveText(`€ ${atteso}`);
    }

    // Oltre gli estremi il browser blocca prima del server: nessun POST.
    let posted = false;
    page.on('request', (r) => { if (r.method() === 'POST') { posted = true; } });
    for (const [c, h] of [['10000.01', '1'], ['-0.01', '1'], ['1', '2500.01'], ['1', '-1'], ['1.005', '1']]) {
      await costo.fill(c);
      await ore.fill(h);
      await page.getByRole('button', { name: 'Salva bozza' }).click();
    }
    expect(posted).toBe(false);
  });

  test('errore del server all\'invio: i valori digitati tornano tutti e la bozza resta salvabile senza finestra', async ({ page }) => {
    await page.goto(trimestre('2021-Q2'));
    await page.locator('#firstName').fill('Giulia');
    await page.locator('#lastName').fill("D'Amico <b>");
    await page.locator('#birthPlace').fill('Napoli');
    await page.locator('#birthDate').fill('1985-03-01');
    await page.locator('#taxCode').fill('RSSMRA85M01F839K');
    await page.locator('input[name="operatorType"]').first().check();
    await page.locator('#contractType').selectOption({ index: 1 });
    await page.locator('#contractLevel').selectOption({ index: 1 });
    await page.locator('#hourlyGrossCost').fill('28.5');
    await page.locator('#hoursWorked').fill('100');
    await page.locator('#assistedHouseholdsCount').fill('4');
    await page.locator('#totalBeneficiariesCount').fill('10');
    await page.locator('#directAccessCount').fill('2');
    // Donne + Uomini = 6 contro un totale di 10; le fasce d'età sommano 10.
    await page.locator('input[name="count_DONNE"]').fill('3');
    await page.locator('input[name="count_UOMINI"]').fill('3');
    await page.locator('input[name="count_ETA_18_29"]').fill('10');
    await page.locator('input[name="networkNodes"]').first().check();
    await page.locator('input[name="signatureAccepted"]').check();
    await page.locator('#signatureName').fill('Giulia');

    await page.getByRole('button', { name: 'Firma e invia al Banco' }).click();
    await page.getByRole('dialog').getByRole('button', { name: 'Firma e invia al Banco' }).click();

    await expect(page.locator('[role="alert"] .error')).toHaveText(/Donne \+ Uomini \(6\) deve essere uguale al totale dei destinatari finali \(10\)/);
    // Nulla è andato perso e il testo ostile è mostrato come testo, non come HTML.
    await expect(page.locator('#lastName')).toHaveValue("D'Amico <b>");
    await expect(page.locator('#birthDate')).toHaveValue('1985-03-01');
    await expect(page.locator('#hourlyGrossCost')).toHaveValue('28.5');
    await expect(page.locator('#totalBeneficiariesCount')).toHaveValue('10');
    await expect(page.locator('input[name="count_DONNE"]')).toHaveValue('3');
    await expect(page.locator('input[name="count_ETA_18_29"]')).toHaveValue('10');
    await expect(page.locator('input[name="networkNodes"]').first()).toBeChecked();
    await expect(page.locator('input[name="signatureAccepted"]')).toBeChecked();
    await expect(page.locator('input[name="operatorType"]').first()).toBeChecked();
    await expect(page.locator('.reporting-meta')).not.toContainText('Inviata');

    // «Salva bozza» sulla pagina ricaricata non chiede conferma e salva (l'invio resta vietato dal server).
    await page.getByRole('button', { name: 'Salva bozza' }).click();
    await expect(page.getByRole('dialog')).toBeHidden();
    await expect(page.getByText(/Bozza della scheda trimestrale/)).toBeVisible();
    await expect(page.locator('#totalBeneficiariesCount')).toHaveValue('10');
  });

  test('conteggi ostili in "5.0" nella scheda: il server deve accettare ciò che il browser accetta', async ({ page }) => {
    test.fail(true, 'BUG: stesso problema della Sezione 1 in OperatorQuarterlySheetFormState.parseCount: «1e3» e «5.0» sono validi per il browser ma Integer.parseInt li rifiuta');
    await page.goto(trimestre('2021-Q3'));
    const campo = page.locator('#assistedHouseholdsCount');
    await campo.fill('5.0');
    expect(await campo.evaluate((i) => i.validity.valid)).toBe(true);
    await page.getByRole('button', { name: 'Salva bozza' }).click();
    await expect(page.getByText(/Bozza della scheda trimestrale/)).toBeVisible();
  });
});

// ---------------------------------------------------------------------------------------------------------------
// recipient-group-form.js: gruppi di destinatari del Banco
// ---------------------------------------------------------------------------------------------------------------
test.describe('recipient-group-form.js', () => {
  test.beforeEach(async ({ page }) => {
    await login(page, ACCOUNTS.banco);
    await page.goto('/banco/recipient-groups/new');
  });

  test('cambiare destinatari e composizione lascia attiva una sola sezione e invia solo i suoi campi', async ({ page }) => {
    const form = page.locator('form.recipient-group-form');
    const sezione = (t, c) => form.locator(`[data-target="${t}"][data-composition="${c}"]`);

    for (const [target, comp] of [['OPT', 'TIPOLOGIA'], ['OPERATORE', 'TIPOLOGIA'], ['OPERATORE', 'MANUALE'], ['OPT', 'MANUALE'], ['OPT', 'TIPOLOGIA']]) {
      await page.locator('#targetType').selectOption(target);
      await form.locator(`[data-group-composition][value="${comp}"]`).check();
      for (const t of ['OPT', 'OPERATORE']) {
        for (const c of ['TIPOLOGIA', 'MANUALE']) {
          const attiva = t === target && c === comp;
          if (attiva) { await expect(sezione(t, c)).toBeVisible(); } else { await expect(sezione(t, c)).toBeHidden(); }
          // Fieldset (MANUALE) o select (TIPOLOGIA) disabilitati: mai campi attivi in sezioni spente.
          const spento = await sezione(t, c).evaluate((e) => (e.tagName === 'FIELDSET' ? e.disabled : e.querySelector('select').disabled));
          expect(spento, `${t}/${c}`).toBe(!attiva);
        }
      }
    }

    // Spunto membri nel picker OPT/MANUALE, poi passo a OPERATORE/TIPOLOGIA: dei membri non deve partire nulla.
    await page.locator('#targetType').selectOption('OPT');
    await form.locator('[data-group-composition][value="MANUALE"]').check();
    await sezione('OPT', 'MANUALE').locator('input[name="memberIds"]').nth(0).check();
    await sezione('OPT', 'MANUALE').locator('input[name="memberIds"]').nth(1).check();
    expect((await inviati(form)).filter((v) => v.startsWith('memberIds=')).length).toBe(2);
    await page.locator('#targetType').selectOption('OPERATORE');
    await form.locator('[data-group-composition][value="TIPOLOGIA"]').check();
    const tip = sezione('OPERATORE', 'TIPOLOGIA').locator('select');
    await tip.selectOption({ index: 1 });
    const dati = await inviati(form);
    expect(dati.filter((v) => v.startsWith('memberIds='))).toEqual([]);
    expect(dati.filter((v) => v.startsWith('filterTypology=')).length).toBe(1);

    // Errore del server (nome presente, tipologia mancante): la combinazione scelta resta quella attiva.
    await page.locator('#name').fill('Gruppo con errore');
    await tip.selectOption('');
    await page.getByRole('button', { name: 'Crea lista' }).click();
    await expect(page.getByText('Scegli la tipologia da includere')).toBeVisible();
    await expect(page.locator('#targetType')).toHaveValue('OPERATORE');
    await expect(sezione('OPERATORE', 'TIPOLOGIA')).toBeVisible();
    await expect(sezione('OPT', 'TIPOLOGIA')).toBeHidden();
    await expect(sezione('OPERATORE', 'MANUALE')).toBeHidden();
  });

  test('selezione manuale: ricerca, tipologia, «Seleziona/Deseleziona i risultati», «Solo selezionati» e conteggio', async ({ page }) => {
    const form = page.locator('form.recipient-group-form');
    await page.locator('#targetType').selectOption('OPT');
    await form.locator('[data-group-composition][value="MANUALE"]').check();
    const picker = form.locator('.recipient-picker[data-target="OPT"]');
    const righe = picker.locator('tbody tr');
    const totale = await righe.count();
    const conteggio = picker.locator('[data-picker-count]');
    await expect(conteggio).toHaveText(`0 selezionati su ${totale}`);

    // Cerca per un termine che ha almeno un risultato e almeno un escluso (preso dal secondo termine del comune).
    const cerca = await righe.first().locator('td').nth(3).innerText();
    const attesi = await righe.evaluateAll((rr, t) => rr.filter((r) => r.dataset.search.includes(t.toLowerCase())).length, cerca);
    expect(attesi).toBeGreaterThan(0);
    await picker.locator('[data-picker-search]').fill(`  ${cerca.toUpperCase()}   `);
    await expect(picker.locator('tbody tr:not([hidden])')).toHaveCount(attesi);
    await picker.getByRole('button', { name: 'Seleziona i risultati', exact: true }).click();
    await expect(picker.locator('tbody tr:not([hidden]) input:checked')).toHaveCount(attesi);
    const nei = attesi === totale ? '' : `, ${attesi} nei risultati`;
    await expect(conteggio).toHaveText(`${attesi === 1 ? '1 selezionato' : attesi + ' selezionati'} su ${totale}${nei}`);

    // Più termini in AND: un secondo termine inesistente svuota i risultati e mostra «Nessun risultato».
    await picker.locator('[data-picker-search]').fill(`${cerca} zzzzqq`);
    await expect(picker.locator('[data-picker-empty]')).toBeVisible();
    await expect(picker.locator('tbody tr:not([hidden])')).toHaveCount(0);
    // «Seleziona i risultati» senza risultati non tocca le caselle nascoste: la selezione precedente resta intera.
    await picker.getByRole('button', { name: 'Deseleziona i risultati' }).click();
    await expect(picker.locator('input[name="memberIds"]:checked')).toHaveCount(attesi);

    // Filtro «Solo selezionati» e svuotamento della ricerca; poi «Deseleziona i risultati» con il filtro attivo.
    await picker.locator('[data-picker-search]').fill('');
    await picker.locator('[data-picker-only-selected]').check();
    await expect(picker.locator('tbody tr:not([hidden])')).toHaveCount(attesi);
    await picker.getByRole('button', { name: 'Deseleziona i risultati' }).click();
    await expect(picker.locator('input[name="memberIds"]:checked')).toHaveCount(0);
    await expect(picker.locator('[data-picker-empty]')).toBeVisible();
    await expect(conteggio).toHaveText(`0 selezionati su ${totale}, 0 nei risultati`);
    await picker.locator('[data-picker-only-selected]').uncheck();
    await expect(picker.locator('tbody tr:not([hidden])')).toHaveCount(totale);

    // Selezione di tutti con il filtro della tipologia: solo le righe di quella tipologia, non tutte.
    const tipo = (await picker.locator('[data-picker-typology] option').nth(1).getAttribute('value'));
    await picker.locator('[data-picker-typology]').selectOption(tipo);
    const deiTipo = await righe.evaluateAll((rr, t) => rr.filter((r) => r.dataset.typology === t).length, tipo);
    await picker.getByRole('button', { name: 'Seleziona i risultati', exact: true }).click();
    await expect(picker.locator('input[name="memberIds"]:checked')).toHaveCount(deiTipo);
  });

  test('Invio nella ricerca non invia il gruppo, Invio nel nome sì; i membri nascosti ma spuntati partono comunque', async ({ page }) => {
    const form = page.locator('form.recipient-group-form');
    await page.locator('#targetType').selectOption('OPT');
    await form.locator('[data-group-composition][value="MANUALE"]').check();
    const picker = form.locator('.recipient-picker[data-target="OPT"]');
    await form.locator('#name').fill(`Gruppo avversariale ${Date.now()}`);
    await picker.locator('input[name="memberIds"]').nth(0).check();

    const invia = seInvia(page);
    await picker.locator('[data-picker-search]').fill('qualcosa');
    await picker.locator('[data-picker-search]').press('Enter');
    expect(await invia, 'Invio nella ricerca ha inviato il form').toBe(false);

    // Filtro che nasconde la riga spuntata: la selezione non si perde e il conteggio la include.
    await expect(picker.locator('tbody tr:not([hidden])')).toHaveCount(0);
    await expect(picker.locator('[data-picker-count]')).toContainText('1 selezionato su');
    const dati = await inviati(form);
    expect(dati.filter((v) => v.startsWith('memberIds=')).length).toBe(1);

    // Invio nel nome invia il form e il gruppo salvato ha esattamente quel membro.
    await Promise.all([
      page.waitForURL(/\/banco\/recipient-groups\/[0-9a-f-]{36}$/),
      form.locator('#name').press('Enter'),
    ]);
    await expect(page.getByText(/creato\./)).toBeVisible();
    await page.goto(`${new URL(page.url()).pathname}/edit`);
    await form.locator('[data-group-composition][value="MANUALE"]').check();
    await expect(page.locator('.recipient-picker[data-target="OPT"] input[name="memberIds"]:checked')).toHaveCount(1);
  });
});

// ---------------------------------------------------------------------------------------------------------------
// offered-measures-form.js: capacità dichiarata dall'OPT
// ---------------------------------------------------------------------------------------------------------------
test.describe('offered-measures-form.js', () => {
  test.beforeEach(async ({ page }) => {
    await login(page, ACCOUNTS.opt);
    await page.goto('/opt/measures/new');
  });

  const giorno = (page, nome) => page.locator('.slot-day').filter({ has: page.locator('legend', { hasText: nome }) });

  test('giorni spuntati: solo le fasce dei giorni attivi partono, con indici univoci anche dopo aggiunte e rimozioni', async ({ page }) => {
    const form = page.locator('form[action="/opt/measures"]');
    const lun = giorno(page, 'Lunedì');
    const mar = giorno(page, 'Martedì');
    // All'inizio nessun giorno è attivo: righe e pulsante «Aggiungi» nascosti, nessun campo orario inviato.
    await expect(lun.locator('.slot-add')).toBeHidden();
    expect((await inviati(form)).filter((v) => v.includes('slotRows'))).toEqual([]);

    await lun.locator('.slot-day-toggle').check();
    await mar.locator('.slot-day-toggle').check();
    for (let i = 0; i < 3; i++) { await lun.locator('.slot-add').click(); }
    await expect(lun.locator('.slot-row')).toHaveCount(4);
    await mar.locator('.slot-add').click();
    await lun.locator('.slot-row').nth(1).locator('.slot-remove').click();
    await mar.locator('.slot-day-toggle').uncheck();

    const nomi = await form.locator('input[name^="slotRows"]:not(:disabled)').evaluateAll((els) => els.map((e) => e.name));
    expect(new Set(nomi).size, `nomi duplicati: ${nomi}`).toBe(nomi.length);
    // Martedì spento: nessuna delle sue righe, nemmeno quelle aggiunte, è nel form inviato.
    const dopo = (await inviati(form)).filter((v) => v.endsWith('=TUESDAY'));
    expect(dopo).toEqual([]);
    expect((await inviati(form)).filter((v) => v.endsWith('=MONDAY')).length).toBe(3);

    // Riaccendere Martedì riattiva le sue righe (non ne crea di nuove, non lascia campi disabilitati).
    await mar.locator('.slot-day-toggle').check();
    await expect(mar.locator('.slot-row input:disabled')).toHaveCount(0);
    expect((await inviati(form)).filter((v) => v.endsWith('=TUESDAY')).length).toBe(2);
  });

  test('errore del server con fasce sovrapposte: la pagina torna con i valori e le nuove righe non collidono', async ({ page }) => {
    const form = page.locator('form[action="/opt/measures"]');
    await page.locator('#measureId').selectOption({ index: 1 });
    const ven = giorno(page, 'Venerdì');
    await ven.locator('.slot-day-toggle').check();
    await ven.locator('.slot-row').first().locator('input[type=time]').nth(0).fill('09:00');
    await ven.locator('.slot-row').first().locator('input[type=time]').nth(1).fill('12:00');
    await ven.locator('.slot-add').click();
    await ven.locator('.slot-row').nth(1).locator('input[type=time]').nth(0).fill('11:00');
    await ven.locator('.slot-row').nth(1).locator('input[type=time]').nth(1).fill('13:00');
    const sab = giorno(page, 'Sabato');
    await sab.locator('.slot-day-toggle').check();
    await sab.locator('.slot-row').first().locator('input[type=time]').nth(0).fill('15:00');
    await sab.locator('.slot-row').first().locator('input[type=time]').nth(1).fill('16:00');

    await page.getByRole('button', { name: 'Salva dichiarazione' }).click();
    await expect(page.locator('ul.error li')).toContainText(/sovrapposte/);
    // Stato ricaricato: Venerdì e Sabato spuntati con i loro orari, gli altri giorni spenti e disabilitati.
    await expect(ven.locator('.slot-day-toggle')).toBeChecked();
    await expect(sab.locator('.slot-day-toggle')).toBeChecked();
    await expect(giorno(page, 'Lunedì').locator('.slot-day-toggle')).not.toBeChecked();
    await expect(ven.locator('.slot-row')).toHaveCount(2);
    await expect(ven.locator('.slot-row').nth(1).locator('input[type=time]').nth(1)).toHaveValue('13:00');
    await expect(sab.locator('.slot-row input[type=time]').first()).toHaveValue('15:00');
    await expect(ven.locator('.slot-remove').first()).toBeVisible();

    // Aggiungere righe dopo la ricarica (indici a buchi) non deve duplicare nomi esistenti.
    await ven.locator('.slot-add').click();
    await giorno(page, 'Lunedì').locator('.slot-day-toggle').check();
    const nomi = await form.locator('input[name^="slotRows"]:not(:disabled)').evaluateAll((els) => els.map((e) => e.name));
    expect(new Set(nomi).size, `nomi duplicati: ${nomi}`).toBe(nomi.length);

    // Correggo: rimuovo la riga sovrapposta e quella vuota appena aggiunta, spengo Lunedì: la dichiarazione si salva.
    await ven.locator('.slot-row').nth(2).locator('.slot-remove').click();
    await ven.locator('.slot-row').nth(1).locator('.slot-remove').click();
    await giorno(page, 'Lunedì').locator('.slot-day-toggle').uncheck();
    await Promise.all([
      page.waitForURL(/\/opt\/measures$/),
      page.getByRole('button', { name: 'Salva dichiarazione' }).click(),
    ]);
    await expect(page.getByText('Misura salvata.')).toBeVisible();
  });

  test('rimuovere l\'ultima fascia di un giorno spuntato non lascia il giorno spuntato e senza fasce', async ({ page }) => {
    test.fail(true, 'BUG: offered-measures-form.js lascia la casella del giorno spuntata dopo la rimozione dell\'ultima fascia: il giorno sembra attivo ma non parte nulla e viene scartato in silenzio');
    const lun = giorno(page, 'Lunedì');
    await lun.locator('.slot-day-toggle').check();
    await expect(lun.locator('.slot-row')).toHaveCount(1);
    await lun.locator('.slot-row .slot-remove').click();
    const righe = await lun.locator('.slot-row').count();
    const spuntato = await lun.locator('.slot-day-toggle').isChecked();
    expect(spuntato && righe === 0, 'giorno spuntato senza nessuna fascia').toBe(false);
  });
});

// ---------------------------------------------------------------------------------------------------------------
// appuntamento-form.js: appuntamento fissato dal Banco
// ---------------------------------------------------------------------------------------------------------------
test.describe('appuntamento-form.js', () => {
  let id;
  let invia;
  test.beforeEach(async ({ page, browser }) => {
    const pagina = await paginaAppuntamento(browser);
    id = pagina.match(/requests\/([0-9a-f-]{36})/)[1];
    await login(page, ACCOUNTS.banco);
    await page.goto(pagina);
    invia = page.locator('[data-appointment-form] button[type="submit"]');
  });

  test('modalità: senza scelta nessun gruppo attivo; i campi dell\'altra modalità non partono e il cambio non perde i valori', async ({ page }) => {
    const form = page.locator('[data-appointment-form]');
    const presenza = form.locator('fieldset[data-mode-fields="IN_PRESENZA"]');
    const distanza = form.locator('fieldset[data-mode-fields="A_DISTANZA"]');

    // Nessuna modalità: nessun gruppo visibile, niente avviso privacy, c'è il suggerimento.
    await expect(presenza).toBeHidden();
    await expect(distanza).toBeHidden();
    await expect(form.locator('[data-mode-any]')).toBeHidden();
    await expect(form.locator('[data-mode-empty]')).toBeVisible();
    expect((await inviati(form)).filter((v) => /^(place|contactPerson|videoLink)=/.test(v))).toEqual([]);

    await form.locator('[data-mode][value="IN_PRESENZA"]').check();
    await expect(presenza).toBeVisible();
    await expect(distanza).toBeHidden();
    await expect(form.locator('[data-mode-empty]')).toBeHidden();
    await expect(form.locator('[data-mode-any]')).toBeVisible();
    await form.locator('#place').fill('Via Roma 1, primo piano');
    await form.locator('#contactPerson').fill('Sportello, 081 000000');

    await form.locator('[data-mode][value="A_DISTANZA"]').check();
    await expect(presenza).toBeHidden();
    await expect(distanza).toBeVisible();
    await form.locator('#videoLink').fill('https://meet.example.org/picus');
    // Dei campi in presenza (disabilitati) non parte nulla, anche se hanno un valore.
    let dati = await inviati(form);
    expect(dati.filter((v) => /^(place|contactPerson)=/.test(v))).toEqual([]);
    expect(dati).toContain('videoLink=https://meet.example.org/picus');

    // Tornando in presenza i valori digitati ci sono ancora e il link non parte più.
    await form.locator('[data-mode][value="IN_PRESENZA"]').check();
    await expect(form.locator('#place')).toHaveValue('Via Roma 1, primo piano');
    dati = await inviati(form);
    expect(dati.filter((v) => v.startsWith('videoLink='))).toEqual([]);
    expect(dati).toContain('place=Via Roma 1, primo piano');
  });

  test('errori del server: modalità, gruppo visibile e valori coerenti dopo la ricarica; data passata e link non https rifiutati', async ({ page }) => {
    const form = page.locator('[data-appointment-form]');
    const presenza = form.locator('fieldset[data-mode-fields="IN_PRESENZA"]');
    const distanza = form.locator('fieldset[data-mode-fields="A_DISTANZA"]');

    // 1) Invio completamente vuoto (il form ha novalidate): tutti gli errori di forma insieme, nessun gruppo aperto.
    await invia.click();
    await expect(form.locator('#date-error')).toBeVisible();
    await expect(form.locator('#time-error')).toBeVisible();
    await expect(form.locator('#mode-error')).toBeVisible();
    await expect(presenza).toBeHidden();
    await expect(distanza).toBeHidden();

    // 2) A distanza con link http e data passata: gli errori stanno accanto ai campi giusti, il gruppo resta aperto.
    await form.locator('#date').fill(fra(-3));
    await form.locator('#time').fill('10:30');
    await form.locator('[data-mode][value="A_DISTANZA"]').check();
    await form.locator('#videoLink').fill('http://insicuro.example.org');
    await form.locator('#place').evaluate((e) => { e.disabled = false; e.value = 'Lasciato dal tentativo in presenza'; });
    await invia.click();
    await expect(form.locator('#videoLink-error')).toContainText('https://');
    await expect(distanza).toBeVisible();
    await expect(presenza).toBeHidden();
    await expect(form.locator('#videoLink')).toHaveValue('http://insicuro.example.org');
    await expect(form.locator('#videoLink')).toHaveAttribute('aria-invalid', 'true');
    await expect(form.locator('#mode-error')).toHaveCount(0);

    // 3) Passo in presenza: luogo e referente obbligatori; link scartato dal server e non inviato dal browser.
    await form.locator('[data-mode][value="IN_PRESENZA"]').check();
    await expect(presenza).toBeVisible();
    await form.locator('#date').fill(fra(4));
    await invia.click();
    await expect(form.locator('#place-error')).toBeVisible();
    await expect(form.locator('#contactPerson-error')).toBeVisible();
    await expect(form.locator('#videoLink-error')).toHaveCount(0);
    await expect(presenza).toBeVisible();
    await expect(form.locator('#date')).toHaveValue(fra(4));

    // 4) Codice fiscale nei campi: rifiutato con il messaggio sulla privacy, il form resta compilato.
    await form.locator('#place').fill('Sede, assistito RSSMRA85M01F839K');
    await form.locator('#contactPerson').fill('Referente 0810000000');
    await invia.click();
    await expect(form.locator('#place-error')).toContainText('codici fiscali');
    await expect(form.locator('#contactPerson')).toHaveValue('Referente 0810000000');

    // 5) Correggo tutto e invio con Invio nel campo del referente: il doppio invio non crea due appuntamenti.
    await form.locator('#place').fill('Sede OPT Beta, primo piano');
    // Seconda scheda già aperta sul form, con un appuntamento diverso: invierà dopo il salvataggio della prima.
    const vecchia = await page.context().newPage();
    await vecchia.goto(`/banco/requests/${id}/appointment`);
    await vecchia.locator('#date').fill(fra(9));
    await vecchia.locator('#time').fill('16:00');
    await vecchia.locator('[data-mode][value="A_DISTANZA"]').check();
    await vecchia.locator('#videoLink').fill('https://meet.example.org/doppione');
    const posts = [];
    page.on('request', (r) => { if (r.method() === 'POST') { posts.push(r.url()); } });
    await Promise.all([
      page.waitForURL(`**/banco/requests/${id}`),
      form.locator('#contactPerson').press('Enter'),
    ]);
    expect(posts).toHaveLength(1);
    await expect(page.getByText('Sede OPT Beta, primo piano')).toBeVisible();
    // Il form rimasto aperto nell'altra scheda non deve sovrascrivere né duplicare l'appuntamento fissato.
    await vecchia.locator('[data-appointment-form] button[type="submit"]').click();
    await vecchia.waitForLoadState('load');
    await vecchia.close();
    await page.reload();
    await expect(page.getByText('Sede OPT Beta, primo piano')).toBeVisible();
    await expect(page.getByText('meet.example.org/doppione')).toHaveCount(0);
    // Riaprire il form dopo il successo rimanda al dettaglio (non si usa Indietro: la voce precedente è un POST e
    // Chromium non la ricarica senza reinviare, ERR_CACHE_MISS).
    await page.goto(`/banco/requests/${id}/appointment`);
    await expect(page).toHaveURL(new RegExp(`/banco/requests/${id}$`));
    await expect(page.getByRole('alert')).toContainText('già fissato');
    await expect(page.locator('[data-appointment-form]')).toHaveCount(0);
  });
});

// ---------------------------------------------------------------------------------------------------------------
// Schermi stretti: nessuno scroll orizzontale della pagina nelle tabelle e nei form di questo settore
// ---------------------------------------------------------------------------------------------------------------
for (const larghezza of [320, 375]) {
  test(`a ${larghezza}px i form con tabelle non scorrono in orizzontale`, async ({ page, browser }) => {
    await page.setViewportSize({ width: larghezza, height: 800 });
    const percorsi = [
      [ACCOUNTS.opt, '/opt/reporting/section-one?quarter=2020-Q2'],
      [ACCOUNTS.opt, '/opt/measures/new'],
      [ACCOUNTS.operatore, '/operatore/reporting/sheet?quarter=2021-Q1'],
      [ACCOUNTS.banco, '/banco/recipient-groups/new?targetType=OPT&compositionType=MANUALE'],
      [ACCOUNTS.banco, '/banco/operators/new?tipo=OPT'],
    ];
    let corrente = null;
    for (const [utente, url] of percorsi) {
      if (utente !== corrente) {
        await page.context().clearCookies();
        await login(page, utente);
        corrente = utente;
      }
      await page.goto(url);
      await expectNoHorizontalScroll(page);
      // Con la ricerca attiva (comuni o destinatari) neppure il filtro allarga la pagina.
      const ricerca = page.locator('#cerca-comuni, [data-picker-search]').first();
      if (await ricerca.count()) { await ricerca.fill('a'); await expectNoHorizontalScroll(page); }
    }

    // Appuntamento, con entrambe le modalità aperte a turno.
    const pagina = await paginaAppuntamento(browser);
    await page.context().clearCookies();
    await login(page, ACCOUNTS.banco);
    await page.goto(pagina);
    for (const modo of ['IN_PRESENZA', 'A_DISTANZA']) {
      await page.locator(`[data-mode][value="${modo}"]`).check();
      // Si compila solo il gruppo della modalità scelta: l'altro è nascosto.
      if (modo === 'IN_PRESENZA') { await page.locator('#place').fill('Via lunghissima '.repeat(10)); }
      else { await page.locator('#videoLink').fill('https://meet.example.org/' + 'x'.repeat(200)); }
      await expectNoHorizontalScroll(page);
    }
  });
}
