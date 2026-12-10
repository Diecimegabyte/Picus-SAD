# Ambiente e comandi

> **Revisione del 17/11/2026 — verifica S2-15/#44** · Stato: **istruzioni verificate sulla baseline indicata nel rapporto, review del gruppo richiesta** · Fonti: [pom.xml](../../pom.xml), [application.yml](../../src/main/resources/application.yml), [application-demo.yml](../../src/main/resources/application-demo.yml), [build.yml](../../.github/workflows/build.yml), [ADR-004](../adr/ADR-004-strategia-di-persistenza.md), [README](../../README.md).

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
| `mvn verify` | Compila il codice, esegue tutti i test e i test di architettura. Va eseguito prima di ogni PR. Il 16/11/2026 esegue 382 test in 56 classi. |
| `mvn spring-boot:run "-Dspring-boot.run.profiles=demo"` | Avvia l'applicazione in modalità demo locale su `http://localhost:8081/` (con utenti, dati demo e server SMTP di test definiti in `application-demo.yml`). Per fermarla: `Ctrl+C` nel terminale. |
| `mvn spring-boot:run` | Avvia l'applicazione senza profilo `demo` su `http://localhost:8081/` (carica soltanto le 12 misure standard del catalogo). |
| `mvn -Dtest=NomeClasse test` | Esegue solo le classi di test indicate, per esempio `mvn -Dtest=HomeControllerTests test`. |

Livelli di test, classi principali e conteggi aggiornati: [14-strategia-di-test.md](14-strategia-di-test.md). La tabella per classe che stava qui è stata tolta il 16/11: elencava 74 test in quindici classi e non veniva più aggiornata.

Per eseguire più classi insieme, separale con una virgola: `mvn -Dtest=ServiceRequestTests,RequestNoteTests test`.

### Accesso all'applicazione

L'applicazione richiede il login: ogni pagina, anche quella iniziale, reindirizza alla pagina di accesso di Spring Security (`/login`). Si entra con lo username oppure con l'email (US-02). Avviando l'applicazione con il profilo `demo` (`mvn spring-boot:run "-Dspring-boot.run.profiles=demo"`), per la demo locale ci sono cinque utenti di prova, uno per ruolo più una seconda OPT per provare l'isolamento tra organizzazioni (AB-01):

| Username | Email | Ruolo | Organizzazione |
| --- | --- | --- | --- |
| `operatore-banco` | `operatore-banco@picus.example` | `OPERATORE_BANCO` | nessuna |
| `operatore-opt` | `PICUS_DEMO_OPT_EMAIL` (predefinita `operatore-opt@picus.example`) | `OPERATORE_OPT` | `11111111-1111-1111-1111-111111111111` |
| `operatore-opt-2` | `operatore-opt-2@picus.example` | `OPERATORE_OPT` | `22222222-2222-2222-2222-222222222222` |
| `operatore-pagato-dal-banco` | `operatore-pagato-dal-banco@picus.example` | `OPERATORE_PAGATO_DAL_BANCO` | nessuna |
| `amministratore-account` | `amministratore-account@picus.example` | `AMMINISTRATORE_ACCOUNT` | nessuna |

La password è `picus-demo`, impostata nella proprietà `picus.security.demo-password` di `src/main/resources/application-demo.yml`. È solo per la demo locale: non usarla in nessun altro ambiente. Gli utenti sono nel database, con la password salvata come hash. `DemoUsersInitializer` li crea a ogni avvio con profilo `demo`, perché H2 in memoria si svuota. Gli utenti di prova non devono cambiare la password al primo accesso; un account nuovo sì, e finché non lo fa ogni pagina rimanda a `/account/password` (ADR-005). Se si dimentica la password, dalla pagina di login si apre "Password dimenticata?". Avviando l'applicazione con il profilo `demo` (`mvn spring-boot:run "-Dspring-boot.run.profiles=demo"`) è attivo un server SMTP di test in memoria su `127.0.0.1:3025` (`picus.demo.smtp=true`), così l'email con il link di reset (valido 30 minuti, una sola volta) viene inviata realmente senza scrivere indirizzi email o token nei log applicativi ed è consultabile su `/demo/mail` dall'Amministratore Account. US-03 è integrata: ogni ruolo accede alla propria area e la home contiene il relativo collegamento. La [matrice ruolo-funzione](05-matrice-ruolo-funzione.md) descrive permessi e prove.

All'avvio con profilo `demo` ci sono anche quattro richieste demo dell'OPT Alpha, una per stato: Inviata, In lavorazione, Accettata e Rifiutata (`DemoRequestsInitializer`). Le proposte aperte si vedono nelle aree dei candidati con account: l'accettazione della richiesta Accettata è stata data dall'OPT Beta (`operatore-opt-2`, voce «Proposte ricevute» in `/opt`), mentre la proposta aperta della richiesta «Sostegno psicologico» è all'Operatore demo del Banco (`operatore-pagato-dal-banco`, `/operatore/proposals`). Ci sono anche le dichiarazioni demo delle misure erogate con fasce orarie (`DemoOfferedMeasuresInitializer`): l'OPT Alpha eroga Accoglienza e ascolto (lunedì e mercoledì) ed Educativa alimentare (giovedì), l'OPT Beta Sostegno scolastico (martedì e venerdì); la proprietà `picus.demo.offered-measures=false` le disattiva.

Per la rendicontazione trimestrale, `DemoReportingInitializer` (`picus.demo.reporting=true` in `application-demo.yml`, disattivabile con `picus.demo.reporting=false`) precarica dati fittizi sui tre trimestri precedenti già chiusi rispetto al trimestre corrente: consegne di Sezione 1 per `OPT Alpha`, `OPT Beta` e alcune OPT demo (tutte inviate nei due trimestri meno recenti; mix di inviata, bozza e mancante nell'ultimo trimestre chiuso) e tre schede trimestrali per `operatore-pagato-dal-banco` (due inviate — una nei termini e una oltre scadenza — e una in bozza sull'ultimo trimestre chiuso). In questo modo lo storico, la dashboard scadenze e solleciti (`US-18`), e il riepilogo consolidato con export CSV (`US-17`) mostrano subito dati coerenti senza compilazioni manuali; i conteggi delle richieste nel riepilogo portale riflettono solo le richieste presenti nei rispettivi trimestri.

### La pagina iniziale

Con l'applicazione avviata, apri `http://localhost:8081/` e accedi con uno degli utenti della sezione *Accesso all'applicazione*. Non c'è una pagina iniziale comune: dopo il login, e aprendo `/`, ogni ruolo arriva direttamente alla propria area (`/opt`, `/banco`, `/operatore`, `/admin`).

### Configurazione tramite variabili d'ambiente

Spring Boot legge le variabili del processo, che prevalgono sui valori di `application.yml` e `application-demo.yml`:

| Variabile | Proprietà | Uso |
| --- | --- | --- |
| `SPRING_PROFILES_ACTIVE` | `spring.profiles.active` | Profili Spring attivi; impostare `demo` per caricare utenti, dati e componenti della demo locale (`application-demo.yml`) |
| `SERVER_PORT` | `server.port` | Porta HTTP, o HTTPS se è configurato il keystore; predefinita 8081 |
| `SERVER_SSL_KEY_STORE`, `SERVER_SSL_KEY_STORE_PASSWORD`, `SERVER_SSL_KEY_STORE_TYPE` | `server.ssl.*` | Accendono il TLS in Spring Boot con un keystore PKCS12 fuori dal repository (#157). Procedura nella sezione *HTTPS* qui sotto |
| `PICUS_REQUIRE_HTTPS` | `picus.security.require-https` | `true` nell'esercizio: ogni richiesta HTTP viene rimandata a HTTPS, il cookie di sessione diventa `Secure` e `PICUS_BASE_URL` deve essere un indirizzo `https://` completo di host e senza barra finale (per esempio `https://picus.example`), altrimenti l'avvio si ferma. Predefinita `false` (#157) |
| `PICUS_HTTP_REDIRECT_PORT` | `picus.security.http-redirect-port` | Porta HTTP aggiuntiva che rimanda alla porta HTTPS, solo con il TLS in Spring Boot. Predefinita `0`, nessuna porta aggiuntiva |
| `SERVER_FORWARD_HEADERS_STRATEGY` | `server.forward-headers-strategy` | `native` solo dietro un reverse proxy fidato che termina il TLS: schema e IP del client arrivano da `X-Forwarded-*`, accettati solo da indirizzi interni |
| `PICUS_SESSION_COOKIE_SECURE` | `server.servlet.session.cookie.secure` | Cookie di sessione `Secure`; predefinita uguale a `PICUS_REQUIRE_HTTPS` (#157, #176) |
| `PICUS_LOGIN_MAX_FAILURES`, `PICUS_LOGIN_WINDOW`, `PICUS_LOGIN_LOCK_DURATION` | `picus.security.login-attempts.*` | Blocco dopo troppi accessi falliti per coppia username e IP; predefiniti 5 errori in 15 minuti, blocco di 15 minuti (#157) |
| `PICUS_RATE_LIMIT_ENABLED`, `PICUS_RATE_LIMIT_MAX_REQUESTS`, `PICUS_RATE_LIMIT_WINDOW` | `picus.rate-limit.*` | Limite generale di richieste per IP con risposta 429; predefiniti attivo, 300 richieste al minuto, file statici esclusi (#157) |
| `SERVER_ADDRESS` | `server.address` | Indirizzo di ascolto; per una prova locale usare `127.0.0.1` |
| `SPRING_DATASOURCE_URL` | `spring.datasource.url` | URL JDBC; la demo usa H2 in memoria |
| `PICUS_SECURITY_BOOTSTRAP_ADMIN_USERNAME`, `PICUS_SECURITY_BOOTSTRAP_ADMIN_EMAIL`, `PICUS_SECURITY_BOOTSTRAP_ADMIN_PASSWORD` | `picus.security.bootstrap-admin.*` | Creano il primo `AMMINISTRATORE_ACCOUNT` su un database vuoto fuori dal profilo `demo` (`BootstrapAdminInitializer`); ignorate se esiste già un amministratore |
| `PICUS_SECURITY_DEMO_PASSWORD` | `picus.security.demo-password` | Password del seed nel nuovo database demo (`application-demo.yml`); valore predefinito fittizio `picus-demo` |
| `PICUS_BASE_URL` | `picus.base-url` | Indirizzo usato nei link delle email. Predefinito `http://localhost:8081`; nell'esercizio l'URL pubblico `https://` |
| `PICUS_MAIL_FROM` | `picus.mail.from` | Mittente del reset e degli avvisi. Predefinito fittizio `noreply@picus.example` |
| `SPRING_MAIL_HOST`, `SPRING_MAIL_PORT`, `SPRING_MAIL_USERNAME`, `SPRING_MAIL_PASSWORD` | `spring.mail.*` | SMTP per reset e avvisi. Il profilo `demo` punta al server di test `127.0.0.1:3025` |
| `SPRING_MAIL_PROPERTIES_MAIL_SMTP_AUTH` | `spring.mail.properties.mail.smtp.auth` | Abilita autenticazione SMTP; `PICUS_SMTP_AUTH` resta supportata come alias |
| `SPRING_MAIL_PROPERTIES_MAIL_SMTP_STARTTLS_ENABLE`, `SPRING_MAIL_PROPERTIES_MAIL_SMTP_STARTTLS_REQUIRED` | `spring.mail.properties.mail.smtp.starttls.*` | Abilitano e richiedono STARTTLS; `PICUS_SMTP_STARTTLS` resta supportata come alias per entrambe |
| `PICUS_DEMO_OPT_EMAIL` | `picus.demo.opt-email` | Indirizzo del team per l'account `operatore-opt` (OPT Alpha) alla sua creazione; predefinito vuoto, quindi usa `operatore-opt@picus.example`. Gli altri account restano su `@picus.example` |
| `PICUS_DEMO_SMTP` | `picus.demo.smtp` | Avvia il server SMTP di test in memoria nella demo locale (`false` predefinito, `true` con profilo `demo`); impostare `false` quando si usa un server SMTP esterno |
| `PICUS_LOGGING_PATH` | `picus.logging.path` | Cartella dei file di log applicativi; predefinita `logs` |
| `PICUS_LOGGING_MAX_FILE_SIZE` | `picus.logging.max-file-size` | Dimensione massima del singolo file prima della rotazione; predefinita `10MB` |
| `PICUS_LOGGING_MAX_HISTORY` | `picus.logging.max-history` | Giorni di conservazione degli archivi ruotati; predefinito `30` |
| `PICUS_LOGGING_TOTAL_SIZE_CAP` | `picus.logging.total-size-cap` | Limite complessivo dello spazio occupato dai log; predefinito `500MB` |

Il file `.env` è ignorato da Git, ma **non viene caricato automaticamente**. Impostare le variabili nel terminale o nella configurazione di avvio dell'IDE. Le credenziali reali restano fuori dai file tracciati.

`PICUS_DEMO_OPT_EMAIL` viene usata quando il seed crea `operatore-opt`. Se l'account esiste già in un database persistente, il seed non ne cambia l'indirizzo: aggiornarlo tramite l'amministrazione account oppure ricrearlo.

Esempio macOS/Linux, dopo `mvn clean verify`; le variabili valgono per questo solo processo:

```sh
SPRING_PROFILES_ACTIVE=demo \
SERVER_PORT=8081 SERVER_ADDRESS=127.0.0.1 \
SPRING_DATASOURCE_URL=jdbc:h2:mem:picus_locale \
PICUS_BASE_URL=http://127.0.0.1:8081 \
java -jar target/picus-0.0.1-SNAPSHOT.jar
```

In PowerShell, usare un terminale dedicato alla demo:

```powershell
$env:SPRING_PROFILES_ACTIVE = "demo"
$env:SERVER_PORT = "8081"
$env:SERVER_ADDRESS = "127.0.0.1"
$env:SPRING_DATASOURCE_URL = "jdbc:h2:mem:picus_locale"
$env:PICUS_BASE_URL = "http://127.0.0.1:8081"
java -jar target/picus-0.0.1-SNAPSHOT.jar
```

Aprire `http://127.0.0.1:8081/login` e fermare il processo con `Ctrl+C`. I test ordinari usano configurazione e password demo predefinite: eseguire `mvn verify` in un terminale senza override personalizzati. La variabile della password riguarda il seed; non modifica la password di account già presenti.

La [verifica S2-15](15-verifica-base-tecnica-s2-15.md) registra il commit provato, i test e l'avvio effettivo del jar con configurazione esterna. H2 in memoria e `create-drop` restano adatti ai dati fittizi della demo; un database da conservare richiede la strategia di ADR-004.

### HTTPS (#157)

Nella demo locale PICUS resta su `http://localhost:8081`. Nell'esercizio risponde solo in HTTPS, in uno di due modi:

* **TLS in Spring Boot**, come chiede la #157: si passa un keystore PKCS12 con le variabili `SERVER_SSL_*` e si imposta `PICUS_REQUIRE_HTTPS=true`. Con `PICUS_HTTP_REDIRECT_PORT` l'app apre anche una porta HTTP che rimanda alla porta HTTPS.
* **Dietro un reverse proxy fidato** che termina il TLS (proposta di [ADR-014](../adr/ADR-014-ambiente-di-collaudo-e-produzione.md)): nessun keystore, `SERVER_FORWARD_HEADERS_STRATEGY=native` e `PICUS_REQUIRE_HTTPS=true`. Il proxy deve scrivere `X-Forwarded-For` e `X-Forwarded-Proto`; Tomcat li accetta solo da indirizzi interni (loopback e reti private), quindi un client non può falsificarli per aggirare i limiti.

In entrambi i casi: le richieste HTTP vengono rimandate a HTTPS, le risposte HTTPS hanno `Strict-Transport-Security`, il cookie di sessione è `Secure` e `PICUS_BASE_URL` deve essere un indirizzo `https://` completo di host e senza barra finale (per esempio `https://picus.example`). Il keystore e la sua password non vanno mai nel repository: `*.p12` è ignorato da Git.

**Certificato self-signed per la demo.** Il browser mostra un avviso, perché nessuna autorità lo garantisce: va bene solo per provare HTTPS in locale. In PowerShell, fuori dalla cartella del progetto:

```powershell
$env:PICUS_KEYSTORE_PASSWORD = [System.Net.NetworkCredential]::new('', (Read-Host 'Password del keystore' -AsSecureString)).Password
keytool -genkeypair -alias picus -keyalg RSA -keysize 2048 -storetype PKCS12 -keystore "$HOME\picus-demo.p12" -storepass $env:PICUS_KEYSTORE_PASSWORD -dname "CN=localhost" -ext "SAN=dns:localhost,ip:127.0.0.1" -validity 365
```

Poi, nello stesso terminale, dopo `mvn clean verify`:

```powershell
$env:SERVER_PORT = "8443"
$env:SERVER_SSL_KEY_STORE = "$HOME\picus-demo.p12"
$env:SERVER_SSL_KEY_STORE_PASSWORD = $env:PICUS_KEYSTORE_PASSWORD
$env:SERVER_SSL_KEY_STORE_TYPE = "PKCS12"
$env:PICUS_REQUIRE_HTTPS = "true"
$env:PICUS_HTTP_REDIRECT_PORT = "8081"
$env:PICUS_BASE_URL = "https://localhost:8443"
$env:SPRING_PROFILES_ACTIVE = "demo"
java -jar target/picus-0.0.1-SNAPSHOT.jar
```

Aprire `http://localhost:8081/login`: il browser viene portato su `https://localhost:8443/login`. `HttpsServerTests` fa la stessa prova in automatico, con un keystore generato da `keytool` durante il test.

**Certificato di una CA, quando ci sarà un dominio.** Serve un nome di dominio che punti al server (dipende dall'hosting, AB-04). Con [Let's Encrypt](https://letsencrypt.org/) e `certbot certonly --standalone -d <dominio>` si ottengono `fullchain.pem` e `privkey.pem`. Spring Boot li legge direttamente, senza convertirli: `SERVER_SSL_CERTIFICATE=file:/etc/letsencrypt/live/<dominio>/fullchain.pem` e `SERVER_SSL_CERTIFICATE_PRIVATE_KEY=file:/etc/letsencrypt/live/<dominio>/privkey.pem`, al posto delle variabili del keystore. In alternativa si converte in PKCS12 con `openssl pkcs12 -export -in fullchain.pem -inkey privkey.pem -out picus.p12 -name picus`. Il certificato dura 90 giorni: dopo il rinnovo automatico di certbot va riavviata l'app, oppure si usa un bundle SSL di Spring Boot con `reload-on-update`. `PICUS_BASE_URL` diventa `https://<dominio>`.

### Primo accesso senza profilo `demo` (database vuoto)

Avviando l'applicazione senza il profilo `demo`, vengono caricate soltanto le 12 misure standard del catalogo (`CatalogMeasuresInitializer`) e nessun account. Per creare il primo `AMMINISTRATORE_ACCOUNT` (`#158`), valorizzare tutte e tre le variabili di bootstrap al primo avvio:

```powershell
$env:PICUS_SECURITY_BOOTSTRAP_ADMIN_USERNAME = "admin-iniziale"
$env:PICUS_SECURITY_BOOTSTRAP_ADMIN_EMAIL = "admin@picus.example"
$env:PICUS_SECURITY_BOOTSTRAP_ADMIN_PASSWORD = "PasswordSicura123!"
try {
    mvn spring-boot:run
} finally {
    Remove-Item Env:PICUS_SECURITY_BOOTSTRAP_ADMIN_USERNAME
    Remove-Item Env:PICUS_SECURITY_BOOTSTRAP_ADMIN_EMAIL
    Remove-Item Env:PICUS_SECURITY_BOOTSTRAP_ADMIN_PASSWORD
}
```

Al primo login l'amministratore viene reindirizzato a `/account/password` per impostare una password personale (`ADR-005`) e può poi creare gli altri account da `/admin`. Se nel database esiste già un `AMMINISTRATORE_ACCOUNT`, le variabili vengono ignorate.

### Prova email per la demo

Per la demo del 17 dicembre usa il server SMTP locale, con gli account fittizi già disponibili. Da PowerShell, in un terminale senza configurazione SMTP esterna:

```powershell
mvn spring-boot:run "-Dspring-boot.run.profiles=demo"
```

1. Accedi come `operatore-banco` e invia una comunicazione di prova a OPT Alpha, per esempio tramite un gruppo che contiene solo OPT Alpha. Usa un oggetto istituzionale e dati fittizi.
2. In una seconda sessione, accedi come `amministratore-account` e apri [la casella SMTP di prova](http://localhost:8081/demo/mail). Aggiorna la pagina per vedere l'avviso destinato a `operatore-opt@picus.example`, con oggetto e URL.
3. Copia l'URL dalla mail e aprilo in una sessione di `operatore-opt`. Il testo completo è visibile nella piattaforma, dove puoi anche confermare la lettura.
4. Per mostrare l'altro evento, crea una nuova proposta indirizzata a OPT Alpha da una pratica di un'altra OPT per una misura offerta da Alpha. La casella locale mostra il riferimento, la misura e il link alle proposte.

I dati precaricati all'avvio non generano avvisi. Il recapito degli avvisi avviene dopo il commit con una coda in memoria. Se l'app viene arrestata o il recapito fallisce non è previsto un ritentativo automatico.

### Collaudo con un relay esterno

Per il collaudo futuro della #169, usa il profilo `demo` (con `PICUS_DEMO_SMTP = 'false'`, così viene creato anche l'account di prova `operatore-opt` con l'email indicata da `PICUS_DEMO_OPT_EMAIL`) e una casella Gmail dedicata con verifica in due passaggi e una password per app. In un terminale PowerShell dedicato, dopo la build, imposta la configurazione per il solo processo.

```powershell
$env:SPRING_PROFILES_ACTIVE = 'demo'
$env:SPRING_MAIL_HOST = 'smtp.gmail.com'
$env:SPRING_MAIL_PORT = '587'
$env:SPRING_MAIL_USERNAME = Read-Host 'Casella Gmail dedicata'
$env:PICUS_MAIL_FROM = $env:SPRING_MAIL_USERNAME
$env:PICUS_DEMO_OPT_EMAIL = Read-Host 'Indirizzo della casella team per operatore-opt'
$env:PICUS_SMTP_AUTH = 'true'
$env:PICUS_SMTP_STARTTLS = 'true'
$env:PICUS_DEMO_SMTP = 'false'
$env:SERVER_ADDRESS = '127.0.0.1'
$env:PICUS_BASE_URL = Read-Host 'URL pubblico HTTPS dell’app (o http://localhost:8081 per prova locale)'
$env:SPRING_MAIL_PASSWORD = [System.Net.NetworkCredential]::new('', (Read-Host 'Password per app SMTP' -AsSecureString)).Password
try {
    java -jar target/picus-0.0.1-SNAPSHOT.jar
} finally {
    Remove-Item Env:SPRING_MAIL_PASSWORD
    Remove-Item Env:SPRING_PROFILES_ACTIVE
}
```

Il valore della password per app va conservato in un gestore password condiviso con chi gestisce la demo. Il comando la chiede senza mostrarla e la passa a PICUS tramite l'ambiente. Usa valori fittizi nella documentazione e nei test. La CI ordinaria continua a usare un server di test o un mittente finto. Se la demo viene spostata su un server, le credenziali vanno configurate nell'archivio segreti di quell'ambiente. I GitHub Actions Secrets servono solo se un workflow ha bisogno di quelle credenziali.

Dal login, chiedi il reset di `operatore-opt` e verifica ricezione e completamento del reset. Per il test remoto apri il link da un dispositivo diverso attraverso l'endpoint HTTPS configurato; il backend PICUS resta raggiungibile solo dal proxy tramite loopback. Poi prova gli avvisi destinati a OPT Alpha: con il relay esterno gli indirizzi riservati `.example` vengono ignorati.

## 4. La CI

Il file `.github/workflows/build.yml` esegue `mvn verify` con Java 21 (Temurin) su ogni push su `main` e su ogni PR verso `main`. [CONTRIBUTING.md](../../CONTRIBUTING.md) chiede che i controlli automatici passino prima del merge.

Se la CI è rossa, apri il log del workflow *Build and test* e cerca la prima riga con `ERROR` o `FAILURE`. Se in locale tutto passa e in CI no, controlla la versione di Java.

## 5. Il database

- Il progetto usa **H2 in memoria**: il database vive nella memoria del processo. Non si installa nulla.
- Lo schema viene creato all'avvio (`ddl-auto: create-drop` in `src/main/resources/application.yml`).
- **I dati si perdono a ogni riavvio.** È previsto per lo skeleton.
- La console web di H2 è spenta (`spring.h2.console.enabled: false`).
- Decisione (proposta, [ADR-004](../adr/ADR-004-strategia-di-persistenza.md)): H2 in sviluppo e nei test, PostgreSQL proposto per il primo ambiente persistente. Il profilo **Maven** `persistence-spike` serve alle prove H2/PostgreSQL; la configurazione applicativa usa proprietà esterne, senza profili Spring aggiuntivi. Migrazioni e deployment restano attività distinte.
- Non scrivere SQL nativo: si usa JPA con Spring Data (ADR-004).

## 6. Problemi comuni

### «Troppi tentativi non riusciti» o risposta 429

Dopo 5 password sbagliate per lo stesso username dallo stesso computer, l'accesso è sospeso per 15 minuti, anche con la password giusta. Oltre 300 richieste al minuto dallo stesso indirizzo, PICUS risponde `429 Too Many Requests` fino alla fine del minuto. I contatori sono in memoria: in locale basta riavviare l'applicazione. Le soglie si cambiano con le variabili `PICUS_LOGIN_*` e `PICUS_RATE_LIMIT_*` (#157).

### La porta 8081 è occupata

Se l'avvio si ferma con *Web server failed to start. Port 8081 was already in use*, un altro processo usa la porta. Trovalo prima di chiuderlo, perché può essere un'altra applicazione.

Windows (PowerShell):

```powershell
netstat -ano | findstr :8081
taskkill /PID <numero-pid> /F
```

Il numero PID è l'ultima colonna dell'output di `netstat`. Usa `taskkill` solo sul PID che hai verificato.

macOS e Linux:

```bash
lsof -i :8081
kill <numero-pid>
```

Se non vuoi chiudere il processo, avvia PICUS in modalità demo su un'altra porta. La pagina sarà su `http://localhost:8082/`:

```bash
mvn spring-boot:run "-Dspring-boot.run.profiles=demo" "-Dspring-boot.run.arguments=--server.port=8082"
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

### Log applicativi e ricerca errori

In esecuzione l'applicazione scrive i log sia su console sia su file rotante (`logs/picus.log`, archiviati in `logs/archive/picus-YYYY-MM-DD.i.log.gz`). Ogni richiesta HTTP riceve sul server un identificativo di correlazione univoco (riportato nell'header `X-Correlation-Id` e nel pattern dei log come `[cid=...]`).

- **Ricerca di un errore segnalato da un utente:** la pagina di errore mostra il *Codice di riferimento* (correlation ID). Per risalire allo stack trace completo nel log corrente o negli archivi compressi dopo la rotazione:
  ```bash
  # File corrente (Linux/macOS)
  grep "<codice-riferimento>" logs/picus.log

  # Archivi compressi dopo la rotazione (Linux/macOS)
  zgrep "<codice-riferimento>" logs/archive/picus-*.log.gz
  ```
  In Windows PowerShell:
  ```powershell
  Select-String -Path logs/picus.log -Pattern "<codice-riferimento>"
  ```
- **Protezione dei dati personali (`QS-03`, `QS-04`):** password, token di reset, username, indirizzi email, codici fiscali e testi delle richieste non vengono mai scritti nei log applicativi; le operazioni amministrative e gli accessi negati registrano solo identificativi tecnici (`UUID`).