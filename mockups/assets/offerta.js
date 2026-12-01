// PICUS — mockup della mappa «Offerta delle OPT» (Banco). Confini veri (mappa-dati.js), offerta di prova generata qui.
(function () {
    'use strict';

    var D = window.PICUS_MAPPA;
    if (!D) { return; }

    var MISURE = ['Accoglienza e ascolto', 'Informazione, consulenza e orientamento', 'Accompagnamento ai servizi',
        'Sostegno psicologico', 'Educativa alimentare', 'Gestione del bilancio familiare', 'Sostegno scolastico',
        'Sostegno educativo agli adulti', 'Orientamento alla ricerca di lavoro', 'Prima assistenza medica', 'Tutela legale'];
    var GIORNI = ['Lunedì', 'Martedì', 'Mercoledì', 'Giovedì', 'Venerdì'];
    var FASCE = ['09:00–12:00', '10:00–13:00', '15:00–18:00', '16:00–19:00', '08:30–12:30'];
    var TIPI = ['Parrocchia', 'Caritas parrocchiale', 'Associazione', 'Centro di ascolto', 'Protezione Civile', 'Cooperativa sociale'];

    // Generatore deterministico: la demo mostra sempre gli stessi dati.
    var seed = 20261123;
    function rnd() { seed = (seed * 1664525 + 1013904223) % 4294967296; return seed / 4294967296; }
    function pick(list) { return list[Math.floor(rnd() * list.length)]; }

    // OPT di prova: più dense nell'area di Napoli, poi Salerno e Caserta, poche nelle aree interne.
    var pesi = { '063': 0.42, '065': 0.18, '061': 0.12, '064': 0.08, '062': 0.06 };
    var codici = Object.keys(D.comuni);
    var opt = [];
    function aggiungi(nome, comune, misure) {
        opt.push({ nome: nome, comune: comune, misure: misure.map(function (m) {
            var n = 1 + Math.floor(rnd() * 2), fasce = [];
            for (var i = 0; i < n; i++) { fasce.push(pick(GIORNI) + ' ' + pick(FASCE)); }
            return { nome: m, fasce: fasce.filter(function (f, i, a) { return a.indexOf(f) === i; }) };
        }) });
    }
    // Le OPT demo dell'app, negli stessi comuni.
    aggiungi('OPT Alpha', '063049', ['Educativa alimentare', 'Sostegno scolastico']);
    aggiungi('Parrocchia Santa Lucia (demo)', '063049', ['Accoglienza e ascolto', 'Sostegno scolastico']);
    aggiungi('Associazione Mensa Solidale (demo)', '063049', ['Educativa alimentare', 'Orientamento alla ricerca di lavoro']);
    aggiungi('Parrocchia San Vito (demo)', '063060', ['Accoglienza e ascolto']);
    aggiungi('Protezione Civile Pozzuoli (demo)', '063060', ['Accompagnamento ai servizi']);
    aggiungi('Protezione Civile Portici (demo)', '063059', ['Accompagnamento ai servizi', 'Prima assistenza medica']);
    for (var i = 0; i < 150; i++) {
        var r = rnd(), acc = 0, prov = '063';
        for (var p in pesi) { acc += pesi[p]; if (r < acc) { prov = p; break; } }
        var candidati = codici.filter(function (c) { return D.comuni[c][1] === prov; });
        var comune = rnd() < 0.25 ? (prov + (prov === '063' ? '049' : prov === '065' ? '116' : prov === '061' ? '022' : prov === '064' ? '008' : '008')) : pick(candidati);
        if (!D.comuni[comune]) { comune = pick(candidati); }
        var quante = 1 + Math.floor(rnd() * 3), mis = [];
        while (mis.length < quante) { var m = pick(MISURE); if (mis.indexOf(m) < 0) { mis.push(m); } }
        aggiungi(pick(TIPI) + ' di ' + D.comuni[comune][0], comune, mis);
    }

    // Stato dei filtri.
    var stato = { misura: '', provincia: '', comune: '' };
    var $ = function (s) { return document.querySelector(s); };
    var host = $('#mappa'), panel = $('#panel'), tip = $('#map-tip');
    host.innerHTML = D.svg;
    var svg = host.querySelector('svg');
    svg.setAttribute('viewBox', D.regione);
    var nomeProvincia = {}; D.province.forEach(function (p) { nomeProvincia[p.code] = p.name; });

    function optFiltrate() {
        return opt.filter(function (o) {
            return !stato.misura || o.misure.some(function (m) { return m.nome === stato.misura; });
        });
    }
    function perComune(lista) {
        var m = {}; lista.forEach(function (o) { m[o.comune] = (m[o.comune] || 0) + 1; }); return m;
    }
    function classe(n) { return n <= 0 ? 'l0' : n === 1 ? 'l1' : n <= 4 ? 'l2' : n <= 9 ? 'l3' : 'l4'; }
    function plurale(n, uno, molti) { return n === 1 ? '1 ' + uno : n + ' ' + molti; }

    // ViewBox animato: lo zoom accompagna lo sguardo invece di saltare.
    var vbAttuale = D.regione.split(' ').map(Number), anim;
    function zoomA(target) {
        var to = target.split(' ').map(Number), from = vbAttuale.slice(), t0 = performance.now();
        var reduce = window.matchMedia('(prefers-reduced-motion: reduce)').matches;
        cancelAnimationFrame(anim);
        (function frame(now) {
            var t = reduce ? 1 : Math.min(1, (now - t0) / 650), e = 1 - Math.pow(1 - t, 3);
            vbAttuale = from.map(function (v, i) { return v + (to[i] - v) * e; });
            svg.setAttribute('viewBox', vbAttuale.map(function (v) { return v.toFixed(1); }).join(' '));
            if (t < 1) { anim = requestAnimationFrame(frame); }
        })(performance.now());
    }
    function viewBoxComune(code) {
        var path = svg.querySelector('a[data-comune="' + code + '"] path');
        var b = path.getBBox(), pad = Math.max(b.width, b.height) * 2.2 + 30;
        return [b.x + b.width / 2 - pad / 2, b.y + b.height / 2 - pad / 2, pad, pad].join(' ');
    }

    function disegna() {
        var lista = optFiltrate(), conta = perComune(lista);
        svg.querySelectorAll('a[data-comune]').forEach(function (a) {
            var c = a.dataset.comune, n = conta[c] || 0;
            a.setAttribute('class', classe(n));
            a.querySelector('title').textContent = D.comuni[c][0] + ': ' + (n === 0 ? 'nessuna OPT' : plurale(n, 'OPT', 'OPT'));
            if (c === stato.comune) { a.setAttribute('aria-current', 'true'); } else { a.removeAttribute('aria-current'); }
        });
        svg.querySelectorAll('g.provincia').forEach(function (g) {
            g.classList.toggle('attenuata', !!stato.provincia && g.dataset.provincia !== stato.provincia);
        });
        // Riepilogo sopra la mappa.
        var comuniServiti = Object.keys(conta).filter(function (c) { return !stato.provincia || D.comuni[c][1] === stato.provincia; });
        var optZona = lista.filter(function (o) { return !stato.provincia || D.comuni[o.comune][1] === stato.provincia; });
        $('#sum-opt').textContent = optZona.length;
        $('#sum-comuni').textContent = comuniServiti.length;
        $('#legend-title').textContent = stato.misura ? 'OPT che dichiarano «' + stato.misura + '»' : 'OPT con almeno una misura dichiarata';
        pannello(lista, conta);
        $('#comune-input').value = stato.comune ? D.comuni[stato.comune][0] : '';
        $('#provincia').value = stato.provincia;
    }

    function trail() {
        var html = '<button type="button" data-go="regione">Campania</button>';
        if (stato.provincia) { html += '<span aria-hidden="true">›</span>' + (stato.comune ? '<button type="button" data-go="provincia">' + nomeProvincia[stato.provincia] + '</button>' : '<span>' + nomeProvincia[stato.provincia] + '</span>'); }
        if (stato.comune) { html += '<span aria-hidden="true">›</span><span>' + D.comuni[stato.comune][0] + '</span>'; }
        return '<nav class="panel-trail" aria-label="Dove sei sulla mappa">' + html + '</nav>';
    }

    function pannello(lista, conta) {
        var html = trail();
        if (stato.comune) {
            var qui = lista.filter(function (o) { return o.comune === stato.comune; });
            html += '<h2>' + D.comuni[stato.comune][0] + '</h2>';
            html += '<p class="muted small">Provincia di ' + nomeProvincia[D.comuni[stato.comune][1]] + ' · ' + (qui.length === 0 ? 'nessuna OPT' : plurale(qui.length, 'OPT', 'OPT')) + (stato.misura ? ' per «' + stato.misura + '»' : '') + '</p>';
            if (qui.length === 0) {
                var vicini = (D.confinanti[stato.comune] || []).map(function (c) { return [c, conta[c] || 0]; })
                    .filter(function (x) { return x[1] > 0; }).sort(function (a, b) { return b[1] - a[1]; });
                html += '<div class="alert alert-info">' + window.picusIcon('info') + '<div><strong>Nessuna OPT qui.</strong> ' + (vicini.length ? 'Nei comuni confinanti:' : 'Neanche nei comuni confinanti: prova a togliere il filtro della misura.') + '</div></div>';
                if (vicini.length) {
                    html += tools('#panel-near', 'nome:Comune,opt:OPT:num', 'opt:desc', 'Cerca un comune confinante')
                        + '<div id="panel-near" style="display:flex;flex-wrap:wrap;gap:.5rem">' + vicini.map(function (v) {
                        return '<button type="button" class="chip-link" data-sort-nome="' + D.comuni[v[0]][0] + '" data-sort-opt="' + v[1] + '" data-comune-go="' + v[0] + '">' + D.comuni[v[0]][0] + ' · ' + plurale(v[1], 'OPT', 'OPT') + '</button>';
                    }).join('') + '</div>';
                }
            }
            if (qui.length) {
                html += tools('#panel-opt', 'nome:OPT,misure:Misure:num', 'nome:asc', 'Cerca un’OPT, una misura o un giorno') + '<div id="panel-opt" style="display:grid;gap:.75rem">';
            }
            qui.forEach(function (o) {
                var misure = o.misure.filter(function (m) { return !stato.misura || m.nome === stato.misura; });
                html += '<article class="card opt-card" style="box-shadow:none" data-sort-nome="' + o.nome + '" data-sort-misure="' + misure.length + '"><h3>' + o.nome + '</h3>' + misure
                    .map(function (m) { return '<div><p class="small" style="font-weight:600">' + m.nome + '</p><ul class="slots">' + m.fasce.map(function (f) { return '<li>' + f + '</li>'; }).join('') + '</ul></div>'; }).join('') + '</article>';
            });
            if (qui.length) { html += '</div>'; }
            html += '<p class="small muted">Le fasce dicono quando l’OPT eroga la misura, non i posti liberi. Le aggiornano le OPT.</p>';
        } else if (stato.provincia) {
            var righe = Object.keys(conta).filter(function (c) { return D.comuni[c][1] === stato.provincia; })
                .sort(function (a, b) { return conta[b] - conta[a] || D.comuni[a][0].localeCompare(D.comuni[b][0]); });
            var max = righe.length ? conta[righe[0]] : 1;
            html += '<h2>Provincia di ' + nomeProvincia[stato.provincia] + '</h2><p class="muted small">Comuni con offerta. Tocca un comune per vedere le OPT.</p>';
            html += righe.length ? tools('#panel-comuni', 'nome:Comune,opt:OPT:num', 'opt:desc', 'Cerca un comune della provincia')
                + '<div id="panel-comuni" style="max-height:26rem;overflow-y:auto">' + righe.map(function (c) {
                return '<button type="button" class="rank-row" data-sort-nome="' + D.comuni[c][0] + '" data-sort-opt="' + conta[c] + '" data-comune-go="' + c + '"><span>' + D.comuni[c][0] + '</span><strong>' + plurale(conta[c], 'OPT', 'OPT') + '</strong><span class="bar"><span style="--w:' + Math.round(conta[c] / max * 100) + '%"></span></span></button>';
            }).join('') + '</div>' : '<p class="empty">Nessun comune della provincia ha OPT con questa offerta.</p>';
        } else {
            var perProv = D.province.map(function (p) {
                var cs = Object.keys(conta).filter(function (c) { return D.comuni[c][1] === p.code; });
                return { p: p, comuni: cs.length, opt: cs.reduce(function (s, c) { return s + conta[c]; }, 0) };
            });
            var maxP = Math.max.apply(null, perProv.map(function (x) { return x.opt; })) || 1;
            html += '<h2>Campania</h2><p class="muted small">Tocca una provincia per avvicinare la mappa, oppure un comune direttamente sulla mappa.</p>'
                + tools('#panel-prov', 'nome:Provincia,comuni:Comuni serviti:num,opt:OPT:num', '', 'Cerca una provincia') + '<div id="panel-prov">'
                + perProv.map(function (x) {
                    return '<button type="button" class="rank-row" data-sort-nome="' + x.p.name + '" data-sort-comuni="' + x.comuni + '" data-sort-opt="' + x.opt + '" data-provincia-go="' + x.p.code + '"><span>' + x.p.name + ' <span class="muted small">· ' + plurale(x.comuni, 'comune', 'comuni') + '</span></span><strong>' + plurale(x.opt, 'OPT', 'OPT') + '</strong><span class="bar"><span style="--w:' + Math.round(x.opt / maxP * 100) + '%"></span></span></button>';
                }).join('') + '</div>';
        }
        panel.innerHTML = '<div class="panel-body">' + html + '</div>';
        window.picusList.init(panel);
    }

    // Barra degli elenchi del pannello (ricerca, ordinamento, azzera): vedi picusList in mockup.js.
    function tools(target, fields, def, placeholder) {
        return '<div class="list-tools compact" data-for="' + target + '" data-fields="' + fields + '" data-default="' + def + '" data-placeholder="' + placeholder + '"></div>';
    }

    function vaiRegione() { stato.provincia = ''; stato.comune = ''; zoomA(D.regione); disegna(); }
    function vaiProvincia(code) {
        stato.provincia = code; stato.comune = '';
        zoomA(D.province.filter(function (p) { return p.code === code; })[0].viewBox); disegna();
    }
    function vaiComune(code) {
        stato.comune = code; stato.provincia = D.comuni[code][1];
        zoomA(viewBoxComune(code)); disegna();
        if (window.innerWidth <= 1100) { panel.scrollIntoView({ behavior: 'smooth', block: 'start' }); }
    }

    // Mappa: clic, tastiera, tooltip.
    svg.addEventListener('click', function (e) {
        var a = e.target.closest('a[data-comune]'); if (!a) { return; }
        e.preventDefault(); vaiComune(a.dataset.comune);
    });
    svg.addEventListener('mousemove', function (e) {
        var a = e.target.closest('a[data-comune]');
        if (!a) { tip.classList.remove('on'); return; }
        var box = host.getBoundingClientRect();
        tip.textContent = a.querySelector('title').textContent;
        tip.style.left = (e.clientX - box.left) + 'px'; tip.style.top = (e.clientY - box.top) + 'px';
        tip.classList.add('on');
    });
    svg.addEventListener('mouseleave', function () { tip.classList.remove('on'); });

    // Pannello e briciole.
    panel.addEventListener('click', function (e) {
        var t = e.target.closest('[data-go],[data-comune-go],[data-provincia-go]'); if (!t) { return; }
        if (t.dataset.comuneGo) { vaiComune(t.dataset.comuneGo); }
        else if (t.dataset.provinciaGo) { vaiProvincia(t.dataset.provinciaGo); }
        else if (t.dataset.go === 'provincia') { vaiProvincia(stato.provincia); }
        else { vaiRegione(); }
    });

    // Filtri: si applicano subito, senza pulsante.
    var selMisura = $('#misura'), selProv = $('#provincia'), inComune = $('#comune-input');
    MISURE.forEach(function (m) { selMisura.insertAdjacentHTML('beforeend', '<option>' + m + '</option>'); });
    D.province.forEach(function (p) { selProv.insertAdjacentHTML('beforeend', '<option value="' + p.code + '">' + p.name + '</option>'); });
    var lista = $('#comuni-lista'), perNome = {};
    codici.slice().sort(function (a, b) { return D.comuni[a][0].localeCompare(D.comuni[b][0]); }).forEach(function (c) {
        var label = D.comuni[c][0] + ' (' + D.province.filter(function (p) { return p.code === D.comuni[c][1]; })[0].sigla + ')';
        perNome[label.toLowerCase()] = c; perNome[D.comuni[c][0].toLowerCase()] = perNome[D.comuni[c][0].toLowerCase()] || c;
        lista.insertAdjacentHTML('beforeend', '<option value="' + label + '">');
    });
    selMisura.addEventListener('change', function () { stato.misura = selMisura.value; disegna(); });
    selProv.addEventListener('change', function () { if (selProv.value) { vaiProvincia(selProv.value); } else { vaiRegione(); } });
    inComune.addEventListener('change', function () {
        var c = perNome[inComune.value.trim().toLowerCase()];
        if (c) { vaiComune(c); } else if (!inComune.value.trim()) { vaiRegione(); }
    });
    $('#reset').addEventListener('click', function () { stato.misura = ''; selMisura.value = ''; vaiRegione(); });
    $('#zoom-in').addEventListener('click', function () {
        var v = vbAttuale; zoomA([v[0] + v[2] / 4, v[1] + v[3] / 4, v[2] / 2, v[3] / 2].join(' '));
    });
    $('#zoom-out').addEventListener('click', function () {
        if (stato.comune) { vaiProvincia(stato.provincia); } else { vaiRegione(); }
    });

    disegna();
})();
