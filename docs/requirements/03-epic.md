# ATTIVITÀ 4: Individuazione delle Funzionalità Principali (Epic)

> **Versione 0.3 dell'11/11/2026** · Stato: **esiti del Refinement del 4/11 e richieste informali (PDF 01) recepiti**, decisioni del team e del PO da validare con il committente · Fonti: appunti della lezione, risposte del committente (seconda tornata), PDF 01 delle richieste informali del committente.

> **Revisione dell'11 novembre 2026 (v0.3):** EPIC-04 con i quattro stati della richiesta (decisione del PO); nota su C2 spiegata dal PDF 01; chiariti i due passaggi della richiesta (l'OPT richiedente la invia al Banco, il Banco la inoltra a un erogatore) e i due ruoli OPT richiedente e OPT erogatrice, senza cambi di perimetro.

Le funzionalità del sistema **PICUS** sono state raggruppate in **6 Epic principali** che riflettono i domini applicativi chiave del sistema, garantendo modularità, tracciabilità dei requisiti e una chiara separazione delle responsabilità tra gli attori coinvolti.

---

> **Avvertenza metodologica (Flessibilità del Backlog):** In conformità con i principi Agile e con le linee guida di progetto, **l'organizzazione iniziale in Epic non è considerata definitiva**. Rappresenta una prima suddivisione di alto livello destinata a evolvere, integrarsi, scindersi o riorganizzarsi nelle successive iterazioni di progettazione e sviluppo in base ai chiarimenti con il committente, al feedback del Product Owner e alle scelte architetturali.

> **Revisione del 4 novembre 2026:** l'Epic *Catalogo delle Misure* (una sola storia, US-04) è stata accorpata in EPIC-01 e le Epic sono state rinumerate (da 7 a 6). Decisione del team, da validare nel Refinement.

> **Revisione del 3 novembre 2026:** le Epic sono state riallineate agli appunti della lezione e alle risposte del committente (seconda tornata). I riferimenti `OQ-xx` rimandano all'Open Questions Log aggiornato (`open-questions-log.md`), che sostituisce la sezione 8.2.

---

## 4.1 Panoramica delle Epic

```text
+-----------------------------------------------------------------------------------------+
|                                    SISTEMA PICUS                                        |
+-----------------------------------------------------------------------------------------+
|  [EPIC-01] Account, Ruoli e Catalogo delle Misure                                       |
|  [EPIC-02] Disponibilità degli Erogatori e Mappatura Territoriale                       |
|  [EPIC-03] Inoltro e Coordinamento delle Richieste di Servizio                          |
|  [EPIC-04] Stato ed Esito delle Richieste                                                |
|  [EPIC-05] Modulo Comunicazioni e Notifiche Centralizzate                               |
|  [EPIC-06] Monitoraggio Trimestrale, Amministrazione e Reporting                        |
+-----------------------------------------------------------------------------------------+
```

---

## 4.2 Dettaglio delle Epic

### EPIC-01: Account, Ruoli e Catalogo delle Misure
* **Descrizione:** Gestione dell'autenticazione, dei ruoli e degli account di OPT e operatori interni ed esterni pagati dal Banco, più la configurazione del catalogo delle misure da parte del Banco (US-04, accorpata qui perché da sola era una Epic con una sola storia).
* **Copertura Requisiti:**
  * Ruolo dedicato **Amministratore Account**, con soli permessi di creazione, lettura, modifica e cancellazione degli account di OPT e operatori. Nessuno modifica il database a mano.
  * Import degli account da un file CSV generato da SAP (nessuna integrazione diretta).
  * Un account per ciascuna OPT e uno per ciascun operatore **pagato dal Banco** (interno ed esterno sul territorio). Gli operatori messi a disposizione da un'OPT (tipo 3), i volontari e il personale delle OPT non hanno account.
  * Invio delle credenziali al di fuori dell'applicazione, cambio password al primo accesso e recupero credenziali (interno all'app).
  * Controllo degli accessi basato sui ruoli (Banco, OPT, Operatore, Amministratore Account) con isolamento dei dati tra OPT.
  * Disattivazione degli account in caso di cessazione di un'OPT o di un operatore.
  * Catalogo iniziale delle **11 misure standardizzate dal Ministero** (le 12 voci del PDF 01 contano anche «Altro»: C2, spiegata), aggiornato in autonomia dal Banco senza intervento degli sviluppatori, con i dettagli descrittivi delle singole misure (es. *Accoglienza e ascolto*, *Sostegno psicologico*, *Educativa alimentare*).

### EPIC-02: Disponibilità degli Erogatori e Mappatura Territoriale
* **Descrizione:** Tracciamento di ciò che ciascun erogatore può fare: misure erogate, capacità di erogazione, tipologia e territorio di riferimento.
* **Copertura Requisiti:**
  * Registrazione da parte delle OPT delle misure effettivamente erogate presso la propria sede e della **capacità di erogazione** (quando l'OPT può erogarle: dato obbligatorio).
  * Profilazione degli operatori in **tre tipologie** (interno pagato dal Banco, esterno sul territorio pagato dal Banco, esterno messo a disposizione da un'OPT con indicazione dell'OPT di appartenenza), con territorio, misure erogabili e contatti (telefono ed email).
  * Centro PICUS con due psicologi interni per le visite a distanza, usato come soluzione quando nessuno è disponibile in zona.
  * **Non coperto:** la disponibilità in tempo reale delle OPT esterne (non richiesta) e gli erogatori fuori programma, come i centri antiviolenza (scelta del team del 4/11 da validare, OQ-09). Sono distinti dagli operatori sul territorio pagati dal Banco.

### EPIC-03: Inoltro e Coordinamento delle Richieste di Servizio
* **Descrizione:** La richiesta segue due passaggi. Primo, l'OPT richiedente la invia al Banco (US-07), che la mette in coda cronologica (US-23). Secondo, il Banco la inoltra a un erogatore, un'OPT erogatrice, un operatore pagato dal Banco o il Centro PICUS, uno per volta (US-09), con decisione finale del Banco.
* **Copertura Requisiti:**
  * Invio delle richieste da parte dell'OPT richiedente per persone singole o nuclei familiari, in totale assenza di dati personali identificativi dell'assistito.
  * Gestione delle richieste in ordine cronologico (FIFO), senza priorità per urgenza. Il sistema garantisce la presa in carico, non la soddisfazione.
  * Suggerimento al Banco dell'ordine dei candidati secondo i criteri del committente: misura erogata, prossimità (stesso comune, poi comuni confinanti), operatori del programma prima delle OPT, minor numero di appuntamenti assegnati.
  * **Ciclo sequenziale:** la disponibilità si chiede a un candidato per volta. Il candidato accetta o rifiuta e, in caso di rifiuto, si passa al successivo.
  * Fallback sul Centro PICUS in modalità remota. Se non esiste alcuna soluzione, il Banco rifiuta la richiesta e ne informa l'OPT richiedente, che può inviarne una nuova.

### EPIC-04: Stato ed Esito delle Richieste
* **Descrizione:** Stato della richiesta visibile all'OPT e notifica dell'esito (accettata o rifiutata). Nella baseline, erogatori e OPT concordano giorno, data e ora fuori da PICUS. La conferma e i dettagli dell’appuntamento restano da chiarire con il committente (OQ-17/C7).
* **Copertura Requisiti:**
  * Stato della richiesta visibile all'OPT, anche quello intermedio (esito del Refinement del 4/11). Stati proposti: *Inviata*, *In lavorazione*, *Accettata*, *Rifiutata* (decisione del PO dell'11/11, da validare con il gruppo e il committente).
  * Notifica interna all’OPT all’accettazione o al rifiuto finale, con motivazione sintetica facoltativa per il rifiuto (OQ-11). Dopo l’accettazione il dettaglio mostra l’erogatore finale. Una richiesta rifiutata si chiude e, se necessario, l’OPT ne invia una nuova.

### EPIC-05: Modulo Comunicazioni e Notifiche Centralizzate

* **Descrizione:** Canale di comunicazione unico del Banco verso OPT e operatori, per avvisi, circolari, promemoria di scadenza e materiale informativo.
* **Copertura Requisiti:**
  * Destinatari scelti di volta in volta tra tutte le OPT, un gruppo di OPT, tutti gli operatori o un gruppo di operatori, con gruppi definiti dal Banco.
  * Stesso meccanismo per le comunicazioni generali e per i promemoria di scadenza della scheda trimestrale.
  * Gestione e trasmissione di allegati.
  * **Conferma di lettura** come prova di ricezione (rilevante per le scadenze ministeriali), con elenco di chi non ha letto e notifica persistente fino alla lettura.
  * Canale di notifica (in-app, SMS o email) da decidere (OQ-04).

### EPIC-06: Monitoraggio Trimestrale, Amministrazione e Reporting

* **Descrizione:** Compilazione delle schede di monitoraggio trimestrale da parte degli operatori pagati dal Banco, inserimento dei dati quantitativi delle OPT (Sezione 1) e strumenti di supporto alla rendicontazione ministeriale.
* **Copertura Requisiti:**
  * Compilazione digitale della scheda trimestrale da parte degli **operatori pagati dal Banco** (interni ed esterni sul territorio). Volontari e personale delle OPT non la compilano.
  * Inserimento da parte delle OPT dei dati quantitativi di Sezione 1: numero di persone che hanno ricevuto la misura, per categoria.
  * Protezione dei dati personali e contrattuali degli operatori contenuti nelle schede.
  * Dashboard di controllo, reportistica ed export per facilitare l'**inserimento manuale** dei dati nel portale ministeriale da parte del Banco (il portale non accetta upload).

---
