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
  mantra:
    backgroundColor: "{colors.olive-deep}"
    textColor: "{colors.surface}"
  account-menu:
    backgroundColor: "{colors.olive-deep}"
    textColor: "{colors.surface}"
  account-avatar:
    backgroundColor: "{colors.orange}"
    textColor: "{colors.ink}"
    rounded: "50%"
  menu-badge:
    backgroundColor: "{colors.orange}"
    textColor: "{colors.ink}"
    rounded: "999px"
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
  desk-todo:
    backgroundColor: "{colors.surface}"
    textColor: "{colors.ink}"
  tally:
    textColor: "{colors.olive}"
  flash-ok:
    backgroundColor: "{colors.ok-soft}"
    textColor: "{colors.ink}"
    rounded: "{rounded.radius}"
    padding: "0.875rem 1.125rem"
  flash-error:
    backgroundColor: "{colors.danger-soft}"
    textColor: "{colors.danger}"
    rounded: "{rounded.radius}"
    padding: "0.875rem 1.125rem"
  confirm-dialog:
    backgroundColor: "{colors.surface}"
    textColor: "{colors.ink}"
    rounded: "{rounded.radius}"
    padding: "1.5rem"
  login-art:
    backgroundColor: "{colors.surface}"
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
- **Arancio Campitura** (#F28C28): fascia del percorso a tutta larghezza, evidenziazione dei badge «nuovo», selezione del testo, anello esterno del focus, avatar dell'account, badge dei contatori nel menu d'area. È una campitura: mai testo bianco sopra, mai testo su bianco.
- **Arancio Testo** (#A84E00): indicatore della voce di menu corrente e ogni testo o indicatore arancio su fondo bianco. Sul bianco dà 5,6:1.

### Neutral
- **Inchiostro** (#1F1F1F): testo del corpo, testo sulla fascia arancio, bordo dell'anello di focus.
- **Grigio Caldo** (#57534A): testo secondario, intestazioni di tabella, bordo inferiore dei campi. Sul bianco dà 7,4:1, sul beige 5,6:1.
- **Beige Titolo** (#E6E1D6): fondo a tutta larghezza del titolo di pagina.
- **Beige Morbido** (#F5F2EC): righe evidenziate delle tabelle, pannelli dei riepiloghi (`dl`), fondo della fascia del piè di pagina.
- **Filetto** (#D6CFBF) e **Filetto Forte** (#B9B09C): separatori, bordi di articoli e fieldset, bordo dei menu di scorrimento, righe della scrivania.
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
- **Display** (800, da 2rem a 3.25rem con clamp, interlinea 1.1, tracking -0.025em): solo il titolo h1 di pagina, su fondo beige a tutta larghezza. Fa eccezione il titolo della pagina di accesso, che è il mantra (vedi Pagina di accesso).
- **Headline** (700, 1.5rem, interlinea 1.25, tracking -0.01em): titoli di sezione h2, sempre oliva.
- **Title** (700, 1.125rem, interlinea 1.3): titoli h3 e legend dei fieldset (legend a 1rem).
- **Body** (400, 1.0625rem, interlinea 1.6; 1rem sotto i 768px): testo corrente. Paragrafi limitati a 70ch.
- **Label** (700, 0.8125rem, tracking 0.06em, maiuscolo): fascia del percorso, badge, intestazioni di tabella (Titillium Web 600). Il grassetto del testo corrente è 600.
- **Navigazione d'area** (700, 0.9375rem, tracking 0.02em, maiuscolo, Poppins): solo nel menu dell'area.
- **Mantra** (700, 0.9375rem, Poppins): nella fascia dell'ente, bianco.
- **Saluto della scrivania** (700, 1.375rem, Poppins, inchiostro) e **numeri dei conteggi** (800, 1.5rem e 2rem, Poppins, oliva): solo nell'area personale.

### Named Rules
**The One Display Rule.** Il titolo grande a tutta larghezza compare una volta per pagina, come h1. Titoli di sezione e di tabella restano nella scala più piccola.

## Layout

Colonna fissa: il contenuto è centrato con larghezza massima di 72rem (`--wrap`) e margine laterale fluido tra 1rem e 2.5rem (clamp su 4vw). La testata è a larghezza piena, il suo contenuto segue la stessa colonna. Il corpo principale ha 4rem di spazio sotto.

Ritmo verticale: i blocchi (paragrafi, liste, tabelle, form, sezioni) hanno 1.25rem sotto; i titoli h2 hanno 2.5rem sopra e 0.75rem sotto, h3 2rem sopra e 0.5rem sotto. I valori osservati seguono una scala di passi da 0.125rem (0.25, 0.5, 0.75, 1, 1.25, 1.5, 1.75, 2, 2.5rem) e non sono token nominati.

Testata: fascia dell'ente alta 2.75rem, area del prodotto con wordmark a 2.25rem, menu d'area alto 3rem con voci in riga che scorrono in orizzontale se non entrano. Fascia del percorso alta 2.75rem.

Responsive: sotto i 768px (47.99rem) il sottotitolo del prodotto è nascosto, il wordmark scende a 1.875rem, il link dell'area nella fascia dell'ente è nascosto (l'area resta nella fascia del percorso), il menu d'area va a capo invece di scorrere, i riepiloghi `dl` diventano una colonna sola, i campi di input perdono il limite di larghezza. Il layout deve funzionare da 375px. Sotto i 40rem (640px) la testata nasconde il mantra e il nome e il ruolo dell'account, che restano letti dagli screen reader. Sotto i 56rem la pagina di accesso va su una colonna sola.

## Elevation & Depth

Il sistema è piatto. Non usa ombre di elevazione: la profondità si esprime con i filetti (`--line`, `--line-strong`), con i fondi tonali (beige, beige morbido, rosso morbido, verde esito) e con la campitura della fascia arancio. L'unico uso di ombra è il focus.

### Shadow Vocabulary
- **Anello di focus** (`box-shadow: 0 0 0 6px #F28C28`, con `outline: 3px solid #1F1F1F; outline-offset: 2px`): su ogni elemento interattivo in focus da tastiera. Non cambia con lo stato di hover.
- **Bordo di scorrimento** (gradiente radiale inchiostro al 22%, 0.875rem di larghezza): sul lato di una tabella o di un riquadro scorrevole dove c'è altro contenuto. Indica lo scorrimento, non è elevazione.
- **Pannello dell'account aperto** (`box-shadow: 0 8px 24px` a inchiostro al 18%): l'unica ombra di contenuto, e compare solo mentre il menu è aperto. A riposo il menu non ha ombra.

### Named Rules
**The Flat Surface Rule.** Nessuna superficie ha ombra a riposo. Le superfici si distinguono per fondo e filetto. L'ombra del pannello aperto dell'account è l'unica eccezione, e vale solo finché il pannello è aperto.

## Shapes

Angoli quasi squadrati: il raggio è unico, 4px (`--radius`), su bottoni, campi, articoli, fieldset, riquadri di messaggio, pannelli e riquadro di conferma. La fascia arancio, la fascia dell'ente e il titolo beige sono rettangoli a tutta larghezza senza angoli arrotondati. Le tabelle sono a filetti orizzontali, senza bordi verticali né angoli. Le campiture e i filetti sono il linguaggio di forma.

Eccezioni già in codice, da non estendere: il badge dei contatori nel menu d'area ha raggio 999px (pillola) e l'avatar dell'account è tondo (50%). Sono le uniche forme tonde del sistema; nei componenti nuovi non si usano.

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
- **Ente:** fascia Oliva Profondo, testo bianco, 0.9375rem, alta almeno 2.75rem. Sulle pagine senza accesso la fascia resta vuota.
- **Mantra:** per un utente autenticato, a sinistra della fascia dell'ente, la frase «PICUS, una rete per chi ha bisogno.» in Poppins 700, bianco. Compare solo qui e nella pagina di accesso: nel piè di pagina non c'è.
- **Menu dell'account:** a destra della fascia dell'ente, sempre per un utente autenticato. È un `details`/`summary` nativo: funziona senza JavaScript, si apre e si chiude con il mouse e con la tastiera. Il riquadro (`summary`) mostra l'avatar, il nome e il ruolo.
  - **Avatar:** cerchio di 2rem con fondo Arancio Campitura, testo inchiostro in Poppins 700 a 0.8125rem, con le iniziali dell'utente. È decorativo (`aria-hidden`).
  - **Pannello:** aperto, un riquadro bianco con filetto `--line`, raggio 4px, larghezza minima 16rem, allineato a destra sotto il riquadro. Contiene «Accesso effettuato come» con il nome, il ruolo, il link «Cambia password» e il pulsante «Esci» in oliva pieno.
  - **Stato:** l'indicatore di apertura è un triangolo «▾» che resta sempre visibile. L'anello di focus del `summary` è bianco.
- **Contatori nel menu:** nel menu d'area, accanto alla voce, un badge arancio con il numero da gestire. Il badge è decorativo; il testo nascosto «N da gestire» lo rende leggibile agli screen reader. I conteggi per ruolo sono nella sezione Area personale.
- **Prodotto:** fondo bianco. Il wordmark «PIC» in oliva e «US» in arancio, Poppins 800 a 2.25rem. Il colore arancio di «US» è un'eccezione d'identità della wordmark, non un colore di testo: il testo su bianco resta oliva o inchiostro.
- **Area menu:** fondo bianco con filetto superiore. Voci in Poppins 700 maiuscolo, oliva, con filetto inferiore di 4px trasparente, che diventa Filetto Forte all'hover. La voce corrente è inchiostro con filetto Arancio Testo.

### Page title (titolo di pagina)
- **Style:** h1 in Poppins 800, oliva, su fondo Beige Titolo che occupa tutta la larghezza della finestra, anche fuori dalla colonna del contenuto.
- **Implementazione:** il fondo a tutta larghezza è ottenuto con un'ombra di 100vmax e un clip-path; è una soluzione di ripiego, vedi il commento in `picus.css`.

### Tables
- **Style:** larghezza piena, bordo inferiore di 2px oliva sotto le intestazioni, filetti orizzontali `--line` tra le righe. Intestazioni Titillium Web 600 maiuscolo in Grigio Caldo.
- **State:** la riga all'hover prende Beige Morbido. Non ci sono righe a zebra. La riga di intestazione di una coda (`tr.queue-head`) ha fondo Beige Morbido e testo 600.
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
- **Esito di pagina:** il banner dopo il titolo, con icona. Vedi Esiti e conferme.

### Area personale (scrivania)
Ogni ruolo atterra sulla propria scrivania dopo l'accesso, nella stessa struttura: OPT su `/opt`, Banco su `/banco`, Operatore pagato dal Banco su `/operatore`. Il titolo è «La mia area». L'amministratore dell'account atterra invece su `/admin`, che è una pagina di gestione e non una scrivania.

Struttura, dall'alto:
1. **Saluto** (`.desk-greeting`): «Buongiorno», «Buon pomeriggio» o «Buonasera», seguito dal nome. Il saluto dipende dall'ora di Roma: dalle 5 alle 13:59 il mattino, dalle 14 alle 17:59 il pomeriggio, il resto la sera. Sta subito sotto il titolo.
2. **Da fare** (`section.desk-todo`): un elenco di righe a filetto (`ul.todo`). Ogni riga dice quanto attende, con un numero in oliva grande e una frase, e ha una sola azione a destra. Le azioni che cambiano lo stato passano dalla conferma (vedi Esiti e conferme).
   - Banco: la prima richiesta in coda («… è la prima in coda») con «Prendi in carico», poi le richieste in lavorazione con «Apri».
   - OPT: le proposte da valutare con «Valuta», gli esiti non letti con «Notifiche degli esiti».
   - Operatore: fino a tre proposte in attesa con «Rispondi», poi «e altre N» se sono di più. Sotto, le richieste assegnate in un elenco a parte.
3. **Conteggi** (`ul.tally`): numeri grandi in oliva con l'etichetta in Grigio Caldo sotto, ciascuno un link alla sezione corrispondente della lista. Banco: In coda, In lavorazione, Accettate, Rifiutate. OPT: uno per stato, con link alle sezioni di «Le tue richieste».
4. **Scorciatoie** (`nav` con `p`): i link alle altre pagine dell'area, distanziati in riga e che vanno a capo su schermi stretti.

Stati vuoti: quando non c'è nulla, il testo dice che cosa succede e dove comparirà il lavoro, senza un messaggio secco. Esempi: «Nessuna richiesta in coda. Le nuove richieste delle OPT compaiono qui appena arrivano.»; «Niente in sospeso. Quando il Banco ti propone una richiesta o risponde alle tue, lo trovi qui.»; «Nessuna proposta in attesa. Quando il Banco ti indirizza una richiesta, la trovi qui.» Lo stato vuoto non usa icone né colori di allarme.

### Esiti e conferme
Un esito (un'azione andata a buon fine, o un errore) si comunica in due modi: un banner di pagina e, prima di un'azione che non si annulla, una finestra di conferma.

- **Banner di pagina** (`fragments/layout :: flash`): va subito dopo il titolo, larghezza massima 70ch, con icona e testo. Il successo è `role="status"`: fondo Verde Esito, bordo oliva, icona di spunta oliva. L'errore è `role="alert"`: fondo Rosso Errore Morbido, bordo e testo rosso, icona con punto esclamativo. Il colore non è l'unico segnale: contano l'icona e il testo.
- **Conferma** (`data-confirm` sul form, `static/js/confirm.js`): è un miglioramento progressivo. Con `<dialog>` il form non parte subito: si apre una finestra modale con il testo di `data-confirm`, che dice la conseguenza, e un pulsante «Annulla» e un pulsante con il verbo (`data-confirm-ok`, di default «Conferma»).
  - Il focus iniziale è su «Annulla»: il default sicuro è non fare nulla.
  - «Annulla» ed Esc chiudono la finestra e riportano il focus al pulsante che aveva inviato il form.
  - Senza `<dialog>` si usa `window.confirm` con lo stesso testo. Senza JavaScript il form si invia come prima: i controlli lato server restano quelli di sempre.
- **Testi:** il testo della conferma dice che cosa succede («Prendi in carico la richiesta: da ora la gestisci tu.») e il pulsante ripete il verbo («Prendi in carico»). Non si usano «Sì», «OK» o «Procedi».
- **Riquadro della conferma** (`.confirm-dialog`): bianco, bordo `--line`, raggio 4px, padding 1.5rem, sfondo oscurato a inchiostro al 45%. Il titolo è h2 senza margine superiore.

### Pagina di accesso
- **Schermo pieno, centrato:** il login usa una colonna da 96rem invece di 72rem (`body:has(main.login)` ridefinisce `--wrap`, così testata e piè di pagina restano allineati). Il contenuto è centrato in verticale nell'altezza libera tra testata e piè di pagina. Da 56rem in su ci sono due colonne: a sinistra la presentazione, che si allarga con lo schermo, e a destra il modulo, largo tra 24 e 30rem, in un riquadro bianco con bordo `--line`. Sotto 56rem c'è una colonna sola con il modulo in cima (`order: -1`), così da telefono i campi si vedono senza scorrere; presentazione e illustrazione seguono. Sul login il piè di pagina è nascosto, perché il suo testo di assistenza sta già nel modulo.
- **Modulo:** titolo h2 a 1.75rem, campi a tutta larghezza del riquadro, bottone «Accedi» a tutta larghezza e alto 3rem. Sotto il link «Password dimenticata?», separato da un filetto, c'è l'aiuto «Non riesci ad accedere? Rivolgiti all'amministrazione account del Banco.», visibile senza scorrere anche a 1366×768.
- **Mostra password:** `static/js/mostra-password.js` aggiunge un bottone testuale «Mostra»/«Nascondi» (oliva, alto 2.75rem, nome accessibile «Mostra password»/«Nascondi password») dentro i campi con `data-mostra`. Il bottone nasce dal JavaScript, quindi senza script non compare. Prima dell'invio il campo torna nascosto.
- **Mantra come h1:** «PICUS, una rete per chi ha bisogno.» è l'unico h1 della pagina, in Poppins 800 oliva, da 2.25rem a 4.5rem con clamp, con il fondo beige annullato: la regola generale del titolo a tutta larghezza non vale qui. Sotto il mantra, un paragrafo in Grigio Caldo a 1.125rem presenta il servizio.
- **Campania solidale:** `static/img/campania-solidale.webp`, 1200×496, a larghezza piena sotto la presentazione. È un'illustrazione nei colori del brand (oliva e arancio) scelta da Matteo il 23/11/2026, generata con Gemini e ritagliata senza il logo: le opere delle cinque province (Paestum, Maschio Angioino, Arco di Traiano, Reggia di Caserta, un borgo irpino), la rete che le collega e le persone che si aiutano. È decorativa: `alt=""`, con dimensioni dichiarate per evitare salti di layout. Ha già il fondo bianco; solo il lato destro, tagliato nel disegno, sfuma nel bianco con `mask-image` (pieno fino al 90%).
- **Messaggi:** l'errore di accesso, l'uscita, la password cambiata o reimpostata e l'account disattivato usano `role="alert"` o `role="status"`, come i messaggi di pagina.
- **Errore di accesso:** il testo dice cosa fare («Controlla maiuscole e spazi, oppure usa «Password dimenticata?» qui sotto.»). Il messaggio prende il focus all'apertura (`tabindex="-1" autofocus`), e i due campi hanno `aria-invalid` e `aria-describedby` verso il messaggio. Il campo utente ha `autocapitalize="none"`, `autocorrect="off"` e `spellcheck="false"`, così il telefono non cambia il nome utente.

### Mappa dei comuni (Offerta delle OPT)
- **SVG generato, reso dal server:** `fragments/mappa-campania.html` è scritto da `tools/mappa/genera-mappa.mjs` dai confini ISTAT (CC-BY 4.0, crediti sotto la legenda) e non si modifica a mano. Ogni comune è un `<a>` con `<title>`: si clicca, si raggiunge col Tab e ha il nome come tooltip, senza JavaScript.
- **Scala sequenziale oliva a 5 classi** (`--map-l0`…`--map-l4`: nessuna, 1, 2–4, 5–9, 10 o più OPT), validata con lo strumento dataviz: classi adiacenti distinte anche per i daltonismi. Il contrasto basso delle classi chiare è compensato dal bordo bianco tra i comuni e dall'elenco testuale nel pannello, che è la vista alternativa alla mappa.
- **Stati:** hover e focus scuriscono il bordo del comune (3px in focus); il comune scelto ha bordo Arancio e `aria-current`. I bordi non crescono con lo zoom (`vector-effect: non-scaling-stroke`).
- **Zoom per provincia:** il server cambia il `viewBox`; le altre province restano visibili ma attenuate. Da 60rem in su mappa e pannello stanno su due colonne e la mappa resta ferma mentre si scorre l'elenco.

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
- **Do** scrivere lo stato vuoto come istruzione: che cosa succede e dove comparirà il lavoro.

### Don't:
- **Don't** mettere testo bianco sopra l'arancio pieno (#F28C28): il contrasto è 2,4:1.
- **Don't** usare l'arancio pieno come colore del testo su bianco.
- **Don't** aggiungere `<style>` o `<script>` nei template né attributi `style="..."`: lo stile sta in `static/css/picus.css`, il JavaScript in `static/js/`.
- **Don't** introdurre card, cruscotti a riquadri o pagine di campagna: il sistema è un gestionale.
- **Don't** usare ombre di elevazione sulle superfici a riposo, né ombre a spostamento netto.
- **Don't** usare caratteri-icona, icone a font o loghi del riferimento Banco Alimentare.
- **Don't** usare un font di sistema come display: il titolo è sempre Poppins.
- **Don't** aggiungere un'etichetta sopra il titolo (kicker, eyebrow) né cambiare il testo visibile per ragioni di stile.
- **Don't** usare un rosso per azioni normali: il rosso è riservato a errori e rimozioni.
- **Don't** usare la forma a pillola (raggio 999px) per i componenti nuovi: il badge dei contatori è l'unica eccezione in codice.
- **Don't** usare bordi laterali spessi come segnale di stato: gli esiti usano un bordo sottile su tutti i lati.
- **Don't** usare il maiuscolo per nuove etichette: restano solo la navigazione d'area, la fascia del percorso, le intestazioni di tabella e il badge «Nuovo».

### Note
- Il controllo del design sui template segnala la regola `flat-type-hierarchy` come falso positivo. Il rilevatore non carica `picus.css` attraverso `th:href`, quindi legge h1, h2 e corpo alla stessa dimensione. Con il CSS reale la gerarchia rispetta la sezione Typography. Le eccezioni sono registrate in `.impeccable/config.json` con la motivazione.
