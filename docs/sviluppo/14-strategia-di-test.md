# Strategia di test

> **Versione 0.2 del 01/12/2026** · Stato: **proposta, da validare con il gruppo** · Ambito: [S2-12 / #41](https://github.com/SAD-2026-UNINA-Projects/picus-G04-NotSoSAD/issues/41). Fonti: [pom.xml](../../pom.xml), [build.yml](../../.github/workflows/build.yml), [persistence-spike.yml](../../.github/workflows/persistence-spike.yml), [ADR-008](../adr/ADR-008-stack-tecnologico.md), [ADR-002](../adr/ADR-002-spring-mvc-thymeleaf.md), [ADR-004](../adr/ADR-004-strategia-di-persistenza.md), [ADR-005](../adr/ADR-005-approccio-di-autenticazione.md), [03-module-view](../architecture/03-module-view.md), [10-verifica-end-to-end-mvp](10-verifica-end-to-end-mvp.md).

> **Aggiornamento del 09/12/2026 (#158):** documentata la configurazione dei profili Spring nei test ordinari (`spring.profiles.active=demo` con seed massivi spenti in `src/test/resources/config/application-demo.properties`) e le nuove prove di contesto senza profilo `demo` (`src/test/java/picus/shell/web/NoDemoProfileContextTests.java` e `src/test/java/picus/identity/infrastructure/BootstrapAdminFlowTests.java`). I conteggi della tabella sottostante restano riferiti alla baseline `4cb0677` del 01/12/2026.

Questa guida dice quali test esistono, con quali strumenti, che cosa verificano e come si lanciano. I conteggi sono stati ricavati dal codice e da `mvn verify` il 01/12/2026 su `main` al commit `4cb0677`. Cambiano quando cambiano i test.

## Piramide

| Livello | Strumenti | Che cosa verifica | Classi (eseguite) | Casi di test | Esecuzione |
| --- | --- | --- | --- | --- | --- |
| 1. Unitari | JUnit 5, AssertJ, Mockito | Regole del dominio, logica degli application service e classi isolate, senza avviare l'applicazione | 50 | 377 | `mvn verify` |
| 2. Web e sicurezza | MockMvc, `spring-security-test`, HtmlUnit (4.11.1) con `MockMvcWebClientBuilder`, `@WebMvcTest` e `@SpringBootTest` | Pagine, form, ruoli, isolamento tra OPT, flusso HTTP, esecuzione DOM + JS di `static/js/elenchi.js` | 36 (+1 dal 10/12) | 366 (+4 dal 10/12) | `mvn verify` |
| 3. Integrazione Spring | `@SpringBootTest` senza MockMvc, H2 in memoria | Repository JPA, transazioni, concorrenza, avvio del contesto | 24 | 81 | `mvn verify` |
| 4. Architettura | ArchUnit 1.4.1 con JUnit 5 | Dependency rules tra moduli e livelli, contratti `api` | 3 | 31 | `mvn verify` |
| 5. Persistenza su due database | Failsafe con il profilo `persistence-spike`, H2 e PostgreSQL | Stessi risultati su H2 e PostgreSQL: schema, commit, rollback, conflitti, FIFO | 3 (`*IT`) | 16 | `mvn -Ppersistence-spike verify`, non nel `verify` ordinario |
| 6. Copertura | JaCoCo 0.8.12 | Soglie sul bundle: linee 85%, rami 70% | misura, non un test | misurato: linee 94,52%, rami 79,65% | controllo in `verify` |
| 7. Verifica end-to-end manuale | browser e copione | Flusso MVP con login reale | copione | — | [10-verifica-end-to-end-mvp](10-verifica-end-to-end-mvp.md) |

I casi di test dei livelli 1–4 sono 855 in totale, eseguiti da surefire in 113 classi (le classi annidate contano con la classe che le contiene), senza test saltati. Il numero di casi include le ripetizioni dei test parametrizzati (per esempio 87 casi in `RoleAccessMatrixTests`). Una classe è al livello 2 se usa `@WebMvcTest` o `@AutoConfigureMockMvc`, al livello 3 se avvia `@SpringBootTest` senza MockMvc, al livello 4 se sta in `picus.architecture`, al livello 1 negli altri casi. Sull'esito vedi [Lacune note](#lacune-note-e-priorità): un test è instabile.

File per livello (conteggio con ricerca testuale su `src/test/java`, escluso il package `archfixture`, che contiene fixture e non viene eseguito come test):

- 120 file in totale;
- 114 file con metodi di test diretti, di cui 2 sono classi base astratte (`AbstractFifoContract`, `AbstractPersistenceSpike`) che non vengono eseguite da sole;
- 1 classe che eredita i test (`FifoPersistenceTests`, 6 casi dalla base `AbstractFifoContract`);
- 3 classi `*IT`, nel livello 5;
- 2 classi di supporto senza test (`ModuleRules`, `PostgresSpikeDatabase`).

## 1. Test unitari

**Strumenti.** JUnit 5 per la struttura, AssertJ per le asserzioni, Mockito per sostituire repository e API degli altri moduli (`@ExtendWith(MockitoExtension.class)`).

**Cosa verificano.** Le invarianti e le transizioni del dominio (`ServiceRequest`, `UserAccount`, `OfferedMeasure`), e la logica degli application service con i repository mockati.

**Esempi reali.**

- `picus/requests/domain/ServiceRequestTests.java`: 10 casi sulle transizioni di stato della richiesta.
- `picus/identity/domain/UserAccountTests.java`: 11 casi sulle regole dell'account.
- `picus/identity/application/PasswordServiceTests.java`: 6 casi sulla regola della nuova password (ADR-005).
- `picus/requests/application/RequestServiceTests.java`: 22 casi con `@Mock` su `ServiceRequestRepository`, `IdentityQueryService`, `ProviderQueryService` e `CatalogQueryService`.

**Esecuzione.** `mvn verify` esegue tutti i livelli. Per una classe sola: `mvn -Dtest=ServiceRequestTests test`.

## 2. Test web e sicurezza

**Strumenti.** MockMvc, `spring-security-test` (utenti e post-processor di sicurezza, token CSRF), HtmlUnit (4.11.1, gestito dal parent Spring Boot, licenza Apache 2.0) collegato a MockMvc tramite `MockMvcWebClientBuilder` per eseguire JavaScript sul DOM senza avviare un browser esterno, `@WebMvcTest` per un solo controller (con `@Import` della configurazione di sicurezza quando serve), e `@SpringBootTest` con `@AutoConfigureMockMvc` per i flussi completi con H2.

**Cosa verificano.** La matrice ruolo-funzione (quale ruolo può aprire quale area), il rimando al cambio password obbligatorio, la risposta 404 uniforme per una pratica di un'altra OPT (QS-01), i form con i limiti dichiarati (QS-03) e i flussi di login, reset e cambio password.

**Esempi reali.**

* `picus/identity/infrastructure/RoleAccessMatrixTests.java`: 87 casi, matrice ruolo-area con test parametrizzati. È la fonte della [matrice ruolo-funzione](05-matrice-ruolo-funzione.md).
* `picus/requests/web/RequestFlowTests.java`: 56 casi. Due OPT diverse non vedono le pratiche l'una dell'altra; i 404 sono uniformi.
* `picus/identity/infrastructure/PasswordResetFlowTests.java`: 7 casi, reset completo dalla pagina di login.
* `picus/shell/web/HomeControllerTests.java`: `@WebMvcTest` con 3 casi (rimando alla propria area e login richiesto).
* `picus/providers/web/OfferedMeasureControllerTests.java`: `@WebMvcTest` con 15 casi.
- `picus/shell/web/ElenchiJsRegressionTests.java`: 4 casi con HtmlUnit (`MockMvcWebClientBuilder`) che eseguono `static/js/elenchi.js` sulle pagine renderizzate dal server: esclusione delle colonne d'azione (`data-action-col`, incluso il caso in cui la colonna Azioni contiene soli link senza form/pulsanti), ricerca con spazi multipli, ordinamento alfabetico italiano (`localeCompare('it')`), ritorno del focus al campo di ricerca quando Azzera filtri scompare e annullamento del `keydown` cancellabile con `key: 'Enter'` sul campo di ricerca.

**Esecuzione.** Inclusi in `mvn verify`. Per una classe: `mvn -Dtest=RequestFlowTests test`.

## 3. Test di integrazione Spring

**Strumenti.** `@SpringBootTest` con H2 in memoria, senza MockMvc. Molte classi usano un nome di database dedicato nelle proprietà (`spring.datasource.url`), per evitare che i contesti condividano i dati.

**Cosa verificano.** Mapping JPA e repository reali, persistenza di collezioni e UUID, rollback di transazioni, conflitti ottimistici e concorrenza sulla proposta e sull'esito.

**Profili Spring nei test (`#158`).**

- **Test ordinari (profilo `demo` con seed massivi disattivati):** `src/test/resources/config/application.properties` imposta `spring.profiles.active=demo` (così i test di flusso e integrazione dispongono degli account di prova `operatore-banco`, `operatore-opt`, ecc. e di `DemoSmtpServer`), mentre `src/test/resources/config/application-demo.properties` imposta a `false` i flag dei seed di dati (`picus.demo.requests`, `picus.demo.offered-measures`, `picus.demo.many-opts`, `picus.demo.many-requests`, `picus.demo.many-communications`, `picus.demo.reporting`) per mantenere deterministico il database iniziale. I test dedicati ai singoli seed li riattivano localmente con `@ActiveProfiles("demo")` e `@SpringBootTest(properties = ...)`.
- **Controlli di avvio senza profilo `demo`:** `src/test/java/picus/shell/web/NoDemoProfileContextTests.java` forza `@ActiveProfiles("default")` (disattivando il profilo `demo` imposto da `src/test/resources/config/application.properties`) e verifica l'assenza di tutti i bean `Demo*` e `DemoMailbox`, l'assenza di account fittizi su database nuovo, il caricamento delle sole 12 misure di catalogo (`CatalogMeasuresInitializer`) e l'assenza della rotta `/demo/mail`. `src/test/java/picus/identity/infrastructure/BootstrapAdminFlowTests.java` (anch'esso con `@ActiveProfiles("default")`) verifica l'intero flusso del primo `AMMINISTRATORE_ACCOUNT` (creazione da proprietà esterne, login, cambio password obbligatorio e idempotenza al riavvio).

**Esempi reali.**

- `picus/providers/infrastructure/JpaOfferedMeasureRepositoryTests.java`: 7 casi sul repository JPA.
- `picus/requests/infrastructure/FifoPersistenceTests.java`: 6 casi di coda FIFO su H2. Eredita il contratto condiviso con PostgreSQL (vedi livello 5).
- `picus/requests/infrastructure/ProposalConcurrencyTests.java`: 2 casi di concorrenza sulle proposte.
- `src/test/java/picus/shell/web/NoDemoProfileContextTests.java`: verifica completa dell'avvio senza profilo `demo`.
- `src/test/java/picus/identity/infrastructure/BootstrapAdminFlowTests.java`: verifica del bootstrap del primo `AMMINISTRATORE_ACCOUNT` fuori dal profilo `demo`.
- `picus/PicusApplicationTests.java`: avvio del contesto.

**Esecuzione.** Incluso in `mvn verify`.

## 4. Test di architettura

**Strumenti.** ArchUnit 1.4.1 (`archunit-junit5`), che legge il bytecode e verifica le regole di [03-module-view §3](../architecture/03-module-view.md).

**Cosa verificano.**

- `ModuleRulesTests` (9 casi): ogni regola di dipendenza funziona su codice corretto (`archfixture/good`) e fallisce su codice che la viola (`archfixture/bad`). Senza questo test, una regola potrebbe passare senza verificare nulla.
- `ProductionArchitectureTests` (9 casi): il codice di produzione del package `picus` rispetta le dependency rules.
- `ApiContractsTests` (13 casi): i package `api` contengono solo contratti, e i tipi `api` non espongono dati identificativi degli assistiti (QS-03).

**Esecuzione.** Incluso in `mvn verify`. Una violazione fa fallire la build con il nome della regola.

## 5. Persistenza su H2 e PostgreSQL (profilo `persistence-spike`)

**Strumenti.** Failsafe (`maven-failsafe-plugin`) con i test `*IT`, attivati solo dal profilo Maven `persistence-spike`. Il driver PostgreSQL è in scope `test` solo in quel profilo.

**Cosa verificano.** Lo schema generato contiene le tredici tabelle controllate da `AbstractPersistenceSpike` (`user_accounts`, `password_reset_tokens`, `providers`, `provider_measures`, `service_requests`, `request_proposals`, `request_outcome_notifications`, `request_outcome_seen`, `section_one_reports`, `section_one_entries`, `operator_quarterly_sheets`, `operator_quarterly_sheet_categories`, `operator_quarterly_sheet_network_nodes`); le altre (per esempio quelle di `communications`, `catalog_measures`, `organizations`, `operator_profiles`, `offered_measures`) non sono verificate esplicitamente, e delle tabelle di `reporting` si controlla solo l'esistenza; i dati committati si leggono da un'altra sessione; un grafo con rollback non lascia tracce; un conflitto ottimistico non sovrascrive la proposta vincente; la coda FIFO e i lock si comportano allo stesso modo su H2 e su PostgreSQL. Sono le prove dello spike S2-14 (#43), descritte in [11-spike-persistenza](../architecture/11-spike-persistenza.md).

**Classi.**

- `picus/spike/persistence/H2PersistenceSpikeIT.java`: 5 casi ereditati da `AbstractPersistenceSpike`, su H2.
- `picus/spike/persistence/PostgresPersistenceSpikeIT.java`: 5 casi ereditati, su PostgreSQL.
- `picus/requests/infrastructure/PostgresFifoIT.java`: 6 casi ereditati da `AbstractFifoContract`, su PostgreSQL.

I conteggi sono nel codice sorgente: in questa verifica il profilo non è stato eseguito, perché richiede un PostgreSQL locale.

**Come si lancia.**

- Verifica completa con il wrapper: `python3 tools/spike/run_persistence_spike.py --psql <percorso-di-psql> --admin-user postgres`. Lo script crea un ruolo e un database temporanei, esegue `mvn -Ppersistence-spike clean verify` e cancella ciò che ha creato (vedi [11-spike-persistenza](../architecture/11-spike-persistenza.md)).
- Solo Maven: `mvn -Ppersistence-spike verify`, con le variabili `SPIKE_DISPOSABLE_DATABASE=true`, `SPIKE_JDBC_URL` (deve essere `jdbc:postgresql://localhost:<porta>/picus_spike_<nome>`), `SPIKE_DB_USER` e `SPIKE_DB_PASSWORD`. Senza queste variabili `PostgresSpikeDatabase` rifiuta di avviare i test PostgreSQL.

**In CI.** Il job `persistence-spike` del workflow [persistence-spike.yml](../../.github/workflows/persistence-spike.yml) avvia PostgreSQL 18.7 come servizio e lancia lo script con `--integration-only` (issue #155), eseguendo solo i test Failsafe `*IT` senza duplicare i test Surefire e JaCoCo già coperti in parallelo da [build.yml](../../.github/workflows/build.yml). Il workflow parte su una PR solo quando cambia un file legato alla persistenza (`pom.xml`, `src/main/java/picus/*/domain/**`, `src/main/java/picus/*/infrastructure/**`, `src/main/resources/application*`, `src/main/resources/db/**`, `src/main/resources/geo/*.csv`, `src/test/java/picus/spike/**`, `src/test/java/**/*IT.java`, `AbstractFifoContract.java`, `tools/spike/**` o il workflow stesso), oltre che a mano con `workflow_dispatch`. Entrambi i workflow usano `concurrency` con cancellazione delle run obsolete sulle PR; il riepilogo delle prove viene conservato come artifact.

## 6. Copertura (JaCoCo)

**Configurazione.** In [pom.xml](../../pom.xml): `prepare-agent` nella fase di test, `report` e `check` nella fase `verify`. La regola `check` è sul bundle, non per classe:

- linee: copertura minima 0,85;
- rami: copertura minima 0,70.

**Misura del 01/12/2026** (`target/site/jacoco/jacoco.csv`): linee 94,52% (4911 coperte su 5196), rami 79,65% (1726 su 2167). Le soglie sono superate. Il report HTML è in `target/site/jacoco/index.html`.

**Esecuzione.** `mvn verify`. Il report si apre dal browser; il controllo fallisce la build se una soglia non è raggiunta.

## 7. Verifica end-to-end manuale

Il flusso MVP (richiesta, proposta, esito, con login reale e due OPT) è descritto in [10-verifica-end-to-end-mvp](10-verifica-end-to-end-mvp.md): evidenze automatiche, copione manuale e limiti aperti. Non è un test automatico e non è in CI. La prova nel browser del 15/11/2026 è registrata in [S2-evidenze-demo-2026-11-15](../reviews/S2-evidenze-demo-2026-11-15.md).

## Regole

- **CI su ogni PR.** `mvn verify` gira su ogni `push` verso `main` e su ogni `pull_request` ([build.yml](../../.github/workflows/build.yml)), con Java 21 Temurin. Questa regola è già in CI.
- **Nessun test disattivato.** Nel codice non ci sono `@Disabled` né `@Ignore` (verificato il 01/12/2026). È una regola di **proposta**: [CONTRIBUTING.md](../../CONTRIBUTING.md) chiede solo che i test siano aggiunti o aggiornati "where appropriate".
- **Ogni bug corretto ha un test.** È una regola di **proposta**: la Definition of Done del progetto richiede test automatici "where appropriate", senza imporre un test per ogni bug. Il test deve fallire prima della correzione.
- **Isolamento del profilo `demo` nei test.** I test ordinari girano con `spring.profiles.active=demo` e seed massivi spenti in `src/test/resources/config/application-demo.properties`; ogni test che verifica il comportamento di produzione o bootstrap su database vuoto deve disattivare esplicitamente `demo` con `@ActiveProfiles("default")`.
- **Il profilo `persistence-spike` non entra nel `verify` ordinario.** Il comando di default non richiede PostgreSQL, e i test `*IT` non vengono eseguiti senza il profilo.

## Lacune note e priorità

Rilevate il 01/12/2026 su `main` al commit `4cb0677`. Priorità e obiettivi sono una **proposta**.

| Priorità | Lacuna | Tipo di test | Prima prova utile |
| --- | --- | --- | --- |
| 1 | `JpaCommunicationAttachmentRepositoryTests` è instabile: l'ordine atteso non è garantito quando `uploadedAt` coincide. In locale è fallito in 2 esecuzioni complete su 3 | Integrazione | Timestamp identici e UUID fissi (correzione proposta nella [PR #189](https://github.com/SAD-2026-UNINA-Projects/picus-G04-NotSoSAD/pull/189)) |
| 2 | Copertura parziale di `static/js`: dal 10/12/2026 `static/js/elenchi.js` è verificato in CI tramite HtmlUnit (`ElenchiJsRegressionTests`, #267), mentre gli altri script e le verifiche in browser reale non girano ancora in `mvn verify` | HtmlUnit (in `verify`) + Playwright (suite dedicata, PR #261) | Restano affidati a Playwright in browser reale: layout responsive a 390 px, finestre modali `HTMLDialogElement.showModal()` (`confirm.js`, `pannello.js`), editor rich-text (`editor.js`), mappa SVG (`mappa-candidati.js`) e invio con `Invio` su form valido in browser reale |
| 3 | Nessuno strumento di carico per [QS-06](../quality-scenarios/QS-06-carico-trimestrale.md) | Carico | Invio contemporaneo delle schede alla scadenza |
| 4 | `OptSectionOneController`: 25 rami su 42 non coperti | Web con MockMvc | Valori negativi o non numerici, doppio invio, conflitto di versione |
| 5 | `AccountCsvImportService`: 37 rami su 116 non coperti | Unitari | Righe incomplete, duplicati, intestazione errata |
| 6 | [QS-05](../quality-scenarios/QS-05-usabilita-mobile.md) richiede prove con utenti, non automatizzate | Manuale | Richiesta da smartphone entro le soglie dello scenario |

Le soglie JaCoCo restano 85% e 70%. Per le priorità 4 e 5 l'obiettivo proposto è almeno il 75% dei rami nelle due classi, partendo dai casi di errore.

**Rinviato:** le prove su PostgreSQL del comportamento di `communications` e `reporting` (livello 5) si aggiungeranno quando il progetto userà effettivamente PostgreSQL. Fino ad allora il job `persistence-spike` non viene ampliato, per non consumare i minuti di GitHub Actions.

## Comandi

| Obiettivo | Comando |
| --- | --- |
| Tutti i livelli 1–4, copertura e controllo JaCoCo | `mvn verify` |
| Una classe di test | `mvn -Dtest=RequestFlowTests test` |
| Più classi | `mvn -Dtest=ServiceRequestTests,RequestNoteTests test` |
| Test `*IT` su H2 e PostgreSQL (suite completa + spike) | `python3 tools/spike/run_persistence_spike.py --psql <percorso-di-psql> --admin-user postgres` |
| Solo test `*IT` su H2 e PostgreSQL (modalità CI) | `python3 tools/spike/run_persistence_spike.py --integration-only --psql <percorso-di-psql> --admin-user postgres` |
| Flusso MVP a mano | [10-verifica-end-to-end-mvp](10-verifica-end-to-end-mvp.md) |