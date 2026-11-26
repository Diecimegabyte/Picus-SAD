// Form di Sezione 1 (US-21): attiva la finestra di conferma di confirm.js solo sul pulsante di invio definitivo.
// Senza JavaScript entrambi i pulsanti inviano direttamente al proprio endpoint tramite formaction.
(function () {
    'use strict';

    var form = document.querySelector('.section-one-form');
    if (!form) { return; }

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
})();
