// Form dei gruppi destinatari (US-24): mostra solo la sezione della combinazione scelta di destinatari e composizione.
// Le sezioni nascoste sono anche disabilitate, così i loro campi non vengono inviati.
(function () {
    'use strict';

    var form = document.querySelector('.recipient-group-form');
    if (!form) { return; }
    var target = form.querySelector('[data-group-target]');
    var composition = form.querySelector('[data-group-composition]');

    function apply() {
        form.querySelectorAll('[data-target][data-composition]').forEach(function (section) {
            var on = section.dataset.target === target.value && section.dataset.composition === composition.value;
            section.hidden = !on;
            if (section.tagName === 'FIELDSET') {
                section.disabled = !on;
            } else {
                section.querySelectorAll('select, input').forEach(function (field) { field.disabled = !on; });
            }
        });
    }

    target.addEventListener('change', apply);
    composition.addEventListener('change', apply);
    apply();
})();
