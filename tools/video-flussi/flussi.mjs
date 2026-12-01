// Video dei flussi d'uso di PICUS, registrati dall'app vera (vedi registratore.mjs).
// Uso: node tools/video-flussi/flussi.mjs <desktop|telefono> <cartella> [numero-flusso ...] (vedi README.md)
// L'app deve essere appena avviata (dati demo puliti): i flussi girano in ordine e alcuni usano i dati dei precedenti.
import { mkdirSync, writeFileSync } from 'node:fs';
import { join } from 'node:path';
import { apri, registra, chiudi, azioni, sleep } from './registratore.mjs';

const [formato = 'desktop', cartella = 'video', ...solo] = process.argv.slice(2);
const dir = join(cartella, formato);
mkdirSync(dir, { recursive: true });

/**
 * Voce del menu, come la sceglierebbe una persona: sul desktop il menu laterale, sul telefono la barra in basso o,
 * per le voci che non ci stanno, «Altro». Solo se nessuna delle due è visibile si apre l'indirizzo.
 */
async function menu(a, etichetta, path) {
    const dove = await a.page(`(() => { const vis = (e) => e.getClientRects().length > 0 && e.getBoundingClientRect().width > 0;
        if ([...document.querySelectorAll('nav.side .nav-link, nav.tabbar > a')].some((e) => vis(e) && e.getAttribute('href') === ${JSON.stringify(path)})) return 'diretto';
        const altro = document.querySelector('details.tab-more > summary'); return altro && vis(altro) ? 'altro' : 'indirizzo'; })()`);
    if (dove === 'diretto') {
        await a.clicNaviga(`nav.side a[href="${path}"], nav.tabbar > a[href="${path}"]`);
    } else if (dove === 'altro') {
        await a.clic('details.tab-more > summary', { attesa: 900 });
        await a.clicNaviga(`.more-panel a[href="${path}"]`);
    } else {
        await a.vai(path);
    }
}
const conferma = (a, testo) => a.clicNaviga(`dialog[open] .confirm-ok`, { attesa: 1300 }).catch(() => a.clicNaviga(testo, { ultimo: true }));

const FLUSSI = [
    ['01-benvenuto-e-accesso', 'Pagina di benvenuto pubblica e accesso di un\'OPT', async (a) => {
        await a.vai('/'); await a.pausa(3200);
        await a.scorri(1100, 8); await a.pausa(800);
        await a.scorri(1100, 8);
        await a.clic('Possiamo scrivere il nome della persona che aiutiamo?'); await a.pausa(1500);
        await a.inCima(); await a.pausa(600);
        await a.clicNaviga('Accedi a PICUS');
        await a.scrivi('#username', 'operatore-opt', { ritmo: 40 });
        await a.scrivi('#password', 'picus-demo', { ritmo: 40 });
        await a.clicNaviga('button[type=submit]', { attesa: 1800 });
        await a.scorri(500); await a.pausa(1200);
    }, null],
    ['02-opt-nuova-richiesta', 'L\'OPT segnala un bisogno al Banco e segue la richiesta', async (a) => {
        await menu(a, 'Nuova', '/opt/requests/new');
        await a.scegli('#measureId', 'Sostegno scolastico');
        await a.scegli('#recipientType', 'SINGOLO');
        await a.scrivi('#note', 'Ragazzo delle medie in difficoltà con matematica, serve un aiuto nel pomeriggio due volte a settimana.', { ritmo: 28 });
        await a.clicNaviga('Invia al Banco', { attesa: 1800 });
        await a.scorri(400); await a.pausa(1000);
        await menu(a, 'Richieste', '/opt/requests');
        await a.scrivi('.list-search input', 'scolastico'); await a.pausa(1200);
        await a.clic('main table a[href^="/opt/requests/"]', { attesa: 2200 });
        await a.scorriIn('.drawer-body', 400, 5); await a.pausa(800);
        await a.clic('.drawer [data-close]', { attesa: 1000 });
    }, 'operatore-opt'],
    ['03-banco-presa-in-carico-e-proposta', 'Il Banco prende in carico la prima richiesta della coda e la propone a un erogatore', async (a) => {
        await a.pausa(1500); await a.scorri(500); await a.inCima();
        await menu(a, 'Coda', '/banco/requests');
        await a.pausa(1000);
        // La prima richiesta della coda si apre nel pannello laterale; da lì si prende in carico e si passa al dettaglio.
        await a.clic('main tr:has(form[action$="/take-charge"]) a[href^="/banco/requests/"]', { attesa: 2200 });
        await a.scorriIn('.drawer-body', 300, 4);
        await a.clic('Prendi in carico', { dentro: '.drawer-body' });
        await conferma(a, 'Prendi in carico');
        await a.scorri(600, 7);
        await a.clic('Registra proposta');
        await conferma(a, 'Registra proposta');
        await a.pausa(1500); await a.scorri(400);
    }, 'operatore-banco'],
    ['04-erogatore-risponde-alla-proposta', 'L\'operatore pagato dal Banco accetta una proposta ricevuta', async (a) => {
        await a.pausa(1200);
        await menu(a, 'Proposte', '/operatore/proposals');
        await a.pausa(1200);
        await a.clic('Accetta');
        await conferma(a, 'Accetta');
        await a.pausa(1200);
        await menu(a, 'Storico', '/operatore/history'); await a.scorri(400);
    }, 'operatore-pagato-dal-banco'],
    ['05-opt-notifiche-degli-esiti', 'L\'OPT legge gli esiti, apre una richiesta e segna le notifiche come viste', async (a) => {
        await a.clicNaviga('a.notices', { attesa: 1400 });
        await a.scorri(600); await a.inCima();
        // «Visualizza la richiesta» apre il pannello; Esc lo chiude e si resta sulle notifiche.
        await a.clic('Visualizza la richiesta', { attesa: 2200 });
        await a.scorriIn('.drawer-body', 400, 5); await a.pausa(800);
        await a.tasto('Escape', 'Escape', 27);
        await a.clic('Segna tutte come viste', { attesa: 1600 });
        await a.pausa(1200);
    }, 'operatore-opt'],
    ['06-banco-scrive-una-comunicazione', 'Il Banco sceglie i destinatari, scrive con il testo formattato e invia', async (a) => {
        await menu(a, 'Invia', '/banco/communications');
        await a.clic('Tutte le OPT', { attesa: 900 });
        await a.scrivi('fieldset[data-choice="TUTTE_LE_OPT"] .list-search input', 'pozzuoli'); await a.pausa(900);
        await a.clic('fieldset[data-choice="TUTTE_LE_OPT"] tbody input[type=checkbox]', { attesa: 900 });
        await a.scrivi('#title', 'Raccolta alimentare di Natale', { ritmo: 35 });
        await a.clic('.rte-bar [aria-label="Grassetto"]', { attesa: 300 });
        await a.scrivi('.rte [contenteditable], [contenteditable=true]', 'Ritiro dei pacchi dal 15 al 20 dicembre.', { ritmo: 30 });
        await a.clic('.rte-bar [aria-label="Grassetto"]', { attesa: 300 });
        await a.page(`document.execCommand('insertParagraph')`);
        await a.scrivi('[contenteditable=true]', 'Portate l\'elenco dei nuclei seguiti, senza nomi.', { ritmo: 30 });
        await a.scorri(500);
        await a.clic('Invia la comunicazione');
        await conferma(a, 'Invia');
        await a.pausa(1500);
        await a.clicNaviga('main table a[href^="/banco/communications/"]', { attesa: 1600 }).catch(() => {});
        await a.scorri(700, 7);
    }, 'operatore-banco'],
    ['07-opt-legge-e-conferma', 'L\'OPT apre la comunicazione e conferma la lettura', async (a) => {
        await menu(a, 'Avvisi', '/communications');
        await a.pausa(1200);
        await a.clicNaviga('main form button[type=submit]', { attesa: 1500 });
        await a.scorri(500);
        await a.clicNaviga('Confermo di aver letto', { attesa: 1600 });
        await a.pausa(1200);
    }, 'operatore-opt'],
    ['08-opt-dati-quantitativi', 'L\'OPT compila i dati quantitativi del trimestre e salva la bozza', async (a) => {
        await menu(a, 'Dati', '/opt/reporting/section-one');
        await a.scorri(400);
        const campi = await a.page(`[...document.querySelectorAll('.reporting-grid input[type=number]')].slice(0, 4).map((e) => e.name)`);
        for (const [i, n] of campi.entries()) { await a.page(`(() => { const e = document.getElementsByName(${JSON.stringify(n)})[0]; e.select && e.select(); })()`); await a.scrivi(`[name="${n}"]`, String([12, 9, 5, 7][i]), { ritmo: 120 }); }
        await a.scorri(500);
        await a.clicNaviga('Salva bozza', { attesa: 1600 });
        await a.pausa(1000);
        await a.pausa(600);
    }, 'operatore-opt'],
    ['09-operatore-scheda-trimestrale', 'L\'operatore pagato dal Banco compila la scheda trimestrale', async (a) => {
        await menu(a, 'Scheda', '/operatore/reporting/sheet');
        await a.scorri(500);
        for (const [q, v] of [['#hoursWorked', '96'], ['#assistedHouseholdsCount', '14'], ['#totalBeneficiariesCount', '31'], ['#directAccessCount', '4']]) {
            await a.page(`(() => { const e = document.querySelector('${q}'); if (e) e.value = ''; })()`);
            await a.scrivi(q, v, { ritmo: 110 }).catch(() => {});
        }
        await a.scorri(600);
        await a.clicNaviga('Salva bozza', { attesa: 1600 }).catch(() => {});
        await a.scorri(400);
    }, 'operatore-pagato-dal-banco'],
    ['10-banco-rendicontazione', 'Il Banco sollecita le schede mancanti, controlla i dati delle OPT e il riepilogo per il portale', async (a) => {
        // Dalla Scrivania «Prepara il sollecito» apre il trimestre chiuso con le schede da sollecitare.
        await a.pausa(800);
        if (await a.page(`!!document.querySelector('a[href="/banco/reporting/sheets/da-sollecitare"]')`)) {
            await a.clicNaviga('Prepara il sollecito', { attesa: 1500 });
        } else {
            await menu(a, 'Schede', '/banco/reporting/sheets');
        }
        await a.scorri(700, 7); await a.pausa(800); await a.inCima();
        await menu(a, 'Dati quantitativi OPT', '/banco/reporting/section-one'); await a.scorri(700, 7); await a.inCima();
        await menu(a, 'Riepilogo', '/banco/reporting/summary'); await a.scorri(1200, 10);
    }, 'operatore-banco'],
    ['11-banco-rete-e-catalogo', 'Il Banco guarda la mappa dell\'offerta, gli operatori e il catalogo', async (a) => {
        await menu(a, 'Mappa', '/banco/offered-measures');
        await a.pausa(1500);
        await a.clic('.mappa a[href*="comune"], .mappa a[href]', { attesa: 1800 }).catch(() => {});
        await a.scorri(700, 7); await a.inCima();
        await menu(a, 'Operatori', '/banco/operators'); await a.scorri(400);
        await menu(a, 'Catalogo', '/banco/catalog'); await a.scorri(500); await a.inCima();
        await a.clicNaviga('Aggiungi misura');
        await a.scrivi('#name', 'Supporto digitale', { ritmo: 40 });
        await a.scorri(300);
        await a.pausa(1000);
    }, 'operatore-banco'],
    ['12-opt-misure-offerte', 'L\'OPT guarda le misure che offre alla rete', async (a) => {
        await menu(a, 'Misure', '/opt/measures');
        await a.scorri(500); await a.inCima();
        await a.clicNaviga('main table a, main a[href^="/opt/measures/"]', { attesa: 1500 }).catch(() => {});
        await a.scorri(500);
    }, 'operatore-opt'],
    ['13-storico-del-banco', 'Il Banco consulta lo storico delle proposte con i filtri', async (a) => {
        await menu(a, 'Storico', '/banco/history');
        await a.scorri(600); await a.inCima();
        await a.scegli('select[name=esito]', 'ACCETTATA').catch(() => {});
        await a.clicNaviga('Filtra', { attesa: 1200 }).catch(() => {});
        await a.scorri(500);
    }, 'operatore-banco'],
    ['14-amministratore-nuovo-account', 'L\'amministrazione crea l\'account di una nuova OPT', async (a) => {
        await menu(a, 'OPT', '/admin/accounts/new-opt');
        await a.scrivi('#name', 'Parrocchia San Gennaro (prova)', { ritmo: 30 });
        await a.page(`[...document.querySelectorAll('main select')].forEach((s) => { if (!s.value && s.options.length > 1) { s.selectedIndex = 1; s.dispatchEvent(new Event('change', { bubbles: true })); } })`);
        await a.scrivi('#address', 'Via del Duomo 1, Napoli', { ritmo: 30 });
        await a.scrivi('#taxCode', '80012345678', { ritmo: 60 });
        await a.scrivi('#contactPerson', 'Referente di prova', { ritmo: 30 });
        await a.scrivi('#username', 'parrocchia-san-gennaro', { ritmo: 30 });
        await a.scrivi('#email', 'prova@picus.example', { ritmo: 30 });
        await a.scrivi('#initialPassword', 'Prova-picus-2026', { ritmo: 30 });
        await a.scrivi('#confirmPassword', 'Prova-picus-2026', { ritmo: 30 });
        await a.clicNaviga('Crea account', { attesa: 1800 });
        await a.scorri(500);
        await menu(a, 'Importa', '/admin/accounts/import'); await a.scorri(400);
    }, 'amministratore-account'],
];

const esiti = [];
for (const [nome, descrizione, flusso, utente] of FLUSSI) {
    if (solo.length && !solo.some((n) => nome.startsWith(n))) continue;
    const s = await apri(formato);
    const a = azioni(s);
    let r; const t0 = Date.now();
    try {
        // L'accesso si fa prima di registrare (tranne nel flusso dedicato): il video parte dalla prima schermata utile.
        if (utente) { await a.accedi(utente); }
        else { await a.vai('/'); }
        if (utente) { await a.pausa(300); }
        r = await registra(s, join(dir, nome));
        if (!utente) { await a.vai('/'); }
        await a.pausa(800);
        await flusso(a);
        await a.pausa(1200);
        await r.fine();
        esiti.push({ nome, descrizione, file: r.file, secondi: Math.round((Date.now() - t0) / 1000), esito: 'ok' });
        console.log('ok', nome);
    } catch (e) {
        if (r) { try { await r.fine(); } catch {} }
        const { data } = await s.p.send('Page.captureScreenshot', { format: 'jpeg', quality: 70 }).catch(() => ({}));
        if (data) writeFileSync(join(dir, nome + '-ERRORE.jpg'), Buffer.from(data, 'base64'));
        esiti.push({ nome, descrizione, file: r && r.file, esito: 'errore: ' + e.message });
        console.log('ERRORE', nome, e.message);
    }
    await chiudi(s);
    await sleep(500);
}
writeFileSync(join(dir, 'esiti.json'), JSON.stringify(esiti, null, 2));
