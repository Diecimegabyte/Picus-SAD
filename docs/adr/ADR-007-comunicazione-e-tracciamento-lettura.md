# ADR-007 — Comunicazione interna, canali esterni e prova di lettura

**Stato:** Accettato (validata e approvata all'unanimità nella Sprint Review S2 del 20/11/2026).

**Data:** 15/11/2026. **Ambito:** [S2-11 / #40](https://github.com/SAD-2026-UNINA-Projects/picus-G04-NotSoSAD/issues/40).

**Estensione US-30 (06/12/2026).** La [#192](https://github.com/SAD-2026-UNINA-Projects/picus-G04-NotSoSAD/issues/192) aggiorna K9 ([01-driver-architetturali.md](../architecture/01-driver-architetturali.md) §8) aggiungendo un avviso SMTP facoltativo per le nuove proposte e comunicazioni. Dopo il commit, `identity` risolve gli account attivi del pubblico già identificato dai casi d'uso e invia in un unico lotto SMTP un messaggio separato per indirizzo. La coda è in memoria e gli errori SMTP non incidono sulle operazioni del Banco. Testo della comunicazione, allegati e conferme di lettura restano nella piattaforma.

**Fonti:** K9/AB-03 (proposta PO del 13/11), [ADR-005](ADR-005-approccio-di-autenticazione.md) (reset credenziali), [backlog](../requirements/04-product-backlog.md) US-11/US-12/US-13/US-14/US-19/US-17, [QS-09](../quality-scenarios/QS-09-prova-di-lettura.md), [domande aperte](../requirements/06-open-questions-log.md). ADR-006 è proposta con la [PR #71](https://github.com/SAD-2026-UNINA-Projects/picus-G04-NotSoSAD/pull/71), integrata in main il 15/11; il numero non viene riutilizzato.

## Contesto

La notifica di un esito di richiesta non coincide con una comunicazione istituzionale del Banco né con la sua prova di lettura. S2-11 richiede una decisione su comunicazione tra moduli, destinatari, canali esterni, import/export e tracciamento, mentre buona parte delle relative storie è rimandata.

La demo è un monolite con cinque moduli. K9 propone un canale di processo solo interno alla Web App, senza SMS/email/push. ADR-005 ammette già l'email per il solo reset della password. Le decisioni e le ipotesi restano da validare: questa ADR completa il progetto architetturale, non implementa US-12/US-14 o un sesto modulo.

## Decisione proposta

### 1. Comunicazione tra moduli e verso l'utente

I moduli collaborano tramite chiamate sincrone ai contratti `*.api` nella stessa JVM, con viste/UUID e controlli nei casi d'uso. Non leggono repository, entità o tabelle altrui. Gli adattatori esterni appartengono all'`infrastructure` del modulo proprietario. Nessun broker, microservizio o nuova API pubblica è introdotto da questa decisione.

| Flusso | Canale e proprietario | Stato / limite |
| --- | --- | --- |
| Esito della pratica, US-11 | `requests`, pagina e notifica persistita interna alla Web App | Proposta ADR-006, integrata con la #71 il 15/11: stessa transazione dell'esito, visibilità OPT, stato vista personale; distinta dalla conferma US-14 |
| Comunicazioni istituzionali e promemoria, US-12/US-24 | Futuro ambito comunicazioni, pubblicazione persistita per i destinatari, area web e conteggio non letti | Progetto futuro; gruppi/esclusioni e destinatari espansi secondo OQ-12. Nessun nuovo modulo attivato ora |
| Apertura e conferma di lettura, US-14 | Registro della comunicazione e ricevute per destinatario, consultabili dal Banco autorizzato | Modello logico sotto; le ricevute non sono righe del log né `request_outcome_seen` |
| Recupero credenziali, US-02 | `identity`, token di reset e adattatore SMTP | Eccezione a K9 secondo ADR-005. Il profilo demo usa un server SMTP locale e la casella `/demo/mail` |
| Creazione account da SAP, US-19 | Caricamento CSV da Amministratore Account; gestione account in `identity` | File validato prima di applicare le righe ammesse, riepilogo importati/scartati. Formato e duplicati da concordare in OQ-05; nessuna sincronizzazione SAP automatica o invio automatico di credenziali |
| Riepilogo trimestrale, US-17 | Futuro reporting → vista/download autorizzato Banco → inserimento manuale sul portale | Campi/formato con OQ-06/OQ-14/OQ-15. Nessuna API, autenticazione SPID o import sul portale implementati o presunti |
| Allegati, US-13 | Contenuto privato associato alla comunicazione, scaricabile dai destinatari autorizzati | Archiviazione e limiti da confermare nella storia/deployment; non si sceglie oggi un servizio esterno o un URL pubblico |

I soggetti senza account non ricevono un messaggio interno: OQ-01 mantiene l'ipotesi di contatto tramite OPT e risposta registrata dal Banco. L'architettura non trasforma questo contatto esterno in una conferma nell'applicazione. Chi non apre la Web App può non vedere l'avviso; il canale K9 e le conseguenze sulle scadenze richiedono conferma del committente.

### 2. Pubblicazione e destinatari: modello logico per US-12/US-14

Il futuro proprietario della comunicazione conserva contenuto/versione pubblicata, autore, data e insieme dei destinatari effettivi. La pubblicazione e i suoi destinatari si salvano nella medesima transazione locale, così non esiste una pubblicazione confermata con destinatari soltanto parziali. Per gruppi/esclusioni si conserva l'insieme risolto al momento dell'invio: una successiva modifica del gruppo non riscrive chi doveva ricevere quel contenuto. È una proposta da confermare con OQ-12.

Gli altri moduli forniscono tramite le proprie API i riferimenti necessari: account da identity, anagrafica OPT da organizations. I contratti per pubblicare, ricevere o confermare vanno concordati nell'issue/PR della futura implementazione; qui non vengono aggiunte firme Java o tabelle effettive.

| Dato logico futuro | Vincolo proposto |
| --- | --- |
| Pubblicazione/versione | Identità stabile, contenuto associato e autore; una correzione pubblicata non sovrascrive il contenuto cui si riferivano le ricevute precedenti |
| Destinatario pubblicato | Riferimento di tipo OPT o account operatore, appartenente all'insieme risolto per quella versione; la sua identità non è scelta dal client quando legge/conferma |
| Apertura | Evento con account autenticato e data/ora server, distinto dalla conferma esplicita; non viene contato automaticamente come ricevuta confermata |
| Ricevuta di conferma | Versione della comunicazione, destinatario, account che conferma e data/ora server; vincolo univoco per versione/destinatario, prima conferma conservata |

**Ipotesi per le OPT:** una ricevuta per OPT destinataria, con UUID dell'account appartenente a quell'OPT che conferma; per il singolo operatore, una ricevuta riferita al suo account. La regola sulla conferma per OPT o per ciascun account va validata con OQ-13 prima dell'implementazione. Lo stato personale vista della #71 non decide questa granularità per US-14.

### 3. Conferma, immutabilità e consultazione Banco

La consultazione espone soltanto comunicazioni destinate all'identità corrente. L'account e l'eventuale OPT si ricavano da `identity.api`, con verifica del destinatario pubblicato. Una richiesta estranea o assente ha una risposta uniforme senza rivelare il contenuto.

La conferma è un comando autenticato, protetto da CSRF. Nella stessa transazione si verifica l'autorizzazione e si registra la prima ricevuta: un comando ripetuto o concorrente restituisce la ricevuta esistente senza cambiare data, autore o contenuto riferito. Il vincolo univoco completa i controlli applicativi. Apertura e conferma restano eventi separati, coerentemente con US-14: il criterio e l'interfaccia vanno validati col gruppo.

Le ricevute non hanno operazioni utente di modifica/cancellazione; una successiva pubblicazione mantiene le ricevute della versione precedente. L'eventuale cessazione di un account non elimina le evidenze già prodotte. Conservazione, anonimizzazione/cancellazione e accesso amministrativo al database devono essere concordati con OQ-16 prima dei dati reali: non si introduce una durata arbitraria né si promette immutabilità contro chi amministra direttamente l'archivio.

Il Banco autorizzato consulta ricevute e destinatari non confermati confrontando l'insieme pubblicato con le ricevute. Il futuro caso d'uso dovrà soddisfare QS-09: **100% delle conferme registrate con data e ora** ed **elenco dei non lettori aggiornato entro un minuto**, soglie proposte da verificare, non risultati misurati. Una conferma persistita dimostra l'azione dell'account autenticato, non la comprensione del testo o una lettura avvenuta fuori dall'app.

```mermaid
sequenceDiagram
    actor D as Destinatario
    participant W as Web
    participant C as Futuro caso d'uso comunicazioni
    participant I as identity.api
    participant DB as Archivio del modulo
    D->>W: apre la comunicazione
    W->>C: consulta il contenuto destinato all'utente
    C->>I: identita e organizzazione correnti
    C->>DB: verifica destinatario e legge versione pubblicata
    C-->>W: contenuto e stato della conferma
    W-->>D: mostra azione di conferma
    D->>W: POST conferma con CSRF
    W->>C: conferma lettura
    C->>I: identita corrente
    C->>DB: transazione: autorizza e registra prima ricevuta
    DB-->>C: ricevuta nuova oppure gia presente
    C-->>W: conferma persistita
```

L'evento di apertura previsto da US-14 dovrà essere acquisito separatamente dalla ricevuta, con un'operazione autenticata e una semantica esplicita; i normali access log o una richiesta GET non sostituiscono quel contratto. Il diagramma descrive una soluzione futura da validare, non endpoint disponibili.

### 4. Dati, audit e conservazione

Le comunicazioni di processo non copiano dati identificativi degli assistiti né note riservate delle pratiche. Gli identificativi degli account/destinatari servono a autorizzazione e tracciamento; non rendono automaticamente anonimi i dati. I testi liberi conservano i limiti di riconoscimento di nomi/indirizzi dichiarati da QS-03.

I dati personali e contrattuali degli operatori delle schede trimestrali appartengono al futuro reporting: proprietario e Banco secondo QS-04; una OPT o un altro operatore non li consultano. Import/export non diventano scorciatoie per leggere tabelle o dati fuori dai casi d'uso autorizzati. Formato dei file, campi e regole di conservazione restano OQ esplicite nella [scheda S2-11](../architecture/10-persistenza-comunicazione-e-dati.md).

Il log di sicurezza registra tentativi negati e operazioni con identificativi essenziali, evitando note, motivazioni, contenuti delle comunicazioni e token/credenziali. La ricevuta è invece un record di dominio durevole. AB-02 resta aperta per il perimetro definitivo dell'audit; il comportamento di log del reset nella demo resta quello di ADR-005 e non è un canale di processo.

## Alternative considerate

| Alternativa | Valutazione |
| --- | --- |
| Email/SMS/push per tutte le notifiche | Supera il perimetro di K9. Le eccezioni SMTP sono il reset credenziali e gli avvisi US-30 |
| Solo log applicativo o conteggio vista US-11 | Non lega una ricevuta immutabile al contenuto e al destinatario pubblicato e non consente la prova prevista da QS-09 |
| Aggiornare il contenuto senza versione o ricalcolare sempre i gruppi | Renderebbe ambiguo che cosa sia stato letto e da chi era attesa una conferma |
| Broker/eventi asincroni da subito | Aggiunge gestione di consegna e duplicati; le transazioni locali del monolite bastano al perimetro proposto. Da rivalutare solo con nuovi requisiti |
| Creare immediatamente un modulo unico per ogni messaggio | Anticipa storie e contratti rimandati. Oggi la notifica della pratica resta in requests; il futuro ambito comunicazioni richiede propria issue e review di confini/API |

## Conseguenze, qualità e validazione

Il canale interno riduce dipendenze esterne ma richiede accesso all'app; ricevute/versioni/destinatari aumentano i dati da conservare. Servono un database persistente, migrazioni e ripristino secondo [ADR-004](ADR-004-strategia-di-persistenza.md) prima di usare la prova di lettura con dati reali.

QS-01 impone autorizzazione per destinatario/OPT, QS-03 minimizzazione, QS-04 protezione delle schede e QS-09 tracciamento; QS-07 resta da verificare nell'ambiente reale. La #71 prova le notifiche US-11 e la loro atomicità, non queste garanzie future di US-14.

Validare col gruppo K9/eccezione credenziali, destinatari/versioni, granularità e semantica apertura/conferma; registrare OQ-01/OQ-05/OQ-06/OQ-12/OQ-13/OQ-14/OQ-15/OQ-16. Prima di dichiarare implementate US-12/US-14 servono i test della matrice S2-11. Nessuna funzionalità, migrazione, servizio esterno o nuovo modulo è introdotto da questa ADR.
