---
version: 1
slug: "src-main-resources-templates"
primary_target: "src/main/resources/templates"
related_targets: []
---

## Scope
Tutte le pagine server-rendered di PICUS (template Thymeleaf in `src/main/resources/templates/`), stile comune in `static/css/picus.css`. Modo: Operate.

## Direction contract
THESIS: Un gestionale istituzionale da ente regionale, con la struttura e la cura di Bootstrap Italia, vestito con l'arancio, l'oliva e i titoli pesanti del Banco. Rifiuta la pagina-campagna, i cruscotti a card e il grigio SaaS con un accento.
OWN-WORLD: Testata ente in oliva scuro, testata prodotto bianca con wordmark PICUS in sans geometrico pesante (oliva, «US» arancio), fascia arancio a tutta larghezza con il breadcrumb in inchiostro, titolo pagina pesante oliva su beige caldo a tutta larghezza. Corpo in Titillium Web, tabelle a filetti, bottoni pieni oliva e secondari a contorno, focus a doppio anello inchiostro e arancio.
STORY: Chi entra capisce subito ente, prodotto, area e pagina; trova l'azione principale senza cercarla; legge la coda e le pratiche come in qualsiasi servizio pubblico ben fatto.
FIRST VIEWPORT: In alto la testata ente (sottile, oliva scuro) con il link dell'area ed Esci; sotto la wordmark PICUS e il menu dell'area; poi la fascia arancio con il breadcrumb; poi il titolo h1 su beige; il contenuto in una colonna di circa 72rem con l'azione principale come primo bottone.
FORM: canon (uscita standard scelta da Matteo, «più simile a un gestionale, ente regionale»), asticella Bootstrap Italia; seed:49d0ead7a9ff21ab
FINISH: unreviewed and undocumented is unfinished; this build ends with the finish review, the verdict, DESIGN.md, and every shipping raster carrying its provenance

## Vincoli
I testi esistenti non cambiano: molti test MVC verificano presenza e assenza di stringhe. Nessun JavaScript. Font self-hosted. WCAG 2.1 AA, da 375px in su.
