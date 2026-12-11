# US-41 — Esito dell'appuntamento

> **Versione 0.3 del 11/12/2026** · Stato: **implementata, in revisione** · Issue: [#220](https://github.com/SAD-2026-UNINA-Projects/picus-G04-NotSoSAD/issues/220) · Epic: [#214](https://github.com/SAD-2026-UNINA-Projects/picus-G04-NotSoSAD/issues/214) (EPIC-07) · Dipende da: [29-us-36-appuntamento-accettazione.md](29-us-36-appuntamento-accettazione.md), [30-us-39-agenda-appuntamenti.md](30-us-39-agenda-appuntamenti.md), [31-us-42-appuntamento-dal-banco.md](31-us-42-appuntamento-dal-banco.md) · Fonti: [07-architecture-backlog.md](../architecture/07-architecture-backlog.md) (AB-11), [QS-03](../quality-scenarios/QS-03-assenza-dati-assistiti.md), [DESIGN.md](../../DESIGN.md).

**User Story:** Come **erogatore dell'appuntamento** (Operatore OPT dell'OPT erogatrice, Operatore pagato dal Banco, oppure Operatore del Banco per il Centro PICUS), voglio **registrare dopo l'orario previsto se l'appuntamento si è svolto o non si è svolto indicandone il motivo**, in modo da **confermare l'erogazione della prestazione all'OPT richiedente oppure rimettere la pratica tra gli appuntamenti da fissare conservando lo storico dei tentativi**.

Dopo l'orario previsto dell'appuntamento, l'erogatore registra se l'incontro si è **Svolto** oppure **Non svolto** indicando uno dei motivi predefiniti. Se l'appuntamento si è svolto, l'OPT richiedente riceve una notifica interna e la prestazione risulta erogata; se non si è svolto, la pratica resta `ACCETTATA` e torna tra gli «Appuntamenti da fissare» per il Banco, mantenendo lo storico dei tentativi precedenti.

---

## 1. Criteri di accettazione

| AC | Come è soddisfatto | Prova |
| --- | --- | --- |
| 1. Registrazione solo dopo l'orario dell'appuntamento | `Appointment.isAwaitingOutcomeAt(now)` e `Appointment.recordOutcome` controllano `startsAt.isBefore(now)`. Prima dell'orario il modulo non compare e un `POST` diretto viene respinto | `AppointmentOutcomeTests.cannotRecordOutcomeBeforeOrAtAppointmentTime`, `AppointmentOutcomeFlowTests.providerCannotRecordOutcomeBeforeAppointmentTime` |
| 2. Scelta tra «Svolto» e «Non svolto» con motivo predefinito (incluso «Altro» senza testo libero) | `AppointmentOutcome` (`SVOLTO`, `NON_SVOLTO`) e `AppointmentNotHeldReason` (`PERSONA_NON_PRESENTATA`, `EROGATORE_NON_DISPONIBILE`, `ALTRO`) senza campo di testo libero, per minimizzazione dei dati (QS-03) | `AppointmentOutcomeTests.outcomeDetailsValidateChoiceAndReasons`, `AppointmentOutcomeFlowTests.nonSvoltoRequiresReasonAndAltroIsAcceptedWithoutFreeText` |
| 3. Una sola registrazione per appuntamento e vincolo su `appointmentId` | `esito-appuntamento-form.html` invia il campo nascosto `appointmentId`; `ServiceRequest.recordAppointmentOutcome` verifica che corrisponda all'appuntamento attivo in attesa di esito, e `Appointment.recordOutcome` rifiuta una seconda registrazione (`InvalidTransitionException`); `@Version` protegge da invii concorrenti | `AppointmentOutcomeTests.rejectsNullOrMismatchedAppointmentId`, `AppointmentOutcomeTests.heldAppointmentLocksFurtherOutcomesAndRescheduling`, `AppointmentOutcomeFlowTests.missingOrUnknownAppointmentIdIsRejectedWithoutChangingState` |
| 4. «Svolto» chiude il ciclo dell'appuntamento e notifica l'OPT richiedente | `AppointmentService.recordOutcome` crea `AppointmentNotification.forCompleted(request, now)` destinata alla sola OPT richiedente; l'erogatore non riceve la notifica | `AppointmentOutcomeFlowTests.pastAppointmentWithoutOutcomeShowsToRecordInAgendaAndSvoltoNotifiesOnlyRequester` |
| 5. «Non svolto» riporta la richiesta in «Appuntamento da fissare» per il Banco e conserva lo storico | `ServiceRequest.getAppointment()` filtra `!appointment.isNotHeld()`, quindi la richiesta torna vuota di appuntamento corrente (contata in `/banco/appointments` e in «Da fissare» in agenda), mentre `getNotHeldAppointments()` espone i tentativi non svolti dal più recente senza notificare l'OPT richiedente | `AppointmentOutcomeTests.notHeldAppointmentReturnsRequestToScheduleAndKeepsHistory`, `AppointmentOutcomeFlowTests.notHeldReturnsToScheduleWithoutNotifyingRequesterAndSupportsMultipleRetries` |
| 6. Centro PICUS gestito dall'Operatore del Banco | `ProviderType.CENTRO_PICUS` non possiede un `UserRole` né un account di sistema (`RequestService.isWithoutAccount`). L'Operatore del Banco registra l'esito dal dettaglio della pratica (`POST /banco/requests/{id}/appointment/outcome`); per gli erogatori con account (`OPT_EROGATRICE`, `OPERATORE_OPT` di tipo 3, `OPERATORE_PAGATO_DAL_BANCO`) il Banco non può registrare l'esito | `AppointmentOutcomeFlowTests.centroPicusOutcomeIsRecordedByBancoOnlyAfterTimeAndNotForOtherProviders` |
| 7. Isolamento tra attori e 404 uniforme | Solo chi ha accettato la pratica può accedere a `/assigned/{id}/outcome`; richiedente OPT ed estranei ottengono 404 anche con payload non valido o `appointmentId` assente | `AppointmentOutcomeFlowTests.strangerGetsNotFoundEvenWithInvalidPayload` |

## 2. Decisioni prese

| Tema | Decisione | Alternativa scartata |
| --- | --- | --- |
| Modello dati | Colonne di esito direttamente sull'entità `Appointment` (`outcome`, `not_held_reason`, `outcome_recorded_at`, `outcome_recorded_by`) e relazione `@OneToMany` `appointments` su `ServiceRequest` ordinata per registrazione | Sovrascrivere l'appuntamento su «Non svolto»: si perderebbe lo storico dei mancati svolgimenti richiesto nel dettaglio |
| Autenticazione e autorizzazione per tipologia di erogatore | Nessun nuovo ruolo in `UserRole` (`OPERATORE_BANCO`, `OPERATORE_OPT`, `OPERATORE_PAGATO_DAL_BANCO`, `AMMINISTRATORE_ACCOUNT`): `OPT_EROGATRICE` e `OPERATORE_OPT` (tipo 3, esterno messo a disposizione da un'OPT) rispondono tramite l'account `OPERATORE_OPT` dell'organizzazione; `OPERATORE_PAGATO_DAL_BANCO` tramite il proprio account; `CENTRO_PICUS` è un erogatore senza account (`organizationId == null && accountUserId == null`, `RequestService.isWithoutAccount`) gestito da `OPERATORE_BANCO`. `AMMINISTRATORE_ACCOUNT` non ha accesso | Creare un ruolo `CENTRO_PICUS` con credenziali dedicate, non previsto dal dominio |
| Motivi di mancato svolgimento e privacy (QS-03) | Solo i tre valori enum (`Persona non presentata`, `Erogatore non disponibile`, `Altro`) senza testo libero associato ad `Altro`, eliminando alla radice il rischio di inserimento di dati personali dell'assistito | Campo di testo libero per `Altro` con euristiche su CF/email |
| Notifiche | `AppointmentNotification.Kind.SVOLTO` generata solo su esito `SVOLTO` per l'OPT richiedente. Su `NON_SVOLTO` nessuna notifica immediata all'OPT richiedente: la pratica torna al Banco che fisserà il nuovo appuntamento (US-42) | Notificare anche il `NON_SVOLTO` prima che il Banco ripianifichi |
| Progressive enhancement | `static/js/esito-appuntamento-form.js` mostra e abilita il gruppo dei motivi solo quando è selezionato `NON_SVOLTO`; senza JavaScript entrambi i gruppi restano visibili e il server valida in base alla scelta | Richiedere JavaScript per inviare il modulo |

## 3. Percorsi

| Chi | Pagina / Azione | Percorso |
| --- | --- | --- |
| OPT erogatrice (`OPT_EROGATRICE` e `OPERATORE_OPT` di tipo 3) | Registra esito appuntamento | `POST /opt/assigned/{richiesta}/outcome` (modulo su `GET /opt/assigned/{richiesta}`) |
| Operatore pagato dal Banco (`OPERATORE_PAGATO_DAL_BANCO`) | Registra esito appuntamento | `POST /operatore/assigned/{richiesta}/outcome` (modulo su `GET /operatore/assigned/{richiesta}`) |
| Operatore del Banco (solo `CENTRO_PICUS`) | Registra esito appuntamento | `POST /banco/requests/{richiesta}/appointment/outcome` (modulo su `GET /banco/requests/{richiesta}`) |

## 4. File

| File | Cosa contiene |
| --- | --- |
| `requests/domain/AppointmentOutcome.java`, `AppointmentNotHeldReason.java`, `AppointmentOutcomeDetails.java` | Enum esito, motivi e value object validato |
| `requests/domain/Appointment.java`, `ServiceRequest.java` | Registrazione esito su `appointmentId` attivo, storico appuntamenti non svolti e ripristino stato «Da fissare» |
| `requests/domain/AppointmentNotification.java` | Variante `Kind.SVOLTO` per l'OPT richiedente |
| `requests/application/AppointmentService.java`, `AppointmentView.java`, `AssignedRequestView.java`, `RequestDetails.java` | Casi d'uso per erogatore con account e per Centro PICUS, viste con storico non svolti |
| `requests/web/AgendaController.java`, `BancoController.java`, `AppointmentOutcomeForm.java` | Endpoint `POST .../outcome`, binding con `appointmentId` e gestione conflitti ottimistici |
| `templates/requests/esito-appuntamento-form.html`, `appuntamento-dati.html`, `assegnata.html`, `detail.html`, `agenda.html` | Form esito con `appointmentId`, badge «Esito da registrare» e sezione «Appuntamenti precedenti non svolti» |
| `static/js/esito-appuntamento-form.js` | Visibilità condizionale del fieldset dei motivi |
| `requests/domain/AppointmentOutcomeTests.java`, `requests/web/AppointmentOutcomeFlowTests.java` | Test di dominio e di flusso end-to-end |