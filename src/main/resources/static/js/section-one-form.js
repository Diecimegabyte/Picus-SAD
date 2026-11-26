// Form di rendicontazione (US-21, US-15): attiva la finestra di conferma di confirm.js solo sul pulsante di invio definitivo.
// Senza JavaScript entrambi i pulsanti inviano direttamente al proprio endpoint tramite formaction.
(function () {
    'use strict';

    document.querySelectorAll('.section-one-form, .quarterly-sheet-form').forEach(function (form) {
        form.querySelectorAll('button[type="submit"]').forEach(function (button) {
            button.addEventListener('click', function () {
                var message = button.getAttribute('data-submit-confirm');
                if (message) {
                    form.setAttribute('data-confirm', message);
                    form.setAttribute('data-confirm-ok', button.getAttribute('data-submit-confirm-ok') || 'Conferma');
                } else {
                    form.removeAttribute('data-confirm');
                    form.removeAttribute('data-confirm-ok');
                }
            });
        });
    });
})();
