# ADR-014 — Ambiente di collaudo e produzione: immagine Docker, dominio e TLS nel reverse proxy

**Stato:** Proposto l'08/12/2026, da validare con il gruppo. È la base per chiudere AB-04, ma la scelta dell'hosting con dati reali resta al titolare.

**Data:** 08/12/2026.

**Chi decide:** il gruppo G04 per l'ambiente di collaudo, nella review della PR che introduce questo documento. Per la produzione con dati reali decide il Banco tramite il PO: fornitore, localizzazione dei dati e responsabili del trattamento.

**Ambito:** AB-04 (ambiente di deployment), [#157](https://github.com/SAD-2026-UNINA-Projects/picus-G04-NotSoSAD/issues/157) (HTTPS), [#158](https://github.com/SAD-2026-UNINA-Projects/picus-G04-NotSoSAD/issues/158) (PostgreSQL), [#169](https://github.com/SAD-2026-UNINA-Projects/picus-G04-NotSoSAD/issues/169) (SMTP e `picus.base-url`), QS-07. Estende [ADR-001](ADR-001-monolite-modulare.md) e [ADR-004](ADR-004-strategia-di-persistenza.md). Modifica la proposta di ADR-013 §6 ([PR #248](https://github.com/SAD-2026-UNINA-Projects/picus-G04-NotSoSAD/pull/248)) sul punto in cui termina il TLS.

## Contesto

* **Oggi esiste solo la demo locale.** Un jar su HTTP 8081 con H2 in memoria e dati persi al riavvio. La produzione è «non realizzata» ([05-deployment-view.md](../architecture/05-deployment-view.md) §1).
* **Monolite a istanza singola (ADR-001).** Un artefatto, un processo, un database. Non serve un orchestratore.
* **Collaudo il 17/12/2026.** In nove giorni servono un indirizzo pubblico in HTTPS e un link di reset che si apra dal telefono di chi riceve l'email (#169). `localhost` non basta.
* **Dati reali bloccati.** Finché #158, #170 e #171 non sono chiuse, su un ambiente pubblico vanno solo dati fittizi ([13-protezione-dati.md](../architecture/13-protezione-dati.md)).
* **Hosting scelto dal titolare (AB-04).** Fornitori e localizzazione dei dati li decide il Banco. Il team può proporre un ambiente, ma deve restare portabile.
* **Docker è già nel flusso del team.** Lo spike PostgreSQL gira su un container nel workflow `persistence-spike` ([11-spike-persistenza.md](../architecture/11-spike-persistenza.md)).
* **ADR-013 §6 (Proposta)** mette il TLS nell'applicazione per non affidare il traffico in chiaro a un servizio esterno (CDN o WAF), che diventerebbe responsabile del trattamento.

## Decisione

**L'applicazione si consegna come immagine Docker. Il collaudo gira con Docker Compose su un VPS nell'UE, con un dominio del team e Caddy come reverse proxy che termina il TLS sullo stesso host.** La produzione usa la stessa immagine, sull'hosting scelto dal Banco.

```mermaid
flowchart LR
  U["Browser"] -->|"HTTPS 443"| C["Caddy<br/>certificato automatico, HSTS"]
  subgraph VPS["VPS nell'UE, Docker Compose"]
    C -->|"HTTP sulla rete interna"| A["picus<br/>immagine Docker, JRE 21"]
    A -->|"JDBC, rete interna"| P[("PostgreSQL<br/>volume persistente")]
    K["pg_dump giornaliero"] --> P
  end
  K -->|"copia cifrata"| O["Archivio fuori dal VPS"]
  A -->|"SMTP con TLS"| M["Casella del team (#169)"]
```

### 1. Due fasi

| Fase | Quando | Dati | Profilo | Database |
| --- | --- | --- | --- | --- |
| Collaudo | Subito, per il 17/12 | Solo fittizi, dai seed | `demo` | H2 finché #158 non è integrata, poi PostgreSQL nello stesso Compose |
| Produzione | Dopo #158, #170, #171 e la decisione del Banco | Reali | Nessuno (ADR-013 §3) | PostgreSQL con backup fuori dall'host e ripristino provato (QS-07) |

### 2. Immagine e Compose

* **Dockerfile multi-stage.** Il primo stadio compila con Maven, il secondo contiene solo il JRE 21 e il jar e gira come utente non root. Nessun segreto entra nell'immagine.
* **`compose.yml` con tre servizi:** `picus`, `postgres` e `caddy`. Solo Caddy pubblica le porte 80 e 443. App e database comunicano su una rete interna e PostgreSQL non è mai esposto.
* **Segreti in un file `.env` sul server, fuori dal repository:** password del database, credenziali SMTP, `PICUS_DATA_ENCRYPTION_KEY`, `PICUS_BASE_URL`. Il repository contiene solo un `.env.example` senza valori.

### 3. TLS nel reverse proxy, non nell'applicazione

* Caddy ottiene e rinnova da solo il certificato Let's Encrypt per il dominio e reindirizza HTTP verso HTTPS.
* L'applicazione riceve HTTP solo da Caddy e usa `server.forward-headers-strategy: native` per conoscere schema e IP del client. Il limite per IP di ADR-013 §5 legge quindi l'IP inoltrato da un proxy fidato, che è l'unico caso in cui ADR-013 lo ammette.
* **Differenza dal CDN escluso da ADR-013 §6.** Caddy gira sullo stesso host, è gestito dal team e non vede nulla che non veda già l'applicazione. Non è un terzo e non diventa responsabile del trattamento. Il punto di ADR-013 §6 resta valido per i servizi esterni.
* Cookie `Secure` (`PICUS_SESSION_COOKIE_SECURE=true`) e HSTS si verificano su questo ambiente, come chiede #176.

### 4. Dominio

Un dominio del team con un record DNS verso il VPS. Serve sia per il certificato sia per `PICUS_BASE_URL`, da cui partono i link di reset (#169). In produzione il dominio può diventare uno del Banco senza cambiare l'immagine.

### 5. Backup

Dopo #158 un `pg_dump` giornaliero produce una copia cifrata, salvata fuori dal VPS. La prova di ripristino su un database vuoto si registra come evidenza di QS-07. Un backup sullo stesso host non vale come backup.

## Opzioni considerate

### Opzione A — VPS nell'UE con Docker Compose e Caddy (scelta)

| Dimensione | Valutazione |
| --- | --- |
| Complessità | Media: un Dockerfile, un `compose.yml`, un `Caddyfile` di poche righe |
| Costo | Basso: un VPS piccolo e un dominio. I prezzi vanno verificati sul fornitore scelto |
| Scalabilità | Un'istanza, coerente con ADR-001 |
| Familiarità del team | Media: Docker è già usato per lo spike |

**Pro:** stesso ambiente in locale, al collaudo e in produzione. Certificati automatici. Database non esposto. Portabile su qualunque host che esegua container, compreso quello del Banco.
**Contro:** il team gestisce il sistema operativo, il firewall e i backup. Il VPS è un singolo punto di guasto, rischio già accettato con ADR-001 e QS-07.

### Opzione B — PaaS con PostgreSQL gestito

| Dimensione | Valutazione |
| --- | --- |
| Complessità | Bassa |
| Costo | Medio: il database gestito costa più del VPS |
| Scalabilità | Buona, ma non serve |
| Familiarità del team | Variabile secondo la piattaforma |

**Pro:** TLS, backup e aggiornamenti li gestisce il fornitore.
**Contro:** il fornitore diventa responsabile del trattamento (art. 28 GDPR), la regione UE va verificata per ogni servizio e c'è un legame con la piattaforma. Accetta comunque l'immagine Docker, quindi resta una scelta possibile del Banco.

### Opzione C — Jar su una VM con systemd, senza Docker

| Dimensione | Valutazione |
| --- | --- |
| Complessità | Media: Java, PostgreSQL e certificati da installare a mano |
| Costo | Come A |
| Scalabilità | Come A |
| Familiarità del team | Alta per il jar, bassa per la gestione del server |

**Pro:** un livello in meno.
**Contro:** l'ambiente non si riproduce in locale e ogni installazione è diversa. È solo un ripiego.

### Opzione D — Infrastruttura del Banco o dell'università

**Pro:** i dati restano presso il titolare e non c'è un nuovo responsabile del trattamento. **Contro:** i tempi non dipendono dal team, quindi non è realistica per il 17/12. È la destinazione naturale della produzione, e l'immagine di A la rende possibile senza lavoro in più.

### Opzione E — TLS nell'applicazione, come in ADR-013 §6

**Pro:** nessun componente in più. **Contro:** keystore PKCS12 da generare e rinnovare a mano ogni 90 giorni con Let's Encrypt, porta 443 aperta direttamente dalla JVM, connettore HTTP aggiuntivo da scrivere in `picus.platform`. Con un proxy sullo stesso host tutto questo diventa configurazione.

## Analisi dei compromessi

* **A contro B.** B fa risparmiare lavoro di gestione ma aggiunge un responsabile del trattamento. Per il collaudo con dati fittizi sarebbe accettabile, per i dati reali la decisione è del Banco. A tiene aperte entrambe le strade.
* **A contro D.** Non sono alternative: A è il collaudo, D è una possibile produzione. L'immagine Docker è il ponte.
* **Proxy contro TLS nell'app (E).** Il motivo di ADR-013 §6 era la riservatezza verso un terzo. Un proxy sullo stesso host e sotto il controllo del team non è un terzo, quindi quel motivo non si applica. Restano i vantaggi pratici del proxy.
* **H2 o PostgreSQL al collaudo.** Con soli dati fittizi H2 basta. Conviene comunque avere PostgreSQL nel Compose appena #158 è integrata, così migrazioni e backup si provano sull'ambiente vero.

## Conseguenze

**Diventa più facile**

* Collaudo con HTTPS reale e link di reset che si aprono dal telefono.
* Lo stesso ambiente per tutti, in locale e sul server.
* Consegna al Banco: un'immagine e un `compose.yml`, qualunque sia l'hosting.
* Metà di #157 diventa configurazione: TLS, redirect e HSTS stanno in Caddy.

**Diventa più difficile**

* Un server da gestire: accesso SSH solo con chiave, firewall aperto solo su 22, 80 e 443, aggiornamenti di sicurezza.
* Segreti da custodire fuori dal repository e da condividere nel gruppo in modo sicuro.
* Backup da automatizzare e da provare davvero.

**Da rivedere**

* ADR-013 §6 e §2 (righe TLS e connettore) e i criteri di #157, se il gruppo approva il §3 di questa ADR.
* Deployment view §3, con il nodo Caddy e la rete interna.
* L'hosting definitivo, quando il Banco decide (AB-04).

## Azioni

1. [ ] Validare questa ADR nella review della PR, in particolare il TLS nel proxy (§3), e aggiornare lo stato nell'[indice](README.md).
2. [ ] Allineare ADR-013 §2 e §6 (fatto nella PR #248) e i criteri di #157.
3. [ ] Dockerfile multi-stage, `compose.yml`, `Caddyfile` ed `.env.example`, con una nota in `01-ambiente-e-comandi.md`.
4. [ ] Scegliere dominio e VPS nell'UE. Configurare DNS, firewall e accesso SSH con chiave.
5. [ ] Deploy del collaudo con il profilo `demo`. Provare HTTPS, cookie `Secure`, HSTS e il reset dal telefono.
6. [ ] Dopo #158: PostgreSQL nel Compose, `pg_dump` giornaliero fuori dall'host e prova di ripristino registrata per QS-07.
7. [ ] Aggiornare la deployment view §3 e AB-04.
8. [ ] Tramite il PO, chiedere al Banco dove ospitare la produzione, insieme alle domande di #170.
