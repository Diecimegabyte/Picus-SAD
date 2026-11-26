# Strategia di test

> **Versione 0.1 del 16/11/2026** · Stato: **proposta, da validare con il gruppo** · Ambito: [S2-12 / #41](https://github.com/SAD-2026-UNINA-Projects/picus-G04-NotSoSAD/issues/41). Fonti: [pom.xml](../../pom.xml), [build.yml](../../.github/workflows/build.yml), [persistence-spike.yml](../../.github/workflows/persistence-spike.yml), [ADR-008](../adr/ADR-008-stack-tecnologico.md), [ADR-002](../adr/ADR-002-spring-mvc-thymeleaf.md), [ADR-004](../adr/ADR-004-strategia-di-persistenza.md), [ADR-005](../adr/ADR-005-approccio-di-autenticazione.md), [03-module-view](../architecture/03-module-view.md), [10-verifica-end-to-end-mvp](10-verifica-end-to-end-mvp.md).

Questa guida dice quali test esistono, con quali strumenti, che cosa verificano e come si lanciano. I conteggi sono stati ricavati dal codice e da `mvn verify` il 16/11/2026 sul ramo `docs/s2-12-stack` (base `origin/main` al commit `9c56713`). Cambiano quando cambiano i test.

## Piramide

| Livello | Strumenti | Che cosa verifica | Classi (eseguite) | Casi di test | Esecuzione |
| --- | --- | --- | --- | --- | --- |
| 1. Unitari | JUnit 5, AssertJ, Mockito | Regole del dominio e logica degli application service, senza contesto Spring | 26 | 144 | `mvn verify` |
| 2. Web e sicurezza | MockMvc, `spring-security-test`, `@WebMvcTest` e `@SpringBootTest` con `@AutoConfigureMockMvc` | Pagine, form, ruoli, isolamento tra OPT, flusso HTTP | 16 | 171 | `mvn verify` |
| 3. Integrazione Spring | `@SpringBootTest` senza MockMvc, H2 in memoria | Repository JPA, transazioni, concorrenza, avvio del contesto | 11 | 48 | `mvn verify` |
| 4. Architettura | ArchUnit 1.4.1 con JUnit 5 | Dependency rules tra moduli e livelli, contratti `api` | 3 | 19 | `mvn verify` |
| 5. Persistenza su due database | Failsafe con il profilo `persistence-spike`, H2 e PostgreSQL | Stessi risultati su H2 e PostgreSQL: schema, commit, rollback, conflitti, FIFO | 3 (`*IT`) | 16 | `mvn -Ppersistence-spike verify`, non nel `verify` ordinario |
| 6. Copertura | JaCoCo 0.8.12 | Soglie sul bundle: linee 85%, rami 70% | misura, non un test | misurato: linee 95,08%, rami 80,43% | controllo in `verify` |
| 7. Verifica end-to-end manuale | browser e copione | Flusso MVP con login reale | copione | — | [10-verifica-end-to-end-mvp](10-verifica-end-to-end-mvp.md) |

I casi di test dei livelli 1–4 sono 382 in totale, eseguiti da surefire: 56 classi, nessun fallimento, nessun errore, nessun test saltato. Il numero di casi include le ripetizioni dei test parametrizzati (per esempio 30 casi in `RoleAccessMatrixTests`).

File per livello (conteggio con ricerca testuale su `src/test/java`, escluso il package `archfixture`, che contiene fixture e non viene eseguito come test):

* 63 file di test in totale;
* 57 file con metodi `@Test` diretti, di cui 2 sono classi base astratte (`AbstractFifoContract`, `AbstractPersistenceSpike`) che non vengono eseguite da sole;
* 1 classe che eredita i test (`FifoPersistenceTests`, 6 casi dalla base `AbstractFifoContract`);
* 3 classi `*IT`, nel livello 5;
* 2 classi di supporto senza test (`ModuleRules`, `PostgresSpikeDatabase`).

## 1. Test unitari

**Strumenti.** JUnit 5 per la struttura, AssertJ per le asserzioni, Mockito per sostituire repository e API degli altri moduli (`@ExtendWith(MockitoExtension.class)`).

**Cosa verificano.** Le invarianti e le transizioni del dominio (`ServiceRequest`, `UserAccount`, `OfferedMeasure`), e la logica degli application service con i repository mockati.

**Esempi reali.**

* `picus/requests/domain/ServiceRequestTests.java`: 10 casi sulle transizioni di stato della richiesta.
* `picus/identity/domain/UserAccountTests.java`: 10 casi sulle regole dell'account.
* `picus/identity/application/PasswordServiceTests.java`: 6 casi sulla regola della nuova password (ADR-005).
* `picus/requests/application/RequestServiceTests.java`: 12 casi con `@Mock` su `ServiceRequestRepository`, `IdentityQueryService`, `ProviderQueryService` e `CatalogQueryService`.

**Esecuzione.** `mvn verify` esegue tutti i livelli. Per una classe sola: `mvn -Dtest=ServiceRequestTests test`.

## 2. Test web e sicurezza

**Strumenti.** MockMvc, `spring-security-test` (utenti e post-processor di sicurezza, token CSRF), `@WebMvcTest` per un solo controller (con `@Import` della configurazione di sicurezza quando serve), e `@SpringBootTest` con `@AutoConfigureMockMvc` per i flussi completi con H2.

**Cosa verificano.** La matrice ruolo-funzione (quale ruolo può aprire quale area), il rimando al cambio password obbligatorio, la risposta 404 uniforme per una pratica di un'altra OPT (QS-01), i form con i limiti dichiarati (QS-03) e i flussi di login, reset e cambio password.

**Esempi reali.**

* `picus/identity/infrastructure/RoleAccessMatrixTests.java`: 30 casi, matrice ruolo-area con test parametrizzati. È la fonte della [matrice ruolo-funzione](05-matrice-ruolo-funzione.md).
* `picus/requests/web/RequestFlowTests.java`: 54 casi. Due OPT diverse non vedono le pratiche l'una dell'altra; i 404 sono uniformi.
* `picus/identity/infrastructure/PasswordResetFlowTests.java`: 5 casi, reset completo dalla pagina di login.
* `picus/shell/web/HomeControllerTests.java`: `@WebMvcTest` con 2 casi (pagina iniziale e login richiesto).
* `picus/providers/web/OfferedMeasureControllerTests.java`: `@WebMvcTest` con 10 casi.

**Esecuzione.** Inclusi in `mvn verify`. Per una classe: `mvn -Dtest=RequestFlowTests test`.

## 3. Test di integrazione Spring

**Strumenti.** `@SpringBootTest` con H2 in memoria, senza MockMvc. Molte classi usano un nome di database dedicato nelle proprietà (`spring.datasource.url`), per evitare che i contesti condividano i dati.

**Cosa verificano.** Mapping JPA e repository reali, persistenza di collezioni e UUID, rollback di transazioni, conflitti ottimistici e concorrenza sulla proposta e sull'esito.

**Esempi reali.**

* `picus/providers/infrastructure/JpaOfferedMeasureRepositoryTests.java`: 7 casi sul repository JPA.
* `picus/requests/infrastructure/FifoPersistenceTests.java`: 6 casi di coda FIFO su H2. Eredita il contratto condiviso con PostgreSQL (vedi livello 5).
* `picus/requests/infrastructure/ProposalConcurrencyTests.java`: 2 casi di concorrenza sulle proposte.
* `picus/PicusApplicationTests.java`: avvio del contesto.

**Esecuzione.** Incluso in `mvn verify`.

## 4. Test di architettura

**Strumenti.** ArchUnit 1.4.1 (`archunit-junit5`), che legge il bytecode e verifica le regole di [03-module-view §3](../architecture/03-module-view.md).

**Cosa verificano.**

* `ModuleRulesTests` (8 casi): ogni regola di dipendenza funziona su codice corretto (`archfixture/good`) e fallisce su codice che la viola (`archfixture/bad`). Senza questo test, una regola potrebbe passare senza verificare nulla.
* `ProductionArchitectureTests` (3 casi): il codice di produzione del package `picus` rispetta le dependency rules.
* `ApiContractsTests` (8 casi): i package `api` contengono solo contratti, e i tipi `api` non espongono dati identificativi degli assistiti (QS-03).

**Esecuzione.** Incluso in `mvn verify`. Una violazione fa fallire la build con il nome della regola.

## 5. Persistenza su H2 e PostgreSQL (profilo `persistence-spike`)

**Strumenti.** Failsafe (`maven-failsafe-plugin`) con i test `*IT`, attivati solo dal profilo Maven `persistence-spike`. Il driver PostgreSQL è in scope `test` solo in quel profilo.

**Cosa verificano.** Lo schema generato contiene le otto tabelle della baseline controllate da `AbstractPersistenceSpike` (`user_accounts`, `password_reset_tokens`, `providers`, `provider_measures`, `service_requests`, `request_proposals`, `request_outcome_notifications`, `request_outcome_seen`); le tabelle aggiunte dopo lo spike (per esempio `catalog_measures`, `organizations`, `operator_profiles`, `offered_measures`) non sono verificate esplicitamente, e la loro aggiunta al controllo è un follow-up; i dati committati si leggono da un'altra sessione; un grafo con rollback non lascia tracce; un conflitto ottimistico non sovrascrive la proposta vincente; la coda FIFO e i lock si comportano allo stesso modo su H2 e su PostgreSQL. Sono le prove dello spike S2-14 (#43), descritte in [11-spike-persistenza](../architecture/11-spike-persistenza.md).

**Classi.**

* `picus/spike/persistence/H2PersistenceSpikeIT.java`: 5 casi ereditati da `AbstractPersistenceSpike`, su H2.
* `picus/spike/persistence/PostgresPersistenceSpikeIT.java`: 5 casi ereditati, su PostgreSQL.
* `picus/requests/infrastructure/PostgresFifoIT.java`: 6 casi ereditati da `AbstractFifoContract`, su PostgreSQL.

I conteggi sono nel codice sorgente: in questa verifica il profilo non è stato eseguito, perché richiede un PostgreSQL locale.

**Come si lancia.**

* Verifica completa con il wrapper: `python3 tools/spike/run_persistence_spike.py --psql <percorso-di-psql> --admin-user postgres`. Lo script crea un ruolo e un database temporanei, esegue `mvn -Ppersistence-spike clean verify` e cancella ciò che ha creato (vedi [11-spike-persistenza](../architecture/11-spike-persistenza.md)).
* Solo Maven: `mvn -Ppersistence-spike verify`, con le variabili `SPIKE_DISPOSABLE_DATABASE=true`, `SPIKE_JDBC_URL` (deve essere `jdbc:postgresql://localhost:<porta>/picus_spike_<nome>`), `SPIKE_DB_USER` e `SPIKE_DB_PASSWORD`. Senza queste variabili `PostgresSpikeDatabase` rifiuta di avviare i test PostgreSQL.

**In CI.** Il job `persistence-spike` del workflow [persistence-spike.yml](../../.github/workflows/persistence-spike.yml) avvia PostgreSQL 18.7 come servizio e lancia lo script con `--integration-only` (issue #155), eseguendo solo i test Failsafe `*IT` senza duplicare i test Surefire e JaCoCo già coperti in parallelo da [build.yml](../../.github/workflows/build.yml). Il workflow parte su una PR solo quando cambia un file legato alla persistenza (`pom.xml`, `src/main/java/picus/*/domain/**`, `src/main/java/picus/*/infrastructure/**`, `src/main/resources/application*`, `src/main/resources/db/**`, `src/main/resources/geo/*.csv`, `src/test/java/picus/spike/**`, `src/test/java/**/*IT.java`, `AbstractFifoContract.java`, `tools/spike/**` o il workflow stesso), oltre che a mano con `workflow_dispatch`. Entrambi i workflow usano `concurrency` con cancellazione delle run obsolete sulle PR; il riepilogo delle prove viene conservato come artifact.

## 6. Copertura (JaCoCo)

**Configurazione.** In [pom.xml](../../pom.xml): `prepare-agent` nella fase di test, `report` e `check` nella fase `verify`. La regola `check` è sul bundle, non per classe:

* linee: copertura minima 0,85;
* rami: copertura minima 0,70.

**Misura del 16/11/2026** (`target/site/jacoco/jacoco.csv`): linee 95,08% (1256 coperte su 1321), rami 80,43% (337 su 419). Le soglie sono superate. Il report HTML è in `target/site/jacoco/index.html`.

**Esecuzione.** `mvn verify`. Il report si apre dal browser; il controllo fallisce la build se una soglia non è raggiunta.

## 7. Verifica end-to-end manuale

Il flusso MVP (richiesta, proposta, esito, con login reale e due OPT) è descritto in [10-verifica-end-to-end-mvp](10-verifica-end-to-end-mvp.md): evidenze automatiche, copione manuale e limiti aperti. Non è un test automatico e non è in CI. La prova nel browser del 15/11/2026 è registrata in [S2-evidenze-demo-2026-11-15](../reviews/S2-evidenze-demo-2026-11-15.md).

## Regole

* **CI su ogni PR.** `mvn verify` gira su ogni `push` verso `main` e su ogni `pull_request` ([build.yml](../../.github/workflows/build.yml)), con Java 21 Temurin. Questa regola è già in CI.
* **Nessun test disattivato.** Nel codice non ci sono `@Disabled` né `@Ignore` (verificato il 16/11/2026). È una regola di **proposta**: [CONTRIBUTING.md](../../CONTRIBUTING.md) chiede solo che i test siano aggiunti o aggiornati "where appropriate".
* **Ogni bug corretto ha un test.** È una regola di **proposta**: la Definition of Done del progetto richiede test automatici "where appropriate", senza imporre un test per ogni bug. Il test deve fallire prima della correzione.
* **Il profilo `persistence-spike` non entra nel `verify` ordinario.** Il comando di default non richiede PostgreSQL, e i test `*IT` non vengono eseguiti senza il profilo.

## Comandi

| Obiettivo | Comando |
| --- | --- |
| Tutti i livelli 1–4, copertura e controllo JaCoCo | `mvn verify` |
| Una classe di test | `mvn -Dtest=RequestFlowTests test` |
| Più classi | `mvn -Dtest=ServiceRequestTests,RequestNoteTests test` |
| Test `*IT` su H2 e PostgreSQL (suite completa + spike) | `python3 tools/spike/run_persistence_spike.py --psql <percorso-di-psql> --admin-user postgres` |
| Solo test `*IT` su H2 e PostgreSQL (modalità CI) | `python3 tools/spike/run_persistence_spike.py --integration-only --psql <percorso-di-psql> --admin-user postgres` |
| Flusso MVP a mano | [10-verifica-end-to-end-mvp](10-verifica-end-to-end-mvp.md) |
