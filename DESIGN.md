---
name: PICUS
description: Gestionale istituzionale per un ente regionale: testata oliva, fascia arancio, titoli pesanti su beige, tabelle a filetti.
colors:
  orange: "#F28C28"
  orange-ink: "#A84E00"
  olive: "#4B5F1C"
  olive-deep: "#2F3D0C"
  beige: "#E6E1D6"
  beige-soft: "#F5F2EC"
  ink: "#1F1F1F"
  muted: "#57534A"
  line: "#D6CFBF"
  line-strong: "#B9B09C"
  danger: "#A6211A"
  danger-soft: "#FBEDEC"
  ok-soft: "#EEF2E3"
  surface: "#FFFFFF"
typography:
  display:
    fontFamily: "Poppins, Titillium Web, system-ui, sans-serif"
    fontSize: "clamp(2rem, 1.2rem + 3vw, 3.25rem)"
    fontWeight: 800
    lineHeight: 1.1
    letterSpacing: "-0.025em"
  headline:
    fontFamily: "Poppins, Titillium Web, system-ui, sans-serif"
    fontSize: "1.5rem"
    fontWeight: 700
    lineHeight: 1.25
    letterSpacing: "-0.01em"
  title:
    fontFamily: "Poppins, Titillium Web, system-ui, sans-serif"
    fontSize: "1.125rem"
    fontWeight: 700
    lineHeight: 1.3
  body:
    fontFamily: "Titillium Web, system-ui, -apple-system, Segoe UI, sans-serif"
    fontSize: "1.0625rem"
    fontWeight: 400
    lineHeight: 1.6
  label:
    fontFamily: "Poppins, Titillium Web, system-ui, sans-serif"
    fontSize: "0.8125rem"
    fontWeight: 700
    letterSpacing: "0.06em"
rounded:
  radius: "4px"
components:
  band:
    backgroundColor: "{colors.orange}"
    textColor: "{colors.ink}"
  masthead-ente:
    backgroundColor: "{colors.olive-deep}"
    textColor: "{colors.surface}"
  page-title:
    backgroundColor: "{colors.beige}"
    textColor: "{colors.olive}"
    typography: "{typography.display}"
  button-primary:
    backgroundColor: "{colors.olive}"
    textColor: "{colors.surface}"
    rounded: "{rounded.radius}"
    padding: "0.5rem 1.25rem"
  button-primary-hover:
    backgroundColor: "{colors.olive-deep}"
    textColor: "{colors.surface}"
  button-secondary:
    backgroundColor: "{colors.surface}"
    textColor: "{colors.olive}"
    rounded: "{rounded.radius}"
    padding: "0.25rem 0.875rem"
  button-danger:
    backgroundColor: "{colors.surface}"
    textColor: "{colors.danger}"
    rounded: "{rounded.radius}"
    padding: "0.25rem 0.875rem"
  button-danger-hover:
    backgroundColor: "{colors.danger}"
    textColor: "{colors.surface}"
  input-field:
    backgroundColor: "{colors.surface}"
    textColor: "{colors.ink}"
    rounded: "{rounded.radius}"
    padding: "0.5rem 0.75rem"
  alert-error:
    backgroundColor: "{colors.danger-soft}"
    textColor: "{colors.danger}"
    rounded: "{rounded.radius}"
    padding: "0.875rem 1.25rem"
  alert-status:
    backgroundColor: "{colors.ok-soft}"
    textColor: "{colors.ink}"
    rounded: "{rounded.radius}"
    padding: "0.875rem 1.25rem"
---

# Design System: PICUS

## Overview

**Creative North Star: "Il Gestionale dell'Ente"**

PICUS è un gestionale istituzionale. Chi lo apre deve riconoscere subito l'ente, il prodotto, l'area in cui si trova e la pagina aperta, nell'ordine in cui la testata li dispone: fascia dell'ente, wordmark, menu dell'area, fascia del percorso, titolo. Il sistema è sobrio e leggibile, con la struttura di un sito della pubblica amministrazione e la cura dei componenti Bootstrap Italia. Il carattere visivo viene dal riferimento scelto dal committente: arancio pieno, verde oliva scuro, fondo beige nel titolo, titoli in un sans geometrico molto pesante. Il logo e le fotografie di quel sito non sono usati.

La densità è media e il contenuto sta in una colonna di circa 72rem. Il colore lavora per ruoli fissi: l'oliva è l'azione e il titolo, l'arancio è la campitura della fascia del percorso, il beige segna il titolo della pagina. Nessun accento decorativo. Non ci sono cruscotti a card, né pagine di campagna, né grigio di prodotto SaaS con un solo accento.

**Key Characteristics:**
- Testata a tre fasce (ente oliva scuro, prodotto bianco, fascia arancio) sopra il contenuto.
- Titoli pesanti in Poppins, corpo in Titillium Web.
- Azioni piene in oliva, azioni secondarie a contorno, azioni distruttive in rosso a contorno.
- Tabelle a filetti, senza righe a zebra e senza card.
- Focus a doppio anello, inchiostro e arancio, visibile su ogni elemento interattivo.

## Colors

Palette calda e istituzionale: due verdi oliva per l'azione, due arancio per la fascia e l'accento testuale, beige per le superfici di sfondo del titolo, inchiostro per il testo.

### Primary
- **Oliva Banco** (#4B5F1C): titoli di pagina e di sezione, link, bottoni pieni, bordo della tabella sotto l'intestazione. Sul bianco dà 7,1:1.
- **Oliva Profondo** (#2F3D0C): fascia dell'ente, stato di hover dei bottoni e dei link, testo bianco sopra questo fondo nella testata.

### Accent
- **Arancio Campitura** (#F28C28): fascia del percorso a tutta larghezza, evidenziazione dei badge «nuovo», selezione del testo, anello esterno del focus. È una campitura: mai testo bianco sopra, mai testo su bianco.
- **Arancio Testo** (#A84E00): indicatore della voce di menu corrente e ogni testo o indicatore arancio su fondo bianco. Sul bianco dà 5,6:1.

### Neutral
- **Inchiostro** (#1F1F1F): testo del corpo, testo sulla fascia arancio, bordo dell'anello di focus.
- **Grigio Caldo** (#57534A): testo secondario, intestazioni di tabella, bordo inferiore dei campi. Sul bianco dà 7,4:1, sul beige 5,6:1.
- **Beige Titolo** (#E6E1D6): fondo a tutta larghezza del titolo di pagina.
- **Beige Morbido** (#F5F2EC): righe evidenziate delle tabelle, pannelli dei riepiloghi (`dl`).
- **Filetto** (#D6CFBF) e **Filetto Forte** (#B9B09C): separatori, bordi di articoli e fieldset, bordo dei menu di scorrimento.
- **Bianco** (#FFFFFF): fondo della pagina e delle superfici di input, testo sopra gli oliva.

### Semantic
- **Rosso Errore** (#A6211A): testo e bordi di errore, azioni che tolgono qualcosa (disattiva, elimina, rifiuta). Sul bianco dà circa 7,4:1.
- **Rosso Errore Morbido** (#FBEDEC): fondo dei messaggi di errore.
- **Verde Esito** (#EEF2E3): fondo dei messaggi di stato riusciti, con bordo oliva.

### Named Rules
**The Orange Is Not Text Rule.** L'arancio pieno non porta mai testo bianco e non è mai testo su bianco. Il testo e gli indicatori arancio su bianco usano l'Arancio Testo (#A84E00). Il testo sopra la fascia arancio è inchiostro.

**The Olive Action Rule.** Il verde oliva è l'unico colore dell'azione. Un'azione piena è oliva; un'azione secondaria è bianca con contorno oliva; un'azione che toglie qualcosa è rossa con contorno rosso.

## Typography

**Display Font:** Poppins (fallback: Titillium Web, system-ui, sans-serif). Pesi caricati: 700 e 800.
**Body Font:** Titillium Web (fallback: system-ui, -apple-system, Segoe UI, sans-serif). Pesi caricati: 400 e 600.
**Label Font:** Poppins 700 in maiuscolo, per fascia del percorso, voci di menu e badge; le intestazioni di tabella usano Titillium Web 600 in maiuscolo.

**Character:** Poppins dà ai titoli il peso istituzionale del riferimento; Titillium Web tiene il corpo umanista e arioso, leggibile anche con molto testo in un'amministrazione.

### Hierarchy
- **Display** (800, da 2rem a 3.25rem con clamp, interlinea 1.1, tracking -0.025em): solo il titolo h1 di pagina, su fondo beige a tutta larghezza.
- **Headline** (700, 1.5rem, interlinea 1.25, tracking -0.01em): titoli di sezione h2, sempre oliva.
- **Title** (700, 1.125rem, interlinea 1.3): titoli h3 e legend dei fieldset (legend a 1rem).
- **Body** (400, 1.0625rem, interlinea 1.6; 1rem sotto i 768px): testo corrente. Paragrafi limitati a 70ch.
- **Label** (700, 0.8125rem, tracking 0.06em, maiuscolo): fascia del percorso, badge, intestazioni di tabella (Titillium Web 600). Il grassetto del testo corrente è 600.
- **Navigazione d'area** (700, 0.9375rem, tracking 0.02em, maiuscolo, Poppins): solo nel menu dell'area.

### Named Rules
**The One Display Rule.** Il titolo grande a tutta larghezza compare una volta per pagina, come h1. Titoli di sezione e di tabella restano nella scala più piccola.

## Layout

Colonna fissa: il contenuto è centrato con larghezza massima di 72rem (`--wrap`) e margine laterale fluido tra 1rem e 2.5rem (clamp su 4vw). La testata è a larghezza piena, il suo contenuto segue la stessa colonna. Il corpo principale ha 4rem di spazio sotto.

Ritmo verticale: i blocchi (paragrafi, liste, tabelle, form, sezioni) hanno 1.25rem sotto; i titoli h2 hanno 2.5rem sopra e 0.75rem sotto, h3 2rem sopra e 0.5rem sotto. I valori osservati seguono una scala di passi da 0.125rem (0.25, 0.5, 0.75, 1, 1.25, 1.5, 1.75, 2, 2.5rem) e non sono token nominati.

Testata: fascia dell'ente alta 2.75rem, area del prodotto con wordmark a 2.25rem, menu d'area alto 3rem con voci in riga che scorrono in orizzontale se non entrano. Fascia del percorso alta 2.75rem.

Responsive: sotto i 768px (47.99rem) il sottotitolo del prodotto è nascosto, il wordmark scende a 1.875rem, il link dell'area nella fascia dell'ente è nascosto (l'area resta nella fascia del percorso), il menu d'area va a capo invece di scorrere, i riepiloghi `dl` diventano una colonna sola, i campi di input perdono il limite di larghezza. Il layout deve funzionare da 375px.

## Elevation & Depth

Il sistema è piatto. Non usa ombre di elevazione: la profondità si esprime con i filetti (`--line`, `--line-strong`), con i fondi tonali (beige, beige morbido, rosso morbido, verde esito) e con la campitura della fascia arancio. L'unico uso di ombra è il focus.

### Shadow Vocabulary
- **Anello di focus** (`box-shadow: 0 0 0 6px #F28C28`, con `outline: 3px solid #1F1F1F; outline-offset: 2px`): su ogni elemento interattivo in focus da tastiera. Non cambia con lo stato di hover.
- **Bordo di scorrimento** (gradiente radiale inchiostro al 22%, 0.875rem di larghezza): sul lato di una tabella o di un riquadro scorrevole dove c'è altro contenuto. Indica lo scorrimento, non è elevazione.

### Named Rules
**The Flat Surface Rule.** Nessuna superficie ha ombra a riposo. Le superfici si distinguono per fondo e filetto.

## Shapes

Angoli quasi squadrati: il raggio è unico, 4px (`--radius`), su bottoni, campi, articoli, fieldset, riquadri di messaggio e pannelli. La fascia arancio, la fascia dell'ente e il titolo beige sono rettangoli a tutta larghezza senza angoli arrotondati. Le tabelle sono a filetti orizzontali, senza bordi verticali né angoli. Le campiture e i filetti sono il linguaggio di forma: non ci sono pill, icone in cerchio né forme decorative.

## Components

Ogni componente è sobrio e riconoscibile per il suo ruolo: la fascia comunica dove si è, il bottone comunica che cosa si può fare.

### Buttons
- **Shape:** raggio di 4px (`--radius`), altezza minima 2.75rem per il bottone pieno, 2.25rem per quello in tabella o in pannello.
- **Primary:** fondo oliva (#4B5F1C) con bordo di 2px oliva, testo bianco in Poppins 700 a 1rem, padding 0.5rem 1.25rem. È l'azione principale della pagina, e in ogni form è il primo bottone.
- **Hover / Focus:** l'hover porta fondo e bordo a Oliva Profondo (#2F3D0C). Il focus è l'anello di focus descritto sopra. Le transizioni sono di 0.15s, solo se l'utente non ha chiesto movimento ridotto.
- **Secondary:** fondo bianco, testo e bordo oliva. Usato nelle tabelle e nei pannelli, dove non deve esserci un bottone pieno per riga. L'hover lo riempie di Oliva Profondo con testo bianco.
- **Danger:** fondo bianco, testo e bordo Rosso Errore. Vale per le azioni che tolgono qualcosa: disattiva, elimina, rifiuta. Riconosciuto dall'URL del form (`deactivate`, `delete`, `reject`), non da una classe. L'hover lo riempie di rosso con testo bianco.

### Band (fascia del percorso)
- **Style:** fondo Arancio Campitura a tutta larghezza, testo inchiostro in Poppins 700 maiuscolo a 0.8125rem.
- **Separator:** il carattere «›» tra le voci, con 0.75rem di margine. È un separatore tipografico, non un'icona.
- **State:** la voce di pagina è l'ultima, senza link. I link della fascia sono inchiostro, con sottolineatura all'hover.

### Masthead (testata ente e prodotto)
- **Ente:** fascia Oliva Profondo, testo bianco, 0.9375rem. Il pulsante «Esci» ha testo bianco e contorno bianco al 70% di opacità, con hover bianco e testo Oliva Profondo.
- **Prodotto:** fondo bianco. Il wordmark «PIC» in oliva e «US» in arancio, Poppins 800 a 2.25rem. Il colore arancio di «US» è un'eccezione d'identità della wordmark, non un colore di testo: il testo su bianco resta oliva o inchiostro.
- **Area menu:** fondo bianco con filetto superiore. Voci in Poppins 700 maiuscolo, oliva, con filetto inferiore di 4px trasparente, che diventa Filetto Forte all'hover. La voce corrente è inchiostro con filetto Arancio Testo.

### Page title (titolo di pagina)
- **Style:** h1 in Poppins 800, oliva, su fondo Beige Titolo che occupa tutta la larghezza della finestra, anche fuori dalla colonna del contenuto.
- **Implementazione:** il fondo a tutta larghezza è ottenuto con un'ombra di 100vmax e un clip-path; è una soluzione di ripiego, vedi il commento in `picus.css`.

### Tables
- **Style:** larghezza piena, bordo inferiore di 2px oliva sotto le intestazioni, filetti orizzontali `--line` tra le righe. Intestazioni Titillium Web 600 maiuscolo in Grigio Caldo.
- **State:** la riga all'hover prende Beige Morbido. Non ci sono righe a zebra.
- **Overflow:** le tabelle larghe stanno in un contenitore `.table-scroll` o `.history` che scorre orizzontalmente, con il bordo di scorrimento.

### Inputs / Fields
- **Style:** fondo bianco, raggio 4px, bordo di 1px `#8A8270` con bordo inferiore di 2px Grigio Caldo, altezza minima 2.75rem, padding 0.5rem 0.75rem, larghezza massima 36rem (piena sotto i 768px).
- **Label:** Titillium Web 600 sopra il campo; le checkbox e i radio hanno la label in linea, a peso normale.
- **Focus:** anello di focus. **Hover:** il bordo passa a Grigio Caldo.
- **Error:** `aria-invalid="true"` cambia il bordo a Rosso Errore. Il messaggio di errore è sotto il campo.

### Messages
- **Errore:** riquadro Rosso Errore Morbido con bordo rosso, testo rosso, raggio 4px, padding 0.875rem 1.25rem. Il testo dell'elenco di errori è in `ul.error`.
- **Stato:** riquadro Verde Esito con bordo oliva, testo inchiostro.
- **Nuovo:** badge arancio a 0.8125rem, maiuscolo, testo inchiostro, per le voci nuove.

### Cards / Containers
Non esistono card. I contenitori sono filetti: `article` con bordo `--line` e padding 1.25rem 1.5rem; `fieldset` con bordo `--line` e legend oliva; `dl` su fondo Beige Morbido con due colonne (una sola sotto i 768px).

## Do's and Don'ts

### Do:
- **Do** usare l'oliva per titoli, link, bottoni pieni; il rosso solo per errori e per azioni che tolgono qualcosa.
- **Do** mettere il testo sopra la fascia arancio in inchiostro (#1F1F1F).
- **Do** usare l'Arancio Testo (#A84E00) per ogni testo o indicatore arancio su bianco.
- **Do** mettere il bottone principale come primo elemento d'azione del contenuto, in oliva pieno.
- **Do** usare il titolo h1 una sola volta per pagina, con il fondo beige a tutta larghezza.
- **Do** usare i componenti di `templates/fragments/layout.html` (`head(...)` e `header(...)`) in ogni pagina.
- **Do** mantenere ogni focus visibile con l'anello di focus a doppio colore.
- **Do** lasciare tutti i testi visibili invariati quando si cambia lo stile: i test MVC verificano le stringhe.

### Don't:
- **Don't** mettere testo bianco sopra l'arancio pieno (#F28C28): il contrasto è 2,4:1.
- **Don't** usare l'arancio pieno come colore del testo su bianco.
- **Don't** aggiungere `<style>` nei template né attributi `style="..."`: lo stile sta in `static/css/picus.css`.
- **Don't** introdurre card, cruscotti a riquadri o pagine di campagna: il sistema è un gestionale.
- **Don't** usare ombre di elevazione sulle superfici a riposo, né ombre a spostamento netto.
- **Don't** usare caratteri-icona, icone a font o loghi del riferimento Banco Alimentare.
- **Don't** usare un font di sistema come display: il titolo è sempre Poppins.
- **Don't** aggiungere un'etichetta sopra il titolo (kicker, eyebrow) né cambiare il testo visibile per ragioni di stile.
- **Don't** usare un rosso per azioni normali: il rosso è riservato a errori e rimozioni.
