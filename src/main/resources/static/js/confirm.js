// Conferma prima delle azioni che non si annullano. Un form con data-confirm chiede conferma in una finestra.
// Senza JavaScript il form si invia comunque: i controlli lato server restano quelli di prima.
(function () {
    'use strict';

    var supportsDialog = typeof HTMLDialogElement === 'function';
    var dialog = null;
    var text = null;
    var okButton = null;
    var pending = null;   // form in attesa della risposta
    var trigger = null;   // pulsante che ha inviato il form: a lui torna il focus se si annulla

    // Invia il form senza passare di nuovo dalla conferma (il flag viene consumato nel listener sotto).
    function send(form, submitter) {
        form.dataset.confirmed = '1';
        if (typeof form.requestSubmit === 'function') {
            if (submitter) { form.requestSubmit(submitter); } else { form.requestSubmit(); }
        } else {
            delete form.dataset.confirmed;
            form.submit();
        }
    }

    function buildDialog() {
        dialog = document.createElement('dialog');
        dialog.className = 'confirm-dialog';
        dialog.setAttribute('aria-labelledby', 'confirm-title');
        dialog.setAttribute('aria-describedby', 'confirm-text');   // la conseguenza si annuncia insieme al titolo
        dialog.innerHTML = '<h2 id="confirm-title">Confermi?</h2>'
            + '<p class="confirm-text" id="confirm-text"></p>'
            + '<div class="confirm-actions">'
            + '<button type="button" value="cancel" class="confirm-cancel">Annulla</button>'
            + '<button type="button" class="confirm-ok">Conferma</button>'
            + '</div>';
        document.body.appendChild(dialog);

        text = dialog.querySelector('.confirm-text');
        okButton = dialog.querySelector('.confirm-ok');
        var cancelButton = dialog.querySelector('.confirm-cancel');

        cancelButton.addEventListener('click', function () { dialog.close(); });
        okButton.addEventListener('click', function () {
            var form = pending;
            var target = trigger;
            pending = null;   // chiusura confermata: il close sotto non deve riportare il focus
            dialog.close();
            send(form, target);
        });
        // Vale per Annulla ma anche per Esc: il focus torna al pulsante che aveva inviato il form.
        dialog.addEventListener('close', function () {
            if (pending && trigger && trigger.isConnected) { trigger.focus(); }
            pending = null;
            trigger = null;
        });
    }

    document.addEventListener('DOMContentLoaded', function () {
        if (supportsDialog) { buildDialog(); }
    });

    document.addEventListener('submit', function (event) {
        var form = event.target;
        if (!(form instanceof HTMLFormElement) || !form.hasAttribute('data-confirm')) { return; }
        if (form.dataset.confirmed) { delete form.dataset.confirmed; return; }

        event.preventDefault();
        var submitter = event.submitter || null;
        if (!supportsDialog) {
            if (window.confirm(form.dataset.confirm)) { send(form, submitter); }
            return;
        }
        pending = form;
        trigger = submitter;
        text.textContent = form.dataset.confirm;
        okButton.textContent = form.dataset.confirmOk || 'Conferma';
        dialog.showModal();
        dialog.querySelector('.confirm-cancel').focus();   // il default sicuro è annullare
    }, true);
})();
