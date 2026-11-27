// Form di invio delle comunicazioni (US-12a, US-24 AC 3): mostra il gruppo solo se serve, le esclusioni
// della scelta corrente e quanti riceveranno la comunicazione. Le sezioni nascoste sono disabilitate e non vengono inviate.
(function () {
    'use strict';

    var form = document.querySelector('.communication-form');
    if (!form) { return; }
    var radios = form.querySelectorAll('[data-audience]');
    var picker = form.querySelector('[data-group-picker]');
    var group = picker ? picker.querySelector('select') : null;

    function currentKey() {
        var checked = form.querySelector('[data-audience]:checked');
        if (!checked) { return ''; }
        return checked.value === 'GRUPPO' ? (group ? group.value : '') : checked.value;
    }

    function updateCount(section) {
        var counter = section.querySelector('[data-recipient-count]');
        if (!counter) { return; }
        var total = Number(counter.dataset.total);
        var checked = section.querySelectorAll('input[type=checkbox]:checked').length;
        // Nelle esclusioni la spunta toglie un destinatario; con «operatori scelti» (data-select) lo aggiunge.
        var kept = section.hasAttribute('data-select') ? checked : total - checked;
        counter.textContent = 'Riceveranno la comunicazione ' + kept + (kept === 1 ? ' destinatario' : ' destinatari') + ' su ' + total + '.';
    }

    function apply() {
        var checked = form.querySelector('[data-audience]:checked');
        if (picker) { picker.hidden = !checked || checked.value !== 'GRUPPO'; }
        var key = currentKey();
        form.querySelectorAll('[data-choice]').forEach(function (section) {
            var on = section.dataset.choice === key;
            section.hidden = !on;
            section.disabled = !on;
            if (on) { updateCount(section); }
        });
    }

    radios.forEach(function (r) { r.addEventListener('change', apply); });
    if (group) { group.addEventListener('change', apply); }
    form.addEventListener('change', function (e) {
        if (e.target.matches('input[type=checkbox]')) { updateCount(e.target.closest('[data-choice]')); }
    });
    apply();
})();
