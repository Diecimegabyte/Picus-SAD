# S2-15 — Verifica della base tecnica (#44)

**Evidenze del 17/11/2026**, preparate per la review della [issue #44](https://github.com/SAD-2026-UNINA-Projects/picus-G04-NotSoSAD/issues/44). Baseline: **main `1a93cd6e651e78cdeae03af45e7c6040323d178f`**, checkout separato e inizialmente pulito. Questa verifica riusa la base integrata; le modifiche della relativa PR riguardano solo documentazione e istruzioni di avvio.

## Criteri ed evidenze

| Criterio #44 | Verifica svolta | Esito / residuo |
| --- | --- | --- |
| Struttura coerente con S2-10 | Inventario dei package e `ProductionArchitectureTests`, `ModuleRulesTests`, `ApiContractsTests` | Cinque moduli e livelli coerenti; #39 risulta chiusa alla lettura del 17/11 |
| Dipendenze S2-12 e build verde locale/CI | Confronto pom/ADR-008, `mvn clean verify` con Java 21; CI della baseline | Nessuna dipendenza da aggiungere; verifica locale e CI riuscite. #41 resta aperta e richiede conferma della propria chiusura |
| Configurazione da ambiente, nessun segreto nel repository | Avvio del jar con porta, indirizzo, URL H2 e password demo forniti dal processo; controllo della configurazione e dei file tracciati | Override effettivi, login riuscito con password temporanea omessa dai report; soli valori fittizi nella configurazione demo |
| Istruzioni aggiornate | [Guida ambiente](01-ambiente-e-comandi.md), tabella delle variabili e avvio del jar | Corretti i riferimenti superati su ruoli e profili; documentato che `.env` non viene caricato automaticamente |
| PR revisionata e approvata | PR dedicata alla #44 | Da ottenere: il rapporto non equivale alla review del gruppo |

## Struttura e dipendenze

I moduli di dominio sono `identity`, `organizations`, `catalog`, `providers`, `requests`. I relativi file di produzione sono nei livelli `api`, `application`, `domain`, `infrastructure`, `web`; nessun package `config`/`security` parallelo ai livelli è introdotto. Le entità e i repository restano nei moduli proprietari.

`picus.shell.web` contiene la home e supporti di presentazione comuni; `PicusApplication` è la classe di avvio nella radice. Shell non è un sesto ambito di dominio: `modulesDoNotDependOnShell` impedisce dipendenze Java dai cinque moduli verso shell. Le API tra moduli, l'assenza di cicli e le regole dei livelli sono verificate da ArchUnit; le fixture restano separate dal controllo di produzione.

Il pom contiene già Java 21, parent Spring Boot 3.5.6, MVC/Thymeleaf, JPA, Bean Validation, Security, Mail, H2, Lombok e gli strumenti di test. JaCoCo e ArchUnit sono già integrati; PostgreSQL/Failsafe sono limitati al profilo Maven dello spike. [ADR-008](../adr/ADR-008-stack-tecnologico.md), integrata con #90, motiva dipendenze e alternative: questa attività non introduce librerie o nuove decisioni di stack.

## Build locale e CI

Ambiente locale: macOS, Microsoft OpenJDK **21.0.12.1**. Comando dalla radice del checkout:

```sh
mvn --batch-mode --no-transfer-progress clean verify
```

Risultato sulla baseline: **403 test, zero errori/fallimenti/skipped**, build riuscita. Suite incluse: `ProductionArchitectureTests` **3**, `ModuleRulesTests` **9**, `ApiContractsTests` **8**, `PersistenceConfigurationTests` **3**. Le ultime verificano H2 in memoria, disponibilità JPA, console H2 disabilitata e `open-in-view` disattivato.

JaCoCo: **1344/1412 linee (95,18%)**, **373/460 rami (81,09%)**. Soglie del bundle **85%/70%** rispettate, senza esclusioni aggiunte. I report generati restano in `target/`, ignorato da Git.

[CI verify della baseline riuscita](https://github.com/SAD-2026-UNINA-Projects/picus-G04-NotSoSAD/actions/runs/43980017660/job/133693763452). Il workflow `build.yml` esegue `mvn verify` con Temurin 21 sui push a main e sulle PR. Il risultato della nuova PR documentale deve essere confermato sul suo commit pubblicato.

Il profilo PostgreSQL non è stato rieseguito in questa verifica: la configurazione applicativa ordinaria è H2 e la PR non cambia codice, pom o workflow. Per riprodurre lo spike si usa la [guida dedicata](../architecture/11-spike-persistenza.md); non si attribuiscono a questa esecuzione nuove prove di migrazione o durabilità.

## Avvio effettivo con variabili d'ambiente

Il jar prodotto, `target/picus-0.0.1-SNAPSHOT.jar`, è stato avviato in un nuovo processo con:

- `SERVER_ADDRESS=127.0.0.1` e `SERVER_PORT=64605`, porta libera della singola prova;
- `SPRING_DATASOURCE_URL` con un nome H2 in memoria nuovo, prefisso `s215_`;
- `PICUS_SECURITY_DEMO_PASSWORD` generata per la sola prova e passata nell'ambiente, senza stamparla o salvarla nel repository.

Osservazioni: `GET /login` **200**, token CSRF presente, login dell'OPT seed riuscito con la password esterna e redirect a `/opt`, `GET /opt` autenticato **200**. URL H2 personalizzato osservato nel log di avvio; password assente dal log. Header `X-Content-Type-Options: nosniff` e `X-Frame-Options: DENY` presenti. Nessun profilo Spring aggiuntivo richiesto. Il solo processo creato dalla prova è stato arrestato al termine.

Questa verifica dimostra l'avvio e l'override della configurazione; la ripetizione del flusso completo e la demo di gruppo restano #45.

## Configurazione e dati fittizi

`application.yml` contiene H2 in memoria, valori pubblici della demo e indirizzi `picus.example`. `picus-demo` è la password fittizia prevista dal seed/ADR-005, sostituibile dall'ambiente; non è una credenziale di un servizio reale. Gli hash degli account vengono creati nel database all'avvio. La guida descrive i parametri esterni per base URL e SMTP del reset.

`.env`, configurazioni locali e `target/` sono esclusi da `.gitignore` e non risultano tracciati; non risultano inoltre file di chiavi o certificati privati. La ricerca mirata di intestazioni di chiavi private e firme di token GitHub/AWS non ha trovato corrispondenze. Password temporanea, log e riepiloghi della prova non sono allegati al repository. Le istruzioni mantengono separata la demo con dati fittizi dal primo ambiente con dati da conservare (ADR-004).

## Condizioni di chiusura

- [x] Preparata la matrice dei criteri con riscontri sul codice integrato.
- [x] Verificate build locale, ArchUnit, copertura e CI della baseline.
- [x] Provato l'avvio del jar con configurazione esterna e aggiornate le istruzioni.
- [ ] Confermare la CI del commit della PR documentale.
- [ ] Ottenere review e approvazione della PR e integrare la documentazione.
- [ ] Confermare il completamento formale di S2-12/#41; la relativa ADR è già integrata, ma l'issue è ancora aperta.
- [ ] Aggiornare #44/Project secondo l'esito reale e usare questa versione per il seguito #42/#45.

Le condizioni di review e dipendenza sono esplicite: questa preparazione usa `Refs #44`, senza chiudere automaticamente #44 o #41 e senza dichiarare approvazioni del gruppo.
