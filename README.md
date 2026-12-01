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

Non serve installare un database: l'applicazione usa **H2 incorporato, in memoria**. Non serve nemmeno un frontend separato: le pagine sono template **Thymeleaf** serviti dalla stessa applicazione Spring Boot, senza Node o npm.

Facoltativi, solo per lo spike di persistenza su PostgreSQL ([ADR-004](docs/adr/ADR-004-strategia-di-persistenza.md)): PostgreSQL 18 con `psql` e Python 3, usati da `python3 tools/spike/run_persistence_spike.py`. La demo e la build ordinaria non ne hanno bisogno.

### Compilare e testare

Dalla cartella che contiene `pom.xml`:

```bash
mvn --batch-mode --no-transfer-progress clean verify
```

Compila, esegue i test unitari, MockMvc e di architettura (`ProductionArchitectureTests`, che fanno fallire la build se una dependency rule tra moduli o livelli è violata) e controlla le soglie JaCoCo. Produce `target/picus-0.0.1-SNAPSHOT.jar`. I test `*IT` su PostgreSQL non fanno parte di questo comando.

### Avviare

```bash
mvn spring-boot:run
```

oppure, dopo la build, `java -jar target/picus-0.0.1-SNAPSHOT.jar`. Aprire **<http://localhost:8081/login>**; si ferma con `Ctrl+C`.

Si entra con username o email di un account demo; la password di tutti è `picus-demo`. **Sono credenziali solo dimostrative**, create a ogni avvio: non usarle in nessun altro ambiente.

| Username | Ruolo | Area dopo il login |
|---|---|---|
| `operatore-banco` | Banco (Centro Operativo Regionale) | `/banco` |
| `operatore-opt` | OPT Alpha | `/opt` |
| `operatore-opt-2` | OPT Beta, per provare l'isolamento tra OPT | `/opt` |
| `operatore-pagato-dal-banco` | Operatore pagato dal Banco | `/operatore` |
| `amministratore-account` | Amministratore degli account | `/admin` |

Le email sono `<username>@picus.example`. Porta, indirizzo, URL del database, password del seed e SMTP si cambiano con variabili d'ambiente (`SERVER_PORT`, `SPRING_DATASOURCE_URL`, `PICUS_SECURITY_DEMO_PASSWORD`, `SPRING_MAIL_HOST`…), senza modificare file tracciati: elenco ed esempi in [Configurazione tramite variabili d'ambiente](docs/sviluppo/01-ambiente-e-comandi.md#configurazione-tramite-variabili-dambiente). Per un'altra porta: `mvn spring-boot:run -Dspring-boot.run.arguments=--server.port=8082`.

### Dati iniziali

- **Seed automatici, a ogni avvio:** i cinque account demo, le organizzazioni OPT Alpha e Beta più circa 60 OPT fittizie sui comuni della Campania (`picus.demo.many-opts`), il catalogo delle misure, gli erogatori, quattro richieste dell'OPT Alpha (una per stato), le misure offerte con le fasce orarie e i gruppi di destinatari. Sono tutti dati fittizi.
- **Nessun seed per la rendicontazione:** schede trimestrali, Sezione 1 e comunicazioni partono vuote. Lo scenario della demo si prepara dall'interfaccia, come indicato nel copione.
- **I dati si perdono a ogni riavvio**, perché H2 vive nella memoria del processo e lo schema è ricreato (`ddl-auto: create-drop`). Dopo un riavvio va ripetuta la preparazione.
- Senza SMTP configurato nessuna email parte: il link di «Password dimenticata?» compare nel log, in una riga che inizia con `SMTP non configurato`.

### Provare lo scenario della Sprint Review S3

Il [copione della demo S3](docs/reviews/S3-copione-demo.md) porta passo per passo, con account, URL, dati d'esempio e risultato atteso, dal sollecito del Banco per una scheda trimestrale non inviata fino al riepilogo e al CSV aggiornati. Le [evidenze tecniche S3](docs/reviews/S3-evidenze-tecniche-2026-12-01.md) registrano build, test, copertura, CI e limiti sullo stesso commit.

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
