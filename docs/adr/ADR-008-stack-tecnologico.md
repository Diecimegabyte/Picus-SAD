# ADR-008: Stack tecnologico e librerie di base

> **Versione 1.0 del 20/11/2026** · Stato: **Accettato** · Ambito: [S2-12 / #41](https://github.com/SAD-2026-UNINA-Projects/picus-G04-NotSoSAD/issues/41). Fonti: slide ADD della docente (Initial technology baseline), [driver architetturali](../architecture/01-driver-architetturali.md), [strategia di test](../sviluppo/14-strategia-di-test.md). Validata e accettata all'unanimità nella Sprint Review S2 del 20/11/2026 ([verbale](../reviews/S2-registro-review.md)).

Questa ADR conferma lo stack già in `main` e le librerie del `pom.xml`, ne motiva ogni dipendenza e confronta le alternative con criteri espliciti. Non aggiunge dipendenze e non modifica il codice.

Etichette: **Fonte** indica ciò che viene dalle slide, dai requisiti o dai file del repository; **Proposta** indica la valutazione del team, da validare con il gruppo.

## Contesto

**Vincoli.** Le slide indicano Spring Boot come framework, un'architettura a server monolitico e Spring MVC con Thymeleaf per il web (**Fonte**, vedi [ADR-001](ADR-001-monolite-modulare.md) e [ADR-002](ADR-002-spring-mvc-thymeleaf.md)). Le slide indicano anche Spring Security (**Fonte**, [ADR-005](ADR-005-approccio-di-autenticazione.md)) e Spring Data JPA con un database relazionale (**Fonte**, [ADR-004](ADR-004-strategia-di-persistenza.md)). Maven e Java 21 non sono vincoli delle slide: sono lo stato attuale della repository (**Fonte** per lo stato del repo, V-02). La CI esegue `mvn verify` su Temurin 21 a ogni push su `main` e a ogni PR (`.github/workflows/build.yml`).

**Driver.** Stile e confini dei moduli sono decisi da S2-09 ([ADR-001](ADR-001-monolite-modulare.md), monolite modulare) e S2-10 (#39, confini tra moduli, ancora in revisione). La persistenza è decisa da S2-11 ([ADR-004](ADR-004-strategia-di-persistenza.md), [ADR-007](ADR-007-comunicazione-e-tracciamento-lettura.md)). Lo stack deve rendere verificabili QS-01 (isolamento dei dati tra OPT) e QS-03 (assenza di dati identificativi degli assistiti), e permettere l'uso da smartphone di QS-05.

**Competenze del team** (**Fonte**: dichiarate dal PO il 16/11/2026):

* Java e programmazione a oggetti: dai corsi universitari.
* SQL e basi di dati: dal corso.
* Spring (Boot, JPA, Thymeleaf): poca o nessuna esperienza; si apprende durante il progetto.
* Alcuni membri hanno esperienza web (HTML, CSS, JavaScript).
* Un membro conosce Linear, che il team non usa: il team lavora con GitHub Projects.

**Vincoli operativi.** Iterazioni di due settimane, team di sette persone, scadenze d'esame, esperienza limitata (V-12, **Fonte**): la complessità operativa deve restare bassa, con un solo artefatto.

## Criteri

| Criterio | Cosa valuta | Peso | Fonte |
| --- | --- | --- | --- |
| C1 Competenza del team | Quanto il team conosce già la tecnologia, o quanto costa impararla in due settimane di iterazione | Alto | Competenze dichiarate dal PO il 16/11 |
| C2 Vincoli della docente | Coerenza con Spring Boot, Spring MVC, Thymeleaf, Spring Security, Spring Data JPA e monolite | Alto | Slide (**Fonte**) |
| C3 Supporto a QS-01 e QS-03 | Capacità di imporre l'isolamento per OPT e di non far entrare dati identificativi, con test automatici | Alto | QS-01, QS-03, [ADR-005](ADR-005-approccio-di-autenticazione.md) |
| C4 Un solo artefatto e semplicità operativa | Un `picus.jar` eseguibile, nessun servizio esterno obbligatorio, nessun cambio di build o CI non necessario | Alto | V-01, V-12 |
| C5 Testabilità e verifica automatica | Test di ogni livello, test di architettura, copertura misurabile in `mvn verify` | Medio | [strategia di test](../sviluppo/14-strategia-di-test.md) |
| C6 Maturità e licenza | Diffusione, manutenzione attiva, licenza open source compatibile con un progetto universitario | Medio | Valutazione del team |

Legenda delle valutazioni: **++** molto favorevole, **+** favorevole, **0** neutro o non rilevante, **−** sfavorevole.

## Alternative valutate

### 1. Linguaggio e runtime

| Alternativa | C1 | C2 | C3 | C4 | C5 | C6 | Note |
| --- | --- | --- | --- | --- | --- | --- | --- |
| **Java 21 (LTS)**, scelta attuale | ++ | + | 0 | + | + | ++ | Java è dei corsi. CI già su Temurin 21. Compatibile con Spring Boot 3.5.6 |
| Java 17 (LTS) | ++ | + | 0 | 0 | + | + | Stessa conoscenza. Richiede di cambiare `pom.xml` e CI senza un vantaggio per il progetto |
| Kotlin (JVM) | − | 0 | 0 | − | + | + | Non è nei corsi. Aggiunge un secondo linguaggio e la sua configurazione di build |

### 2. Framework applicativo

| Alternativa | C1 | C2 | C3 | C4 | C5 | C6 | Note |
| --- | --- | --- | --- | --- | --- | --- | --- |
| **Spring Boot 3.5.6**, scelta attuale | − | ++ | ++ | ++ | ++ | ++ | Curva di apprendimento reale (rischio dichiarato nelle conseguenze). Sicurezza, validazione e JPA sono nella stessa famiglia. Un jar eseguibile. Test con MockMvc e `@SpringBootTest` |
| Jakarta EE | − | − | + | − | 0 | + | Specifica standard, ma serve un application server compatibile. Più componenti da operare. Non è nella baseline delle slide |
| Quarkus | − | − | 0 | + | 0 | + | Avvio rapido e build nativa. Ecosistema e documentazione meno familiari al team. Non è nella baseline delle slide |

### 3. Interfaccia

Non si ripete il confronto: è in [ADR-002](ADR-002-spring-mvc-thymeleaf.md), sezione "Alternative considerate" (frontend separato, app nativa, sola API REST). Il criterio C4 decide a favore del rendering lato server.

### 4. Persistenza

Il confronto completo e la scelta di H2 e PostgreSQL sono in [ADR-004](ADR-004-strategia-di-persistenza.md). Qui si valuta il rischio di apprendimento: il team conosce SQL ma non JPA.

| Alternativa | C1 | C2 | C3 | C4 | C5 | C6 | Note |
| --- | --- | --- | --- | --- | --- | --- | --- |
| **Spring Data JPA**, scelta attuale | − | ++ | + | + | + | ++ | Le slide la indicano (**Fonte**). Il team non la conosce: le entità e le query derivate richiedono studio. Filtro per `organizationId` nei metodi di repository (K6) |
| JdbcTemplate (Spring JDBC) | + | − | 0 | 0 | + | ++ | SQL già noto. Non è nella baseline delle slide. Il filtro per organizzazione dipende dal SQL scritto a mano, senza una forma imposta dall'interfaccia |
| jOOQ | 0 | − | 0 | − | + | 0 | DSL vicino a SQL, ma richiede generazione di codice e una nuova libreria. Licenza commerciale per alcuni DBMS |

### 5. Sicurezza

Il confronto dettagliato è in [ADR-005](ADR-005-approccio-di-autenticazione.md), sezione "Alternative considerate". Sintesi con i criteri:

| Alternativa | C1 | C2 | C3 | C4 | C5 | C6 | Note |
| --- | --- | --- | --- | --- | --- | --- | --- |
| **Spring Security**, scelta attuale | − | ++ | ++ | + | + | ++ | Nella baseline delle slide. Ruoli, sessione e hash delle password già previsti. `spring-security-test` per la matrice dei ruoli |
| Autenticazione costruita a mano | − | − | − | + | 0 | − | Nessuna dipendenza, ma rischio di errori di sicurezza e codice da mantenere senza revisione esterna |

### 6. Build

| Alternativa | C1 | C2 | C3 | C4 | C5 | C6 | Note |
| --- | --- | --- | --- | --- | --- | --- | --- |
| **Maven**, scelta attuale | 0 | 0 | 0 | ++ | + | ++ | Già configurato, CI con cache Maven. Failsafe e JaCoCo sono plugin Maven nativi. La competenza sul build tool non è stata dichiarata |
| Gradle | 0 | 0 | 0 | − | 0 | ++ | Richiede di riscrivere la build e la CI. Nessun vantaggio dimostrato per il progetto |

C2 è neutro per entrambi: nei documenti del progetto Maven è lo stato della repository (V-02), non un vincolo delle slide.

### 7. Strumenti di progetto

| Alternativa | C1 | C2 | C3 | C4 | C5 | C6 | Note |
| --- | --- | --- | --- | --- | --- | --- | --- |
| **GitHub Projects**, scelta attuale | ++ | 0 | 0 | ++ | + | ++ | Già in uso dal team. Issue e PR nello stesso repository. Il workflow di burndown legge la board |
| Linear | − | 0 | 0 | − | 0 | + | Lo conosce un solo membro. Strumento esterno al repository, il team dovrebbe imparare e tenere allineate due superfici |

C3 non si applica agli strumenti di progetto e vale 0 per entrambi.

## Decisione

**Proposta.** Lo stack attuale è confermato:

* Java 21 e Maven, con Spring Boot 3.5.6 come parent;
* Spring MVC con Thymeleaf per l'interfaccia, responsive ([ADR-002](ADR-002-spring-mvc-thymeleaf.md));
* Spring Data JPA con H2 per demo e test, PostgreSQL per la verifica dello spike ([ADR-004](ADR-004-strategia-di-persistenza.md));
* Spring Security per autenticazione e ruoli, con filtro per organizzazione nei repository ([ADR-005](ADR-005-approccio-di-autenticazione.md));
* un solo artefatto, il monolite modulare ([ADR-001](ADR-001-monolite-modulare.md));
* GitHub Projects per la pianificazione.

Le librerie da aggiungere al `pom.xml` sono quelle elencate nella sezione seguente: questa ADR non ne aggiunge nessuna.

## Dipendenze del pom.xml

La tabella copre tutti gli artefatti e i plugin presenti in [pom.xml](../../pom.xml) alla data del 16/11/2026: 11 dipendenze dirette (12 dal 01/12/2026, con `owasp-java-html-sanitizer` di ADR-012; 13 dal 10/12/2026, con `org.htmlunit:htmlunit` di #267) e 3 plugin di build nel profilo predefinito, più driver PostgreSQL e Failsafe nel profilo `persistence-spike`. Le versioni "dal parent" sono quelle gestite da `spring-boot-starter-parent` 3.5.6, verificate nel `spring-boot-dependencies` 3.5.6 usato in locale.

| Artefatto | Scope | Versione | Motivazione | Storia / QS servito | ADR | Uso nel codice (conteggio del 16/11/2026) |
| --- | --- | --- | --- | --- | --- | --- |
| `spring-boot-starter-web` | compile | dal parent (3.5.6) | Spring MVC e server Tomcat incorporato nel jar | Interfaccia di tutte le storie; QS-05 | [ADR-002](ADR-002-spring-mvc-thymeleaf.md) | 15 file con `@Controller` |
| `spring-boot-starter-thymeleaf` | compile | dal parent | Pagine renderizzate sul server, responsive | QS-05 | [ADR-002](ADR-002-spring-mvc-thymeleaf.md) | 24 template in `src/main/resources/templates` |
| `owasp-java-html-sanitizer` | compile | 20261110.1 (esplicita nel pom) | Pulisce il testo formattato delle comunicazioni con una lista chiusa di tag prima del salvataggio. Licenza Apache 2.0, circa 240 KB, due soli moduli di compatibilità come dipendenze. Aggiunta il 01/12/2026; aggiornata alla `20261110.1` il 02/12/2026 per risolvere CVE-2025-66021 (Dependabot #3) | QS-03, sicurezza (XSS memorizzato); #149, US-12 | [ADR-012](ADR-012-testo-formattato-nelle-comunicazioni.md) | `communications.application.RichTextPolicy` |
| `spring-boot-starter-data-jpa` | compile | dal parent | Entità e repository Spring Data JPA | Persistenza di tutte le storie; QS-01, QS-03 | [ADR-004](ADR-004-strategia-di-persistenza.md) | 10 classi `@Entity`, nessuna query SQL nativa |
| `spring-boot-starter-validation` | compile | dal parent | Validazione dei form (Bean Validation) | QS-03: limiti dichiarati del testo libero | [ADR-004](ADR-004-strategia-di-persistenza.md) | 16 file con `jakarta.validation`, per esempio `SubmitRequestForm` |
| `spring-boot-starter-security` | compile | dal parent (Spring Security 6.5.5) | Login, ruoli, sessione, hash delle password | QS-01; US-02, US-03 | [ADR-005](ADR-005-approccio-di-autenticazione.md), K3 | 19 file di `src/main` con `org.springframework.security` |
| `spring-boot-starter-mail` | compile | dal parent | Invio tramite `JavaMailSender` dell'email di reset password e degli avvisi dopo il commit per nuove proposte e comunicazioni (saltato senza `spring.mail.host`) | US-02 (criterio 3), US-30 (#192) | [ADR-005](ADR-005-approccio-di-autenticazione.md), [ADR-007](ADR-007-comunicazione-e-tracciamento-lettura.md), V-16 | `MailResetLinkSender` e `NotificationMailDispatcher` in `identity.infrastructure` |
| `lombok` | compile, `optional` | dal parent (1.18.40) | Riduce il codice ripetitivo a compilazione (getter, costruttori, `@Slf4j`) | Qualità del codice; regole d'uso in ADR-002 | [ADR-002](ADR-002-spring-mvc-thymeleaf.md) | 39 file di `src/main`, nessuno nei test. Annotation processor in `maven-compiler-plugin`, escluso dal jar |
| `h2` | runtime | dal parent (2.3.232) | Database in memoria per demo locale e test | V-15, K7 (baseline demo) | [ADR-004](ADR-004-strategia-di-persistenza.md) | URL `jdbc:h2:mem:picus` in `application.yml` |
| `spring-boot-starter-test` | test | dal parent (JUnit Jupiter 5.12.2, Mockito 5.17.0, AssertJ 3.27.4) | JUnit 5, Mockito, AssertJ, MockMvc, contesto Spring nei test | Tutti i livelli di test | [ADR-002](ADR-002-spring-mvc-thymeleaf.md), v0.4 | Nel classpath di tutti i 63 file di test; Mockito importato in 15 file (vedi [strategia](../sviluppo/14-strategia-di-test.md)) |
| `spring-security-test` | test | dal parent (6.5.5) | Utenti e post-processor di sicurezza per MockMvc | QS-01: matrice dei ruoli e isolamento | [ADR-002](ADR-002-spring-mvc-thymeleaf.md), v0.3; [ADR-005](ADR-005-approccio-di-autenticazione.md) | 15 file di test con `SecurityMockMvcRequestPostProcessors`, `@WithUserDetails` o `csrf()` |
| `archunit-junit5` | test | 1.4.1 (esplicita nel pom) | Verifica automatica delle dependency rules tra moduli e livelli | AB-07 (#44); regole di [03-module-view](../architecture/03-module-view.md) §3 | [ADR-003](ADR-003-struttura-interna-dei-moduli.md) | 3 classi di test (`ModuleRulesTests`, `ApiContractsTests`, `ProductionArchitectureTests`) |
| `org.htmlunit:htmlunit` | test | dal parent (4.11.1) | Motore browser headless in Java integrato con MockMvc (`MockMvcWebClientBuilder`) per eseguire i file `static/js/*.js` sul DOM nei test Surefire senza browser esterno. Licenza Apache 2.0. Aggiunta il 10/12/2026 | Qualità UI; regressione ricerca, ordinamento e focus degli elenchi (#267) | [ADR-002](ADR-002-spring-mvc-thymeleaf.md), [strategia](../sviluppo/14-strategia-di-test.md) | `ElenchiJsRegressionTests` in `picus.shell.web` |
| `maven-compiler-plugin` | build | dal parent | Compilazione Java 21 con l'annotation processor di Lombok | Build (V-02) | [ADR-002](ADR-002-spring-mvc-thymeleaf.md) | `annotationProcessorPaths` con `${lombok.version}` |
| `spring-boot-maven-plugin` | build | dal parent | Jar eseguibile `picus.jar`; esclude Lombok dal jar | V-01, un solo artefatto (V-12) | [ADR-002](ADR-002-spring-mvc-thymeleaf.md) | Configurazione `excludes` su Lombok |
| `jacoco-maven-plugin` | build | 0.8.12 (esplicita) | Copertura nella `verify`: linee al 85% e rami al 70%, sul bundle | Verifica automatica (C5) | [ADR-002](ADR-002-spring-mvc-thymeleaf.md), verifica della copertura | Misurato il 16/11/2026: linee 95,08% (1256/1321), rami 80,43% (337/419) |
| `org.postgresql:postgresql` | test (profilo `persistence-spike`) | dal parent (42.7.7) | Driver PostgreSQL per la verifica dello spike | [ADR-004](ADR-004-strategia-di-persistenza.md); S2-14 (#43) | [ADR-002](ADR-002-spring-mvc-thymeleaf.md), strumenti dello spike | `PostgresSpikeDatabase`, `PostgresFifoIT` |
| `maven-failsafe-plugin` (profilo `persistence-spike`) | build | dal parent (3.5.4) | Esegue i test `*IT` solo con il profilo | S2-14 (#43) | [ADR-002](ADR-002-spring-mvc-thymeleaf.md), strumenti dello spike | Goal `integration-test` e `verify`. Nel profilo predefinito non è attivo |

**Nessuna dipendenza è aggiunta da questa ADR.** Tutte le voci erano già nel `pom.xml` di `main`; `owasp-java-html-sanitizer` (ADR-012) e `org.htmlunit:htmlunit` (#267, solo scope `test`) sono state aggiunte dopo secondo i criteri di questa ADR.

**Differenze rispetto alla lista del 13/11 in ADR-002.** La lista confermata in ADR-002 non include `spring-boot-starter-mail`, usato dal reset password di US-02 e richiesto da [ADR-005](ADR-005-approccio-di-autenticazione.md). ADR-002 non viene riscritta: questa tabella è la lista completa. Il vincolo V-06 ("nessun server email nell'MVP") resta valido per le notifiche di processo: l'email è ammessa solo per il reset, come eccezione descritta in V-16 e ADR-005.

## Conseguenze

* **Rischio di apprendimento su Spring e JPA.** È il costo principale della scelta, perché il team conosce Java e SQL ma non Spring. Mitigazioni: le guide in [docs/sviluppo](../sviluppo/README.md), i test di architettura ArchUnit che fanno fallire la build se un livello dipende da quello sbagliato, e la review tramite Pull Request prevista dalla Definition of Done ([CONTRIBUTING.md](../../CONTRIBUTING.md)).
* **Ripartizione del lavoro web.** Chi ha esperienza HTML, CSS e JavaScript segue la parte responsive dell'interfaccia (QS-05), che è il punto in cui quella esperienza serve di più.
* **Nessun costo di build o di CI.** Maven, Java 21 e la CI restano come sono.
* **Persistenza su due database.** H2 e PostgreSQL devono dare gli stessi risultati. La verifica è nel profilo `persistence-spike` ([ADR-004](ADR-004-strategia-di-persistenza.md)), non nel `mvn verify` ordinario.
* **Lombok richiede il supporto dell'IDE.** Ogni sviluppatore deve attivare l'annotation processing ([ambiente e comandi](../sviluppo/01-ambiente-e-comandi.md)).
* **Strumenti di progetto invariati.** Chi conosce Linear non porta il suo strumento nel team: le sue competenze restano utili per la pianificazione, ma su GitHub Projects.

## Verifica

Il 16/11/2026 `mvn verify` è passato sul ramo `docs/s2-12-stack`, basato su `origin/main` (commit `9c56713`), senza modifiche al codice: 382 casi di test eseguiti in 56 classi, nessun fallimento, nessun test disattivato, JaCoCo sopra le soglie. La strategia di test e i conteggi per livello sono in [14-strategia-di-test.md](../sviluppo/14-strategia-di-test.md).
