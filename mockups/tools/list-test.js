// Prova automatica degli strumenti degli elenchi su una pagina dei mockup.
(async () => {
  const wait = ms => new Promise(r => setTimeout(r, ms));
  await wait(400);
  const report = [];
  for (const tools of document.querySelectorAll('.list-tools')) {
    const sel = tools.dataset.for, target = document.querySelector(sel);
    const isTable = target.tagName === 'TABLE';
    const items = () => (isTable ? [...target.tBodies[0].rows] : [...target.children]).filter(e => !e.hasAttribute('data-list-ignore'));
    const visible = () => items().filter(e => !e.hidden).length;
    const r = { list: sel, items: items().length, problems: [] };
    if (!tools.querySelector('input[type=search]')) r.problems.push('manca la ricerca');
    if (!tools.querySelector('.list-reset')) r.problems.push('manca Azzera filtri');
    const btns = isTable ? [...target.tHead.querySelectorAll('.sort-btn')] : [...tools.querySelectorAll('.sort-btn')];
    if (!btns.length) r.problems.push('nessun campo ordinabile');
    r.fields = btns.map(b => b.textContent.trim());
    for (const b of btns) {
      b.click();
      const first = b.querySelector(".arrow").innerHTML;
      b.click();
      const second = b.querySelector(".arrow").innerHTML;
      const seen = first + second;
      if (!(seen.includes("M6 11l6-6") && seen.includes("M6 13l6 6"))) r.problems.push('freccia sbagliata su ' + b.textContent.trim());
      if (b.getAttribute('aria-pressed') !== 'true') r.problems.push('aria-pressed mancante su ' + b.textContent.trim());
    }
    if (isTable) {
      const th = target.tHead.querySelector('th[aria-sort="descending"]');
      if (!th) r.problems.push('aria-sort non aggiornato');
    }
    const input = tools.querySelector('input[type=search]');
    input.value = 'zzqqxx'; input.dispatchEvent(new Event('input'));
    const empty = (isTable ? (target.closest('.table-wrap') || target) : target).nextElementSibling;
    if (visible() !== 0) r.problems.push('la ricerca non filtra');
    if (!empty || !empty.classList.contains('list-empty') || empty.hidden) r.problems.push('manca il messaggio senza risultati');
    tools.querySelector('.list-reset').click();
    await wait(50);
    if (visible() !== items().length) r.problems.push('Azzera non mostra tutto (' + visible() + '/' + items().length + ')');
    if (input.value) r.problems.push('Azzera non svuota la ricerca');
    r.count = tools.querySelector('.list-count').textContent;
    report.push(r);
  }
  return report;
})()
