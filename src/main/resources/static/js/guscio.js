// Guscio delle pagine (DESIGN.md, Menu account): miglioramento progressivo, senza JavaScript il menu account
// è un <details> nativo che si apre e si chiude da solo.
(function () {
    'use strict';

    document.addEventListener('DOMContentLoaded', function () {
        // Menu account e «Altro» della barra del telefono: Esc li chiude e riporta il focus sul pulsante,
        // un clic fuori li chiude, aprirne uno chiude l'altro.
        var menus = document.querySelectorAll('details.account, details.tab-more');
        menus.forEach(function (menu) {
            menu.addEventListener('toggle', function () {
                if (menu.open) { menus.forEach(function (other) { if (other !== menu) { other.open = false; } }); }
            });
        });
        document.addEventListener('keydown', function (e) {
            if (e.key !== 'Escape') { return; }
            menus.forEach(function (menu) {
                if (menu.open) { menu.open = false; menu.querySelector('summary').focus(); }
            });
        });
        document.addEventListener('click', function (e) {
            menus.forEach(function (menu) { if (menu.open && !menu.contains(e.target)) { menu.open = false; } });
        });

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
