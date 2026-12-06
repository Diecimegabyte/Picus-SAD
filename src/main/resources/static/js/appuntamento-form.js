// Pagina dell'appuntamento (US-36): mostra solo i campi della modalità scelta, «Se in presenza» oppure «Se a distanza».
// I campi nascosti sono disabilitati e non vengono inviati. Senza JavaScript si vedono entrambi i gruppi e il server
// tiene solo quelli della modalità scelta.
(function () {
    'use strict';

    var form = document.querySelector('[data-appointment-form]');
    if (!form) { return; }
    var radios = form.querySelectorAll('[data-mode]');
    var empty = form.querySelector('[data-mode-empty]');

    function apply() {
        var checked = form.querySelector('[data-mode]:checked');
        var mode = checked ? checked.value : '';
        form.querySelectorAll('[data-mode-fields]').forEach(function (group) {
            var on = group.dataset.modeFields === mode;
            group.hidden = !on;
            group.disabled = !on;
        });
        form.querySelectorAll('[data-mode-any]').forEach(function (note) { note.hidden = !mode; });
        if (empty) { empty.hidden = Boolean(mode); }
    }

    radios.forEach(function (radio) { radio.addEventListener('change', apply); });
    apply();
})();
