// Form dei gruppi destinatari (US-24): mostra solo la sezione della combinazione scelta di destinatari e composizione.
// Le sezioni nascoste sono anche disabilitate, così i loro campi non vengono inviati.
(function () {
    'use strict';

    var form = document.querySelector('.recipient-group-form');
    if (!form) { return; }
    var target = form.querySelector('[data-group-target]');
    var compositions = form.querySelectorAll('[data-group-composition]');

    function composition() {
        var checked = form.querySelector('[data-group-composition]:checked');
        return checked ? checked.value : '';
    }

    function apply() {
        var chosen = composition();
        form.querySelectorAll('[data-target][data-composition]').forEach(function (section) {
            var on = section.dataset.target === target.value && section.dataset.composition === chosen;
            section.hidden = !on;
            if (section.tagName === 'FIELDSET') {
                section.disabled = !on;
            } else {
                section.querySelectorAll('select, input').forEach(function (field) { field.disabled = !on; });
            }
        });
    }

    target.addEventListener('change', apply);
    compositions.forEach(function (radio) { radio.addEventListener('change', apply); });
    apply();
})();
