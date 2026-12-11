# Matrice ruolo-funzione (US-03, AB-01)

Proposta del 14/11/2026, da validare con il gruppo. `RoleAccessMatrixTests`, con MockMvc e la configurazione di sicurezza reale, verifica per tutti e quattro i ruoli le quattro aree (`/opt`, `/banco`, `/operatore`, `/admin`), la home con il link alla propria area e il cambio password; il login è pubblico. La riga «Liste delle richieste dell'operatore» è verificata solo per l'operatore pagato dal Banco, e il logout non è coperto da quel test.

| Funzione | OPT | Banco | Operatore pagato dal Banco | Amministratore Account |
| --- | --- | --- | --- | --- |
| Area OPT (`/opt`, `/opt/**`) | Sì | No | No | No |
| Area Banco (`/banco`, `/banco/**`) | No | Sì | No | No |
| Area operatore (`/operatore`) | No | No | Sì, senza dati di richieste | No |
| Area account (`/admin`, `/admin/**`) | No | No | No | Sì |
| Proposte ricevute (`/operatore/proposals`, `/operatore/proposals/**`) | No | No | Sì, solo le proposte aperte verso il proprio account | No |
| Storico delle proposte (`/operatore/history`) | No | No | Sì, solo le proposte rivolte ai propri erogatori | No |
| Scheda trimestrale (`/operatore/reporting/sheet`, `/**`) | No | No | Sì, solo la propria | No |
| Altre rotte `/operatore/**` | No | No | No | No |
| Home, cambio password e logout | Sì | Sì | Sì | Sì |
| Login e recupero credenziali | Pubblici | Pubblici | Pubblici | Pubblici |

Le rotte sotto `/operatore/` non elencate sopra sono negate a tutti (`denyAll` in `SecurityConfiguration`). Le funzioni di ogni area sono descritte nelle sezioni che seguono.

La protezione per ruolo non basta all'isolamento tra OPT: le letture dei dati delle richieste devono usare l'organizzazione dell'utente autenticato e repository con `organizationId` obbligatorio (K6, ADR-005). La prova HTTP con due OPT è in `RequestFlowTests`: un utente Alpha riceve 404 per una pratica Beta, con la stessa risposta di una pratica inesistente e senza il contenuto riservato. La prova è ripetuta nel verso Beta → Alpha; un parametro `organizationId` non può alterare il filtro. `RequestServiceTests` verifica anche il rifiuto prima di accedere ai repository quando manca il ruolo o l'organizzazione. AB-01 ha ora una verifica tecnica; la matrice resta una proposta da validare con il gruppo.

## Funzioni sui dati delle richieste

Ogni riga è verificata con tutti i ruoli da `RequestFlowTests`, con MockMvc, Spring Security e database H2 reali. CSRF è verificato separatamente sulle scritture.

| Funzione | OPT | Banco | Operatore pagato dal Banco | Amministratore Account |
| --- | --- | --- | --- | --- |
| Elenco, form e dettaglio OPT (`GET /opt/requests`, `/new`, `/{id}`) | Solo propria organizzazione | No | No | No |
| Invio (`POST /opt/requests`) | Organizzazione ricavata dall'utente | No | No | No |
| Elenco e dettaglio globali (`GET /banco/requests`, `/{id}`) | No | Sì: elenco in quattro sezioni FIFO senza UUID; si apre solo la prima Inviata, le altre danno un avviso | No | No |
| Richieste chiuse (`GET /banco/requests/closed`) | No | Sì: tutte le accettate o le rifiutate, 50 per pagina, dalla più recente | No | No |
| CSV della coda e delle chiuse (`GET /banco/requests/export.csv`, `/closed/export.csv`, US-33) | No | Sì: le stesse righe a schermo, le chiuse senza pagine | No | No |
| Presa in carico (`POST /banco/requests/{id}/take-charge`) | No | Sì, prima Inviata in ordine FIFO | No | No |
| Proposta (`POST /banco/requests/{id}/propose`) | No | Sì, una aperta per volta | No | No |
| Rifiuto intermedio (`POST /banco/requests/{id}/provider-refusal`) | No | Sì, solo se il candidato corrente è il Centro PICUS (senza account) | No | No |
| Registrazione accettazione (`POST /banco/requests/{id}/accept`) | No | Sì, solo se il candidato corrente è il Centro PICUS (senza account) | No | No |
| Proposte ricevute (`GET /opt/proposals`) | Solo proposte aperte verso la propria organizzazione (OPT erogatrice) | No | No | No |
| Richieste assegnate a me (sezione di `GET /opt/requests` e `GET /operatore/proposals`) | Solo richieste accettate da un erogatore della propria organizzazione, con dati minimi (misura, destinatario, nota, data di accettazione) | No | Sì, solo se accettate da un erogatore collegato al proprio account, con dati minimi | No |
| Risposta del candidato con account (`POST /opt/proposals/{requestId}/{proposalId}/accept` e `/refuse`) | Solo se la proposta è verso la propria organizzazione | No | No | No |
| Risposta del candidato con account (`POST /operatore/proposals/{requestId}/{proposalId}/accept` e `/refuse`) | No | No | Solo se la proposta è verso il proprio account | No |
| Rifiuto finale (`POST /banco/requests/{id}/reject`) | No | Sì, motivazione facoltativa | No | No |
| Storico proposte Banco (`GET /banco/history`) | No | Sì, paginato con filtro `esito` | No | No |
| Storico OPT (`GET /opt/history`) | Solo esiti richieste della propria organizzazione e proposte ricevute dai propri erogatori | No | No | No |
| Storico operatore (`GET /operatore/history`) | No | No | Solo proposte ricevute dal proprio account | No |

L'accesso ai percorsi `/history` per tutti i quattro ruoli è verificato in `RoleAccessMatrixTests`; paginazione, filtri e isolamento dell'erogatore sono verificati in `ProposalHistoryFlowTests`.

La consultazione tramite `requests.api.RequestQueryService` applica lo stesso filtro dell'OPT corrente. I casi d'uso Banco hanno metodi distinti e non passano da una lettura OPT senza filtro.

Gli account demo, BCrypt, CSRF, gli header di sicurezza e il cambio/reset password approvati in US-02 sono riusati da main. Nessun blocco dopo tentativi, scadenza periodica delle password, rate limit o durata di conservazione dell'audit viene introdotto. Il blocco dopo i tentativi falliti e il limite di richieste sono arrivati dopo, con la #157 (sezione seguente).

## Limiti contro le richieste abusive (#157)

Valgono per tutti i ruoli e anche prima dell'accesso. Le soglie sono **ipotesi da validare** con il Banco e con l'uso reale: si cambiano con variabili d'ambiente, senza rilasciare un nuovo `picus.jar` ([01-ambiente-e-comandi.md](01-ambiente-e-comandi.md)).

| Limite | Soglia predefinita | Perché questa soglia | Dove | Test |
| --- | --- | --- | --- | --- |
| Accessi falliti per coppia username e IP | 5 errori in 15 minuti, poi blocco di 15 minuti. Durante il blocco anche la password giusta è respinta e la pagina di accesso lo spiega. Un accesso riuscito azzera gli errori | Chi sbaglia una password la riprova 2 o 3 volte; 5 lascia margine. 15 minuti rallentano molto chi prova le password a ripetizione e non fermano a lungo chi ha sbagliato, che può anche usare «Password dimenticata?». Il conteggio è per coppia: colleghi della stessa sede dietro lo stesso IP non si bloccano a vicenda, e gli username inesistenti si contano come gli altri | `LoginAttempts` (porta in `identity.domain`), `LoginAttemptService` (`identity.application`), `LoginAttemptsFilter` nella catena di Spring Security | `LoginAttemptServiceTests`, `LoginLockoutFlowTests` |
| Richieste per IP | 300 al minuto, poi `429 Too Many Requests` con `Retry-After` fino alla fine del minuto. I file statici (`/css`, `/js`, `/fonts`, `/img`) non si contano. Con HTTPS obbligatorio non si contano nemmeno le richieste HTTP, che ricevono sempre il redirect a HTTPS | Una persona apre poche pagine al minuto, ognuna una sola richiesta contata. 300 lasciano spazio a una sede con molti operatori dietro lo stesso IP e fermano chi scarica pagine a raffica | `RequestRateLimitFilter`, nella catena di Spring Security dopo gli header (il 429 ha HSTS) e prima di CSRF e autenticazione | `RequestRateLimiterTests`, `RequestRateLimitFlowTests`, `HttpsServerTests` |

I contatori sono in memoria: valgono per una sola istanza, come previsto dal monolite a istanza singola ([ADR-001](../adr/ADR-001-monolite-modulare.md)), e si azzerano al riavvio. Con più istanze servirà un archivio condiviso. La pulizia periodica `ExpiredLimitsCleanup` toglie le voci scadute al primo passaggio utile, anche a mappa non piena. Ogni passaggio è pianificato 60 secondi dopo la fine del precedente (`fixedDelay`): username e IP restano in memoria circa un minuto più la durata del passaggio dopo la fine del blocco o della finestra, senza un massimo garantito. Le mappe hanno anche una dimensione massima, rispettata con richieste concorrenti, così un attacco da molti IP non esaurisce la memoria. Nel log restano solo l'evento e l'ID di correlazione: né username, né IP, né percorso (QS-03).

## Notifiche dell'esito (US-11)

Ogni riga è verificata con tutti e quattro i ruoli da `OutcomeNotificationFlowTests`, usando MockMvc, sicurezza e database reali.

| Funzione | OPT | Banco | Operatore pagato dal Banco | Amministratore Account |
| --- | --- | --- | --- | --- |
| Elenco (`GET /opt/notifications`) | Solo propria organizzazione; conteggio personale | No | No | No |
| Segna come vista (`POST /opt/notifications/{requestId}/seen`) | Solo propria organizzazione e account corrente, con CSRF | No | No | No |

Notifica assente o di un'altra OPT: 404 uniforme. Parametri client `organizationId`/`userId` non cambiano destinatario o lettore. La consultazione personale non è prova ministeriale di lettura (US-14/QS-09). Dettagli e ipotesi da validare in [guida US-11](09-us-11-stato-notifiche.md) e [ADR-006](../adr/ADR-006-notifiche-esito-in-requests.md).

## Misure e capacità OPT (US-05)

| Funzione | OPT | Banco | Operatore pagato dal Banco | Amministratore Account |
| --- | --- | --- | --- | --- |
| Consultazione e modifica `/opt/measures` | Solo propria organizzazione, scritture con CSRF | No | No | No |
| Consultazione globale `GET /banco/offered-measures` | No | Sì, sola lettura | No | No |

`OfferedMeasureFlowTests` usa account seed reali per il percorso Alpha/Beta/Banco e la matrice della consultazione; `OfferedMeasureControllerTests` verifica anche il rifiuto delle scritture degli altri ruoli e senza CSRF. [Guida US-05](12-us-05-misure-capacita.md).

## Gruppi di destinatari (US-24)

| Funzione | OPT | Banco | Operatore pagato dal Banco | Amministratore Account |
| --- | --- | --- | --- | --- |
| Elenco, dettaglio e form `GET /banco/recipient-groups/**` | No | Sì | No | No |
| Creazione, modifica ed eliminazione `POST /banco/recipient-groups/**` | No | Sì, con CSRF | No | No |
| Tipologia dell'OPT nella pagina `/admin/organizations/{id}/edit` | No | No | No | Sì, con CSRF |
| Form di invio e storico `GET /banco/communications` | No | Sì | No | No |
| Invio a tutte le OPT, a tutti gli operatori o a un gruppo, con esclusioni, oppure a operatori scelti uno per uno (US-18) `POST /banco/communications` | No | Sì, con CSRF | No | No |

Le pagine del Banco sono protette due volte: dalla regola `/banco/**` e da `@PreAuthorize` sul controller. `RoleAccessMatrixTests` verifica `/banco/recipient-groups` e `/banco/communications` con tutti e quattro i ruoli (ADR-010 §4). `RecipientGroupFlowTests` verifica l'accesso del Banco, il rifiuto per gli altri tre ruoli, il rifiuto senza CSRF e la risposta 404 per un gruppo inesistente; `GroupCommunicationFlowTests` verifica l'invio a un gruppo con esclusioni, il rifiuto per l'OPT e senza CSRF. La modifica della tipologia è in `AccountAdministrationFlowTests`. [Guida US-24](17-us-24-gruppi-destinatari.md).

## Area comunicazioni dei destinatari (US-12d, #147)

| Funzione | OPT | Banco | Operatore pagato dal Banco | Amministratore Account |
| --- | --- | --- | --- | --- |
| Elenco `GET /communications` | Solo le comunicazioni con la riga della propria organizzazione | No (403) | Solo le comunicazioni con la riga del proprio account | No (403) |
| Apertura `POST /communications/{id}/open` | Solo proprie, con CSRF; altrimenti 404 | No (403) | Solo proprie, con CSRF; altrimenti 404 | No (403) |
| Dettaglio `GET /communications/{id}`, di sola lettura | Solo proprie; altrimenti 404 | No (403) | Solo proprie; altrimenti 404 | No (403) |

Regola per ruolo in `SecurityConfiguration` e `@PreAuthorize` sul controller; la visibilità la decide `CommunicationAccessPolicy` dalle righe destinatario salvate all'invio (ADR-010 §1, §4). Una comunicazione di un'altra OPT dà la stessa risposta di una che non esiste. `RoleAccessMatrixTests` verifica `/communications` con tutti e quattro i ruoli; `CommunicationInboxFlowTests` verifica isolamento tra due OPT, 404 uniforme, apertura solo via POST con CSRF e badge.

## Conferma di lettura (US-14, #18)

| Funzione | OPT | Banco | Operatore pagato dal Banco | Amministratore Account |
| --- | --- | --- | --- | --- |
| Conferma `POST /communications/{id}/confirm` | Solo proprie, con CSRF; altrimenti 404 | No (403) | Solo proprie, con CSRF; altrimenti 404 | No (403) |
| Stato di lettura `GET /banco/communications/{id}`: percentuale, non confermate, registro | No (403) | Sì; comunicazione assente 404 | No (403) | No (403) |

Stesse regole di sicurezza dell'area comunicazioni e delle pagine del Banco. `CommunicationReadReceiptFlowTests` verifica i quattro ruoli su entrambi i percorsi, il CSRF, l'isolamento tra due OPT e il 404 uniforme. [Guida US-14](20-us-14-conferma-lettura.md).

## Allegati alle comunicazioni (US-13)

Ogni riga è verificata con i ruoli del sistema da `CommunicationAttachmentServiceTests` e `CommunicationAttachmentFlowTests` (MockMvc, Spring Security e H2 reali).

| Funzione | OPT | Banco | Operatore pagato dal Banco | Amministratore Account |
| --- | --- | --- | --- | --- |
| Caricamento allegati in composizione (`POST /banco/communications`, multipart) | No | Sì (PDF, DOCX, XLSX; max 10 MB per file) | No | No |
| Download allegato lato Banco (`GET /banco/communications/{id}/attachments/{attachmentId}`) | No (403) | Sì | No (403) | No (403) |
| Download allegato lato destinatario (`GET /communications/{id}/attachments/{attachmentId}`) | Solo comunicazioni destinate alla propria OPT (altrimenti 404) | No (403) | Solo comunicazioni destinate al proprio account (altrimenti 404) | No (403) |

Allegato inesistente o associato a una comunicazione diversa: risposta **404** uniforme. Richieste anonime: redirect al `/login`. [Guida US-13](18-us-13-allegati-comunicazioni.md).

## Schede operatore (US-06, #8)

Le schede sono nel modulo `providers`; le rotte stanno sotto `/banco/**`, quindi la regola di accesso è quella dell'area Banco. `RoleAccessMatrixTests` verifica `/banco/operators` e `/banco/operators/new` con tutti e quattro i ruoli; `OperatorSheetFlowTests` verifica elenco, creazione, modifica, CSRF e 404 per una scheda inesistente. Il controllo del ruolo `OPERATORE_BANCO` è anche in `OperatorSheetService` (`OperatorSheetServiceTests`).

| Funzione | OPT | Banco | Operatore pagato dal Banco | Amministratore Account |
| --- | --- | --- | --- | --- |
| Elenco delle schede `GET /banco/operators` | No | Sì | No | No |
| Nuova scheda `GET` e `POST /banco/operators/new` (`tipo=BANCO` o `tipo=OPT`) | No | Sì, con CSRF | No | No |
| Modifica `GET` e `POST /banco/operators/{id}/edit` | No | Sì, con CSRF; 404 se la scheda non esiste | No | No |
| Contatti degli operatori pagati dal Banco (`IdentityQueryService.findOperatorContact`) | No | Sì, solo nella scheda | No | No |
| Proposte ricevute dell'OPT per i propri operatori di tipo 3 (`GET /opt/proposals`, colonna «Erogatore») | Solo proposte verso la propria organizzazione | No | No | No |

[Guida US-06](21-us-06-profilazione-operatori.md).

## Dati quantitativi OPT (Sezione 1) — Rendicontazione trimestrale (US-21, #20)

Ogni riga è verificata da `RoleAccessMatrixTests` e `SectionOneFlowTests` (MockMvc, Spring Security e H2 reali).

| Funzione | OPT | Banco | Operatore pagato dal Banco | Amministratore Account |
| --- | --- | --- | --- | --- |
| Consultazione prospetto `GET /opt/reporting/section-one` | Sì, solo dati della propria organizzazione (`QS-01`) | No (403) | No (403) | No (403) |
| Salvataggio bozza e invio definitivo `POST /opt/reporting/section-one/draft`, `/submit` | Sì, con CSRF, solo propria organizzazione finché non `Inviata` | No (403) | No (403) | No (403) |
| Consultazione aggregati trimestrali e stato OPT `GET /banco/reporting/section-one` | No (403) | Sì (solo consegne `Inviata` negli aggregati) | No (403) | No (403) |

Trimestre non valido: `400 Bad Request`. Richieste anonime: redirect a `/login`. [Guida US-21](22-us-21-sezione-1-opt.md).

## Scheda trimestrale operatori (US-15)

Ogni riga è verificata da `RoleAccessMatrixTests` e `OperatorQuarterlySheetFlowTests` (MockMvc, Spring Security e H2 reali).

| Funzione | OPT | Banco | Operatore pagato dal Banco | Amministratore Account |
| --- | --- | --- | --- | --- |
| Consultazione scheda personale `GET /operatore/reporting/sheet` | No (403) | No (403) | Sì, solo la propria scheda (`QS-04`, `US-16`) | No (403) |
| Salvataggio bozza e firma/invio `POST /operatore/reporting/sheet/draft`, `/submit` | No (403) | No (403) | Sì, con CSRF, solo propria scheda finché non `Inviata` | No (403) |
| Elenco consegne e aggregati `GET /banco/reporting/sheets` | No (403) | Sì (totali e dettagli solo su schede `Inviata`) | No (403) | No (403) |
| Dettaglio scheda inviata `GET /banco/reporting/sheets/{id}` | No (403) | Sì (`404` su bozza o assente) | No (403) | No (403) |

Trimestre non valido: `400 Bad Request`. Richieste anonime: redirect a `/login`. [Guida US-15](23-us-15-scheda-trimestrale.md).

## Riepilogo trimestrale per il portale (US-17, #22)

Ogni riga è verificata da `RoleAccessMatrixTests` e `QuarterlySummaryFlowTests` (MockMvc, Spring Security e H2 reali).

| Funzione | OPT | Banco | Operatore pagato dal Banco | Amministratore Account |
| --- | --- | --- | --- | --- |
| Pagina del riepilogo `GET /banco/reporting/summary?quarter=` | No (403) | Sì | No (403) | No (403) |
| Download CSV `GET /banco/reporting/summary/export/{sezione}.csv`, con `{sezione}` in `operatori`, `opt`, `sezione-1` | No (403) | Sì; sezione inesistente `404` | No (403) | No (403) |

Trimestre non valido: `400 Bad Request`. Richieste anonime: redirect a `/login`. [Guida US-17](24-us-17-export-portale.md).

## Export CSV degli elenchi del Banco (US-33, #195)

Ogni riga è verificata da `RoleAccessMatrixTests` per tutti e quattro i ruoli e dai test di flusso di ogni modulo (MockMvc, Spring Security e H2 reali).

| Funzione | OPT | Banco | Operatore pagato dal Banco | Amministratore Account |
| --- | --- | --- | --- | --- |
| CSV della coda `GET /banco/requests/export.csv` | No (403) | Sì; le righe delle quattro sezioni della pagina, senza la nota della richiesta | No (403) | No (403) |
| CSV delle chiuse `GET /banco/requests/closed/export.csv?esito=` | No (403) | Sì; tutte le accettate o le rifiutate, senza pagine | No (403) | No (403) |
| CSV dell'offerta `GET /banco/offered-measures/export.csv?misura=&provincia=&comune=` | No (403) | Sì; filtro sconosciuto = nessun filtro, come la pagina | No (403) | No (403) |
| CSV delle schede `GET /banco/reporting/sheets/export.csv?quarter=&stato=` | No (403) | Sì; ore e destinatari solo delle schede `Inviata`; trimestre o stato non validi `400` | No (403) | No (403) |

Richieste anonime: redirect a `/login`. [Guida US-33](28-us-33-export-csv-elenchi.md).

## Appuntamento all'accettazione (US-36, #215)

> **Superata da US-42 (#249):** l'erogatore non fissa più l'appuntamento. Le righe aggiornate sono nella sezione successiva.

Le pagine sono verificate per i quattro ruoli da `RoleAccessMatrixTests.appointmentPagesAreOpenOnlyToTheirRole` e nel merito da `AppointmentAcceptanceFlowTests` (MockMvc, Spring Security e H2 reali).

| Funzione | OPT | Banco | Operatore pagato dal Banco | Amministratore Account |
| --- | --- | --- | --- | --- |
| Accetta e fissa (`GET`/`POST /opt/proposals/{id}/{proposta}/accept`) | Solo proposte ai propri erogatori; per le altre 404 | No (403) | No (403) | No (403) |
| Accetta e fissa (`GET`/`POST /operatore/proposals/{id}/{proposta}/accept`) | No (403) | No (403) | Solo le proprie proposte; per le altre 404 | No (403) |
| Fissa una richiesta già accettata (`/opt/assigned/{id}/appointment`, `/operatore/assigned/{id}/appointment`) | Solo se l'ha accettata un suo erogatore; altrimenti 404 | No (403) | Solo le proprie; altrimenti 404 | No (403) |
| Accetta e fissa per il Centro PICUS (`GET`/`POST /banco/requests/{id}/accept`) | No (403) | Solo per erogatori senza account; per gli altri messaggio e ritorno al dettaglio | No (403) | No (403) |
| Fissa per il Centro PICUS (`/banco/requests/{id}/appointment`) | No (403) | Come sopra | No (403) | No (403) |

Richieste anonime: redirect a `/login`. [Guida US-36](29-us-36-appuntamento-accettazione.md).

## Appuntamento fissato dal Banco (US-42, #249)

Verificata per i quattro ruoli da `RoleAccessMatrixTests` e nel merito da `AppointmentAcceptanceFlowTests`. Il **Centro PICUS** (`ProviderType.CENTRO_PICUS`) non ha un `UserRole` né un account di sistema (`organizationId == null` e `accountUserId == null`, verificato da `RequestService.isWithoutAccount`): le azioni di accettazione, fissazione e registrazione esito che lo riguardano sono eseguite dall'Operatore del Banco (`ROLE_OPERATORE_BANCO`) sotto `/banco/requests/{id}/...`.

| Funzione | OPT | Banco | Operatore pagato dal Banco | Amministratore Account |
| --- | --- | --- | --- | --- |
| Accetta la proposta, senza appuntamento (`POST /opt/proposals/{id}/{proposta}/accept`) | Solo proposte ai propri erogatori; per le altre 404 | No (403) | No (403) | No (403) |
| Accetta la proposta, senza appuntamento (`POST /operatore/proposals/{id}/{proposta}/accept`) | No (403) | No (403) | Solo le proprie proposte; per le altre 404 | No (403) |
| Fissa dall'erogatore (`/opt/assigned/{id}/appointment`, `/operatore/assigned/{id}/appointment`) | Non esiste più (404) | No (403) | Non esiste più (404) | No (403) |
| Appuntamenti da fissare (`GET /banco/appointments`) | No (403) | Sì: tutte le accettate senza appuntamento | No (403) | No (403) |
| Fissa l'appuntamento (`GET`/`POST /banco/requests/{id}/appointment`) | No (403) | Sì, per qualunque erogatore, una volta sola (e di nuovo dopo «Non svolto») | No (403) | No (403) |
| Accetta e fissa per il Centro PICUS (`GET`/`POST /banco/requests/{id}/accept`) | No (403) | Solo per erogatori senza account (`CENTRO_PICUS`) | No (403) | No (403) |
| Notifiche degli appuntamenti (`GET /opt/notifications`, `POST /opt/notifications/appointments/{notifica}/seen`) | Solo quelle della propria OPT; per le altre 404 | No (403) | No (403) | No (403) |
| Notifiche (`GET /operatore/notifications`, `POST .../seen`, `POST .../appointments/{notifica}/seen`) | No (403) | No (403) | Solo le proprie; per le altre 404 | No (403) |

Richieste anonime: redirect a `/login`. [Guida US-42](31-us-42-appuntamento-dal-banco.md).

## Esito dell'appuntamento (US-41, #220)

Verificata per i quattro ruoli da `RoleAccessMatrixTests` e nel merito da `AppointmentOutcomeFlowTests` (MockMvc, Spring Security e H2 reali).

| Funzione | OPT | Banco | Operatore pagato dal Banco | Amministratore Account |
| --- | --- | --- | --- | --- |
| Registra esito OPT erogatrice (`POST /opt/assigned/{id}/outcome`) | Solo se accettata da un proprio erogatore dopo l'orario previsto; altrimenti 404 (o redirect con errore se prima dell'orario) | No (403) | No (403) | No (403) |
| Registra esito operatore (`POST /operatore/assigned/{id}/outcome`) | No (403) | No (403) | Solo se accettata dal proprio erogatore dopo l'orario previsto; altrimenti 404 | No (403) |
| Registra esito per il Centro PICUS (`POST /banco/requests/{id}/appointment/outcome`) | No (403) | Solo per erogatori senza account (`CENTRO_PICUS`) dopo l'orario previsto; per altri erogatori o prima dell'orario rifiuta con avviso | No (403) | No (403) |
| Notifica «Appuntamento svolto» (`GET /opt/notifications`) | Solo all'OPT richiedente quando l'esito è «Svolto»; nessun invio su «Non svolto» | No (403) | No (403) | No (403) |

Richieste anonime: redirect a `/login`. [Guida US-41](32-us-41-esito-appuntamento.md).

## Agenda degli appuntamenti (US-39, #218)

Verificata per i quattro ruoli da `RoleAccessMatrixTests` (`eachRoleCanOpenOnlyItsOwnArea` e `appointmentPagesAreOpenOnlyToTheirRole`) e nel merito da `AgendaFlowTests`.

| Funzione | OPT | Banco | Operatore pagato dal Banco | Amministratore Account |
| --- | --- | --- | --- | --- |
| Agenda (`GET /opt/appointments`, `?periodo=passati`, `?vista=erogati` o `richiesti`) | Sì: appuntamenti dei suoi erogatori e delle richieste della sua OPT | No (403) | No (403) | No (403) |
| Agenda (`GET /operatore/appointments`, `?periodo=passati`) | No (403) | No (403) | Sì: solo i propri | No (403) |
| Dettaglio della richiesta assegnata (`GET /opt/assigned/{id}`, `/operatore/assigned/{id}`) | Solo se l'ha accettata un suo erogatore; altrimenti 404 | No (403) | Solo le proprie; altrimenti 404 | No (403) |

[Guida US-39](30-us-39-agenda-appuntamenti.md).

## Dashboard delle schede e sollecito (US-18, #23)

Ogni riga è verificata da `BancoSheetsReminderFlowTests` (MockMvc, Spring Security e H2 reali); i ruoli diversi dal Banco sono già coperti dalle righe di US-15 e US-12.

| Funzione | OPT | Banco | Operatore pagato dal Banco | Amministratore Account |
| --- | --- | --- | --- | --- |
| Filtro per stato `GET /banco/reporting/sheets?quarter=&stato=`, con `stato` in `TUTTI`, `DA_SOLLECITARE`, `MISSING`, `DRAFT`, `SUBMITTED` | No (403) | Sì; stato sconosciuto `400` | No (403) | No (403) |
| Form di invio precompilato `POST /banco/communications/prefill` (`audience=OPERATORI_SCELTI`, `selectedIds`, `category`, `title`, `content` nel corpo) | No (403) | Sì, con CSRF; non salva e non invia nulla | No (403) | No (403) |
| Invio del sollecito `POST /banco/communications` con `audience=OPERATORI_SCELTI` | No (403) | Sì, con CSRF; senza spunte il form è respinto | No (403) | No (403) |
| Lettura del sollecito ricevuto `GET /communications` | Non lo riceve | No (403) | Sì, solo se spuntato | No (403) |

[Guida US-18](25-us-18-dashboard-scadenze.md).

## Account e anagrafica OPT (US-01, US-19)

Regola `/admin/**` in `SecurityConfiguration`; i servizi di gestione degli account ripetono il controllo con `@PreAuthorize`. Prove in `AccountAdministrationFlowTests` e `AccountCsvImportFlowTests`.

| Funzione | OPT | Banco | Operatore pagato dal Banco | Amministratore Account |
| --- | --- | --- | --- | --- |
| Elenco, creazione e modifica (`GET /admin`, `/admin/accounts/new-opt`, `/new-operator`, `/{id}/edit`; `POST /admin/accounts/opt`, `/operator`, `/{id}`) | No | No | No | Sì, scritture con CSRF |
| Revoca (`POST /admin/accounts/{id}/revoke`) | No | No | No | Sì, con CSRF |
| Import da CSV (`GET` e `POST /admin/accounts/import`) | No | No | No | Sì, con CSRF. [Guida US-19](26-us-19-import-csv.md) |
| Anagrafica dell'OPT (`GET /admin/organizations/{id}/edit`, `POST /admin/organizations/{id}`) | No | No | No | Sì, con CSRF |

## Catalogo delle misure (US-04)

Regola `/banco/**` e controllo del ruolo nel servizio, anche contro un'autorità falsificata. Prove in `CatalogManagementTests`.

| Funzione | OPT | Banco | Operatore pagato dal Banco | Amministratore Account |
| --- | --- | --- | --- | --- |
| Consultazione e form (`GET /banco/catalog`, `/new`, `/{measureId}/edit`) | No | Sì | No | No |
| Creazione e modifica (`POST /banco/catalog`, `/{measureId}`) | No | Sì, con CSRF | No | No |
| Disattivazione e riattivazione (`POST /banco/catalog/{measureId}/deactivate`, `/reactivate`) | No | Sì, con CSRF | No | No |

## Storico delle proposte

| Funzione | OPT | Banco | Operatore pagato dal Banco | Amministratore Account |
| --- | --- | --- | --- | --- |
| `GET /banco/history` | No | Sì, proposte concluse di tutte le richieste, 25 per pagina | No | No |
| `GET /opt/history` | Esiti delle proprie richieste e proposte ricevute concluse | No | No | No |
| `GET /operatore/history` | No | No | Proposte ricevute concluse | No |

L'accesso dei quattro ruoli ai tre percorsi è in `RoleAccessMatrixTests`; i contenuti dello storico Banco sono verificati da `ProposalHistoryFlowTests`.

## Password

| Funzione | Accesso |
| --- | --- |
| Reset (`GET` e `POST /password-reset/request` e `/password-reset`) | Pubblico, scritture con CSRF (`PasswordResetFlowTests`) |
| Cambio password (`GET` e `POST /account/password`) | Ogni utente autenticato, con CSRF (`PasswordChangeFlowTests`) |

## Nuova interfaccia (#149)

| Funzione | OPT | Banco | Operatore pagato dal Banco | Amministratore Account |
| --- | --- | --- | --- | --- |
| Pagina di benvenuto `GET /benvenuto`; `GET /` per chi non ha fatto l'accesso | Pubblica, senza dati | Pubblica, senza dati | Pubblica, senza dati | Pubblica, senza dati |
| Comunicazioni inviate `GET /banco/communications/sent` | No (403) | Sì | No (403) | No (403) |
| Registro di lettura in CSV `GET /banco/communications/{id}/receipts.csv` | No (403) | Sì; comunicazione inesistente `404` | No (403) | No (403) |
| Testo formattato nel `POST /banco/communications` (`contentFormat=HTML`) | No (403) | Sì, con CSRF; HTML pulito dal server, codice fiscale bloccato | No (403) | No (403) |
| Segna tutte come viste `POST /opt/notifications/seen` | Sì, con CSRF, solo per sé e nella propria OPT | No (403) | No (403) | No (403) |
| Badge «Schede operatori» (contatore nel menu) | — | Sì | — | — |

Verifiche: `HomeControllerTests`, `RichTextCommunicationFlowTests`, `ReadReceiptCsvFlowTests`, `OutcomeNotificationFlowTests`, `ShellUserTests`, `RecipientGroupFlowTests`. Guida: [27-149-nuova-interfaccia.md](27-149-nuova-interfaccia.md).

## Modifica anagrafica OPT self-service e approvazione (US-34, #196)

| Funzione | OPT | Banco | Operatore pagato dal Banco | Amministratore Account |
| --- | --- | --- | --- | --- |
| Consultazione anagrafica e stato proposta (`GET /opt/profile`) | Sì, solo propria organizzazione (`QS-01`) | No (403) | No (403) | No (403) |
| Invio proposta modifica indirizzo, referente e contatti (`POST /opt/profile`) | Sì, con CSRF, solo propria organizzazione (una proposta in attesa per volta) | No (403) | No (403) | No (403) |
| Elenco proposte in attesa e confronto prima/dopo (`GET /banco/organizations/proposals`, `/{id}`) | No (403) | Sì | No (403) | No (403) |
| Approvazione selettiva o rifiuto motivato (`POST /banco/organizations/proposals/{id}/approve`, `/reject`) | No (403) | Sì, con CSRF | No (403) | No (403) |
| Elenco proposte in attesa e confronto prima/dopo (`GET /admin/organizations/proposals`, `/{id}`) | No (403) | No (403) | No (403) | Sì |
| Approvazione selettiva o rifiuto motivato (`POST /admin/organizations/proposals/{id}/approve`, `/reject`) | No (403) | No (403) | No (403) | Sì, con CSRF |
| Badge «Modifiche anagrafiche» (contatore proposte in attesa nel menu) | — | Sì | — | Sì |

Ragione sociale, codice fiscale e comune restano modificabili esclusivamente dall'Amministratore Account (`/admin/organizations/{id}/edit`), il cui salvataggio verifica la versione ottimistica del modulo per impedire sovrascritture su modifiche intermedie. L'approvazione applica i soli campi modificati dalla proposta, rifiuta con conflitto eventuali modifiche concorrenti sugli stessi campi e registra nell'audit (`QS-02`) autore, campi variati e riferimento diretto al dettaglio storico della proposta (`/banco/organizations/proposals/{id}`, `/admin/organizations/proposals/{id}`), dove è consultabile il confronto completo prima/dopo. Lo storico delle proposte è integrato con l'export e l'anonimizzazione GDPR (`AccountPrivacyService`, `#175`).