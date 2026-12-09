// Form della scheda operatore (US-06): ricerca dei comuni coperti e conteggio per provincia.
// Senza JavaScript la ricerca resta nascosta e tutte le province e le caselle restano usabili.
(function () {
    'use strict';

    var form = document.querySelector('.operator-sheet-form');
    if (!form) { return; }
    var wrap = form.querySelector('[data-cerca-wrap]');
    var input = form.querySelector('[data-cerca-comuni]');
    var vuoto = form.querySelector('[data-nessun-risultato]');
    if (!wrap || !input || !vuoto) { return; }
    var province = form.querySelectorAll('details[data-provincia]');

    function conteggio(n) {
        return n === 0 ? 'nessuno selezionato' : n + (n === 1 ? ' selezionato' : ' selezionati');
    }

    function aggiornaConteggio(provincia) {
        var n = provincia.querySelectorAll('input[type="checkbox"]:checked').length;
        provincia.querySelector('[data-conteggio]').textContent = conteggio(n);
    }

    // Nasconde i comuni che non contengono il testo; apre le province che ne hanno ancora.
    function filtra() {
        var cerca = input.value.trim().toLowerCase();
        var trovati = 0;
        province.forEach(function (provincia) {
            var visibili = 0;
            provincia.querySelectorAll('li[data-nome]').forEach(function (voce) {
                var ok = cerca === '' || voce.dataset.nome.indexOf(cerca) !== -1;
                voce.hidden = !ok;
                if (ok) { visibili++; }
            });
            provincia.hidden = visibili === 0;
            if (cerca !== '' && visibili > 0) { provincia.open = true; }
            trovati += visibili;
        });
        vuoto.hidden = trovati > 0 || cerca === '';
    }

    wrap.hidden = false;
    input.addEventListener('input', filtra);
    // Invio nella ricerca non deve inviare la scheda a metà (come nel form dei gruppi).
    input.addEventListener('keydown', function (e) { if (e.key === 'Enter') { e.preventDefault(); } });
    province.forEach(function (provincia) {
        provincia.addEventListener('change', function () { aggiornaConteggio(provincia); });
    });
})();
