// Foglio provini: per ogni video di una cartella, quattro fotogrammi (20, 45, 70, 95%) in una sola immagine.
// Serve a rivedere in un colpo d'occhio tutti i video di un formato. Uso:
//   node tools/video-flussi/provini.mjs video-flussi/desktop provini-desktop.png
import { spawn } from 'node:child_process'; import { readdirSync, writeFileSync } from 'node:fs'; import { tmpdir } from 'node:os'; import { join, resolve } from 'node:path';
const [cartella, out] = process.argv.slice(2); const PORT = 9363; const sleep = (ms) => new Promise((r) => setTimeout(r, ms));
const video = readdirSync(cartella).filter((f) => /\.(mp4|webm)$/.test(f)).sort();
const profile = join(tmpdir(), 'picus-provini-' + Date.now());
const ch = spawn('C:/Program Files/Google/Chrome/Application/chrome.exe', ['--headless=new', `--remote-debugging-port=${PORT}`, `--user-data-dir=${profile}`, '--allow-file-access-from-files', 'about:blank'], { stdio: 'ignore' });
let t; for (let i = 0; i < 50 && !t; i++) { try { t = (await (await fetch(`http://127.0.0.1:${PORT}/json/list`)).json()).find((x) => x.type === 'page'); } catch { await sleep(200); } }
const ws = new WebSocket(t.webSocketDebuggerUrl); await new Promise((r) => ws.onopen = r); let id = 0;
const send = (m, p = {}) => new Promise((r) => { const i = ++id; ws.addEventListener('message', function h(e) { const d = JSON.parse(e.data); if (d.id === i) { ws.removeEventListener('message', h); r(d.result); } }); ws.send(JSON.stringify({ id: i, method: m, params: p })); });
const ev = async (x) => (await send('Runtime.evaluate', { expression: x, returnByValue: true, awaitPromise: true })).result.value;
const base = 'file:///' + resolve(cartella).replace(/\\/g, '/') + '/';
// Si parte da un video della cartella: da file:// la pagina può leggere gli altri file della stessa cartella.
await send('Page.navigate', { url: base + video[0] }); await sleep(1200);
const largo = (await ev(`new Promise((ok) => { const v = document.querySelector('video'); const f = () => ok(v.videoWidth / v.videoHeight); v.readyState >= 1 ? f() : v.onloadedmetadata = f; })`)) > 1;
const W = largo ? 300 : 120;
await ev(`(async () => {
  document.documentElement.innerHTML = '<body style="margin:0;background:#222;color:#fff;font:12px sans-serif"></body>';
  const nomi = ${JSON.stringify(video)};
  for (const n of nomi) {
    const riga = document.createElement('div'); riga.style.cssText = 'display:flex;gap:4px;align-items:center;padding:4px';
    riga.innerHTML = '<div style="width:170px;flex:none">' + n + '</div>'; document.body.appendChild(riga);
    const v = document.createElement('video'); v.muted = true; v.src = ${JSON.stringify(base)} + n;
    await new Promise((ok) => v.onloadedmetadata = ok);
    if (!isFinite(v.duration)) { v.currentTime = 1e9; await new Promise((ok) => v.ontimeupdate = ok); v.ontimeupdate = null; }
    for (const f of [0.2, 0.45, 0.7, 0.95]) {
      v.currentTime = v.duration * f; await new Promise((ok) => v.onseeked = ok);
      const c = document.createElement('canvas'); c.width = ${W}; c.height = Math.round(${W} * v.videoHeight / v.videoWidth);
      c.getContext('2d').drawImage(v, 0, 0, c.width, c.height); riga.appendChild(c);
    }
    riga.insertAdjacentHTML('beforeend', '<div>' + Math.round(v.duration) + ' s</div>');
  }
})()`);
const h = await ev('document.body.scrollHeight'), w = await ev('document.body.scrollWidth');
await send('Emulation.setDeviceMetricsOverride', { width: Math.max(w, 600), height: h, deviceScaleFactor: 1, mobile: false });
await sleep(300);
const { data } = await send('Page.captureScreenshot', { format: 'png' });
writeFileSync(out, Buffer.from(data, 'base64'));
console.log(out, video.length, 'video');
ws.close(); ch.kill();
