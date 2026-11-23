// Filtro della mappa dell'offerta: tiene coerenti provincia e comune.
// Cambiare la provincia azzera il comune (si va alla provincia o a tutta la Campania);
// scegliere un comune allinea la provincia. Senza JavaScript vale il comune, come decide il server.
(function () {
    'use strict';

    var provincia = document.getElementById('provincia');
    var comune = document.getElementById('comune');
    if (!provincia || !comune) { return; }

    provincia.addEventListener('change', function () {
        comune.value = '';
    });

    comune.addEventListener('change', function () {
        var scelto = comune.options[comune.selectedIndex];
        if (scelto && scelto.dataset.provincia) { provincia.value = scelto.dataset.provincia; }
    });
})();
