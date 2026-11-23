# Proposte UX non ancora implementate

> **Versione 0.1 del 20/11/2026** · Stato: **proposte, da validare con il gruppo** · Fonti: [DESIGN.md](../../DESIGN.md), [ADR-006](../adr/ADR-006-notifiche-esito-in-requests.md), [guida allo sviluppo](../sviluppo/02-dove-mettere-il-codice.md), fonti in fondo.

Queste proposte nascono dalla revisione dell'interfaccia di novembre 2026: testata con il mantra «PICUS, una rete per chi ha bisogno.», menu dell'account, scrivania per ruolo, esiti e conferme. Si ispirano a come si comportano oggi gli strumenti di lavoro B2B, con dashboard più operative e meno decorative. Finora è implementata solo la prima, la mappa. Ogni voce dice il problema, la proposta, il perché, un costo stimato (basso, medio, alto) e le note su come si inserisce nell'architettura MVC a moduli di PICUS (vedi [ADR-003](../adr/ADR-003-struttura-interna-dei-moduli.md)).

Il costo è una stima di massima per un solo sviluppatore che conosce il codice, non una valutazione di sprint.

## 1. Mappa della Campania

> **Implementata il 20/11/2026** per la pagina «Offerta delle OPT» del Banco (branch `feat/mappa-offerta-opt`), con scelte diverse da quelle ipotizzate sotto: SVG generato una volta e reso dal server invece di un endpoint JSON e di uno script, comune dell'OPT come codice ISTAT, vicinanza dei candidati calcolata dai confini. I dettagli visivi sono in [DESIGN.md](../../DESIGN.md) («Mappa dei comuni»). Resta da valutare la mappa per le OPT e per gli erogatori non OPT.

**Problema.** OPT ed erogatori compaiono solo come elenchi. Per il Banco e per le OPT non è immediato capire dove sono le organizzazioni rispetto ai bisogni del territorio.

**Proposta.** Una mappa della Campania con province e comuni. Ogni comune mostra quante OPT e quanti erogatori ha, con un elenco al click. È solo lettura.

**Perché.** Il servizio è territoriale: la domanda «chi c'è vicino a questo bisogno» è quella che il Banco si pone più spesso. Una mappa la risponde in un colpo d'occhio, cosa che un elenco non fa.

**Costo stimato:** alto (geodati, rendering, test di accessibilità della mappa).

**Note su MVC e architettura.**
- I dati di base esistono già: `ProviderView` espone il campo `municipality`. Le OPT hanno il comune in `ManagedAccount` e `OrganizationView`.
- Servono i confini dei comuni della Campania in GeoJSON. La fonte naturale sono i confini ISTAT; la licenza d'uso va verificata prima di usarli.
- Il rendering avviene nel browser (SVG inline o Leaflet, da valutare in base al peso). Lo script va in `static/js/`, non in un `<script>` del template.
- I dati arrivano da un endpoint JSON in sola lettura nel layer web, che chiama i servizi `application` dei moduli `providers` e `organizations` tramite i loro package `api`. Il controller non tocca i repository, come da ADR-003.
- Una mappa con cifre per comune è un dato aggregato: va verificato che non esponga dati di singole OPT a ruoli che non le vedono (QS-01).

## 2. Palette comandi (Ctrl+K) e ricerca per numero di richiesta

**Problema.** Per arrivare a una richiesta o a una pagina bisogna passare dal menu e dalle liste. Chi lavora sulla coda con il numero della richiesta in mano non ha una scorciatoia.

**Proposta.** Una palette aperta con Ctrl+K (o `/`) che elenca le pagine dell'area e accetta il numero pubblico di una richiesta (per esempio «00042») per aprirla. Il pattern è quello di Linear e Notion: una casella, risultati da tastiera, Esc per chiudere.

**Perché.** Riduce i passi per i ruoli che lavorano molte pratiche al giorno, e rende la ricerca raggiungibile senza mouse. Il numero della richiesta è già il riferimento usato in tutta l'interfaccia.

**Costo stimato:** medio.

**Note su MVC e architettura.**
- La palette è JavaScript in `static/js/`, con un elenco di voci già nella pagina (nessun dato nel client oltre le voci dell'area).
- La ricerca per numero passa da un endpoint in `requests.web` che chiama `RequestService`. Il servizio deve applicare il filtro per ruolo e organizzazione già usato nei dettagli: una pratica non visibile non compare, e la risposta è uguale a «non trovata» (404 uniforme, come per ADR-006).
- Il riferimento della richiesta va cercato nel repository di dominio con `organizationId` obbligatorio (regola K6 di ADR-006).

## 3. Avanzamento a tappe nel dettaglio della richiesta

**Problema.** Lo stato della richiesta è un'etichetta (Inviata, In lavorazione, Accettata, Rifiutata). Non mostra la strada percorsa né quale passo manca. Dopo una proposta rifiutata, l'OPT non vede subito che la pratica è tornata in coda.

**Proposta.** Nel dettaglio, una riga di tappe: Inviata → In lavorazione → Proposta → Accettata oppure Rifiutata. La tappa corrente è evidenziata, le passate hanno il segno di completato, le future sono in grigio. Se una proposta è stata rifiutata, la tappa Proposta mostra il numero di tentativi.

**Perché.** Chi fa una richiesta vuole sapere a che punto è e cosa succede dopo. Le tappe rispondono senza leggere la storia completa. Sono anche un modo di rendere visibile l'esito che ADR-006 già registra.

**Costo stimato:** basso.

**Note su MVC e architettura.**
- `RequestStatus` ha quattro valori e non contiene «Proposta»: quella tappa deriva dallo storico delle proposte (`ProposalHistoryRow`, già usato nello storico). Il calcolo delle tappe va in `RequestService` e arriva alla vista come oggetto già pronto, così il template non contiene logica.
- Lo storico è già caricato nel dettaglio per il Banco e per l'OPT: non serve una query nuova se si usa quella esistente.
- Lo stile sta in `picus.css`; la tappa corrente usa i colori di stato già definiti (`state-*`), senza nuove tinte.

## 4. Scorciatoie da tastiera sulla coda del Banco

**Problema.** La coda del Banco si lavora presa per presa: aprire la richiesta, leggere, cliccare «Prendi in carico». Con molte richieste il mouse è un costo.

**Proposta.** Scorciatoie sulla coda: frecce per scorrere le righe, Invio per aprire la richiesta, una lettera per «Prendi in carico» sulla prima della coda. L'azione passa comunque dalla conferma già in uso (la finestra di conferma con il default su «Annulla»): la scorciatoia accelera il percorso, non toglie il passo di sicurezza.

**Perché.** Le azioni che tolgono o impegnano qualcosa restano protette. Il guadagno è nella navigazione tra le righe, che è dove il Banco spende più tempo.

**Costo stimato:** basso.

**Note su MVC e architettura.**
- È comportamento del browser in `static/js/`, senza nuove rotte. La conferma e i controlli lato server restano quelli di oggi (`BancoController`, `RequestService.takeCharge`).
- Il focus segue l'anello di focus di DESIGN.md. Le scorciatoie non devono attivarsi mentre si scrive in un campo.
- Una scorciatoia che agisce deve essere annunciata: una legenda accessibile sotto la tabella, non solo nel codice.

## 5. «Ultimo accesso» nel menu dell'account

**Problema.** L'utente non sa quando il suo account è stato usato l'ultima volta. Un account usato da altri senza che se ne accorga è un rischio che l'interfaccia non segnala.

**Proposta.** Nel pannello del menu dell'account, una riga «Ultimo accesso: data e ora». Nessuna lista di sessioni: solo il dato dell'ultimo accesso riuscito, con il fuso di Roma.

**Perché.** È un segnale di consapevolezza della sicurezza, a basso costo, che aiuta a notare un accesso che non si riconosce. Il pannello esiste già, quindi l'aggiunta è una riga.

**Costo stimato:** basso (medio se si conta anche la migrazione del dato).

**Note su MVC e architettura.**
- Oggi PICUS non registra l'ultimo accesso: il dato va aggiunto al modulo `identity`, aggiornato a ogni accesso riuscito (per esempio nel gestore già presente, `RoleHomeAuthenticationSuccessHandler`, o con un listener sull'evento di autenticazione).
- La lettura passa da `identity.api` (`IdentityQueryService`) e la testata riceve il dato tramite `ShellModelAdvice`, come oggi per il nome. Nessun modulo legge le tabelle di `identity`.
- Con la baseline H2 in memoria il dato si perde al riavvio; prima di un database persistente serve la migrazione (ADR-004).

## 6. Contatori con query dedicate

**Problema.** Il menu d'area mostra i contatori del lavoro in attesa (`ShellModelAdvice`, tramite `PendingWorkQueryServiceImpl`). Oggi per contare le richieste in coda il servizio legge tutta la coda, e lo fa a ogni pagina. Con l'aumentare delle richieste la pagina rallenta anche se non mostra la coda.

**Proposta.** Query di conteggio dedicate (`count` con filtro per stato e organizzazione), chiamate solo per i ruoli che mostrano il contatore.

**Perché.** Il conteggio è letto su ogni pagina; leggere tutta la coda per contare è lavoro sprecato. Le query dedicate costano lo stesso a ogni pagina, indipendentemente dalla dimensione della coda.

**Costo stimato:** medio.

**Note su MVC e architettura.**
- `RequestService` ha già due commenti `shortcut:` che indicano il problema: la coda letta a ogni dettaglio e a ogni elenco (riga 150) e lo storico letto per intero (riga 223). Il caso dei contatori è lo stesso problema visto dal menu. `ShellModelAdvice` e `PendingWorkQueryServiceImpl` non hanno commenti propri.
- La query va aggiunta al repository di dominio (`ServiceRequestRepository`) con l'adattatore JPA, esposta da `RequestService` come metodo di conteggio, e usata da `PendingWorkQueryServiceImpl`. Il web non tocca il repository.
- Il conteggio resta nel modulo `requests`: `ShellModelAdvice` continua a leggere solo `PendingWorkQueryService` dal package `api`, come impone ArchUnit.
- Una cache dei contatori non serve finché le query sono leggere: aggiungerla prima di misurare il costo è prematuro.
- Lo `shortcut:` va chiuso quando la query è pronta, togliendo il commento alla riga 150 solo se il problema della coda non resta altrove.

## Fonti

Fonti di tendenza e di pattern consultate per queste proposte. Descrivono pratiche di mercato: non sono prove che l'interfaccia di PICUS funzioni meglio, e vanno lette con questo limite.

- [The shift to custom UI dashboards in B2B SaaS](https://dev.to/fan-song/the-shift-to-custom-ui-dashboards-in-b2b-saas-market-trends-whats-winning-2026-4dja)
- [7 SaaS UI design trends for 2026](https://saasui.design/blog/7-saas-ui-design-trends-2026)
- [SaaS dashboard design examples](https://www.saasframe.io/blog/saas-dashboard-design-examples)
- [Guidewire Jutro: global header](https://docs.guidewire.com/jutro/documentation/10.13/global-header)
- [SAP Fiori: user menu, usage](https://www.sap.com/design-system/fiori-design-web/v1-139/ui-elements/user-menu/usage)
- [Baymard: ambiguous paths in the account menu](https://baymard.com/guidelines/2973-ambiguous-paths-in-the-account-menu)
- [Designing profile, account and settings pages for better UX](https://bootcamp.uxdesign.cc/designing-profile-account-and-setting-pages-for-better-ux-345ef4ca1490)
