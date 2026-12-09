# PICUS

Repository for the PICUS Software Architecture Design project.

## Group

- **Group number:** `G04`
- **Group name:** `NotSoSAD`

## Members

| Name and surname | GitHub account | Responsibility |
|---|---|---|
Matteo Navato | @Diecimegabyte |	Product Owner
Biagio Landi |	@Biagio29 |	Developer
Gagandeep Suman | 	@Gaggu097	| Scrum Master
Marco Galasso |	@marcogalasso22	| Developer
Mattia Tartaglia |	@n0tR3tr0-code |	Developer
Giuseppe Boccia |	@pbcc2723 |	Developer
Ciro Circolo | @connectionl0st | Developer

## Project description
PICUS (Programma Integrativo Contro Urgenze Sociali) è un sistema informatico che aiuta il Banco (Centro Operativo Regionale) a coordinare le misure di accompagnamento rivolte alle persone e ai nuclei in difficoltà. Oggi il coordinamento passa da telefonate, e-mail, fogli di calcolo e moduli cartacei. PICUS lo porta in un unico sistema: circa 450 Organizzazioni Partner Territoriali (OPT) inviano richieste senza dati personali degli assistiti, il Banco le gestisce in ordine di arrivo e propone l’erogatore più adatto (OPT, operatore o Centro PICUS), e le OPT seguono lo stato di ogni pratica. Il sistema offre anche comunicazioni con conferma di lettura e la scheda di monitoraggio trimestrale, per ridurre i passaggi manuali verso la rendicontazione al Ministero. Il progetto parte come applicazione monolitica, con la possibilità di migrarla a microservizi, ed è sviluppato dal gruppo GR-04 con Scrum.

## Documentation

- [Requirements](docs/requirements/README.md)
- [Quality scenarios](docs/quality-scenarios/README.md)
- [Architecture](docs/architecture/README.md)
- [Architecture Decision Records](docs/adr/README.md)
- [Guide per gli sviluppatori](docs/sviluppo/README.md)
- [Iteration reviews](docs/reviews/README.md)
- [Contribution workflow](CONTRIBUTING.md)

## Avvio rapido

Questa sezione basta per compilare, avviare e provare PICUS da un clone pulito. Installazione degli strumenti per sistema operativo e problemi comuni: [guida ambiente](docs/sviluppo/01-ambiente-e-comandi.md).

### Prerequisiti

| Serve | Versione | Note |
|---|---|---|
| JDK | 21 | `java -version` e `mvn -v` devono mostrare Java 21 |
| Maven | 3.9 o successiva | Scarica da Maven Central tutte le dipendenze alla prima build (serve la connessione) |
| Git | recente | Per clonare la repository |

Le altre dipendenze (Spring Boot, Thymeleaf, Spring Security, H2, Lombok…) sono nel `pom.xml` e le scarica Maven: non si installa altro.

Se `mvn -v` mostra Java 21 ma `java -version` no, Maven usa il JDK indicato da `JAVA_HOME` mentre `java` nel `Path` è un'altra versione: `java -jar` allora non parte. In quel caso avviare con `mvn spring-boot:run "-Dspring-boot.run.profiles=demo"` oppure correggere il `Path` come nella [guida ambiente](docs/sviluppo/01-ambiente-e-comandi.md#la-versione-di-java-è-sbagliata).

Non serve installare un database: l'applicazione usa **H2 incorporato, in memoria**. Non serve nemmeno un frontend separato: le pagine sono template **Thymeleaf** serviti dalla stessa applicazione Spring Boot, senza Node o npm.

Facoltativi, solo per lo spike di persistenza su PostgreSQL ([ADR-004](docs/adr/ADR-004-strategia-di-persistenza.md)): PostgreSQL 18 con `psql` e Python 3, usati da `python3 tools/spike/run_persistence_spike.py`. La demo e la build ordinaria non ne hanno bisogno.

### Compilare e testare

Dalla cartella che contiene `pom.xml`:

```bash
mvn --batch-mode --no-transfer-progress clean verify
```

Compila, esegue i test unitari, MockMvc e di architettura (`ProductionArchitectureTests`, che fanno fallire la build se una dependency rule tra moduli o livelli è violata) e controlla le soglie JaCoCo. Produce `target/picus-0.0.1-SNAPSHOT.jar`. I test `*IT` su PostgreSQL non fanno parte di questo comando. Il 02/12/2026, sul codice della baseline `823af4d`, ha eseguito 912 test senza errori in circa 4 minuti (conteggio riferito a quella versione; confronti successivi nelle [evidenze tecniche](docs/reviews/S3-evidenze-tecniche-2026-12-01.md#1-versione-e-ambiente)); la prima build richiede in più il download delle dipendenze.

Per ricreare il jar senza rieseguire i test: `mvn -DskipTests package`.

### Avviare

Per avviare la demo locale con utenti e dati fittizi precaricati (`application-demo.yml`), attivare il profilo Spring **`demo`**:

```bash
mvn spring-boot:run "-Dspring-boot.run.profiles=demo"
```

oppure, dopo la build, `java -jar target/picus-0.0.1-SNAPSHOT.jar --spring.profiles.active=demo`. Aprire **<http://localhost:8081/login>**; si ferma con `Ctrl+C`.

> **Nota:** avviando senza il profilo `demo` (`mvn spring-boot:run`), vengono caricate soltanto le 12 misure standard del catalogo (`CatalogMeasuresInitializer`), senza account fittizi né dati demo; per creare il primo amministratore su database vuoto usare le variabili `PICUS_SECURITY_BOOTSTRAP_ADMIN_*` descritte nella [guida ambiente](docs/sviluppo/01-ambiente-e-comandi.md#primo-accesso-senza-profilo-demo-database-vuoto).

Con il profilo `demo` attivo si entra con username o email di un account demo; la password di tutti è `picus-demo`. **Sono credenziali solo dimostrative**, create a ogni avvio nel profilo `demo`: non usarle in nessun altro ambiente.

| Username | Ruolo | Area dopo il login |
|---|---|---|
| `operatore-banco` | Banco (Centro Operativo Regionale) | `/banco` |
| `operatore-opt` | OPT Alpha | `/opt` |
| `operatore-opt-2` | OPT Beta, per provare l'isolamento tra OPT | `/opt` |
| `operatore-pagato-dal-banco` | Operatore pagato dal Banco | `/operatore` |
| `amministratore-account` | Amministratore degli account | `/admin` |

Le email sono `<username>@picus.example`.

### Cambiare la configurazione

I valori di `src/main/resources/application.yml` e `application-demo.yml` si sostituiscono con variabili d'ambiente o argomenti di avvio, senza modificare file tracciati. I più usati:

| Variabile | Uso | Predefinito |
|---|---|---|
| `SPRING_PROFILES_ACTIVE` | Profili Spring attivi (`demo` per dati fittizi e SMTP locale) | nessuno |
| `SERVER_PORT` | Porta HTTP | `8081` |
| `SPRING_DATASOURCE_URL` | URL JDBC | `jdbc:h2:mem:picus` |
| `PICUS_SECURITY_BOOTSTRAP_ADMIN_USERNAME`, `PICUS_SECURITY_BOOTSTRAP_ADMIN_EMAIL`, `PICUS_SECURITY_BOOTSTRAP_ADMIN_PASSWORD` | Primo `AMMINISTRATORE_ACCOUNT` su database vuoto fuori dal profilo `demo` | vuoti |
| `PICUS_SECURITY_DEMO_PASSWORD` | Password degli account demo nel profilo `demo` | `picus-demo` |
| `PICUS_BASE_URL` | Indirizzo usato nei link di reset password | `http://localhost:8081` |
| `SPRING_MAIL_HOST`, `SPRING_MAIL_PORT`, `SPRING_MAIL_USERNAME`, `SPRING_MAIL_PASSWORD` | SMTP per reset e avvisi, facoltativo | non configurato |
| `PICUS_DEMO_MANY_OPTS`, `PICUS_DEMO_MANY_REQUESTS`, `PICUS_DEMO_MANY_COMMUNICATIONS`, `PICUS_DEMO_REPORTING` | `false` spegne il seed demo corrispondente (nel profilo `demo`) | `true` in `demo` |

Esempio demo su un'altra porta, in PowerShell:

```powershell
$env:SERVER_PORT = "8082"
mvn spring-boot:run "-Dspring-boot.run.profiles=demo"
```

Su macOS/Linux: `SERVER_PORT=8082 mvn spring-boot:run -Dspring-boot.run.profiles=demo`. In alternativa, con qualsiasi shell: `mvn spring-boot:run "-Dspring-boot.run.profiles=demo" "-Dspring-boot.run.arguments=--server.port=8082"`. Il file `.env` non viene caricato. Elenco completo ed esempi con il jar: [Configurazione tramite variabili d'ambiente](docs/sviluppo/01-ambiente-e-comandi.md#configurazione-tramite-variabili-dambiente).

### Dati iniziali

- **Catalogo misure sempre attivo:** `CatalogMeasuresInitializer` carica a ogni avvio le 11 misure standardizzate e la voce *«Altro da definire»*, con o senza profilo `demo`.
- **Seed automatici nel profilo `demo`** (tutti dati fittizi, nessun dato personale di assistiti):
  - i cinque account demo, le OPT Alpha e Beta, circa 60 OPT demo sui comuni della Campania e alcune OPT con nome (parrocchie, comuni, protezioni civili);
  - gli erogatori, le misure offerte con le fasce orarie e cinque liste di destinatari;
  - quattro richieste dell'OPT Alpha, una per stato, più decine di richieste demo in tutti gli stati;
  - nove comunicazioni già inviate dal Banco, con aperture e conferme di lettura;
  - la rendicontazione dei **tre trimestri chiusi prima di quello corrente**. Per `operatore-pagato-dal-banco` (scheda intestata a Giulia Esposito) ci sono una scheda inviata nei termini, una inviata oltre scadenza e, nell'ultimo trimestre chiuso, una **bozza non inviata**. Le OPT hanno i dati quantitativi (Sezione 1) inviati, in bozza o mancanti.
- **I trimestri dipendono dalla data di avvio.** Dal 02/12/2026 al 31/12/2026 l'ultimo trimestre chiuso è il **3° trimestre 2026**, e la bozza appare come **Scaduta** perché la scadenza indicativa (07/10/2026) è passata. Da gennaio 2027 il seed sposta i dati di un trimestre e il copione va letto con il trimestre corrispondente.
- **Passi manuali:** nessuno per preparare la demo. Il sollecito, la lettura, la conferma e l'invio della scheda sono le azioni dello scenario, fatte dall'interfaccia.
- **I dati si perdono a ogni riavvio**, perché H2 vive nella memoria del processo e lo schema è ricreato (`ddl-auto: create-drop`). Per lo stesso motivo, per ripetere lo scenario da capo basta fermare e riavviare l'applicazione.
- Nel profilo `demo` parte un server SMTP locale su `127.0.0.1:3025` (`picus.demo.smtp=true`) e i messaggi sono consultabili su `/demo/mail` accedendo come `amministratore-account` (i log ruotano in `logs/picus.log` con correlazione tramite `X-Correlation-Id`). Il flag `PICUS_DEMO_SMTP=false` disattiva soltanto il simulatore locale e la casella `/demo/mail`, mantenendo `spring.mail.host=127.0.0.1:3025`: per il recapito reale occorre configurare un relay esterno (`SPRING_MAIL_HOST`, `SPRING_MAIL_PORT`). Fuori dal profilo `demo`, senza SMTP esterno configurato, nessuna email parte e nel log compare solo `SMTP non configurato` (senza email o link di reset).
- Vedi la [configurazione SMTP e il copione degli avvisi](docs/sviluppo/01-ambiente-e-comandi.md#prova-email-per-la-demo) per usare una casella reale e mostrare una nuova comunicazione.

### Provare lo scenario della Sprint Review S3

Il [copione della demo S3](docs/reviews/S3-copione-demo.md) porta passo per passo, con account, URL, dati d'esempio e risultato atteso, dal sollecito del Banco per la scheda trimestrale non inviata fino al riepilogo e al CSV aggiornati. In breve, sul 3° trimestre 2026 (avviando con `-Dspring-boot.run.profiles=demo`):

1. `operatore-banco` apre **Schede operatori**: 0 / 1 inviate, 1 Scaduta, totali a zero. **Prepara il sollecito (1)** e lo invia.
2. `operatore-pagato-dal-banco` apre la comunicazione da **Comunicazioni**, poi conferma la lettura e da **Scheda trimestrale** firma e invia la bozza già compilata.
3. `operatore-banco` vede conferme 1 su 1, scheda «Inviata · Oltre scadenza», totali con 96.00 ore e € 2352.00, la riga Esposito Giulia in **Riepilogo per il portale** e il CSV `picus-operatori-2026-Q3.csv`.

Le [evidenze tecniche S3](docs/reviews/S3-evidenze-tecniche-2026-12-01.md) registrano build, test, copertura, CI e limiti sul commit indicato nel file.

## Repository visibility and licensing

This repository is used for an academic project and must remain private for the
entire duration of the course and until the examination process is completed.

No open-source license is initially assigned to the project. Consequently, the
source code and documentation may not be copied, redistributed or reused
outside the project team without the consent of all contributors.

After the examination, the group may decide, with the agreement of all its
members, whether to:

- keep the repository private;
- make it public without granting reuse rights;
- make it public and adopt an open-source license, preferably the MIT License.

The group is responsible for checking the licenses of third-party software,
libraries, datasets and other materials included in the project.