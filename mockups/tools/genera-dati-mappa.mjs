// Genera mockups/assets/mappa-dati.js dalla mappa vera del progetto (solo per i mockup locali).
// Uso, dalla radice del repository:  node mockups/tools/genera-dati-mappa.mjs
// Fonti: templates/fragments/mappa-campania.html (confini ISTAT 2026, CC-BY 4.0) e i CSV in src/main/resources/geo.
import { readFileSync, writeFileSync } from 'node:fs';
import { fileURLToPath } from 'node:url';
import { dirname, join } from 'node:path';

const root = join(dirname(fileURLToPath(import.meta.url)), '..', '..');
const res = (p) => join(root, 'src', 'main', 'resources', p);

const fragment = readFileSync(res('templates/fragments/mappa-campania.html'), 'utf8');
const start = fragment.indexOf('<svg');
const end = fragment.indexOf('</svg>') + '</svg>'.length;
let svg = fragment.slice(start, end);

// Comuni: <a th:href=... ><title th:text=...>Nome</title><path .../></a>  ->  <a href="#c-CODICE" data-comune="CODICE">...
svg = svg.replace(/<a th:href="\$\{mappa\.href\('(\d{6})'\)\}"[^>]*><title[^>]*>([^<]*)<\/title>/g,
    (_, code, name) => `<a href="#c-${code}" data-comune="${code}"><title>${name}</title>`);
// Province: tolgo l'attenuazione calcolata dal server.
svg = svg.replace(/ th:classappend="\$\{mappa\.provinciaAttenuata\('\d{3}'\)\}"/g, '');
// Radice: tolgo frammento e viewBox calcolato, tengo quello della regione.
svg = svg.replace(/ th:fragment="mappa"/, '').replace(/ th:attr="viewBox=\$\{mappa\.viewBox\}"/, '');
if (/th:/.test(svg)) { throw new Error('Restano attributi Thymeleaf nella mappa'); }

const csv = (p) => readFileSync(res(p), 'utf8').trim().split(/\r?\n/).slice(1).map((l) => l.split(';'));
const comuni = {};
for (const [code, name, prov] of csv('geo/comuni-campania.csv')) { comuni[code] = [name, prov]; }
const province = csv('geo/province-campania.csv').map(([code, name, sigla, viewBox]) => ({ code, name, sigla, viewBox }));
const confinanti = {};
for (const [a, b] of csv('geo/comuni-confinanti.csv')) { (confinanti[a] ||= []).push(b); }

const out = '// GENERATO da mockups/tools/genera-dati-mappa.mjs: non modificare a mano.\n'
    + '// Confini comunali ISTAT, 1° gennaio 2026, licenza CC-BY 4.0.\n'
    + 'window.PICUS_MAPPA = ' + JSON.stringify({ svg, regione: '0 0 800 784', province, comuni, confinanti }) + ';\n';
writeFileSync(join(root, 'mockups', 'assets', 'mappa-dati.js'), out);
console.log(`Comuni: ${Object.keys(comuni).length}, province: ${province.length}, byte: ${out.length}`);
