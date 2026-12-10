// Mappa nel dettaglio Banco: scegliendo un erogatore, la mappa inquadra il comune della richiesta e quello del
// candidato e li collega con una linea tratteggiata. Senza JavaScript restano i colori per vicinanza e il bordo
// della richiesta, sulla provincia decisa dal server.
(function () {
    'use strict';

    var figura = document.querySelector('.mappa-candidati');
    var svg = figura && figura.querySelector('svg');
    if (!svg) { return; }
    var NS = 'http://www.w3.org/2000/svg';
    var testo = document.getElementById('mappa-comune');
    var fermo = window.matchMedia('(prefers-reduced-motion: reduce)').matches;
    // Lato minimo del riquadro, in unità del viewBox: attorno ai comuni restano visibili i confinanti.
    var LATO_MINIMO = 200;
    var MARGINE = 30;

    // I link dei comuni filtrano per nome (?comune=Nome): lo stesso nome identifica il comune del candidato.
    var perNome = {};
    Array.prototype.forEach.call(svg.querySelectorAll('a'), function (a) {
        var nome = new URL(a.getAttribute('href'), window.location.href).searchParams.get('comune');
        if (nome) { perNome[nome.toLowerCase()] = a; }
    });

    var richiesta = svg.querySelector('a.richiesta');
    var segni = document.createElementNS(NS, 'g');
    segni.setAttribute('class', 'segni');
    segni.setAttribute('aria-hidden', 'true');
    svg.appendChild(segni);
    if (richiesta) {
        // In fondo al suo gruppo, così il bordo tratteggiato non resta sotto quelli dei confinanti.
        richiesta.parentNode.appendChild(richiesta);
    }

    function centro(a) {
        var b = a.getBBox();
        return { x: b.x + b.width / 2, y: b.y + b.height / 2, b: b };
    }

    function elemento(nome, attributi) {
        var el = document.createElementNS(NS, nome);
        Object.keys(attributi).forEach(function (k) { el.setAttribute(k, attributi[k]); });
        segni.appendChild(el);
        return el;
    }

    var animazione = null;
    function inquadra(destinazione) {
        if (animazione) { cancelAnimationFrame(animazione); animazione = null; }
        var da = (svg.getAttribute('viewBox') || '').trim().split(/[\s,]+/).map(Number);
        // Da un viewBox non valido l'animazione propagherebbe NaN: si va subito alla destinazione.
        var valido = da.length === 4 && da.every(isFinite);
        if (fermo || !valido) { svg.setAttribute('viewBox', destinazione.join(' ')); return; }
        var inizio = null;
        function passo(t) {
            if (inizio === null) { inizio = t; }
            var k = Math.min(1, (t - inizio) / 450);
            var e = 1 - Math.pow(1 - k, 3);
            svg.setAttribute('viewBox', da.map(function (v, i) { return v + (destinazione[i] - v) * e; }).join(' '));
            if (k < 1) { animazione = requestAnimationFrame(passo); }
        }
        animazione = requestAnimationFrame(passo);
    }

    function riquadro(comuni) {
        var x1 = Infinity, y1 = Infinity, x2 = -Infinity, y2 = -Infinity;
        comuni.forEach(function (a) {
            var b = a.getBBox();
            x1 = Math.min(x1, b.x); y1 = Math.min(y1, b.y);
            x2 = Math.max(x2, b.x + b.width); y2 = Math.max(y2, b.y + b.height);
        });
        var w = Math.max(x2 - x1 + 2 * MARGINE, LATO_MINIMO);
        var h = Math.max(y2 - y1 + 2 * MARGINE, LATO_MINIMO);
        return [(x1 + x2) / 2 - w / 2, (y1 + y2) / 2 - h / 2, w, h];
    }

    function disegna(comune, lato) {
        while (segni.firstChild) { segni.removeChild(segni.firstChild); }
        // Misure in proporzione al riquadro: restano leggibili a ogni zoom.
        var u = lato / 200;
        if (!richiesta) { return; }
        var r = centro(richiesta);
        if (comune && comune !== richiesta) {
            var c = centro(comune);
            var tratto = { x1: r.x, y1: r.y, x2: c.x, y2: c.y };
            elemento('line', Object.assign({ class: 'collegamento-fondo', 'stroke-width': 4.5 * u }, tratto));
            elemento('line', Object.assign({ class: 'collegamento', 'stroke-width': 2.5 * u,
                'stroke-dasharray': (6 * u) + ' ' + (4 * u) }, tratto));
            elemento('circle', { class: 'punto-candidato', cx: c.x, cy: c.y, r: 3.2 * u, 'stroke-width': 1.2 * u });
        }
        elemento('circle', { class: 'punto-richiesta', cx: r.x, cy: r.y, r: 3.6 * u, 'stroke-width': 1.2 * u });
        var etichetta = elemento('text', { class: 'etichetta-richiesta', x: r.x, y: r.y - 6 * u,
            'font-size': 9 * u, 'stroke-width': 2.4 * u });
        etichetta.textContent = 'Richiesta';
    }

    var mostrato;
    function scegli(radio) {
        mostrato = radio;
        Array.prototype.forEach.call(svg.querySelectorAll('a[aria-current]'), function (a) {
            a.removeAttribute('aria-current');
        });
        var nome = radio ? (radio.getAttribute('data-comune') || '') : '';
        // Il Centro PICUS lavora da remoto: la sua sede non si evidenzia mai, anche se manca il comune della richiesta.
        var remoto = radio && radio.getAttribute('data-remoto') === 'true';
        var comune = remoto ? null : perNome[nome.toLowerCase()];
        if (comune) { comune.setAttribute('aria-current', 'true'); }
        var comuni = [richiesta, comune].filter(Boolean);
        if (!comuni.length) {
            // Uno zoom ancora in corso riporterebbe la mappa sul candidato precedente.
            if (animazione) { cancelAnimationFrame(animazione); animazione = null; }
            svg.setAttribute('viewBox', figura.getAttribute('data-regione'));
            disegna(null, 800);
            if (testo) { testo.textContent = remoto ? 'Il Centro PICUS lavora da remoto: la sua sede non conta.' : ''; }
            return;
        }
        var destinazione = riquadro(comuni);
        disegna(comune, Math.max(destinazione[2], destinazione[3]));
        inquadra(destinazione);
        if (testo) {
            testo.textContent = remoto ? 'Il Centro PICUS lavora da remoto: la sua sede non conta.'
                : comune === richiesta ? 'Il candidato scelto lavora nel comune della richiesta: ' + nome
                : comune ? 'Comune del candidato scelto: ' + nome : '';
        }
    }

    Array.prototype.forEach.call(document.querySelectorAll('input[name="providerId"]'), function (radio) {
        radio.addEventListener('change', function () { scegli(radio); });
    });
    function scelto() { return document.querySelector('input[name="providerId"]:checked'); }
    scegli(scelto());
    // Con Indietro il browser ripristina il radio scelto dopo questo script e senza emettere change.
    window.addEventListener('pageshow', function () {
        if (scelto() !== mostrato) { scegli(scelto()); }
    });
})();
