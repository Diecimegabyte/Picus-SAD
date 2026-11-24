// Form dei gruppi destinatari (US-24).
// 1. Mostra solo la sezione della combinazione scelta di destinatari e composizione; le altre sono disabilitate e non vengono inviate.
// 2. Nella selezione manuale aggiunge ricerca, filtro per tipologia e conteggio. Senza JavaScript resta l'elenco completo.
(function () {
    'use strict';

    var form = document.querySelector('.recipient-group-form');
    if (!form) { return; }
    var target = form.querySelector('[data-group-target]');
    var compositions = form.querySelectorAll('[data-group-composition]');

    function composition() {
        var checked = form.querySelector('[data-group-composition]:checked');
        return checked ? checked.value : '';
    }

    function apply() {
        var chosen = composition();
        form.querySelectorAll('[data-target][data-composition]').forEach(function (section) {
            var on = section.dataset.target === target.value && section.dataset.composition === chosen;
            section.hidden = !on;
            if (section.tagName === 'FIELDSET') {
                section.disabled = !on;
            } else {
                section.querySelectorAll('select, input').forEach(function (field) { field.disabled = !on; });
            }
        });
    }

    target.addEventListener('change', apply);
    compositions.forEach(function (radio) { radio.addEventListener('change', apply); });
    apply();

    form.querySelectorAll('.recipient-picker').forEach(function (picker) {
        var tools = picker.querySelector('[data-picker-tools]');
        if (!tools) { return; }
        var search = tools.querySelector('[data-picker-search]');
        var typology = tools.querySelector('[data-picker-typology]');
        var onlySelected = tools.querySelector('[data-picker-only-selected]');
        var count = tools.querySelector('[data-picker-count]');
        var empty = picker.querySelector('[data-picker-empty]');
        var rows = Array.prototype.slice.call(picker.querySelectorAll('tbody tr'));

        function box(row) { return row.querySelector('input[type="checkbox"]'); }
        function visibleRows() { return rows.filter(function (row) { return !row.hidden; }); }

        function filter() {
            var terms = search.value.trim().toLowerCase().split(/\s+/).filter(Boolean);
            var tipo = typology.value;
            rows.forEach(function (row) {
                var text = row.dataset.search;
                var match = terms.every(function (t) { return text.indexOf(t) !== -1; })
                    && (!tipo || row.dataset.typology === tipo)
                    && (!onlySelected.checked || box(row).checked);
                row.hidden = !match;
            });
            var shown = visibleRows().length;
            var selected = rows.filter(function (row) { return box(row).checked; }).length;
            empty.hidden = shown > 0;
            count.textContent = (selected === 1 ? '1 selezionato' : selected + ' selezionati')
                + ' su ' + rows.length + (shown === rows.length ? '' : ', ' + shown + ' nei risultati');
        }

        function setVisible(checked) {
            visibleRows().forEach(function (row) { box(row).checked = checked; });
            filter();
        }

        search.addEventListener('input', filter);
        // Invio nella ricerca non deve inviare il form del gruppo.
        search.addEventListener('keydown', function (e) { if (e.key === 'Enter') { e.preventDefault(); } });
        typology.addEventListener('change', filter);
        onlySelected.addEventListener('change', filter);
        picker.addEventListener('change', function (e) {
            if (e.target.name === 'memberIds') { filter(); }
        });
        tools.querySelector('[data-picker-select-visible]').addEventListener('click', function () { setVisible(true); });
        tools.querySelector('[data-picker-clear-visible]').addEventListener('click', function () { setVisible(false); });

        tools.hidden = false;
        filter();
    });
})();
