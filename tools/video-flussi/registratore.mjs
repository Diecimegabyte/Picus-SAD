// Registra l'app vera in un video: un Chrome mostra le pagine, il protocollo DevTools ne trasmette i fotogrammi
// (Page.startScreencast) e un secondo Chrome li codifica con MediaRecorder (MP4/H.264 se disponibile, altrimenti WebM).
// Nessun contenuto generato: ogni fotogramma è la pagina com'è disegnata dal browser.
import { spawn } from 'node:child_process';
import { openSync, writeSync, closeSync } from 'node:fs';
import { tmpdir } from 'node:os';
import { join } from 'node:path';

export const BASE = process.env.BASE || 'http://localhost:8082';
const CHROME = process.env.CHROME || 'C:/Program Files/Google/Chrome/Application/chrome.exe';
export const sleep = (ms) => new Promise((r) => setTimeout(r, ms));

export const FORMATI = {
    desktop: { width: 1440, height: 900, deviceScaleFactor: 1, mobile: false },
    telefono: { width: 390, height: 844, deviceScaleFactor: 2, mobile: true },
};

function connect(url) {
    const ws = new WebSocket(url); let id = 0; const pending = new Map(); const listeners = [];
    ws.onmessage = (m) => {
        const msg = JSON.parse(m.data);
        if (msg.id && pending.has(msg.id)) { const { resolve, reject } = pending.get(msg.id); pending.delete(msg.id); msg.error ? reject(new Error(msg.error.message)) : resolve(msg.result); }
        else if (msg.method) { listeners.slice().forEach((l) => l(msg)); }
    };
    const send = (method, params = {}) => new Promise((resolve, reject) => { pending.set(++id, { resolve, reject }); ws.send(JSON.stringify({ id, method, params })); });
    const on = (l) => { listeners.push(l); return () => listeners.splice(listeners.indexOf(l), 1); };
    const once = (method, ms = 15000) => new Promise((resolve) => { const t = setTimeout(() => { off(); resolve(null); }, ms); const off = on((msg) => { if (msg.method === method) { clearTimeout(t); off(); resolve(msg.params); } }); });
    return new Promise((resolve) => { ws.onopen = () => resolve({ send, on, once, close: () => ws.close() }); });
}

// Ogni avvio usa una porta nuova: il Chrome del flusso precedente può tenere occupata la sua per qualche secondo.
async function launch(basePort, name, extra = [], tentativo = 1) {
    const port = basePort + Math.floor(Math.random() * 400);
    const profile = join(tmpdir(), 'picus-video-' + name + '-' + Date.now());
    const proc = spawn(CHROME, ['--headless=new', `--remote-debugging-port=${port}`, `--user-data-dir=${profile}`, '--no-first-run',
        '--hide-scrollbars', '--force-color-profile=srgb', '--autoplay-policy=no-user-gesture-required', ...extra, 'about:blank'], { stdio: 'ignore' });
    let page;
    for (let i = 0; i < 150 && !page; i++) {
        try { page = (await (await fetch(`http://127.0.0.1:${port}/json/list`)).json()).find((t) => t.type === 'page'); } catch { await sleep(200); }
    }
    if (!page) {
        proc.kill();
        if (tentativo >= 3) throw new Error('Chrome non risponde sulla porta ' + port);
        return launch(basePort, name, extra, tentativo + 1);
    }
    const cdp = await connect(page.webSocketDebuggerUrl);
    return { proc, cdp };
}

// Cursore visibile (il video del protocollo non disegna il puntatore): un cerchio che si sposta sul punto da cliccare.
const CURSORE = `(() => {
  if (window.__cur) return;
  const add = () => {
    if (document.getElementById('__cur')) return;
    const c = document.createElement('div'); c.id = '__cur';
    c.style.cssText = 'position:fixed;left:0;top:0;width:22px;height:22px;margin:-11px 0 0 -11px;border-radius:50%;background:rgba(242,140,40,.35);border:2px solid #F28C28;z-index:2147483647;pointer-events:none;transition:transform .45s cubic-bezier(.2,.8,.2,1);transform:translate(var(--x,50vw),var(--y,40vh));';
    document.documentElement.appendChild(c);
    const x = sessionStorage.getItem('__cx'), y = sessionStorage.getItem('__cy');
    if (x) { c.style.transition = 'none'; c.style.setProperty('--x', x + 'px'); c.style.setProperty('--y', y + 'px'); requestAnimationFrame(() => c.style.transition = 'transform .45s cubic-bezier(.2,.8,.2,1)'); }
  };
  window.__cur = (x, y) => { add(); const c = document.getElementById('__cur'); c.style.setProperty('--x', x + 'px'); c.style.setProperty('--y', y + 'px'); try { sessionStorage.setItem('__cx', x); sessionStorage.setItem('__cy', y); } catch (e) {} };
  window.__tap = () => { const c = document.getElementById('__cur'); if (!c) return; c.animate([{ boxShadow: '0 0 0 0 rgba(242,140,40,.6)' }, { boxShadow: '0 0 0 18px rgba(242,140,40,0)' }], { duration: 450 }); };
  if (document.readyState === 'loading') document.addEventListener('DOMContentLoaded', add); else add();
})();`;

const ENCODER_PAGE = `<!doctype html><canvas id="c"></canvas><script>
const c = document.getElementById('c'), g = c.getContext('2d'); let rec, chunks = [], tipo = '';
window.avvia = (w, h) => { c.width = w; c.height = h; g.fillStyle = '#fff'; g.fillRect(0, 0, w, h);
  const tipi = ['video/mp4;codecs=avc1.640028', 'video/mp4;codecs=avc1.42E01E', 'video/mp4', 'video/webm;codecs=vp9', 'video/webm'];
  tipo = tipi.find((t) => MediaRecorder.isTypeSupported(t));
  rec = new MediaRecorder(c.captureStream(30), { mimeType: tipo, videoBitsPerSecond: w * h * 30 * 0.18 });
  rec.ondataavailable = (e) => { if (e.data.size) chunks.push(e.data); }; rec.start(1000);
  // ridisegna l'ultimo fotogramma 30 volte al secondo: il flusso resta continuo anche quando la pagina è ferma
  setInterval(() => { if (window.__last) g.drawImage(window.__last, 0, 0, c.width, c.height); }, 1000 / 30);
  return tipo; };
window.frame = (b64) => new Promise((ok) => { const i = new Image(); i.onload = () => { window.__last = i; ok(); }; i.src = 'data:image/jpeg;base64,' + b64; });
window.prendi = async () => { const parti = chunks.splice(0); if (!parti.length) return ''; const buf = await new Blob(parti).arrayBuffer(); let s = ''; const u = new Uint8Array(buf);
  for (let i = 0; i < u.length; i += 0x8000) s += String.fromCharCode.apply(null, u.subarray(i, i + 0x8000)); return btoa(s); };
window.ferma = () => new Promise((ok) => { rec.onstop = ok; rec.stop(); });
</script>`;

/** Apre il browser della scena e quello che codifica. */
export async function apri(formato) {
    const dev = FORMATI[formato];
    const scena = await launch(9400, 'scena');
    const enc = await launch(9900, 'enc');
    const p = scena.cdp;
    await p.send('Page.enable'); await p.send('Runtime.enable');
    await p.send('Emulation.setDeviceMetricsOverride', dev);
    if (dev.mobile) { await p.send('Emulation.setTouchEmulationEnabled', { enabled: true, maxTouchPoints: 5 }); }
    await p.send('Page.addScriptToEvaluateOnNewDocument', { source: CURSORE });
    await enc.cdp.send('Page.enable'); await enc.cdp.send('Runtime.enable');
    await enc.cdp.send('Page.navigate', { url: 'data:text/html;base64,' + Buffer.from(ENCODER_PAGE).toString('base64') });
    await sleep(800);
    return { formato, dev, scena, enc, p };
}

const ev = async (cdp, expr) => {
    const r = await cdp.send('Runtime.evaluate', { expression: expr, returnByValue: true, awaitPromise: true });
    if (r.exceptionDetails) throw new Error(r.exceptionDetails.exception?.description || r.exceptionDetails.text);
    return r.result.value;
};

/** Inizia la registrazione nel file indicato (l'estensione la decide il formato disponibile). */
export async function registra(s, fileBase) {
    const w = s.dev.width * s.dev.deviceScaleFactor, h = s.dev.height * s.dev.deviceScaleFactor;
    const tipo = await ev(s.enc.cdp, `avvia(${w}, ${h})`);
    const ext = tipo.startsWith('video/mp4') ? '.mp4' : '.webm';
    const file = fileBase + ext;
    const fd = openSync(file, 'w');
    let coda = Promise.resolve();
    const off = s.p.on((msg) => {
        if (msg.method !== 'Page.screencastFrame') return;
        const { data, sessionId } = msg.params;
        s.p.send('Page.screencastFrameAck', { sessionId }).catch(() => {});
        coda = coda.then(() => ev(s.enc.cdp, `frame(${JSON.stringify(data)})`)).catch(() => {});
    });
    await s.p.send('Page.startScreencast', { format: 'jpeg', quality: 92, maxWidth: w, maxHeight: h, everyNthFrame: 1 });
    const scarica = async () => { const b64 = await ev(s.enc.cdp, 'prendi()'); if (b64) writeSync(fd, Buffer.from(b64, 'base64')); };
    const timer = setInterval(() => { scarica().catch(() => {}); }, 3000);
    return {
        tipo, file,
        async fine() {
            await sleep(1200);
            await s.p.send('Page.stopScreencast');
            off(); await coda; clearInterval(timer);
            await ev(s.enc.cdp, 'ferma()'); await scarica(); closeSync(fd);
        },
    };
}

export async function chiudi(s) {
    for (const b of [s.scena, s.enc]) { try { b.cdp.close(); } catch {} try { b.proc.kill(); } catch {} }
    await sleep(500);
}

// ---------- azioni sulla pagina, a velocità umana ----------

export function azioni(s) {
    const p = s.p;
    const page = (expr) => ev(p, expr);
    const vai = async (path) => { const l = p.once('Page.loadEventFired'); await p.send('Page.navigate', { url: BASE + path }); await l; await sleep(900); };
    const attendiCarico = async () => { await p.once('Page.loadEventFired', 8000); await sleep(800); };

    // Trova un elemento: selettore CSS, oppure testo visibile di link, pulsanti, etichette e voci di menu.
    const trova = (q, { dentro = 'document', ultimo = false } = {}) => `(() => {
        const root = ${dentro === 'document' ? 'document' : `document.querySelector(${JSON.stringify(dentro)})`};
        const vis = (e) => { const r = e.getBoundingClientRect(); const st = getComputedStyle(e); return r.width > 0 && r.height > 0 && st.visibility !== 'hidden'; };
        let el = null; const q = ${JSON.stringify(q)};
        try { if (/^[.#\\[a-z]/i.test(q) && !/\\s{2}/.test(q)) { const all = [...root.querySelectorAll(q)].filter(vis); el = ${ultimo ? 'all[all.length - 1]' : 'all[0]'}; } } catch (e) {}
        if (!el) { const norm = (t) => t.replace(/\\s+/g, ' ').trim();
          const cand = [...root.querySelectorAll('a, button, summary, label, [role=tab], dialog button, input[type=submit]')].filter(vis);
          const esatti = cand.filter((e) => norm(e.textContent) === q || e.value === q || e.getAttribute('aria-label') === q);
          const parziali = cand.filter((e) => norm(e.textContent).includes(q));
          const lista = esatti.length ? esatti : parziali; el = ${ultimo ? 'lista[lista.length - 1]' : 'lista[0]'}; }
        return el; })()`;

    const punto = async (q, opz) => {
        const r = await page(`(() => { const el = ${trova(q, opz)}; if (!el) return null; el.scrollIntoView({ block: 'center', behavior: 'smooth' }); return true; })()`);
        if (!r) throw new Error('Elemento non trovato: ' + q);
        await sleep(650);
        return page(`(() => { const el = ${trova(q, opz)}; const r = el.getBoundingClientRect(); return { x: Math.round(r.left + Math.min(r.width / 2, 60)), y: Math.round(r.top + r.height / 2) }; })()`);
    };
    const muovi = async (x, y) => { await page(`window.__cur && window.__cur(${x}, ${y})`); await sleep(550); };

    const clic = async (q, opz = {}) => {
        const { x, y } = await punto(q, opz);
        await muovi(x, y);
        await page('window.__tap && window.__tap()');
        if (s.dev.mobile) {
            await p.send('Input.dispatchTouchEvent', { type: 'touchStart', touchPoints: [{ x, y }] });
            await sleep(60);
            await p.send('Input.dispatchTouchEvent', { type: 'touchEnd', touchPoints: [] });
        } else {
            await p.send('Input.dispatchMouseEvent', { type: 'mouseMoved', x, y });
            await p.send('Input.dispatchMouseEvent', { type: 'mousePressed', x, y, button: 'left', clickCount: 1 });
            await sleep(60);
            await p.send('Input.dispatchMouseEvent', { type: 'mouseReleased', x, y, button: 'left', clickCount: 1 });
        }
        await sleep(opz.attesa ?? 700);
    };
    const clicNaviga = async (q, opz = {}) => { const l = p.once('Page.loadEventFired', 6000); await clic(q, { ...opz, attesa: 0 }); await l; await sleep(opz.attesa ?? 1100); };

    const scrivi = async (q, testo, { ritmo = 45 } = {}) => {
        await clic(q, { attesa: 250 });
        for (const ch of testo) { await p.send('Input.insertText', { text: ch }); await sleep(ritmo + Math.random() * 30); }
        await sleep(400);
    };
    const scegli = async (q, valoreOTesto) => {
        await clic(q, { attesa: 300 });
        await page(`(() => { const s = ${trova(q)}; const o = [...s.options].find((o) => o.value === ${JSON.stringify(valoreOTesto)} || o.text.trim() === ${JSON.stringify(valoreOTesto)} || o.text.includes(${JSON.stringify(valoreOTesto)})) || s.options[1];
            s.value = o.value; s.dispatchEvent(new Event('input', { bubbles: true })); s.dispatchEvent(new Event('change', { bubbles: true })); s.blur(); })()`);
        await sleep(700);
    };
    const scorri = async (px, passi = 6) => { for (let i = 0; i < passi; i++) { await page(`window.scrollBy({ top: ${Math.round(px / passi)}, behavior: 'smooth' })`); await sleep(260); } await sleep(500); };
    // Scorre dentro un riquadro con la sua barra (per esempio il pannello di dettaglio), non la pagina.
    const scorriIn = async (sel, px, passi = 6) => { for (let i = 0; i < passi; i++) { await page(`(() => { const e = document.querySelector('${sel}'); if (e) e.scrollBy({ top: ${Math.round(px / passi)}, behavior: 'smooth' }); })()`); await sleep(260); } await sleep(500); };
    const tasto = async (key, code, vk) => { await p.send('Input.dispatchKeyEvent', { type: 'keyDown', key, code, windowsVirtualKeyCode: vk }); await p.send('Input.dispatchKeyEvent', { type: 'keyUp', key, code, windowsVirtualKeyCode: vk }); await sleep(600); };
    const inCima = async () => { await page(`window.scrollTo({ top: 0, behavior: 'smooth' })`); await sleep(900); };
    const pausa = (ms = 1200) => sleep(ms);
    const accedi = async (utente) => {
        await vai('/login');
        await scrivi('#username', utente, { ritmo: 35 });
        await scrivi('#password', 'picus-demo', { ritmo: 35 });
        await clicNaviga('button[type=submit]', { attesa: 1400 });
    };
    const esci = async () => {
        if (s.dev.mobile || true) {
            await clic('summary.account, .account > summary', { attesa: 700 }).catch(() => {});
        }
        await clicNaviga('Esci', { ultimo: true });
    };
    return { page, vai, attendiCarico, clic, clicNaviga, scrivi, scegli, scorri, scorriIn, tasto, inCima, pausa, accedi, esci, muovi };
}
