# ADR-011 — Confine del modulo reporting e ciclo trimestrale

**Stato:** Accettato il 02/12/2026 ([decisione del gruppo nella PR #210](https://github.com/SAD-2026-UNINA-Projects/picus-G04-NotSoSAD/pull/210#issuecomment-7345821617)). L'accettazione riguarda il confine del modulo, le dipendenze e le regole di invio già attuate. Le voci in «Decisioni ancora aperte» restano ipotesi fino alla risposta del committente.

**Data:** 23/11/2026. **Revisione:** 24/11/2026.

**Ambito:** [EPIC-06/#29](https://github.com/SAD-2026-UNINA-Projects/picus-G04-NotSoSAD/issues/29), US-15, US-16, US-17, US-18 e US-21. Le decisioni aperte sono tracciate nell'[issue #143](https://github.com/SAD-2026-UNINA-Projects/picus-G04-NotSoSAD/issues/143).

## Contesto

Il Banco raccoglie le schede trimestrali degli operatori che retribuisce e i conteggi di Sezione 1 delle OPT, poi consolida i dati per compilare manualmente il portale ministeriale. Gli operatori interni ed esterni pagati dal Banco compilano la propria scheda. L'attività di personale e volontari delle OPT confluisce nei conteggi della rispettiva OPT. La settimana di preparazione e consegna deriva dal chiarimento registrato in [ADR-001](ADR-001-monolite-modulare.md#condizioni-e-candidato-ipotetico-per-lestrazione-futura), da confermare con il committente.

Il round riprende [QS-04](../quality-scenarios/QS-04-protezione-dati-operatori.md) per la riservatezza, [QS-06](../quality-scenarios/QS-06-carico-trimestrale.md) per il picco di invii e [QS-07](../quality-scenarios/QS-07-disponibilita.md) per la disponibilità e il ripristino. Si applicano anche l'isolamento tra OPT di [QS-01](../quality-scenarios/QS-01-isolamento-dati.md) e il vincolo sui dati degli assistiti di [QS-03](../quality-scenarios/QS-03-assenza-dati-assistiti.md).

## Decisione

### Confine e proprietà dei dati

| Proprietario | Dati e responsabilità |
| --- | --- |
| `reporting` | Schede trimestrali per operatore, conteggi di Sezione 1 per OPT, periodi, stati di consegna e regole di consolidamento. I dati personali e contrattuali richiesti nella scheda rientrano nei suoi controlli di accesso e conservazione. |
| `identity`, `organizations`, `catalog` | Account, ruoli e appartenenze, anagrafiche OPT e definizioni delle misure, rispettivamente. `reporting` usa le sole API pubbliche necessarie (`identity.api`, `organizations.api`, `catalog.api` per US-21, `requests.api` per US-17, vedi [09 §3.5](../architecture/09-api-dei-moduli.md#35-requests)). |
| `requests`, `providers` | Richieste, relativi esiti e offerta delle misure. Come ipotesi iniziale, la dichiarazione dei conteggi è manuale. Un esito di richiesta da solo non attesta l'erogazione e la scheda comprende anche gli accessi diretti. Una futura derivazione richiede la validazione di OQ-14 e un contratto pubblico. |
| `communications` | Avvisi, destinatari e conferme di lettura. `reporting` determina chi deve ancora consegnare una scheda. Il Banco può già inviare manualmente un avviso dal canale di US-12 con la categoria `QUARTERLY_REPORT_REMINDER`, descritta come promemoria della scheda in [ADR-010 §5](ADR-010-struttura-del-modulo-communications.md#5-notifiche-e-promemoria-us-12c). |

`reporting` entra come modulo dello stesso monolite con i livelli di [ADR-003](ADR-003-struttura-interna-dei-moduli.md) e persistenza secondo [ADR-004](ADR-004-strategia-di-persistenza.md). Possiede le proprie scritture e accede ai dati degli altri moduli tramite API, senza interrogare tabelle o repository altrui. L'introduzione del modulo aggiorna matrice delle dipendenze, contratti pubblici e test ArchUnit. Per US-18 il Banco usa il flusso manuale esistente e seleziona i destinatari a partire dalla dashboard. Il passaggio automatico dei mancanti al flusso di invio richiederebbe `reporting → communications.api` per pubblicare l'avviso, oppure `communications → reporting.api` per leggere i mancanti. [ADR-010 §3](ADR-010-struttura-del-modulo-communications.md#3-livelli-e-classi-adr-003) consente a `communications` di usare solo `identity.api` e `organizations.api` e vieta agli altri moduli di dominio di dipendere da `communications`. Prima di introdurre uno dei due archi servono un ADR e l'aggiornamento dei test ArchUnit.

### Accesso, invio e consolidamento

- **Schede degli operatori.** Il proprietario compila e consulta la propria scheda. Il Banco consulta le schede inviate per il controllo e il consolidamento. Dati personali e contrattuali restano accessibili solo al titolare e al Banco. L'OPT, gli altri operatori e l'Amministratore Account non hanno accesso alle schede.
- **Sezione 1.** L'operatore OPT lavora sui conteggi della propria organizzazione per trimestre, misura e categoria. Il Banco consulta gli aggregati trimestrali. I conteggi ammettono categorie sovrapposte secondo US-15, quindi la somma delle categorie non rappresenta un totale di persone distinte. Nessun identificativo degli assistiti entra in schede, conteggi o export.
- **Autorizzazione.** I casi d'uso e le query ricavano ruolo, account e organizzazione dall'identità autenticata, secondo [ADR-005](ADR-005-approccio-di-autenticazione.md). Le letture OPT richiedono l'organizzazione e quelle dell'operatore il proprietario. Le query trasversali del Banco sono separate, autorizzate e circoscritte al caso d'uso. Il log applicativo registra i tentativi di accesso negato con i soli metadati necessari. Un eventuale registro persistente con accessi e durata propri va deciso in OQ-16.
- **Invio di schede e Sezione 1.** Entrambe seguono `Bozza → Inviata`. L'operatore conferma la propria scheda e l'operatore OPT conferma i conteggi della propria organizzazione. La conferma salva nella stessa transazione il contenuto, il trimestre, chi ha inviato e quando. Un retry o due invii concorrenti della stessa versione producono una sola consegna. Per un soggetto tenuto a inviare senza bozza né consegna si mostra lo stato calcolato *Mancante*. Sia *Bozza* sia *Mancante* indicano che manca un invio. La chiave logica proposta è operatore e trimestre per le schede e OPT e trimestre per Sezione 1. Si confermano i titolari e gli eventuali casi con più incarichi prima di fissare i vincoli.
- **Consolidamento.** US-17 include solo le versioni inviate di schede e Sezione 1 del trimestre scelto. Durante una rettifica la versione già inviata resta valida fino alla conferma della successiva. Il Banco compila a mano il portale ministeriale. La versione da conservare a consegna effettuata è oggetto della proposta qui sotto. Per US-17 (#22, 26/11/2026) il team adotta come ipotesi di lavoro l'alternativa: vista sempre ricalcolata dalle consegne inviate e CSV, senza snapshot del consegnato. Lo snapshot resta rimandato finché il Banco non chiede di riprodurre il consegnato.

## Decisioni ancora aperte

Le raccomandazioni seguenti sono ipotesi da validare. L'ultima colonna indica la conferma necessaria per adottarle.

| Decisione aperta | Proposta e alternativa | Validazione |
| --- | --- | --- |
| **Scheda e firma (OQ-06)** | **Proposta.** Usare i campi obbligatori dell'Appendice B confermati dal committente. Per la firma proporre una dichiarazione esplicita al momento dell'invio autenticato, registrando autore e istante. **Alternativa.** Se il committente richiede un documento firmato secondo un processo esterno, definire il formato e la gestione del documento prima di implementarla. | Committente e Banco, prima di US-15/US-16. Confermare anche le categorie e i campi da includere. |
| **Periodo, titolari e rettifiche** | **Proposta.** Configurare una data limite per trimestre, con una consegna per titolare e periodo. Alla scadenza bloccare l'invio ordinario. Il Banco può riaprire un singolo invio con motivo e nuova scadenza. La rettifica produce una nuova versione. **Alternative.** Chiusura definitiva se basta una sola consegna oppure invii tardivi sempre ammessi e segnalati, se il Banco accetta dati in aggiornamento. | Committente e Banco, prima di fissare i vincoli d'invio. Confermare la settimana, chi deve inviare e se sedi o incarichi richiedono più schede. |
| **Origine e somma dei conteggi (OQ-14)** | **Proposta.** Inserire manualmente i conteggi per misura e categoria, includendo gli accessi diretti. Mostrare totali per categoria, tenendo distinguibili le fonti finché il Banco non conferma come trattare le sovrapposizioni. **Alternativa.** Precompilare dai dati delle richieste solo quando esiste un dato affidabile di erogazione, con integrazione manuale per le attività non tracciate. | Committente, Banco e OPT, prima di US-21 e US-17. Chiarire unità di conteggio, sovrapposizioni tra fonti e origine di un eventuale totale di persone distinte. |
| **Formato e riproducibilità (OQ-15)** | **Proposta.** Anteprima a schermo e CSV con i campi confermati. Quando il Banco registra la consegna, salvare una versione del consolidato con contenuto, trimestre, autore e data. Una correzione successiva genera un'altra versione. **Alternativa.** Vista sempre ricalcolata se il Banco non deve riprodurre il consegnato. Preferire Excel se il Banco richiede un foglio strutturato. **Ipotesi adottata (US-17).** Per US-17 (#22, 26/11/2026) il team adotta come ipotesi di lavoro l'alternativa: vista sempre ricalcolata dalle consegne inviate e CSV, senza snapshot del consegnato. Lo snapshot resta rimandato finché il Banco non chiede di riprodurre il consegnato. | Committente per i campi, Banco per formato e riproducibilità, prima di US-17. Se serve versionare il consegnato, registrare in un ADR dedicato il momento di chiusura e il trattamento delle rettifiche. |
| **Conservazione (OQ-16)** | **Proposta.** Distinguere le politiche per bozze, schede inviate, consolidati consegnati, backup e log. Generare gli export di lavoro su richiesta. Alla scadenza applicare la cancellazione concordata anche alle copie gestite da PICUS. **Alternativa.** Conservare anche gli export intermedi o un registro degli accessi dedicato se richiesto, con scopo, permessi e durata espliciti. | Committente e responsabile privacy, prima di usare dati reali. Confermare durate, cancellazione e necessità del registro. |
| **Carico e operatività (OQ-20, AB-04/05/08)** | **Proposta.** Partire da salvataggi e consolidamento sincroni con query limitate al trimestre. Usare le ipotesi di QS-06 (100 utenti contemporanei, P95 del salvataggio < 2 s ed errori server < 0,1%). Per il rilascio reale preparare database persistente, monitoraggio, backup e prova di ripristino nella finestra concordata. **Alternative.** Consolidamento in background se le misure mostrano contesa. Ripristino a un punto nel tempo o replica se il piano base non recupera gli invii confermati nei guasti concordati. | Committente per volumi, finestra critica e fermo. Team per misure e piano operativo prima del rilascio reale. |
| **Solleciti (OQ-13)** | **Proposta.** Mostrare nella dashboard gli operatori attesi che devono ancora inviare e usare il promemoria manuale di US-12. **Alternativa.** Se è richiesta l'automazione, valutare `reporting → communications.api` per far decidere al modulo titolare della scadenza quando sollecitare, oppure una lettura dei mancanti da `communications` se è quel modulo a orchestrare l'invio. | Banco e team prima di US-18, se inclusa. Per automatizzare va aggiornata la regola di dipendenza di ADR-010. **27/11/2026:** attuata la proposta con US-18 (#23): la dashboard apre il form di invio già compilato per gli operatori da sollecitare, senza nuovi archi tra moduli ([guida](../sviluppo/25-us-18-dashboard-scadenze.md)). |

Fonte e stato delle ipotesi sono nel [registro delle questioni aperte](../requirements/06-open-questions-log.md). Registrare nell'issue #143 esito, data e riferimento di ogni conferma o rinvio.

**Validazione proposta in due passaggi.** Il gruppo può accettare per primo il confine del modulo, i permessi e le regole comuni d'invio. Questo permette di preparare US-15 e US-16 con dati fittizi mentre il committente conferma campi, firma e termini. Registrare separatamente le decisioni sul consolidamento e le condizioni per l'uso di dati reali.

## Alternative considerate

- **Dati in `requests` o in `identity`.** Riuserebbero parte dei dati operativi o anagrafici, ma le schede hanno ciclo di vita, autorizzazione e conservazione propri. US-15 include attività senza richiesta PICUS e US-21 aggiunge conteggi per OPT e misura.
- **Servizio separato.** Consentirebbe di dimensionare il carico trimestrale in modo indipendente. Aggiungerebbe un deployment e coordinamento sui dati. Si parte dal modulo nello stesso processo e si applicano le condizioni di estrazione misurabili di ADR-001.
- **Elaborazione in background.** Può ridurre la contesa su consolidamenti pesanti a costo di gestione dei lavori e dei retry. Si parte da elaborazione sincrona su query circoscritte al trimestre. Se le misure mostrano interferenze, si valuta il passaggio in background nel monolite.

## Conseguenze e verifiche previste

| Scenario | Evidenza da raccogliere |
| --- | --- |
| **QS-04, QS-01 e QS-03** | Matrice ruolo/funzione con proprietario, altro operatore, due OPT, Banco e Amministratore Account. Provare accessi diretti a dettaglio ed export e modifiche fuori perimetro. Verificare che schede, registri ed export non includano identificativi degli assistiti. |
| **Integrità di invii ed export** | Provare annullamento della transazione, retry e invii concorrenti sia per schede sia per Sezione 1. Verificare stati separati, selezione del trimestre, esclusione delle bozze, conteggi con categorie sovrapposte e comportamento dopo una rettifica secondo la decisione su US-17. |
| **QS-06** | Misurare salvataggi e invii concorrenti durante il consolidamento, rilevando anche l'impatto su richieste e comunicazioni. Registrare configurazione, carico, P95 ed errori e confrontarli con le soglie validate. |
| **QS-07** | Nell'ambiente persistente, misurare il tempo di ripresa dopo un guasto e verificare che tutte le schede e i conteggi già confermati siano recuperati. Pianificare gli interventi fuori dalla finestra critica una volta confermata. La demo H2 in memoria serve alle prove funzionali. |
| **QS-09, se si attiva US-18** | Verificare che il sollecito raggiunga il gruppo scelto tramite US-12 e che la conferma di lettura resti nel modulo `communications`. |

Partire da US-15 e US-16 insieme. US-21 fornisce la seconda fonte necessaria a US-17. Per US-18 si aggiunge la dashboard al flusso manuale di US-12 già disponibile. Le prove eseguite e le decisioni accettate vanno collegate alle rispettive storie.

**Modifica registrata (US-17/#22, 26/11/2026):** `reporting` può leggere `requests.api`, cioè il solo contratto `RequestStatisticsQueryService` (conteggi delle richieste per OPT, [09 §3.5](../architecture/09-api-dei-moduli.md#35-requests)), necessario a US-17 per il consolidamento trimestrale. Il confine resta invariato: `reporting` non accede alle classi interne di `requests` (`domain`, `application`, `infrastructure`, `web`), e la regola ArchUnit in `ProductionArchitectureTests` lo verifica. Nessun'altra dipendenza cambia. Il gruppo deve approvare la modifica prima del merge.

## Verifica S3 del 02/12/2026 (#184)

La verifica confronta la decisione con il codice. Le risposte del committente sono un'altra cosa: vedi i residui in fondo.

| Punto della decisione | Nel codice di `823af4d` | Esito |
| --- | --- | --- |
| `reporting` possiede schede, conteggi e stati di consegna | Cinque tabelle, nessuna letta da altri moduli | Confermato |
| Usa solo `identity.api`, `organizations.api`, `catalog.api`, `requests.api` | `reportingDependsOnlyOnAllowedModuleApis` e `reportingDoesNotReachRequestsInternals` verdi | Confermato |
| Nessun arco con `communications` per i solleciti | Il Banco passa dal form, con una POST dal browser ([C&C §4.2](../architecture/04-component-connector-view.md#42-dalla-dashboard-al-sollecito-inviato)) | Confermato |
| Nessun modulo dipende da `reporting` | Vero, compreso il guscio `shell`. L'arco entrato con #149 per il contatore del menu è stato tolto con [#211](https://github.com/SAD-2026-UNINA-Projects/picus-G04-NotSoSAD/issues/211): il numero lo mette nella pagina `reporting` | Confermato (`noDomainModuleDependsOnReporting`, `shellDependsOnlyOnAllowedModuleApis`) |
| Consolidato | Vista ricalcolata e CSV, senza copia del consegnato | Ipotesi adottata, OQ-15 aperta |

**Residui.** L'issue #143 è chiusa dal 25/11 e non va riaperta. Le domande del committente sono seguite da [#166](https://github.com/SAD-2026-UNINA-Projects/picus-G04-NotSoSAD/issues/166) (OQ-14, OQ-15), [#174](https://github.com/SAD-2026-UNINA-Projects/picus-G04-NotSoSAD/issues/174) (OQ-06) e [#173](https://github.com/SAD-2026-UNINA-Projects/picus-G04-NotSoSAD/issues/173) (OQ-16). Periodo, rettifiche (nessuna riapertura dopo l'invio) e carico reale (OQ-20) restano ipotesi.
