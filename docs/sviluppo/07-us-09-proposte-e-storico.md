# US-09: identità e storico delle proposte

> Proposta del 14/11/2026, da rivedere con il gruppo. Riferimenti: [issue #13](https://github.com/SAD-2026-UNINA-Projects/picus-G04-NotSoSAD/issues/13), [perimetro MVP §9.1](../requirements/07-mvp.md), [ADR-003](../adr/ADR-003-struttura-interna-dei-moduli.md), [ADR-004](../adr/ADR-004-strategia-di-persistenza.md), AB-12 dell'[architecture backlog](../architecture/07-architecture-backlog.md).

## Perimetro di questo passo

Estende la base della [PR #67](https://github.com/SAD-2026-UNINA-Projects/picus-G04-NotSoSAD/pull/67) con identità del tentativo, storico persistito e risposte vincolate alla proposta aperta. Il Banco registra la risposta ricevuta dal candidato solo per il Centro PICUS, che non ha account. OPT erogatrici e Operatori pagati dal Banco rispondono dal proprio account (decisione del PO del 18/11/2026). Questa guida descrive il primo passo di US-09; il successivo collegamento dell’elenco a `providers.api` è descritto in [08-us-09-erogatori-per-misura.md](08-us-09-erogatori-per-misura.md). L’issue completa resta aperta. La risposta diretta del candidato nell'app rimane fuori da questo passo.

## Modello e invarianti

`ServiceRequest` rimane l'aggregato proprietario delle proposte. `RequestProposal` è un'entità interna a `requests.domain`, senza repository autonomo e senza setter. Il suo UUID identifica il tentativo: non è l'UUID dell'erogatore. Un eventuale nuovo tentativo verso lo stesso erogatore riceve un nuovo UUID.

Ogni proposta conserva:

| Dato | Significato |
| --- | --- |
| `id` | Identificativo univoco del tentativo, assegnato alla creazione |
| `providerId` | Erogatore a cui il Banco registra la proposta |
| `proposedAt` | Istante della proposta |
| `status` | `PENDING`, `REFUSED`, `ACCEPTED` oppure `CANCELLED` |
| `resolvedAt` | Istante in cui viene registrato l'esito, assente per una proposta ancora aperta |

`pendingProposalId` nella richiesta identifica l'unico tentativo aperto. I metodi dell'aggregato verificano sia lo stato della richiesta sia l'UUID del tentativo prima di applicare una risposta. Lo storico mantiene l'ordine dei tentativi e non viene cancellato con un rifiuto.

| Operazione | Esito della proposta | Stato della richiesta |
| --- | --- | --- |
| Nuova proposta | Nuovo tentativo `PENDING`, solo se non ne esiste un altro aperto | Resta `IN_LAVORAZIONE` |
| Rifiuto del candidato | Il tentativo corrente diventa `REFUSED` e resta nello storico | Resta `IN_LAVORAZIONE`; è possibile una nuova proposta |
| Accettazione | Il tentativo corrente diventa `ACCEPTED` | Diventa `ACCETTATA` |
| Rifiuto finale del Banco | L'eventuale tentativo aperto diventa `CANCELLED`, senza essere eliminato | Diventa `RIFIUTATA`, con motivazione facoltativa |

`CANCELLED` è soltanto l'esito di una proposta rimasta aperta quando il Banco chiude la pratica. Non introduce lo stato *Annullata* per la richiesta e non attribuisce un rifiuto al candidato quando è il Banco a chiudere. Il Banco può riproporre la pratica a un candidato che l'ha già rifiutata: l'erogatore può tornare disponibile nei giorni interessati, anche per accordi presi fuori da PICUS. La decisione del PO del 15/11 è stata validata da Matteo e Suman il 16/11 ed è registrata in AB-12 e nel criterio 3 di US-09. Ogni riproposta apre un nuovo tentativo con un UUID distinto, per impedire che risposte vecchie alterino quello nuovo.

## Persistenza e concorrenza

Le due tabelle appartengono a `requests`: `service_requests` e `request_proposals`, collegate con `request_id`. La raccolta ordinata è salvata tramite JPA; non si usano SQL nativo o tabelle di altri moduli. La richiesta e la proposta hanno una versione per rilevare aggiornamenti concorrenti; anche il rifiuto intermedio modifica `pendingProposalId`, quindi partecipa al controllo sulla versione della richiesta.

Due sessioni che provano ad aprire proposte contemporaneamente, oppure a registrare esiti diversi dello stesso tentativo, non possono entrambe completare la scrittura. Il conflitto HTTP richiede di aggiornare la pagina. I test usano transazioni e contesti di persistenza distinti e verificano che l'operazione perdente non lasci tentativi o stati incoerenti nel database.

Si conserva la configurazione della demo di ADR-004: H2 in memoria con schema ricreato all'avvio. La persistenza dello storico è verificata dopo scrittura e rilettura dal database, ma non promette conservazione dopo il riavvio della demo. Migrazioni e deployment reale restano in AB-08/AB-04.

## Flusso HTTP e visibilità

Le azioni del Banco mantengono i percorsi esistenti:

- `POST /banco/requests/{id}/propose` riceve `providerId` e apre un nuovo tentativo.
- `POST /banco/requests/{id}/provider-refusal` e `/accept` ricevono **`proposalId`**, non `providerId`.
- `POST /banco/requests/{id}/reject` mantiene la motivazione del rifiuto finale, se presente.

Una risposta riferita a una proposta precedente, già chiusa o di un'altra richiesta non cambia il tentativo corrente. Il rifiuto del candidato registrato dal Banco torna al dettaglio con un avviso; l'accettazione con appuntamento riceve ancora **409** (#262). Una vecchia pagina che invia soltanto `providerId` non può applicare la risposta: manca il parametro obbligatorio e la risposta è **400**. Le regole per ruolo e CSRF restano obbligatorie.

La vista Banco mostra candidato corrente, date ed esiti dello storico. Il form di nuova proposta appare quando non esiste un tentativo aperto; i form di risposta sono legati all'UUID del tentativo aperto e non consentono di selezionare liberamente un altro candidato. I nomi mostrati derivano dall'elenco corrente; la storia conserva gli UUID, non una copia dell'anagrafica. Se un erogatore non è più nell'elenco, la vista lo segnala.

La vista OPT e i contratti `requests.api` restano privi di candidati e rifiuti intermedi. Nel dettaglio web OPT, dopo l’accettazione, compare soltanto l’erogatore finale con nome operativo, tipo e comune (feedback PO del 18/11, [guida US-11](09-us-11-stato-notifiche.md)); lo storico resta riservato al Banco. `BancoRequestDetails` e `ProposalDetails` sono viste del livello application, utilizzate solo all'interno di `requests` dopo la verifica del ruolo Banco. Non viene cambiata nessuna firma API tra moduli. Il log aggiunge `proposalId`, senza nota, motivazione o altri dati degli assistiti; non sostituisce un registro di audit immutabile (AB-02).

Le pagine di storico (`GET /banco/history`, `GET /opt/history`, `GET /operatore/history`) mostrano le proposte concluse in blocchi da 25 righe (`HISTORY_PAGE_SIZE`), ordinate dalla più recente, con il filtro `esito` (`accettate`, `rifiutate`, o assente/sconosciuto per tutte) e il parametro `pagina`:

- i valori assenti, negativi o non numerici di `pagina` sono trattati come pagina `0`;
- il servizio applica il tetto superiore `MAX_HISTORY_PAGE = 10 000` (dopo i controlli di ruolo e candidato); alla pagina limite `hasNext` è forzato a falso così il link «Meno recenti» non punta mai a una pagina vuota;
- le pagine oltre il tetto o oltre i dati disponibili restituiscono `200 OK` con elenco vuoto, il messaggio «Nessuna proposta in questa pagina.» e il link «Prima pagina» che conserva il filtro `esito`.

## Verifiche e lavoro successivo

- `ProposalHistoryTests`: UUID diversi anche per lo stesso erogatore, risposte obsolete rifiutate, storico conservato, chiusura finale e protezione della raccolta.
- `ProposalHistoryFlowTests`: MockMvc, sicurezza e database reali; A rifiuta → B accetta con rilettura dello storico; reinvio della vecchia risposta; proposta di un'altra pratica; visibilità Banco/OPT e moduli legati alla proposta corrente.
- `ProposalConcurrencyTests`: transazioni distinte per doppia proposta e risposte concorrenti.
- Test della matrice ruoli, ArchUnit e soglie JaCoCo della base mantenuti, senza esclusioni aggiuntive.

Nella prima versione di questo passo i due candidati erano dati esclusivi dei test. Con il [passo successivo](08-us-09-erogatori-per-misura.md), demo e test del flusso usano `ProviderQueryService` e tre profili precaricati nel database, con validazione del candidato per la misura della richiesta. Restano separati ordinamento automatico (US-08a/US-08b), accesso diretto dei candidati e notifiche.

Verifica locale del 14/11/2026 con Java 21: `mvn --batch-mode --no-transfer-progress clean verify` superato, **191 test**, zero errori/fallimenti. JaCoCo: **438/463 linee (94,60%)**, **120/140 rami (85,71%)**, senza nuove esclusioni o dipendenze. Nessuna modifica a regole o fixture ArchUnit.
