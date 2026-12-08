// Test avversariali (#237) sul ciclo di vita dopo la presa in carico: proposta del Banco, risposta dell'OPT erogatrice,
// esiti, appuntamenti e agenda. Ogni test crea le proprie richieste (la presa in carico del Banco è FIFO).
const { test, expect } = require('@playwright/test');
const { ACCOUNTS, login, expectNoHorizontalScroll } = require('./helpers');

const BETA = '55555555-5555-5555-5555-555555555555'; // OPT Beta erogatrice
const ALPHA = '66666666-6666-6666-6666-666666666666'; // OPT Alpha come erogatrice (richiedente nei test)
const OPERATORE = '77777777-7777-7777-7777-777777777777'; // Operatore pagato dal Banco
const CENTRO = '44444444-4444-4444-4444-444444444444'; // Centro PICUS, senza account
const ACCOGLIENZA = 'Accoglienza e ascolto'; // offerta da OPT Beta
const SOSTEGNO = 'Sostegno psicologico'; // offerta da Operatore e Centro

/** Esegue `fn(page)` in un contesto nuovo, già autenticato come `utente`. */
async function come(browser, utente, fn, opzioni = {}) {
  const ctx = await browser.newContext(opzioni);
  try {
    const page = await ctx.newPage();
    await login(page, utente);
    return await fn(page, ctx);
  } finally {
    await ctx.close();
  }
}

/** Alpha invia una richiesta. @returns l'id */
function creaRichiesta(browser, { misura = ACCOGLIENZA, nota = 'Richiesta del test proposte e agenda' } = {}) {
  return come(browser, ACCOUNTS.opt, async (page) => {
    await page.goto('/opt/requests/new');
    await page.locator('#measureId').selectOption({ label: misura });
    await page.locator('#recipientType').selectOption('NUCLEO');
    await page.locator('#note').fill(nota);
    await Promise.all([
      page.waitForURL(/\/opt\/requests\/[0-9a-f-]{36}$/),
      page.getByRole('button', { name: 'Invia al Banco' }).click(),
    ]);
    return page.url().split('/').pop();
  });
}

/** Il Banco svuota la coda FIFO fino alla richiesta `id` e la prende in carico. */
async function prendiInCarico(page, id) {
  for (let presa = ''; presa !== id;) {
    await page.goto('/banco/requests');
    const form = page.locator('main form[action$="/take-charge"]').first();
    presa = (await form.getAttribute('action')).split('/').at(-2);
    await form.getByRole('button', { name: 'Prendi in carico' }).click();
    await page.getByRole('dialog').getByRole('button', { name: 'Prendi in carico' }).click();
    await expect(page.locator('h1 .state')).toHaveText('In lavorazione');
  }
}

/** Il Banco propone la richiesta (già in lavorazione) all'erogatore indicato, dal modulo. */
async function proponi(page, id, providerId) {
  await page.goto(`/banco/requests/${id}`);
  await page.locator(`input[name="providerId"][value="${providerId}"]`).check();
  await page.getByRole('button', { name: 'Registra proposta' }).click();
  await page.getByRole('dialog').getByRole('button', { name: 'Registra proposta' }).click();
  await expect(page.getByText('Proposta registrata.')).toBeVisible();
}

/** Richiesta creata, presa in carico e proposta a `providerId`. @returns l'id */
async function richiestaProposta(browser, providerId = BETA, opzioni = {}) {
  const id = await creaRichiesta(browser, opzioni);
  await come(browser, ACCOUNTS.banco, async (page) => {
    await prendiInCarico(page, id);
    await proponi(page, id, providerId);
  });
  return id;
}

/** Percorso del POST di risposta (accept/refuse) letto dai form della pagina proposte. */
async function azioneProposta(page, id, azione) {
  const form = page.locator(`form[action*="/${id}/"][action$="/${azione}"]`);
  return { form, action: await form.getAttribute('action') };
}

/** Token CSRF di una pagina con almeno un form. */
const csrf = (page) => page.locator('input[name="_csrf"]').first().getAttribute('value');

/** POST forgiato con la sessione e il token CSRF della pagina corrente; non segue i redirect. */
async function postForgiato(page, url, form = {}) {
  return page.request.post(url, { form: { _csrf: await csrf(page), ...form }, maxRedirects: 0 });
}

/** Giorno YYYY-MM-DD a `n` giorni da oggi, in ora di Roma. */
function fra(n) {
  const d = new Date(Date.now() + n * 86400000);
  return new Intl.DateTimeFormat('sv-SE', { timeZone: 'Europe/Rome' }).format(d);
}

// ---------------------------------------------------------------------------------------------------------------
// Risposta dell'OPT erogatrice
// ---------------------------------------------------------------------------------------------------------------
test.describe('proposte: risposta dell\'erogatore', () => {
  test('accettare due volte da due schede: la seconda dà un errore leggibile e non cambia nulla', async ({ browser }) => {
    const id = await richiestaProposta(browser);
    await come(browser, ACCOUNTS.opt2, async (page, ctx) => {
      const seconda = await ctx.newPage();
      await page.goto('/opt/proposals');
      await seconda.goto('/opt/proposals');
      const { form } = await azioneProposta(page, id, 'accept');
      await form.getByRole('button', { name: 'Accetta' }).click();
      await page.getByRole('dialog').locator('.confirm-ok').click();
      await expect(page.getByText('Proposta accettata.')).toBeVisible();

      // La scheda vecchia mostra ancora il pulsante: la risposta è un messaggio, non una pagina d'errore.
      const vecchia = (await azioneProposta(seconda, id, 'accept')).form;
      await vecchia.getByRole('button', { name: 'Accetta' }).click();
      await seconda.getByRole('dialog').locator('.confirm-ok').click();
      await expect(seconda.locator('[role="alert"], .alert, .flash').filter({ hasText: /già ricevuto una risposta/ })).toBeVisible();
      await expect(seconda.getByRole('heading', { name: 'Proposte ricevute' })).toBeVisible();
      await expect(seconda.locator(`form[action*="/${id}/"]`)).toHaveCount(0);
    });
    await come(browser, ACCOUNTS.opt, async (page) => {
      await page.goto(`/opt/requests/${id}`);
      await expect(page.locator('h1 .state')).toHaveText('Accettata');
    });
  });

  test('rifiutare dopo aver accettato (scheda vecchia): errore leggibile e la richiesta resta accettata', async ({ browser }) => {
    const id = await richiestaProposta(browser);
    await come(browser, ACCOUNTS.opt2, async (page, ctx) => {
      const seconda = await ctx.newPage();
      await page.goto('/opt/proposals');
      await seconda.goto('/opt/proposals');
      const { form } = await azioneProposta(page, id, 'accept');
      await form.getByRole('button', { name: 'Accetta' }).click();
      await page.getByRole('dialog').locator('.confirm-ok').click();
      await expect(page.getByText('Proposta accettata.')).toBeVisible();

      const rifiuta = (await azioneProposta(seconda, id, 'refuse')).form;
      await rifiuta.getByRole('button', { name: 'Rifiuta' }).click();
      await seconda.getByRole('dialog').locator('.confirm-ok').click();
      // Deve restare nell'app, con un avviso: non una pagina bianca con solo testo.
      await expect(seconda.getByRole('heading', { name: 'Proposte ricevute' })).toBeVisible();
      await expect(seconda.locator('[role="alert"], .alert, .flash')).toBeVisible();
    });
    await come(browser, ACCOUNTS.opt, async (page) => {
      await page.goto(`/opt/requests/${id}`);
      await expect(page.locator('h1 .state')).toHaveText('Accettata');
    });
  });

  test('il Banco rifiuta definitivamente mentre la proposta è aperta: accettare dalla scheda vecchia non la riapre', async ({ browser }) => {
    const id = await richiestaProposta(browser);
    await come(browser, ACCOUNTS.opt2, async (page) => {
      await page.goto('/opt/proposals');
      await expect(page.locator(`form[action*="/${id}/"][action$="/accept"]`)).toHaveCount(1);
      // Nel frattempo il Banco chiude la pratica.
      await come(browser, ACCOUNTS.banco, async (banco) => {
        await banco.goto(`/banco/requests/${id}`);
        await banco.locator('#reason').fill('Chiusa dal Banco');
        await banco.getByRole('button', { name: /Rifiuta definitivamente|Rifiuta richiesta/ }).first().click();
        await banco.getByRole('dialog').locator('.confirm-ok').click();
        await expect(banco.getByText('Richiesta rifiutata definitivamente.')).toBeVisible();
      });
      await page.locator(`form[action*="/${id}/"][action$="/accept"]`).getByRole('button', { name: 'Accetta' }).click();
      await page.getByRole('dialog').locator('.confirm-ok').click();
      await expect(page.getByRole('heading', { name: 'Proposte ricevute' })).toBeVisible();
      await expect(page.getByText('Proposta accettata.')).toHaveCount(0);
      await expect(page.locator('[role="alert"], .alert, .flash')).toBeVisible();
    });
    await come(browser, ACCOUNTS.opt, async (page) => {
      await page.goto(`/opt/requests/${id}`);
      await expect(page.locator('h1 .state')).toHaveText('Rifiutata');
    });
  });
});

/** L'erogatore (account indicato) accetta dalla pagina proposte la richiesta `id`. */
function accetta(browser, id, utente = ACCOUNTS.opt2) {
  return come(browser, utente, async (page) => {
    await page.goto(utente === ACCOUNTS.operatore ? '/operatore/proposals' : '/opt/proposals');
    await page.locator(`form[action*="/${id}/"][action$="/accept"]`).getByRole('button', { name: 'Accetta' }).click();
    await page.getByRole('dialog').locator('.confirm-ok').click();
    await expect(page.getByText('Proposta accettata.')).toBeVisible();
  });
}

/** Richiesta accettata da Beta, senza appuntamento. */
async function richiestaAccettata(browser, opzioni = {}) {
  const id = await richiestaProposta(browser, BETA, opzioni);
  await accetta(browser, id);
  return id;
}

const ADESSO = { date: '', time: '' };
/** Campi validi di un appuntamento in presenza, sovrascrivibili. */
const inPresenza = (extra = {}) => ({
  date: fra(5), time: '10:30', mode: 'IN_PRESENZA', place: 'Via Roma 1, Napoli', contactPerson: 'Sportello 081 000000', ...extra,
});

/** Il Banco fissa l'appuntamento con un POST forgiato (token della pagina del form). @returns la risposta */
async function fissa(page, id, campi) {
  await page.goto(`/banco/requests/${id}/appointment`);
  return postForgiato(page, `/banco/requests/${id}/appointment`, campi);
}

/** Richiesta accettata da Beta e con appuntamento fissato dal Banco. */
async function richiestaConAppuntamento(browser, campi = {}, opzioni = {}) {
  const id = await richiestaAccettata(browser, opzioni);
  await come(browser, ACCOUNTS.banco, async (page) => {
    const risposta = await fissa(page, id, inPresenza(campi));
    expect(risposta.status(), 'appuntamento valido: redirect al dettaglio').toBe(302);
  });
  return id;
}

/** Id della richiesta e della proposta letti dal form di Beta. */
async function idProposta(browser, id, utente = ACCOUNTS.opt2) {
  return come(browser, utente, async (page) => {
    await page.goto(utente === ACCOUNTS.operatore ? '/operatore/proposals' : '/opt/proposals');
    const action = await page.locator(`form[action*="/${id}/"][action$="/accept"]`).getAttribute('action');
    return action.split('/').at(-2);
  });
}

// ---------------------------------------------------------------------------------------------------------------
// Risposte forgiate: chi non è l'erogatore proposto non può rispondere
// ---------------------------------------------------------------------------------------------------------------
test.describe('proposte: POST forgiati', () => {
  test('l\'OPT richiedente, un Operatore, il Banco e un\'altra via non accettano né rifiutano la proposta di Beta', async ({ browser }) => {
    const id = await richiestaProposta(browser);
    const proposta = await idProposta(browser, id);
    const percorso = (area, azione) => `/${area}/proposals/${id}/${proposta}/${azione}`;
    const tentativi = [
      [ACCOUNTS.opt, 'opt', '/opt/requests/new'],
      [ACCOUNTS.operatore, 'operatore', '/operatore'],
      [ACCOUNTS.banco, 'opt', '/banco'],
      [ACCOUNTS.opt2, 'operatore', '/opt'], // Beta sul percorso dell'area Operatori
    ];
    for (const [utente, area, pagina] of tentativi) {
      await come(browser, utente, async (page) => {
        await page.goto(pagina);
        for (const azione of ['accept', 'refuse']) {
          const r = await postForgiato(page, percorso(area, azione));
          expect([403, 404], `${utente} ${area}/${azione}`).toContain(r.status());
        }
      });
    }
    // Nulla è cambiato: la proposta è ancora aperta per Beta e Alpha vede la richiesta in lavorazione.
    await come(browser, ACCOUNTS.opt2, async (page) => {
      await page.goto('/opt/proposals');
      await expect(page.locator(`form[action*="/${id}/"][action$="/accept"]`)).toHaveCount(1);
    });
    await come(browser, ACCOUNTS.opt, async (page) => {
      await page.goto(`/opt/requests/${id}`);
      await expect(page.locator('h1 .state')).toHaveText('In lavorazione');
    });
  });

  test('Beta non risponde alla proposta rivolta all\'Operatore del Banco, né con id di un\'altra richiesta', async ({ browser }) => {
    const perOperatore = await richiestaProposta(browser, OPERATORE, { misura: SOSTEGNO });
    const perBeta = await richiestaProposta(browser, BETA);
    const propOperatore = await idProposta(browser, perOperatore, ACCOUNTS.operatore);
    const propBeta = await idProposta(browser, perBeta);
    await come(browser, ACCOUNTS.opt2, async (page) => {
      await page.goto('/opt');
      // Proposta di un altro erogatore.
      for (const azione of ['accept', 'refuse']) {
        const r = await postForgiato(page, `/opt/proposals/${perOperatore}/${propOperatore}/${azione}`);
        expect(r.status(), `proposta altrui ${azione}`).toBe(404);
      }
      // Id della proposta di un'altra richiesta, propria, incrociato con la richiesta sbagliata.
      const r = await postForgiato(page, `/opt/proposals/${perOperatore}/${propBeta}/accept`);
      expect(r.status()).toBe(404);
      const r2 = await postForgiato(page, `/opt/proposals/${perBeta}/${propOperatore}/accept`);
      expect(r2.status()).toBe(404);
      const r3 = await postForgiato(page, `/opt/proposals/${perBeta}/00000000-0000-0000-0000-000000000000/accept`);
      expect(r3.status()).toBe(404);
      const r4 = await postForgiato(page, `/opt/proposals/${perBeta}/non-un-uuid/accept`);
      expect(r4.status(), 'id malformato: 400, non 500').toBe(400);
    });
    await come(browser, ACCOUNTS.operatore, async (page) => {
      await page.goto('/operatore/proposals');
      await expect(page.locator(`form[action*="/${perOperatore}/"][action$="/accept"]`)).toHaveCount(1);
    });
    await come(browser, ACCOUNTS.opt2, async (page) => {
      await page.goto('/opt/proposals');
      await expect(page.locator(`form[action*="/${perBeta}/"][action$="/accept"]`)).toHaveCount(1);
    });
  });

  test('il Banco non risponde al posto di un erogatore con account: rifiuto e accettazione forgiati sono negati', async ({ browser }) => {
    const id = await richiestaProposta(browser);
    const proposta = await idProposta(browser, id);
    await come(browser, ACCOUNTS.banco, async (page) => {
      await page.goto(`/banco/requests/${id}`);
      const rifiuto = await postForgiato(page, `/banco/requests/${id}/provider-refusal`, { proposalId: proposta });
      expect(rifiuto.status()).toBe(302);
      await page.goto(`/banco/requests/${id}`);
      await expect(page.getByRole('alert')).toBeVisible();
      await expect(page.getByText('Rifiuto del candidato registrato.')).toHaveCount(0);
      // Accettazione con appuntamento valido: il Centro soltanto, non Beta.
      const accettazione = await postForgiato(page, `/banco/requests/${id}/accept?proposalId=${proposta}`, inPresenza());
      expect(accettazione.status()).not.toBe(500);
      await page.goto(`/banco/requests/${id}`);
      await expect(page.locator('h1 .state')).toHaveText('In lavorazione');
    });
    await come(browser, ACCOUNTS.opt2, async (page) => {
      await page.goto('/opt/proposals');
      await expect(page.locator(`form[action*="/${id}/"][action$="/accept"]`)).toHaveCount(1);
    });
  });
});

// ---------------------------------------------------------------------------------------------------------------
// Proposta del Banco
// ---------------------------------------------------------------------------------------------------------------
test.describe('proposta del Banco: scelta dell\'erogatore', () => {
  test('un erogatore che non offre la misura, l\'OPT richiedente o un id inventato non ricevono la proposta', async ({ browser }) => {
    const id = await creaRichiesta(browser, { misura: SOSTEGNO });
    await come(browser, ACCOUNTS.banco, async (page) => {
      await prendiInCarico(page, id);
      await page.goto(`/banco/requests/${id}`);
      const offerti = await page.locator('input[name="providerId"]').evaluateAll((e) => e.map((i) => i.value));
      // Beta non offre il sostegno psicologico: nel modulo non c'è, ma un POST forgiato non deve passare.
      expect(offerti).not.toContain(BETA);
      for (const providerId of [BETA, ALPHA, '88888888-8888-8888-8888-888888888888', '12345678-1234-1234-1234-123456789012']) {
        const r = await postForgiato(page, `/banco/requests/${id}/propose`, { providerId });
        expect(r.status(), providerId).toBe(302);
        await page.goto(`/banco/requests/${id}`);
        await expect(page.getByRole('alert'), providerId).toContainText('erogatore che offre la misura');
        await expect(page.getByText('Proposta registrata.', { exact: true }), providerId).toHaveCount(0);
      }
      const r = await postForgiato(page, `/banco/requests/${id}/propose`, { providerId: 'non-un-uuid' });
      expect(r.status()).toBe(400);
    });
    // Nessuno ha ricevuto la proposta.
    for (const utente of [ACCOUNTS.opt2, ACCOUNTS.operatore]) {
      await come(browser, utente, async (page) => {
        await page.goto(utente === ACCOUNTS.operatore ? '/operatore/proposals' : '/opt/proposals');
        await expect(page.locator(`form[action*="/${id}/"]`)).toHaveCount(0);
      });
    }
  });

  test('con una proposta già aperta una seconda proposta (scheda vecchia) dà un avviso nella pagina e la prima resta', async ({ browser }) => {
    test.fail(true, 'BUG: BancoController.java:146-155 propose() cattura solo IllegalArgumentException: InvalidTransitionException (proposta già aperta) esce come 409 con testo nudo invece di un avviso');
    const id = await richiestaProposta(browser, OPERATORE, { misura: SOSTEGNO });
    await come(browser, ACCOUNTS.banco, async (page) => {
      await page.goto(`/banco/requests/${id}`);
      const r = await postForgiato(page, `/banco/requests/${id}/propose`, { providerId: CENTRO });
      expect(r.status()).toBe(302);
      await page.goto(`/banco/requests/${id}`);
      await expect(page.getByRole('alert')).toBeVisible();
    });
    await come(browser, ACCOUNTS.operatore, async (page) => {
      await page.goto('/operatore/proposals');
      await expect(page.locator(`form[action*="/${id}/"][action$="/accept"]`)).toHaveCount(1);
    });
  });

  test('dopo il rifiuto di Beta il Banco ripropone a un altro e la scheda vecchia di Beta non riapre la prima proposta', async ({ browser }) => {
    const id = await richiestaProposta(browser, OPERATORE, { misura: SOSTEGNO });
    const vecchia = await idProposta(browser, id, ACCOUNTS.operatore);
    await come(browser, ACCOUNTS.operatore, async (page) => {
      await page.goto('/operatore/proposals');
      await page.locator(`form[action*="/${id}/"][action$="/refuse"]`).getByRole('button', { name: 'Rifiuta' }).click();
      await page.getByRole('dialog').locator('.confirm-ok').click();
      await expect(page.getByText('Proposta rifiutata.')).toBeVisible();
      // Il rifiuto ripetuto con la stessa proposta non deve essere registrato due volte.
      const r = await postForgiato(page, `/operatore/proposals/${id}/${vecchia}/refuse`);
      expect([302, 404, 409]).toContain(r.status());
      const a = await postForgiato(page, `/operatore/proposals/${id}/${vecchia}/accept`);
      expect([302, 404, 409]).toContain(a.status());
    });
    await come(browser, ACCOUNTS.banco, async (page) => {
      await proponi(page, id, CENTRO);
      await page.goto(`/banco/requests/${id}`);
      await expect(page.locator('h1 .state')).toHaveText('In lavorazione');
    });
    // Anche con la richiesta di nuovo in proposta (al Centro) l'Operatore non accetta con la vecchia proposta.
    await come(browser, ACCOUNTS.operatore, async (page) => {
      await page.goto('/operatore/proposals');
      const a = await postForgiato(page, `/operatore/proposals/${id}/${vecchia}/accept`);
      expect([302, 404, 409]).toContain(a.status());
      await page.goto('/operatore/assigned/' + id);
      expect(page.url()).not.toContain('login');
    });
    await come(browser, ACCOUNTS.opt, async (page) => {
      await page.goto(`/opt/requests/${id}`);
      await expect(page.locator('h1 .state')).toHaveText('In lavorazione');
    });
  });
});

test('il Banco rifiuta definitivamente dalla scheda vecchia dopo che Beta ha accettato: avviso nella pagina, non testo nudo', async ({ browser }) => {
  test.fail(true, 'BUG: BancoController.java:reject() (riga ~250) e provider-refusal catturano solo IllegalArgumentException: InvalidTransitionException esce come 409 con testo nudo');
  const id = await richiestaProposta(browser);
  await come(browser, ACCOUNTS.banco, async (banco) => {
    await banco.goto(`/banco/requests/${id}`);
    await accetta(browser, id);
    await banco.locator('#reason').fill('Chiusura dalla scheda vecchia');
    await banco.getByRole('button', { name: /Rifiuta definitivamente|Rifiuta richiesta/ }).first().click();
    await banco.getByRole('dialog').locator('.confirm-ok').click();
    await expect(banco.getByRole('alert')).toBeVisible();
    await expect(banco.locator('h1')).toBeVisible();
  });
  await come(browser, ACCOUNTS.opt, async (page) => {
    await page.goto(`/opt/requests/${id}`);
    await expect(page.locator('h1 .state')).toHaveText('Accettata');
  });
});

// ---------------------------------------------------------------------------------------------------------------
// Motivazione del rifiuto finale: testo, lunghezza, markup
// ---------------------------------------------------------------------------------------------------------------
test.describe('rifiuto finale del Banco: motivazione', () => {
  const MALEVOLA = `<script>document.title='pwn1'</script><img src=x onerror="document.title='pwn2'"> [[\${7*7}]] {{7*7}} <b>grassetto</b>`;

  test('markup e script nella motivazione restano testo in tutte le pagine che la mostrano', async ({ browser }) => {
    const id = await richiestaProposta(browser);
    await come(browser, ACCOUNTS.banco, async (page) => {
      await page.goto(`/banco/requests/${id}`);
      await page.locator('#reason').fill(MALEVOLA);
      await page.getByRole('button', { name: /Rifiuta definitivamente|Rifiuta richiesta/ }).first().click();
      await page.getByRole('dialog').locator('.confirm-ok').click();
      await expect(page.getByText('Richiesta rifiutata definitivamente.')).toBeVisible();
    });
    await come(browser, ACCOUNTS.opt, async (page) => {
      const titolo = await (async () => { await page.goto('/opt'); return page.title(); })();
      for (const url of [`/opt/requests/${id}`, '/opt/notifications', '/opt/history', '/opt/history?esito=rifiutate']) {
        await page.goto(url);
        expect(await page.title(), url).not.toMatch(/pwn/);
        expect(await page.locator('main script, main img[src="x"], main b').count(), url).toBe(0);
        expect(await page.evaluate(() => document.title), url).not.toMatch(/pwn/);
      }
      await page.goto(`/opt/requests/${id}`);
      await expect(page.getByText(MALEVOLA, { exact: false }).first()).toBeVisible();
      await expect(page.getByText('49')).toHaveCount(0);
      expect(titolo).toBeTruthy();
    });
    await come(browser, ACCOUNTS.banco, async (page) => {
      for (const url of [`/banco/requests/${id}`, '/banco/requests/closed', '/banco/history']) {
        await page.goto(url);
        expect(await page.locator('main script, main img[src="x"], main b').count(), url).toBe(0);
        expect(await page.title(), url).not.toMatch(/pwn/);
      }
    });
  });

  test('motivazione oltre 500 caratteri o fatta di soli spazi: avviso nella pagina e richiesta ancora in lavorazione', async ({ browser }) => {
    const id = await richiestaProposta(browser);
    await come(browser, ACCOUNTS.banco, async (page) => {
      await page.goto(`/banco/requests/${id}`);
      for (const reason of ['x'.repeat(501), ' '.repeat(501), 'x'.repeat(2000)]) {
        const r = await postForgiato(page, `/banco/requests/${id}/reject`, { reason });
        expect(r.status(), `lunghezza ${reason.length}`).toBe(302);
        await page.goto(`/banco/requests/${id}`);
        await expect(page.getByRole('alert')).toContainText('al massimo 500');
        await expect(page.locator('h1 .state')).toHaveText('In lavorazione');
      }
      // Codice fiscale nella motivazione: avviso, non pagina d'errore.
      const cf = await postForgiato(page, `/banco/requests/${id}/reject`, { reason: 'Assistito RSSMRA85M01F839K' });
      expect(cf.status()).toBe(302);
      await page.goto(`/banco/requests/${id}`);
      await expect(page.getByRole('alert')).toContainText('codici fiscali');
      await expect(page.locator('h1 .state')).toHaveText('In lavorazione');
    });
  });

  test('senza motivazione, o con esattamente 500 caratteri, il rifiuto va a buon fine e l\'OPT lo vede', async ({ browser }) => {
    const senza = await richiestaProposta(browser);
    const lunga = await richiestaProposta(browser);
    await come(browser, ACCOUNTS.banco, async (page) => {
      await page.goto(`/banco/requests/${senza}`);
      await page.getByRole('button', { name: /Rifiuta definitivamente|Rifiuta richiesta/ }).first().click();
      await page.getByRole('dialog').locator('.confirm-ok').click();
      await expect(page.getByText('Richiesta rifiutata definitivamente.')).toBeVisible();
      await page.goto(`/banco/requests/${lunga}`);
      await page.locator('#reason').fill('m'.repeat(500));
      await page.getByRole('button', { name: /Rifiuta definitivamente|Rifiuta richiesta/ }).first().click();
      await page.getByRole('dialog').locator('.confirm-ok').click();
      await expect(page.getByText('Richiesta rifiutata definitivamente.')).toBeVisible();
    });
    await come(browser, ACCOUNTS.opt, async (page) => {
      await page.goto(`/opt/requests/${senza}`);
      await expect(page.locator('h1 .state')).toHaveText('Rifiutata');
      await page.goto(`/opt/requests/${lunga}`);
      await expect(page.getByText('m'.repeat(500))).toBeVisible();
    });
    // La proposta aperta di Beta è stata annullata dal rifiuto: non resta in "Proposte ricevute".
    await come(browser, ACCOUNTS.opt2, async (page) => {
      await page.goto('/opt/proposals');
      await expect(page.locator(`form[action*="/${senza}/"], form[action*="/${lunga}/"]`)).toHaveCount(0);
    });
  });
});

test('una motivazione di 500 caratteri senza spazi (un indirizzo, per esempio) non allarga le pagine a 375px', async ({ browser }) => {
  test.fail(true, 'BUG: templates/requests/detail.html:39 (e notifications.html:22) la motivazione non va a capo: una parola lunga allarga la pagina e crea lo scroll orizzontale');
  const id = await richiestaProposta(browser);
  await come(browser, ACCOUNTS.banco, async (page) => {
    await page.goto(`/banco/requests/${id}`);
    await page.locator('#reason').fill('https://esempio.example.org/' + 'a'.repeat(470));
    await page.getByRole('button', { name: /Rifiuta definitivamente|Rifiuta richiesta/ }).first().click();
    await page.getByRole('dialog').locator('.confirm-ok').click();
    await expect(page.getByText('Richiesta rifiutata definitivamente.')).toBeVisible();
  });
  await come(browser, ACCOUNTS.opt, async (page) => {
    await page.setViewportSize({ width: 375, height: 800 });
    for (const url of [`/opt/requests/${id}`, '/opt/notifications']) {
      await page.goto(url);
      await expectNoHorizontalScroll(page);
    }
  });
});

// ---------------------------------------------------------------------------------------------------------------
// Appuntamenti: chi li vede
// ---------------------------------------------------------------------------------------------------------------
test.describe('appuntamenti: visibilità', () => {
  test('la pagina assegnata è di Beta soltanto: Alpha, Operatore, Banco, anonimo e id strani no', async ({ browser }) => {
    const id = await richiestaConAppuntamento(browser, { place: 'Sede riservata di Beta', contactPerson: 'Referente 081 111111' });
    await come(browser, ACCOUNTS.opt2, async (page) => {
      await page.goto(`/opt/assigned/${id}`);
      await expect(page.getByText('Sede riservata di Beta')).toBeVisible();
      await expect(page.getByText('Referente 081 111111')).toBeVisible();
    });
    const negati = [
      [ACCOUNTS.opt, `/opt/assigned/${id}`, [404]], // OPT richiedente: non è l'erogatore
      [ACCOUNTS.opt, `/operatore/assigned/${id}`, [403, 404]],
      [ACCOUNTS.operatore, `/operatore/assigned/${id}`, [404]],
      [ACCOUNTS.operatore, `/opt/assigned/${id}`, [403, 404]],
      [ACCOUNTS.opt2, `/operatore/assigned/${id}`, [403, 404]],
      [ACCOUNTS.banco, `/opt/assigned/${id}`, [403]],
      [ACCOUNTS.banco, `/operatore/assigned/${id}`, [403]],
      [ACCOUNTS.opt2, '/opt/assigned/00000000-0000-0000-0000-000000000000', [404]],
      [ACCOUNTS.opt2, '/opt/assigned/non-un-uuid', [400]],
    ];
    for (const [utente, url, attesi] of negati) {
      await come(browser, utente, async (page) => {
        const r = await page.request.get(url, { maxRedirects: 0 });
        expect(attesi, `${utente} GET ${url} -> ${r.status()}`).toContain(r.status());
        expect(await r.text()).not.toContain('Sede riservata di Beta');
      });
    }
    // Senza sessione si va al login.
    const anonimo = await browser.newContext();
    try {
      const r = await anonimo.request.get(`/opt/assigned/${id}`, { maxRedirects: 0 });
      expect([302, 401, 403]).toContain(r.status());
      expect(await r.text()).not.toContain('Sede riservata di Beta');
    } finally {
      await anonimo.close();
    }
  });

  test('l\'agenda mostra a ognuno i soli propri appuntamenti, con il lato giusto', async ({ browser }) => {
    const id = await richiestaConAppuntamento(browser, { place: 'Via dell\'agenda 7', date: fra(6), time: '09:15' });
    const ref = await come(browser, ACCOUNTS.opt, async (page) => {
      await page.goto('/opt/appointments?vista=richiesti');
      const voce = page.locator('.agenda-item', { has: page.locator(`a[href="/opt/requests/${id}"]`) });
      await expect(voce).toHaveCount(1);
      await expect(voce).toContainText('09:15');
      await expect(voce.locator('.state')).toHaveText('Richiesto dalla tua OPT'.length ? /Richiest/ : '');
      await page.goto('/opt/appointments?vista=erogati');
      await expect(page.locator(`a[href="/opt/requests/${id}"], a[href="/opt/assigned/${id}"]`)).toHaveCount(0);
      return voce.count();
    });
    expect(ref).toBeDefined();
    await come(browser, ACCOUNTS.opt2, async (page) => {
      await page.goto('/opt/appointments');
      const voce = page.locator('.agenda-item', { has: page.locator(`a[href="/opt/assigned/${id}"]`) });
      await expect(voce).toHaveCount(1);
      await expect(voce).toContainText('09:15');
      await expect(voce).not.toContainText('Via dell\'agenda 7');
      await page.goto('/opt/appointments?vista=richiesti');
      await expect(page.locator(`a[href*="${id}"]`)).toHaveCount(0);
      // I parametri sporchi non rompono la pagina né finiscono nei link in modo non escapato.
      const r = await page.request.get('/opt/appointments?periodo=%3Cscript%3E&vista=%22%3E%3Cimg%20src=x%3E');
      expect(r.status()).toBe(200);
      expect(await r.text()).not.toContain('<img src=x>');
    });
    for (const [utente, url] of [[ACCOUNTS.operatore, '/operatore/appointments'], [ACCOUNTS.banco, '/opt/appointments']]) {
      await come(browser, utente, async (page) => {
        const r = await page.request.get(url, { maxRedirects: 0 });
        if (utente === ACCOUNTS.operatore) {
          expect(r.status()).toBe(200);
          expect(await r.text()).not.toContain(id);
        } else {
          expect(r.status()).toBe(403);
        }
      });
    }
  });

  test('luogo, referente e collegamento con markup restano testo; il link non esegue javascript', async ({ browser }) => {
    const id = await richiestaAccettata(browser);
    const marcatore = `<img src=x onerror="document.title='pwn'">`;
    await come(browser, ACCOUNTS.banco, async (page) => {
      const r = await fissa(page, id, inPresenza({ place: `Sede ${marcatore}`, contactPerson: `<script>document.title='pwn'</script> 081 2222` }));
      expect(r.status()).toBe(302);
      // Collegamento con virgolette e javascript: non è https e viene rifiutato.
      const js = await postForgiato(page, `/banco/requests/${id}/appointment`, { ...inPresenza(), mode: 'A_DISTANZA', videoLink: 'javascript:alert(1)' });
      expect(js.status()).toBe(302); // già fissato dal primo: redirect con avviso
    });
    await come(browser, ACCOUNTS.opt2, async (page) => {
      await page.goto(`/opt/assigned/${id}`);
      await expect(page.getByText(`Sede ${marcatore}`)).toBeVisible();
      expect(await page.evaluate(() => document.title)).not.toBe('pwn');
      expect(await page.locator('main img[src="x"], main script').count()).toBe(0);
    });
    await come(browser, ACCOUNTS.opt, async (page) => {
      await page.goto(`/opt/requests/${id}`);
      expect(await page.evaluate(() => document.title)).not.toBe('pwn');
      expect(await page.locator('main img[src="x"], main script').count()).toBe(0);
    });
  });

  test('collegamento https con virgolette e spazi: l\'attributo href non si rompe', async ({ browser }) => {
    const id = await richiestaAccettata(browser);
    await come(browser, ACCOUNTS.banco, async (page) => {
      const r = await fissa(page, id, { date: fra(5), time: '11:00', mode: 'A_DISTANZA', videoLink: 'https://meet.example.org/a" onmouseover="document.title=\'pwn\'" x="' });
      expect([200, 302]).toContain(r.status());
    });
    await come(browser, ACCOUNTS.opt2, async (page) => {
      await page.goto(`/opt/assigned/${id}`);
      expect(await page.locator('main a[onmouseover]').count()).toBe(0);
      expect(await page.locator('main [onmouseover]').count()).toBe(0);
    });
  });
});

// ---------------------------------------------------------------------------------------------------------------
// Date al limite (ora di Roma)
// ---------------------------------------------------------------------------------------------------------------
/** Data e ora (HH:MM) di Roma a `minuti` minuti da adesso. */
function romaTra(minuti) {
  const parti = Object.fromEntries(new Intl.DateTimeFormat('en-GB', {
    timeZone: 'Europe/Rome', year: 'numeric', month: '2-digit', day: '2-digit', hour: '2-digit', minute: '2-digit', hourCycle: 'h23',
  }).formatToParts(new Date(Date.now() + minuti * 60000)).map((p) => [p.type, p.value]));
  return { date: `${parti.year}-${parti.month}-${parti.day}`, time: `${parti.hour}:${parti.minute}` };
}

test.describe('appuntamento: date al limite', () => {
  test('un minuto fa oggi è rifiutato con l\'errore sulla data; fra tre minuti è accettato e compare in agenda come oggi', async ({ browser }) => {
    const id = await richiestaAccettata(browser);
    await come(browser, ACCOUNTS.banco, async (page) => {
      const passato = await fissa(page, id, inPresenza(romaTra(-1)));
      expect(passato.status()).toBe(200);
      expect(await passato.text()).toContain('date-error');
      expect(await passato.text()).toContain('future');
      const ora = romaTra(3);
      const r = await postForgiato(page, `/banco/requests/${id}/appointment`, inPresenza(ora));
      expect(r.status()).toBe(302);
      await page.goto(`/banco/requests/${id}`);
      await expect(page.getByText('Appuntamento fissato.')).toBeVisible();
    });
    // Fra tre minuti può essere già "passato" solo se il test dura di più: l'agenda lo mette comunque nel giorno giusto.
    await come(browser, ACCOUNTS.opt2, async (page) => {
      await page.goto('/opt/appointments');
      const voce = page.locator('.agenda-item', { has: page.locator(`a[href="/opt/assigned/${id}"]`) });
      await expect(voce).toHaveCount(1);
      await expect(page.locator('.agenda-day', { has: voce }).locator('h3')).toContainText('oggi');
    });
  });

  test('mezzanotte di domani è nel giorno di domani, non in quello di oggi (e viceversa 23:59)', async ({ browser }) => {
    const a = await richiestaAccettata(browser);
    const b = await richiestaAccettata(browser);
    await come(browser, ACCOUNTS.banco, async (page) => {
      expect((await fissa(page, a, inPresenza({ date: fra(1), time: '00:00' }))).status()).toBe(302);
      expect((await fissa(page, b, inPresenza({ date: fra(1), time: '23:59' }))).status()).toBe(302);
    });
    await come(browser, ACCOUNTS.opt2, async (page) => {
      await page.goto('/opt/appointments');
      const giornoA = page.locator('.agenda-day', { has: page.locator(`a[href="/opt/assigned/${a}"]`) });
      const giornoB = page.locator('.agenda-day', { has: page.locator(`a[href="/opt/assigned/${b}"]`) });
      await expect(giornoA.locator('time').first()).toHaveAttribute('datetime', fra(1));
      await expect(giornoB.locator('time').first()).toHaveAttribute('datetime', fra(1));
      await expect(giornoA.locator('.agenda-item', { has: page.locator(`a[href="/opt/assigned/${a}"]`) }).locator('.agenda-time')).toHaveText('00:00');
      await expect(giornoB.locator('.agenda-item', { has: page.locator(`a[href="/opt/assigned/${b}"]`) }).locator('.agenda-time')).toHaveText('23:59');
      await expect(giornoA.locator('.agenda-today')).toHaveCount(0);
    });
  });

  test('ora inesistente del passaggio all\'ora legale e giorni inesistenti: errore sul campo, non una pagina d\'errore', async ({ browser }) => {
    const id = await richiestaAccettata(browser);
    await come(browser, ACCOUNTS.banco, async (page) => {
      const casi = [
        [{ date: '2027-03-28', time: '02:30' }, 'time-error'],
        [{ date: '2027-02-30', time: '10:00' }, 'date-error'],
        [{ date: fra(3), time: '24:00' }, 'time-error'],
        [{ date: fra(3), time: '10:61' }, 'time-error'],
        [{ date: '31/12/2030', time: '10:00' }, 'date-error'],
        [{ date: '0001-01-01', time: '10:00' }, 'date-error'],
      ];
      for (const [campi, errore] of casi) {
        const r = await fissa(page, id, inPresenza(campi));
        expect(r.status(), JSON.stringify(campi)).toBe(200);
        expect(await r.text(), JSON.stringify(campi)).toContain(errore);
      }
      // Nessun appuntamento è stato registrato dai tentativi.
      await page.goto(`/banco/requests/${id}`);
      await expect(page.getByText('Fissa l\'appuntamento')).toBeVisible();
    });
  });

  test('ora doppia del ritorno all\'ora solare (02:30 del 31 ottobre 2027): accettata e mostrata alle 02:30', async ({ browser }) => {
    const id = await richiestaAccettata(browser);
    await come(browser, ACCOUNTS.banco, async (page) => {
      expect((await fissa(page, id, inPresenza({ date: '2027-10-31', time: '02:30' }))).status()).toBe(302);
    });
    await come(browser, ACCOUNTS.opt2, async (page) => {
      await page.goto(`/opt/assigned/${id}`);
      const quando = page.locator('#appointment-title + dl time');
      await expect(quando).toContainText('02:30');
      await expect(quando).toContainText('31/10/2027');
    });
  });

  test('una data lontanissima forgiata non rompe l\'agenda di Beta né di Alpha', async ({ browser }) => {
    const id = await richiestaAccettata(browser);
    let esito;
    await come(browser, ACCOUNTS.banco, async (page) => {
      const r = await fissa(page, id, inPresenza({ date: '+99999-01-01', time: '10:00' }));
      esito = r.status();
      expect(esito, 'rifiutata con errore o accettata, mai 500').toBeLessThan(500);
    });
    for (const [utente, url] of [[ACCOUNTS.opt2, '/opt/appointments'], [ACCOUNTS.opt, '/opt/appointments'], [ACCOUNTS.opt2, `/opt/assigned/${id}`], [ACCOUNTS.opt, `/opt/requests/${id}`], [ACCOUNTS.banco, '/banco/requests']]) {
      await come(browser, utente, async (page) => {
        const r = await page.request.get(url);
        expect(r.status(), `${utente} ${url}`).toBeLessThan(500);
      });
    }
  });
});

test('una data con anno a più di quattro cifre (refuso nel selettore) è rifiutata come data non valida', async ({ browser }) => {
  test.fail(true, 'BUG: AppointmentForm.java:toDetails / ServiceRequest.requireFuture accettano qualsiasi data futura: anno +99999 viene salvato e finisce in agenda (e in <time datetime> non valido)');
  const id = await richiestaAccettata(browser);
  await come(browser, ACCOUNTS.banco, async (page) => {
    const r = await fissa(page, id, inPresenza({ date: '+99999-01-01', time: '10:00' }));
    expect(r.status()).toBe(200);
    expect(await r.text()).toContain('date-error');
  });
});

// ---------------------------------------------------------------------------------------------------------------
// Notifiche e contatori
// ---------------------------------------------------------------------------------------------------------------
/** Numero nel contatore del menu per il collegamento `href` (0 se il contatore non c'è). */
async function contatore(page, href) {
  const badge = page.locator(`nav a[href="${href}"] .badge`).first();
  if (await badge.count() === 0) { return 0; }
  return Number((await badge.textContent()).match(/\d+/)[0]);
}

test.describe('notifiche e contatori', () => {
  test('il contatore "da gestire" di Beta e del Banco coincide con le righe della pagina e scende dopo ogni risposta', async ({ browser }) => {
    const a = await richiestaProposta(browser);
    const b = await richiestaProposta(browser);
    await come(browser, ACCOUNTS.opt2, async (page) => {
      await page.goto('/opt/proposals');
      const righe = () => page.locator('form[action$="/accept"]').count();
      expect(await contatore(page, '/opt/proposals')).toBe(await righe());
      expect(await righe()).toBeGreaterThanOrEqual(2);
      await page.locator(`form[action*="/${a}/"][action$="/refuse"]`).getByRole('button', { name: 'Rifiuta' }).click();
      await page.getByRole('dialog').locator('.confirm-ok').click();
      await expect(page.getByText('Proposta rifiutata.')).toBeVisible();
      expect(await contatore(page, '/opt/proposals')).toBe(await righe());
      await page.locator(`form[action*="/${b}/"][action$="/accept"]`).getByRole('button', { name: 'Accetta' }).click();
      await page.getByRole('dialog').locator('.confirm-ok').click();
      await expect(page.getByText('Proposta accettata.')).toBeVisible();
      expect(await contatore(page, '/opt/proposals')).toBe(await righe());
    });
    await come(browser, ACCOUNTS.banco, async (page) => {
      // La richiesta accettata da Beta è ora "da fissare": contatore e righe coincidono, in ordine di accettazione.
      await page.goto('/banco/appointments');
      const righe = await page.locator('.agenda-list .agenda-item').count();
      expect(await contatore(page, '/banco/appointments')).toBe(righe);
      await expect(page.locator(`a[href="/banco/requests/${b}/appointment"]`)).toHaveCount(1);
      expect(righe).toBeGreaterThanOrEqual(1);
      expect((await fissa(page, b, inPresenza())).status()).toBe(302);
      await page.goto('/banco/appointments');
      expect(await contatore(page, '/banco/appointments')).toBe(await page.locator('.agenda-list .agenda-item').count());
      await expect(page.locator(`a[href="/banco/requests/${b}/appointment"]`)).toHaveCount(0);
    });
  });

  test('"da fissare" elenca le richieste dalla prima accettata', async ({ browser }) => {
    const prima = await richiestaAccettata(browser);
    const seconda = await richiestaAccettata(browser);
    await come(browser, ACCOUNTS.banco, async (page) => {
      await page.goto('/banco/appointments');
      const link = await page.locator('a[href$="/appointment"]').evaluateAll((e) => e.map((a) => a.getAttribute('href')));
      const posizione = (id) => link.indexOf(`/banco/requests/${id}/appointment`);
      expect(posizione(prima)).toBeGreaterThanOrEqual(0);
      expect(posizione(prima)).toBeLessThan(posizione(seconda));
    });
  });

  test('le notifiche di appuntamento: Alpha e Beta le vedono, il contatore scende, un\'altra OPT non le segna come viste', async ({ browser }) => {
    const id = await richiestaConAppuntamento(browser);
    const idNotifica = await come(browser, ACCOUNTS.opt, async (page) => {
      await page.goto('/opt/notifications');
      await expect(page.locator(`a[href="/opt/requests/${id}"]`).first()).toBeVisible();
      const nuove = await page.locator('.notices-bar p').innerText();
      const n = Number(nuove.match(/\d+/)?.[0] ?? (/Nessuna/.test(nuove) ? 0 : 1));
      expect(await contatore(page, '/opt/notifications')).toBe(n);
      const form = page.locator('form[action*="/appointments/"][action$="/seen"]').filter({ has: page.locator('button') });
      return (await form.first().getAttribute('action')).split('/').at(-2);
    });
    // Beta: la propria notifica porta alla pagina assegnata.
    await come(browser, ACCOUNTS.opt2, async (page) => {
      await page.goto('/opt/notifications');
      await expect(page.locator(`a[href="/opt/assigned/${id}"]`).first()).toBeVisible();
      await expect(page.locator(`a[href="/opt/requests/${id}"]`)).toHaveCount(0);
      // Segnare come vista una notifica di Alpha: 404, e per Alpha resta nuova.
      const r = await postForgiato(page, `/opt/notifications/appointments/${idNotifica}/seen`);
      expect(r.status()).toBe(404);
      const r2 = await postForgiato(page, `/opt/notifications/${id}/seen`);
      expect(r2.status()).toBe(404);
      const r3 = await postForgiato(page, '/opt/notifications/appointments/non-un-uuid/seen');
      expect(r3.status()).toBe(400);
    });
    await come(browser, ACCOUNTS.opt, async (page) => {
      await page.goto('/opt/notifications');
      await expect(page.locator(`form[action$="/appointments/${idNotifica}/seen"]`)).toHaveCount(1);
      await page.locator(`form[action$="/appointments/${idNotifica}/seen"] button`).click();
      await expect(page.locator(`form[action$="/appointments/${idNotifica}/seen"]`)).toHaveCount(0);
      const nuove = await page.locator('.notices-bar p').innerText();
      const n = Number(nuove.match(/\d+/)?.[0] ?? (/Nessuna/.test(nuove) ? 0 : 1));
      expect(await contatore(page, '/opt/notifications')).toBe(n);
    });
  });
});

// ---------------------------------------------------------------------------------------------------------------
// Il Centro PICUS risponde tramite il Banco
// ---------------------------------------------------------------------------------------------------------------
test.describe('Centro PICUS: accettazione registrata dal Banco', () => {
  test('data passata: errore e proposta ancora aperta; poi data valida: accettata con appuntamento e notifica ad Alpha', async ({ browser }) => {
    const id = await richiestaProposta(browser, CENTRO, { misura: SOSTEGNO });
    await come(browser, ACCOUNTS.banco, async (page) => {
      await page.goto(`/banco/requests/${id}`);
      const link = await page.locator(`a[href*="/banco/requests/${id}/accept?proposalId="]`).first().getAttribute('href');
      await page.goto(link);
      const passato = await postForgiato(page, link.split('?')[0] + '?' + link.split('?')[1], inPresenza({ date: fra(-2) }));
      expect(passato.status()).toBe(200);
      expect(await passato.text()).toContain('date-error');
      await page.goto(`/banco/requests/${id}`);
      await expect(page.locator('h1 .state')).toHaveText('In lavorazione');
      const ok = await postForgiato(page, link, inPresenza({ date: fra(7) }));
      expect(ok.status()).toBe(302);
      // Secondo invio con la stessa proposta (scheda vecchia): 409 voluto dal codice (BancoController.accept), nessun secondo appuntamento.
      const doppio = await postForgiato(page, link, inPresenza({ date: fra(8), place: 'Secondo luogo' }));
      expect(doppio.status()).toBe(409);
      await page.goto(`/banco/requests/${id}`);
      await expect(page.locator('h1 .state')).toHaveText('Accettata');
      await expect(page.getByText('Secondo luogo')).toHaveCount(0);
    });
    await come(browser, ACCOUNTS.opt, async (page) => {
      await page.goto('/opt/notifications');
      await expect(page.locator(`a[href="/opt/requests/${id}"]`).first()).toBeVisible();
      await page.goto('/opt/appointments?vista=richiesti');
      await expect(page.locator(`a[href="/opt/requests/${id}"]`)).toHaveCount(1);
    });
  });

  test('rifiuto del Centro registrato dal Banco: la richiesta torna proponibile e lo storico mostra il rifiuto', async ({ browser }) => {
    const id = await richiestaProposta(browser, CENTRO, { misura: SOSTEGNO });
    await come(browser, ACCOUNTS.banco, async (page) => {
      await page.goto(`/banco/requests/${id}`);
      const proposta = (await page.locator(`a[href*="/banco/requests/${id}/accept?proposalId="]`).first().getAttribute('href')).split('=').at(-1);
      const r = await postForgiato(page, `/banco/requests/${id}/provider-refusal`, { proposalId: proposta });
      expect(r.status()).toBe(302);
      await page.goto(`/banco/requests/${id}`);
      await expect(page.getByText('Rifiuto del candidato registrato.')).toBeVisible();
      // Il rifiuto ripetuto con la stessa proposta non passa.
      const di_nuovo = await postForgiato(page, `/banco/requests/${id}/provider-refusal`, { proposalId: proposta });
      expect(di_nuovo.status()).toBe(409);
      await proponi(page, id, OPERATORE);
    });
    await come(browser, ACCOUNTS.operatore, async (page) => {
      await page.goto('/operatore/proposals');
      await expect(page.locator(`form[action*="/${id}/"][action$="/accept"]`)).toHaveCount(1);
    });
  });
});

// ---------------------------------------------------------------------------------------------------------------
// Operatore pagato dal Banco: ciclo completo
// ---------------------------------------------------------------------------------------------------------------
test('Operatore pagato dal Banco: accetta, il Banco fissa, lo vede in agenda e nella pagina assegnata; Beta no', async ({ browser }) => {
  const id = await richiestaProposta(browser, OPERATORE, { misura: SOSTEGNO });
  await accetta(browser, id, ACCOUNTS.operatore);
  await come(browser, ACCOUNTS.operatore, async (page) => {
    await page.goto(`/operatore/assigned/${id}`);
    await expect(page.getByText('Appuntamento da fissare')).toBeVisible();
    await page.goto('/operatore/appointments');
    await expect(page.locator(`#da-fissa-titolo, #da-fissare-titolo`)).toBeVisible();
  });
  await come(browser, ACCOUNTS.banco, async (page) => {
    expect((await fissa(page, id, inPresenza({ place: 'Sede dell\'operatore' }))).status()).toBe(302);
  });
  await come(browser, ACCOUNTS.operatore, async (page) => {
    await page.goto(`/operatore/assigned/${id}`);
    await expect(page.getByText('Sede dell\'operatore')).toBeVisible();
    await page.goto('/operatore/appointments');
    await expect(page.locator(`a[href="/operatore/assigned/${id}"]`)).toHaveCount(1);
  });
  await come(browser, ACCOUNTS.opt2, async (page) => {
    await page.goto('/opt/appointments');
    await expect(page.locator(`a[href*="${id}"]`)).toHaveCount(0);
    const r = await page.request.get(`/opt/assigned/${id}`);
    expect(r.status()).toBe(404);
  });
});

// ---------------------------------------------------------------------------------------------------------------
// Storico
// ---------------------------------------------------------------------------------------------------------------
test.describe('storico delle proposte', () => {
  test('rifiuto e accettazione compaiono nello storico di Banco e di Beta; parametri strani non rompono la pagina', async ({ browser }) => {
    const rifiutata = await richiestaProposta(browser);
    const accettata = await richiestaProposta(browser);
    await come(browser, ACCOUNTS.opt2, async (page) => {
      await page.goto('/opt/proposals');
      await page.locator(`form[action*="/${rifiutata}/"][action$="/refuse"]`).getByRole('button', { name: 'Rifiuta' }).click();
      await page.getByRole('dialog').locator('.confirm-ok').click();
      await expect(page.getByText('Proposta rifiutata.')).toBeVisible();
      await page.locator(`form[action*="/${accettata}/"][action$="/accept"]`).getByRole('button', { name: 'Accetta' }).click();
      await page.getByRole('dialog').locator('.confirm-ok').click();
      await expect(page.getByText('Proposta accettata.')).toBeVisible();
      // La pagina non ha più le due righe in attesa.
      await expect(page.locator(`form[action*="/${rifiutata}/"], form[action*="/${accettata}/"]`)).toHaveCount(0);
    });
    for (const [utente, base] of [[ACCOUNTS.opt2, '/opt/history'], [ACCOUNTS.banco, '/banco/history']]) {
      await come(browser, utente, async (page) => {
        for (const query of ['', '?esito=accettate', '?esito=rifiutate', '?esito=%3Cscript%3E', '?pagina=-1', '?pagina=abc',
          '?pagina=99999999999999999999', '?pagina=1e3', '?pagina=0&pagina=2', '?esito=&pagina=']) {
          const r = await page.request.get(base + query);
          expect(r.status(), `${utente} ${base}${query}`).toBe(200);
        }
        await page.goto(base);
        await expect(page.locator('main')).toContainText(utente === ACCOUNTS.banco ? 'OPT Beta' : 'Rifiutata dal candidato');
        expect(await page.locator('main script').count()).toBe(0);
      });
    }
    await come(browser, ACCOUNTS.banco, async (page) => {
      const r = await page.request.get('/opt/history', { maxRedirects: 0 });
      expect(r.status()).toBe(403);
    });
  });
});

// ---------------------------------------------------------------------------------------------------------------
// Schermi stretti
// ---------------------------------------------------------------------------------------------------------------
for (const larghezza of [320, 375]) {
  test(`a ${larghezza}px proposte, agenda, richiesta assegnata e da fissare non scorrono in orizzontale (testi senza spazi)`, async ({ browser }) => {
    const lungo = 'N'.repeat(600);
    const id = await richiestaProposta(browser, BETA, { nota: lungo });
    // Proposta con nota lunghissima, ancora aperta.
    await come(browser, ACCOUNTS.opt2, async (page) => {
      await page.setViewportSize({ width: larghezza, height: 800 });
      await page.goto('/opt/proposals');
      await expectNoHorizontalScroll(page);
      // I pulsanti di risposta restano raggiungibili e di dimensione toccabile.
      const bottone = page.locator(`form[action*="/${id}/"][action$="/accept"] button`);
      await bottone.scrollIntoViewIfNeeded();
      const box = await bottone.boundingBox();
      expect(box.height).toBeGreaterThanOrEqual(24);
      await accettaDaPagina(page, id);
    });
    await come(browser, ACCOUNTS.banco, async (page) => {
      await page.setViewportSize({ width: larghezza, height: 800 });
      await page.goto('/banco/appointments');
      await expectNoHorizontalScroll(page);
      expect((await fissa(page, id, inPresenza({ place: 'L'.repeat(200), contactPerson: 'C'.repeat(120) }))).status()).toBe(302);
      await page.goto(`/banco/requests/${id}`);
      await expectNoHorizontalScroll(page);
    });
    await come(browser, ACCOUNTS.opt2, async (page) => {
      await page.setViewportSize({ width: larghezza, height: 800 });
      for (const url of [`/opt/assigned/${id}`, '/opt/appointments', '/opt/notifications', '/opt/history']) {
        await page.goto(url);
        await expectNoHorizontalScroll(page);
      }
    });
    await come(browser, ACCOUNTS.opt, async (page) => {
      await page.setViewportSize({ width: larghezza, height: 800 });
      // Le notifiche di Alpha raccolgono le motivazioni lunghe degli altri test (bug a parte): qui non si controllano.
      for (const url of [`/opt/requests/${id}`, '/opt/appointments']) {
        await page.goto(url);
        await expectNoHorizontalScroll(page);
      }
    });
  });
}

/** Accetta dalla pagina proposte già aperta. */
async function accettaDaPagina(page, id) {
  await page.locator(`form[action*="/${id}/"][action$="/accept"]`).getByRole('button', { name: 'Accetta' }).click();
  await page.getByRole('dialog').locator('.confirm-ok').click();
  await expect(page.getByText('Proposta accettata.')).toBeVisible();
}
