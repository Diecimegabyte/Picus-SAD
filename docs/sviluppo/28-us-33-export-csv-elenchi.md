# US-33 — Export CSV degli elenchi del Banco

> **Versione 0.2 del 05/12/2026** · Stato: **implementata, elenchi da confermare con il PO** · Issue: [#195](https://github.com/SAD-2026-UNINA-Projects/picus-G04-NotSoSAD/issues/195) · Branch: `feature/us-33-export-csv-banco` · Fonti: [04-product-backlog.md](../requirements/04-product-backlog.md) (US-33), [24-us-17-export-portale.md](24-us-17-export-portale.md) (formato CSV), [27-149-nuova-interfaccia.md](27-149-nuova-interfaccia.md) e [DESIGN.md](../../DESIGN.md) (grafica), [03-module-view.md](../architecture/03-module-view.md) (regole di dipendenza).

Il Banco scarica in CSV gli elenchi che consulta, con i filtri che ha scelto nella pagina, e li apre in Excel senza ricopiarli. Il formato è quello del riepilogo per il portale (US-17).

---

## 1. Criteri di accettazione

| AC | Testo | Come è soddisfatto | Prova |
| --- | --- | --- | --- |
| 1 | Pulsante «Scarica CSV» sulle pagine elenco pratiche, offerta delle OPT e schede trimestrali, con i filtri applicati | Pulsante nella testata di quattro pagine (§2). Il link porta i parametri della pagina, il server riapplica lo stesso filtro | `BancoRequestCsvFlowTests`, `OfferedMeasureCsvFlowTests`, `OperatorSheetStatusCsvFlowTests` (test `...PageLinks...` e `...Filter...`) |
| 2 | UTF-8 con BOM, separatore `;`, come US-17 | BOM, `;`, righe `\r\n`, decimali con la virgola, date `gg/mm/aaaa hh:mm` in ora italiana; `text/csv;charset=UTF-8`, `Content-Disposition: attachment`, `X-Content-Type-Options: nosniff` | Test unitari `BancoRequestCsvTests`, `OfferedMeasureCsvTests`, `OperatorSheetStatusCsvTests` |
| 3 | Celle che iniziano con `=`, `+`, `-`, `@` neutralizzate, riusando `QuarterlySummaryCsv` | Prefisso `'` (anche per tab e a capo), poi virgolette RFC 4180. In `reporting` il CSV delle schede usa direttamente `QuarterlySummaryCsv.text`, `line` e `decimal`; negli altri moduli vedi §3 | `neutralizes...` nei tre test unitari |
| 4 | Solo dati già a schermo: niente dati dell'assistito (QS-03), niente bozze (QS-04) | Le colonne sono quelle delle tabelle. La nota della richiesta non c'è. Ore e destinatari delle schede arrivano vuoti dal servizio finché la scheda non è `Inviata` | `queueCsv...NoAssistedData`, `submittedSheetsShowTheirNumbersDraftsStayPrivate` |
| 5 | Test: l'export rispetta i filtri e una cella con `=` è neutralizzata | 22 test nuovi più 4 righe in `RoleAccessMatrixTests` (× 4 ruoli) | §5 |

## 2. Cosa esporta ogni pagina

| Pagina | URL del CSV | Filtri applicati | Colonne | Nome del file |
| --- | --- | --- | --- | --- |
| Coda richieste `/banco/requests` | `/banco/requests/export.csv` | Nessun filtro in pagina: le righe delle quattro sezioni, nello stesso ordine (Inviate per posizione, In lavorazione, ultime 50 Accettate e Rifiutate) | Numero, Misura, Destinatario, Arrivata il, Stato, Posizione in coda, Giorni di attesa | `picus-richieste.csv` |
| Tutte le accettate / rifiutate `/banco/requests/closed` | `/banco/requests/closed/export.csv?esito=` | L'esito. **Tutte le pagine**, non solo le 50 mostrate: la pagina lo dice sotto il titolo | Come la coda | `picus-richieste-accettate.csv` / `-rifiutate.csv` |
| Offerta delle OPT `/banco/offered-measures` | `/banco/offered-measures/export.csv?misura=&provincia=&comune=` | Misura, poi comune oppure provincia; senza luogo tutta la Campania | OPT, Comune, Provincia, Misura, Fasce settimanali | `picus-offerta-<luogo>.csv` |
| Schede operatori `/banco/reporting/sheets` | `/banco/reporting/sheets/export.csv?quarter=&stato=` | Trimestre e filtro «Mostra» | Operatore, Username, Tipologia, Account attivo, Stato, Oltre scadenza, Ore, Destinatari, Ultimo salvataggio, Data invio | `picus-schede-<trimestre>[-<filtro>].csv` |

Nell'offerta il CSV ha una riga per OPT e misura anche quando la pagina mostra solo i conteggi per provincia: sono gli stessi dati che il Banco vede aprendo i comuni, messi in fila.

La ricerca e l'ordinamento della barra sopra le tabelle (`elenchi.js`, #149) lavorano nel browser e **non** entrano nel CSV: il file segue i filtri del server. Chi vuole ordinare o cercare lo fa in Excel.

**Grafica.** DESIGN.md: «In testa: briciole di pane, h1, una frase che dice a cosa serve la pagina, l'azione principale a destra». Le quattro pagine usano la testata `.page-head` già usata da Comunicazioni › Inviate; il pulsante è secondario (bianco con contorno, testo oliva, `a.button.button-secondary`) con l'icona `arrowDown` a sinistra, come «Scarica il registro (CSV)» delle comunicazioni. Sul telefono `.page-head .actions` va a tutta larghezza sotto il titolo. Nessun CSS nuovo. Il link ha `download` e senza JavaScript funziona uguale.

## 3. Decisioni prese

| Tema | Decisione | Alternativa scartata |
| --- | --- | --- |
| Elenchi (da confermare) | I tre della storia, più le richieste chiuse: la coda mostra solo le ultime 50 chiuse e rimanda a quella pagina | Solo la coda: chi vuole le chiuse dovrebbe ricopiare 50 righe per pagina |
| Dove sta il CSV | Una classe per modulo in `application` (`BancoRequestCsv`, `OfferedMeasureCsv`, `OperatorSheetStatusCsv`), come `QuarterlySummaryCsv` e `ReadReceiptCsv` | Una classe comune: `requests` e `providers` non possono importare `reporting` (ordine dei moduli, `ProductionArchitectureTests`) e `shared.domain` è per regole di dominio, non per formati di file |
| Riuso di `QuarterlySummaryCsv` | In `reporting` sì: `text`, `line`, `decimal` e `BOM` passano da privati a visibili nel package | Copia anche in `reporting` |
| Copie della neutralizzazione | `requests` e `providers` ne hanno una copia di 8 righe, come `communications` (`ReadReceiptCsv`). Sono quattro copie: vedi §6 | Nuovo package `shared` per l'I/O: cambio di architettura, da decidere con il gruppo |
| Righe delle chiuse | Lette a blocchi di 500 (`RequestService.EXPORT_CHUNK`); il nome della misura si legge una volta per misura. I blocchi limitano le letture, non la memoria: le righe restano in una lista (commento `shortcut:`), va bene per i volumi della demo | Una sola query senza limite; una query del catalogo per riga; CSV in streaming (da fare se i volumi crescono) |
| Intestazioni del download | Una classe `CsvDownload` per modulo (`requests.web`, `providers.web`, `reporting.web`), usata da tutti i controller del modulo, anche dal riepilogo di US-17 | Intestazioni scritte a mano in ogni controller (revisione della PR #226) |
| Filtri dell'offerta | Spostati in `BancoOfferedMeasureController.filtri(...)`, usato da pagina e CSV | Ricopiare la logica nel nuovo metodo |
| Pulsante | Nella testata, secondario | Pulsante primario (l'azione principale della coda resta «Prendi in carico»); link testuale come in US-17 (la #149 ha tolto i link sottolineati per le azioni) |

## 4. Casi limite

| Caso | Comportamento |
| --- | --- |
| Elenco vuoto | CSV con la sola intestazione |
| Trimestre malformato o fuori range, stato sconosciuto | `400`, come la pagina |
| Misura, provincia o comune sconosciuti | Ignorati, come nella pagina |
| Utente non Banco | `403`; anonimo: redirect a `/login` |
| Bozza di una scheda | Stato e date di salvataggio sì (sono a schermo), ore e destinatari no |
| Testo con `;`, virgolette o a capo | Tra virgolette, virgolette raddoppiate |

**Privacy.** Nessun dato dell'assistito: la nota della richiesta, l'unico testo libero dell'OPT, non c'è. Delle schede non escono codice fiscale, nascita, contratto o costo: solo le colonne della tabella. Il file è generato a ogni richiesta e non è salvato (OQ-16).

## 5. Test

| Livello | Classe | Casi |
| --- | --- | --- |
| requests/application | `BancoRequestCsvTests` | intestazione e BOM, ora italiana, posizione e attesa vuote per le chiuse, `=HYPERLINK`, `+`, `-`, `@`, quotatura, elenco vuoto |
| requests/web | `BancoRequestCsvFlowTests` | stesse righe e stesso ordine della coda, niente nota né UUID; chiuse con 51 righe (oltre una pagina) e filtro per esito; link nelle pagine; 403 |
| providers/application | `OfferedMeasureCsvTests` | fasce unite, formule nei nomi, quotatura |
| providers/web | `OfferedMeasureCsvFlowTests` | tutta la regione, filtro per comune, misura, provincia e combinati; nome del file; link nella pagina; 403 |
| reporting/application | `OperatorSheetStatusCsvTests` | decimali con la virgola, bozza senza numeri, formule nei nomi |
| reporting/web | `OperatorSheetStatusCsvFlowTests` | scheda inviata con ore e destinatari, bozza senza (e senza codice fiscale); filtri `DA_SOLLECITARE` e `SUBMITTED`; `400`; link con trimestre e filtro; 403 |
| permessi | `RoleAccessMatrixTests` | le quattro rotte con i quattro ruoli |

Verifica finale: `mvn verify` completo e prova nel browser a 1440 e 390 px (vedi la PR).

## 6. Fuori ambito e residui

* Export Excel nativo, scelta delle colonne, CSV della ricerca fatta nel browser.
* Altri elenchi (storico delle proposte, operatori, comunicazioni inviate): si aggiungono con lo stesso schema se il PO li chiede.
* **Quattro copie della neutralizzazione** (`QuarterlySummaryCsv`, `ReadReceiptCsv`, `BancoRequestCsv`, `OfferedMeasureCsv`). Proposta per il gruppo: un'utilità comune senza dipendenze (per esempio `picus.shared.csv`), con una regola ArchUnit come quella di `shared.domain`. Lo stesso vale per le tre `CsvDownload`. Follow-up: [#227](https://github.com/SAD-2026-UNINA-Projects/picus-G04-NotSoSAD/issues/227). Fino a quella decisione, chi cambia la regola la cambia in tutte e quattro.
