// Screenshot dei mockup per il gruppo. Uso, dalla radice del repository, con i mockup serviti su :8090:
//   jwebserver -p 8090 -d <percorso assoluto di mockups>
//   node mockups/tools/screenshot.mjs
// Avvia Chrome senza finestra con un profilo temporaneo (non tocca il browser personale) e lo guida via DevTools Protocol.
import { spawn } from 'node:child_process';
import { mkdirSync, writeFileSync, rmSync } from 'node:fs';
import { tmpdir } from 'node:os';
import { dirname, join } from 'node:path';
import { fileURLToPath } from 'node:url';

const BASE = 'http://localhost:8090';
const OUT = join(dirname(fileURLToPath(import.meta.url)), '..', 'screenshot');
const CHROME = process.env.CHROME || 'C:/Program Files/Google/Chrome/Application/chrome.exe';
const PORT = 9333;
const sleep = (ms) => new Promise((r) => setTimeout(r, ms));

const DESKTOP = { width: 1440, height: 900, deviceScaleFactor: 1.5, mobile: false };
const PHONE = { width: 390, height: 844, deviceScaleFactor: 2, mobile: true };

// Script eseguiti nella pagina prima dello scatto, per mostrare gli stati interessanti.
const click = (sel) => `document.querySelector(${JSON.stringify(sel)}).click();`;
const wait = (ms) => `await new Promise(r => setTimeout(r, ${ms}));`;
const setValue = (sel, value, event = 'input') =>
    `{ const el = document.querySelector(${JSON.stringify(sel)}); el.value = ${JSON.stringify(value)}; el.dispatchEvent(new Event('${event}', { bubbles: true })); }`;
const mapClick = (code) => `document.querySelector('#mappa a[data-comune="${code}"]').dispatchEvent(new MouseEvent('click', { bubbles: true, cancelable: true }));`;
const RICH = "{ const b = document.getElementById('body'); b.innerHTML = '<h3>Raccolta alimentare di dicembre</h3><p>Sabato <b>6 dicembre</b> il centro di raccolta di Napoli resta aperto <span style=\"color: rgb(168, 78, 0);\">dalle 8 alle 18</span>.</p><ul><li>Portate le <i>bolle di consegna</i> firmate</li><li>Parcheggio nel cortile interno</li></ul><p>Per dubbi scrivete a <a href=\"https://bancoalimentare.example\">questo indirizzo</a>.</p>'; b.dispatchEvent(new Event('input', { bubbles: true })); }";

const SHOTS = [
    // [cartella, file, pagina, didascalia, script, solo-viewport]
    ['comune', '00-benvenuto', 'benvenuto.html', 'Pagina di benvenuto pubblica: mappa viva della Campania e invito ad accedere', wait(4200), true],
    ['comune', '00b-benvenuto-intera', 'benvenuto.html', 'Pagina di benvenuto intera: perché esiste, come funziona, numeri, ruoli, principi, domande', wait(1500) + "document.querySelectorAll('[data-reveal],.principle').forEach(e => e.classList.add('in')); document.querySelectorAll('[data-count]').forEach(e => e.textContent = e.dataset.count);" + wait(1600)],
    ['comune', '00c-benvenuto-come-funziona', 'benvenuto.html', 'Come funziona: la scheda cambia stato mentre si scorre (qui: accettata)', "document.querySelector('[data-step=\"3\"]').scrollIntoView({block: 'center'});" + wait(1800) + "document.querySelectorAll('[data-reveal]').forEach(e => e.classList.add('in'));" + wait(900), true],
    ['comune', '01-indice', 'index.html', 'Indice dei mockup'],
    ['comune', '02-accesso', 'login.html', 'Accesso unico: l’area si sceglie dal ruolo dell’account'],
    ['comune', '03-accesso-errore', 'login.html', 'Errore di accesso che guida al recupero della password',
        setValue('#user', 'parrocchia-santa-lucia') + click('#login-form button[type=submit]') + wait(500)],

    ['banco', '01-scrivania', 'banco/index.html', 'Scrivania del Banco: numeri del giorno, prossima in coda, attività'],
    ['banco', '02-coda-richieste', 'banco/richieste.html', 'Coda richieste: filtri per stato, ricerca, ordinamento per colonna'],
    ['banco', '03-coda-ordinata-e-filtrata', 'banco/richieste.html', 'Coda ordinata per attesa (↓) e filtrata con la ricerca «napoli»',
        click('th[data-sort-key=attesa] .sort-btn') + click('th[data-sort-key=attesa] .sort-btn') + setValue('.list-tools[data-for="#requests"] input', 'napoli') + wait(700)],
    ['banco', '04-coda-dettaglio', 'banco/richieste.html', 'Dettaglio in pannello laterale: avanzamento, nota, candidati nell’ordine suggerito (US-08b)',
        click('tr[data-ref="R-00117"]') + wait(900) + `document.querySelector('.drawer details').open = true;` + wait(300), true],
    ['banco', '05-mappa-campania', 'banco/offerta.html', 'Offerta delle OPT: mappa dei 550 comuni con filtri e riepilogo per provincia', wait(800)],
    ['banco', '06-mappa-provincia', 'banco/offerta.html', 'Zoom sulla provincia di Napoli, comuni dal più servito',
        click('[data-provincia-go="063"]') + wait(1200)],
    ['banco', '07-mappa-comune', 'banco/offerta.html', 'Comune scelto (Pozzuoli): zoom, OPT, misure e fasce settimanali',
        mapClick('063060') + wait(1300), true],
    ['banco', '08-mappa-filtro-misura', 'banco/offerta.html', 'Filtro per misura: la mappa colora solo chi offre «Sostegno scolastico»',
        setValue('#misura', 'Sostegno scolastico', 'change') + wait(1000)],
    ['banco', '09-comunicazioni-scrivi', 'banco/comunicazioni.html', 'Scrivi: prima i destinatari (una lista con un’esclusione), poi il testo formattato',        click('input[name=audience][value=group]') + wait(200) + click('#pick-list label:nth-child(3) input')        + setValue('#subject', 'Raccolta alimentare di dicembre') + RICH + wait(400)],    ['banco', '10-comunicazioni-editor', 'banco/comunicazioni.html', 'Editor del testo: titoli, grassetto, corsivo, colori leggibili, elenchi, collegamenti',        setValue('#subject', 'Raccolta alimentare di dicembre') + RICH + "document.getElementById('s2-title').scrollIntoView();" + wait(500), true],    ['banco', '10b-comunicazioni-conferma', 'banco/comunicazioni.html', 'Conferma prima dell’invio, con l’anteprima del testo formattato',        click('input[name=audience][value=group]') + wait(200) + setValue('#subject', 'Raccolta alimentare di dicembre') + RICH        + click('#composer button[type=submit]') + wait(900), true],    ['banco', '10c-comunicazioni-inviate', 'banco/inviate.html', 'Inviate: storico con stato di lettura, filtri per tipologia e lettura incompleta'],
    ['banco', '11-liste-destinatari', 'banco/gruppi.html', 'Liste di destinatari (oggi «Gruppi destinatari»): terza scheda delle comunicazioni'],
    ['banco', '12-lista-form', 'banco/gruppo.html', 'Nuova lista: per tipologia o scelta a mano, con anteprima dei membri', click('input[name=how][value=hand]') + wait(200) + click('#pick label:nth-child(2) input') + click('#pick label:nth-child(4) input') + wait(300)],
    ['banco', '13-schede-sollecito', 'banco/schede.html', 'Schede trimestrali (US-18): stato per operatore, totali e sollecito a chi non ha inviato', wait(600)],
    ['banco', '14-sollecito-precompilato', 'banco/comunicazioni.html?sollecito=2026-Q4&chi=ar,md', 'Il sollecito apre il form già pronto: operatori scelti spuntati, testo con trimestre e scadenza', wait(400)],
    ['banco', '15-stato-di-lettura', 'banco/comunicazione.html', 'Stato di lettura (US-14, QS-09): percentuale, chi non ha confermato, registro'],
    ['banco', '16-riepilogo-portale', 'banco/riepilogo.html', 'Riepilogo per il portale ministeriale (US-17): tre sezioni e CSV'],
    ['banco', '17-sezione-1-opt', 'banco/sezione-1.html', 'Persone raggiunte dalle OPT: chi ha consegnato e totali per categoria'],
    ['banco', '18-catalogo', 'banco/catalogo.html', 'Catalogo misure (QS-08): nuova misura da una finestra, disattivazione al posto della cancellazione', click('#add') + setValue('#m-name', 'Orientamento al lavoro') + wait(500), true],
    ['banco', '19-operatori', 'banco/operatori.html', 'Schede operatore (US-06): comuni coperti e misure erogabili'],
    ['banco', '20-storico', 'banco/storico.html', 'Storico delle richieste chiuse, 25 per pagina'],
    ['banco', '23-storico-pagina-inesistente', 'banco/storico.html?pagina=40', 'Pagina dello storico che non esiste: nessun errore, «Prima pagina» (PR #177)'],
    ['banco', '21-richieste-chiuse', 'banco/chiuse.html', 'Richieste accettate (#189): 50 per pagina dalla più recente, con Più recenti / Meno recenti'],
    ['banco', '04b-presa-in-carico', 'banco/richieste.html', 'Richiesta più vecchia della coda: si può prendere in carico (coda equa)', click('tr[data-ref="R-00118"]') + wait(900), true],
    ['banco', '04c-proposta-in-attesa', 'banco/richieste.html', 'Proposta in attesa: il Banco registra la risposta di chi non ha un account, storico delle proposte', click('tr[data-ref="R-00115"]') + wait(900), true],
    ['banco', '22-candidati-mappa', 'banco/richieste.html', 'Mappa dei candidati (#190): zoom sul comune del candidato scelto (Pozzuoli)',
        click('tr[data-ref="R-00118"]') + wait(900) + click('#candidates label:nth-child(3) input') + wait(300) + "document.getElementById('cand-map').scrollIntoView({block: 'end'});" + wait(1000), true],

    ['opt', '01-home', 'opt/index.html', 'Home dell’OPT: richieste in corso e comunicazioni del Banco'],
    ['opt', '02-nuova-richiesta-misura', 'opt/nuova-richiesta.html', 'Nuova richiesta, passo 1: misure a schede con ricerca',
        click('input[value="Sostegno scolastico"]') + wait(300)],
    ['opt', '03-nuova-richiesta-privacy', 'opt/nuova-richiesta.html', 'Passo 2: il controllo blocca un codice fiscale nella nota',
        click('input[value="Sostegno scolastico"]') + click('#next-1') + wait(700) + setValue('#note', 'Aiuto con i compiti per RSSMRA80A01F839X') + wait(300)],
    ['opt', '04-nuova-richiesta-riepilogo', 'opt/nuova-richiesta.html', 'Passo 3: riepilogo e cosa succede dopo',
        click('input[value="Sostegno scolastico"]') + click('#next-1') + wait(600)
        + setValue('#note', 'Due ragazzi delle medie hanno bisogno di aiuto con matematica, due pomeriggi a settimana.') + click('#next-2') + wait(800)],
    ['opt', '05-nuova-richiesta-inviata', 'opt/nuova-richiesta.html', 'Richiesta inviata',
        click('input[value="Sostegno scolastico"]') + click('#next-1') + wait(500) + click('#next-2') + wait(500) + click('#send') + wait(1400)],
    ['opt', '06-le-mie-richieste', 'opt/richieste.html', 'Le mie richieste: stato e prossimo passo di ogni pratica'],
    ['opt', '06b-dettaglio-richiesta', 'opt/richieste.html', 'Dettaglio della richiesta in un pannello, come per il Banco: erogatore che ha accettato e passaggi', click('[data-ref="R-00112"]') + wait(900), true],
    ['opt', '07-comunicazioni', 'opt/comunicazioni.html', 'Comunicazioni dal Banco: non lette, promemoria con scadenza, conferma di lettura'],
    ['opt', '08-proposte', 'opt/proposte.html', 'Proposte ricevute: accetta o rifiuta, con conferma'],
    ['opt', '09-misure', 'opt/misure.html', 'Misure e capacità (US-05): fasce orarie per misura', `document.querySelector('details').open = true;` + wait(300)],
    ['opt', '10-sezione-1', 'opt/sezione-1.html', 'Persone raggiunte (US-21): griglia con totali e salvataggio della bozza'],
    ['opt', '11-notifiche', 'opt/notifiche.html', 'Notifiche dei cambi di stato'],
    ['opt', '12-storico', 'opt/storico.html', 'Storico: richieste fatte e proposte ricevute'],

    ['operatore', '01-home', 'operatore/index.html', 'La mia area dell’operatore: proposte, scheda, comunicazioni'],
    ['operatore', '02-scheda', 'operatore/scheda.html', 'Scheda trimestrale (US-15, QS-04): sei sezioni con avanzamento, salvataggio, firma', wait(400)],
    ['operatore', '03-scheda-firma', 'operatore/scheda.html', 'Firma e invio con riepilogo', click('#f-ok') + setValue('#f-firma', 'Luca Esposito') + `document.getElementById('sheet').requestSubmit();` + wait(900), true],
    ['operatore', '04-comunicazioni', 'operatore/comunicazioni.html', 'Il sollecito ricevuto, con il collegamento alla scheda', `document.querySelector('details').open = true;` + wait(300)],
    ['operatore', '05-proposte', 'operatore/proposte.html', 'Proposte ricevute dall2019operatore'],

    ['admin', '01-account', 'admin/index.html', 'Account e accessi (QS-02): filtri per ruolo, revoca con conferma'],
    ['admin', '02-nuovo-account', 'admin/nuovo-account.html', 'Nuovo account con regole della password in vista'],
    ['admin', '03-registro', 'admin/registro.html', 'Registro delle modifiche: chi, cosa, quando (anteprima di US-35)'],
    ['admin', '04-importa-csv', 'admin/importa.html', 'Import account da CSV (US-19): esito con le righe scartate e il motivo',
        click('#sample') + click('#go') + wait(1200)],
    ['admin', '05-menu-account', 'admin/index.html', 'Menu account: cambia password ed esci', click('#me-btn') + wait(400), true],
    ['comune', '06-cambio-password', 'cambia-password.html?primo', 'Cambio password obbligatorio al primo accesso, con le regole in vista',
        setValue('#cur', 'provvisoria') + setValue('#p1', 'una frase lunga e sicura') + wait(300)],
    ['comune', '04-recupero-password', 'recupero-password.html', 'Recupero password: stesso messaggio per ogni email'],
    ['comune', '05-revisione', 'revisione.html', 'Revisione di fattibilità e quality scenarios'],
];

const PHONE_SHOTS = [
    ['comune', '00-benvenuto', 'benvenuto.html', 'Benvenuto su telefono', wait(4200), true],
    ['comune', '00b-benvenuto-intera', 'benvenuto.html', 'Benvenuto su telefono, pagina intera', wait(1500) + "document.querySelectorAll('[data-reveal],.principle').forEach(e => e.classList.add('in')); document.querySelectorAll('[data-count]').forEach(e => e.textContent = e.dataset.count);" + wait(1600)],
    ['comune', '02-accesso', 'login.html', 'Accesso su telefono'],
    ['opt', '01-home', 'opt/index.html', 'Home dell’OPT su telefono, con la barra in basso'],
    ['opt', '02-nuova-richiesta-misura', 'opt/nuova-richiesta.html', 'Nuova richiesta su telefono', click('input[value="Sostegno scolastico"]') + wait(300)],
    ['opt', '06-le-mie-richieste', 'opt/richieste.html', 'Le mie richieste su telefono'],
    ['opt', '06b-dettaglio-richiesta', 'opt/richieste.html', 'Dettaglio della richiesta su telefono', click('[data-ref="R-00115"]') + wait(900), true],
    ['banco', '09-comunicazioni-scrivi', 'banco/comunicazioni.html', 'Comunicazioni su telefono: schede a pillola, destinatari prima del testo'],
    ['opt', '07-comunicazioni', 'opt/comunicazioni.html', 'Comunicazioni su telefono'],
    ['banco', '01-scrivania', 'banco/index.html', 'Scrivania del Banco su telefono'],
    ['banco', '02-coda-richieste', 'banco/richieste.html', 'Coda su telefono: la barra «Ordina» sostituisce le intestazioni'],
    ['banco', '07-mappa-comune', 'banco/offerta.html', 'Mappa su telefono, comune scelto', mapClick('063060') + wait(1400)],
    ['banco', '13-schede-sollecito', 'banco/schede.html', 'Schede e sollecito su telefono', wait(600)],
    ['opt', '10-sezione-1', 'opt/sezione-1.html', 'Persone raggiunte su telefono: la griglia scorre dentro il suo riquadro'],
    ['operatore', '01-home', 'operatore/index.html', 'Area operatore su telefono'],
    ['operatore', '02-scheda', 'operatore/scheda.html', 'Scheda trimestrale su telefono: sezioni in alto, barra di salvataggio in basso'],
    ['admin', '01-account', 'admin/index.html', 'Account su telefono'],
    ['admin', '04-importa-csv', 'admin/importa.html', 'Import da CSV su telefono', click('#sample') + click('#go') + wait(1200)],
    ['banco', '21-richieste-chiuse', 'banco/chiuse.html', 'Richieste chiuse su telefono'],
    ['opt', '13-menu-account', 'opt/index.html', 'Menu account su telefono: cambia password ed esci', click('#me-btn') + wait(400), true],
];

// --- DevTools Protocol minimo ---
function connect(url) {
    const ws = new WebSocket(url);
    let id = 0;
    const pending = new Map();
    const listeners = [];
    ws.onmessage = (m) => {
        const msg = JSON.parse(m.data);
        if (msg.id && pending.has(msg.id)) { const { resolve, reject } = pending.get(msg.id); pending.delete(msg.id); msg.error ? reject(new Error(msg.error.message)) : resolve(msg.result); }
        else if (msg.method) { listeners.forEach((l) => l(msg)); }
    };
    const send = (method, params = {}) => new Promise((resolve, reject) => { pending.set(++id, { resolve, reject }); ws.send(JSON.stringify({ id, method, params })); });
    const once = (method) => new Promise((resolve) => { const l = (msg) => { if (msg.method === method) { listeners.splice(listeners.indexOf(l), 1); resolve(msg.params); } }; listeners.push(l); });
    return new Promise((resolve) => { ws.onopen = () => resolve({ send, once, close: () => ws.close() }); });
}

async function shoot(cdp, device, [folder, name, page, caption, script = '', viewportOnly = false], dir) {
    await cdp.send('Emulation.setDeviceMetricsOverride', device);
    await cdp.send('Emulation.setTouchEmulationEnabled', { enabled: device.mobile });
    const loaded = cdp.once('Page.loadEventFired');
    await cdp.send('Page.navigate', { url: `${BASE}/${page}` });
    await loaded;
    await sleep(1300); // animazioni di entrata e contatori
    if (script) {
        const r = await cdp.send('Runtime.evaluate', { expression: `(async () => { ${script} })()`, awaitPromise: true });
        if (r.exceptionDetails) { throw new Error(`${folder}/${name}: ${r.exceptionDetails.exception?.description || r.exceptionDetails.text}`); }
    }
    await sleep(500);
    let clip;
    if (!viewportOnly) {
        const { cssContentSize } = await cdp.send('Page.getLayoutMetrics');
        const height = Math.ceil(Math.max(device.height, cssContentSize.height));
        await cdp.send('Emulation.setDeviceMetricsOverride', { ...device, height });
        await sleep(400);
        clip = { x: 0, y: 0, width: device.width, height, scale: 1 };
    }
    // WebP pesa poco ma non supera 16383 px di lato: le pagine molto lunghe ripiegano su JPEG.
    const tall = clip && clip.height * device.deviceScaleFactor > 16000;
    const format = tall ? 'jpeg' : 'webp';
    const { data } = await cdp.send('Page.captureScreenshot', { format, quality: 82, captureBeyondViewport: !viewportOnly, ...(clip ? { clip } : {}) });
    mkdirSync(join(OUT, dir, folder), { recursive: true });
    const file = join(dir, folder, `${name}.${tall ? 'jpg' : 'webp'}`);
    writeFileSync(join(OUT, file), Buffer.from(data, 'base64'));
    console.log(`  ${file}`);
    return { file: file.replace(/\\/g, '/'), caption, folder };
}

// Galleria da aprire con un doppio clic: nessun server, immagini nelle sottocartelle accanto.
function gallery(shots) {
    const esc = (s) => s.replace(/&/g, '&amp;').replace(/</g, '&lt;');
    const AREE = { comune: 'Accesso, indice e revisione', banco: 'Area Banco', opt: 'Area OPT', operatore: 'Area operatore', admin: 'Area amministrazione' };
    const section = (device, title) => Object.keys(AREE).map((area) => {
        const list = shots.filter((s) => s.device === device && s.folder === area);
        if (!list.length) { return ''; }
        return `<h3>${AREE[area]}</h3><div class="grid ${device}">` + list.map((s) =>
            `<figure><a href="${s.file}" target="_blank"><img src="${s.file}" alt="${esc(s.caption)}" loading="lazy"></a><figcaption>${esc(s.caption)}</figcaption></figure>`).join('') + '</div>';
    }).join('');
    const today = new Date().toLocaleDateString('it-IT', { day: 'numeric', month: 'long', year: 'numeric' });
    return `<!DOCTYPE html>
<html lang="it"><head><meta charset="UTF-8"><meta name="viewport" content="width=device-width, initial-scale=1">
<title>PICUS — screenshot dei mockup</title>
<style>
:root { --olive: #4B5F1C; --olive-deep: #2F3D0C; --orange: #F28C28; --beige-soft: #F5F2EC; --line: #D6CFBF; --muted: #57534A; }
* { box-sizing: border-box; }
body { margin: 0; font: 400 1rem/1.5 system-ui, "Segoe UI", sans-serif; color: #1F1F1F; background: var(--beige-soft); }
header { background: var(--olive-deep); color: #fff; padding: 2rem clamp(1rem, 4vw, 3rem); }
header h1 { margin: 0; font-size: 2rem; } header h1 span { color: var(--orange); }
header p { margin: .5rem 0 0; color: #DCE2C9; max-width: 70ch; }
main { padding: 1.5rem clamp(1rem, 4vw, 3rem) 4rem; max-width: 90rem; margin: 0 auto; }
h2 { color: var(--olive-deep); margin: 2.5rem 0 .25rem; border-bottom: 2px solid var(--orange); padding-bottom: .25rem; }
h3 { color: var(--olive); margin: 1.5rem 0 .75rem; }
.grid { display: grid; gap: 1.25rem; }
.grid.desktop { grid-template-columns: repeat(auto-fill, minmax(min(100%, 26rem), 1fr)); }
.grid.telefono { grid-template-columns: repeat(auto-fill, minmax(min(100%, 13rem), 1fr)); }
figure { margin: 0; background: #fff; border: 1px solid var(--line); border-radius: 10px; overflow: hidden; display: flex; flex-direction: column; }
figure a { display: block; height: 18rem; overflow: hidden; border-bottom: 1px solid var(--line); background: #fff; }
.telefono figure a { height: 26rem; }
figure img { width: 100%; display: block; transition: transform .3s; }
figure a:hover img { transform: scale(1.02); }
figcaption { padding: .75rem 1rem; font-size: .9rem; color: var(--muted); }
</style></head><body>
<header><h1>PIC<span>US</span> — mockup definitivo dell'interfaccia</h1>
<p>Screenshot generati il ${today}. Sono pagine dimostrative con dati di prova: non è l'app vera. Clicca un'immagine per vederla intera.</p></header>
<main>
<h2>Desktop</h2>${section('desktop')}
<h2>Telefono</h2>${section('telefono')}
</main></body></html>`;
}

const profile = join(tmpdir(), 'picus-mockup-screenshot');
rmSync(profile, { recursive: true, force: true });
const chrome = spawn(CHROME, ['--headless=new', `--remote-debugging-port=${PORT}`, `--user-data-dir=${profile}`,
    '--no-first-run', '--no-default-browser-check', '--hide-scrollbars', '--force-color-profile=srgb', 'about:blank'], { stdio: 'ignore' });
try {
    let targets;
    for (let i = 0; i < 50 && !targets; i++) { try { targets = await (await fetch(`http://127.0.0.1:${PORT}/json/list`)).json(); } catch { await sleep(200); } }
    const page = targets.find((t) => t.type === 'page');
    const cdp = await connect(page.webSocketDebuggerUrl);
    await cdp.send('Page.enable');
    await cdp.send('Network.enable');
    await cdp.send('Network.setCacheDisabled', { cacheDisabled: true });
    const done = [];
    console.log('Desktop:');
    for (const s of SHOTS) { done.push({ ...(await shoot(cdp, DESKTOP, s, 'desktop')), device: 'desktop' }); }
    console.log('Telefono:');
    for (const s of PHONE_SHOTS) { done.push({ ...(await shoot(cdp, PHONE, s, 'telefono')), device: 'telefono' }); }
    writeFileSync(join(OUT, 'elenco.json'), JSON.stringify(done, null, 2));
    writeFileSync(join(OUT, 'index.html'), gallery(done));
    cdp.close();
    console.log(`Fatto: ${done.length} immagini in ${OUT}`);
} finally {
    chrome.kill();
    await sleep(500);
    rmSync(profile, { recursive: true, force: true });
}
