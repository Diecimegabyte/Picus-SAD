---
name: PICUS
description: Gestionale di una rete solidale regionale. Testata oliva, menu laterale per sezioni, card bianche su beige morbido, titoli pesanti, stati a pillola, animazioni brevi che spiegano cosa cambia.
colors:
  orange: "#F28C28"
  orange-soft: "#FDEBD8"
  orange-ink: "#A84E00"
  olive: "#4B5F1C"
  olive-deep: "#2F3D0C"
  olive-soft: "#EEF2E3"
  beige: "#E6E1D6"
  beige-soft: "#F5F2EC"
  ink: "#1F1F1F"
  muted: "#57534A"
  line: "#D6CFBF"
  line-strong: "#B9B09C"
  danger: "#A6211A"
  danger-soft: "#FBEDEC"
  info: "#1F5C8A"
  info-soft: "#E6EFF6"
  surface: "#FFFFFF"
  map-l0: "#F5F2EC"
  map-l1: "#BFD08A"
  map-l2: "#8BA34A"
  map-l3: "#56701F"
  map-l4: "#2F3D0C"
typography:
  display:
    fontFamily: "Poppins, Titillium Web, system-ui, sans-serif"
    fontSize: "clamp(1.6rem, 1.1rem + 2vw, 2.25rem)"
    fontWeight: 800
    lineHeight: 1.2
    letterSpacing: "-0.025em"
  headline:
    fontFamily: "Poppins, Titillium Web, system-ui, sans-serif"
    fontSize: "1.25rem"
    fontWeight: 700
    lineHeight: 1.25
  title:
    fontFamily: "Poppins, Titillium Web, system-ui, sans-serif"
    fontSize: "1.05rem"
    fontWeight: 700
    lineHeight: 1.3
  body:
    fontFamily: "Titillium Web, system-ui, -apple-system, Segoe UI, sans-serif"
    fontSize: "1rem"
    fontWeight: 400
    lineHeight: 1.55
  label:
    fontFamily: "Poppins, Titillium Web, system-ui, sans-serif"
    fontSize: "0.75rem"
    fontWeight: 700
    letterSpacing: "0.06em"
rounded:
  radius: "6px"
  radius-lg: "12px"
  pill: "999px"
shadows:
  shadow-1: "0 1px 2px rgba(47,61,12,.08), 0 1px 1px rgba(47,61,12,.04)"
  shadow-2: "0 6px 18px rgba(47,61,12,.10), 0 2px 4px rgba(47,61,12,.06)"
  shadow-3: "0 18px 48px rgba(31,31,31,.18)"
motion:
  ease: "cubic-bezier(.2, .8, .2, 1)"
  ease-spring: "cubic-bezier(.34, 1.56, .64, 1)"
components:
  topbar:
    backgroundColor: "{colors.olive-deep}"
    textColor: "{colors.surface}"
  side-menu:
    backgroundColor: "{colors.surface}"
    textColor: "{colors.ink}"
  side-menu-current:
    backgroundColor: "{colors.olive-soft}"
    textColor: "{colors.olive-deep}"
  tabbar:
    backgroundColor: "{colors.surface}"
    textColor: "{colors.muted}"
  account-avatar:
    backgroundColor: "{colors.orange}"
    textColor: "{colors.ink}"
    rounded: "50%"
  menu-badge:
    backgroundColor: "{colors.orange}"
    textColor: "{colors.ink}"
    rounded: "{rounded.pill}"
  card:
    backgroundColor: "{colors.surface}"
    rounded: "{rounded.radius-lg}"
    shadow: "{shadows.shadow-1}"
  button-primary:
    backgroundColor: "{colors.olive}"
    textColor: "{colors.surface}"
    rounded: "{rounded.radius}"
  button-primary-hover:
    backgroundColor: "{colors.olive-deep}"
    textColor: "{colors.surface}"
  button-secondary:
    backgroundColor: "{colors.surface}"
    textColor: "{colors.olive}"
    rounded: "{rounded.radius}"
  button-danger:
    backgroundColor: "{colors.surface}"
    textColor: "{colors.danger}"
    rounded: "{rounded.radius}"
  chip-selected:
    backgroundColor: "{colors.olive-deep}"
    textColor: "{colors.surface}"
    rounded: "{rounded.pill}"
  state-inviata:
    backgroundColor: "{colors.info-soft}"
    textColor: "{colors.info}"
  state-lavorazione:
    backgroundColor: "{colors.orange-soft}"
    textColor: "{colors.orange-ink}"
  state-accettata:
    backgroundColor: "{colors.olive-soft}"
    textColor: "{colors.olive}"
  state-rifiutata:
    backgroundColor: "{colors.danger-soft}"
    textColor: "{colors.danger}"
  toast:
    backgroundColor: "{colors.olive-deep}"
    textColor: "{colors.surface}"
    rounded: "{rounded.radius-lg}"
  input-field:
    backgroundColor: "{colors.surface}"
    textColor: "{colors.ink}"
    rounded: "{rounded.radius}"
---

# Design System: PICUS

> **Riferimento visivo:** i mockup in [`mockups/`](mockups/README.md) (pagine navigabili e screenshot) e la [revisione di fattibilità](mockups/revisione.html). Questo documento ne descrive le regole. L'app li adotta con la [#149](https://github.com/SAD-2026-UNINA-Projects/picus-G04-NotSoSAD/issues/149): guscio, stile comune (`static/css/picus.css`), componente elenco, pagina di benvenuto e comunicazioni sono già nel codice.

## Overview

**Creative North Star: "La rete che lavora"**

PICUS è il gestionale di una rete solidale: le organizzazioni del territorio segnalano un bisogno, il Banco lo prende in carico in ordine di arrivo e trova chi può aiutare. Chi lo apre deve capire subito dove si trova, che cosa lo aspetta e qual è il prossimo passo. Le persone sono diverse: le OPT usano spesso il telefono e non sono esperte, il Banco lavora tutto il giorno da desktop sulla coda (`PRODUCT.md`).

Il sistema tiene l'identità del riferimento scelto dal committente: arancio pieno, verde oliva scuro, beige, titoli in un sans geometrico molto pesante. Su questa base costruisce un'interfaccia da applicazione: menu laterale per sezioni, card raggruppate, stati a colpo d'occhio, elenchi che si cercano e si ordinano tutti allo stesso modo.

**Key Characteristics:**
- Una cosa principale per pagina, scritta in chiaro, con il prossimo passo sempre in vista.
- Testata oliva compatta e menu laterale per sezioni su desktop; barra in basso sul telefono.
- Card bianche su fondo beige morbido; tabelle che sul telefono diventano schede.
- Stato con colore, testo e forma insieme: mai il solo colore.
- Ogni elenco con lo stesso componente: ricerca, ordinamento con freccia, «Azzera filtri».
- Animazioni brevi che spiegano cosa è cambiato, spente con «riduci movimento».

## Colors

Palette calda e istituzionale. L'oliva è l'azione, l'arancio è l'accento e l'attenzione, il beige è il fondo, l'inchiostro è il testo.

### Primary
- **Oliva Banco** (#4B5F1C): bottoni pieni, link, voce di menu corrente, barre di avanzamento. Sul bianco dà 7,1:1.
- **Oliva Profondo** (#2F3D0C): testata, titoli h1–h3, hover dei bottoni, filtro selezionato, toast.
- **Oliva Morbido** (#EEF2E3): fondo della voce di menu corrente, dello stato «Accettata», dei messaggi riusciti.

### Accent
- **Arancio Campitura** (#F28C28): avatar, badge dei contatori nel menu, punto delle notifiche, nodo corrente dell'avanzamento, contorno del focus, «US» del wordmark. È una campitura: mai testo bianco sopra, mai testo su bianco.
- **Arancio Testo** (#A84E00): ogni testo o indicatore arancio su fondo chiaro (stato «In lavorazione», etichette, attese lunghe). Sul bianco dà 5,6:1.
- **Arancio Morbido** (#FDEBD8): fondo dello stato «In lavorazione» e «Bozza», degli avvisi e delle icone arancio.

### Neutral
- **Inchiostro** (#1F1F1F): testo corrente, testo sopra l'arancio.
- **Grigio Caldo** (#57534A): testo secondario, didascalie, intestazioni di tabella. Sul bianco dà 7,4:1.
- **Beige** (#E6E1D6) e **Beige Morbido** (#F5F2EC): fondo della pagina (beige morbido), barre vuote, intestazioni delle tabelle e degli strumenti degli elenchi.
- **Filetto** (#D6CFBF) e **Filetto Forte** (#B9B09C): bordi di card, campi e separatori.
- **Bianco** (#FFFFFF): card, campi, pannelli.

### Semantic
- **Rosso Errore** (#A6211A) e **Rosso Morbido** (#FBEDEC): errori, stato «Rifiutata» e «Mancante», azioni che tolgono qualcosa.
- **Blu Informazione** (#1F5C8A) e **Blu Morbido** (#E6EFF6): stato «Inviata», avvisi informativi.

### Mappa
Scala sequenziale oliva a 5 classi (`--map-l0`…`--map-l4`): nessuna, 1, 2–4, 5–9, 10 o più OPT. Classi adiacenti distinguibili anche con i daltonismi; il comune scelto ha il bordo arancio.

Nei candidati del dettaglio Banco la stessa scala conta la **vicinanza** al comune della richiesta (#230), con ogni candidato nel comune in cui lavora (sede o comune coperto più vicino): `l4` nel comune della richiesta, `l3` in un comune confinante, `l2` più lontano, `l1` confinante senza candidati (la zona), `l0` il resto. Le pillole di vicinanza nella tabella usano gli stessi colori: `l4` e `l3` con testo bianco, `l2` con testo scuro, «Da remoto» con bordo tratteggiato.

### Named Rules
**The Orange Is Not Text Rule.** L'arancio pieno non porta mai testo bianco e non è mai testo su bianco. Il testo arancio usa l'Arancio Testo; il testo sopra l'arancio è inchiostro.

**The Olive Action Rule.** L'oliva è il colore dell'azione. Azione piena oliva, azione secondaria bianca con contorno, azione che toglie qualcosa rossa a contorno.

**The Never Color Alone Rule.** Uno stato si legge anche senza colori: pillola con punto, testo dello stato e, dove serve, un'icona.

## Typography

**Display Font:** Poppins (pesi 700 e 800). **Body Font:** Titillium Web (pesi 400 e 600). I font sono serviti dall'app, non da un CDN.

### Hierarchy
- **Display** (800, da 1.6rem a 2.25rem, tracking -0.025em, Oliva Profondo): un solo h1 per pagina, nella testa della pagina.
- **Headline** (700, 1.25rem): titoli di sezione h2 e di card.
- **Title** (700, 1.05rem): h3, titoli dei passi, nomi nelle schede.
- **Body** (400, 1rem, interlinea 1.55): testo corrente; il grassetto del corpo è 600.
- **Label** (700, 0.72–0.78rem, maiuscolo, tracking 0.06–0.08em, Poppins): titoli delle sezioni del menu, etichette dei numeri, intestazioni di tabella.
- **Numeri** (800, da 1.75rem a 2.25rem, Poppins, Oliva Profondo): conteggi nelle scrivanie e nei riepiloghi.

### Named Rules
**The One Display Rule.** Un solo h1 per pagina. Fa eccezione solo la pagina di benvenuto pubblica, che ha un titolo grande di presentazione.

## Layout

### Guscio delle aree
- **Testata** (`.topbar`): fascia Oliva Profondo con wordmark, campanella delle notifiche e menu account. Resta in alto mentre si scorre.
- **Menu laterale** (`.side`, 16rem): voci con icona raggruppate per sezione (es. Banco: Rete, Rendicontazione, Comunicazioni), con badge dei contatori. La voce corrente ha fondo Oliva Morbido e una barretta oliva a sinistra. In fondo un riquadro d'aiuto del ruolo e la voce «Esci».
- **Barra in basso** (`.tabbar`, sotto i 960px): 4–5 voci principali del ruolo con icona e nome breve; la voce corrente ha la barretta oliva sopra. Le altre voci si raggiungono dalla home dell'area.
- **Contenuto** (`.page`): larghezza massima 76rem, griglia con 1.5rem tra i blocchi. In testa: briciole di pane (`.crumbs`), h1, una frase che dice a cosa serve la pagina, l'azione principale a destra.

### Responsive
- Funziona da 320px a 1920px senza scorrimento orizzontale della pagina. Verificato su tutte le pagine dei mockup a 320, 375, 414, 768, 1024, 1280, 1440 e 1920px.
- Sotto i 960px sparisce il menu laterale, compare la barra in basso, e nella testata restano wordmark, campanella e avatar. La barra mostra le voci principali e «Altro», che apre dal basso il menu completo dell'area con le stesse sezioni e gli stessi contatori: nessuna funzione resta irraggiungibile dal telefono.
- Le tabelle con classe `stack` diventano schede sotto i 720px; quelle che devono restare tabelle scorrono dentro il loro riquadro.
- Il riquadro che scorre (`.table-wrap`, e nell'app `.table-scroll` e `.history`) ha `position: relative`: senza, il testo nascosto per gli screen reader (in posizione assoluta) esce e fa scorrere tutta la pagina.
- Gli elementi delle griglie hanno `min-width: 0`; le parole lunghe senza spazi (percorsi, codici) vanno a capo.
- Le schede di sezione e le schede interne vanno a capo come pillole sotto i 640px, così nessuna resta nascosta fuori schermo.

## Elevation & Depth

Profondità leggera e funzionale:
- **shadow-1** sulle card a riposo, **shadow-2** su hover e sulle card sollevate, **shadow-3** su toast, pannelli e finestre di conferma.
- Il pannello laterale e le finestre modali oscurano il resto con un velo inchiostro.
- Nessuna ombra colorata, nessuna ombra a spostamento netto.

## Shapes

- **Raggio 6px** (`--radius`): bottoni, campi, avvisi.
- **Raggio 12px** (`--radius-lg`): card, pannelli, toast, scelte grandi.
- **Pillola** (999px): stati, filtri, badge, schede di sezione sul telefono.
- **Cerchio**: avatar, nodi dell'avanzamento, icone tonde.

## Components

### Bottoni
- **Primario** oliva pieno con testo bianco; **secondario** bianco con contorno Filetto Forte e testo oliva; **fantasma** senza fondo per azioni minori; **pericolo** bianco con testo rosso, che si riempie di rosso all'hover.
- Altezza minima 2.5rem, 3.25rem per il grande. Il testo dice il verbo («Proponi all'erogatore», «Prendi in carico»), mai «OK» o «Procedi».
- Icona a sinistra del testo; il chevron a destra per «vai avanti».

### Card e numeri
- **Card** (`.card`, `.card-pad`, `.card-head`): bianca, filetto, raggio 12px, shadow-1.
- **Numeri** (`.kpi`): etichetta in maiuscolo con icona, numero grande, frase sotto; una barretta in basso si allunga all'hover. Su desktop sono link alla sezione corrispondente.

### Stati
Pillola con punto colorato e testo, sempre insieme (`.state-*`): Inviata (blu), In lavorazione (arancio, il punto pulsa), Accettata (oliva), Rifiutata (rosso), Bozza (arancio), Mancante (rosso), Inviata/consegnata (oliva scuro), Revocato (beige barrato).

### Componente elenco
Uno solo per tutte le pagine con un elenco (`.list-tools`):
- **Ricerca** testuale sull'elenco.
- **Ordinamento** cliccando il nome della colonna, con freccia su/giù; sul telefono una barra «Ordina» con gli stessi campi.
- **Conteggio** degli elementi mostrati e **«Azzera filtri»**.
- **Filtri a pillola** (`.chip`) con il numero, sopra l'elenco.
- **Paginazione** (`.pager`) per gli elenchi lunghi lato server: «Più recenti / Meno recenti» con «Pagina N di M · righe». Una pagina che non esiste dice quante pagine ci sono e offre «Prima pagina». Ricerca e ordinamento lavorano sulla pagina mostrata.
- L'ordine di partenza è quello del server; senza JavaScript l'elenco resta com'è.

### Pannello laterale di dettaglio
`.drawer` apre il dettaglio di un elemento senza lasciare l'elenco: coda del Banco, richieste dell'OPT, schede inviate.
- Testa con numero, titolo e stato; corpo con avanzamento, dati, testo; piede con le azioni.
- Le sezioni dipendono dallo stato. Per esempio, nella coda del Banco: «Prendi in carico» solo sulla richiesta più vecchia; «Proponi» con i candidati e la mappa; «Registra accettazione / rifiuto» se il candidato non ha un account; «Rifiuta definitivamente» con motivazione; storico delle proposte.
- È modale: mentre è aperto il resto della pagina è inerte e Tab / Maiusc+Tab girano dentro il pannello. Si chiude con la X, con Esc e cliccando il velo; il focus torna al link. Nell'app il pannello carica la pagina di dettaglio esistente (`static/js/pannello.js`): senza JavaScript, o con Ctrl+clic, il link apre la pagina intera.

### Avanzamento e cronologia
- **Avanzamento** (`.tracker`): 4 nodi collegati (Inviata, Presa in carico, Proposta, Esito). Fatti in oliva con spunta, corrente in arancio con alone.
- **Cronologia** (`.timeline`): passaggi dal più recente, con icona, frase e data.

### Form
- **Campi** (`.input`, `.select`, `.textarea`): bianchi, filetto, raggio 6px; al focus il bordo diventa oliva con un alone oliva leggero. L'errore ha bordo rosso e il messaggio sotto.
- **Scelte grandi** (`.choice`): radio o checkbox in una card con icona, titolo e descrizione; la scelta fatta ha il bordo oliva e la spunta.
- **Segmenti** (`.seg`): due o tre opzioni in una pillola.
- **Passi numerati** (`.step-card`) per i form lunghi, nell'ordine in cui si pensa: per una comunicazione prima i destinatari, poi il testo, poi gli allegati.
- **Barra di invio** (`.send-bar`) che resta in vista in fondo con il riepilogo («Riceveranno 8 · Tutte le OPT») e l'azione.
- **Procedura a passi** (`[data-wizard]`) con indicatore dei passi, per la nuova richiesta dell'OPT.
- **Regole della password** (`.pwd-rules`) che si spuntano mentre si scrive: da 12 a 64 caratteri, diversa dall'attuale, uguale nei due campi.
- **Avviso privacy** (`.privacy-msg`) sotto ogni testo libero, mentre si scrive, se compare un codice fiscale. L'invio resta bloccato anche dal server.

### Editor di testo
`.rte` per le comunicazioni del Banco: stile del paragrafo (testo, titolo, sottotitolo), grassetto, corsivo, sottolineato, barrato, 6 colori leggibili su fondo chiaro, evidenziato, elenchi, collegamenti solo `https`, annulla e ripeti. Incollando arriva solo il testo. Il contenuto salvato è pulito dal server con una lista chiusa di tag ([ADR-012](docs/adr/ADR-012-testo-formattato-nelle-comunicazioni.md)).

### Schede di sezione
`.subnav`: linguette fatte di link per le pagine di una stessa sezione, con il conteggio. Comunicazioni del Banco: **Scrivi**, **Inviate**, **Liste di destinatari**. Le schede dentro una pagina (`.tabs`, `role="tab"`) seguono lo stesso aspetto.

### Messaggi
- **Avvisi** (`.alert-info`, `-warn`, `-ok`, `-danger`): icona, testo in grassetto che dice cosa succede, frase che dice cosa fare.
- **Toast** in basso a destra (sopra la barra sul telefono) per l'esito di un'azione appena fatta: fondo Oliva Profondo, icona arancio, sparisce da solo.
- **Stati vuoti** (`.empty-state`): dicono cosa succede e dove comparirà il lavoro, senza colori di allarme.

### Conferme
Ogni azione che non si annulla chiede conferma in una finestra (`dialog.confirm`): titolo-domanda, conseguenza in una frase, riepilogo se serve, «Annulla» e il verbo dell'azione. Il focus parte da «Annulla». Senza JavaScript il form si invia e i controlli restano quelli del server.

### Menu account
Sull'avatar nella testata: nome e ruolo, «Cambia password», «Esci da PICUS». Si apre col clic, si chiude con Esc o cliccando fuori. Il nome lungo è troncato nella testata e intero nel menu; le voci sono alte almeno 44px. «Esci» è anche in fondo al menu laterale. Se in pagina ci sono modifiche non salvate, avvisa prima di uscire. Nell'app è il form `POST /logout` con CSRF.

### Mappa dei comuni
- SVG generato dai confini ISTAT (CC-BY 4.0, crediti sotto la mappa), reso dal server: ogni comune è un link con il nome come titolo.
- **Offerta delle OPT:** filtri per misura, provincia e comune; zoom animato sulla provincia o sul comune; pannello con le OPT e le fasce orarie.
- **Candidati nel dettaglio della richiesta (#230):** comuni colorati per vicinanza al comune della richiesta, che ha il bordo oliva scuro tratteggiato. Scegliendo un candidato la mappa inquadra richiesta e candidato con uno zoom di 0,45 s; una linea tratteggiata li collega, con l'etichetta «Richiesta» e un punto arancio sul candidato. Il Centro PICUS lavora da remoto: non è contato sulla mappa e non ha linea verso la sua sede. Clic su un comune per vedere i candidati contati lì. Senza JavaScript restano colori e bordo, sulla provincia della richiesta.
- **Perché quell'ordine:** sopra la tabella una frase con il comune della richiesta e un «Come funziona l'ordine» apribile con le quattro regole di US-08b. Ogni riga mostra la pillola di vicinanza e gli appuntamenti accettati; il suggerito ha la pillola arancio «Suggerito».
- I bordi non crescono con lo zoom (`vector-effect: non-scaling-stroke`); il focus da tastiera colora il bordo di arancio.

### Pagina di accesso
Due colonne da 960px in su: a sinistra la presentazione con il mantra «Una rete per chi *ha bisogno*.», tre frasi chiave e l'illustrazione; a destra il modulo su beige morbido. Sotto i 960px il modulo va in cima. Il messaggio di errore guida al recupero della password; il campo password ha «Mostra». Dopo l'uscita compare «Sei uscito da PICUS». L'anteprima del ruolo mentre si scrive lo username non c'è: direbbe chi è registrato (QS-02).

L'illustrazione **Campania solidale** (`campania-solidale.webp`, 1200×496) è nei colori del brand: le opere delle cinque province, la rete che le collega, le persone che si aiutano. Scelta da Matteo il 23/11/2026, generata con Gemini e ritagliata senza logo. È decorativa (`alt=""`).

### Pagina di errore
`templates/error.html` al posto della pagina bianca di Spring Boot: dentro il guscio, una card con il codice grande in oliva, un titolo che dice cosa è successo («Pagina non trovata», «Accesso non consentito», «Si è verificato un errore»), una frase su cosa fare e il pulsante «Vai alla pagina iniziale». Mai dettagli tecnici.

### Pagina di benvenuto pubblica
Visibile prima dell'accesso (`GET /` per chi non ha fatto l'accesso, `GET /benvenuto` per tutti), rivolta alle OPT, che sono le principali utenti. Sobria e minimale, su richiesta del capogruppo del 01/12/2026:
- apertura chiara (dal beige all'arancio tenue) con il titolo grande, la parola «bisogno» in arancio sottolineata, due pulsanti (Accedi a PICUS, Perché PICUS) e la mappa dei comuni in più tonalità decorative fisse calcolate dal server (`MappaBenvenuto`);
- «Perché esiste»: la finalità morale del progetto, con tre valori (Dignità, Equità, Rete);
- «Come funziona per voi»: i quattro passi dal punto di vista dell'OPT;
- domande frequenti e invito ad accedere.

Solo l'apertura è animata, una volta al caricamento (`static/js/benvenuto.js`): il titolo entra parola per parola, testo e pulsanti salgono in dissolvenza, la mappa si accende da ovest a est; tre sfere di colore sfumate si muovono lente sullo sfondo. Il resto della pagina è statico. Senza JavaScript o con «riduci movimento» tutto compare subito. Niente dati a schermo (contatori, segnali, attività «in diretta»). Le etichette sopra i titoli sono ammesse solo qui.

### Nomi nell'interfaccia
I nomi dicono cosa c'è dentro, non come lo chiama il codice o il portale:
- «Dati quantitativi» per l'OPT e «Dati quantitativi OPT» per il Banco, al posto di «Sezione 1» (nomi scelti dal gruppo in #202). Il nome del portale resta come sottotitolo: «Sezione 1 del portale ministeriale».
- «Liste di destinatari» al posto di «Gruppi destinatari».

Classi e tabelle del codice non cambiano nome.

## Motion

- Durata tra 0,2 e 0,9 secondi, curva `--ease`; `--ease-spring` solo per piccoli elementi che «saltano» (spunta, nodo).
- Le animazioni spiegano un cambiamento: entrata dei contenuti a cascata, riga aggiornata che si illumina, contatori che salgono, pannello che scorre dentro, toast che entra, zoom della mappa che accompagna lo sguardo, punto pulsante sullo stato «In lavorazione».
- Niente animazioni infinite nelle aree di lavoro, salvo il punto dello stato in corso e il nodo corrente dell'avanzamento.
- Con `prefers-reduced-motion: reduce` tutte le animazioni e le transizioni si spengono e i contenuti compaiono subito.

## Accessibility

- WCAG 2.1 AA: contrasto del testo ≥ 4,5:1 (vedi i valori sui colori), tutto usabile da tastiera, focus sempre visibile (contorno arancio di 3px).
- Link «Vai al contenuto» in cima a ogni pagina.
- Icone decorative con `aria-hidden`; i badge hanno un testo nascosto («4 da gestire»).
- Messaggi con `role="status"` o `role="alert"`; conteggi e risultati che cambiano con `aria-live`.
- Bersagli toccabili alti almeno 44px sul telefono.

## Do's and Don'ts

### Do:
- **Do** mettere una sola cosa principale per pagina, con l'azione principale in vista e a destra del titolo.
- **Do** usare il componente elenco su ogni elenco, con ricerca, ordinamento e «Azzera filtri».
- **Do** mostrare lo stato con pillola, punto e testo insieme.
- **Do** chiedere conferma prima delle azioni che non si annullano, con il verbo sul pulsante.
- **Do** scrivere lo stato vuoto come istruzione: cosa succede e dove comparirà il lavoro.
- **Do** accompagnare ogni testo libero con l'avviso privacy e il controllo del codice fiscale lato server.
- **Do** provare ogni pagina da 320px e con «riduci movimento».
- **Do** mettere la ricerca anche negli elenchi da spuntare lunghi (`data-list-search`: solo ricerca, senza ordinamento né schede).
- **Do** dare ai campi numerici di una griglia la stessa larghezza, qualunque sia l'intestazione della colonna.
- **Do** tenere lo stile in `static/css/picus.css` e il JavaScript in `static/js/`, come miglioramento progressivo.

### Don't:
- **Don't** mettere testo bianco sopra l'arancio pieno (2,4:1) o usare l'arancio pieno come colore del testo.
- **Don't** usare il colore come unico segnale di stato.
- **Don't** mettere `<style>`, `<script>` o attributi `style` nei template.
- **Don't** nascondere voci di menu o schede fuori dallo schermo: vanno a capo, stanno nella barra in basso o in «Altro».
- **Don't** usare il rosso per azioni normali: è per errori e rimozioni.
- **Don't** aggiungere animazioni decorative nelle aree di lavoro; nella pagina di benvenuto è animata solo l'apertura.
- **Don't** usare testo sottolineato come azione: «Torna…», «Elenco…» e le azioni in fondo alle righe sono pulsanti (`.button-ghost`, `.button-secondary`). Il link sottolineato resta solo dentro le frasi e nelle briciole di pane.
- **Don't** usare icone a font, caratteri-icona o i loghi del riferimento.
- **Don't** cambiare un testo visibile senza aggiornare i test delle pagine che lo verificano.
- **Don't** usare una ricerca globale nella testata: ogni elenco ha la sua (una ricerca su tutti i moduli violerebbe i confini di ADR-001).
