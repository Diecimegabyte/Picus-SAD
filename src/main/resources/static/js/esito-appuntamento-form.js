// Modulo esito appuntamento (US-41): mostra i motivi solo se «Non svolto».
// Il gruppo nascosto è disabilitato e non viene inviato. Senza JavaScript tutto resta visibile e il server
// applica le stesse regole in base alle scelte effettuate.
(function () {
    'use strict';

    var form = document.querySelector('[data-outcome-form]');
    if (!form) { return; }

    var outcomeRadios = form.querySelectorAll('[data-outcome]');
    var notHeldGroup = form.querySelector('[data-outcome-fields="NON_SVOLTO"]');

    function apply() {
        var checkedOutcome = form.querySelector('[data-outcome]:checked');
        var isNotHeld = checkedOutcome && checkedOutcome.value === 'NON_SVOLTO';
        if (notHeldGroup) {
            notHeldGroup.hidden = !isNotHeld;
            notHeldGroup.disabled = !isNotHeld;
        }
    }

    outcomeRadios.forEach(function (radio) { radio.addEventListener('change', apply); });
    apply();
})();