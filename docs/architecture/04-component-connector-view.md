# Component-and-connector view

> **Versione 1.0 del 02/12/2026** · Stato: **verificata sul codice, da validare con il gruppo** · Fonti: slide ADD della docente (C&C view, run-time interaction flow, Spring MVC flow), [03-module-view.md](03-module-view.md), codice di `main` al commit `823af4d`, [copione della demo S3 (#179)](https://github.com/SAD-2026-UNINA-Projects/picus-G04-NotSoSAD/issues/179).

> **Revisione del 2 dicembre 2026 (v1.0, #184):** aggiunto il percorso della demo S3 tra `reporting` e `communications` (§4), con classi, metodi e richieste HTTP osservate. Corretti i nomi delle classi e la sequenza di US-07, che nella baseline dell'11/11 erano previsioni. Il confronto con la baseline è in [12-verifica-viste-s3.md](12-verifica-viste-s3.md).

La vista risponde alla domanda "come si comporta il sistema a runtime?": mostra i componenti principali e come collaborano durante un caso d'uso. La catena di componenti e il flusso sono dalle slide (**Fonte**). Classi, metodi e indirizzi sono quelli del codice.

## 1. Componenti e connettori

Catena dalle slide: Browser, Spring MVC Controller, Application Service, Domain Model, JPA Repository, database relazionale. La stessa catena vale per tutti i sette moduli funzionali; nel diagramma l'esempio è `requests`.

```mermaid
flowchart LR
  B["Browser<br/>pagine Thymeleaf"] -->|"HTTP richiesta e risposta"| F["Spring Security<br/>sessione, ruoli, CSRF"]
  F --> C["Spring MVC Controller<br/>OptController"]
  C -->|"chiamata di metodo"| S["Application Service<br/>RequestService"]
  S -->|"chiamata di metodo"| D["Domain Model<br/>ServiceRequest"]
  S -->|"interfaccia di repository"| R["JPA Repository<br/>JpaServiceRequestRepository"]
  R -->|"JDBC"| DB[("Database relazionale")]
```

| Componente | Tipo | Modulo (module view) |
| --- | --- | --- |
| Browser | Client sul dispositivo dell'utente | fuori dal sistema |
| Spring Security | Filtri prima dei controller: sessione, ruolo per area, CSRF, account revocati, cambio password obbligatorio | `identity.infrastructure` (`SecurityConfiguration`) |
| Spring MVC Controller | Componente `web` | `<modulo>.web` |
| Application Service | Componente `application`, confine della transazione | `<modulo>.application` |
| Domain Model | Entità e regole | `<modulo>.domain` |
| JPA Repository | Adattatore `infrastructure` che implementa l'interfaccia del dominio | `<modulo>.infrastructure` |
| Database relazionale | Archivio dei dati, unico per tutti i moduli | fuori dal codice |

| Connettore | Tra | Natura |
| --- | --- | --- |
| HTTP richiesta e risposta | Browser e controller | HTTP nella demo locale, HTTPS previsto per la produzione ([05-deployment-view.md](05-deployment-view.md)) |
| Chiamata di metodo | Controller, Application Service, Domain Model | Sincrona, nella stessa JVM |
| Chiamata a un package `api` | Application Service (o controller) di un modulo e contratto di un altro | Sincrona, nella stessa JVM: non è una chiamata di rete |
| Dependency injection | Application Service e implementazione del repository | Spring Boot collega l'interfaccia del dominio all'adattatore JPA (**Fonte**, slide) |
| JDBC | Adattatore JPA e database | Sincrono, transazione locale |

## 2. Flusso a runtime

Dalle slide (**Fonte**): il browser invia una richiesta a un controller Spring MVC. Il controller traduce la richiesta web e delega all'application service. L'application service coordina il caso d'uso e invoca il domain model, dove stanno le regole e le transizioni di stato. Per i dati persistenti usa un'interfaccia di repository, che un adattatore JPA implementa e collega al database relazionale. Il risultato torna al controller e poi alla vista.

A ogni pagina `shell` aggiunge il menu dell'area e i contatori: `ShellModelAdvice` li legge da `requests.api` e `communications.api`. Il contatore delle schede da sollecitare segue il verso opposto: lo mette nella pagina `reporting`, con `SheetReminderMenuAdvice`, e il menu lo mostra senza conoscere il modulo ([#211](https://github.com/SAD-2026-UNINA-Projects/picus-G04-NotSoSAD/issues/211)).

## 3. Caso d'uso della baseline: l'OPT richiedente invia la richiesta al Banco (US-07)

È il primo passo del flusso MVP ed era quello del walking skeleton ([06-walkthrough-mvp-e-walking-skeleton.md](06-walkthrough-mvp-e-walking-skeleton.md)).

```mermaid
sequenceDiagram
  actor U as Operatore OPT richiedente
  participant B as Browser
  participant C as OptController
  participant S as RequestService
  participant I as identity.api
  participant K as catalog.api
  participant D as ServiceRequest
  participant R as JpaServiceRequestRepository
  participant DB as Database
  U->>B: compila il form (misura, destinatario, nota)
  B->>C: POST /opt/requests
  C->>C: validazione di base del form
  C->>S: submitRequest(comando)
  S->>I: currentUser(): ruolo e organizzazione
  S->>K: activeMeasures(): la misura è disponibile
  S->>D: crea la richiesta (stato Inviata, nota senza codice fiscale)
  S->>R: save(richiesta)
  R->>DB: INSERT
  DB-->>R: ok
  R-->>S: richiesta salvata
  S-->>C: identificativo della pratica
  C-->>B: redirect alla pagina di dettaglio
  B-->>U: stato Inviata e riferimento
```

Punti da notare:

* il controller non accede mai al repository (regola 1);
* l'organizzazione richiedente viene dall'utente autenticato, non dal form (QS-01). La baseline prevedeva anche una chiamata a `organizations.api`: nel codice non serve, perché l'appartenenza arriva da `identity.api`;
* la regola sul testo libero (nessun codice fiscale) è nel dominio (QS-03): se la nota la viola, la creazione fallisce e il controller mostra un avviso;
* la transazione è locale e copre `save` (confine transazionale nel livello application, **Fonte** slide).

Gli altri casi d'uso delle richieste usano la stessa catena, con altri metodi di `RequestService`:

| Caso d'uso | Metodo di `RequestService` | Transizione |
| --- | --- | --- |
| US-23: il Banco prende in carico la richiesta più vecchia | `takeCharge` | *Inviata* in *In lavorazione* |
| US-09: il Banco propone la richiesta a un erogatore | `proposeToProvider` | nessuna (resta *In lavorazione*) |
| US-09: il candidato con un account accetta o rifiuta | `answerAsCandidate` | accettazione: *In lavorazione* in *Accettata*; rifiuto: nessuna |
| US-09: il Banco registra la risposta di un candidato senza account | `recordAcceptance`, `recordProviderRefusal` | come sopra |
| US-09: il Banco chiude la richiesta con motivazione | `rejectRequest` | *In lavorazione* in *Rifiutata* |
| US-11: l'OPT richiedente vede lo stato | `listForOpt`, `findForOpt` | nessuna |

## 4. Percorso della demo S3: dal sollecito al riepilogo (#179)

Scenario: il Banco trova una scheda trimestrale non inviata, prepara e invia il sollecito; l'operatore lo apre, conferma la lettura e invia la scheda; il Banco verifica la consegna e scarica il riepilogo. Copre US-18, US-12/US-14, US-15 e US-17 e attraversa due moduli, `reporting` e `communications`.

### 4.1 Componenti coinvolti

```mermaid
flowchart LR
  B["Browser"]
  subgraph JVM["picus.jar, una JVM"]
    subgraph REP["reporting"]
      RC["BancoOperatorSheetsController<br/>OperatorQuarterlySheetController<br/>BancoQuarterlySummaryController"]
      RS["OperatorQuarterlySheetService<br/>QuarterlySummaryService"]
      RR["JpaOperatorQuarterlySheetRepository<br/>JpaSectionOneReportRepository"]
      RC --> RS --> RR
    end
    subgraph COM["communications"]
      CC["BancoCommunicationController<br/>RecipientCommunicationController"]
      CS["CommunicationService<br/>CommunicationInboxService"]
      CR["JpaCommunicationRepository<br/>SpringDataCommunicationRecipientRepository"]
      CC --> CS --> CR
    end
    API["identity.api, organizations.api,<br/>requests.api"]
    RS --> API
    CS --> API
  end
  DB[("Database")]
  B -->|"HTTP"| RC
  B -->|"HTTP"| CC
  RR -->|"JDBC"| DB
  CR -->|"JDBC"| DB
```

**Tra `reporting` e `communications` non c'è nessuna freccia.** I due moduli si incontrano solo nel browser.

### 4.2 Dalla dashboard al sollecito inviato

```mermaid
sequenceDiagram
  actor U as Operatore del Banco
  participant B as Browser
  participant RC as BancoOperatorSheetsController (reporting)
  participant RS as OperatorQuarterlySheetService
  participant CC as BancoCommunicationController (communications)
  participant CS as CommunicationService
  participant I as identity.api
  participant DB as Database
  U->>B: apre le schede del trimestre chiuso
  B->>RC: GET /banco/reporting/sheets
  RC->>RS: overviewForBanco(trimestre)
  RS->>I: findActiveOperators()
  RS->>DB: schede del trimestre (findByQuarter)
  RC-->>B: pagina con il form «Prepara il sollecito» già riempito (campi nascosti)
  U->>B: Prepara il sollecito
  Note over B: il dato passa dal browser, non da una chiamata Java
  B->>CC: POST /banco/communications/prefill (oggetto, testo, operatori)
  CC-->>B: form di invio compilato, nessun salvataggio
  U->>B: rilegge, conferma, Invia
  B->>CC: POST /banco/communications
  CC->>CS: createCommunication(comando)
  CS->>I: findActiveOperators(), tramite RecipientResolver
  CS->>DB: comunicazione e una riga per destinatario, stessa transazione
  CC-->>B: redirect con «Comunicazione inviata»
```

**Perché una POST dal browser e non una dipendenza.** Il pulsante della dashboard è un normale form HTML che punta a un indirizzo di `communications`. `reporting` scrive nella pagina un oggetto, un testo e gli identificativi degli operatori; non importa classi di `communications` e non chiama i suoi servizi. Così restano veri i divieti di [ADR-010 §3](../adr/ADR-010-struttura-del-modulo-communications.md#3-livelli-e-classi-adr-003) e [ADR-011](../adr/ADR-011-confine-reporting-e-ciclo-trimestrale.md) (`noDomainModuleDependsOnCommunications`, `communicationsDependsOnlyOnAllowedModuleApis`), e il Banco rilegge sempre prima di inviare. È una POST e non un link perché centinaia di identificativi supererebbero il limite dell'indirizzo.

Il prezzo è un accordo che il compilatore e ArchUnit non vedono: l'indirizzo, i nomi dei campi e due valori (`OPERATORI_SCELTI`, `QUARTERLY_REPORT_REMINDER`) sono scritti nel template `reporting/banco-operator-sheets.html`. Lo controlla `BancoSheetsReminderFlowTests` (voce AB-15 dell'[architecture backlog](07-architecture-backlog.md)).

### 4.3 Lettura, invio della scheda e riepilogo

```mermaid
sequenceDiagram
  actor O as Operatore pagato dal Banco
  actor U as Operatore del Banco
  participant B as Browser
  participant MC as RecipientCommunicationController (communications)
  participant MS as CommunicationInboxService
  participant SC as OperatorQuarterlySheetController (reporting)
  participant SS as OperatorQuarterlySheetService
  participant QC as BancoQuarterlySummaryController (reporting)
  participant QS as QuarterlySummaryService
  participant DB as Database
  O->>B: Leggi
  B->>MC: POST /communications/{id}/open
  MC->>MS: open(id)
  MS->>DB: UPDATE della riga destinatario solo se opened_at è vuoto
  MC-->>B: redirect al dettaglio
  O->>B: Confermo di aver letto
  B->>MC: POST /communications/{id}/confirm
  MC->>MS: confirm(id)
  MS->>DB: UPDATE solo se confirmed_at è vuoto
  O->>B: Firma e invia al Banco
  B->>SC: POST /operatore/reporting/sheet/submit
  SC->>SS: submitForCurrentOperator(comando)
  SS->>DB: scheda in stato Inviata, con autore e istante
  U->>B: Riepilogo per il portale
  B->>QC: GET /banco/reporting/summary
  QC->>QS: summaryFor(trimestre)
  QS->>DB: schede e Sezione 1 del trimestre
  QS->>QS: tiene solo le consegne Inviate
  QS->>QS: conteggi delle richieste da requests.api, nomi delle OPT da organizations.api
  B->>QC: GET /banco/reporting/summary/export/operatori.csv
  QC-->>B: CSV generato in memoria
```

Punti da notare:

* **apertura e conferma sono due scritture distinte** (QS-09). Sono aggiornamenti condizionali nel database: una seconda conferma, anche contemporanea, non cambia la prima (`ConcurrentReadConfirmationTests`);
* chi legge e chi invia viene sempre dall'utente autenticato (`identity.api`), mai dal form. Una comunicazione di altri risponde 404 (`CommunicationAccessPolicy`);
* la scheda passa da *Bozza* a *Inviata* dentro l'entità `OperatorQuarterlySheet`. Dopo l'invio un reinvio identico non cambia nulla, uno diverso è rifiutato;
* il riepilogo è ricalcolato a ogni richiesta. `QuarterlySummaryService` scarta le bozze prima di fare i totali, quindi non entrano né nella pagina né nei CSV. Non c'è una copia salvata di quanto consegnato al Ministero (ipotesi di ADR-011, OQ-15);
* `reporting → requests.api` è l'unico arco nuovo verso un modulo operativo, introdotto da US-17. Passano solo conteggi (`RequestStatisticsQueryService.countByOrganization`).

### 4.4 Riscontro

Il percorso è stato eseguito nel browser il 02/12/2026 sul jar di `823af4d`, sulla porta 8081. Le richieste osservate sono quelle dei diagrammi, nello stesso ordine. Dopo «Prepara il sollecito» i solleciti inviati sono rimasti 0; sono diventati 1 solo dopo l'invio esplicito. I dettagli sono in [12-verifica-viste-s3.md](12-verifica-viste-s3.md#4-riscontro-a-runtime).

## 5. Versioni distribuite

Il PDF `docs/Diagrams/PICUS – Component-and-Connector view.pdf` è del 18/11/2026 e descrive i cinque moduli della baseline: è una **baseline storica** ([elenco](../Diagrams/README.md)). Fa fede questo documento.
