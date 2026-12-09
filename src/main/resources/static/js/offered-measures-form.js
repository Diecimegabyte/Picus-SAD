(function () {
    // Prossimo indice libero: dopo un errore il form torna con indici a buchi, quindi si parte dal massimo.
    let next = 0;
    document.querySelectorAll('.slot-row input[type=hidden]').forEach(function (h) {
        next = Math.max(next, Number(h.name.match(/\d+/)[0]) + 1);
    });
    // Senza JavaScript i pulsanti non fanno nulla: restano nascosti.
    document.querySelectorAll('.slot-remove').forEach(function (b) { b.hidden = false; });

    document.querySelectorAll('.slot-day').forEach(function (day) {
        const toggle = day.querySelector('.slot-day-toggle');
        const rows = day.querySelector('.slot-rows');
        const add = day.querySelector('.slot-add');
        const tpl = day.querySelector('.slot-row-template');

        function addRow() {
            const box = document.createElement('template');
            box.innerHTML = tpl.innerHTML.replaceAll('__i__', String(next++));
            const row = box.content.firstElementChild;
            rows.appendChild(row);
            return row;
        }

        // Giorno non spuntato: righe nascoste e disabilitate, così non vengono inviate.
        function apply() {
            const on = toggle.checked;
            if (on && !rows.querySelector('.slot-row')) addRow();
            rows.hidden = !on;
            add.hidden = !on;
            rows.querySelectorAll('input').forEach(function (i) { i.disabled = !on; });
        }

        toggle.addEventListener('change', apply);
        add.addEventListener('click', function () {
            addRow().querySelector('input[type=time]').focus();
        });
        apply();
    });

    document.addEventListener('click', function (e) {
        const btn = e.target.closest('.slot-remove');
        if (!btn) return;
        const day = btn.closest('.slot-day');
        btn.closest('.slot-row').remove();
        // Senza fasce il giorno non verrebbe salvato: si toglie la spunta invece di scartarlo in silenzio.
        if (day && !day.querySelector('.slot-rows .slot-row')) {
            const toggle = day.querySelector('.slot-day-toggle');
            toggle.checked = false;
            toggle.dispatchEvent(new Event('change'));
        }
    });
})();
