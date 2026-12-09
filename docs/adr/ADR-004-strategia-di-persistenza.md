# ADR-004: Strategia di persistenza

> **Versione 1.0 del 20/11/2026** · Stato: **Accettato** · Ambito: [S2-11 / #40](https://github.com/SAD-2026-UNINA-Projects/picus-G04-NotSoSAD/issues/40). Fonti: slide ADD (persistenza relazionale), [driver architetturali](../architecture/01-driver-architetturali.md) §8, decisioni K5/K6/K7, ADR-001/ADR-003/ADR-005. Validata e accettata all'unanimità nella Sprint Review S2 del 20/11/2026 ([verbale](../reviews/S2-registro-review.md)).

> **Revisione del 09/12/2026 (#158):** aggiornati §3 e §4 per riflettere l'isolamento dei seed demo nel profilo Spring `demo` (`application-demo.yml`), il caricamento incondizionato delle sole misure di catalogo (`CatalogMeasuresInitializer`) e la creazione del primo `AMMINISTRATORE_ACCOUNT` tramite variabili d'ambiente (`BootstrapAdminInitializer`), mantenendo l'assenza di profili Spring infrastrutturali.

> **Revisione del 15/11:** esplicitati schema di proprietà dei moduli, transazioni, dati demo e passaggio alle migrazioni. La scelta JPA/H2/PostgreSQL dell'11/11 resta Proposta. È rimossa l'indicazione di introdurre un profilo Spring: la baseline usa proprietà esterne, senza profili aggiuntivi. Questa revisione documenta la strategia; non introduce Flyway o un database di produzione nel codice.

## Contesto e criteri

PICUS gestisce dati strutturati, richieste con stati e relazioni, con volumi iniziali ridotti. Le slide indicano Spring Data JPA e un database relazionale. Serve mantenere transazioni locali, proprietà dei dati, isolamento tra OPT e setup riproducibile per il gruppo. Il costo operativo della demo conta più di distribuire l'archivio tra servizi.

Il codice di main `619cf11` usa `jdbc:h2:mem:picus`, `ddl-auto: create-drop`, `open-in-view: false` e console H2 disattivata. Account e token di reset sono persistiti tramite JPA; i dati demo vengono ricreati all'avvio. Le tabelle delle richieste e degli erogatori sono integrate in main il 15/11 con le PR #67, #68, #69 e #71, dopo la baseline.

## Decisione proposta

### 1. Database e schema dei moduli

Un database relazionale condiviso, accesso con Spring Data JPA, H2 in memoria per demo/test. Si conserva l’uso di JPA per le query applicative, senza SQL nativo; le future migrazioni dello schema sono un’attività distinta dall’accesso ai dati dei casi d’uso. PostgreSQL resta la scelta proposta per il primo ambiente reale. Lo spike #43/[PR #74](https://github.com/SAD-2026-UNINA-Projects/picus-G04-NotSoSAD/pull/74) verifica il modello su PostgreSQL 18.7; il deployment AB-04, le migrazioni e il ripristino restano distinti. Nessun servizio esterno aggiunto alla demo.

**Schema per modulo significa anzitutto proprietà logica di tabelle e scritture.** Oggi non sono creati schemi SQL separati né un database per modulo. In un monolite questo mantiene semplici setup e transazioni. Le tabelle hanno nomi univoci; la loro appartenenza è verificata nel codice e nella review.

| Proprietario | Dati/tabelle | Stato e confine |
| --- | --- | --- |
| `identity` | `user_accounts`, `password_reset_tokens` | Su main. Credenziali, ruoli e appartenenza OPT; gli altri moduli usano `identity.api` |
| `organizations` | Anagrafica del Banco e delle OPT | Contratti presenti; nessuna tabella JPA di questo modulo su main. Il modello va completato nella relativa storia |
| `catalog` | Misure e stato di attivazione | Contratti presenti; persistenza/gestione in US-04, non introdotta da questa ADR |
| `providers` | `providers`, `provider_measures` | Integrata in main il 15/11 con la PR #69. Offerta operativa, non dati personali/contrattuali della scheda trimestrale |
| `requests` | `service_requests`, `request_proposals` | Integrate in main il 15/11 con le PR #67/#68. Pratica e tentativi; il loro stato appartiene a requests |
| `requests` | `request_outcome_notifications`, `request_outcome_seen` | Integrata in main il 15/11 con la PR #71; ADR-006 proposta. Esito e consultazione personale, non ricevute ministeriali |
| Futuri ambiti comunicazioni/reporting | Pubblicazioni/destinatari/ricevute; schede e aggregati trimestrali | Modelli logici futuri, non tabelle o moduli già attivati. [ADR-007](ADR-007-comunicazione-e-tracciamento-lettura.md) e AB-13 |

Ogni modulo definisce i propri repository in `domain`; gli adattatori JPA sono in `infrastructure`. Gli altri moduli non leggono/scrivono quelle tabelle e non condividono entità JPA: scambiano viste/API e UUID. Le relazioni e i vincoli relazionali interni al modulo sono ammessi; questa proposta usa riferimenti per identificativo fra moduli, senza nuovi join o foreign key incrociati. Il fatto di usare un solo database non autorizza a bypassare le API.

Il singolo utente tecnico del database della demo non impone questi confini con privilegi SQL. ArchUnit verifica import/livelli/API, non può provare da solo la proprietà di ogni query: serve anche review di mapping e repository. Un isolamento fisico degli schemi/permessi richiederebbe una decisione di deployment distinta.

### 2. Transazioni, concorrenza e isolamento OPT

Il livello `application` delimita una transazione per caso d'uso. Il controller non coordina salvataggi; il dominio definisce invarianti e transizioni. Le collaborazioni tra moduli sono chiamate locali ai contratti `*.api`, senza transazioni distribuite o broker introcomputed.

Per l'esito US-11, la proposta della PR #71 salva pratica/risposta alla proposta e notifica nella stessa transazione: se la notifica fallisce, l'esito non viene confermato. Versioni e vincoli univoci proteggono dai conflitti; una risposta obsoleta non sovrascrive la proposta corrente. I test di rollback/concorrenza di quella PR sono integrati in main dal 15/11.

Per i dati privati delle OPT si applica K6/ADR-005: ruolo e `organizationId` dall'identità autenticata, query di dominio con organizzazione obbligatoria, metodi globali Banco separati e autorizzati. Schema condiviso e UUID non sostituiscono questi controlli. Gli errori non espongono dati o esistenza di pratiche estranee; i log non copiano note/motivazioni.

### 3. Creazione dello schema e dati demo

Finché si presenta una demo con soli dati fittizi: schema ricreato da Hibernate con `create-drop` e seed ripetibile attivato esclusivamente tramite il profilo Spring **`demo`** (`src/main/resources/application-demo.yml`). Si riusano i caricamenti esistenti (`Demo*` annotati con `@Profile("demo")`), verificandone l'idempotenza dove prevista. La perdita dei dati al riavvio è parte di questa modalità; non soddisfa il requisito QS-07 di conservare dati confermati in un ambiente reale.

Senza il profilo `demo` l'applicazione parte su un database privo di utenti e dati fittizi: `CatalogMeasuresInitializer` carica esclusivamente le 12 misure standard di catalogo, mentre `BootstrapAdminInitializer` consente di creare il primo `AMMINISTRATORE_ACCOUNT` tramite variabili d'ambiente (`PICUS_SECURITY_BOOTSTRAP_ADMIN_*`) se non ne esiste già uno. Restano invece vietati profili Spring legati all'infrastruttura o all'ambiente di deploy (es. `prod`, `postgres`), configurati solo tramite proprietà esterne.

### 4. Passaggio al primo ambiente persistente: Flyway

K5 propone **Flyway con baseline al primo deploy reale**. Questa ADR rende esplicito il passaggio, mantenendo l'implementazione come attività successiva:

1. Fissare il modello della versione da rilasciare, inventariando tabelle e vincoli per modulo, dati da conservare e seed ammessi. Includere solo PR effettivamente integrate nella versione scelta.
2. Preparare migrazioni versionate e revisionate: un unico ordine di esecuzione per l'applicazione, con proprietà del modulo dichiarata per ogni modifica. La prima migrazione crea lo schema su un database nuovo.
3. Per un database già popolato, confrontare schema effettivo e baseline attesa su una copia, risolvere gli scostamenti, eseguire backup e prova di ripristino. Registrare una baseline solo dopo tale verifica; marcarla non converte né certifica automaticamente lo schema o i dati esistenti.
4. Attivare Flyway e usare validazione del mapping JPA al posto della creazione/distruzione automatica. Evitare aggiornamenti impliciti dello schema da Hibernate nell'ambiente con dati da conservare.
5. Provare in CI su PostgreSQL sia l'installazione vuota sia l'aggiornamento da una versione supportata, oltre a backup/ripristino nell'ambiente concordato. Dopo il successo, avviare con configurazione esterna, senza il profilo `demo` e con bootstrap del primo amministratore.

Questa PR documentale non introduce Flyway, credenziali, hosting o un numero di versione arbitrario. La pipeline di compatibilità PostgreSQL è preparata nella #74, integrata in main il 15/11, e non esegue migrazioni. La PR di attivazione dovrà aggiornare ADR-002, configurazione e test; AB-04/AB-08 rimangono aperte per l'esecuzione e la validazione di questo passaggio. In caso di errore si interrompe il rilascio e si applica il piano di ripristino provato, senza presumere che ogni migrazione abbia un rollback automatico.

## Alternative considerate

| Alternativa | Valutazione |
| --- | --- |
| Database documentale | Non risolve un requisito attuale; relazioni, vincoli e transizioni consistenti favoriscono SQL |
| JDBC senza JPA | Più codice ripetitivo; JPA è nella baseline delle slide |
| Database/schema fisico separato per ogni modulo o OPT | Più configurazione, migrazioni e transazioni da gestire; la separazione logica basta alla demo, con controlli applicativi obbligatori |
| PostgreSQL/Docker obbligatorio per tutti | Migliora la fedeltà al database futuro ma aumenta i prerequisiti del gruppo; la #74 mantiene H2 per l’avvio ordinario e verifica PostgreSQL in uno spike opzionale locale/CI |
| Migrazioni versionate da subito | Maggiore tracciabilità, con costo di manutenzione mentre il modello è ancora in discussione; K5 le attiva al primo deploy reale |
| Creazione/aggiornamento automatico dello schema anche con dati reali | Non costituisce una storia di migrazioni revisionata né garantisce conservazione o ripristino; limitato alla demo distruttiva |
| Decidere tutto solo dopo #43 | Fermerebbe la base già costruita; si conserva la proposta attuale e si registrano le verifiche non ancora svolte |

## Qualità, conseguenze e verifiche

- **QS-01:** isolamento per OPT nel caso d'uso/query, da verificare con matrice e richieste HTTP tra due OPT; non è fornito da uno schema condiviso.
- **QS-03:** richieste senza campi identificativi degli assistiti; controllo dei form e del testo libero con limiti dichiarati. I dettagli sulla privacy sono nella [scheda S2-11](../architecture/10-persistenza-comunicazione-e-dati.md).
- **QS-04:** dati personali/contrattuali delle schede operatori separati dall'offerta operativa; accesso solo a proprietario e Banco, quando entra il reporting. Conservazione/campi ancora in OQ-06/OQ-16, senza durata inventata.
- **QS-07:** transazioni locali sostengono la consistenza; disponibilità, durabilità e ripristino richiedono un archivio persistente e prove reali. Nessuna garanzia di produzione viene attribuita a H2 in memoria.
- **QS-09:** le ricevute delle comunicazioni richiederanno dati durevoli e non modificabili dagli utenti; il semplice log applicativo o lo stato vista US-11 non bastano (ADR-007).

Il monolite mantiene un solo artefatto e transazioni semplici. Restano i rischi di accessi incrociati al database, differenze H2/PostgreSQL e dati persi in demo. Prima di accettare questa ADR servono review del gruppo, confronto con #38/#39 e risultati di #43/#45 secondo la matrice di verifica della scheda S2-11. Il 15/11 lo spike #74 ha superato su H2/PostgreSQL 18.7 schema, commit con nuova sessione, collezioni/UUID, rollback e conflitti ottimistici (243 test complessivi, CI verde). La #75 aggiunge FIFO/lock sui due database (257 test complessivi, CI verde); la #76 registra il flusso browser su H2 pulito. Le PR #74, #75 e #76 (questa tramite #75) sono integrate in main dal 15/11: restano evidenze di prova, non di produzione. Migrazioni, backup e ripristino non sono eseguiti.

## Numero pubblico delle richieste — implementazione del 18/11/2026

Per la consultazione richiesta dal PO, `requests` aggiunge a `service_requests` un `request_number` distinto dalla chiave UUID: `BIGINT generated by default as identity`, univoco e non modificabile. Hibernate recupera il valore generato all'inserimento (`@Generated`); la generazione non usa conteggi applicativi, `MAX + 1` o posizioni FIFO. Le query di isolamento e l'ordinamento della coda restano invariati. La notifica dell'esito ne conserva una copia; gli altri moduli continuano a scambiare UUID.

La demo H2 usa lo schema ricreato. Per un archivio esistente occorreranno migrazione, assegnazione dei numeri alle pratiche pregresse, recupero nello snapshot delle notifiche e riallineamento del generatore prima dei nuovi inserimenti. Non è un comando di migrazione da eseguire su dati reali né cambia la decisione K5. La sintassi scelta è disponibile su H2/PostgreSQL; le evidenze di esecuzione di questa modifica vanno distinte dallo spike storico #43. Sono ammessi buchi; il numero non rappresenta priorità, posizione in coda o numero di richieste visibili a una OPT.