// Modulo esito appuntamento (US-41): mostra i motivi solo se «Non svolto», e il testo libero solo se «Altro».
// I campi nascosti sono disabilitati e non vengono inviati. Senza JavaScript tutto resta visibile e il server
// applica le stesse regole in base alle scelte effettuate.
(function () {
    'use strict';

    var form = document.querySelector('[data-outcome-form]');
    if (!form) { return; }

    var outcomeRadios = form.querySelectorAll('[data-outcome]');
    var reasonRadios = form.querySelectorAll('[data-not-held-reason]');
    var notHeldGroup = form.querySelector('[data-outcome-fields="NON_SVOLTO"]');
    var otherGroup = form.querySelector('[data-reason-fields="ALTRO"]');

    function apply() {
        var checkedOutcome = form.querySelector('[data-outcome]:checked');
        var isNotHeld = checkedOutcome && checkedOutcome.value === 'NON_SVOLTO';
        if (notHeldGroup) {
            notHeldGroup.hidden = !isNotHeld;
            notHeldGroup.disabled = !isNotHeld;
        }
        var checkedReason = form.querySelector('[data-not-held-reason]:checked');
        var isOther = isNotHeld && checkedReason && checkedReason.value === 'ALTRO';
        if (otherGroup) {
            otherGroup.hidden = !isOther;
            otherGroup.querySelectorAll('textarea, input').forEach(function (el) {
                el.disabled = !isOther;
            });
        }
    }

    outcomeRadios.forEach(function (radio) { radio.addEventListener('change', apply); });
    reasonRadios.forEach(function (radio) { radio.addEventListener('change', apply); });
    apply();
})();
