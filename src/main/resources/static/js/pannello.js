// Pannello laterale di dettaglio (DESIGN.md, Pannello laterale di dettaglio): dalla coda del Banco e dalle richieste
// dell'OPT un clic sul numero della richiesta apre il dettaglio senza lasciare l'elenco.
//
// Miglioramento progressivo e nessun cambio al server: il pannello carica la stessa pagina di dettaglio
// (GET /banco/requests/{id}, GET /opt/requests/{id}) e ne mostra il contenuto. Le azioni sono i form di quella pagina:
// si inviano come sempre, con il token CSRF già nel form e la conferma di static/js/confirm.js. Senza JavaScript, o con
// Ctrl/clic centrale, il link apre la pagina intera.
(function () {
    'use strict';

    var DETAIL = /^\/(banco|opt)\/requests\/[0-9a-f-]{36}$/i;
    var drawer, scrim, body, title, full, lastTrigger;

    function icon(name) {
        return '<svg class="ico" viewBox="0 0 24 24" aria-hidden="true" focusable="false"><use href="#i-' + name + '"></use></svg>';
    }

    function build() {
        scrim = document.createElement('div');
        scrim.className = 'scrim';
        drawer = document.createElement('aside');
        drawer.className = 'drawer';
        drawer.setAttribute('role', 'dialog');
        drawer.setAttribute('aria-modal', 'true');
        drawer.setAttribute('aria-labelledby', 'drawer-title');
        drawer.hidden = true;
        drawer.innerHTML = '<div class="drawer-head"><div><p class="small" id="drawer-title">Dettaglio della richiesta</p>'
            + '<a class="drawer-full" href="#">Apri a pagina intera</a></div>'
            + '<button type="button" class="icon-btn" data-close aria-label="Chiudi il dettaglio">' + icon('x') + '</button></div>'
            + '<div class="drawer-body" tabindex="-1"></div>';
        document.body.appendChild(scrim);
        document.body.appendChild(drawer);
        body = drawer.querySelector('.drawer-body');
        title = drawer.querySelector('#drawer-title');
        full = drawer.querySelector('.drawer-full');
        scrim.addEventListener('click', close);
        drawer.querySelector('[data-close]').addEventListener('click', close);
        document.addEventListener('keydown', function (e) {
            if (!document.body.classList.contains('drawer-open')) { return; }
            if (e.key === 'Escape' && !document.querySelector('dialog[open]')) { close(); return; }
            if (e.key === 'Tab') { cycleFocus(e); }
        });
    }

    // Pannello modale davvero (revisione della PR #207): mentre è aperto il resto della pagina è inerte, quindi né il
    // Tab né il clic né le tecnologie assistive lo raggiungono. Restano attivi i dialog di conferma (confirm.js).
    var inerted = [];
    function setBackgroundInert(on) {
        if (on) {
            Array.prototype.forEach.call(document.body.children, function (el) {
                if (el === drawer || el === scrim || el.tagName === 'DIALOG' || el.tagName === 'SCRIPT' || el.inert) { return; }
                el.inert = true;
                inerted.push(el);
            });
        } else {
            inerted.forEach(function (el) { el.inert = false; });
            inerted = [];
        }
    }

    // Tab e Maiusc+Tab girano dentro il pannello: dall'ultimo elemento si torna al primo e viceversa.
    function cycleFocus(e) {
        if (document.querySelector('dialog[open]')) { return; }
        var items = Array.prototype.filter.call(
            drawer.querySelectorAll('a[href], button:not([disabled]), input:not([disabled]):not([type=hidden]), select:not([disabled]), textarea:not([disabled]), [tabindex]:not([tabindex="-1"])'),
            function (el) { return el.getClientRects().length > 0 && !el.closest('[hidden]'); });
        if (!items.length) { e.preventDefault(); body.focus(); return; }
        var first = items[0], last = items[items.length - 1], active = document.activeElement;
        if (e.shiftKey && (active === first || active === body || !drawer.contains(active))) { e.preventDefault(); last.focus(); }
        else if (!e.shiftKey && (active === last || !drawer.contains(active))) { e.preventDefault(); first.focus(); }
    }

    function close() {
        setBackgroundInert(false);
        document.body.classList.remove('drawer-open');
        setTimeout(function () { if (!document.body.classList.contains('drawer-open')) { drawer.hidden = true; body.innerHTML = ''; } }, 350);
        if (lastTrigger) { lastTrigger.focus(); }
    }

    function open(link) {
        lastTrigger = link;
        if (!drawer) { build(); }
        title.textContent = link.textContent.trim() || 'Dettaglio della richiesta';
        full.href = link.href;
        body.innerHTML = '<p class="empty">Carico il dettaglio…</p>';
        drawer.hidden = false;
        setBackgroundInert(true);
        drawer.querySelector('[data-close]').focus();
        requestAnimationFrame(function () { document.body.classList.add('drawer-open'); });
        fetch(link.href, { credentials: 'same-origin', headers: { 'Accept': 'text/html' } })
            .then(function (r) {
                if (!r.ok || r.redirected) { throw new Error('stato ' + r.status); }
                return r.text();
            })
            .then(function (html) {
                var doc = new DOMParser().parseFromString(html, 'text/html');
                var main = doc.querySelector('main');
                if (!main) { throw new Error('nessun contenuto'); }
                // Il titolo viene dalla pagina caricata («Richiesta 00012 · Misura»), non dal testo del link cliccato,
                // che può essere «Visualizza la richiesta».
                var h1 = main.querySelector('h1');
                if (h1) {
                    // Senza il badge di stato, che il pannello mostra già sotto.
                    var copy = h1.cloneNode(true);
                    Array.prototype.forEach.call(copy.querySelectorAll('.state'), function (s) { s.remove(); });
                    title.textContent = copy.textContent.replace(/\s+/g, ' ').trim();
                }
                body.innerHTML = '';
                Array.prototype.forEach.call(main.children, function (child) { body.appendChild(document.importNode(child, true)); });
                // La mappa dei candidati (static/js/mappa-candidati.js) si avvia sul contenuto appena inserito.
                if (body.querySelector('.mappa-candidati')) {
                    var s = document.createElement('script');
                    var tag = doc.querySelector('script[src*="mappa-candidati"]');
                    s.src = tag ? tag.getAttribute('src') : '/js/mappa-candidati.js';
                    body.appendChild(s);
                }
                body.focus();
            })
            .catch(function () {
                // Se qualcosa va storto si apre la pagina intera: il dettaglio resta sempre raggiungibile.
                window.location.href = link.href;
            });
    }

    document.addEventListener('click', function (e) {
        var link = e.target.closest('main a[href]');
        if (!link || e.defaultPrevented || e.button !== 0 || e.ctrlKey || e.metaKey || e.shiftKey || e.altKey) { return; }
        var url = new URL(link.href, window.location.href);
        if (url.origin !== window.location.origin || !DETAIL.test(url.pathname)) { return; }
        if (link.closest('.drawer')) { return; }
        e.preventDefault();
        open(link);
    });
})();
