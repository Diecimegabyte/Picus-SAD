// Animazioni dell'apertura della pagina di benvenuto (shell/benvenuto.html): il titolo entra parola per parola e la
// mappa si accende da ovest a est. Nessun dato e nessun'altra animazione nel resto della pagina.
// Lo stile sta in static/css/benvenuto.css e si attiva solo con la classe js e senza «riduci movimento».
document.documentElement.classList.add('js');
document.addEventListener('DOMContentLoaded', function () {
    'use strict';

    // Titolo diviso in parole; la parola evidenziata resta intera con la sua sottolineatura.
    var h1 = document.querySelector('[data-split]'), i = 0;
    if (h1) {
        Array.prototype.slice.call(h1.childNodes).forEach(function (node) {
            if (node.nodeType === 3) {
                var frag = document.createDocumentFragment();
                node.textContent.split(/(\s+)/).forEach(function (part) {
                    if (!part) { return; }
                    if (/^\s+$/.test(part)) { frag.appendChild(document.createTextNode(part)); return; }
                    var w = document.createElement('span');
                    w.className = 'w';
                    w.style.setProperty('--i', i++);
                    w.textContent = part;
                    frag.appendChild(w);
                });
                h1.replaceChild(frag, node);
            } else if (node.nodeType === 1) {
                node.classList.add('w');
                node.style.setProperty('--i', i++);
            }
        });
    }

    // Mappa: ogni comune riceve un ritardo secondo la sua posizione, poi la classe lit fa partire l'accensione.
    var stage = document.getElementById('map-stage');
    if (stage) {
        stage.querySelectorAll('.mappa a path').forEach(function (path) {
            var b = path.getBBox();
            path.style.setProperty('--d', ((b.x + b.y * .6) / 1100 * 1.8).toFixed(2) + 's');
        });
        setTimeout(function () { stage.classList.add('lit'); }, 300);
    }
});
