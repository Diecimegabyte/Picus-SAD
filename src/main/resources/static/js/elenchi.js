// Componente elenco unico (DESIGN.md, Componente elenco): ricerca, ordinamento per colonna con freccia su/giù,
// conteggio e «Azzera filtri», sulle tabelle di dati di ogni pagina. Su telefono le righe diventano schede
// (classe .stack e attributo data-label su ogni cella).
//
// Miglioramento progressivo: senza JavaScript la tabella resta nell'ordine del server. Lavora solo sulle righe
// presenti nella pagina: sugli elenchi paginati dal server ricerca e ordinamento valgono per la pagina mostrata.
// Esclusioni: tabelle con campi da compilare (griglie, candidati) e tabelle con data-no-tools.
// Le liste di caselle da spuntare (destinatari da escludere o da scegliere) usano data-list-search: solo la ricerca,
// senza ordinamento e senza schede, così le caselle restano dove sono.
(function () {
    'use strict';

    var DATE_IT = /^(\d{1,2})\/(\d{1,2})\/(\d{4})(?:[ ,]+(\d{1,2})[:.](\d{2}))?/;

    function icon(name) {
        return '<svg class="ico" viewBox="0 0 24 24" aria-hidden="true" focusable="false"><use href="#i-' + name + '"></use></svg>';
    }

    function cellText(cell) {
        return cell ? cell.textContent.replace(/\s+/g, ' ').trim() : '';
    }

    // Valore per l'ordinamento: data italiana, numero o testo.
    function sortValue(text) {
        var d = DATE_IT.exec(text);
        if (d) { return { type: 0, v: Number(d[3] + d[2].padStart(2, '0') + d[1].padStart(2, '0') + (d[4] || '0').padStart(2, '0') + (d[5] || '00')) }; }
        var n = text.replace(/\./g, '').replace(',', '.').replace(/[^\d.\-]/g, '');
        if (n !== '' && !isNaN(Number(n)) && /^[\d\s.,%€\-]+$/.test(text)) { return { type: 0, v: Number(n) }; }
        return { type: 1, v: text.toLocaleLowerCase('it') };
    }

    function enhance(table, index) {
        var thead = table.tHead, body = table.tBodies[0];
        if (!thead || !body || table.hasAttribute('data-no-tools')) { return; }
        var searchOnly = table.hasAttribute('data-list-search');
        if (!searchOnly && body.querySelector('input:not([type="hidden"]), select, textarea')) { return; }
        var headers = Array.prototype.slice.call(thead.rows[0].cells);
        var rows = Array.prototype.slice.call(body.rows).filter(function (r) { return r.cells.length === headers.length; });
        if (!rows.length) { return; }

        // Schede su telefono: ogni cella sa a quale colonna appartiene.
        if (!searchOnly) { table.classList.add('stack'); }
        rows.forEach(function (row, i) {
            row.dataset.listIndex = i;
            Array.prototype.forEach.call(row.cells, function (cell, c) {
                if (!cell.hasAttribute('data-label')) { cell.setAttribute('data-label', cellText(headers[c])); }
            });
        });
        if (rows.length < 3) { return; }

        // Colonne di dati: esclude colonne marcate data-action-col, intestazioni nascoste e colonne con pulsanti/form o vuote.
        var dataCols = headers.map(function (th, c) {
            if (th.hasAttribute('data-action-col')) { return false; }
            var name = cellText(th);
            if (!name || th.querySelector('.visually-hidden') && th.textContent.trim() === th.querySelector('.visually-hidden').textContent.trim()) { return false; }
            if (rows.every(function (r) { var cell = r.cells[c]; return !cell || !cellText(cell); })) { return false; }
            if (rows.some(function (r) { var cell = r.cells[c]; return cell && cell.querySelector('form, button'); })) { return false; }
            return true;
        });

        function rowSearchText(row) {
            var parts = [];
            for (var c = 0; c < headers.length; c++) {
                if (dataCols[c]) {
                    var t = cellText(row.cells[c]);
                    if (t) { parts.push(t); }
                }
            }
            return parts.join(' ').toLocaleLowerCase('it');
        }

        var state = { q: '', col: -1, dir: 1 };
        var anchor = table.closest('.candidates, .table-scroll, .history, .table-wrap') || table;
        var tools = document.createElement('div');
        tools.className = 'list-tools';
        var id = 'elenco-' + index;
        var label = table.caption ? cellText(table.caption) : 'nell’elenco';
        tools.innerHTML = '<label class="list-search" for="' + id + '">' + icon('search')
            + '<span class="visually-hidden">Cerca ' + label + '</span><input type="search" id="' + id + '" placeholder="Cerca" autocomplete="off"></label>'
            + '<div class="sort-group only-narrow" role="group" aria-label="Ordina per"><span>Ordina:</span></div>'
            + '<span class="list-end"><span class="list-count" aria-live="polite"></span>'
            + '<button type="button" class="list-reset">' + icon('x') + 'Azzera filtri</button></span>';
        anchor.parentNode.insertBefore(tools, anchor);
        var empty = document.createElement('p');
        empty.className = 'list-empty';
        empty.textContent = 'Nessun elemento corrisponde alla ricerca.';
        empty.hidden = true;
        anchor.parentNode.insertBefore(empty, anchor.nextSibling);
        var narrow = tools.querySelector('.sort-group');
        var searchInput = tools.querySelector('input');
        var resetBtn = tools.querySelector('.list-reset');

        // Intestazioni ordinabili: solo le colonne di dati con un nome.
        var buttons = [];
        if (searchOnly) { searchInput.placeholder = 'Cerca per nome o comune'; }
        headers.forEach(function (th, c) {
            if (searchOnly || !dataCols[c]) { return; }
            var name = cellText(th);
            [th, null].forEach(function (host) {
                var b = document.createElement('button');
                b.type = 'button';
                b.className = 'sort-btn';
                b.dataset.col = c;
                b.setAttribute('aria-pressed', 'false');
                b.innerHTML = (host ? th.innerHTML : name) + '<span class="arrow">' + icon('arrowUpDown') + '</span>';
                b.setAttribute('aria-label', 'Ordina per ' + name);
                if (host) { th.innerHTML = ''; th.appendChild(b); th.setAttribute('aria-sort', 'none'); } else { narrow.appendChild(b); }
                buttons.push(b);
            });
        });
        if (!buttons.length) { narrow.remove(); }

        function apply() {
            var q = state.q.replace(/\s+/g, ' ').toLocaleLowerCase('it'), shown = 0;
            rows.forEach(function (row) {
                var hit = !q || rowSearchText(row).indexOf(q) >= 0;
                row.dataset.listOut = hit ? '' : '1';
                if (hit) { shown++; }
            });
            var ordered = rows.slice();
            if (state.col >= 0) {
                ordered.sort(function (a, b) {
                    var x = sortValue(cellText(a.cells[state.col])), y = sortValue(cellText(b.cells[state.col]));
                    if (x.type !== y.type) { return (x.type - y.type) * state.dir; }
                    var cmp = x.type === 0 ? (x.v < y.v ? -1 : x.v > y.v ? 1 : 0) : x.v.localeCompare(y.v, 'it');
                    return (cmp ? cmp * state.dir : 0) || Number(a.dataset.listIndex) - Number(b.dataset.listIndex);
                });
            } else {
                ordered.sort(function (a, b) { return Number(a.dataset.listIndex) - Number(b.dataset.listIndex); });
            }
            ordered.forEach(function (row) { body.appendChild(row); });
            buttons.forEach(function (b) {
                var on = Number(b.dataset.col) === state.col;
                b.setAttribute('aria-pressed', String(on));
                b.querySelector('.arrow').innerHTML = icon(on ? (state.dir > 0 ? 'arrowUp' : 'arrowDown') : 'arrowUpDown');
                if (b.parentNode.tagName === 'TH') { b.parentNode.setAttribute('aria-sort', on ? (state.dir > 0 ? 'ascending' : 'descending') : 'none'); }
            });
            tools.querySelector('.list-count').textContent = shown === rows.length
                ? (rows.length === 1 ? '1 elemento' : rows.length + ' elementi')
                : shown + ' di ' + rows.length;
            empty.hidden = shown > 0;
            var hideReset = !state.q && state.col < 0;
            if (hideReset && document.activeElement === resetBtn) { searchInput.focus(); }
            resetBtn.hidden = hideReset;
        }

        searchInput.addEventListener('input', function (e) { state.q = e.target.value.trim(); apply(); });
        // Invio nella ricerca non deve inviare un eventuale form contenitore (es. comunicazioni con data-confirm).
        searchInput.addEventListener('keydown', function (e) { if (e.key === 'Enter') { e.preventDefault(); } });
        buttons.forEach(function (b) {
            b.addEventListener('click', function () {
                var c = Number(b.dataset.col);
                if (state.col === c) { state.dir = -state.dir; } else { state.col = c; state.dir = 1; }
                apply();
            });
        });
        resetBtn.addEventListener('click', function () {
            state = { q: '', col: -1, dir: 1 };
            searchInput.value = '';
            apply();
        });
        apply();
    }

    document.addEventListener('DOMContentLoaded', function () {
        document.querySelectorAll('main table').forEach(enhance);
    });
})();
