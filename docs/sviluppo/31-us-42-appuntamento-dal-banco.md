# US-42 — Appuntamento fissato dal Banco dopo l'accettazione

> **Versione 0.4 del 07/12/2026** (terzo giro di review di #250) · Stato: **implementata, in revisione** · Issue: [#249](https://github.com/SAD-2026-UNINA-Projects/picus-G04-NotSoSAD/issues/249) · Epic: [#214](https://github.com/SAD-2026-UNINA-Projects/picus-G04-NotSoSAD/issues/214) (EPIC-07) · Branch: `feature/us-42-appuntamento-banco` · Corregge: [29-us-36-appuntamento-accettazione.md](29-us-36-appuntamento-accettazione.md) · Fonti: risposta della referente del committente del 07/12/2026 ([OQ-17](../requirements/06-open-questions-log.md)), [07-architecture-backlog.md](../architecture/07-architecture-backlog.md) (AB-11), [DESIGN.md](../../DESIGN.md).

L'appuntamento lo fissa il Banco, non l'erogatore. L'erogatore accetta la proposta come prima di US-36. La richiesta resta «Appuntamento da fissare» finché il Banco non indica data, ora e modalità. A quel punto l'OPT richiedente e l'erogatore ricevono una notifica interna. Dati, modello e controlli di US-36 non cambiano: cambia solo chi fissa l'appuntamento.

---

## 1. Criteri di accettazione

| AC | Come è soddisfatto | Prova |
| --- | --- | --- |
| 1. L'erogatore accetta senza appuntamento; il rifiuto resta com'è | «Accetta» è di nuovo un pulsante con conferma, come prima di US-36. `RequestService.acceptAsCandidate(richiesta, proposta)` non riceve più l'appuntamento | `providerAcceptsWithoutAppointmentAndTheRequestIsToSchedule`, `CandidateAnswerTests` |
| 2. Dopo l'accettazione «Appuntamento da fissare» per qualunque erogatore | Le richieste assegnate, il loro dettaglio, l'agenda (US-39) e il dettaglio del Banco mostrano «Da fissare» con «Lo fissa il Banco» | `providerAcceptsWithoutAppointmentAndTheRequestIsToSchedule` |
| 3. Solo il Banco fissa, con i controlli di US-36 | `AppointmentService.scheduleForBanco` vale per ogni erogatore. Stesso modulo e stessi controlli: data e ora future in ora italiana, luogo e referente in presenza, `https://` a distanza, nessun codice fiscale | `bancoSchedulesForAnOptProviderAndBothOptsAreNotified`, `pastDateKeepsTheFormAndSavesNothing`, `missingFieldsAreAllShownNextToTheirField`, `missingHourOfDaylightSavingIsRejectedNextToTheTime`, `fiscalCodesAreRejectedAndNothingIsSaved`, `onlyTheBancoSchedules` |
| 4. «Referente e recapito», 120 caratteri, nota privacy | Etichetta e suggerimento nuovi («per esempio il nome e un numero o un'email di servizio»). Il limite resta `CONTACT_MAX` = 120 e la nota `.privacy-alert` resta sopra i campi | `bancoSchedulesForAnOptProviderAndBothOptsAreNotified` |
| 5. Gli erogatori non hanno più «Fissa» | Le rotte `/opt/assigned/{id}/appointment` e `/operatore/assigned/{id}/appointment` non esistono più e rispondono 404. Pulsanti «Fissa» tolti da richieste assegnate, dettaglio e agenda | `providersNoLongerHaveTheSchedulePage`, `RoleAccessMatrixTests` |
| 6. Notifica interna con data, ora e link | Nuova entità `AppointmentNotification`, una per destinatario: l'OPT richiedente e l'erogatore con account (OPT erogatrice o operatore). L'OPT la legge in «Notifiche», sopra gli esiti. L'operatore ha una pagina nuova, `/operatore/notifications` | `bancoSchedulesForAnOptProviderAndBothOptsAreNotified`, `bancoSchedulesForAnOperatorAndTheOperatorIsNotified` |
| 7. Contatore del Banco | Voce di menu «Appuntamenti da fissare» (`/banco/appointments`), con lo stesso contatore della coda. La pagina elenca le richieste dalla prima accettata, con il pulsante «Fissa» | `bancoMenuCountsAndListsTheRequestsToSchedule`, `PendingWorkQueryServiceImplTests` |
| 8. Centro PICUS: accettazione e appuntamento insieme | Invariato. In più l'OPT richiedente riceve la notifica dell'appuntamento | `bancoRecordsCentroAcceptanceWithTheAppointment` |
| 9. Test | Accettazione senza appuntamento, Banco che fissa per un'OPT e per un operatore, erogatore che tenta di fissare (404), notifiche, due operatori del Banco insieme con transazioni separate: un solo appuntamento, una notifica per destinatario, messaggio a chi arriva secondo. I test concorrenti rilasciano la prima transazione solo quando H2 segnala la seconda bloccata (`information_schema.sessions.blocker_id`) | `AppointmentAcceptanceFlowTests` (14 test), `AppointmentConcurrencyFlowTests`, `ProposalConcurrencyTests.concurrentSchedulingKeepsOneAppointment` |

## 2. Decisioni prese

| Tema | Decisione | Alternativa scartata |
| --- | --- | --- |
| Modello | Invariato: `Appointment` resta nell'aggregato `ServiceRequest`, i quattro `RequestStatus` non cambiano. `createdBy` ora è l'operatore del Banco | Stato «Appuntamento da fissare» sulla richiesta: basta l'assenza dell'appuntamento |
| Notifica | Entità nuova in `requests` (`request_appointment_notifications`), accanto a quella dell'esito ([ADR-006](../adr/ADR-006-notifiche-esito-in-requests.md)). Copia solo numero della pratica, data, ora e modalità: luogo, referente e collegamento si leggono nel dettaglio, dove l'accesso è controllato | Riusare `OutcomeNotification`: è una per pratica e solo per l'OPT richiedente |
| Dove la legge l'OPT | Nella pagina «Notifiche» esistente, sezione «Appuntamenti fissati» sopra «Notifiche degli esiti». Il contatore del menu somma le due | Una voce di menu in più: la barra dell'OPT ha già cinque voci |
| Dove la legge l'operatore | Pagina nuova `/operatore/notifications`, voce «Notifiche» sotto «Altro» sul telefono | Solo il contatore sull'agenda: non dice cosa è cambiato |
| Dettaglio a cui porta | OPT richiedente: `/opt/requests/{id}` (i dati dell'appuntamento lì sono di US-37). Erogatore: la richiesta assegnata di US-39 | — |
| Email | No: il criterio chiede la notifica interna. L'email è di US-30 (#192) | Pubblicare anche un `AccountMailNotice` |
| Elenco del Banco | Pagina «Appuntamenti da fissare» (`/banco/appointments`), solo le accettate senza appuntamento. US-40 (#219) può aggiungere qui l'elenco completo della rete | Contare dentro «Coda richieste», che conta le Inviate |
| Richieste accettate prima | Quelle con un appuntamento fissato dall'erogatore restano come sono; quelle senza appuntamento le fissa il Banco | Migrare o cancellare gli appuntamenti già fissati |
| Due operatori del Banco insieme | La versione ottimistica della richiesta: vince il primo, l'altro torna al dettaglio con «L'appuntamento di questa richiesta è già fissato» | Blocco pessimistico |
| «Segna come vista» da due schede | Esiti e appuntamenti: la notifica (o tutte, per «Segna tutte come viste») si legge con un blocco di scrittura, il secondo invio aspetta il primo e trova la consultazione già salvata. Una sola riga, nessun 500. «Segna tutte come viste» dell'OPT è un solo caso d'uso (`OptNotificationsService`) in una transazione: esiti e appuntamenti diventano visti insieme o per niente | Inserimento con «ignora se esiste»: non portabile fra H2 e PostgreSQL |
| Operatore revocato o anonimizzato | Prima di creare la notifica indirizzata all'account dell'operatore, `requests` chiede a `identity` di bloccare l'account e dire se è ancora attivo (`IdentityQueryService.lockIfActive`). Il blocco dura fino alla fine della transazione del Banco: una revoca in corso o la aspetta (e l'anonimizzazione dopo trova la notifica e la cancella) o è già chiusa e la notifica personale non si crea. Quella dell'OPT richiedente si crea sempre. L'erogatore resta nella pratica | Togliere `accountUserId` dal profilo erogatore: serve ai riferimenti delle pratiche |
| Dati personali (GDPR, #175) | `RequestsAppointmentPrivacyParticipant`, accanto a quello degli esiti, esporta la sezione `requests_appointment_notifications`: consultazioni dell'account e notifiche indirizzate al suo account. All'anonimizzazione toglie le consultazioni e cancella le notifiche indirizzate all'operatore; pratica, appuntamento e notifiche delle OPT restano | Mettere le righe nella sezione degli esiti: ogni partecipante esporta una sola sezione |
| Accettazione del Centro PICUS | Resta in `RequestService.recordAcceptance`; `AppointmentService.acceptForCentro` la chiama e poi manda la notifica, nella stessa transazione | Iniettare le notifiche in `RequestService`, che ha già sette dipendenze |

## 3. Percorsi

| Chi | Pagina | Percorso |
| --- | --- | --- |
| OPT, Operatore | Accetta la proposta | `POST /opt/proposals/{richiesta}/{proposta}/accept`, `POST /operatore/...`, senza campi |
| Banco | Appuntamenti da fissare | `GET /banco/appointments` |
| Banco | Fissa l'appuntamento | `GET`/`POST /banco/requests/{richiesta}/appointment` |
| OPT | Notifiche (esiti e appuntamenti) | `GET /opt/notifications`, `POST /opt/notifications/appointments/{notifica}/seen` |
| Operatore | Notifiche | `GET /operatore/notifications`, `POST /operatore/notifications/seen`, `POST /operatore/notifications/appointments/{notifica}/seen` |

Tolti: `GET /opt|operatore/proposals/{richiesta}/{proposta}/accept` (la pagina del modulo) e `/opt|operatore/assigned/{richiesta}/appointment`. In `SecurityConfiguration` sono stati aggiunti `/operatore/notifications` e `/operatore/notifications/**`.

## 4. File

| File | Cosa cambia |
| --- | --- |
| `requests/application/AppointmentService.java` | Il Banco fissa per qualunque erogatore e manda le notifiche; elenco e contatore delle richieste da fissare; accettazione del Centro con notifica. Tolti `findAcceptedWithoutAppointment` e `scheduleAsCandidate` |
| `requests/application/RequestService.java` | `acceptAsCandidate` senza appuntamento; tolto `findProposalToAccept` |
| `requests/domain/AppointmentNotification.java`, `AppointmentNotificationRepository.java` | Notifica dell'appuntamento e suo stato di consultazione |
| `requests/application/AppointmentNotificationService.java` | Creazione, elenco, contatore, «vista» e «tutte viste» per OPT e operatore, con blocco di scrittura |
| `requests/application/RequestsAppointmentPrivacyParticipant.java` | Export e anonimizzazione delle notifiche degli appuntamenti (#175) |
| `requests/application/OptNotificationsService.java`, `OutcomeNotificationService.java` | «Segna tutte come viste» in una transazione; esiti letti con blocco di scrittura |
| `identity/api/IdentityQueryService.java`, `UserAccountRepository.java` | `lockIfActive` e `findLockedById`: nessuna notifica personale a un account revocato o anonimizzato, anche se Banco e amministratore agiscono insieme |
| `requests/api/PendingWork.java` | Due contatori nuovi: `appointmentsToSchedule` (Banco) e `unseenAppointments` (OPT e operatore) |
| `requests/web/CandidateProposalController.java` | L'accettazione è un `POST` senza modulo; tolte le pagine «Fissa» |
| `requests/web/BancoController.java`, `OperatorNotificationController.java`, `OutcomeNotificationController.java` | Pagina «Appuntamenti da fissare», notifiche dell'operatore, appuntamenti tra le notifiche dell'OPT |
| `templates/requests/banco-da-fissare.html`, `notifiche-appuntamenti.html`, `notifiche-operatore.html` | Pagine nuove |
| `templates/requests/proposte.html`, `assegnate.html`, `assegnata.html`, `agenda.html`, `detail.html`, `appuntamento.html`, `appuntamento-dati.html`, `notifications.html` | Pulsante «Accetta», «Lo fissa il Banco», «Referente e recapito», testi del Banco |
| `shell/web/ShellModelAdvice.java` | Voci «Appuntamenti da fissare» (Banco) e «Notifiche» (operatore) con i contatori |

## 5. Dati demo

OPT Beta accetta la pratica di educativa alimentare dal proprio account; poi il Banco fissa l'appuntamento fra tre giorni alle 10. Così OPT Alpha e OPT Beta trovano una notifica dell'appuntamento al primo accesso.

## 6. Fuori ambito e residui

* Appuntamento nel dettaglio dell'OPT richiedente e testo della notifica dell'esito («lo fissa il Banco»): US-37 (#216), criteri 1, 2 e 4.
* Spostamento e annullamento dal Banco: US-38 (#217). Elenco della rete per il Banco: US-40 (#219). Esito dell'appuntamento: US-41 (#220), che resta all'erogatore.
* Da confermare con la referente (ipotesi del team nella issue): la notifica anche all'erogatore e l'esito all'erogatore.
* `Appointment.createdBy` (operatore del Banco) non è nell'export GDPR; il campo c'era già con US-36. Da valutare nel perimetro di #175.
