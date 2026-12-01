// Pagina di benvenuto pubblica (shell/benvenuto.html): titolo a parole, mappa che si accende, segnali decorativi verso
// il Banco, scheda che cambia stato mentre si scorre, contatori, schede inclinabili. Tutto si spegne con «riduci movimento».
// Miglioramento progressivo: senza JavaScript la pagina è leggibile per intero (contenuti visibili, mappa statica).
document.documentElement.classList.add('js');
document.addEventListener('DOMContentLoaded', function () {
    var reduce = window.matchMedia('(prefers-reduced-motion: reduce)').matches;
    var $ = function (s) { return document.querySelector(s); };

    // Titolo diviso in parole che salgono una alla volta (la parola evidenziata resta intera).
    var h1 = $('[data-split]'), i = 0;
    Array.prototype.slice.call(h1.childNodes).forEach(function (node) {
        if (node.nodeType === 3) {
            var frag = document.createDocumentFragment();
            node.textContent.split(/(\s+)/).forEach(function (part) {
                if (!part) { return; }
                if (/^\s+$/.test(part)) { frag.appendChild(document.createTextNode(part)); return; }
                var s = document.createElement('span'); s.className = 'w'; s.style.setProperty('--i', i++); s.textContent = part; frag.appendChild(s);
            });
            h1.replaceChild(frag, node);
        } else { node.classList.add('w'); node.style.setProperty('--i', i++); }
    });

    // Barra di lettura e testata che diventa piena.
    var nav = $('#nav'), bar = $('#progress');
    function onScroll() {
        var h = document.documentElement, max = h.scrollHeight - h.clientHeight;
        bar.style.transform = 'scaleX(' + (max > 0 ? h.scrollTop / max : 0) + ')';
        nav.classList.toggle('scrolled', h.scrollTop > 40);
    }
    window.addEventListener('scroll', onScroll, { passive: true }); onScroll();

    // Luce che segue il puntatore nell'apertura.
    var hero = $('.hero'), spot = $('#spot');
    if (!reduce) {
        hero.addEventListener('pointermove', function (e) {
            var r = hero.getBoundingClientRect();
            spot.style.setProperty('--mx', ((e.clientX - r.left) / r.width * 100) + '%');
            spot.style.setProperty('--my', ((e.clientY - r.top) / r.height * 100) + '%');
        });
    }

    // Nastro delle misure (duplicato per lo scorrimento continuo).
    var MISURE = ['Sostegno scolastico', 'Educativa alimentare', 'Sostegno psicologico', 'Orientamento al lavoro', 'Tutela legale', 'Prima assistenza medica', 'Accompagnamento ai servizi', 'Gestione del bilancio familiare', 'Mediazione culturale', 'Supporto alla genitorialità'];
    function fill(el, list) { var html = list.map(function (m) { return '<span>' + m + '</span>'; }).join(''); el.innerHTML = html + (reduce ? '' : html); }
    fill($('#mq1'), MISURE); fill($('#mq2'), MISURE.slice().reverse());

    // Mappa: i comuni si accendono da ovest a est, poi le richieste viaggiano verso il Banco.
    // La mappa è il frammento del server (fragments/mappa-campania con MappaBenvenuto): ogni link porta il codice ISTAT.
    var stage = $('#map-stage'), svg = stage && stage.querySelector('svg');
    if (svg) {
        svg.removeAttribute('role'); svg.removeAttribute('aria-label');
        svg.querySelectorAll('title').forEach(function (t) { t.remove(); });
        var comuni = Array.prototype.slice.call(svg.querySelectorAll('a[href^="#c"]'));
        comuni.forEach(function (a) { a.dataset.comune = a.getAttribute('href').slice(2); });
        var NAPOLI = '063049', centers = {};
        var seed = 7; function rnd() { seed = (seed * 1664525 + 1013904223) % 4294967296; return seed / 4294967296; }
        comuni.forEach(function (a) {
            a.removeAttribute('href'); a.setAttribute('tabindex', '-1');
            var b = a.querySelector('path').getBBox();
            centers[a.dataset.comune] = [b.x + b.width / 2, b.y + b.height / 2];
            var t = rnd(); a.classList.add(t < .32 ? 't1' : t < .62 ? 't2' : t < .84 ? 't3' : 't4');
            a.querySelector('path').style.setProperty('--d', ((b.x + b.y * .6) / 1100 * 1.8 + rnd() * .25).toFixed(2) + 's');
        });
        requestAnimationFrame(function () { setTimeout(function () { stage.classList.add('lit'); }, 250); });
        var ns = 'http://www.w3.org/2000/svg';
        var layer = document.createElementNS(ns, 'g'); svg.appendChild(layer);
        var hub = centers[NAPOLI];
        if (hub) {
            var ring = document.createElementNS(ns, 'circle'); ring.setAttribute('class', 'hub-ring'); ring.setAttribute('cx', hub[0]); ring.setAttribute('cy', hub[1]); ring.setAttribute('r', 7); svg.appendChild(ring);
            var dot = document.createElementNS(ns, 'circle'); dot.setAttribute('class', 'hub-dot'); dot.setAttribute('cx', hub[0]); dot.setAttribute('cy', hub[1]); dot.setAttribute('r', 6); svg.appendChild(dot);
            var vb = svg.viewBox.baseVal, lab = document.createElement('span');
            lab.className = 'map-label'; lab.textContent = 'Banco';
            lab.style.setProperty('--x', (hub[0] - vb.x) / vb.width * 100 + '%'); lab.style.setProperty('--y', (hub[1] - vb.y) / vb.height * 100 + '%');
            stage.appendChild(lab);
        }
        // Segnali decorativi: comuni e misure di esempio, non richieste vere.
        var PLACES = [['063060', 'Pozzuoli', 'Sostegno scolastico'], ['063059', 'Portici', 'Accompagnamento ai servizi'], ['065116', 'Salerno', 'Educativa alimentare'], ['061022', 'Caserta', 'Tutela legale'], ['064008', 'Avellino', 'Sostegno psicologico'], ['062008', 'Benevento', 'Orientamento al lavoro'], ['063017', 'Casalnuovo di Napoli', 'Prima assistenza medica'], ['065158', 'Bellizzi', 'Supporto alla genitorialità'], ['061083', 'Santa Maria Capua Vetere', 'Mediazione culturale'], ['064033', 'Fontanarosa', 'Gestione del bilancio']];
        var feed = $('#feed'), k = 0;
        function signal() {
            var p = PLACES[k++ % PLACES.length], code = p[0], c = centers[code];
            if (!c || !hub) { return; }
            var a = svg.querySelector('a[data-comune="' + code + '"]'); a.classList.add('flash'); setTimeout(function () { a.classList.remove('flash'); }, 700);
            var r = document.createElementNS(ns, 'circle'); r.setAttribute('class', 'ripple'); r.setAttribute('cx', c[0]); r.setAttribute('cy', c[1]); r.setAttribute('r', 2); layer.appendChild(r);
            var d = document.createElementNS(ns, 'circle'); d.setAttribute('class', 'dot'); d.setAttribute('cx', c[0]); d.setAttribute('cy', c[1]); d.setAttribute('r', 3.5); layer.appendChild(d);
            var mx = (c[0] + hub[0]) / 2, my = Math.min(c[1], hub[1]) - Math.abs(c[0] - hub[0]) * .35 - 20;
            var t = document.createElementNS(ns, 'path'); t.setAttribute('class', 'trail'); t.setAttribute('d', 'M' + c[0] + ' ' + c[1] + ' Q' + mx + ' ' + my + ' ' + hub[0] + ' ' + hub[1]); layer.appendChild(t);
            setTimeout(function () { r.remove(); d.remove(); t.remove(); }, 2600);
            feed.textContent = p[1] + ' · ' + p[2] + ' → al Banco';
            feed.classList.remove('swap'); void feed.offsetWidth; feed.classList.add('swap');
        }
        if (!reduce) {
            var timer = null;
            var heroObs = new IntersectionObserver(function (es) {
                es.forEach(function (e) { clearInterval(timer); if (e.isIntersecting) { timer = setInterval(signal, 1400); } });
            });
            setTimeout(function () { signal(); heroObs.observe(stage); }, 2200);
        }
    }

    // Rivelazione allo scorrimento, contatori e anelli.
    function countUp(el) {
        var to = Number(el.dataset.count), t0 = performance.now(), dur = to > 10 ? 1600 : 700;
        if (reduce || to === 0) { el.textContent = to; return; }
        (function step(now) { var p = Math.min(1, (now - t0) / dur), e = 1 - Math.pow(1 - p, 4); el.textContent = Math.round(to * e); if (p < 1) { requestAnimationFrame(step); } })(t0);
    }
    var seen = new IntersectionObserver(function (es) {
        es.forEach(function (e) {
            if (!e.isIntersecting) { return; }
            e.target.classList.add('in');
            e.target.querySelectorAll('[data-count]').forEach(countUp);
            seen.unobserve(e.target);
        });
    }, { threshold: .18, rootMargin: '0px 0px -40px 0px' });
    document.querySelectorAll('[data-reveal], .principle').forEach(function (el) { seen.observe(el); });

    // Come funziona: la scheda cambia stato con il passo visibile.
    var STATES = [
        { cls: 'state-inviata', label: 'Inviata', icon: 'send', bars: 1, msg: 'La parrocchia descrive il bisogno: due ragazzi delle medie, aiuto con i compiti di matematica.', av: 'SL', who: 'Parrocchia Santa Lucia · adesso' },
        { cls: 'state-in_lavorazione', label: 'In lavorazione', icon: 'hand', bars: 2, msg: 'Era la più vecchia della coda: il Banco l\'ha presa in carico. La parrocchia lo vede subito.', av: 'MR', who: 'Maria Rossi, Banco · 9:40' },
        { cls: 'state-in_lavorazione', label: 'Proposta', icon: 'map', bars: 3, msg: 'Candidato suggerito nello stesso comune, sulla mappa: Associazione Mensa Solidale, lun e mer 15–18.', av: 'MR', who: 'Maria Rossi, Banco · 10:05' },
        { cls: 'state-accettata', label: 'Accettata', icon: 'check', bars: 4, msg: 'L\'associazione ha accettato. La parrocchia riceve l\'esito: verranno contattati per il primo incontro.', av: 'AM', who: 'Associazione Mensa Solidale · 14:10' }
    ];
    var card = $('#req-card'), last = 0;
    function setStep(n) {
        if (n === last) { return; } last = n;
        var s = STATES[n];
        var chip = $('#rc-state'); chip.className = 'state chip-state ' + s.cls; chip.textContent = s.label;
        card.querySelectorAll('.bar5 i').forEach(function (b, j) { b.classList.toggle('on', j < s.bars); });
        $('#rc-ic').innerHTML = '<svg class="ico" viewBox="0 0 24 24" aria-hidden="true"><use href="#i-' + s.icon + '"></use></svg>'; $('#rc-msg').textContent = s.msg; $('#rc-av').textContent = s.av; $('#rc-who').textContent = s.who;
        if (!reduce) { card.animate([{ transform: 'scale(.97) rotate(-1deg)' }, { transform: 'scale(1.02) rotate(.4deg)' }, { transform: 'none' }], { duration: 550, easing: 'cubic-bezier(.34,1.56,.64,1)' }); }
        if (n === 3 && !reduce) { confetti(); }
        document.querySelectorAll('#steps li').forEach(function (li) { li.classList.toggle('active', Number(li.dataset.step) === n); });
    }
    function confetti() {
        var box = $('#confetti'), colors = ['#F28C28', '#4B5F1C', '#BFD08A', '#FFC37A', '#2F3D0C'];
        for (var c = 0; c < 26; c++) {
            var p = document.createElement('i');
            p.style.left = (Math.random() * 100) + '%'; p.style.background = colors[c % colors.length];
            p.style.animationDelay = (Math.random() * .3) + 's'; p.style.transform = 'rotate(' + (Math.random() * 180) + 'deg)';
            box.appendChild(p); setTimeout(function (el) { el.remove(); }.bind(null, p), 2200);
        }
    }
    var stepObs = new IntersectionObserver(function (es) {
        es.forEach(function (e) { if (e.isIntersecting) { setStep(Number(e.target.dataset.step)); } });
    }, { rootMargin: '-45% 0px -45% 0px' });
    document.querySelectorAll('#steps li').forEach(function (li) { stepObs.observe(li); });

    // Schede dei ruoli: inclinazione 3D e riflesso che seguono il puntatore.
    if (!reduce && window.matchMedia('(hover: hover)').matches) {
        document.querySelectorAll('[data-tilt]').forEach(function (el) {
            el.addEventListener('pointermove', function (e) {
                var r = el.getBoundingClientRect(), x = (e.clientX - r.left) / r.width, y = (e.clientY - r.top) / r.height;
                el.style.transform = 'perspective(900px) rotateY(' + ((x - .5) * 10) + 'deg) rotateX(' + ((.5 - y) * 8) + 'deg) translateY(-4px)';
                el.style.setProperty('--gx', x * 100 + '%'); el.style.setProperty('--gy', y * 100 + '%');
            });
            el.addEventListener('pointerleave', function () { el.style.transform = ''; });
        });
    }
});
