# US-11 — Stato delle richieste e notifiche interne dell'esito

Proposta di implementazione del 14/11/2026 per [issue #14](https://github.com/SAD-2026-UNINA-Projects/picus-G04-NotSoSAD/issues/14). Dipende da US-03 e dal flusso richieste/proposte di US-07/US-09; fa parte dello stack #70. La revisione del gruppo e l'integrazione su `main` restano necessarie.

## Comportamento e perimetro

L'OPT vede solo le proprie pratiche negli stati della baseline: **Inviata → In lavorazione → Accettata oppure Rifiutata**. Proposta e rifiuto di un candidato restano passaggi interni al Banco: l'OPT continua a vedere In lavorazione, senza candidati o tentativi intermedi. Dopo l’accettazione, il dettaglio mostra il solo erogatore finale con nome operativo, tipo e comune; non lo storico dei tentativi.

Quando il Banco registra l'accettazione oppure il rifiuto finale, il sistema salva una notifica interna per l'OPT della pratica. L'area «Notifiche degli esiti» mostra la pratica, l'esito, la data e, per il rifiuto definitivo, la motivazione sintetica se il Banco l'ha inserita. Non contiene la nota della richiesta o dati del candidato. Dal rifiuto si può inviare una nuova richiesta, come già consentito dal flusso di invio.

Il conteggio delle nuove notifiche compare nell'area OPT e nelle sue pagine delle richieste. In assenza di un collegamento salvato, il login OPT conduce a `/opt`; un collegamento protetto aperto prima del login mantiene la propria destinazione. Le notifiche sono ordinate prima per non viste, poi dalla più recente, con UUID come discriminante.

«Segna come vista» riguarda il singolo account: un collega della stessa OPT conserva il proprio conteggio. Il solo GET non modifica lo stato. Questa scelta è una proposta da rivedere col gruppo, **non la prova di lettura di US-14/QS-09**. Non ci sono email, SMS o push di processo (AB-03/K9). Nessun polling o recapito in tempo reale: le pagine riflettono i dati alla successiva richiesta HTTP.

## Responsabilità, dati e dipendenze

[ADR-006](../adr/ADR-006-notifiche-esito-in-requests.md) propone di mantenere questa funzionalità in `requests`, senza un nuovo modulo comunicazioni.

| Elemento | Responsabilità |
| --- | --- |
| `requests.domain.OutcomeNotification` | Esito immutabile della notifica, destinatario OPT e stato personale di consultazione |
| `requests.domain.OutcomeNotificationRepository` | `save`, `findByOrganizationId`, `findByRequestIdAndOrganizationId`; nessuna lettura OPT senza filtro |
| `requests.infrastructure.JpaOutcomeNotificationRepository` | Adattamento JPA delle operazioni di dominio |
| `requests.application.RequestService` | Salva esito e notifica nella medesima transazione |
| `requests.application.OutcomeNotificationService` | Autorizza l'OPT, applica il filtro, costruisce la vista e segna come vista per l'account corrente |
| `requests.web.OutcomeNotificationController` | Elenco e comando POST, senza accesso ai repository |
| `identity.infrastructure.OptHomeAuthenticationSuccessHandler` | Destinazione iniziale per ruolo, preservando la richiesta salvata; non dipende da `requests` |

`request_outcome_notifications` usa l'UUID della pratica come chiave: una sola notifica per esito definitivo. Conserva `organizationId`, stato, data dell'esito, motivazione finale e copia del numero pubblico della richiesta. `request_outcome_seen` conserva UUID della notifica/account e data della prima azione, con unicità della coppia. `@Version` impedisce la perdita di modifiche concorrenti. Gli UUID sono riferimenti, senza import o join sulle entità di `identity`/`organizations`.

Non cambia alcun contratto `*.api`. Nell'application si iniettano interfacce di dominio e `identity.api`; nessun accesso diretto a repository JPA o agli interni di altri moduli. L'OPT destinataria proviene dalla pratica; lettore e organizzazione provengono dall'utente autenticato.

## Rotte, errori e isolamento

| Operazione | Regola | Risultato |
| --- | --- | --- |
| `GET /opt/notifications` | Solo OPERATORE_OPT con organizzazione | Elenco della propria OPT, conteggio personale; nessuna scrittura |
| `POST /opt/notifications/{requestId}/seen` | Stesso ruolo, organizzazione corrente e token CSRF | Segna come vista per l'account corrente, poi redirect all'elenco |
| Notifica inesistente o di un'altra OPT | Ricerca con UUID **e** organizzazione | 404 con identica risposta, senza dettagli sull'altra OPT |
| Altro ruolo / CSRF assente | Regole Spring Security | 403; nessuna modifica |
| Aggiornamento concorrente della consultazione | Versione della notifica non più corrente | 409; ricaricare e ripetere l'azione |
| Nessuna sessione | Regole di autenticazione esistenti | Redirect al login |

Il client non può scegliere destinatario o lettore passando `organizationId` o `userId`. Non esiste una consultazione globale Banco delle notifiche. La [matrice ruolo-funzione](05-matrice-ruolo-funzione.md) include entrambe le nuove operazioni.

## Atomicità e casi limite

- **Esito e notifica:** entrambi committano o entrambi vengono annullati. Il test di guasto della notifica usa una chiamata HTTP senza transazione esterna al test e rilegge lo stato dopo il rollback.
- **Risposte duplicate/obsolete:** rimangono i vincoli di US-09, con 409 e nessuna seconda notifica. Stato finale e chiave della notifica impediscono una seconda consegna interna per la stessa pratica.
- **Rifiuto intermedio:** nessuna notifica; la pratica resta In lavorazione.
- **Consultazione ripetuta:** la prima data personale non viene sovrascritta; segnare nuovamente come vista è idempotente. Un conflitto concorrente può richiedere di ripetere l'azione.
- **Dati precedenti:** nessun recupero automatico di esiti già presenti. H2 in memoria continua a perdere i dati al riavvio. Migrazioni, durata di conservazione e comunicazioni generali richiedono decisioni separate.
- **Motivazione:** è testo visibile all'OPT, da scrivere senza dettagli sui candidati o dati personali; `th:text` ne esegue l'escape HTML. La motivazione è facoltativa: decisione del PO del 18/11/2026 (OQ-11); se manca, l'area non mostra alcuna etichetta.

## Verifiche automatiche

| Test | Evidenza |
| --- | --- |
| `OutcomeNotificationTests` | Solo stati finali, snapshot minimo e stato personale idempotente |
| `OutcomeNotificationServiceTests` | Ruolo/organizzazione, ordine, conteggio, letture filtrate e utente corrente |
| `RepositoryIsolationContractTests` | Anche la nuova interfaccia vieta letture OPT senza `organizationId` |
| `OutcomeNotificationFlowTests` | Esiti finali, nessuna notifica intermedia, due OPT, 404 uniforme, parametri manipolati, colleghi, quattro ruoli, CSRF, login e destinazione salvata |
| `OutcomeNotificationAtomicityTests` | Guasto nel salvataggio della notifica: rollback della pratica e della risposta alla proposta |
| `OutcomeSeenConcurrencyTests` | Due transazioni reali: conflitto rilevato, ripetizione senza perdere lo stato dell'altro account |
| `WalkingMvpFlowTests` | Login reali e percorso completo con accettazione o rifiuto finale; vedi [guida end-to-end](10-verifica-end-to-end-mvp.md) |

Eseguire con Java 21: `mvn --batch-mode --no-transfer-progress clean verify`. Il riepilogo numerico della verifica è nella guida end-to-end. Restano attivi test ArchUnit, test precedenti e soglie JaCoCo, senza nuove dipendenze o esclusioni.

## Criteri e revisione aperta

I quattro criteri di US-11 hanno una verifica tecnica: stato delle sole richieste proprie, notifica di accettazione, rifiuto finale con motivazione facoltativa/nuovo invio, minimizzazione delle informazioni. Nell'issue i nomi precedenti «In coda»/«In attesa di risposta» vanno letti secondo l'allineamento proposto sopra, senza rendere visibili i candidati intermedi; il solo erogatore finale compare nel dettaglio della pratica accettata.

Restano da validare col gruppo gli stati, K9, OQ-11, la granularità personale di «vista» e ADR-006. US-11 non chiude US-09 completa, US-14, QS-09 o l'intero stack. Non sono state eseguite una demo manuale in browser, prove di carico o integrazione su `main`.

## Consultazione richiesta dal PO — 18/11/2026

Fonte: feedback di Matteo riportato da Suman nella conversazione di lavoro del 18/11/2026. L'OPT richiedente deve conoscere l'erogatore che ha accettato per dare indicazioni all'assistito; gli elenchi OPT/Banco devono separare i quattro stati e usare un numero leggibile. Questo aggiornamento non certifica la review della PR.

- **Riepilogo accettato:** nome operativo, tipo (OPT erogatrice, operatore pagato dal Banco o Centro PICUS) e comune, letti esclusivamente da `providers.api`. Nessun UUID di erogatore, account o organizzazione, né candidati che hanno rifiutato. Gli indirizzi e i contatti non sono disponibili nel contratto `ProviderView`: non vengono inventati. Se l'erogatore non è reperibile, il riepilogo invita a contattare il Banco. Per Inviata/In lavorazione/Rifiutata la sezione non compare.
- **Elenchi:** quattro sezioni con tabella, stato vuoto, collegamenti rapidi e conteggi, senza JavaScript aggiuntivo. L'elenco OPT riguarda solo la propria organizzazione; «assegnate a me» rimane distinto. Il Banco mantiene l'ordine FIFO e apre soltanto la prima richiesta Inviata: il numero pubblico non modifica la coda.
- **Numero pubblico:** `service_requests.request_number`, `BIGINT` univoco generato dal database all'inserimento, non modificabile dai casi d'uso. L'UUID rimane la chiave e il riferimento nelle URL/API. La presentazione usa almeno cinque cifre (`Richiesta 00001`, poi `Richiesta 100000`), senza troncamento. È lo stesso tra elenco, dettaglio OPT/Banco e notifica; lo snapshot della notifica copia il numero, non l'anagrafica dell'erogatore.
- **Durata e limiti:** non è un contatore ottenuto da dimensione o posizione dell'elenco. Non si promette una sequenza senza buchi: rollback e cancellazioni possono lasciare numeri inutilizzati; il limite è quello di `BIGINT`, non «infinito». H2 in memoria ricrea dati e numerazione al riavvio. Un ambiente persistente conserva i numeri e richiede una migrazione dello schema e dei dati preesistenti, come in ADR-004.

### Verifica ripetibile

`RequestSummaryFlowTests` verifica il riepilogo per i tre tipi di erogatore, l'assenza dei candidati intermedi, il 404 da un'altra OPT, le quattro sezioni, i casi vuoti e la stabilità del numero dopo salvataggio/ricaricamento e cambio di stato. Confronta il numero in elenco, dettaglio e notifiche, controllando l'assenza di UUID nel testo visibile. `RequestReferenceTests` verifica formattazione e numeri oltre 99999. I test FIFO Banco rimangono attivi e confrontano il numero salvato, senza assumere che coincida con la posizione della coda.

Questi controlli HTTP non sostituiscono il test di usabilità QS-05 né una validazione dell'indirizzo a cui recarsi.

Verifica locale del 18/11/2026 con Java 21: `mvn -B verify`, **453 test**, zero fallimenti/errori/skipped, ArchUnit e soglie JaCoCo superati. La verifica PostgreSQL della versione corrente è affidata alla pipeline Persistence spike; non va confusa con la prova locale H2.
