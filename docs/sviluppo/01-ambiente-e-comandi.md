# Ambiente e comandi

> **Versione 0.1 dell'11/11/2026** · Stato: **proposta, da validare con il gruppo** · Fonti: [pom.xml](../../pom.xml), [application.yml](../../src/main/resources/application.yml), [build.yml](../../.github/workflows/build.yml), [ADR-004](../adr/ADR-004-strategia-di-persistenza.md), [README](../../README.md).

Questa guida porta da un PC senza strumenti a una build che passa. Le istruzioni sono per Windows, macOS e Linux.

## 1. Che cosa serve

| Strumento | Versione | Perché |
| --- | --- | --- |
| Java (JDK) | 21 | Il progetto è compilato per Java 21 (`java.version` in `pom.xml`). La CI usa Temurin 21. |
| Maven | 3.9 o successiva | Compila il progetto ed esegue i test. |
| Git | recente | Per clonare la repository e inviare le modifiche. |
| IDE con supporto Lombok | IntelliJ IDEA, VS Code con Extension Pack for Java, Eclipse con l'agente Lombok | Il progetto usa Lombok ([ADR-002](../adr/ADR-002-spring-mvc-thymeleaf.md)). Maven non ha bisogno di nulla, ma l'IDE deve avere l'annotation processing attivo. |

Non serve installare un database. Vedi la sezione 5.

### Windows

Apri PowerShell oppure il terminale di Git Bash.

1. Installa il JDK 21:

   ```powershell
   winget install EclipseAdoptium.Temurin.21.JDK
   ```

2. Installa Maven 3.9: vai su <https://maven.apache.org/download.cgi>, scarica l'archivio binario (`apache-maven-3.9.x-bin.zip`) ed estrailo in una cartella, per esempio `C:\tools\apache-maven-3.9.x`.
3. Aggiungi la cartella `bin` di Maven alla variabile d'ambiente `Path` del tuo utente. Apri poi un nuovo terminale: quello già aperto non vede la modifica.

### macOS

Con [Homebrew](https://brew.sh) installato:

```bash
brew install --cask temurin@21
brew install maven
```

### Linux

Con i pacchetti della distribuzione, per esempio su Debian o Ubuntu recenti:

```bash
sudo apt install openjdk-21-jdk maven
```

Se `mvn -v` (sezione 2) mostra una Maven più vecchia della 3.9, installa Maven come su Windows, dallo zip binario.

## 2. Controllo delle versioni

```bash
java -version
mvn -v
```

- `java -version` deve mostrare la versione `21`.
- `mvn -v` deve mostrare Maven `3.9` o successiva, e Java `21`. Se mostra un'altra Java, vedi la sezione 6.

## 3. Comandi

Lancia i comandi dalla cartella della repository, quella che contiene `pom.xml`.

| Comando | Che cosa fa |
| --- | --- |
| `mvn verify` | Compila il codice, esegue tutti i test e i test di architettura. Va eseguito prima di ogni PR. Oggi esegue 74 test. |
| `mvn spring-boot:run` | Avvia l'applicazione su `http://localhost:8080/`. Per fermarla: `Ctrl+C` nel terminale. |
| `mvn -Dtest=NomeClasse test` | Esegue solo le classi di test indicate, per esempio `mvn -Dtest=HomeControllerTests test`. |

I 74 test di `mvn verify` sono in quindici classi:

| Classe | Test | Che cosa controlla |
| --- | --- | --- |
| `ApiContractsTests` | 7 | Che i contratti API dei moduli esistano e non espongano dati identificativi |
| `ModuleRulesTests` | 8 | Che ogni regola di architettura funzioni su codice corretto e su codice che la viola |
| `ProductionArchitectureTests` | 3 | Che il codice di produzione rispetti le dependency rules |
| `PersistenceConfigurationTests` | 3 | Che la persistenza usi H2 in memoria e che la console H2 sia spenta |
| `PicusApplicationTests` | 1 | Che il contesto Spring si avvii |
| `HomeControllerTests` | 2 | Che la pagina iniziale risponda in UTF-8 e che richieda il login |
| `DatabaseLoginTests` | 8 | Login a database con username o email, password salvata come hash, utenti di prova e due OPT diverse |
| `CurrentUserServiceTests` | 5 | Utente corrente con ruolo e organizzazione, ed eccezione senza utente autenticato |
| `UserAccountTests` | 8 | Regole dell'account: niente `@` nello username, organizzazione solo e sempre per gli Operatori OPT, username ed email salvati in minuscolo, cambio password |
| `PasswordServiceTests` | 6 | Regola della nuova password: password attuale corretta, da 12 a 64 caratteri, al massimo 72 byte, diversa dalla precedente |
| `PasswordChangeFlowTests` | 5 | Cambio obbligatorio al primo accesso: rimando a `/account/password`, cambio, nuovo login; gli utenti di prova non sono rimandati |
| `PasswordResetTokenTests` | 3 | Il link di reset vale fino alla scadenza e una sola volta |
| `PasswordResetServiceTests` | 8 | Richiesta di reset (nessun segnale se l'account non esiste), link con token salvato come hash, scadenza, uso singolo, un nuovo link annulla i precedenti |
| `MailResetLinkSenderTests` | 2 | Invio dell'email se c'è un server SMTP, altrimenti link nel log |
| `PasswordResetFlowTests` | 5 | Reset completo dalla pagina di login: richiesta, link, nuova password, nuovo login, link non riutilizzabile |

Per eseguire più classi insieme, separale con una virgola: `mvn -Dtest=ServiceRequestTests,RequestNoteTests test`.

### Accesso all'applicazione

L'applicazione richiede il login: ogni pagina, anche quella iniziale, reindirizza alla pagina di accesso di Spring Security (`/login`). Si entra con lo username oppure con l'email (US-02). Per la demo locale ci sono cinque utenti di prova, uno per ruolo più una seconda OPT per provare l'isolamento tra organizzazioni (AB-01):

| Username | Email | Ruolo | Organizzazione |
| --- | --- | --- | --- |
| `operatore-banco` | `operatore-banco@picus.example` | `OPERATORE_BANCO` | nessuna |
| `operatore-opt` | `operatore-opt@picus.example` | `OPERATORE_OPT` | `11111111-1111-1111-1111-111111111111` |
| `operatore-opt-2` | `operatore-opt-2@picus.example` | `OPERATORE_OPT` | `22222222-2222-2222-2222-222222222222` |
| `operatore-pagato-dal-banco` | `operatore-pagato-dal-banco@picus.example` | `OPERATORE_PAGATO_DAL_BANCO` | nessuna |
| `amministratore-account` | `amministratore-account@picus.example` | `AMMINISTRATORE_ACCOUNT` | nessuna |

La password è `picus-demo`, impostata nella proprietà `picus.security.demo-password` di `src/main/resources/application.yml`. È solo per la demo locale: non usarla in nessun altro ambiente. Gli utenti sono nel database, con la password salvata come hash. `DemoUsersInitializer` li crea a ogni avvio, perché H2 in memoria si svuota. Gli utenti di prova non devono cambiare la password al primo accesso; un account nuovo sì, e finché non lo fa ogni pagina rimanda a `/account/password` (ADR-005). Se si dimentica la password, dalla pagina di login si apre "Password dimenticata?". Nella demo locale non c'è un server di posta, quindi il link di reset (valido 30 minuti, una sola volta) compare nel log dell'applicazione, in una riga che inizia con `SMTP non configurato: link di reset per`. Oggi i ruoli non cambiano le pagine visibili: le regole per ruolo arrivano con US-03.

### La pagina iniziale

Con l'applicazione avviata, apri `http://localhost:8080/` e accedi con uno degli utenti della sezione *Accesso all'applicazione*. Deve comparire il titolo PICUS, il sottotitolo *Programma Integrativo Contro Urgenze Sociali* e la frase *Il sistema è attivo.*

## 4. La CI

Il file `.github/workflows/build.yml` esegue `mvn verify` con Java 21 (Temurin) su ogni push su `main` e su ogni PR verso `main`. [CONTRIBUTING.md](../../CONTRIBUTING.md) chiede che i controlli automatici passino prima del merge.

Se la CI è rossa, apri il log del workflow *Build and test* e cerca la prima riga con `ERROR` o `FAILURE`. Se in locale tutto passa e in CI no, controlla la versione di Java.

## 5. Il database

- Il progetto usa **H2 in memoria**: il database vive nella memoria del processo. Non si installa nulla.
- Lo schema viene creato all'avvio (`ddl-auto: create-drop` in `src/main/resources/application.yml`).
- **I dati si perdono a ogni riavvio.** È previsto per lo skeleton.
- La console web di H2 è spenta (`spring.h2.console.enabled: false`).
- Decisione (proposta, [ADR-004](../adr/ADR-004-strategia-di-persistenza.md)): H2 in sviluppo e nei test, PostgreSQL per la produzione, da attivare con un profilo quando si decide l'ambiente di deployment.
- Non scrivere SQL nativo: si usa JPA con Spring Data (ADR-004).

## 6. Problemi comuni

### La porta 8080 è occupata

Se l'avvio si ferma con *Web server failed to start. Port 8080 was already in use*, un altro processo usa la porta. Trovalo prima di chiuderlo, perché può essere un'altra applicazione.

Windows (PowerShell):

```powershell
netstat -ano | findstr :8080
taskkill /PID <numero-pid> /F
```

Il numero PID è l'ultima colonna dell'output di `netstat`. Usa `taskkill` solo sul PID che hai verificato.

macOS e Linux:

```bash
lsof -i :8080
kill <numero-pid>
```

Se non vuoi chiudere il processo, avvia PICUS su un'altra porta. La pagina sarà su `http://localhost:8081/`:

```bash
mvn spring-boot:run -Dspring-boot.run.arguments=--server.port=8081
```

### La versione di Java è sbagliata

Se `mvn -v` mostra una Java diversa da 21, la compilazione fallisce con un errore sulla versione di rilascio. Installa il JDK 21 e controlla che sia quello usato da Maven:

- `JAVA_HOME` deve puntare alla cartella del JDK (quella che contiene `bin`), non alla cartella `bin`.
- Nel `Path` il JDK 21 deve venire prima di altre Java.
- Apri un nuovo terminale dopo ogni modifica.

### Il primo avvio è lento

La prima build scarica le dipendenze da Maven Central e può richiedere diversi minuti. Le build successive sono molto più rapide. Se il download si blocca a lungo, controlla la connessione.

### L'IDE non vede i metodi generati da Lombok

Se `mvn verify` passa ma l'IDE segna come inesistenti getter, costruttori o `log`, l'IDE non esegue Lombok:

- IntelliJ IDEA: *Settings > Build, Execution, Deployment > Compiler > Annotation Processors*, spunta *Enable annotation processing*.
- VS Code: il supporto Lombok è nell'Extension Pack for Java. Dopo la modifica del `pom.xml` esegui *Java: Clean Java Language Server Workspace*.
- Eclipse: installa Lombok lanciando `java -jar lombok.jar` e riavvia.

### Un test di architettura fallisce

Non è un problema dell'ambiente. Vedi la sezione 7 di [02-dove-mettere-il-codice.md](02-dove-mettere-il-codice.md#7-un-test-di-architettura-fallisce).
