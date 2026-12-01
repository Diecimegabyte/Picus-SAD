// Guscio delle pagine (DESIGN.md, Menu account): miglioramento progressivo, senza JavaScript il menu account
// è un <details> nativo che si apre e si chiude da solo.
(function () {
    'use strict';

    document.addEventListener('DOMContentLoaded', function () {
        var account = document.querySelector('details.account');
        if (account) {
            // Esc chiude il menu e riporta il focus sul riquadro dell'account.
            document.addEventListener('keydown', function (e) {
                if (e.key === 'Escape' && account.open) {
                    account.open = false;
                    account.querySelector('summary').focus();
                }
            });
            // Un clic fuori dal menu lo chiude.
            document.addEventListener('click', function (e) {
                if (account.open && !account.contains(e.target)) { account.open = false; }
            });
        }

        // Modifiche non salvate: chi esce da una pagina con un form compilato a metà riceve un avviso.
        var dirty = false;
        document.querySelectorAll('main form[method="post"], main form[method="POST"]').forEach(function (form) {
            form.addEventListener('input', function () { dirty = true; });
            form.addEventListener('submit', function () { dirty = false; });
        });
        document.querySelectorAll('form[data-logout]').forEach(function (form) {
            form.addEventListener('submit', function (e) {
                if (dirty && !window.confirm('Hai modifiche non salvate in questa pagina. Uscire lo stesso?')) {
                    e.preventDefault();
                }
            });
        });

        // «/» porta alla ricerca dell'elenco in pagina, come nei gestionali.
        document.addEventListener('keydown', function (e) {
            var tag = (document.activeElement && document.activeElement.tagName) || '';
            if (e.key === '/' && !/input|textarea|select/i.test(tag) && !document.activeElement.isContentEditable) {
                var search = document.querySelector('.list-search input');
                if (search) { e.preventDefault(); search.focus(); }
            }
        });
    });
})();
