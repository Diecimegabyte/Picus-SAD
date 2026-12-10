# Deployment view

> **Versione 1.0 del 02/12/2026** · Stato: **verificata sul codice, da validare con il gruppo** · Fonti: slide ADD della docente (deployment view), [03-module-view.md](03-module-view.md), [QS-07](../quality-scenarios/QS-07-disponibilita.md), `application.yml`, `pom.xml` e jar di `main` al commit `823af4d`.

> **Revisione del 2 dicembre 2026 (v1.0, #184):** la vista separa l'ambiente **reale** della demo (§2) da quello **previsto** per la produzione (§3), e dice per ogni servizio esterno se è reale, simulato o assente (§4). La baseline dell'11/11 descriveva un solo schema, con HTTPS e un database generico. Il confronto è in [12-verifica-viste-s3.md](12-verifica-viste-s3.md).

La vista risponde alla domanda "dove viene eseguito il software?": mostra nodi, artefatti e percorsi di comunicazione. Gli elementi (dispositivo, server applicativo, database) e la relazione tra loro sono dalle slide (**Fonte**).

## 1. In breve

| Aspetto | Reale: demo locale (K7) | Previsto: produzione |
| --- | --- | --- |
| Artefatto | `picus-0.0.1-SNAPSHOT.jar`, unico | Lo stesso |
| Protocollo dal browser | **HTTP**, porta **8081**, nessun TLS | **HTTPS** ([#157](https://github.com/SAD-2026-UNINA-Projects/picus-G04-NotSoSAD/issues/157)): TLS in Spring Boot con keystore passato da fuori, oppure dietro un reverse proxy fidato. HTTP rimandato a HTTPS, HSTS e cookie `Secure` |
| Database | **H2 in memoria**, dentro la stessa JVM | **PostgreSQL** su un nodo separato ([ADR-004](../adr/ADR-004-strategia-di-persistenza.md), [#158](https://github.com/SAD-2026-UNINA-Projects/picus-G04-NotSoSAD/issues/158)) |
| Schema | Ricreato a ogni avvio (`ddl-auto: create-drop`) | Migrazioni Flyway (K5, AB-08) |
| Dati | Solo fittizi, dai seed (attivi solo con profilo `demo`). **Persi al riavvio** | Persistenti, con backup e prova di ripristino (AB-04). Nessun seed demo attivo |
| Email di reset e avvisi | Con profilo `demo`, server SMTP locale in memoria (`127.0.0.1:3025`) e casella `/demo/mail`. Senza profilo `demo` e senza SMTP esterno, gli invii vengono saltati | Server SMTP esterno ([#169](https://github.com/SAD-2026-UNINA-Projects/picus-G04-NotSoSAD/issues/169)); `/demo/mail` non registrato |
| Stato | **In uso e verificato** | **Non realizzato**: decisione rimandata al primo rilascio reale |

## 2. Ambiente reale: la demo

```mermaid
flowchart LR
  subgraph PC["Computer di chi presenta"]
    BR["Browser"]
    subgraph JVM["Una JVM, Java 21"]
      JAR["picus.jar, Spring Boot 3.5.6, Tomcat embedded<br/>identity, organizations, catalog, providers,<br/>requests, communications, reporting<br/>e il guscio shell"]
      DB[("H2 in memoria<br/>jdbc:h2:mem:picus")]
      SMTP["Server SMTP demo in memoria<br/>127.0.0.1:3025 (profilo demo)"]
    end
  end
  BR -->|"HTTP, porta 8081"| JAR
  JAR -->|"JDBC, stesso processo"| DB
  JAR -->|"SMTP locale, profilo demo"| SMTP
```

| Nodo o elemento | Contenuto | Dove si vede |
| --- | --- | --- |
| Browser | Pagine Thymeleaf servite dalla stessa applicazione, script statici locali. Nessun frontend separato e nessuna risorsa da altri siti | `src/main/resources/templates`, `static` |
| JVM con `picus.jar` | Tutti e sette i moduli funzionali attivi, più `shell`, in un solo processo | `target/picus-0.0.1-SNAPSHOT.jar` |
| H2 in memoria | 27 tabelle, tutte nello stesso schema; ogni tabella ha un solo modulo proprietario ([module view §1](03-module-view.md#1-moduli)). Console disattivata | `application.yml`, `spring.datasource.url` |
| Catalogo base e seed demo | `CatalogMeasuresInitializer` carica sempre le 11 misure ministeriali e *«Altro da definire»*. Con profilo `demo`, 11 seed ricreano a ogni avvio account, organizzazioni, erogatori, gruppi e — se abilitati dalle proprietà `picus.demo.*` — offerte, richieste, comunicazioni e tre trimestri di rendicontazione | `CatalogMeasuresInitializer`; classi `Demo*` con `@Profile("demo")` |

Avvio in modalità demo: `java -jar target/picus-0.0.1-SNAPSHOT.jar --spring.profiles.active=demo`, poi `http://localhost:8081` (senza profilo `demo` l'applicazione si avvia a database pulito con le sole misure ministeriali). Il server ascolta su tutte le interfacce: per accettare solo connessioni dallo stesso computer si aggiunge `--server.address=127.0.0.1`.

**Conseguenza da ricordare in demo:** chiudere il processo cancella tutto quello che è stato fatto. Al riavvio si torna ai soli dati dei seed.

## 3. Ambiente previsto per la produzione

Non esiste ancora. Si disegna per mostrare che cosa cambia e che cosa no.

```mermaid
flowchart LR
  subgraph DEV["Dispositivo dell'utente"]
    BR["Browser"]
  end
  subgraph APP["Server applicativo, una JVM"]
    JAR["picus.jar<br/>stesso artefatto,<br/>senza dati demo"]
  end
  subgraph DBN["Nodo database"]
    DB[("PostgreSQL")]
  end
  SMTP["Server SMTP"]
  BR -->|"HTTPS"| JAR
  JAR -->|"JDBC"| DB
  JAR -->|"SMTP per reset e avvisi US-30"| SMTP
```

**Fonte** (slide): in produzione il database può stare su un server separato; in sviluppo applicazione e database possono stare sulla stessa macchina, ma la relazione logica di deployment non cambia. PICUS la rispetta. Indirizzo del database, porta, indirizzo pubblico e SMTP si passano da fuori (`SPRING_DATASOURCE_URL`, `SERVER_PORT`, `PICUS_BASE_URL`, `SPRING_MAIL_*`), senza profili infrastrutturali Spring (ADR-004): non attivando il profilo `demo`, i seed fittizi, il server SMTP in memoria e l'endpoint `/demo/mail` restano disabilitati nel binario.

**Che cosa manca nel codice.** Isolati i seed demo dietro `@Profile("demo")` e introdotta la creazione del primo `AMMINISTRATORE_ACCOUNT` tramite variabili d'ambiente (`PICUS_SECURITY_BOOTSTRAP_ADMIN_*`), per l'uso con dati reali mancano ancora le migrazioni Flyway in sostituzione di `ddl-auto` ([#158](https://github.com/SAD-2026-UNINA-Projects/picus-G04-NotSoSAD/issues/158)).

**HTTPS e limiti ([#157](https://github.com/SAD-2026-UNINA-Projects/picus-G04-NotSoSAD/issues/157)).** Il codice è pronto per i due modi di terminare il TLS. Con il TLS in Spring Boot si passa un keystore PKCS12 con le variabili `SERVER_SSL_*`, mai nel repository, e una porta HTTP aggiuntiva rimanda a HTTPS. Dietro un reverse proxy fidato, come propone [ADR-014](../adr/ADR-014-ambiente-di-collaudo-e-produzione.md), si imposta `SERVER_FORWARD_HEADERS_STRATEGY=native`. In entrambi i casi `PICUS_REQUIRE_HTTPS=true` rimanda HTTP a HTTPS, rende `Secure` il cookie di sessione e richiede un `PICUS_BASE_URL` `https` assoluto con host. Restano da decidere dominio e certificato reale, che dipendono dall'hosting (procedura in [01-ambiente-e-comandi.md](../sviluppo/01-ambiente-e-comandi.md), sezione HTTPS). L'app limita anche le richieste abusive: blocco dopo 5 accessi falliti per username e IP e 300 richieste al minuto per IP, con contatori in memoria validi per l'unica istanza (ADR-001).

**Che cosa è già provato su PostgreSQL.** Lo spike di persistenza in CI crea lo schema su PostgreSQL 18.7 e prova richieste, proposte, notifiche ed erogatori ([11-spike-persistenza.md](11-spike-persistenza.md)). Per `communications` e `reporting` non c'è ancora una prova di scrittura e rilettura (#180, piano finale S3). Non è quindi corretto dire che PICUS «gira su PostgreSQL».

## 4. Servizi esterni: reali, simulati, assenti

| Servizio | Nella demo | In produzione |
| --- | --- | --- |
| Server SMTP | Nel profilo predefinito senza `spring.mail.host`, la consegna è disattivata e i link di reset non finiscono nei log. Il profilo `demo` attiva il server SMTP locale in memoria su `127.0.0.1:3025`, consegnando anche senza relay esterno alla casella `/demo/mail`, consultabile dall'Amministratore Account. Con relay esterno configurato, `MailResetLinkSender` invia email reali a `operatore-opt` usando `PICUS_DEMO_OPT_EMAIL`; il reset mostra la stessa risposta a tutti (QS-02) | Relay SMTP, configurato con variabili d'ambiente, per reset e avvisi (ADR-005, ADR-007). Testo, allegati e stati di lettura restano nella Web App |
| Portale del Ministero | **Assente.** PICUS produce pagina e CSV; il Banco li copia a mano nel portale (US-17) | Uguale: nessuna integrazione prevista |
| SAP del Banco | **Assente.** Si carica a mano un file CSV (US-19), su un tracciato ipotizzato (OQ-05) | Uguale |
| Confini dei comuni (ISTAT) | Dati statici dentro il jar, nessuna chiamata | Uguale |

Le comunicazioni del Banco, l'apertura e la conferma di lettura sono **reali**: non passano da servizi esterni, sono righe nel database dell'applicazione.

**Comportamento con SMTP indisponibile.** Il reset attende il tentativo SMTP con timeout e mantiene la risposta generica se l'invio fallisce. Gli avvisi US-30 attendono il commit e usano una coda in memoria separata dalla richiesta del Banco. Un invio fallito viene registrato con il solo identificativo dell'evento.

## 5. Legame con gli scenari di qualità

* **Un solo artefatto e una sola JVM** semplificano il rilascio (driver "Two-week iterations") ma sono un punto singolo di guasto per QS-07. Il committente tollera fermi di alcune ore o, eccezionalmente, di un paio di giorni (PDF 01 §7, C9); la soglia di ripristino sotto i 15 minuti resta un'ipotesi. Con H2 in memoria il ripristino dei dati **non è dimostrabile**.
* **HTTPS** protegge credenziali e dati in transito (QS-01). Nella demo locale resta spento: è accettabile perché il traffico resta sul computer e i dati sono fittizi. Per l'uso reale si accende con la configurazione (#157): senza `PICUS_REQUIRE_HTTPS=true` e un certificato non si va in esercizio.
* **Blocco dei login falliti e limite per IP** rallentano chi prova le password a ripetizione o inonda l'app di richieste (QS-01, QS-07). Le soglie sono ipotesi ([05-matrice-ruolo-funzione.md](../sviluppo/05-matrice-ruolo-funzione.md)).
* **QS-08** non richiede deployment: il catalogo sta nel database e si modifica senza rilasciare un nuovo `picus.jar`.

## 6. Non deciso

Restano nell'[architecture backlog](07-architecture-backlog.md) (AB-04, AB-08): dove ospitare `picus.jar` e il database, backup e ripristino, certificati e dominio, più ambienti (test, collaudo), monitoraggio della disponibilità ed eventuale ridondanza. Dominio e certificato reale dipendono dalla scelta dell'hosting; il codice per HTTPS è pronto (#157). La issue aperta è #169.

## 7. Versioni distribuite

Il PDF `docs/Diagrams/PICUS — Deployment View.pdf` è del 18/11/2026: mostra cinque moduli, sei seed e la porta 8080/8081. È una **baseline storica** ([elenco](../Diagrams/README.md)). Fa fede questo documento.
