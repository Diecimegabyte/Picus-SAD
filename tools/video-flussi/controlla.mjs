// Controllo di un video registrato (vedi README.md).
// node controlla.mjs <video> <outprefix>: durata, risoluzione e fotogrammi al 5/30/55/80/97% per controllare un video.
import { spawn } from 'node:child_process'; import { writeFileSync } from 'node:fs'; import { tmpdir } from 'node:os'; import { join, resolve } from 'node:path';
const [file, out] = process.argv.slice(2); const PORT = 9361; const sleep = (ms) => new Promise((r) => setTimeout(r, ms));
const profile = join(tmpdir(), 'picus-ctrl-' + Date.now());
const ch = spawn('C:/Program Files/Google/Chrome/Application/chrome.exe', ['--headless=new', `--remote-debugging-port=${PORT}`, `--user-data-dir=${profile}`, '--allow-file-access-from-files', '--autoplay-policy=no-user-gesture-required', 'about:blank'], { stdio: 'ignore' });
let t; for (let i = 0; i < 50 && !t; i++) { try { t = (await (await fetch(`http://127.0.0.1:${PORT}/json/list`)).json()).find((x) => x.type === 'page'); } catch { await sleep(200); } }
const ws = new WebSocket(t.webSocketDebuggerUrl); await new Promise((r) => ws.onopen = r); let id = 0;
const send = (m, p = {}) => new Promise((r) => { const i = ++id; ws.addEventListener('message', function h(e) { const d = JSON.parse(e.data); if (d.id === i) { ws.removeEventListener('message', h); r(d.result); } }); ws.send(JSON.stringify({ id: i, method: m, params: p })); });
const ev = async (x) => (await send('Runtime.evaluate', { expression: x, returnByValue: true, awaitPromise: true })).result.value;
const url = 'file:///' + resolve(file).replace(/\\/g, '/');
await send('Page.navigate', { url }); await sleep(1500);
const info = await ev(`new Promise((ok) => { document.body.style.margin = 0; const v = document.querySelector('video'); v.muted = true; v.pause(); v.style.cssText = 'position:fixed;inset:0;width:100vw;height:100vh;object-fit:contain;background:#000'; if (v.readyState >= 1) setTimeout(() => v.onloadedmetadata(), 0);
  v.onloadedmetadata = async () => { if (v.duration === Infinity || isNaN(v.duration)) { v.currentTime = 1e9; await new Promise((r) => v.ontimeupdate = r); v.ontimeupdate = null; } ok({ d: v.duration, w: v.videoWidth, h: v.videoHeight }); }; v.onerror = () => ok({ err: v.error && v.error.message }); })`);
console.log(file, JSON.stringify(info));
if (info.w) {
  await send('Emulation.setDeviceMetricsOverride', { width: info.w, height: info.h, deviceScaleFactor: 1, mobile: false });
  for (const f of [0.05, 0.3, 0.55, 0.8, 0.97]) {
    await ev(`new Promise((ok) => { const v = document.querySelector('video'); v.onseeked = () => ok(); v.currentTime = ${info.d} * ${f}; })`); await sleep(250);
    const { data } = await send('Page.captureScreenshot', { format: 'jpeg', quality: 70 });
    writeFileSync(`${out}-${Math.round(f * 100)}.jpg`, Buffer.from(data, 'base64'));
  }
}
ws.close(); ch.kill();
