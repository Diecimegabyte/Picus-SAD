// Genera la mappa dei comuni della Campania e i dati collegati, dai confini ISTAT.
// Uso: cd tools/mappa && npm install && npm run genera
// Output (committato): fragment Thymeleaf della mappa e CSV in src/main/resources/geo/.
// Fonte: guglielmo/geojson-italy (ex openpolis), confini ISTAT 1/1/2026, licenza CC-BY 4.0.

import { writeFileSync, mkdirSync } from "node:fs";
import { dirname, resolve } from "node:path";
import { fileURLToPath } from "node:url";
import { feature, merge, neighbors } from "topojson-client";
import { presimplify, quantile, simplify } from "topojson-simplify";
import { geoMercator, geoPath } from "d3-geo";

const COMMIT = "ba3347df3a53352891109f8198c597a0273684c0";
const SOURCE = `https://raw.githubusercontent.com/guglielmo/geojson-italy/${COMMIT}/topojson/limits_R_15_municipalities.topo.json`;
const WIDTH = 800;          // larghezza del viewBox; l'altezza segue la forma della regione
const KEEP = 0.25;          // quota di punti tenuti dalla semplificazione: compromesso fra peso e forma
const PAD = 8;              // margine attorno a una provincia quando la mappa ci zooma sopra

const root = resolve(dirname(fileURLToPath(import.meta.url)), "../..");
const out = (p) => { const f = resolve(root, p); mkdirSync(dirname(f), { recursive: true }); return f; };

const response = await fetch(SOURCE);
if (!response.ok) throw new Error(`Download fallito: ${response.status} ${SOURCE}`);
const raw = await response.json();
const geometries = raw.objects.comuni.geometries;
if (geometries.length < 500) throw new Error(`Attesi circa 550 comuni, trovati ${geometries.length}`);

// Confinanti calcolati sulla topologia originale: due comuni confinano se condividono un arco di confine.
const adjacency = neighbors(geometries);

const topo = simplify(presimplify(raw), quantile(presimplify(raw), 1 - KEEP));
const comuni = feature(topo, topo.objects.comuni).features;

const projection = geoMercator().fitWidth(WIDTH, { type: "FeatureCollection", features: comuni });
const path = geoPath(projection).digits(1);
const [[, y0], [, y1]] = path.bounds({ type: "FeatureCollection", features: comuni });
const HEIGHT = Math.ceil(y1 - Math.min(0, y0));

const byProvince = new Map();
for (const f of comuni) {
  const p = f.properties;
  if (!byProvince.has(p.prov_istat_code)) byProvince.set(p.prov_istat_code, { name: p.prov_name, acr: p.prov_acr, items: [] });
  byProvince.get(p.prov_istat_code).items.push(f);
}
const provinceCodes = [...byProvince.keys()].sort();

const esc = (s) => String(s).replace(/&/g, "&amp;").replace(/</g, "&lt;").replace(/"/g, "&quot;");

// ---- Fragment Thymeleaf: un <a> per comune, colori e link decisi dal server tramite ${mappa} ----
const lines = [];
lines.push(`<!DOCTYPE html>`);
lines.push(`<html lang="it" xmlns:th="http://www.thymeleaf.org">`);
lines.push(`<!-- GENERATO da tools/mappa/genera-mappa.mjs: non modificare a mano. Confini ISTAT 2026, CC-BY 4.0. -->`);
lines.push(`<body>`);
lines.push(`<svg th:fragment="mappa" class="mappa" xmlns="http://www.w3.org/2000/svg" viewBox="0 0 ${WIDTH} ${HEIGHT}" th:attr="viewBox=\${mappa.viewBox}" role="group" aria-label="Mappa dei comuni della Campania">`);
for (const code of provinceCodes) {
  const prov = byProvince.get(code);
  lines.push(`<g class="provincia" data-provincia="${code}" th:classappend="\${mappa.provinciaAttenuata('${code}')}" aria-label="Provincia di ${esc(prov.name)}">`);
  for (const f of prov.items.sort((a, b) => a.properties.name.localeCompare(b.properties.name, "it"))) {
    const c = f.properties.com_istat_code;
    lines.push(`<a th:href="\${mappa.href('${c}')}" th:classappend="\${mappa.livello('${c}')}" th:attr="aria-current=\${mappa.corrente('${c}')}"><title th:text="\${mappa.titolo('${c}')}">${esc(f.properties.name)}</title><path d="${path(f)}"/></a>`);
  }
  lines.push(`</g>`);
}
// Bordi di provincia sopra i comuni, solo disegno: non intercettano clic.
for (const code of provinceCodes) {
  const shape = merge(topo, topo.objects.comuni.geometries.filter((g) => g.properties.prov_istat_code === code));
  lines.push(`<path class="confine-provincia" aria-hidden="true" d="${path(shape)}"/>`);
}
lines.push(`</svg>`);
lines.push(`</body>`);
lines.push(`</html>`);
writeFileSync(out("src/main/resources/templates/fragments/mappa-campania.html"), lines.join("\n") + "\n");

// ---- CSV ----
const comuniCsv = ["istat;nome;provincia_istat;sigla"];
for (const g of [...geometries].sort((a, b) => a.properties.com_istat_code.localeCompare(b.properties.com_istat_code))) {
  const p = g.properties;
  if (p.name.includes(";")) throw new Error(`Nome con ';': ${p.name}`);
  comuniCsv.push([p.com_istat_code, p.name, p.prov_istat_code, p.prov_acr].join(";"));
}
writeFileSync(out("src/main/resources/geo/comuni-campania.csv"), comuniCsv.join("\n") + "\n");

const provinceCsv = ["istat;nome;sigla;viewBox"];
for (const code of provinceCodes) {
  const prov = byProvince.get(code);
  const [[x0, by0], [x1, by1]] = path.bounds({ type: "FeatureCollection", features: prov.items });
  const vb = [x0 - PAD, by0 - PAD, x1 - x0 + 2 * PAD, by1 - by0 + 2 * PAD].map((n) => n.toFixed(1)).join(" ");
  provinceCsv.push([code, prov.name, prov.acr, vb].join(";"));
}
writeFileSync(out("src/main/resources/geo/province-campania.csv"), provinceCsv.join("\n") + "\n");

const pairs = ["istat;istat_confinante"];
adjacency.forEach((list, i) => list.forEach((j) => {
  if (i < j) pairs.push(`${geometries[i].properties.com_istat_code};${geometries[j].properties.com_istat_code}`);
}));
writeFileSync(out("src/main/resources/geo/comuni-confinanti.csv"), pairs.join("\n") + "\n");

console.log(`comuni ${comuni.length}, province ${provinceCodes.length}, coppie confinanti ${pairs.length - 1}, viewBox 0 0 ${WIDTH} ${HEIGHT}`);
