# ADR-013 — Dove vivono gli aspetti trasversali: sicurezza HTTP, persistenza reale e dati demo

**Stato:** Proposto il 07/12/2026, da validare con il gruppo prima di iniziare [#157](https://github.com/SAD-2026-UNINA-Projects/picus-G04-NotSoSAD/issues/157), [#158](https://github.com/SAD-2026-UNINA-Projects/picus-G04-NotSoSAD/issues/158) e [#176](https://github.com/SAD-2026-UNINA-Projects/picus-G04-NotSoSAD/issues/176).

**Data:** 07/12/2026. Rivista l'08/12/2026 dopo la prima review: mappa allineata a `main` dopo la PR #251, listener dei login, avvio senza SMTP, ordine delle migrazioni e delle fasi di #158.

**Chi decide:** il gruppo G04 nella review della PR che introduce questo documento. Il PO conferma i due punti che toccano il committente (proxy esterno e rimozione dei dati demo).

**Ambito:** #157 (HTTPS e rate limiting), #158 (PostgreSQL, Flyway, dati demo), #176 (sessione, header, log). Estende [ADR-003](ADR-003-struttura-interna-dei-moduli.md), [ADR-004](ADR-004-strategia-di-persistenza.md) e [ADR-005](ADR-005-approccio-di-autenticazione.md). Collegata a [#170](https://github.com/SAD-2026-UNINA-Projects/picus-G04-NotSoSAD/issues/170), [#169](https://github.com/SAD-2026-UNINA-Projects/picus-G04-NotSoSAD/issues/169), [#173](https://github.com/SAD-2026-UNINA-Projects/picus-G04-NotSoSAD/issues/173) e a [13-protezione-dati.md](../architecture/13-protezione-dati.md).

## Contesto

Le tre issue non aggiungono funzioni per un ruolo. Cambiano il modo in cui ogni richiesta HTTP entra nell'applicazione e il modo in cui i dati sopravvivono al riavvio. Toccano quindi tutti i moduli, e la domanda che le blocca è dove mettere il codice:

* in un **nuovo modulo** dedicato alla sicurezza o alla piattaforma;
* in un **modulo esistente usato come contenitore unico**, per esempio `requests`, che è il modulo più grande;
* nel **modulo che possiede già il concetto**, distribuendo il lavoro.

Vincoli da rispettare:

* **MVC e strati ([ADR-002](ADR-002-spring-mvc-thymeleaf.md), ADR-003).** I controller in `web` non contengono regole e non accedono ai repository. Le regole stanno in `application` e `domain`, la tecnologia in `infrastructure`.
* **Dependency rules verificate da ArchUnit** (`ProductionArchitectureTests`). L'ordine è `organizations` < `identity` < `catalog` < `providers` < `requests` < `reporting`. `shell` e `shared.domain` hanno recinti chiusi. Nessun modulo può dipendere da `requests` tranne `reporting`.
* **Spring Security sta già in `identity`.** `SecurityConfiguration`, `ActiveAccountFilter`, `PasswordChangeRequiredFilter`, `MailResetLinkSender` e `DemoSmtpServer` sono in `identity.infrastructure` (ADR-005).
* **Parte di #176 è già in `main`** (PR #251): cookie e timeout di sessione, rotazione della sessione al login, header di sicurezza, mascheramento dei dati personali nei log e cifratura AES-GCM di alcune colonne. Le misure che richiedono l'esercizio vero si accendono con variabili d'ambiente (`PICUS_SESSION_COOKIE_SECURE`, `PICUS_REQUIRE_CONFIGURED_ENCRYPTION_KEY`), non con il profilo.
* **Filtri HTTP tecnici in `shell.web`.** `CorrelationIdFilter` ed `ErrorCorrelationAdvice` (#159) stanno lì, anche se `package-info` descrive `shell` come guscio dell'interfaccia.
* **I seed demo sono sparsi in sette moduli.** Diciassette classi `Demo*`: alcune sempre attive, altre accese da una proprietà `picus.demo.*` diversa per ciascuna. Il profilo `demo` esiste già (`application-demo.yml`), mentre ADR-004 scrive ancora «senza profili Spring».
* **Monolite a istanza singola (ADR-001).** Uno stato in memoria, come un contatore di tentativi, vale per un solo processo.
* **Hosting non deciso (AB-04).** Fornitori e localizzazione dei dati li sceglie il titolare ([13-protezione-dati.md](../architecture/13-protezione-dati.md), sezione Hosting e SMTP).

## Decisione

**Nessun nuovo modulo di dominio e nessun contenitore unico.** Ogni aspetto va al modulo che ne possiede il concetto. Ciò che non appartiene a nessun dominio va in un package tecnico, `picus.platform`, che non è un modulo e ha regole ArchUnit proprie.

### 1. Regola di assegnazione

Per decidere dove va una classe trasversale, si risponde a queste domande nell'ordine:

1. **Basta la configurazione?** Allora si scrive in `application.yml` o nel profilo, senza codice. Valgono come esempi TLS, cookie di sessione e timeout.
2. **Riguarda chi è l'utente o come entra?** Allora va in `identity`. Esempi: header di sicurezza, blocco dopo i login falliti, primo Amministratore.
3. **Riguarda i dati di un solo modulo?** Allora va in quel modulo. Esempi: migrazioni delle sue tabelle, i suoi seed demo, la scelta di quali sue colonne cifrare. Un meccanismo tecnico riusato da più moduli senza regole di dominio, come il converter di cifratura o il mascheramento dei log, sta in `shared`. Il modulo decide dove applicarlo.
4. **Riguarda il protocollo HTTP e nessun dominio?** Allora va in `picus.platform`. Esempi: limite generale per IP, connettore che reindirizza da HTTP a HTTPS.

### 2. Mappa delle tre issue

Lo stato si riferisce a `main` dell'08/12/2026 (`3de5772`).

| Aspetto | Issue | Dove | Strato (ADR-003) | Stato in `main` |
| --- | --- | --- | --- | --- |
| TLS, keystore PKCS12, porta HTTPS | #157 | `application.yml` con variabili d'ambiente (`SERVER_SSL_KEY_STORE`, `SERVER_SSL_KEY_STORE_PASSWORD`) | Configurazione, nessun codice | Da fare |
| URL pubblico HTTPS per i link nelle email | #157, #169 | `picus.base-url` in `application.yml`, impostato nell'esercizio con `PICUS_BASE_URL` sull'indirizzo HTTPS pubblico. Mai ricavato dall'header `Host` (password reset poisoning, #169) | Configurazione | Da fare: oggi vale `http://localhost:8081`. Verifica: il link di reset nell'email generata nella configurazione d'esercizio inizia con l'URL HTTPS pubblico |
| Connettore HTTP aggiuntivo che rimanda a HTTPS, `redirectToHttps` | #157 | `picus.platform.web` (`WebServerFactoryCustomizer` di Tomcat) e `identity.infrastructure.SecurityConfiguration` | Infrastruttura tecnica e di `identity` | Da fare |
| CSP, `X-Frame-Options`, `X-Content-Type-Options`, `Referrer-Policy`, `Permissions-Policy` | #176 | `identity.infrastructure.SecurityConfiguration`, nella catena esistente | Infrastruttura di `identity` | Attuato (#251), con `SecurityHardeningHttpTests` |
| HSTS | #157, #176 | Spring Security lo scrive da sé solo sulle richieste HTTPS | Infrastruttura di `identity` | Verifica residua sul deployment HTTPS |
| Blocco dopo N login falliti per username e IP | #157 | Porta `LoginAttempts` in `identity.domain`, implementata da `LoginAttemptService` in `identity.application`. Il listener degli eventi di autenticazione e il controllo al login stanno in `identity.infrastructure` e dipendono solo dalla porta. Così la regola ArchUnit `infrastructureDoesNotDependOnWebOrApplication` resta in CI senza eccezioni | Domain, application e infrastruttura di `identity` | Da fare |
| Limite generale di richieste per IP, risposta 429 | #157 | `picus.platform.web.RateLimitFilter` | Infrastruttura tecnica | Da fare |
| Cookie `HttpOnly`, `SameSite=Lax`, timeout, solo cookie, rotazione al login | #176 | `server.servlet.session.*` in `application.yml` (`PICUS_SESSION_TIMEOUT`), rotazione e sessioni massime in `SecurityConfiguration` | Configurazione e infrastruttura di `identity` | Attuato (#251) |
| Cookie `Secure` | #157, #176 | `PICUS_SESSION_COOKIE_SECURE=true` nella configurazione d'esercizio | Configurazione | Interruttore attuato (#251). Verifica residua sul deployment HTTPS |
| Flyway, baseline, `ddl-auto: validate`, datasource esterno | #158 | `src/main/resources/db/migration`, con una convenzione di nomi per modulo (§4) | Configurazione e SQL | Da fare |
| Primo Amministratore Account senza seed | #158 | `identity.application` (`FirstAdminBootstrap`) | Application di `identity` | Da fare |
| Seed demo | #158 | Restano nel proprio modulo, attivi solo con il profilo `demo` (§3) | Infrastruttura del modulo | Da fare, come ultimo passo di #158 |
| Link e token di reset mai nel log | #176 | `MailResetLinkSender` | Infrastruttura di `identity` | Attuato (`b56d11b`), con il test `PasswordResetFlowTests` anche per SMTP assente o in errore |
| Log senza dati personali | #176 | `shared.infrastructure.MaskingMessageConverter` in `logback-spring.xml` (codice fiscale, email, password, token, CR/LF) | Infrastruttura comune | Attuato (#251). Verifica residua: log di schede e richieste, anche nei percorsi di errore |
| Cifratura di colonne | #176 | Meccanismo in `shared.domain.SensitiveStringConverter` (AES-256-GCM, chiave da `PICUS_DATA_ENCRYPTION_KEY`). Le colonne si scelgono nel modulo proprietario con `@Convert` (`reporting`, `providers`) | Comune, applicato dal modulo | Attuato (#251). Nuova collocazione rispetto alla prima versione di questa ADR, recepita in §1 |
| Avvio senza SMTP | #169, #176 | §3 | Configurazione e infrastruttura di `identity` | Deciso in §3, test da aggiungere |

### 3. Profilo `demo` come unico interruttore

Sostituisce la frase di ADR-004 «senza profili aggiuntivi».

* **Senza profilo** non esistono seed, account con password nota né casella SMTP locale. Senza variabili SMTP l'app parte e l'invio delle email è disattivato, come chiede #169: il reset salta l'invio e il log riporta solo l'avviso.
* **Configurazione d'esercizio.** Le misure che hanno bisogno dell'infrastruttura vera si accendono con variabili d'ambiente, sullo schema già usato in `main` da `PICUS_REQUIRE_CONFIGURED_ENCRYPTION_KEY`: keystore TLS, `PICUS_SESSION_COOKIE_SECURE=true`, `PICUS_BASE_URL` pubblico. L'obbligo di SMTP segue lo stesso schema: con `PICUS_REQUIRE_SMTP=true` (`picus.mail.required`) l'avvio si ferma se manca `spring.mail.host`. Vale quindi solo per una configurazione esplicita di produzione, mai per il profilo predefinito. Un test di contesto copre i due casi: senza obbligo l'app parte con l'invio disattivato, con l'obbligo e senza SMTP il contesto non parte.
* **Con `--spring.profiles.active=demo`** si accendono tutti i seed, `DemoSmtpServer`, `/demo/mail` e HTTP senza TLS per il lavoro in locale.
* Ogni bean `Demo*` (inizializzatori, `DemoSmtpServer`, `DemoMailController`) riceve `@Profile("demo")`, anche quelli oggi sempre attivi. Le classi di supporto come `DemoMailbox` o `DemoAppointments` non cambiano. Le proprietà `picus.demo.*` restano solo dove servono a escludere un pezzo dentro la demo (per esempio `many-opts` per la mappa).
* **Proposta per l'ultima fase di #158:** chiusi i seed dietro il profilo, non serve più cancellarli per avere un avvio pulito. Restano utili alla demo d'esame e ai test end-to-end. Un test di contesto senza profilo verifica che non esista nessun bean `Demo*`. Se il gruppo preferisce cancellarli, la regola §1 non cambia.

Il principio è **nessun dato demo per impostazione predefinita, demo su richiesta, esercizio dichiarato**. Così un rilascio dimenticato senza profilo non crea account con password nota, mentre oggi li crea. Le misure che richiedono HTTPS, SMTP o una chiave non diventano predefinite: in locale e in CI quell'infrastruttura non c'è, e #169 vuole che l'app parta comunque.

### 4. Migrazioni Flyway nel monolite modulare

* **Una sola cartella** `db/migration`. Flyway numera le versioni in modo globale, quindi cartelle separate per modulo non evitano le collisioni e complicano `spring.flyway.locations`.
* **Il nome dice il modulo proprietario:** `V<versione>__<modulo>_<descrizione>.sql`, per esempio `V202612080930__requests_appointment_location.sql`. La proprietà delle tabelle resta quella di ADR-004 §2: una migrazione modifica solo tabelle del proprio modulo.
* **La versione è un timestamp** di 12 cifre (`AAAAMMGGhhmm`), non un contatore. Con tre o quattro PR aperte in parallelo, due `V7__` sono una collisione certa, mentre due timestamp uguali sono improbabili.
* **Il timestamp non decide l'ordine dei rilasci.** Se una PR con una versione più recente viene integrata prima, su un database esistente la migrazione più vecchia arriva dopo l'ultima già applicata. Con `outOfOrder` disattivato, come resta, Flyway non la esegue: a seconda della configurazione l'aggiornamento fallisce la validazione oppure la modifica viene saltata. L'installazione da zero intanto passa. Regola al merge: **ogni migrazione nuova ha una versione maggiore di tutte quelle già in `main`**. Se nel frattempo `main` è avanzato, prima del merge la migrazione si rinomina con un timestamp nuovo. Si può fare senza rischi perché non è mai stata applicata fuori dal branch.
* **La CI prova l'aggiornamento, non solo l'installazione vuota.** Il job PostgreSQL di #158 applica prima le migrazioni di `main` e poi quelle della PR sullo stesso database. Una versione fuori ordine fa fallire il job prima del merge.
* **La baseline** `V1__baseline.sql` si genera dal modello JPA dopo l'integrazione delle PR che toccano lo schema. Da quel momento `ddl-auto: validate` segnala ogni divergenza tra entità e SQL.
* **Un test JUnit sui nomi dei file** rifiuta un prefisso che non sia un modulo noto. ArchUnit non legge l'SQL: questo test colma il buco con poche righe.

### 5. Rate limiting in memoria, pronto per un proxy

* Contatori in memoria in una mappa con dimensione massima e scadenza, così un attacco con molti IP non esaurisce la memoria. Non serve una nuova dipendenza: Spring e il JDK bastano. Se servirà più di un'istanza o un archivio condiviso, si valuterà Bucket4j secondo i criteri di [ADR-008](ADR-008-stack-tecnologico.md).
* L'IP del client si legge da `request.getRemoteAddr()`. `X-Forwarded-For` vale solo se è configurato `server.forward-headers-strategy` e un proxy fidato. Un header accettato senza proxy permetterebbe a chiunque di aggirare il limite.
* Soglie e finestre sono proprietà (`picus.security.login-attempts.*`, `picus.rate-limit.*`), documentate come ipotesi in `05-matrice-ruolo-funzione.md`. Più operatori della stessa sede dietro un NAT condividono l'IP: il limite per IP va tenuto largo, quello sul login è per coppia username e IP.

### 6. Proxy esterno (Cloudflare o simili): non ora

Il commento su #157 chiede se convenga un servizio esterno. Decisione: **TLS e limiti nell'applicazione**, come prevede #157, con il codice pronto per un proxy davanti (§5).

Un CDN o WAF che termina il TLS vede in chiaro ogni richiesta: credenziali, schede degli operatori, note. Diventa quindi un responsabile del trattamento ai sensi dell'art. 28 GDPR, con possibile trasferimento di dati fuori dall'UE da valutare. Questa scelta spetta al titolare insieme all'hosting (AB-04, #170), non al team. Se il Banco lo sceglie, si aggiunge `server.forward-headers-strategy: native` e si può spegnere il `RateLimitFilter`. Il resto della decisione non cambia.

### 7. Regole ArchUnit per `picus.platform`

* `platform` non dipende da nessun modulo e da `shared` (`platformDependsOnNoModule`).
* Nessun modulo e nemmeno `shell` dipendono da `platform` (`noModuleDependsOnPlatform`). I suoi componenti si collegano solo tramite Spring: filtri e customizer.
* `platform` non ha `domain`, `application` né tabelle. Se un giorno servisse una regola, quel codice appartiene a un modulo.

`CorrelationIdFilter` ed `ErrorCorrelationAdvice` rispettano già queste regole e potranno passare da `shell.web` a `platform.web` in una PR separata. Non è un prerequisito.

### Come resta rispettato MVC

```mermaid
flowchart LR
  B["Browser"] -->|"HTTPS"| T["Tomcat embedded<br/>TLS: configurazione"]
  T --> C["CorrelationIdFilter<br/>shell.web (poi platform.web)"]
  C --> R["RateLimitFilter<br/>platform.web"]
  R --> S["Catena Spring Security<br/>identity.infrastructure<br/>header, sessione, login, blocco"]
  S --> D["DispatcherServlet"]
  D --> W["Controller<br/>modulo.web"]
  W --> A["Application service<br/>modulo.application"]
  A --> DB[("PostgreSQL<br/>schema da Flyway")]
  W --> V["Template Thymeleaf"]
```

Tutto ciò che queste issue aggiungono sta **prima** del `DispatcherServlet` (filtri e catena di sicurezza) oppure **sotto** gli application service (migrazioni e converter). Controller e template non cambiano. Nessun controller decide un limite, un header o un blocco: è la stessa separazione che ADR-005 applica già al controllo dei ruoli.

## Opzioni considerate

### Opzione A — Nuovo modulo `security` (o `platform`) con la struttura completa di ADR-003

| Dimensione | Valutazione |
| --- | --- |
| Complessità | Media. Cinque sotto-package quasi vuoti e un nuovo posto nella catena degli strati |
| Costo | Spostare `SecurityConfiguration` e i filtri fuori da `identity`, aggiornare ADR-005 e la module view |
| Scalabilità | Nessun vantaggio: resta lo stesso processo |
| Familiarità del team | Alta con la struttura, bassa con un modulo senza dominio |

**Pro:** un posto unico dove cercare la sicurezza.
**Contro:** il blocco dei login e il primo Amministratore leggono gli account. Un modulo `security` dovrebbe dipendere da `identity.api`, mentre `identity` configura la catena di sicurezza: nasce un ciclo o uno spostamento forzato di ADR-005. Il modulo non avrebbe dominio proprio, quindi ADR-003 diventerebbe cerimonia.

### Opzione B — Usare sempre `requests` come contenitore

| Dimensione | Valutazione |
| --- | --- |
| Complessità | Bassa all'inizio, alta dopo |
| Costo | Nessun package nuovo |
| Scalabilità | Nessun effetto |
| Familiarità del team | Alta: è il modulo più lavorato |

**Pro:** nessuna decisione su dove mettere le cose.
**Contro:** `requests` è quasi in cima alla catena. `organizations`, `identity`, `catalog`, `providers` e `communications` non possono dipendere da lui, e ArchUnit lo vieta. Il blocco dei login dovrebbe vivere in `requests` pur riguardando gli account di `identity`. Le migrazioni di tutti i moduli finirebbero in un modulo che non possiede quelle tabelle, contro ADR-004 §2. `requests` diventerebbe il «modulo troppo grande» che ADR-001 indica tra i rischi del monolite. **Scartata.**

### Opzione C — Al proprietario naturale, più un package tecnico `platform` (scelta)

| Dimensione | Valutazione |
| --- | --- |
| Complessità | Bassa: due classi nuove in `platform`, il resto in classi e configurazioni che esistono già |
| Costo | Due regole ArchUnit, una regola di assegnazione da imparare |
| Scalabilità | Pronta per un proxy (§5, §6). Il limite in memoria vale per un'istanza, accettato con ADR-001 |
| Familiarità del team | Alta: segue lo schema già usato per `shell` e `shared.domain` |

**Pro:** nessun ciclo e nessuna regola ArchUnit da rilassare. `identity` resta l'unico proprietario dell'autenticazione. Ogni modulo resta proprietario del proprio schema.
**Contro:** gli aspetti trasversali sono sparsi in più posti. Lo compensa la tabella §2, da tenere aggiornata nella module view.

### Opzione D — Tutto in `shell.web`, accanto a `CorrelationIdFilter`

**Pro:** nessun package nuovo. **Contro:** `shell` legge `requests.api` e `communications.api` per i contatori del menu. Mettere lì il limite per IP e il connettore TLS mescola il guscio dell'interfaccia con l'infrastruttura del server e allarga un recinto che #211 ha appena chiuso. Va bene come ripiego se il gruppo non vuole un package nuovo.

## Analisi dei compromessi

* **C contro A.** Il punto decisivo è il ciclo con `identity`. La sicurezza di PICUS è autenticazione e autorizzazione per ruolo e OPT (QS-01, QS-02), quindi sta dove stanno gli account. Ciò che resta fuori, il limite per IP e il redirect, sono due classi senza dominio: non giustificano un modulo.
* **C contro B.** B risparmia una decisione oggi e la paga a ogni PR, perché ogni aspetto trasversale violerebbe una regola di dipendenza.
* **C contro D.** La differenza è solo di confine: `platform` costa una regola ArchUnit in più e tiene `shell` coerente con la sua descrizione.
* **Profilo contro proprietà sparse.** Un solo interruttore riduce l'errore umano più probabile, cioè avviare la produzione con qualche `picus.demo.*` dimenticato a `true`. Il costo è un'annotazione su ogni bean `Demo*`.

## Conseguenze

**Diventa più facile**

* Sapere dove va il prossimo aspetto trasversale: si applica la regola §1, senza aprire una discussione.
* Avviare senza dati demo per errore: senza profilo non nasce nessun account con password nota. L'esercizio si dichiara con poche variabili d'ambiente, elencate in §3.
* Lavorare in parallelo sullo schema: nomi di migrazione con timestamp e modulo.
* Aggiungere un proxy più avanti senza riscrivere nulla.

**Diventa più difficile**

* Lavorare in locale senza profilo: senza `demo` l'app parte su un database vuoto e serve la procedura del primo Amministratore. Va aggiornato `01-ambiente-e-comandi.md`, e l'IDE e la CI devono passare il profilo.
* Integrare una PR con una migrazione: se `main` è avanzato, prima del merge la versione va rinominata (§4).
* Ogni modifica a un'entità richiede una migrazione, altrimenti `validate` blocca l'avvio.

**Da rivedere**

* Il limite in memoria, se si passa a più istanze (ADR-001, AB-04).
* La scelta del proxy, quando il titolare decide l'hosting (§6).
* Lo spostamento di `CorrelationIdFilter` in `platform` (§7).

## Azioni

1. [ ] Validare questa ADR nella review della PR e aggiornare lo stato nell'[indice](README.md).
2. [ ] Aggiornare ADR-004 (profilo `demo`, convenzione delle migrazioni) e ADR-005 (header, blocco dei login).
3. [ ] Aggiungere `picus.platform` alla [module view](../architecture/03-module-view.md) con la tabella §2 e le due regole in `ProductionArchitectureTests`.
4. [ ] #158, nell'ordine della issue, che fa del passaggio dei seed l'ultimo passo:
   1. Flyway con baseline, `ddl-auto: validate`, datasource da variabili d'ambiente e test sui nomi delle migrazioni (§4).
   2. CI su PostgreSQL: installazione da zero e aggiornamento da `main` (§4).
   3. `FirstAdminBootstrap` e procedura documentata per creare il primo Amministratore Account senza seed.
   4. Prova di backup e ripristino, con l'evidenza registrata per QS-07.
   5. Ultimo: profilo `demo` su tutti i bean `Demo*` e test di contesto senza profilo, possibile solo quando esistono il bootstrap e la prova di ripristino.
5. [ ] #176, per le parti non coperte dalla PR #251: obbligo SMTP solo con `PICUS_REQUIRE_SMTP` e test dei due avvii (§3, con #169); verifica dei log di schede e richieste anche nei percorsi di errore; `Secure` e HSTS verificati sul deployment HTTPS di #157.
6. [ ] #157: TLS da configurazione, `PICUS_BASE_URL` pubblico verificato nel link di reset, connettore e `RateLimitFilter` in `platform`, porta `LoginAttempts` e `LoginAttemptService` in `identity`, con test di blocco, 429 e sblocco.
7. [ ] Chiedere al PO di inoltrare al Banco la domanda su proxy e hosting (§6), insieme alle domande di #170.
8. [x] Aggiornati i criteri di #158 (seed dietro il profilo) e di #176 (link di reset) il 07/12/2026.
9. [x] Allineato a §3 il criterio di #176 sull'avvio senza SMTP l'08/12/2026.
