// PICUS — mockup: guscio comune e piccole interazioni dimostrative. Nessun dato reale, nessuna chiamata al server.
(function () {
    'use strict';

    // Icone a tratto (24x24), disegnate per i mockup.
    var ICONS = {
        home: '<path d="M3 11l9-7 9 7"/><path d="M5 10v10h5v-6h4v6h5V10"/>',
        queue: '<rect x="3" y="4" width="18" height="4" rx="1"/><rect x="3" y="10" width="18" height="4" rx="1"/><rect x="3" y="16" width="12" height="4" rx="1"/>',
        clock: '<circle cx="12" cy="12" r="9"/><path d="M12 7v5l3 2"/>',
        users: '<circle cx="9" cy="8" r="3.5"/><path d="M2.5 20c.8-3.5 3.4-5.5 6.5-5.5s5.7 2 6.5 5.5"/><circle cx="17" cy="9" r="2.5"/><path d="M17 14.5c2.4 0 4 1.6 4.5 4.5"/>',
        book: '<path d="M4 5a2 2 0 012-2h13v16H6a2 2 0 00-2 2z"/><path d="M4 19V5"/><path d="M8 7h7"/>',
        map: '<path d="M9 4L3 6v14l6-2 6 2 6-2V4l-6 2z"/><path d="M9 4v14M15 6v14"/>',
        plus: '<path d="M12 5v14M5 12h14"/>',
        bell: '<path d="M6 16V11a6 6 0 0112 0v5l1.5 2h-15z"/><path d="M10 20a2 2 0 004 0"/>',
        check: '<path d="M5 12.5l4.5 4.5L19 7"/>',
        x: '<path d="M6 6l12 12M18 6L6 18"/>',
        chevron: '<path d="M9 6l6 6-6 6"/>',
        back: '<path d="M15 6l-6 6 6 6"/>',
        search: '<circle cx="11" cy="11" r="6.5"/><path d="M20 20l-4.2-4.2"/>',
        send: '<path d="M4 12l16-8-6 16-2.5-6.5z"/><path d="M11.5 13.5L20 4"/>',
        file: '<path d="M6 3h8l4 4v14H6z"/><path d="M14 3v4h4"/><path d="M9 13h6M9 17h4"/>',
        alert: '<path d="M12 3l9.5 17h-19z"/><path d="M12 10v4.5M12 17.5v.5"/>',
        info: '<circle cx="12" cy="12" r="9"/><path d="M12 11v6M12 7.5v.5"/>',
        shield: '<path d="M12 3l8 3v6c0 4.5-3.4 8.3-8 9-4.6-.7-8-4.5-8-9V6z"/><path d="M8.5 12l2.5 2.5 4.5-5"/>',
        hand: '<path d="M7 11V5.5a1.5 1.5 0 013 0V10"/><path d="M10 10V4.5a1.5 1.5 0 013 0V10"/><path d="M13 10V5.5a1.5 1.5 0 013 0V12"/><path d="M16 9.5a1.5 1.5 0 013 0V14c0 4-3 7-7 7s-6-2.5-7-5l-1.5-3.5a1.5 1.5 0 012.6-1.5L7 13"/>',
        chat: '<path d="M4 5h16v11H9l-5 4z"/>',
        compass: '<circle cx="12" cy="12" r="9"/><path d="M15.5 8.5l-2 5-5 2 2-5z"/>',
        heart: '<path d="M12 20s-7-4.5-8.5-9A4.5 4.5 0 0112 7a4.5 4.5 0 018.5 4c-1.5 4.5-8.5 9-8.5 9z"/>',
        apple: '<path d="M12 7c-1-2.5-3-3-3-3"/><path d="M8 8c-3 0-4.5 2.5-4.5 5.5S6 21 8.5 21c1.4 0 2-.6 3.5-.6s2.1.6 3.5.6c2.5 0 5-4.5 5-7.5S19 8 16 8c-1.5 0-2.6.7-4 .7S9.5 8 8 8z"/>',
        wallet: '<rect x="3" y="6" width="18" height="13" rx="2"/><path d="M16 12.5h2"/><path d="M3 9h18"/>',
        school: '<path d="M2 9l10-5 10 5-10 5z"/><path d="M6 11v5c2 2 10 2 12 0v-5"/>',
        briefcase: '<rect x="3" y="7" width="18" height="13" rx="2"/><path d="M9 7V5h6v2"/><path d="M3 12h18"/>',
        cross: '<rect x="4" y="4" width="16" height="16" rx="3"/><path d="M12 8v8M8 12h8"/>',
        scale: '<path d="M12 4v16M7 20h10"/><path d="M5 8h14"/><path d="M5 8l-3 6a3 3 0 006 0zM19 8l-3 6a3 3 0 006 0z"/>',
        dots: '<circle cx="6" cy="12" r="1.3"/><circle cx="12" cy="12" r="1.3"/><circle cx="18" cy="12" r="1.3"/>',
        key: '<circle cx="8" cy="15" r="4"/><path d="M10.8 12.2L20 3"/><path d="M17 6l3 3"/><path d="M15 8l2 2"/>',
        logout: '<path d="M15 4h4v16h-4"/><path d="M10 8l-4 4 4 4"/><path d="M6 12h10"/>',
        eye: '<path d="M2 12s3.5-7 10-7 10 7 10 7-3.5 7-10 7S2 12 2 12z"/><circle cx="12" cy="12" r="3"/>',
        filter: '<path d="M4 5h16l-6 7v6l-4 2v-8z"/>',
        sparkle: '<path d="M12 3l1.8 5.2L19 10l-5.2 1.8L12 17l-1.8-5.2L5 10l5.2-1.8z"/>',
        arrowUp: '<path d="M12 19V5"/><path d="M6 11l6-6 6 6"/>',
        arrowDown: '<path d="M12 5v14"/><path d="M6 13l6 6 6-6"/>',
        arrowUpDown: '<path d="M8 20V4"/><path d="M4 8l4-4 4 4"/><path d="M16 4v16"/><path d="M12 16l4 4 4-4"/>'
    };

    function icon(name, extra) {
        return '<svg class="ico' + (extra ? ' ' + extra : '') + '" viewBox="0 0 24 24" aria-hidden="true">' + (ICONS[name] || '') + '</svg>';
    }
    window.picusIcon = icon;

    // Sostituisce <i data-icon="nome"></i> con l'icona.
    function hydrateIcons(root) {
        (root || document).querySelectorAll('i[data-icon]').forEach(function (el) {
            el.outerHTML = icon(el.dataset.icon, el.className);
        });
    }

    var MENUS = {
        banco: {
            label: 'Banco',
            user: { name: 'Maria Rossi', initials: 'MR', role: 'Operatrice del Banco' },
            sections: [
                { items: [
                    { id: 'home', href: 'index.html', label: 'Scrivania', icon: 'home' },
                    { id: 'richieste', href: 'richieste.html', label: 'Coda richieste', short: 'Coda', icon: 'queue', count: 4 },
                    { id: 'storico', href: 'storico.html', label: 'Storico', icon: 'clock' }
                ] },
                { title: 'Rete', items: [
                    { id: 'offerta', href: 'offerta.html', label: 'Offerta delle OPT', short: 'Mappa', icon: 'map' },
                    { id: 'operatori', href: 'operatori.html', label: 'Operatori', icon: 'briefcase' },
                    { id: 'catalogo', href: 'catalogo.html', label: 'Catalogo misure', short: 'Catalogo', icon: 'book' }
                ] },
                { title: 'Rendicontazione', items: [
                    { id: 'schede', href: 'schede.html', label: 'Schede operatori', short: 'Schede', icon: 'file', count: 2, countLabel: 'da sollecitare' },
                    { id: 'sezione1', href: 'sezione-1.html', label: 'Persone raggiunte dalle OPT', short: 'Persone', icon: 'scale' },
                    { id: 'riepilogo', href: 'riepilogo.html', label: 'Riepilogo per il portale', icon: 'arrowDown' }
                ] },
                { title: 'Comunicazioni', items: [
                    { id: 'comunicazioni', href: 'comunicazioni.html', label: 'Comunicazioni', short: 'Invia', icon: 'send' }
                ] }
            ],
            tabs: ['home', 'richieste', 'offerta', 'schede', 'comunicazioni'],
            help: { title: 'Coda equa', text: 'Le richieste si prendono in carico in ordine di arrivo. Il sistema suggerisce, tu decidi.' }
        },
        opt: {
            label: 'OPT',
            user: { name: 'Parrocchia Santa Lucia', initials: 'SL', role: 'Operatore OPT' },
            sections: [
                { items: [
                    { id: 'home', href: 'index.html', label: 'Home', icon: 'home' },
                    { id: 'nuova', href: 'nuova-richiesta.html', label: 'Nuova richiesta', short: 'Nuova', icon: 'plus' },
                    { id: 'richieste', href: 'richieste.html', label: 'Le mie richieste', short: 'Richieste', icon: 'file', count: 2 },
                    { id: 'proposte', href: 'proposte.html', label: 'Proposte ricevute', short: 'Proposte', icon: 'hand', count: 1, countLabel: 'da rispondere' },
                    { id: 'storico', href: 'storico.html', label: 'Storico', icon: 'clock' }
                ] },
                { title: 'La mia organizzazione', items: [
                    { id: 'misure', href: 'misure.html', label: 'Misure e capacità', icon: 'apple' },
                    { id: 'sezione1', href: 'sezione-1.html', label: 'Persone raggiunte', short: 'Persone', icon: 'scale' }
                ] },
                { title: 'Avvisi', items: [
                    { id: 'notifiche', href: 'notifiche.html', label: 'Notifiche', icon: 'bell', count: 2, countLabel: 'nuove' },
                    { id: 'comunicazioni', href: 'comunicazioni.html', label: 'Comunicazioni', short: 'Avvisi', icon: 'chat', count: 2, countLabel: 'non lette' }
                ] }
            ],
            tabs: ['home', 'nuova', 'richieste', 'proposte', 'comunicazioni'],
            help: { title: 'Serve aiuto?', text: 'Il Banco risponde dal lunedì al venerdì, 9–17. Non scrivere mai nomi o dati degli assistiti.' }
        },
        operatore: {
            label: 'Operatore',
            user: { name: 'Luca Esposito', initials: 'LE', role: 'Operatore pagato dal Banco' },
            sections: [
                { items: [
                    { id: 'home', href: 'index.html', label: 'La mia area', short: 'Home', icon: 'home' },
                    { id: 'proposte', href: 'proposte.html', label: 'Proposte ricevute', short: 'Proposte', icon: 'hand', count: 1, countLabel: 'da rispondere' },
                    { id: 'storico', href: 'storico.html', label: 'Storico', icon: 'clock' }
                ] },
                { title: 'Rendicontazione', items: [
                    { id: 'scheda', href: 'scheda.html', label: 'Scheda trimestrale', short: 'Scheda', icon: 'file' }
                ] },
                { title: 'Avvisi', items: [
                    { id: 'comunicazioni', href: 'comunicazioni.html', label: 'Comunicazioni', short: 'Avvisi', icon: 'chat', count: 1, countLabel: 'non lette' }
                ] }
            ],
            tabs: ['home', 'proposte', 'scheda', 'comunicazioni'],
            help: { title: 'I tuoi dati sono protetti', text: 'La scheda in bozza la vedi solo tu. Il Banco la legge solo dopo che l\'hai firmata e inviata.' }
        },
        admin: {
            label: 'Amministrazione',
            user: { name: 'Giulia Ferrara', initials: 'GF', role: 'Amministratrice account' },
            sections: [
                { items: [
                    { id: 'home', href: 'index.html', label: 'Account e accessi', short: 'Account', icon: 'users' },
                    { id: 'nuovo', href: 'nuovo-account.html', label: 'Nuovo account', short: 'Nuovo', icon: 'plus' },
                    { id: 'importa', href: 'importa.html', label: 'Importa da CSV', short: 'Importa', icon: 'arrowUp' },
                    { id: 'registro', href: 'registro.html', label: 'Registro (anteprima US-35)', short: 'Registro', icon: 'shield' }
                ] }
            ],
            tabs: ['home', 'nuovo', 'importa', 'registro'],
            help: { title: 'Solo tu', text: 'Creare, modificare e revocare account è riservato a questo ruolo. Ogni operazione resta nel registro.' }
        }
    };

    function buildShell() {
        var body = document.body;
        var role = body.dataset.role;
        var menu = MENUS[role];
        var main = document.querySelector('main');
        if (!menu || !main) { return; }
        var current = body.dataset.page;
        var root = body.dataset.root || '';

        var side = '<nav class="side" aria-label="Menu ' + menu.label + '"><p class="role">Area ' + menu.label + '</p>';
        menu.sections.forEach(function (section) {
            if (section.title) { side += '<p class="section">' + section.title + '</p>'; }
            section.items.forEach(function (item) {
                side += '<a class="nav-link" href="' + item.href + '"' + (item.id === current ? ' aria-current="page"' : '') + '>'
                    + icon(item.icon) + '<span>' + item.label + '</span>'
                    + (item.count ? '<span class="count" aria-label="' + item.count + ' ' + (item.countLabel || 'da gestire') + '">' + item.count + '</span>' : '') + '</a>';
            });
        });
        side += '<div class="help"><strong>' + menu.help.title + '</strong>' + menu.help.text + '</div></nav>';

        var all = [].concat.apply([], menu.sections.map(function (s) { return s.items; }));
        var tabs = '<nav class="tabbar" aria-label="Menu rapido">';
        menu.tabs.forEach(function (id) {
            var item = all.filter(function (i) { return i.id === id; })[0];
            tabs += '<a href="' + item.href + '"' + (id === current ? ' aria-current="page"' : '') + '>' + icon(item.icon)
                + '<span>' + (item.short || item.label) + '</span>'
                + (item.count ? '<span class="count">' + item.count + '</span>' : '') + '</a>';
        });
        tabs += '</nav>';

        var top = '<header class="topbar">'
            + '<a class="wordmark" href="index.html" aria-label="PICUS, home">PIC<span>US</span></a>'
            + '<span class="tag">Programma Integrativo<br>Contro Urgenze Sociali</span>'
            + '<span class="spacer"></span>'
            + '<button class="icon-btn" type="button" data-toast="Nessuna notifica nuova oltre a quelle in pagina." aria-label="Notifiche, 2 nuove">' + icon('bell') + '<span class="dot"></span></button>'
            + '<div class="me-wrap">'
            + '<button class="me" type="button" id="me-btn" aria-haspopup="true" aria-expanded="false" aria-controls="me-menu" aria-label="Menu account di ' + menu.user.name + '">'
            + '<span class="avatar" aria-hidden="true">' + menu.user.initials + '</span>'
            + '<span><strong>' + menu.user.name + '</strong><small>' + menu.user.role + '</small></span>'
            + '</button>'
            + '<div class="me-menu" id="me-menu" hidden>'
            + '<p class="me-id"><strong>' + menu.user.name + '</strong><small>' + menu.user.role + ' · Area ' + menu.label + '</small></p>'
            // Nell'app: <form th:action="@{/logout}" method="post"> con token CSRF, come in fragments/layout.html.
            + '<a class="me-item" href="' + root + 'cambia-password.html">' + icon('key') + '<span>Cambia password</span></a>'
            + '<form method="post" action="' + root + 'login.html" data-logout><button class="me-item" type="submit">' + icon('logout') + '<span>Esci da PICUS</span></button></form>'
            + '</div></div>'
            + '</header>';
        side = side.replace('</nav>', '<form method="post" action="' + root + 'login.html" data-logout class="side-logout"><button class="nav-link" type="submit">' + icon('logout') + '<span>Esci</span></button></form></nav>');

        var app = document.createElement('div');
        app.className = 'app';
        app.innerHTML = top + side;
        main.parentNode.insertBefore(app, main);
        main.classList.add('main');
        main.id = 'contenuto';
        app.appendChild(main);
        app.insertAdjacentHTML('beforeend', tabs);
        body.insertAdjacentHTML('afterbegin', '<a class="skip" href="#contenuto">Vai al contenuto</a>');

        // Menu account: si apre col clic, si chiude con Esc o cliccando fuori.
        var meBtn = document.getElementById('me-btn'), meMenu = document.getElementById('me-menu');
        function setMenu(open) { meMenu.hidden = !open; meBtn.setAttribute('aria-expanded', String(open)); if (open) { meMenu.querySelector('a, button').focus(); } }
        meBtn.addEventListener('click', function () { setMenu(meMenu.hidden); });
        document.addEventListener('click', function (e) { if (!meMenu.hidden && !e.target.closest('.me-wrap')) { setMenu(false); } });
        document.addEventListener('keydown', function (e) { if (e.key === 'Escape' && !meMenu.hidden) { setMenu(false); meBtn.focus(); } });

        // Esci: se in pagina ci sono modifiche non salvate (persone raggiunte, scheda), lo dice prima di uscire.
        document.querySelectorAll('form[data-logout]').forEach(function (f) {
            f.addEventListener('submit', function (e) {
                e.preventDefault();
                var saved = document.getElementById('saved');
                if (saved && /non salvate/i.test(saved.textContent)
                    && !window.confirm('Hai modifiche non salvate in questa pagina. Uscire lo stesso?')) { return; }
                window.location.href = root + 'login.html?logout';
            });
        });

        // «/» porta alla ricerca dell'elenco in pagina (non c'è una ricerca globale: vedi revisione.html).
        document.addEventListener('keydown', function (e) {
            if (e.key === '/' && !/input|textarea|select/i.test(document.activeElement.tagName)) {
                var s = document.querySelector('.list-search input');
                if (s && s.offsetParent) { e.preventDefault(); s.focus(); }
            }
        });
    }

    // Ritardo a cascata per gli elementi che entrano.
    function stagger() {
        document.querySelectorAll('.reveal').forEach(function (group) {
            Array.prototype.forEach.call(group.children, function (child, i) { child.style.setProperty('--i', i); });
        });
    }

    // Numeri che salgono fino al valore.
    function counters() {
        var reduce = window.matchMedia('(prefers-reduced-motion: reduce)').matches;
        document.querySelectorAll('[data-count]').forEach(function (el) {
            var target = Number(el.dataset.count);
            if (reduce) { el.textContent = target; return; }
            var start = performance.now();
            function frame(now) {
                var t = Math.min(1, (now - start) / 900);
                el.textContent = Math.round(target * (1 - Math.pow(1 - t, 3)));
                if (t < 1) { requestAnimationFrame(frame); }
            }
            requestAnimationFrame(frame);
        });
    }

    var toastBox;
    function toast(text) {
        if (!toastBox) {
            toastBox = document.createElement('div');
            toastBox.className = 'toasts';
            toastBox.setAttribute('role', 'status');
            toastBox.setAttribute('aria-live', 'polite');
            document.body.appendChild(toastBox);
        }
        var el = document.createElement('div');
        el.className = 'toast';
        el.innerHTML = icon('check') + '<span>' + text + '</span>';
        toastBox.appendChild(el);
        setTimeout(function () {
            el.classList.add('leaving');
            el.addEventListener('animationend', function () { el.remove(); });
        }, 3800);
    }
    window.picusToast = toast;

    function wireToasts() {
        document.addEventListener('click', function (e) {
            var t = e.target.closest('[data-toast]');
            if (t) { e.preventDefault(); toast(t.dataset.toast); }
        });
    }

    // Filtri a pillola: mostrano le righe con data-status corrispondente.
    function wireFilters() {
        document.querySelectorAll('[data-filter-group]').forEach(function (group) {
            var target = document.querySelector(group.dataset.filterGroup);
            group.addEventListener('click', function (e) {
                var chip = e.target.closest('.chip');
                if (!chip) { return; }
                group.querySelectorAll('.chip').forEach(function (c) { c.setAttribute('aria-pressed', String(c === chip)); });
                var value = chip.dataset.value;
                target.querySelectorAll('[data-status]').forEach(function (row) {
                    var show = value === 'all' || row.dataset.status.split(' ').indexOf(value) >= 0;
                    row.dataset.chipOut = show ? '' : '1';
                    refreshHidden(row);
                    if (!row.hidden) { row.style.animation = 'none'; row.offsetHeight; row.style.animation = 'rise .4s var(--ease) both'; }
                });
                target.dispatchEvent(new CustomEvent('list:changed'));
            });
        });
    }

    // Un elemento è nascosto se lo esclude il filtro a pillola o la ricerca.
    function refreshHidden(item) {
        item.hidden = item.dataset.chipOut === '1' || item.dataset.searchOut === '1';
    }

    /*
     * Elenchi: ricerca, ordinamento con clic sul nome del campo, freccia su/giù, «Azzera filtri».
     *
     * <div class="list-tools" data-for="#id-elenco" data-fields="chiave:Etichetta:tipo,..." data-default="chiave:asc"
     *      data-placeholder="Cerca …"></div>
     * - Tabella: le intestazioni <th data-sort-key="chiave" data-sort-type="tipo"> diventano pulsanti di ordinamento.
     * - Altri elenchi: i figli diretti sono gli elementi; sopra compaiono i pulsanti dei campi.
     * Valori di ordinamento: attributo data-sort-<chiave> dell'elemento; per le tabelle, il testo della colonna.
     * Tipi: text, num, date (valore ISO). Gli elementi con data-list-ignore restano fermi in fondo.
     */
    function normalize(s) {
        return String(s || '').toLowerCase().normalize('NFD').replace(/[̀-ͯ]/g, '');
    }

    function setupListTools(tools) {
        if (tools.dataset.ready) { return; }
        tools.dataset.ready = '1';
        var target = document.querySelector(tools.dataset.for);
        if (!target) { return; }
        var isTable = target.tagName === 'TABLE';
        var fields = (tools.dataset.fields || '').split(',').filter(Boolean).map(function (f) {
            var p = f.split(':'); return { key: p[0], label: p[1], type: p[2] || 'text' };
        });
        if (isTable) {
            fields = Array.prototype.map.call(target.querySelectorAll('thead th[data-sort-key]'), function (th) {
                return { key: th.dataset.sortKey, label: th.textContent.trim(), type: th.dataset.sortType || 'text', th: th };
            });
        }
        var def = (tools.dataset.default || '').split(':');
        var state = { q: '', key: def[0] || '', dir: def[1] || 'asc' };
        var compact = tools.classList.contains('compact');

        var html = '<label class="list-search">' + icon('search') + '<span class="visually-hidden">Cerca nell’elenco</span>'
            + '<input type="search" placeholder="' + (tools.dataset.placeholder || 'Cerca') + '"></label>';
        if (fields.length) {
            html += '<div class="sort-group' + (isTable ? ' only-narrow' : '') + '" role="group" aria-label="Ordina per"><span>Ordina:</span>'
                + fields.map(function (f) { return '<button type="button" class="sort-btn" data-key="' + f.key + '">' + f.label + '<span class="arrow"></span></button>'; }).join('')
                + '</div>';
        }
        // Contatore e «Azzera filtri» stanno insieme: se la barra va a capo, vanno a capo insieme.
        html += '<span class="list-end"><span class="list-count" aria-live="polite"></span>'
            + '<button type="button" class="btn btn-ghost list-reset">' + icon('x') + (compact ? '<span class="visually-hidden">Azzera filtri</span>' : 'Azzera filtri') + '</button></span>';
        tools.innerHTML = html;
        if (compact) { tools.querySelector('.list-reset').title = 'Azzera filtri'; }

        // Intestazioni della tabella: il nome del campo è il pulsante.
        fields.forEach(function (f) {
            if (!f.th) { return; }
            f.th.innerHTML = '<button type="button" class="sort-btn" data-key="' + f.key + '">' + f.th.innerHTML + '<span class="arrow"></span></button>';
        });

        var input = tools.querySelector('input');
        var empty = document.createElement('p');
        empty.className = 'list-empty';
        empty.hidden = true;
        (isTable ? target.closest('.table-wrap') || target : target).insertAdjacentElement('afterend', empty);

        function items() {
            var all = isTable ? Array.prototype.slice.call(target.tBodies[0].rows) : Array.prototype.slice.call(target.children);
            return all.filter(function (el) { return !el.hasAttribute('data-list-ignore') && !el.classList.contains('list-empty'); });
        }
        function value(item, f) {
            var attr = item.getAttribute('data-sort-' + f.key);
            if (attr === null && isTable && f.th) {
                var cell = item.cells[Array.prototype.indexOf.call(f.th.parentNode.children, f.th)];
                attr = cell ? cell.textContent.trim() : '';
            }
            if (attr === null) { attr = item.textContent.trim(); }
            return f.type === 'num' ? parseFloat(attr) || 0 : f.type === 'date' ? attr : normalize(attr);
        }
        function apply() {
            var list = items();
            list.forEach(function (it, i) { if (it.dataset.order === undefined) { it.dataset.order = i; } });
            var q = normalize(state.q.trim());
            list.forEach(function (it) {
                it.dataset.searchOut = q && normalize(it.dataset.search || it.textContent).indexOf(q) < 0 ? '1' : '';
                refreshHidden(it);
            });
            var f = fields.filter(function (x) { return x.key === state.key; })[0];
            var sorted = list.slice().sort(function (a, b) {
                if (!f) { return a.dataset.order - b.dataset.order; }
                var va = value(a, f), vb = value(b, f);
                var c = typeof va === 'number' ? va - vb : String(va).localeCompare(String(vb), 'it', { numeric: true });
                return (state.dir === 'desc' ? -c : c) || a.dataset.order - b.dataset.order;
            });
            var parent = isTable ? target.tBodies[0] : target;
            var ignored = Array.prototype.filter.call(parent.children, function (el) { return el.hasAttribute('data-list-ignore'); });
            sorted.concat(ignored).forEach(function (el) { parent.appendChild(el); });
            // Frecce e stato accessibile dei pulsanti.
            tools.querySelectorAll('.sort-btn').forEach(paint);
            fields.forEach(function (fl) {
                if (!fl.th) { return; }
                paint(fl.th.querySelector('.sort-btn'));
                fl.th.setAttribute('aria-sort', fl.key === state.key ? (state.dir === 'asc' ? 'ascending' : 'descending') : 'none');
            });
            var visible = list.filter(function (it) { return !it.hidden; }).length;
            tools.querySelector('.list-count').textContent = visible === list.length ? list.length + (list.length === 1 ? ' elemento' : ' elementi') : visible + ' di ' + list.length;
            empty.hidden = visible > 0 || list.length === 0;
            empty.innerHTML = 'Nessun risultato' + (state.q.trim() ? ' per «' + state.q.trim().replace(/</g, '&lt;') + '»' : ' con questi filtri') + '. <button type="button" class="link-btn">Azzera filtri</button>';
        }
        function paint(btn) {
            var active = btn.dataset.key === state.key;
            var f = fields.filter(function (x) { return x.key === btn.dataset.key; })[0];
            btn.querySelector('.arrow').innerHTML = active ? icon(state.dir === 'asc' ? 'arrowUp' : 'arrowDown') : icon('arrowUpDown', 'arrow-idle');
            btn.setAttribute('aria-pressed', String(active));
            btn.setAttribute('aria-label', 'Ordina per ' + f.label + (active ? ', ora ' + (state.dir === 'asc' ? 'crescente' : 'decrescente') + '. Premi per invertire' : ''));
        }
        function sortBy(key) {
            if (state.key === key) { state.dir = state.dir === 'asc' ? 'desc' : 'asc'; } else { state.key = key; state.dir = 'asc'; }
            apply();
        }
        function reset() {
            state.q = ''; input.value = ''; state.key = def[0] || ''; state.dir = def[1] || 'asc';
            document.querySelectorAll('[data-filter-group="' + tools.dataset.for + '"] .chip[data-value="all"]').forEach(function (c) { c.click(); });
            items().forEach(function (it) { it.dataset.chipOut = ''; });
            tools.dispatchEvent(new CustomEvent('list:reset', { bubbles: true }));
            apply();
        }
        input.addEventListener('input', function () { state.q = input.value; apply(); });
        (isTable ? target.tHead : tools).addEventListener('click', function (e) {
            var b = e.target.closest('.sort-btn'); if (b) { sortBy(b.dataset.key); }
        });
        if (isTable) { tools.addEventListener('click', function (e) { var b = e.target.closest('.sort-btn'); if (b) { sortBy(b.dataset.key); } }); }
        tools.querySelector('.list-reset').addEventListener('click', reset);
        empty.addEventListener('click', function (e) { if (e.target.closest('.link-btn')) { reset(); } });
        target.addEventListener('list:changed', apply);
        tools.picusApply = apply;
        apply();
    }

    function initListTools(root) {
        (root || document).querySelectorAll('.list-tools').forEach(setupListTools);
    }
    // Per le pagine che ridisegnano un elenco: rilegge gli elementi e riapplica ricerca e ordinamento.
    window.picusList = {
        init: initListTools,
        refresh: function (selector) {
            var t = document.querySelector('.list-tools[data-for="' + selector + '"]');
            if (t && t.picusApply) { t.picusApply(); }
        }
    };

    // Pannello di dettaglio: riempito dai data-* della riga.
    function wireDrawer() {
        var drawer = document.querySelector('.drawer');
        if (!drawer) { return; }
        var lastTrigger = null;
        function open(row) {
            lastTrigger = row;
            drawer.querySelectorAll('[data-fill]').forEach(function (el) {
                var key = el.dataset.fill;
                if (key === 'state') {
                    el.className = 'state state-' + row.dataset.status;
                    el.textContent = row.dataset.stateLabel;
                } else {
                    el.textContent = row.dataset[key] || '—';
                }
            });
            // Sezioni che dipendono dallo stato: data-show="inviata lavorazione".
            drawer.querySelectorAll('[data-show]').forEach(function (el) {
                el.hidden = el.dataset.show.split(' ').indexOf(row.dataset.status) < 0;
            });
            // Contenuto proprio della riga: <template class="detail"> copiato nel pannello.
            var tpl = row.querySelector('template.detail'), slot = drawer.querySelector('[data-detail-slot]');
            if (tpl && slot) { slot.innerHTML = ''; slot.appendChild(tpl.content.cloneNode(true)); hydrateIcons(slot); }
            drawer.querySelector('.body').scrollTop = 0;
            row.dispatchEvent(new CustomEvent('drawer:open', { bubbles: true }));
            document.body.classList.add('drawer-open');
            drawer.setAttribute('aria-hidden', 'false');
            setTimeout(function () { drawer.querySelector('header .icon-btn').focus(); }, 50);
        }
        function close() {
            document.body.classList.remove('drawer-open');
            drawer.setAttribute('aria-hidden', 'true');
            if (lastTrigger) { lastTrigger.focus(); }
        }
        document.querySelectorAll('[data-open]').forEach(function (row) {
            row.tabIndex = 0;
            row.addEventListener('click', function (e) { if (!e.target.closest('button, a')) { open(row); } });
            row.addEventListener('keydown', function (e) { if (e.key === 'Enter' || e.key === ' ') { e.preventDefault(); open(row); } });
        });
        document.querySelectorAll('[data-close-drawer]').forEach(function (b) { b.addEventListener('click', close); });
        document.addEventListener('keydown', function (e) { if (e.key === 'Escape' && document.body.classList.contains('drawer-open')) { close(); } });
        window.picusCloseDrawer = close;
    }

    // Procedura a passi.
    function wireWizard() {
        var wizard = document.querySelector('[data-wizard]');
        if (!wizard) { return; }
        var panels = wizard.querySelectorAll('.wizard-panel');
        var steps = wizard.querySelectorAll('.steps li');
        var index = 0;
        function show(i, initial) {
            index = i;
            panels.forEach(function (p, n) { p.classList.toggle('is-active', n === i); });
            steps.forEach(function (s, n) {
                s.dataset.state = n < i ? 'done' : n === i ? 'current' : 'todo';
                if (n === i) { s.setAttribute('aria-current', 'step'); } else { s.removeAttribute('aria-current'); }
            });
            if (!initial) {
                var heading = panels[i].querySelector('h2');
                if (heading) { heading.tabIndex = -1; heading.focus({ preventScroll: true }); }
                wizard.scrollIntoView({ behavior: 'smooth', block: 'start' });
            }
            wizard.dispatchEvent(new CustomEvent('wizard:step', { detail: i }));
        }
        wizard.addEventListener('click', function (e) {
            if (e.target.closest('[data-next]') && !e.target.closest('[data-next]').disabled) { show(Math.min(index + 1, panels.length - 1)); }
            if (e.target.closest('[data-prev]')) { show(Math.max(index - 1, 0)); }
        });
        show(0, true);
    }

    /*
     * Conferma prima di un'azione che non si annulla (QS-02, QS-09: nulla parte per sbaglio).
     * <button data-ask="Domanda?" data-ask-text="Spiegazione" data-ask-ok="Etichetta" data-done="Messaggio finale">
     * Alla conferma mostra il messaggio e lancia l'evento «ask:yes» sull'elemento, per gli script della pagina.
     */
    var askDialog;
    function wireAsk() {
        document.addEventListener('click', function (e) {
            var trigger = e.target.closest('[data-ask]');
            if (!trigger) { return; }
            e.preventDefault();
            if (!askDialog) {
                askDialog = document.createElement('dialog');
                askDialog.className = 'confirm';
                askDialog.setAttribute('aria-labelledby', 'ask-title');
                askDialog.innerHTML = '<div class="in"><h2 id="ask-title"></h2><p class="small muted" id="ask-text"></p>'
                    + '<footer><button class="btn btn-ghost" type="button" value="no">Annulla</button><button class="btn btn-primary" type="button" value="yes"></button></footer></div>';
                document.body.appendChild(askDialog);
            }
            askDialog.querySelector('#ask-title').textContent = trigger.dataset.ask;
            askDialog.querySelector('#ask-text').textContent = trigger.dataset.askText || '';
            var ok = askDialog.querySelector('[value=yes]');
            ok.textContent = trigger.dataset.askOk || 'Conferma';
            ok.className = 'btn ' + (trigger.dataset.askDanger !== undefined ? 'btn-danger' : 'btn-primary');
            askDialog.onclick = function (ev) {
                var b = ev.target.closest('button');
                if (!b) { return; }
                askDialog.close();
                if (b.value === 'yes') {
                    if (trigger.dataset.done) { toast(trigger.dataset.done); }
                    trigger.dispatchEvent(new CustomEvent('ask:yes', { bubbles: true }));
                }
            };
            askDialog.showModal();
        });
    }

    /*
     * QS-03: i campi di testo libero con data-privacy bloccano i codici fiscali riconoscibili con certezza
     * e ricordano di non scrivere dati degli assistiti. Il form con data-privacy-form non si invia finché c'è l'errore.
     */
    var CODICE_FISCALE = /\b[A-Z]{6}\d{2}[A-EHLMPRST]\d{2}[A-Z]\d{3}[A-Z]\b/i;
    function wirePrivacy() {
        document.querySelectorAll('[data-privacy]').forEach(function (field) {
            var box = document.createElement('p');
            box.className = 'privacy-msg';
            box.setAttribute('role', 'alert');
            box.hidden = true;
            field.insertAdjacentElement('afterend', box);
            function check() {
                var bad = CODICE_FISCALE.test(field.isContentEditable ? field.innerText : field.value);
                box.hidden = !bad;
                box.innerHTML = bad ? icon('alert') + '<span>Sembra un <strong>codice fiscale</strong>: toglilo. Qui si descrive il bisogno, non la persona.</span>' : '';
                field.setAttribute('aria-invalid', String(bad));
                return !bad;
            }
            field.addEventListener('input', check);
            field.picusPrivacyOk = check;
        });
        document.querySelectorAll('[data-privacy-form]').forEach(function (form) {
            form.addEventListener('submit', function (e) {
                var bad = Array.prototype.filter.call(form.querySelectorAll('[data-privacy]'), function (f) { return !f.picusPrivacyOk(); });
                if (bad.length) { e.preventDefault(); e.stopImmediatePropagation(); bad[0].focus(); toast('Togli il codice fiscale prima di continuare.'); }
            }, true);
        });
    }
    window.picusPrivacyOk = function (text) { return !CODICE_FISCALE.test(text || ''); };

    // Schede (tab) dentro una pagina: <div class="tabs" data-tabs> con bottoni aria-controls.
    function wireTabs() {
        document.querySelectorAll('[data-tabs]').forEach(function (bar) {
            var buttons = bar.querySelectorAll('[role=tab]');
            function select(btn) {
                buttons.forEach(function (b) {
                    var on = b === btn;
                    b.setAttribute('aria-selected', String(on));
                    b.tabIndex = on ? 0 : -1;
                    document.getElementById(b.getAttribute('aria-controls')).hidden = !on;
                });
            }
            bar.addEventListener('click', function (e) { var b = e.target.closest('[role=tab]'); if (b) { select(b); } });
            bar.addEventListener('keydown', function (e) {
                var list = Array.prototype.slice.call(buttons), i = list.indexOf(document.activeElement);
                if (e.key === 'ArrowRight' || e.key === 'ArrowLeft') {
                    var next = list[(i + (e.key === 'ArrowRight' ? 1 : list.length - 1)) % list.length];
                    select(next); next.focus();
                }
            });
            select(bar.querySelector('[aria-selected=true]') || buttons[0]);
        });
    }

    // Paginazione lato server, come requests/history.html: 25 righe per pagina dalla più recente.
    // <nav class="pager" data-for="#tabella" data-total="132" data-size="25">. La pagina viene da ?pagina=N.
    // Una pagina che non esiste (link vecchio, numero scritto a mano) non dà errore: dice quante pagine ci sono
    // e offre «Prima pagina» (PR #177). Nel mockup le righe sono le stesse su ogni pagina.
    function wirePagers() {
        var param = new URLSearchParams(location.search).get('pagina');
        var page = /^\d+$/.test(param || '') ? Number(param) : 0;
        document.querySelectorAll('nav.pager[data-total]').forEach(function (nav) {
            var total = Number(nav.dataset.total), size = Number(nav.dataset.size || 25);
            var pages = Math.max(1, Math.ceil(total / size));
            var url = function (p) { var q = new URLSearchParams(location.search); if (p) { q.set('pagina', p); } else { q.delete('pagina'); } var s = q.toString(); return location.pathname + (s ? '?' + s : '') + location.hash; };
            if (page >= pages) {
                var target = document.querySelector(nav.dataset.for);
                var wrap = target && target.closest('.table-wrap');
                if (wrap) { wrap.hidden = true; }
                var tools = document.querySelector('.list-tools[data-for="' + nav.dataset.for + '"]');
                if (tools) { tools.hidden = true; }
                nav.outerHTML = '<div class="empty-state"><span class="ic-round"><i data-icon="info"></i></span>'
                    + '<strong>Questa pagina non c\'è</strong><span>Lo storico ha ' + (pages === 1 ? '1 pagina' : pages + ' pagine') + '. Forse il link è vecchio.</span>'
                    + '<a class="btn btn-secondary" href="' + url(0) + '">Prima pagina</a></div>';
                return;
            }
            var first = page * size + 1, last = Math.min(total, first + size - 1);
            nav.innerHTML = (page > 0 ? '<a class="btn btn-ghost" href="' + url(page - 1) + '">' + icon('back') + ' Più recenti</a>' : '<span></span>')
                + '<span class="where">Pagina ' + (page + 1) + ' di ' + pages + ' · ' + first + '–' + last + ' di ' + total + '</span>'
                + (page < pages - 1 ? '<a class="btn btn-ghost" href="' + url(page + 1) + '">Meno recenti ' + icon('chevron') + '</a>' : '<span></span>');
        });
    }

    document.addEventListener('DOMContentLoaded', function () {
        wirePrivacy();
        wireAsk();
        wireTabs();
        wirePagers();
        buildShell();
        hydrateIcons();
        stagger();
        counters();
        wireToasts();
        wireFilters();
        initListTools();
        wireDrawer();
        wireWizard();
    });
})();
