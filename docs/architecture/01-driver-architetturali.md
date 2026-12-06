# Driver architetturali

> **Versione 0.4 del 06/12/2026** · Stato: **bozza da validare con il gruppo** · Fonti: slide della docente "Designing the PICUS Architecture" (ADD), [07-mvp.md](../requirements/07-mvp.md), [quality-scenarios](../quality-scenarios/README.md), [06-open-questions-log.md](../requirements/06-open-questions-log.md).

> **Revisione del 6 dicembre 2026 (v0.4):** aggiornati K9 e V-16 per l'estensione US-30 ([#192](https://github.com/SAD-2026-UNINA-Projects/picus-G04-NotSoSAD/issues/192), [ADR-007](../adr/ADR-007-comunicazione-e-tracciamento-lettura.md)): avviso email SMTP facoltativo dopo il commit per nuove proposte e comunicazioni, mentre testo, allegati e prova di lettura restano interni alla Web App.

> **Revisione del 13 novembre 2026 (v0.2):** QS-07 non è più driver del round (decisione del PO del 13/11, da validare con il gruppo). Aggiunti i vincoli (§6), le questioni aperte (§7), le decisioni del 13/11 con trade-off (§8) e i rischi architetturali (§9). La §5 elenca gli scenari significativi.

> **Completamento S2-07 del 18 novembre 2026 (v0.3):** chiarita la significatività di QS-05 e QS-08, distinti gli scenari del round dai driver futuri e aggiunta la tracciabilità dei criteri della [issue #36](https://github.com/SAD-2026-UNINA-Projects/picus-G04-NotSoSAD/issues/36) (§5.3). Revisione di Suman e Matteo ancora da svolgere; nessuna approvazione registrata con questo aggiornamento.

Questo documento raccoglie gli input del primo round ADD (vedi [02-iterazione-add.md](02-iterazione-add.md)). Usa le etichette di [docs/README.md](../README.md): **Fonte** indica ciò che viene dalle slide o dai requisiti, **Proposta** ciò che aggiunge il team e va validato dal gruppo.

## 1. Input del round

La tabella segue lo schema delle slide (ADD input, PICUS input).

| Input ADD | Contenuto per questo round | Origine |
| --- | --- | --- |
| Design purpose | Baseline di architettura e primo walking skeleton | **Fonte** (slide) |
| Primary functions | Le 6 storie dell'MVP (25 punti): US-07, US-23, US-09 e US-11 come flusso funzionale, con US-02 e US-03 come storie abilitanti. Account, catalogo ed erogatori sono dati di prova | **Fonte** (slide e [07-mvp.md](../requirements/07-mvp.md)), MVP ridotto: decisione del PO dell'11/11 |
| Quality scenarios | QS-01 (isolamento dati), QS-03 (nessun dato identificativo), QS-05 (uso da smartphone), QS-08 (catalogo senza sviluppatori) | **Fonte** per gli scenari, **Proposta** per la scelta di questi quattro (§5). QS-07 è rimandato (§4, §5) |
| Constraints | Spring Boot, Spring MVC, server monolitico (slide). Maven e Java 21 (stato attuale della repo). Iterazioni di due settimane (slide, driver "Two-week iterations"). Spring Security (V-17), demo locale (V-15), notifiche interne con avviso email facoltativo (V-16) | **Fonte** per le slide. V-15 e V-16 sono **Proposta**, decisione del PO del 13/11 (estesa il 06/12 per US-30) da validare con il gruppo; V-17 deriva da ADR-005 |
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
| Two-week iterations | Low deployment and operational complexity | tutte | QS-07 (non driver del round, §5) | OQ-20 |

Nota sul numero di OPT: le slide dicono circa 200, i documenti dei requisiti usano circa 450 per i volumi (C1, ancora aperta). L'architettura non dipende dal numero esatto, ma dall'esistenza di molte organizzazioni con dati separati.

## 3. Architecturally Significant Requirements (ASR)

Domanda delle slide: quali requisiti cambierebbero l'architettura se sparissero? L'elenco è una **Proposta**. Il cambiamento può riguardare sia la struttura complessiva sia una decisione interna su dati o interfaccia: non deve necessariamente cambiare il numero di processi o di moduli.

| ASR | Perché è significativo | Se sparisse |
| --- | --- | --- |
| QS-01 / US-03: isolamento dei dati tra OPT | Ogni accesso ai dati delle richieste deve essere filtrato per organizzazione. Impone autenticazione, ruoli e un punto unico dove si applica il controllo | Basterebbe un controllo per ruolo e i dati potrebbero essere letti senza filtro |
| QS-03 / US-07: nessun dato identificativo degli assistiti | Il modello dati non contiene campi identificativi e il testo libero ha una regola di dominio che blocca i codici fiscali | Il modello dati potrebbe avere anagrafiche e servirebbero regole di conservazione molto più pesanti |
| QS-05: uso da smartphone | Condiziona il canale web responsive e la composizione delle pagine e del flusso di invio, nel vincolo MVC (ADR-002) | Verrebbe meno il vincolo di adattare pagine e interazioni allo schermo mobile; il solo MVC non garantirebbe comunque l’usabilità |
| QS-08: catalogo senza sviluppatori | Impone misure modificabili come dati persistenti, con gestione applicativa nel modulo `catalog` (ADR-001, ADR-004) | Un elenco codificato nel software e aggiornato tramite rilascio diventerebbe un’alternativa ammissibile |
| Richiesta con stati espliciti (US-07, US-23, US-09, US-11) | Il ciclo di vita con quattro stati è una regola di dominio con transizioni controllate | La richiesta sarebbe un semplice record senza regole di transizione |
| Requisiti in evoluzione e fonti ancora in conflitto (C7, C8, OQ-04) | Confini di modulo netti e dipendenze solo tramite API, così le scelte aperte restano locali | Si potrebbe usare un'unica struttura a strati senza moduli |
| Vincolo Spring Boot, Spring MVC, server monolitico, iterazioni da due settimane | Un solo artefatto distribuibile, interfaccia renderizzata sul server, deployment semplice | Un frontend separato o più servizi sarebbero alternative reali |

QS-05 e QS-08 non richiedono servizi separati, ma condizionano decisioni architetturali interne verificabili. Sono quindi inclusi nella selezione del §5; le tecnologie scelte non dimostrano da sole il raggiungimento delle misure dei QS.

## 4. Utility tree

Le slide chiedono di scegliere uno scenario per attributo (Security, Modifiability, Usability, Availability) e di valutare valore di business e rischio tecnico come H, M o L. Gli scenari sono dal catalogo dei requisiti. **I valori H/M/L sono una Proposta** del team, da validare con il gruppo.

| Attributo | Scenario | Valore di business | Rischio tecnico | Motivazione della Proposta |
| --- | --- | --- | --- | --- |
| Security | QS-01: un utente di una OPT chiede una pratica di un'altra OPT | H | M | Lo zero accessi è un requisito dalle fonti. Il rischio è medio: Spring Security è noto, ma il filtro per organizzazione è codice nostro |
| Modifiability | QS-08: il Banco aggiunge una misura senza sviluppatori | M | L | Nell'MVP il catalogo è precaricato. Con i dati in un database relazionale il requisito è naturale |
| Usability | QS-05: invio di una richiesta da smartphone in meno di 90 secondi | H | L | Gli operatori usano soprattutto smartphone. Una pagina server-rendered responsive è una soluzione standard. Le soglie sono ipotesi |
| Availability | QS-07: ripristino dopo un guasto in orario di lavoro | M | L | La soglia numerica era un'ipotesi e viene tolta. La disponibilità diventa critica (H) solo con la rendicontazione trimestrale, non nell'MVP (K4, decisione del PO del 13/11, da validare con il gruppo). Il fermo tollerato è una fonte (C9). Un'unica JVM è un punto di guasto accettato (R-04) |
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
  A --> A1["QS-07 disponibilità<br/>valore M, rischio L<br/>H con la rendicontazione"]
  P --> P1["QS-03 nessun dato identificativo<br/>valore H, rischio M"]
```

## 5. Scenari architetturalmente significativi (S2-07)

Uno scenario è architetturalmente significativo se condiziona una decisione strutturale, sui dati o sull'interfaccia, per la quale la sua assenza renderebbe ammissibili alternative oggi escluse (§3). La Definition of Done delle slide chiede uno scenario funzionale e almeno due scenari di qualità analizzati. La selezione di quattro scenari di qualità è una **Proposta** del team, da validare con il gruppo.

* **Scenario funzionale:** l'OPT invia una richiesta, il Banco la prende in carico, sceglie un erogatore e registra l'accettazione o il rifiuto, l'OPT vede l'esito (US-07, US-23, US-09, US-11).

### 5.1 Scenari scelti

| Scenario | Perché è significativo | Decisione (ADR) che condiziona |
| --- | --- | --- |
| [QS-01](../quality-scenarios/QS-01-isolamento-dati.md) isolamento dei dati tra OPT | Ogni accesso ai dati delle richieste è filtrato per organizzazione | [ADR-005](../adr/ADR-005-approccio-di-autenticazione.md) e repository con `organizationId` obbligatorio (K6, §8) |
| [QS-03](../quality-scenarios/QS-03-assenza-dati-assistiti.md) nessun dato identificativo degli assistiti | Forma del modello dati e regola di dominio sul testo libero | [ADR-004](../adr/ADR-004-strategia-di-persistenza.md) e modello di dominio di `requests` |
| [QS-05](../quality-scenarios/QS-05-usabilita-mobile.md) uso da smartphone | Scelte del canale web e composizione responsive del flusso di invio | [ADR-002](../adr/ADR-002-spring-mvc-thymeleaf.md): Spring MVC e Thymeleaf responsive |
| [QS-08](../quality-scenarios/QS-08-catalogo-misure.md) catalogo senza sviluppatori | Le misure sono dati persistenti gestibili tramite applicazione; un elenco codificato richiederebbe un rilascio per ogni modifica | [ADR-001](../adr/ADR-001-monolite-modulare.md) e [ADR-004](../adr/ADR-004-strategia-di-persistenza.md), modulo `catalog` |

### 5.2 Scenari scartati o rimandati

| Scenario | Motivazione | Esito |
| --- | --- | --- |
| [QS-02](../quality-scenarios/QS-02-gestione-account.md) gestione account | Non aggiunge alla selezione un meccanismo strutturale indipendente: autenticazione e autorizzazione sono già rappresentate da QS-01 e ADR-005 | Non selezionato in questo round; US-02 e i relativi controlli restano necessari |
| [QS-04](../quality-scenarios/QS-04-protezione-dati-operatori.md) protezione dati operatori | Riguarda i dati personali e contrattuali delle schede, fuori dal perimetro MVP; accessi e conservazione richiedono una rivalutazione dedicata (OQ-16) | Rimandato all'introduzione delle schede, vedi K8 |
| [QS-06](../quality-scenarios/QS-06-carico-trimestrale.md) carico trimestrale | Il carico operativo stimato è basso (V-11, ipotesi); la rendicontazione è fuori dall'MVP. Questo non dimostra l'assenza di picchi futuri | Rivalutare con il reporting e con misure di interferenza sulle funzioni operative, come in ADR-001 |
| [QS-07](../quality-scenarios/QS-07-disponibilita.md) disponibilità | La demo locale accetta il singolo punto di guasto (K4, K7); non dimostra disponibilità o recupero dei dati in produzione | Rivalutare al primo rilascio reale (AB-04) o con la rendicontazione; soglie precise aperte in OQ-20 |
| [QS-09](../quality-scenarios/QS-09-prova-di-lettura.md) prova di lettura | La prova di lettura delle comunicazioni richiede registro e regole di non modificabilità specifici (K9), oltre alla semplice notifica dell'esito | Rimandato al round sulle comunicazioni; non esclude le notifiche interne del flusso MVP |

**Trade-off della selezione.** Quattro scenari collegati a decisioni del round, senza superare i cinque richiesti da S2-07. QS-01 e QS-03 proteggono il flusso MVP; QS-05 ne condiziona l'interfaccia; QS-08 vincola il modello del catalogo anche quando i dati sono precaricati. Il seed non dimostra l'aggiornamento autonomo del catalogo. Disponibilità e carico restano rischi espliciti: la selezione non convalida l'architettura di deployment né esclude questi requisiti dal prodotto.

**Analisi e misure.** L'analisi di QS-01 e QS-03 è in [06-walkthrough-mvp-e-walking-skeleton.md](06-walkthrough-mvp-e-walking-skeleton.md). I sei elementi di ogni scenario scelto sono nei file [QS-01](../quality-scenarios/QS-01-isolamento-dati.md), [QS-03](../quality-scenarios/QS-03-assenza-dati-assistiti.md), [QS-05](../quality-scenarios/QS-05-usabilita-mobile.md) e [QS-08](../quality-scenarios/QS-08-catalogo-misure.md). Per QS-05 servono cinque utenti al primo utilizzo su smartphone (meno di 90 secondi, massimo sei interazioni); per QS-08 una prova cronometrata di aggiunta misura (meno di tre minuti, senza codice, riavvio o deployment). Queste soglie restano ipotesi da validare: qui sono definiti i piani, non dichiarati risultati osservati.

### 5.3 Tracciabilità e revisione S2-07

La [PR #56](https://github.com/SAD-2026-UNINA-Projects/picus-G04-NotSoSAD/pull/56), integrata il 13/11/2026, ha introdotto la selezione e chiuso la #36. Non risultano review registrate su quella PR: la chiusura non costituisce evidenza della revisione di due membri. Il presente completamento documentale del 18/11 mantiene la selezione e ne chiarisce motivazioni e limiti.

| Criterio della #36 | Evidenza documentale | Stato |
| --- | --- | --- |
| Da tre a cinque scenari con motivazione e ADR | Quattro scenari nella tabella §5.1; motivazioni controfattuali nel §3 | Documentato, in attesa di revisione |
| Scenari non selezionati con motivazione | §5.2, con condizioni di riesame | Documentato, in attesa di revisione |
| Sei elementi verificabili per ogni scenario scelto | Le quattro schede QS collegate dal §5.1, ciascuna con sorgente, stimolo, ambiente, artefatto, risposta e misura; metodi di verifica nelle schede e nel testo precedente | Documentato, in attesa di revisione |
| Revisione di almeno due membri | Review sulla PR di completamento da parte di Suman e Matteo | **Da svolgere** |

Prima del merge, Suman e Matteo verificano:

- [ ] Coerenza tra ASR (§3), selezione (§5.1) e motivazioni degli scenari rimandati (§5.2).
- [ ] Collegamenti agli ADR e distinzione tra quattro scenari del round e driver futuri dell'ADR-001.
- [ ] Presenza dei sei elementi e distinzione tra misure richieste, ipotesi e risultati osservati.
- [ ] Due revisioni con autore, data, esito e riferimento alla versione esaminata, registrate sulla PR. Se un revisore è autore della PR, registrare esplicitamente la sua verifica e quella dell'altro membro, senza presentarle come due approvazioni GitHub.

La revisione della selezione architetturale non sostituisce la validazione delle soglie con il committente (OQ-20). S2-07 fornisce gli scenari a S2-08, S2-09 e S2-11; l'esecuzione delle prove e il riesame dei driver futuri restano nelle attività di verifica e nei round corrispondenti.

## 6. Vincoli

Classi usate in questa sezione:

* **Fatto:** verificato nelle fonti (codice, documenti, decisioni registrate).
* **Vincolo:** imposto, non negoziabile dal team.
* **Ipotesi:** ipotesi di lavoro legata a una domanda aperta (OQ o C).

| ID | Vincolo | Categoria | Fonte | Classe | Impatto architetturale |
| --- | --- | --- | --- | --- | --- |
| V-01 | Spring Boot + Spring MVC, server monolitico | Tecnico | slide ADD | Vincolo | ADR-001, ADR-002 |
| V-02 | Java 21, Maven, Spring Boot 3.5.6 | Tecnico | `pom.xml` | Fatto | Build unica |
| V-03 | Solo Web App (no app nativa) | Tecnico | appunti della lezione | Vincolo | UI server-rendered responsive, niente push nativo (impatta OQ-04) |
| V-04 | Nessuna interfaccia diretta con SAP, solo import CSV | Integrazione | appunti della lezione | Vincolo | Adattatore di import file in `infrastructure` (identity/organizations), validazione e idempotenza |
| V-05 | Portale Ministero senza upload né invii automatici | Integrazione | appunti della lezione | Vincolo | Solo export o vista stampabile (OQ-15), nessuna integrazione |
| V-06 | Credenziali inviate fuori dall'app | Integrazione | appunti della lezione | Vincolo | Nessun server email nell'MVP per le credenziali; dipendenza esterna documentata. Eccezione: l'email del reset della password (V-16, [ADR-005](../adr/ADR-005-approccio-di-autenticazione.md)); senza server SMTP il link finisce nel log (AB-04) |
| V-07 | Il Banco non riceve dati identificativi degli assistiti | Dominio/privacy | PDF, QS-03 | Vincolo | Modello dati senza anagrafiche e regola sul codice fiscale |
| V-08 | Modello centralizzato (il Banco decide) | Dominio | PDF, C4 | Fatto | Il sistema suggerisce, non assegna |
| V-09 | FIFO stretta senza priorità | Dominio | appunti della lezione, OQ-18 | Vincolo (eccezioni: OQ-18) | Ordinamento per data di invio in `requests` |
| V-10 | Proposta sequenziale, un candidato per volta, nessun timeout | Dominio | PDF, OQ-02 | Vincolo (ipotesi su OQ-02) | Macchina a stati di `ServiceRequest` |
| V-11 | Volumi: circa 450 OPT (C1), 6-7 richieste al giorno | Business | appunti della lezione, slide | Ipotesi (C1, OQ-20) | Dimensionamento su 450 (K2); nessun driver di performance nell'MVP |
| V-12 | Iterazioni di 2 settimane, team di 7, scadenze d'esame, esperienza limitata | Organizzativo | slide | Vincolo | Bassa complessità operativa, un artefatto |
| V-13 | Fermo tollerato di alcune ore (eccezionalmente un paio di giorni) | Business | PDF 01 §7, C9 | Fatto | Vedi K4 (§8) |
| V-14 | Dati personali degli operatori nella scheda (codice fiscale, nascita, costo orario) | Privacy | PDF 01 App. B, QS-04 | Ipotesi (OQ-06) | Driver futuro, fuori dall'MVP (K8) |
| V-15 | Baseline eseguita in demo locale, produzione rimandata | Organizzativo | decisione del PO del 13/11, da validare con il gruppo (K7) | Vincolo (**Proposta**) | H2, nessun hosting; AB-04 aperta |
| V-16 | Notifiche interne alla Web App con avviso email facoltativo | Tecnico | decisione del PO del 13/11 (K9), estesa il 06/12/2026 con US-30 ([#192](https://github.com/SAD-2026-UNINA-Projects/picus-G04-NotSoSAD/issues/192)) | Vincolo (**Proposta**, da validare col committente) | Contenuti e registro delle letture nel database; nessun SMS o push. SMTP è usato per il reset della password (US-02, [ADR-005](../adr/ADR-005-approccio-di-autenticazione.md)) e, se configurato, per gli avvisi dopo il commit di nuove proposte e comunicazioni (US-30, [ADR-007](../adr/ADR-007-comunicazione-e-tracciamento-lettura.md)) |
| V-17 | Autenticazione con Spring Security | Tecnico | ADR-005, decisione del PO del 13/11 (K3) | Vincolo | Dipendenza nella base tecnica; utenti di prova fino a US-02 |

## 7. Questioni aperte

Le domande sono descritte nei log. Qui c'è solo l'effetto sull'architettura.

| ID | Tema | Effetto sull'architettura | Dove |
| --- | --- | --- | --- |
| OQ-01 | Contatto e risposta degli operatori di tipo 3 senza account | Chi risponde alla proposta: il Banco per conto dell'operatore, con il contatto tramite l'OPT (AB-10) | [06-open-questions-log.md](../requirements/06-open-questions-log.md) §1 |
| OQ-06 | Campi della scheda trimestrale e dati personali degli operatori | Modello dati degli operatori e privacy (V-14, K8) | [06-open-questions-log.md](../requirements/06-open-questions-log.md) §1 |
| OQ-16 | Conservazione dei dati degli operatori | Politica di conservazione, nessuna cancellazione automatica nell'MVP (R-05) | [06-open-questions-log.md](../requirements/06-open-questions-log.md) §2 |
| OQ-17 / C7 | Chi gestisce data e ora dell'appuntamento | Se il sistema deve memorizzare appuntamenti, cambiano `ServiceRequest` e le transizioni (AB-11) | [06-open-questions-log.md](../requirements/06-open-questions-log.md) §2 e §3 |
| OQ-19 / C8 | Stati della richiesta | Enumerazione di `RequestStatus` e transizioni, da cambiare se il committente conferma gli stati del PDF 01 (AB-11) | [06-open-questions-log.md](../requirements/06-open-questions-log.md) §2 e §3 |
| OQ-20 / C9 | Volumi, orari e fermo tollerato | Soglie di QS-06 e QS-07, nessun driver di performance nell'MVP (AB-05) | [06-open-questions-log.md](../requirements/06-open-questions-log.md) §2 e §3 |
| C1 | Numero di OPT: circa 200 o circa 450 | Dimensionamento su 450 (V-11, K2) | [06-open-questions-log.md](../requirements/06-open-questions-log.md) §3 |
| AB-01 | Matrice di autorizzazione ruolo-funzione | Filtro per organizzazione nei repository (K6, [ADR-005](../adr/ADR-005-approccio-di-autenticazione.md)) | [07-architecture-backlog.md](07-architecture-backlog.md) §1 |
| AB-02 | Perimetro dell'audit trail | Log di sicurezza e registro delle transizioni di stato | [07-architecture-backlog.md](07-architecture-backlog.md) §1 |
| AB-04 | Ambiente di deployment | Baseline demo locale (K7), produzione aperta | [07-architecture-backlog.md](07-architecture-backlog.md) §1 |
| AB-08 | Gestione di schema e dati di prova | `ddl-auto` o Flyway (K5) | [07-architecture-backlog.md](07-architecture-backlog.md) §2 |
| AB-11 | Effetto di C7 e C8 sul modello | Vedi OQ-17 / C7 e OQ-19 / C8 | [07-architecture-backlog.md](07-architecture-backlog.md) §2 |
| AB-12 | Transizioni di stato e scelte intermedie | Dove si registrano le proposte e i rifiuti intermedi dei candidati | [07-architecture-backlog.md](07-architecture-backlog.md) §2 |

## 8. Decisioni del 13/11 e trade-off

Ogni decisione è una **Proposta** del team da validare con il gruppo. Le decisioni K3, K4, K6, K7 e K9 sono del PO del 13/11. K2, K5 e K8 sono proposte del team.

### K2 — Numero di OPT: 450 come ipotesi prudente

**Proposta** (da validare con il gruppo).

* **Decisione:** dimensionare su circa 450 OPT (V-11). Le slide e il PDF 01 dicono circa 200, ma l'architettura non cambia.
* **Trade-off:** coerenza con i QS e margine (+). Diverge dalla fonte più recente finché il committente non risponde (−). A questi volumi il costo del sovradimensionamento è nullo.
* **Collegamenti:** C1 nel [log](../requirements/06-open-questions-log.md), QS-01, [QS README](../quality-scenarios/README.md).

### K3 — Spring Security nella base tecnica

**Proposta** (decisione del PO del 13/11, da validare con il gruppo).

* **Decisione:** `spring-boot-starter-security` e `spring-security-test` (scope test) entrano nel `pom.xml` ora. Fino a US-02 gli utenti sono di prova: uno per ruolo, in memoria, solo per la demo locale.
* **Trade-off:** il walking skeleton nasce protetto e i test di QS-01 si scrivono subito (+). Gli utenti in memoria sono codice provvisorio e ogni test web deve autenticarsi (−). Alternativa scartata: `permitAll` temporaneo, che rimanda il problema a US-02.
* **Collegamenti:** V-17, [ADR-002](../adr/ADR-002-spring-mvc-thymeleaf.md), [ADR-005](../adr/ADR-005-approccio-di-autenticazione.md).

### K4 — Disponibilità: scenario senza percentuali

**Proposta** (decisione del PO del 13/11, da validare con il gruppo).

* **Decisione:** la soglia 99,5% / 15 minuti era arbitraria e viene tolta. [QS-07](../quality-scenarios/QS-07-disponibilita.md) misura solo ciò che dice la fonte: fermo non pianificato risolto entro alcune ore, nessun fermo pianificato nella finestra di scadenza trimestrale, nessuna perdita di dati già confermati. Il valore di Availability resta M / L nell'MVP e diventa H con la rendicontazione.
* **Trade-off:** scenario onesto, coerente con un monolite a istanza singola e con la demo locale (+). Meno misurabile, e il requisito torna rilevante con il modulo schede: va ripreso allora con backup e monitoraggio (−).
* **Collegamenti:** C9, OQ-20, R-04.

### K5 — Gestione dello schema

**Proposta** (da validare con il gruppo; da portare nell'attività S2-11, issue #40).

* **Decisione:** `ddl-auto` fino al primo deploy reale, poi Flyway con baseline.
* **Trade-off:** nessun costo di migrazioni mentre C7 e C8 possono cambiare il modello (+). Serve un passaggio di baseline, e in demo i dati si perdono a ogni riavvio, compensato da un seed di dati di prova (−).
* **Collegamenti:** AB-08, [ADR-004](../adr/ADR-004-strategia-di-persistenza.md), V-15.

### K6 — Punto di applicazione dell'isolamento tra OPT

**Proposta** (decisione del PO del 13/11, da validare con il gruppo).

* **Decisione:** le interfacce di repository del dominio espongono, per i dati delle OPT, solo metodi con `organizationId` (ad esempio `findByIdAndOrganizationId`). I metodi per il Banco sono separati, hanno nomi espliciti e sono protetti per ruolo. L'application service ricava l'organizzazione da `identity.api`.
* **Trade-off:** il filtro non si può dimenticare per costruzione e funziona uguale su H2 e PostgreSQL (+). Ci sono più metodi di repository, e i metodi del Banco vanno protetti per ruolo (−).
* **Collegamenti:** [ADR-005](../adr/ADR-005-approccio-di-autenticazione.md), AB-01, QS-01, R-01.

### K7 — Ambiente di deployment

**Proposta** (decisione del PO del 13/11, da validare con il gruppo).

* **Decisione:** baseline = demo locale (`picus.jar` con H2 sulla macchina di chi presenta). La produzione è rimandata. AB-04 resta aperta, con trigger "primo rilascio reale".
* **Trade-off:** zero costi e setup (+). HTTPS e disponibilità non sono dimostrabili, e l'accesso da smartphone funziona solo in LAN (−).
* **Collegamenti:** V-15, AB-04, [05-deployment-view.md](05-deployment-view.md).

### K8 — Dati personali degli operatori

**Proposta** (da validare con il gruppo).

* **Decisione:** driver rimandato. Il rischio è R-05 (controllo degli accessi per scheda e conservazione, OQ-16).
* **Trade-off:** nessun lavoro ora (+). Va ripreso quando entra il modulo schede (−).
* **Collegamenti:** V-14, OQ-06, OQ-16, [QS-04](../quality-scenarios/QS-04-protezione-dati-operatori.md).

### K9 — Notifiche interne alla Web App e avviso email facoltativo

**Proposta** (decisione del PO del 13/11, da validare con il gruppo e il committente; aggiornata il 06/12/2026 per US-30, [#192](https://github.com/SAD-2026-UNINA-Projects/picus-G04-NotSoSAD/issues/192)).

* **Decisione:** il canale primario di processo resta interno alla Web App (nessun SMS o push): le notifiche sono salvate nel database, con area notifiche, contatore dei non letti, evidenza al login e lettura registrata nel sistema. Con US-30 ([#192](https://github.com/SAD-2026-UNINA-Projects/picus-G04-NotSoSAD/issues/192), 06/12/2026, [ADR-007](../adr/ADR-007-comunicazione-e-tracciamento-lettura.md)), quando SMTP è configurato il sistema invia dopo il commit un avviso email facoltativo (solo riferimento/oggetto e link all'area riservata) per nuove proposte e comunicazioni; testo, allegati e conferma di lettura restano nella piattaforma e un errore SMTP non annulla l'operazione. Chiude AB-03 e aggiorna OQ-04 e C5 (da validare col committente). Gli operatori di tipo 3 senza account non sono raggiunti direttamente: il contatto passa dall'OPT (OQ-01).
* **Trade-off:** senza SMTP l'app funziona senza dipendenze esterne e la prova di lettura ([QS-09](../quality-scenarios/QS-09-prova-di-lettura.md)) resta verificabile nella Web App (+); con SMTP attivo viene avvisato anche chi non apre l'app ogni giorno (+). La coda email è in memoria senza ritentativi persistenti e il collaudo con relay esterno resta in [#169](https://github.com/SAD-2026-UNINA-Projects/picus-G04-NotSoSAD/issues/169) (−).
* **Collegamenti:** V-16, OQ-04, C5, AB-03, R-06, US-30 ([#192](https://github.com/SAD-2026-UNINA-Projects/picus-G04-NotSoSAD/issues/192)).

## 9. Rischi architetturali

I valori di probabilità e impatto (H, M, L) sono una **Proposta** da validare con il gruppo.

| ID | Rischio | Probabilità | Impatto | Mitigazione | Collegamenti |
| --- | --- | --- | --- | --- | --- |
| R-01 | Fuga di dati tra OPT | M | H | Repository con `organizationId` obbligatorio (K6), un test per riga della matrice di autorizzazione | [QS-01](../quality-scenarios/QS-01-isolamento-dati.md), AB-01, K6 |
| R-02 | Dati identificativi nel testo libero (limite dichiarato: nomi e indirizzi non sono riconoscibili in modo affidabile) | M | H | Regola di dominio sul codice fiscale con test di blocco; limite dichiarato nella scheda | [QS-03](../quality-scenarios/QS-03-assenza-dati-assistiti.md), V-07 |
| R-03 | Cambio del modello per C7 e C8 | M | M | Confini di modulo, stati di `requests` isolati nel dominio; nessun appuntamento nel modello dell'MVP | AB-11, OQ-17, OQ-19 |
| R-04 | Singolo punto di guasto (un'unica JVM) | L | M | Accettato per l'MVP con demo locale (K4, K7); backup e monitoraggio quando entra la rendicontazione | [QS-07](../quality-scenarios/QS-07-disponibilita.md), K4, AB-04 |
| R-05 | Dati personali degli operatori nella scheda | M | H | Controllo degli accessi per scheda, conservazione da definire (OQ-16); fuori dall'MVP (K8) | V-14, OQ-06, OQ-16, [QS-04](../quality-scenarios/QS-04-protezione-dati-operatori.md) |
| R-06 | Notifica non vista entro la scadenza | M | H | Notifica persistente fino alla lettura, evidenza al login, elenco dei non lettori (OQ-13) | K9, [QS-09](../quality-scenarios/QS-09-prova-di-lettura.md), OQ-04 |
| R-07 | Erosione del monolite modulare | M | M | Dependency rules, verifica automatica e revisione del codice | Vedi [07-architecture-backlog.md](07-architecture-backlog.md) §3 |

## 10. Driver proposti per l'iterazione Rendicontazione

Per EPIC-06 si riprendono QS-04 per la riservatezza delle schede, QS-06 per la concorrenza alla scadenza e QS-07 per disponibilità e ripristino. QS-01 e QS-03 vincolano l'isolamento tra OPT e l'uso dei soli conteggi per gli assistiti. QS-09 riguarda i solleciti se l'iterazione include US-18. [ADR-011](../adr/ADR-011-confine-reporting-e-ciclo-trimestrale.md) collega questi scenari al confine del modulo, alle verifiche e alle decisioni ancora da confermare in [#143](https://github.com/SAD-2026-UNINA-Projects/picus-G04-NotSoSAD/issues/143).
