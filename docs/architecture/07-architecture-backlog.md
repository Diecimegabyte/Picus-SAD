# Architecture backlog

> **Versione 0.4 del 24/11/2026** · Stato: **bozza da validare con il gruppo** · Fonti: slide ADD della docente (decisioni e lavoro architetturale aperto), [06-open-questions-log.md](../requirements/06-open-questions-log.md), [01-driver-architetturali.md](01-driver-architetturali.md), [03-module-view.md](03-module-view.md).

> **Revisione del 24 novembre 2026 (v0.4):** AB-10 aggiornata con la decisione del PO sugli operatori di tipo 3 (risposta dall'account dell'OPT di appartenenza), implementata in US-06.
>
> **Revisione del 14 novembre 2026:** AB-01 aggiornata dopo US-02 (utenti a database, due OPT). Aggiunta AB-14 (blocklist delle password, rimandata).

> **Revisione del 13 novembre 2026 (v0.3):** AB-01 precisata con l'isolamento nei repository (K6); AB-03 chiusa (notifiche solo interne, K9); AB-04 con baseline demo locale (K7); AB-08 con la proposta `ddl-auto` poi Flyway (K5). Decisioni del PO del 13/11, da validare con il gruppo. Dettagli in [01-driver-architetturali.md](01-driver-architetturali.md) §8. Le sigle K*n* sono le decisioni descritte in [01-driver-architetturali.md §8](01-driver-architetturali.md).

L'architecture backlog raccoglie i rischi non risolti e le decisioni da prendere nelle iterazioni successive. Le cinque voci "Open architecture work" sono dalle slide (**Fonte**). Priorità, collegamenti e ipotesi sono una **Proposta**. Una voce si chiude con una ADR o con una decisione registrata qui.

## 1. Lavoro architetturale aperto (dalle slide)

| ID | Voce | Perché è aperta | Collegamenti | Ipotesi (Proposta) | Quando |
| --- | --- | --- | --- | --- | --- |
| AB-01 | Regole di autorizzazione dettagliate | [ADR-005](../adr/ADR-005-approccio-di-autenticazione.md) fissa l'approccio (Spring Security, quattro ruoli) ma non la matrice completa ruolo per funzione né il filtro per organizzazione su ogni consultazione | US-03, QS-01, QS-02, QS-04 | Matrice ruolo-funzione scritta insieme all'implementazione di US-03, con un test per ogni riga. Il filtro per organizzazione è imposto dalle interfacce di repository con `organizationId` obbligatorio (K6, decisione del PO del 13/11, da validare con il gruppo). **US-03 in corso:** le aree sono protette per ruolo; la [matrice ruolo-funzione](../sviluppo/05-matrice-ruolo-funzione.md) è verificata da `RoleAccessMatrixTests`. La prova HTTP di isolamento con due OPT è in `RequestFlowTests`, con 404 uniforme per pratica assente o di altra OPT e test per ogni funzione. Verifica tecnica completata; resta la validazione della matrice da parte del gruppo. Con US-02 (14/11) gli utenti sono a database con `organizationId` e i dati di prova hanno due OPT diverse. Resta US-03: regole per ruolo e test di isolamento | Sprint S2 |
| AB-02 | Perimetro dell'audit trail | Il log di sicurezza di QS-01 è richiesto. Non è deciso cosa si registra oltre ai tentativi negati: cambi di stato, scelte del Banco (OQ-03), letture (QS-09) | QS-01, QS-09, OQ-03, OQ-16 | Nell'MVP: tentativi negati e transizioni di stato, senza il contenuto della nota. Il resto con le comunicazioni | Sprint S2 e S3 |
| AB-03 | Integrazione delle notifiche | **Chiusa il 13/11** (Proposta, decisione del PO del 13/11, da validare con il gruppo): canale solo interno alla Web App (area notifiche, non letti, evidenza al login), nessun SMS, email o push (K9) | US-11, US-12, US-14, OQ-04, C5 | Messaggi salvati nel database e mostrati nella Web App. Per US-11, [ADR-006](../adr/ADR-006-notifiche-esito-in-requests.md) propone notifiche di esito possedute da `requests`, nuove/vista per account e salvataggio atomico con la pratica; nessun modulo comunicazioni aggiunto. Implementazione e verifiche nella [guida US-11](../sviluppo/09-us-11-stato-notifiche.md). Comunicazioni generali e prova di lettura US-14/QS-09 restano separate; validazione del gruppo ancora necessaria | Chiusa il 13/11 |
| AB-04 | Ambiente di deployment | Le slide non dicono dove gira `picus.jar` né il database. Non sono decisi hosting, ambienti, backup, certificati e server SMTP. Il server SMTP serve al reset della password (US-02, [ADR-005](../adr/ADR-005-approccio-di-autenticazione.md)): finché non c'è, il link di reset finisce nel log dell'applicazione. Baseline: demo locale con H2 (K7, decisione del PO del 13/11, da validare con il gruppo) | QS-07, [05-deployment-view.md](05-deployment-view.md) | Produzione rimandata. Decidere con il committente e con la docente prima del primo rilascio reale | Trigger: primo rilascio reale |
| AB-05 | Ipotesi di performance | Volumi e orari reali sono sconosciuti: utenti contemporanei, orario di servizio, fermo tollerato (C9, PDF 01 §7) | QS-06, QS-07, OQ-20 | Usare le soglie dei QS come ipotesi e verificarle quando esisterà software da misurare | Con il primo carico reale |

## 2. Altre decisioni aperte di questa baseline (Proposta)

| ID | Voce | Perché è aperta | Collegamenti |
| --- | --- | --- | --- |
| AB-06 | DBMS specifico | **Chiusa l'11/11** (Proposta, decisione del PO dell'11/11, da confermare nella sessione di validazione del gruppo): [ADR-004](../adr/ADR-004-strategia-di-persistenza.md) fissa H2 in memoria per sviluppo e test e PostgreSQL per la produzione | QS-07, AB-04 |
| AB-07 | Verifica automatica delle dependency rules | **In corso** (issue #44): i test ArchUnit entrano nella base tecnica. Le cinque regole non sono verificate dal compilatore. La regola anti-ciclo (regola 6, Proposta) è verificata da `ModuleRules.modulesAreFreeOfCycles` (S2-10/#39) | [03-module-view.md](03-module-view.md) |
| AB-08 | Gestione di schema e dati di prova | **Decisione proposta esplicitata in S2-11/#40, da validare:** [ADR-004](../adr/ADR-004-strategia-di-persistenza.md) descrive proprietà logica delle tabelle, create-drop/seed demo e passaggio a migrazioni Flyway al primo deploy reale (K5). Restano da eseguire inventario della versione, confronto di eventuali dati esistenti, migrazioni e prove PostgreSQL/backup/ripristino; la scelta documentata non chiude l’attivazione | MVP, US-04, US-05 |
| AB-09 | Formato dell'identificativo di pratica | L'UUID basta tecnicamente, ma per l'OPT e il Banco può servire un codice leggibile (US-07 criterio 3) | US-07 |
| AB-10 | Canale di risposta degli operatori di tipo 3 | Ipotesi, decisione del PO del 24/11/2026 da validare con il committente: la risposta arriva dall'account dell'OPT di appartenenza (tipo `OPERATORE_OPT`, nessun account per il singolo operatore). Il Banco non registra la risposta del tipo 3. Implementata in US-06, guida [21-us-06-profilazione-operatori.md](../sviluppo/21-us-06-profilazione-operatori.md) | US-09, US-06, OQ-01 |
| AB-11 | Effetto di C7 e C8 sul modello | Se il committente conferma appuntamenti o altri stati, cambiano `ServiceRequest` e `RequestStatus` | C7, C8, OQ-17, OQ-19 |
| AB-12 | Transizioni di stato e scelte intermedie | **Fatto (US-09, issue #13), integrato in main il 15/11 (PR #67, #68, #69):** `RequestProposal` con UUID per tentativo, date ed esito persistiti in `requests`; risposte solo sulla proposta aperta, storico riservato al Banco e controllo di concorrenza. Il Banco può riproporre la pratica a un candidato che l'ha già rifiutata: nasce un nuovo tentativo e le risposte al vecchio vengono respinte (decisione del PO del 15/11, validata da Matteo e Suman il 16/11: l'erogatore può tornare disponibile nei giorni interessati, anche per accordi presi fuori da PICUS; test `repeatedProviderGetsDistinctAttemptsAndOldResponsesAreRejected`). Dettagli in [07-us-09-proposte-e-storico.md](../sviluppo/07-us-09-proposte-e-storico.md). Fuori dal perimetro: ordine suggerito (US-08a/US-08b), risposta diretta del candidato, appuntamenti (OQ-17) | US-09, OQ-11 |
| AB-13 | Attivazione dei moduli rimandati | Le notifiche di esito di US-11 restano in `requests` ([ADR-006](../adr/ADR-006-notifiche-esito-in-requests.md)). `communications` include gruppi (US-24), pubblicazione e promemoria (US-12) e allegati (US-13) secondo [ADR-009](../adr/ADR-009-modulo-communications-per-i-gruppi-di-destinatari.md) e [ADR-010](../adr/ADR-010-struttura-del-modulo-communications.md). La conferma di lettura dei destinatari e lo stato di lettura consultabile dal Banco (US-14) sono implementati in `communications` ([PR #150](https://github.com/SAD-2026-UNINA-Projects/picus-G04-NotSoSAD/pull/150)). **Aggiornamento 24/11 (EPIC-06).** [ADR-011](../adr/ADR-011-confine-reporting-e-ciclo-trimestrale.md) propone il confine di `reporting`. Le conferme restano aperte in [#143](https://github.com/SAD-2026-UNINA-Projects/picus-G04-NotSoSAD/issues/143). Gli appuntamenti rientrano solo se C7 lo richiede. | [03-module-view.md](03-module-view.md) |
| AB-14 | Blocklist delle password comuni | NIST SP 800-63B-4 (§3.1.1.2) chiede di rifiutare le password più comuni o compromesse. Rimandata dal PO il 14/11: con almeno 12 caratteri le password più comuni restano fuori quasi tutte. Va decisa la fonte della lista (piccola, come suggerisce NIST) | [ADR-005](../adr/ADR-005-approccio-di-autenticazione.md), US-02, QS-02 |

## 3. Rischi del monolite modulare

Dalle slide (**Fonte**) i rischi sono quattro. Le mitigazioni sono una **Proposta**.

| Rischio | Come si manifesterebbe in PICUS | Mitigazione proposta |
| --- | --- | --- |
| Accoppiamento nascosto tra moduli | `requests` usa direttamente una classe interna di `providers` | Dependency rules, comunicazione solo tramite API, verifica automatica (AB-07) |
| Proprietà condivisa dei dati | Un modulo legge o scrive le tabelle di un altro, ad esempio `requests` che unisce direttamente le tabelle di `catalog` | Riferimenti per identificativo, regola 5 e revisione delle query |
| Servizi troppo grandi | `RequestService` accumula tutti i casi d'uso, anche quelli di `providers` | Servizi per caso d'uso quando crescono, revisione a ogni iterazione |
| Erosione dell'architettura | Scorciatoie sotto pressione di tempo (controller che chiama il repository) | Revisione del codice sulle cinque regole, ADR aggiornate, test di architettura |

## 4. Come si usa

Ogni voce ha uno stato (Aperta, In corso, Chiusa) e si rivede a ogni Backlog Refinement. Quando una voce diventa una decisione, si scrive una ADR in [../adr/](../adr/README.md) e la voce si chiude con il rimando.

## 5. Decisioni proposte per S2-11 (15/11/2026)

[ADR-004](../adr/ADR-004-strategia-di-persistenza.md) completa la proposta su persistenza e migrazioni; [ADR-007](../adr/ADR-007-comunicazione-e-tracciamento-lettura.md) tratta comunicazione tra moduli, canali interni/esterni, import/export e futura prova di lettura. La [scheda S2-11](10-persistenza-comunicazione-e-dati.md) registra dati, OQ, quattro deliverable e matrice delle verifiche. Le decisioni restano Proposte e le evidenze di #43/#45 ancora richieste dall'issue non sono dichiarate raccolte automaticamente.

- **AB-02:** log di sicurezza e ricevute di lettura sono distinti. Il registro US-14 è un modello futuro, con contenuto/versione/destinatario/attore/data e conferme non modificabili dagli utenti; non viene implementato o dichiarato immutabile contro un amministratore del database.
- **AB-03:** K9 resta la proposta di canale interno. L'eccezione SMTP per il reset è in ADR-005; non abilita email di processo. La notifica di esito della #71 e la prova US-14/QS-09 restano separate.
- **AB-04/AB-08:** la demo H2 non fornisce durabilità dopo riavvio. Prima dei dati reali servono configurazione esterna, gestione seed, migrazioni e prove di ripristino; nessuna dipendenza Flyway viene aggiunta da questa decisione documentale.
- **AB-13:** comunicazioni generali e reporting restano rimandati; i modelli futuri di ADR-007 non attivano un sesto modulo o nuove API. Dati delle schede solo a proprietario/Banco (QS-04); conservazione ancora in OQ-16.
