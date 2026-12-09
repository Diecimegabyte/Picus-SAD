# #149 — Nuova interfaccia: dal mockup al sito

Guida al passaggio dalla grafica della prima versione a quella dei mockup ([`mockups/`](../../mockups/README.md)). Le regole grafiche sono in [DESIGN.md](../../DESIGN.md); la revisione di fattibilità con i quality scenarios è in [`mockups/revisione.html`](../../mockups/revisione.html).

## 1. Cosa cambia per chi usa PICUS

| Area | Prima | Ora |
| --- | --- | --- |
| Guscio | Testata a tre fasce, menu in riga che usciva dallo schermo | Testata oliva, menu laterale per sezioni, barra in basso sul telefono, percorso a briciole, menu account con Cambia password ed Esci |
| Elenchi | Ricerca e filtri solo in alcune pagine | Su ogni tabella di dati: ricerca, ordinamento con freccia, conteggio, «Azzera filtri»; sul telefono le righe diventano schede |
| Richieste | Dettaglio solo come pagina a parte | Dalla coda del Banco e dalle richieste dell'OPT il dettaglio si apre in un pannello laterale, con le stesse azioni |
| Comunicazioni del Banco | Form e storico nella stessa pagina, gruppi in un'altra voce di menu | Tre schede: Scrivi (destinatari prima del testo), Inviate, Liste di destinatari; testo formattato con l'editor (ADR-012) |
| Nomi | «Sezione 1», «Gruppi destinatari», «Richieste ricevute» | «Dati quantitativi» (nome di #202) (con «Sezione 1 del portale ministeriale» come sottotitolo), «Liste di destinatari», «Coda richieste» |
| Prima dell'accesso | Solo la pagina di login | Pagina di benvenuto pubblica per le OPT, sobria e senza dati |
| Piccole funzioni | — | Badge delle schede da sollecitare, voci «da fare» nelle scrivanie, «Segna tutte come viste», registro di lettura in CSV, stampa senza guscio |
| Errori | Pagina bianca di Spring Boot («Whitelabel»); a volte dopo il login si finiva su un 404 | Pagina di errore di PICUS (404, 403, altri errori) con «Vai alla pagina iniziale»; dopo il login si torna solo a pagine delle aree (vedi §6) |

## 2. Dove sta nel codice

| Parte | File |
| --- | --- |
| Guscio | `templates/fragments/layout.html`, `shell.web.ShellModelAdvice` (voci con icona, sezione, nome breve, alias come `/banco/recipient-groups` dentro Comunicazioni) |
| Stile | `static/css/picus.css` riscritto sui token di DESIGN.md; `static/css/benvenuto.css` per la pagina pubblica |
| Icone | `templates/fragments/icone.html`, simboli SVG generati dalle icone dei mockup |
| Script (tutti miglioramenti progressivi) | `guscio.js` (menu account, avviso modifiche non salvate, tasto «/»), `elenchi.js` (componente elenco), `pannello.js` (pannello di dettaglio), `editor.js` (testo formattato) |
| Pagina di benvenuto | `shell.web.HomeController` (`GET /` per chi non ha fatto l'accesso, `GET /benvenuto`), `shell.web.MappaBenvenuto` (mappa decorativa senza dati), `templates/shell/benvenuto.html` |
| Comunicazioni | `templates/communications/schede.html` (le tre schede), `banco-list.html` (Scrivi), `banco-sent.html` (Inviate, `GET /banco/communications/sent`) |
| Testo formattato | [ADR-012](../adr/ADR-012-testo-formattato-nelle-comunicazioni.md): `RichTextPolicy`, `ContentFormat`, `Communication.plainTextOf`, controllo del codice fiscale in `CommunicationService.checkedContent` |
| Badge schede da sollecitare | `reporting.web.SheetReminderMenuAdvice` mette il numero nella pagina (`menuBadges`); `ShellModelAdvice.Area.badges` lo unisce agli altri contatori. Fino a [#211](https://github.com/SAD-2026-UNINA-Projects/picus-G04-NotSoSAD/issues/211) lo leggeva lo shell da `reporting.api` |
| Notifiche | `POST /opt/notifications/seen` (`OutcomeNotificationService.markAllSeen`) |
| Registro di lettura in CSV | `GET /banco/communications/{id}/receipts.csv` (`ReadReceiptCsv`) |

## 3. Regole rispettate

- **Niente `style` né `script` nei template** (DESIGN.md): stile in `picus.css` e `benvenuto.css`, comportamento in `static/js`. Gli unici `style` sono quelli che `editor.js` scrive sui pulsanti dei colori.
- **Miglioramento progressivo**: senza JavaScript il menu account è un `details` nativo, le tabelle restano nell'ordine del server, i link di dettaglio aprono la pagina, il testo delle comunicazioni è semplice.
- **Moduli (ADR-001, ADR-010, ADR-011)**: nessun contratto nuovo e nessun nuovo arco tra moduli. Il contatore delle schede arriva da `reporting` attraverso la pagina ([#211](https://github.com/SAD-2026-UNINA-Projects/picus-G04-NotSoSAD/issues/211)); gli altri contatori delle scrivanie sono quelli del guscio. La regola ArchUnit di `communications` si allarga a `shared.domain` e `org.owasp.html` (ADR-010, aggiornamento del 01/12).
- **QS-03**: nessun dato degli assistiti a schermo, nei CSV o nella pagina pubblica; il codice fiscale ora è bloccato dal server anche nelle comunicazioni.
- **QS-05 e WCAG 2.1 AA**: verificato da 320 a 1920 px senza scorrimento orizzontale; stato mai solo a colori; focus arancio; animazioni spente con «riduci movimento»; nessuna voce di menu fuori schermo.

## 4. Cose rimaste fuori, e perché

| Elemento del mockup | Motivo |
| --- | --- |
| Funzioni di US-29…US-35 (#191–#197) | Verificato il 01/12/2026: issue aperte, nessuna PR né codice su main. Non vanno nella grafica finché non sono sviluppate. US-29 è stata poi sviluppata con i componenti esistenti (badge di stato, voce «Da fare» della Scrivania): vedi [32-us-29-promemoria-proposte.md](32-us-29-promemoria-proposte.md) |
| Registro delle modifiche agli account | È la US-35 (#197), non ancora sviluppata |
| Export CSV degli elenchi del Banco | È la US-33 (#195), non ancora sviluppata |
| Ricerca globale nella testata | Farebbe dipendere lo shell da tutti i moduli (revisione, rosso) |
| Allineamento del testo nell'editor | Richiederebbe attributi `style` o `align`, esclusi da ADR-012 |
| Salvataggio automatico delle bozze | Peso sul picco di fine trimestre (QS-06): al suo posto l'avviso «modifiche non salvate» all'uscita |
| Storico unico dell'operatore (proposte e schede) | Dati di due moduli: lo storico rimanda alla Scheda trimestrale |
| Dati dinamici nella pagina di benvenuto e animazioni oltre l'apertura | Tolti su richiesta del capogruppo (01/12/2026); le animazioni dell'apertura sono tornate su richiesta del 01/12/2026 |

## 5. Prova manuale

1. Apri `http://localhost:8081/` senza accesso: vedi la pagina di benvenuto; «Accedi» porta al login.
2. Entra come `operatore-banco` (`picus-demo`): menu laterale con le sezioni, badge sulla coda e sulle schede da sollecitare. Restringi la finestra sotto 960 px: compare la barra in basso.
3. Coda richieste: cerca, ordina una colonna, clicca il numero di una richiesta: si apre il pannello con le azioni.
4. Comunicazioni › Scrivi: scegli i destinatari, scrivi un testo con titolo, grassetto e un colore, invia. In Inviate apri la comunicazione e scarica il registro in CSV.
5. Entra come `operatore-opt`: apri la comunicazione e verifica il testo formattato; nelle notifiche usa «Visualizza la richiesta» e «Segna tutte come viste».
6. In Comunicazioni › Scrivi scegli «Tutte le OPT» e cerca un comune nell'elenco delle esclusioni.

Dati demo: con `picus.demo.many-requests` e `picus.demo.many-communications` (attivi in `application.yml`, spenti nei test) l'avvio crea decine di richieste in tutti gli stati, tra OPT Alpha e Beta, e nove comunicazioni con aperture e conferme di lettura. Passano dai casi d'uso veri; le letture delle OPT demo senza utente sono registrate senza account.

## 6. Pagina 404 dopo il login (correzione)

**Sintomo.** Ogni tanto, subito dopo l'accesso, compariva la pagina bianca «Whitelabel Error Page» con 404 (o 500).

**Causa.** Il login usa `SavedRequestAwareAuthenticationSuccessHandler`: dopo l'accesso riporta all'ultimo indirizzo chiesto senza essere autenticati. Se quell'indirizzo era una richiesta automatica del browser e non una pagina, si finiva lì:
- Chrome, con gli strumenti per sviluppatori aperti, chiede `/.well-known/appspecific/com.chrome.devtools.json`: dopo il login, 404;
- un file statico inesistente (per esempio una mappa `.js.map`) passa da `/error`, che era protetta: veniva salvata `/error` e dopo il login si vedeva l'errore.

**Correzione** (`SecurityConfiguration`):
- la destinazione dopo il login si salva solo per le pagine `GET` delle aree (`/banco/**`, `/opt/**`, `/operatore/**`, `/admin/**`, `/communications/**`); per tutto il resto si va alla propria area;
- `/error` è pubblica;
- `templates/error.html` sostituisce la pagina bianca, senza dettagli tecnici;
- l'icona del sito (`img/favicon.svg`) evita la richiesta di un file mancante a ogni pagina.

Test: `LoginRedirectAndErrorPageTests`.

## 7. Correzioni dalla revisione della PR #207

| Problema segnalato | Correzione | Test |
| --- | --- | --- |
| Da telefono alcune voci non si raggiungevano: il menu laterale è nascosto e la barra in basso ha solo le voci principali | Voce «Altro» nella barra: apre dal basso il menu completo dell'area, con sezioni e contatori; si evidenzia quando la pagina aperta è una delle voci fuori dalla barra; Esc e clic fuori la chiudono | `MobileMenuTests` |
| «Prepara il sollecito» contava le schede del trimestre chiuso ma apriva quello corrente, senza sollecito | La Scrivania punta a `/banco/reporting/sheets/da-sollecitare`, che rimanda al trimestre precedente con il filtro «Da sollecitare»: la regola del trimestre resta dentro `reporting` | `BancoSheetsReminderFlowTests` |
| Il pannello di dettaglio si dichiarava modale ma il Tab usciva | Sfondo inerte mentre il pannello è aperto (restano attivi i dialog di conferma), Tab e Maiusc+Tab girano nel pannello, alla chiusura il focus torna al link | verificato nel browser: 50 tasti Tab senza uscire dal pannello |
