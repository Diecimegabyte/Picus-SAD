// Aggiunge «Mostra» ai campi password con data-mostra: chi scrive lentamente può controllare cosa ha digitato.
// Il pulsante nasce qui, così senza JavaScript non resta un controllo che non fa nulla.
(function () {
    'use strict';

    document.querySelectorAll('input[type="password"][data-mostra]').forEach(function (input) {
        var wrapper = document.createElement('span');
        wrapper.className = 'password-field';
        input.parentNode.insertBefore(wrapper, input);
        wrapper.appendChild(input);

        var button = document.createElement('button');
        button.type = 'button';
        button.className = 'password-toggle';
        button.setAttribute('aria-controls', input.id);
        // Il nome accessibile dice anche quale campo: «Mostra password». Niente aria-pressed, perché il testo cambia già.
        button.textContent = 'Mostra';
        button.setAttribute('aria-label', 'Mostra password');
        wrapper.appendChild(button);

        button.addEventListener('click', function () {
            var visible = input.type === 'password';
            input.type = visible ? 'text' : 'password';
            button.textContent = visible ? 'Nascondi' : 'Mostra';
            button.setAttribute('aria-label', visible ? 'Nascondi password' : 'Mostra password');
        });

        // Prima dell'invio il campo torna nascosto: il browser non salva la password come testo semplice.
        if (input.form) {
            input.form.addEventListener('submit', function () { input.type = 'password'; });
        }
    });
}());
