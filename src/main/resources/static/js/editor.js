// Editor del testo formattato delle comunicazioni (ADR-012, DESIGN.md «Editor di testo»).
// Miglioramento progressivo: senza JavaScript resta la <textarea> e il testo si salva semplice (contentFormat=PLAIN).
// Con JavaScript la textarea si nasconde e un'area modificabile scrive nella textarea un HTML con i soli tag ammessi;
// il server lo ripulisce comunque con la stessa lista chiusa (RichTextPolicy): questa pulizia è solo comodità.
(function () {
    'use strict';

    var ALLOWED = { P: 1, DIV: 1, BR: 1, H3: 1, H4: 1, B: 1, STRONG: 1, I: 1, EM: 1, U: 1, S: 1, STRIKE: 1, UL: 1, OL: 1, LI: 1, SPAN: 1, A: 1 };
    var PALETTE = [
        ['c-testo', 'Nero', '#1F2A12'], ['c-oliva', 'Verde oliva', '#4F6A1A'], ['c-arancio', 'Arancio scuro', '#A84E00'],
        ['c-rosso', 'Rosso', '#A6211A'], ['c-blu', 'Blu', '#1F5C8A'], ['c-viola', 'Viola', '#5B4B8A']
    ];
    var CODICE_FISCALE = /\b[A-Z]{6}\d{2}[A-EHLMPRST]\d{2}[A-Z]\d{3}[A-Z]\b/i;

    function icon(name) {
        return '<svg class="ico" viewBox="0 0 24 24" aria-hidden="true" focusable="false"><use href="#i-' + name + '"></use></svg>';
    }

    function hexOf(color) {
        var m = /rgba?\((\d+),\s*(\d+),\s*(\d+)/.exec(color || '');
        if (!m) { return (color || '').toUpperCase(); }
        return '#' + [m[1], m[2], m[3]].map(function (n) { return Number(n).toString(16).padStart(2, '0'); }).join('').toUpperCase();
    }

    function classForColor(color) {
        var hex = hexOf(color);
        var hit = PALETTE.filter(function (p) { return p[2] === hex; })[0];
        return hit ? hit[0] : null;
    }

    // Copia pulita di un nodo: solo tag ammessi, colori come classi della tavolozza, link solo https.
    function clean(node, doc) {
        var out = doc.createDocumentFragment();
        Array.prototype.forEach.call(node.childNodes, function (child) {
            if (child.nodeType === 3) { out.appendChild(doc.createTextNode(child.nodeValue)); return; }
            if (child.nodeType !== 1) { return; }
            var tag = child.tagName.toUpperCase();
            var inner = clean(child, doc);
            if (tag === 'FONT' && child.getAttribute('color')) {
                var fc = classForColor(child.getAttribute('color'));
                if (fc) { var f = doc.createElement('span'); f.className = fc; f.appendChild(inner); out.appendChild(f); } else { out.appendChild(inner); }
                return;
            }
            if (!ALLOWED[tag]) { out.appendChild(inner); return; }
            var el = doc.createElement(tag === 'STRIKE' ? 's' : tag.toLowerCase());
            if (tag === 'SPAN') {
                var cls = (child.className || '').split(/\s+/).filter(function (c) { return /^(c-[a-z]+|evidenziato)$/.test(c); })[0];
                if (!cls && child.style) {
                    cls = classForColor(child.style.color) || (child.style.backgroundColor ? 'evidenziato' : null);
                }
                if (!cls) { out.appendChild(inner); return; }
                el.className = cls;
            }
            if (tag === 'A') {
                var href = child.getAttribute('href') || '';
                if (!/^https:\/\/\S+$/.test(href)) { out.appendChild(inner); return; }
                el.setAttribute('href', href);
            }
            el.appendChild(inner);
            out.appendChild(el);
        });
        return out;
    }

    function cleanHtml(html) {
        var doc = document.implementation.createHTMLDocument('');
        var box = doc.createElement('div');
        box.innerHTML = html;
        var holder = doc.createElement('div');
        holder.appendChild(clean(box, doc));
        return holder.innerHTML.trim();
    }

    function textToHtml(text) {
        var div = document.createElement('div');
        return (text || '').split(/\n\s*\n/).filter(function (p) { return p.trim(); }).map(function (p) {
            div.textContent = p.trim();
            return '<p>' + div.innerHTML.replace(/\n/g, '<br>') + '</p>';
        }).join('');
    }

    function enhance(textarea) {
        var form = textarea.form;
        var format = form.querySelector('[data-editor-format]');
        var box = document.createElement('div');
        box.className = 'rte';
        var palette = PALETTE.map(function (p) {
            return '<button type="button" data-color="' + p[0] + '" style="background:' + p[2] + '" title="' + p[1] + '" aria-label="Colore ' + p[1] + '"></button>';
        }).join('');
        box.innerHTML = '<div class="rte-bar" role="toolbar" aria-label="Formattazione del testo">'
            + '<label class="visually-hidden" for="' + textarea.id + '-block">Stile del paragrafo</label>'
            + '<select id="' + textarea.id + '-block" data-block><option value="p">Testo</option><option value="h3">Titolo</option><option value="h4">Sottotitolo</option></select>'
            + '<span class="sep" aria-hidden="true"></span>'
            + '<button type="button" class="b" data-cmd="bold" aria-pressed="false" aria-label="Grassetto" title="Grassetto (Ctrl+B)">G</button>'
            + '<button type="button" class="i" data-cmd="italic" aria-pressed="false" aria-label="Corsivo" title="Corsivo (Ctrl+I)">C</button>'
            + '<button type="button" class="u" data-cmd="underline" aria-pressed="false" aria-label="Sottolineato" title="Sottolineato (Ctrl+U)">S</button>'
            + '<button type="button" class="s" data-cmd="strikeThrough" aria-pressed="false" aria-label="Barrato" title="Barrato">ab</button>'
            + '<span class="sep" aria-hidden="true"></span>'
            + '<span class="rte-palette" role="group" aria-label="Colore del testo">' + palette + '</span>'
            + '<button type="button" data-cmd="hiliteColor" data-value="#FFF1B8" aria-label="Evidenzia" title="Evidenzia"><span class="evidenziato">ab</span></button>'
            + '<span class="sep" aria-hidden="true"></span>'
            + '<button type="button" data-cmd="insertUnorderedList" aria-pressed="false" aria-label="Elenco puntato" title="Elenco puntato">• ≡</button>'
            + '<button type="button" data-cmd="insertOrderedList" aria-pressed="false" aria-label="Elenco numerato" title="Elenco numerato">1. ≡</button>'
            + '<button type="button" data-cmd="createLink" aria-label="Inserisci un collegamento" title="Collegamento (solo https)">' + icon('send') + '</button>'
            + '<span class="sep" aria-hidden="true"></span>'
            + '<button type="button" data-cmd="removeFormat" aria-label="Togli la formattazione" title="Togli la formattazione">' + icon('x') + '</button>'
            + '<button type="button" data-cmd="undo" aria-label="Annulla" title="Annulla (Ctrl+Z)">↶</button>'
            + '<button type="button" data-cmd="redo" aria-label="Ripeti" title="Ripeti (Ctrl+Y)">↷</button>'
            + '</div>'
            + '<div class="rte-area" contenteditable="true" role="textbox" aria-multiline="true" data-placeholder="Scrivi il messaggio. Non inserire dati personali degli assistiti."></div>'
            + '<div class="rte-foot"><span data-chars>0 caratteri</span><span>Ctrl+B grassetto · Ctrl+I corsivo · Ctrl+U sottolineato</span></div>';
        textarea.parentNode.insertBefore(box, textarea);
        var alert = document.createElement('p');
        alert.className = 'privacy-alert';
        alert.setAttribute('role', 'alert');
        alert.hidden = true;
        alert.textContent = 'Sembra un codice fiscale: toglilo. Nelle comunicazioni non vanno dati personali degli assistiti.';
        box.parentNode.insertBefore(alert, box.nextSibling);

        var area = box.querySelector('.rte-area');
        var label = form.querySelector('label[for="' + textarea.id + '"]');
        if (label) { label.id = label.id || textarea.id + '-label'; area.setAttribute('aria-labelledby', label.id); label.addEventListener('click', function () { area.focus(); }); }
        area.setAttribute('aria-describedby', textarea.getAttribute('aria-describedby') || '');
        area.innerHTML = format && format.value === 'HTML' ? cleanHtml(textarea.value) : textToHtml(textarea.value);
        textarea.hidden = true;
        textarea.removeAttribute('required');

        var bar = box.querySelector('.rte-bar');
        function exec(cmd, value) {
            area.focus();
            try { document.execCommand('styleWithCSS', false, cmd === 'hiliteColor' || cmd === 'foreColor'); } catch (e) { /* non tutti i browser */ }
            document.execCommand(cmd, false, value || null);
            refresh();
            sync();
        }
        function refresh() {
            bar.querySelectorAll('button[aria-pressed]').forEach(function (b) {
                var on = false;
                try { on = document.queryCommandState(b.dataset.cmd); } catch (e) { on = false; }
                b.setAttribute('aria-pressed', String(!!on));
            });
            var block = '';
            try { block = (document.queryCommandValue('formatBlock') || '').toLowerCase(); } catch (e) { block = ''; }
            bar.querySelector('[data-block]').value = block === 'h3' || block === 'h4' ? block : 'p';
        }
        function sync() {
            var text = area.innerText.trim();
            box.querySelector('[data-chars]').textContent = text.length + (text.length === 1 ? ' carattere' : ' caratteri');
            alert.hidden = !CODICE_FISCALE.test(text);
            area.setAttribute('aria-invalid', String(!alert.hidden));
        }
        try { document.execCommand('defaultParagraphSeparator', false, 'p'); } catch (e) { /* non tutti i browser */ }
        bar.addEventListener('mousedown', function (e) { if (e.target.closest('button')) { e.preventDefault(); } });
        bar.addEventListener('click', function (e) {
            var color = e.target.closest('[data-color]');
            if (color) {
                var hex = PALETTE.filter(function (p) { return p[0] === color.dataset.color; })[0][2];
                exec('foreColor', hex);
                return;
            }
            var b = e.target.closest('button[data-cmd]');
            if (!b) { return; }
            if (b.dataset.cmd === 'createLink') {
                var url = window.prompt('Indirizzo del collegamento (https://…)', 'https://');
                if (url && /^https:\/\/\S+$/.test(url)) { exec('createLink', url); } else if (url) { window.alert('Sono ammessi solo collegamenti che iniziano con https://'); }
                return;
            }
            exec(b.dataset.cmd, b.dataset.value);
        });
        bar.querySelector('[data-block]').addEventListener('change', function (e) { exec('formatBlock', '<' + e.target.value + '>'); });
        document.addEventListener('selectionchange', function () { if (document.activeElement === area) { refresh(); } });
        area.addEventListener('input', sync);
        area.addEventListener('paste', function (e) {
            e.preventDefault();
            var text = (e.clipboardData || window.clipboardData).getData('text/plain');
            document.execCommand('insertText', false, text);
        });
        form.addEventListener('submit', function () {
            var html = cleanHtml(area.innerHTML);
            textarea.value = area.innerText.trim() ? html : '';
            if (format) { format.value = 'HTML'; }
        }, true);
        sync();
    }

    document.addEventListener('DOMContentLoaded', function () {
        document.querySelectorAll('textarea[data-editor]').forEach(enhance);
    });
})();
