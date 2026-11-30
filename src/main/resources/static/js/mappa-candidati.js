// Mappa nel dettaglio Banco: scegliendo un erogatore, la mappa si avvicina al suo comune.
// Senza JavaScript la mappa resta sulla provincia del candidato suggerito, come decide il server.
(function () {
    'use strict';

    var figura = document.querySelector('.mappa-candidati');
    var svg = figura && figura.querySelector('svg');
    if (!svg) { return; }
    var testo = document.getElementById('mappa-comune');
    // Lato minimo del riquadro, in unità del viewBox: attorno al comune restano visibili i confinanti.
    var LATO_MINIMO = 200;

    // I link dei comuni filtrano per nome (?q=Nome): lo stesso nome identifica il comune del candidato.
    var perNome = {};
    Array.prototype.forEach.call(svg.querySelectorAll('a'), function (a) {
        var nome = new URL(a.getAttribute('href'), window.location.href).searchParams.get('q');
        if (nome) { perNome[nome.toLowerCase()] = a; }
    });

    function avvicina(radio) {
        Array.prototype.forEach.call(svg.querySelectorAll('a[aria-current]'), function (a) {
            a.removeAttribute('aria-current');
        });
        var nome = radio ? (radio.getAttribute('data-comune') || '') : '';
        var comune = perNome[nome.toLowerCase()];
        if (!comune) {
            svg.setAttribute('viewBox', figura.getAttribute('data-regione'));
            if (testo) { testo.textContent = ''; }
            return;
        }
        comune.setAttribute('aria-current', 'true');
        var b = comune.getBBox();
        var w = Math.max(b.width, LATO_MINIMO);
        var h = Math.max(b.height, LATO_MINIMO);
        svg.setAttribute('viewBox', [b.x + b.width / 2 - w / 2, b.y + b.height / 2 - h / 2, w, h].join(' '));
        if (testo) { testo.textContent = 'Comune del candidato scelto: ' + nome; }
    }

    Array.prototype.forEach.call(document.querySelectorAll('input[name="providerId"]'), function (radio) {
        radio.addEventListener('change', function () { avvicina(radio); });
    });
    avvicina(document.querySelector('input[name="providerId"]:checked'));
})();
