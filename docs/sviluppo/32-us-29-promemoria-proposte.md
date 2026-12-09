# US-29 — Promemoria per le proposte senza risposta

> **Versione 0.1 del 09/12/2026** · Stato: **implementata, in revisione** · Issue: [#191](https://github.com/SAD-2026-UNINA-Projects/picus-G04-NotSoSAD/issues/191) · Branch: `feature/us-29-promemoria-proposte` · Fonti: [04-product-backlog.md](../requirements/04-product-backlog.md) (US-29), [07-us-09-proposte-e-storico.md](07-us-09-proposte-e-storico.md), [25-us-18-dashboard-scadenze.md](25-us-18-dashboard-scadenze.md), [ADR-010](../adr/ADR-010-struttura-del-modulo-communications.md), [QS-03](../quality-scenarios/README.md).

Una proposta senza risposta blocca la pratica: il Banco passa a un altro erogatore solo dopo un rifiuto esplicito (US-09). Con US-29 il Banco vede da quanti giorni la proposta aperta aspetta, riconosce quelle «da sollecitare» e prepara con un clic un promemoria per il candidato. Il promemoria è una normale comunicazione di US-12, come il sollecito delle schede di US-18: il Banco lo rilegge e lo invia, il candidato lo trova nella sua area comunicazioni.

---

## 1. Criteri di accettazione

| AC | Come è soddisfatto | Prova |
| --- | --- | --- |
| 1. «In attesa da N giorni» nel dettaglio e nell'elenco Banco | Le righe In lavorazione con una proposta aperta mostrano, sotto lo stato, «Proposta in attesa da N giorni». Nel dettaglio la stessa indicazione è accanto alla data della proposta. I giorni si contano come l'attesa dell'elenco Banco (`RequestService.daysBetween`): giorni interi dalla proposta | `onlyTheProposalBeyondTheThresholdIsToRemindInTheBancoList`, `withinTheThresholdTheDetailShowsTheWaitButNoReminder`, `waitingDaysUseTheSameCountAsTheBancoList` |
| 2. «Da sollecitare» dopo una soglia configurabile | Proprietà `picus.requests.proposal-reminder.working-days` (variabile `PICUS_PROPOSAL_REMINDER_WORKING_DAYS`), valore iniziale 3. Oltre la soglia la riga ha il badge «Da sollecitare», il link «In lavorazione» dell'elenco dice quante sono e la Scrivania aggiunge la voce «N proposte senza risposta da sollecitare» | `ProposalRemindersTests`, `onlyTheProposalBeyondTheThresholdIsToRemindInTheBancoList` |
| 3. Promemoria con un clic, riletto e inviato come comunicazione | Nel dettaglio, oltre la soglia, il pulsante «Prepara il promemoria» apre con una `POST /banco/communications/prefill` il form delle comunicazioni già compilato: tipologia «Promemoria Proposta in Attesa», destinatario già spuntato, oggetto e testo. Il Banco lo rilegge e lo invia; il candidato lo trova in «Comunicazioni» | `theBancoPreparesRereadsAndSendsTheReminderToTheOpt`, `theReminderForAnOperatorGoesToItsAccount` |
| 4. Nessun dato dell'assistito (QS-03) | Il testo proposto contiene solo numero della pratica, misura e link alla pagina «Proposte» del candidato. Non riporta la nota della richiesta, il destinatario né l'OPT richiedente | `theReminderForAnOptCarriesOnlyNumberMeasureAndLink`, `theBancoPreparesRereadsAndSendsTheReminderToTheOpt` |
| 5. Oltre la soglia sì, entro la soglia no | Test unitari sui confini (giovedì no, venerdì sì), con fine settimana e festivi, e test di flusso con una proposta di 20 giorni e una appena fatta | `aProposalBeyondTheThresholdIsToRemindOneWithinIsNot`, `weekendsAreNotWorkingDays`, `nationalHolidaysAreNotWorkingDays` |

## 2. Decisioni prese

| Tema | Decisione | Alternativa scartata |
| --- | --- | --- |
| Quando una proposta è da sollecitare | Quando sono passati **per intero** tanti giorni lavorativi quanti la soglia, senza contare il giorno della proposta. Con 3: proposta di lunedì, il candidato ha martedì, mercoledì e giovedì; da venerdì è da sollecitare | Contare anche il giorno della proposta: una proposta delle 18 di lunedì sarebbe da sollecitare già giovedì mattina |
| Giorni lavorativi | Dal lunedì al venerdì, tolte le feste nazionali e il lunedì di Pasqua (`WorkingDays`). Il santo patrono no: cambia da comune a comune | Solo fine settimana: l'8 dicembre o Pasquetta farebbero scattare promemoria in anticipo |
| Automazione | **Promemoria manuale**, come il sollecito di US-18 e come proposto nell'issue: la pagina prepara, il Banco invia | Invio automatico alla soglia: è da decidere con il committente e richiederebbe un arco `requests → communications` |
| Come passa il promemoria | Form `POST` di sola preparazione verso `/banco/communications/prefill`, con campi nascosti. `requests` non importa nulla di `communications` | Chiamare un servizio di `communications` da `requests`: nuovo arco tra moduli, vietato da ADR-010 §3 |
| Destinatario | OPT erogatrice e operatore OPT (tipo 3): l'OPT che risponde, con il nuovo `AudienceType.OPT_SCELTE` («OPT scelte una per una»). Operatore pagato dal Banco: il suo account, con `OPERATORI_SCELTI` di US-18 | «Tutte le OPT» con tutte le altre escluse: lo storico direbbe «Tutte le OPT, tranne 59» |
| Centro PICUS | Nessun promemoria: non ha un account e non riceve comunicazioni. La proposta risulta comunque «da sollecitare» e il dettaglio dice di sollecitarlo con i canali abituali e registrare la risposta | Nascondere il badge: il Banco perderebbe di vista la pratica ferma |
| Pulsante entro la soglia | Non c'è: il dettaglio dice da che giorno si potrà mandare il promemoria. Resta comunque possibile scrivere al candidato dal form delle comunicazioni | Pulsante sempre presente: la storia chiede il promemoria «dopo alcuni giorni» |
| Link nel testo | Indirizzo completo, `picus.base-url` + `/opt/proposals` o `/operatore/proposals`. Il testo semplice non rende i link cliccabili e l'editor accetta solo `https` (ADR-012), quindi resta testo leggibile | Solo il nome della voce di menu: il criterio 4 chiede un link |

## 3. Architettura e MVC

```mermaid
flowchart LR
    subgraph requests
        BC["web: BancoController"] --> RS["application: RequestService"]
        RS --> PR["application: ProposalReminders (soglia, testo)"]
        PR --> WD["application: WorkingDays"]
        BC --> DV["template: requests/detail, banco-list, banco"]
    end
    DV -- "form POST /banco/communications/prefill (audience, selectedIds, …)" --> CC
    subgraph communications
        CC["web: BancoCommunicationController"] --> CS["application: CommunicationService"]
        CS --> RR["application: RecipientResolver"]
    end
```

Nessun nuovo arco tra moduli: [module view](../architecture/03-module-view.md) e [contratti API](../architecture/09-api-dei-moduli.md) non cambiano. `requests` conosce solo i nomi `OPT_SCELTE`, `OPERATORI_SCELTI` e `PROPOSAL_REMINDER` come valori del form, come `reporting` per US-18.

### Cosa cambia per file

| Livello | File | Modifica |
| --- | --- | --- |
| `requests.application` | `ProposalReminders` (nuovo) | Soglia configurabile, attesa della proposta (`ProposalWait`) e testo del promemoria (`ProposalReminderDraft`) |
| `requests.application` | `WorkingDays` (nuovo) | Giorni lavorativi italiani, Pasqua con l'algoritmo di Meeus/Jones/Butcher |
| `requests.application` | `RequestService`, `BancoRequestRow`, `BancoRequestList`, `BancoRequestDetails` | Attesa della proposta aperta nelle righe In lavorazione e nel dettaglio; `toRemindCount()`; promemoria solo oltre la soglia e per i candidati con account |
| `requests.web` | `BancoController` | `pendingWait`, `reminder` e `toRemindCount` nel modello |
| template | `requests/banco-list.html`, `requests/detail.html`, `requests/banco.html` | Attesa e badge «Da sollecitare», pulsante «Prepara il promemoria», voce della Scrivania |
| `communications.domain` | `AudienceType`, `CommunicationCategory` | `OPT_SCELTE`, `PROPOSAL_REMINDER` («Promemoria Proposta in Attesa») |
| `communications.application` | `RecipientResolver`, `CommunicationService` | `OPT_SCELTE` tiene solo le OPT spuntate, etichetta «N OPT scelte»; `selectableOpts()` |
| `communications.web` | `CreateCommunicationForm`, `BancoCommunicationController`, `communications/banco-list.html` | Validazione «Spunta almeno un'OPT», sezione «Scegli le OPT» con le caselle |
| configurazione | `application.yml` | `picus.requests.proposal-reminder.working-days` |

## 4. Sicurezza e privacy

- Le pagine restano solo per il Banco (`/banco/**`). La preparazione è una `POST` con CSRF e non salva né invia nulla.
- All'invio i destinatari sono filtrati di nuovo da `RecipientResolver`: un identificativo inventato non riceve nulla.
- Il testo proposto non contiene la nota della richiesta né il nome del candidato. Il Banco può modificarlo: valgono gli avvisi e il controllo dei codici fiscali del form delle comunicazioni.

## 5. Prova manuale

1. Avvia l'applicazione e accedi come `operatore-banco` (password `picus-demo`). I dati demo creano le proposte all'avvio, quindi appena partita l'applicazione nessuna è ancora da sollecitare: la soglia si vede su un database che resta acceso per qualche giorno lavorativo, oppure nel test `ProposalReminderFlowTests`, che sposta indietro la data della proposta.
2. Apri **Coda richieste**: nelle righe In lavorazione con una proposta aperta compare «Proposta in attesa da N giorni»; quelle oltre la soglia hanno «Da sollecitare» e il link «In lavorazione» ne riporta il numero. La **Scrivania** ha la voce «proposte senza risposta da sollecitare».
3. Apri una pratica da sollecitare con un'OPT o un operatore come candidato e premi **Prepara il promemoria**: il form si apre con «OPT scelte una per una» (o «Operatori scelti uno per uno»), il candidato spuntato e il conteggio «1 destinatario».
4. Invia. Accedi come il candidato (per OPT Beta `operatore-opt-2`): il promemoria è in **Comunicazioni**, con la tipologia «Promemoria Proposta in Attesa».
5. Una pratica appena proposta mostra «in attesa da meno di un giorno» e il giorno da cui si potrà mandare il promemoria.

## 6. Limiti noti

- La soglia e l'invio manuale sono da confermare con il committente (issue #191).
- Il santo patrono non è escluso dai giorni lavorativi.
- Nessun ricordo dei promemoria già mandati: dopo l'invio la proposta resta «da sollecitare» finché il candidato non risponde. Lo storico è nella scheda «Inviate» delle comunicazioni.
- Le notifiche email sono una storia separata (US-30); la comunicazione usa l'avviso email già previsto da US-12, se configurato.
