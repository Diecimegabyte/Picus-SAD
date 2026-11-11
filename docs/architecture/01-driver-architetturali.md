# Driver architetturali

> **Versione 0.1 dell'11/11/2026** · Stato: **bozza da validare con il gruppo** · Fonti: slide della docente "Designing the PICUS Architecture" (ADD), [07-mvp.md](../requirements/07-mvp.md), [quality-scenarios](../quality-scenarios/README.md), [06-open-questions-log.md](../requirements/06-open-questions-log.md).

Questo documento raccoglie gli input del primo round ADD (vedi [02-iterazione-add.md](02-iterazione-add.md)). Usa le etichette di [docs/README.md](../README.md): **Fonte** indica ciò che viene dalle slide o dai requisiti, **Proposta** ciò che aggiunge il team e va validato dal gruppo.

## 1. Input del round

La tabella segue lo schema delle slide (ADD input, PICUS input).

| Input ADD | Contenuto per questo round | Origine |
| --- | --- | --- |
| Design purpose | Baseline di architettura e primo walking skeleton | **Fonte** (slide) |
| Primary functions | Le 6 storie dell'MVP (25 punti): US-07, US-23, US-09 e US-11 come flusso funzionale, con US-02 e US-03 come storie abilitanti. Account, catalogo ed erogatori sono dati di prova | **Fonte** (slide e [07-mvp.md](../requirements/07-mvp.md)), MVP ridotto: decisione del PO dell'11/11 |
| Quality scenarios | QS-01 (isolamento dati), QS-03 (nessun dato identificativo), QS-05 (uso da smartphone), QS-07 (disponibilità), QS-08 (catalogo senza sviluppatori) | **Fonte** per gli scenari, **Proposta** per la scelta di questi cinque |
| Constraints | Spring Boot, Spring MVC, server monolitico (slide). Maven e Java 21 (stato attuale della repo). Iterazioni di due settimane (slide, driver "Two-week iterations") | **Fonte** |
| Concerns | Esperienza del team, tempo limitato, requisiti ancora aperti (OQ-01, OQ-04, OQ-17, OQ-19 e C7, C8 nel log) | **Fonte** (slide) |

Obiettivo del round, dalle slide: definire abbastanza architettura per implementare e dimostrare un flusso end-to-end utile.

## 2. Dai driver ai concern architetturali

La colonna "Driver" e la colonna "Concern" sono le righe delle slide. Le colonne di collegamento sono una **Proposta** del team.

| Driver (slide) | Architectural concern (slide) | Storie | QS | Domande aperte |
| --- | --- | --- | --- | --- |
| Different user roles | Authentication and role-based authorization | US-02, US-03 | QS-01, QS-02 | OQ-05 |
| Sensitive assisted-person data | Privacy, access control and auditability | US-07, US-11 | QS-03, QS-01 | OQ-16 |
| About 200 partner organizations | Organization-aware access and data ownership | US-03, US-07 | QS-01 | C1 (~200 o ~450 OPT) |
| Evolving requirements | Module boundaries and controlled dependencies | tutte | QS-08 | OQ-04, OQ-17, OQ-19 |
| Requests with explicit states | Lifecycle rules and consistent transitions | US-07, US-23, US-09, US-11 | QS-05 | OQ-01, OQ-11, OQ-19 (C8) |
| Two-week iterations | Low deployment and operational complexity | tutte | QS-07 | OQ-20 |

Nota sul numero di OPT: le slide dicono circa 200, i documenti dei requisiti usano circa 450 per i volumi (C1, ancora aperta). L'architettura non dipende dal numero esatto, ma dall'esistenza di molte organizzazioni con dati separati.

## 3. Architecturally Significant Requirements (ASR)

Domanda delle slide: quali requisiti cambierebbero l'architettura se sparissero? L'elenco è una **Proposta**.

| ASR | Perché è significativo | Se sparisse |
| --- | --- | --- |
| QS-01 / US-03: isolamento dei dati tra OPT | Ogni accesso ai dati delle richieste deve essere filtrato per organizzazione. Impone autenticazione, ruoli e un punto unico dove si applica il controllo | Basterebbe un controllo per ruolo e i dati potrebbero essere letti senza filtro |
| QS-03 / US-07: nessun dato identificativo degli assistiti | Il modello dati non contiene campi identificativi e il testo libero ha una regola di dominio che blocca i codici fiscali | Il modello dati potrebbe avere anagrafiche e servirebbero regole di conservazione molto più pesanti |
| Richiesta con stati espliciti (US-07, US-23, US-09, US-11) | Il ciclo di vita con quattro stati è una regola di dominio con transizioni controllate | La richiesta sarebbe un semplice record senza regole di transizione |
| Requisiti in evoluzione e fonti ancora in conflitto (C7, C8, OQ-04) | Confini di modulo netti e dipendenze solo tramite API, così le scelte aperte restano locali | Si potrebbe usare un'unica struttura a strati senza moduli |
| Vincolo Spring Boot, Spring MVC, server monolitico, iterazioni da due settimane | Un solo artefatto distribuibile, interfaccia renderizzata sul server, deployment semplice | Un frontend separato o più servizi sarebbero alternative reali |

QS-08 (catalogo senza sviluppatori) e QS-05 (smartphone) sono rispettate dalle scelte già fatte (catalogo nei dati, interfaccia responsive), ma non cambierebbero la forma dell'architettura se sparissero.

## 4. Utility tree

Le slide chiedono di scegliere uno scenario per attributo (Security, Modifiability, Usability, Availability) e di valutare valore di business e rischio tecnico come H, M o L. Gli scenari sono dal catalogo dei requisiti. **I valori H/M/L sono una Proposta** del team, da validare con il gruppo.

| Attributo | Scenario | Valore di business | Rischio tecnico | Motivazione della Proposta |
| --- | --- | --- | --- | --- |
| Security | QS-01: un utente di una OPT chiede una pratica di un'altra OPT | H | M | Lo zero accessi è un requisito dalle fonti. Il rischio è medio: Spring Security è noto, ma il filtro per organizzazione è codice nostro |
| Modifiability | QS-08: il Banco aggiunge una misura senza sviluppatori | M | L | Nell'MVP il catalogo è precaricato. Con i dati in un database relazionale il requisito è naturale |
| Usability | QS-05: invio di una richiesta da smartphone in meno di 90 secondi | H | L | Gli operatori usano soprattutto smartphone. Una pagina server-rendered responsive è una soluzione standard. Le soglie sono ipotesi |
| Availability | QS-07: ripristino dopo un guasto in orario di lavoro | M | M | Il committente tollera fermi di alcune ore (C9). Un'unica JVM è un singolo punto di guasto: l'ambiente di deployment è ancora da decidere |
| Privacy (riga aggiunta, non è tra i quattro attributi delle slide) | QS-03: un codice fiscale nel campo note | H | M | Gli input delle slide citano anche la privacy. La rilevazione nel testo libero è limitata: nomi e indirizzi non sono riconoscibili in modo affidabile |

```mermaid
flowchart LR
  U["PICUS utility"] --> S["Security"]
  U --> M["Modifiability"]
  U --> Us["Usability"]
  U --> A["Availability"]
  U --> P["Privacy, riga aggiunta"]
  S --> S1["QS-01 isolamento dati<br/>valore H, rischio M"]
  M --> M1["QS-08 catalogo senza sviluppatori<br/>valore M, rischio L"]
  Us --> U1["QS-05 smartphone<br/>valore H, rischio L"]
  A --> A1["QS-07 disponibilità<br/>valore M, rischio M"]
  P --> P1["QS-03 nessun dato identificativo<br/>valore H, rischio M"]
```

## 5. Scenari scelti per l'analisi

La Definition of Done delle slide chiede uno scenario funzionale e almeno due scenari di qualità analizzati (l'analisi è in [06-walkthrough-mvp-e-walking-skeleton.md](06-walkthrough-mvp-e-walking-skeleton.md)). **Proposta** del team:

* **Scenario funzionale:** l'OPT invia una richiesta, il Banco la prende in carico, sceglie un erogatore e registra l'accettazione o il rifiuto, l'OPT vede l'esito (US-07, US-23, US-09, US-11).
* **QS-01** e **QS-03**. Motivazione: entrambi toccano US-07, il primo passo del flusso e l'oggetto del walking skeleton. Hanno rischio medio e valore alto, e un errore nel modello dati o nei controlli è costoso da correggere dopo.

QS-05, QS-07 e QS-08 restano driver del round ma non sono analizzati in questa baseline: il loro esito dipende da prove (test di usabilità, monitoraggio) che richiedono il software in esecuzione.
