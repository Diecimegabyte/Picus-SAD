# Attività 1: Analisi del Contesto e degli Stakeholder

> **Versione 0.3 dell'11/11/2026** · Stato: **esiti del Refinement del 4/11 e richieste informali (PDF 01) recepiti**, decisioni del team e del PO da validare con il committente · Fonti: appunti della lezione, `PICUS.pdf`, risposte del committente (seconda tornata), PDF 01 delle richieste informali del committente.

> **Revisione dell'11 novembre 2026 (v0.3):** context diagram in Mermaid al posto dell'immagine rotta (tolti erogatore esterno e appuntamenti); C1 e C2 aggiornate con il PDF 01 e le slide della docente; nota su C7 per il giorno e l'ora degli appuntamenti; chiariti i due passaggi della richiesta (l'OPT richiedente la invia al Banco, il Banco la inoltra a un erogatore) e i due ruoli OPT richiedente e OPT erogatrice; nessun cambio di perimetro.

> **Revisione del 3 novembre 2026:** riallineata agli appunti della lezione e alle risposte del committente (seconda tornata). Le questioni ancora aperte rimandano all'[Open Questions Log](06-open-questions-log.md) (`OQ-xx`).

## 1.1 Introduzione e Contesto Operativo

PICUS supporta un programma di aiuti e interventi sociali che comprende, oltre alla distribuzione di beni primari, un insieme articolato di **misure di accompagnamento**.

Il modello organizzativo vede la presenza di:
* **Banco (Centro Operativo Regionale):** ente centrale che coordina la rete, gestisce le regole operative e rendiconta al Ministero.
* **Organizzazioni Partner Territoriali (OPT):** circa **450** enti territoriali che intercettano i bisogni delle persone e dei nuclei assistiti. Il documento del committente (`PICUS.pdf`), il PDF 01 delle richieste informali e le slide della docente indicano circa 200 OPT: il dato va confermato (contraddizione C1 del log, ancora aperta). Per i volumi useremo 450.
* **Operatori:** professionisti sanitari, sociali ed educativi che erogano le misure. Il committente li divide in **quattro tipi**:
  1. interni, pagati dal Banco;
  2. esterni sul territorio, pagati dal Banco;
  3. esterni messi a disposizione da un'OPT (account unico per ogni OPT);
  4. volontari e personale delle OPT (non sono operatori del programma).
* **Centro PICUS:** struttura interna con **due psicologi** per le visite a distanza. È la soluzione di ripiego quando nessuno è disponibile in zona.

Le misure di accompagnamento sono **11**, standardizzate dal Ministero, più la voce «Altro da definire» (le 12 voci del PDF 01 contano anche «Altro», C2). Sono eventualmente configurabili dall'amministratore:

  1. Accoglienza e ascolto
  2. Informazione, consulenza e orientamento
  3. Accompagnamento ai servizi
  4. Sostegno psicologico
  5. Educativa alimentare
  6. Gestione del bilancio familiare
  7. Sostegno scolastico
  8. Sostegno educativo agli adulti
  9. Orientamento alla ricerca di lavoro
  10. Prima assistenza medica
  11. Tutela legale
  12. Altro da definire

## 1.2 Profilazione degli Stakeholder

### A. Il Banco (Centro Operativo Regionale)
* **Obiettivi:** coordinare la rete regionale, assegnare le richieste agli erogatori, rispettare le scadenze ministeriali.
* **Responsabilità:**
  * Gestione del catalogo misure, in autonomia.
  * Gestione della coda delle richieste in ordine cronologico, assegnazione dell'erogatore e decisione finale. Il sistema suggerisce, il Banco decide.
  * Invio di comunicazioni, avvisi e promemoria di scadenza a tutte le OPT, a gruppi di OPT, a tutti gli operatori o a gruppi di operatori.
  * Consolidamento dei dati trimestrali e **inserimento manuale** nel portale del Ministero.
* **Informazioni gestite:** vista globale su richieste e OPT, anagrafiche e qualifiche degli operatori, catalogo, comunicazioni e dati aggregati delle schede trimestrali.

### B. Amministratore Account
* **Ruolo:** ruolo dedicato, con soli permessi di creazione, lettura, modifica e cancellazione degli account di OPT e operatori. Nessuno modifica il database a mano.
* **Responsabilità:** import degli account da un file CSV generato da SAP, creazione manuale, disattivazione, invio delle credenziali al di fuori dell'applicazione.
* **Aperto:** chi ricopre questo ruolo (Banco o gruppo di sviluppo) e come vengono forniti i dati del CSV (OQ-05).

### C. Le Organizzazioni Partner Territoriali (OPT)
* **Obiettivi:** intercettare i bisogni del territorio, inviare richieste per i propri assistiti e rendere note le misure che possono erogare.
* **Responsabilità:**
  * Dichiarare le misure erogate e la **capacità di erogazione** (quando possono erogarle, dato obbligatorio).
  * Inviare richieste di servizio al Banco, senza dati identificativi degli assistiti.
  * Ricevere la notifica dell'esito delle richieste e rispondere alle proposte (accettare o rifiutare).
  * Leggere le comunicazioni del Banco.
  * Inserire i dati quantitativi di **Sezione 1** (numero di persone che hanno ricevuto ciascuna misura, per categoria). Sono compresi i volontari e il personale dell'OPT (come e quando: OQ-14).
  * Gestire il contatto diretto con l'assistito.
* **Due ruoli, una sola organizzazione:**
  * **OPT richiedente:** invia al Banco una richiesta di servizio per un proprio assistito e ne segue l'esito.
  * **OPT erogatrice:** riceve dal Banco la proposta di erogare una misura che ha dichiarato e risponde accettando o rifiutando.
  * La stessa OPT può avere entrambi i ruoli, su richieste diverse. Le OPT non si scambiano richieste direttamente: passano sempre dal Banco (Fonte: appunti della lezione, §4).
* **Modalità operativa e vincoli:** accesso da Web App. L'OPT vede solo le informazioni della propria organizzazione (isolamento dei dati). Ha un solo account per OPT.

### D. Operatori pagati dal Banco (interni ed esterni sul territorio)
* **Obiettivi:** erogare le prestazioni e rendicontare l'attività svolta.
* **Responsabilità:**
  * Compilare e inviare la **scheda trimestrale di monitoraggio** (dati anagrafici, contrattuali, ore, destinatari aggregati per categoria). Campi esatti da chiarire (OQ-06).
  * Rispondere alle proposte di assegnazione (accettare o rifiutare). Giorno, data e ora dell'appuntamento li concordano direttamente l'operatore e l'OPT: PICUS fa solo da tramite e non li gestisce.
* **Account:** hanno un account personale perché devono compilare la scheda.

### E. Operatori messi a disposizione da un'OPT, volontari e personale delle OPT
* **Operatori di tipo 3:** non hanno account. Sono profilati nel sistema con tipologia, misure, territorio, contatti (telefono ed email) e **OPT di appartenenza**. Come ricevono e rispondono a una proposta è da chiarire (OQ-01).
* **Volontari e personale delle OPT:** non sono operatori del programma né utenti. Compaiono solo nei dati quantitativi di Sezione 1 dell'OPT.
* **Non compilano** la scheda trimestrale.

### F. Le Persone Assistite (beneficiari finali)
* **Ruolo e confini:** non sono utenti dell'applicazione. Il sistema **non acquisisce in nessuna fase i loro dati personali** (nome, cognome, codice fiscale, indirizzo). Il rapporto con l'assistito resta all'OPT richiedente.

### G. Sistemi esterni
* **SAP del Banco:** esporta un file CSV con le anagrafiche di OPT e operatori. Nessuna integrazione diretta: l'import lo fa l'Amministratore Account.
* **Portale del Ministero:** riceve i dati aggregati solo per **inserimento manuale**, campo per campo. Non accetta upload e probabilmente l'accesso è con SPID (OQ-15). Gestisce anche l'accreditamento delle OPT.
* **Canale di notifica:** il canale verso OPT e operatori (in-app, SMS o email) è da decidere (OQ-04). La PEC è esclusa. Le credenziali vengono inviate fuori dall'applicazione.

## 1.3 Confini del Sistema (System Boundary)

Il **context diagram** mostra PICUS come scatola nera, con attori, sistemi esterni e informazioni scambiate. Non contiene scelte architetturali.

* Diagramma in Lucid: [PICUS - Context Diagram v2](https://lucid.app/lucidchart/23bbb13e-83e3-46cd-b86e-f460e48edee3/edit)

> Il file Lucid e i PNG in `docs/Diagrams/` sono alla versione precedente al Refinement del 4/11 (mostrano ancora un erogatore esterno e gli appuntamenti). Fa fede il diagramma in questa pagina, derivato dalla tabella "Flussi principali" qui sotto. Linea continua: interazione diretta con PICUS. Tratteggiata: passaggio manuale, fuori dal sistema o da decidere.

```mermaid
flowchart LR
  SAP[("SAP del Banco<br/>anagrafica OPT e operatori")]
  ADM["Amministratore Account"]
  BANCO["Operatore Banco"]
  OPT["Operatore OPT"]
  PAG["Operatore pagato dal Banco<br/>interno o esterno sul territorio"]
  T3["Operatore di tipo 3<br/>senza account, contatto da definire (OQ-01)"]
  CAN["Canale di notifica<br/>da decidere (OQ-04)"]
  MIN[("Portale Ministero")]
  ASS["Persone assistite<br/>non utenti, nessun dato nel sistema"]
  PICUS["SISTEMA PICUS<br/>account, catalogo 11 misure, richieste,<br/>comunicazioni, scheda trimestrale"]

  SAP -.->|"file CSV, fuori dal sistema"| ADM
  ADM -->|"import, creazione, disattivazione account"| PICUS
  BANCO <-->|"catalogo, coda richieste, comunicazioni, report"| PICUS
  OPT <-->|"richieste, accettazione e rifiuto, misure erogate, Sezione 1, comunicazioni"| PICUS
  PAG <-->|"scheda trimestrale, disponibilità"| PICUS
  PICUS -.->|"avviso di nuova comunicazione o proposta"| CAN
  CAN -.-> OPT
  CAN -.-> PAG
  OPT -.->|"mette a disposizione"| T3
  PICUS -->|"export del riepilogo trimestrale"| BANCO
  BANCO -.->|"inserimento manuale"| MIN
  OPT -.->|"contatto fuori sistema"| ASS
```

### Cosa è dentro e cosa è fuori

| Dentro PICUS | Fuori da PICUS |
| --- | --- |
| Account e ruoli, catalogo delle 11 misure, richieste con coda cronologica, assegnazione sequenziale degli erogatori, notifica dell'esito | Distribuzione dei beni primari |
| Misure erogate e capacità di erogazione delle OPT, profili degli operatori | Rapporto con la persona assistita (resta all'OPT) |
| Comunicazioni con conferma di lettura, gruppi di destinatari | Creazione dei dati in SAP e invio delle credenziali |
| Scheda trimestrale, dati di Sezione 1, export di riepilogo | Compilazione sul portale del Ministero (manuale) |

### Flussi principali
| Da | A | Informazione |
| --- | --- | --- |
| Amministratore Account | PICUS | Import degli account da CSV, creazione manuale, disattivazione |
| Operatore Banco | PICUS | Catalogo, coda richieste, comunicazioni, report |
| Operatore OPT | PICUS | Richieste, accettazione e rifiuto, misure erogate, dati di Sezione 1, lettura delle comunicazioni |
| Operatori pagati dal Banco | PICUS | Scheda trimestrale, disponibilità |
| SAP | Amministratore | File CSV (fuori dal sistema) |
| PICUS | Canale di notifica | Avviso di nuova comunicazione o proposta |
| PICUS | Banco | Export del riepilogo trimestrale |
| Banco | Portale Ministero | Inserimento manuale |
