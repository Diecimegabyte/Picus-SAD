# US-36 — Appuntamento fissato all'accettazione della proposta

> **Versione 0.3 del 07/12/2026** · Stato: **implementata, corretta da US-42 ([guida 31](31-us-42-appuntamento-dal-banco.md)): l'appuntamento lo fissa il Banco** · Issue: [#215](https://github.com/SAD-2026-UNINA-Projects/picus-G04-NotSoSAD/issues/215) · Epic: [#214](https://github.com/SAD-2026-UNINA-Projects/picus-G04-NotSoSAD/issues/214) (EPIC-07) · Branch: `feature/us-36-appuntamento-accettazione` · Fonti: PDF 01 §5.3 (dati dell'appuntamento), [07-us-09-proposte-e-storico.md](07-us-09-proposte-e-storico.md) (proposte e risposte), [ADR-006](../adr/ADR-006-notifiche-esito-in-requests.md) (notifiche in `requests`), [07-architecture-backlog.md](../architecture/07-architecture-backlog.md) (AB-11), [DESIGN.md](../../DESIGN.md) (grafica).

> **Corretta da US-42 (#249) il 07/12/2026.** La referente del committente ha risposto che l'appuntamento lo fissa il Banco, non l'erogatore. L'erogatore accetta senza appuntamento e il Banco lo fissa dopo, per qualunque erogatore. Restano validi modello, campi e controlli descritti qui; le parti superate sono segnate nelle tabelle.

Chi accetta una proposta indica subito giorno, ora e modalità dell'appuntamento. Accettazione e appuntamento si salvano insieme. È la storia di base di EPIC-07: agenda (US-39), dettagli per l'OPT (US-37), spostamento (US-38) ed esito (US-41) leggono l'appuntamento creato qui.

---

## 1. Criteri di accettazione

| AC | Come è soddisfatto | Prova |
| --- | --- | --- |
| 1. Accettazione con data, ora e modalità, salvate insieme | «Accetta» apre la pagina dell'appuntamento; il `POST` chiama `ServiceRequest.recordAcceptance(proposta, appuntamento, utente, adesso)`, che controlla tutto prima di cambiare lo stato | `pastAppointmentLeavesProposalAndRequestUntouched`, `pastDateKeepsTheFormAndSavesNothing` |
| 2. In presenza luogo e referente, a distanza collegamento `https://` | `AppointmentDetails` scarta i campi dell'altra modalità; il collegamento deve iniziare con `https://` e avere un host | `AppointmentTests` (`eachModeRequiresItsFields`, `linkMustBeACompleteHttpsAddress`) |
| 3. Data e ora future, in ora italiana | La pagina usa `type="date"` e `type="time"`; il server converte da `Europe/Rome`. Le pagine mostrano l'ora con `@dates.format` | `inPersonAcceptanceSavesAppointmentInItalianTime` |
| 4. Modulo compilato, errore accanto al campo | I campi mancanti si segnalano tutti insieme, le regole del dominio una per volta; `aria-invalid` e `aria-describedby` sul campo | `missingFieldsAreAllShownNextToTheirField` |
| 5. Centro PICUS: lo registra il Banco | «Registra accettazione e appuntamento» nel dettaglio della pratica apre la stessa pagina | `bancoRecordsCentroAcceptanceWithTheAppointment` |
| 6. Accettata senza appuntamento = «Appuntamento da fissare» | Colonna «Appuntamento» nelle richieste assegnate con «Da fissare» e «Fissa»; nel dettaglio Banco il riquadro «Appuntamento». Per il Centro lo fissa il Banco | `acceptedWithoutAppointmentIsToScheduleByItsProvider`, `bancoSchedulesForCentroAfterAcceptance` |
| 7. Solo l'erogatore della proposta accettata; per gli altri 404 | Pratica assente, proposta di altri o proposta inesistente danno la stessa risposta 404 | `anotherProviderGetsNotFoundAndNothingChanges`, `CandidateAnswerFlowTests.otherOptCannotSeeOrAnswerTheProposal` |
| 8. Nota privacy vicino ai testi liberi (QS-03) | Avviso `.privacy-alert` sopra luogo, referente e collegamento; il server rifiuta i codici fiscali in tutti e tre, anche dentro il collegamento | `freeTextRejectsFiscalCodesAndTooLongValues`, `linkWithAFiscalCodeIsRejectedAndNothingIsSaved`, `acceptPageShowsTheRequestTheFormAndThePrivacyNote` |
| 9. Il rifiuto resta com'è | `refuseAsCandidate` e `recordProviderRefusal` non cambiano | Test esistenti di US-09 |
| 10. Test | Validi in presenza e a distanza, data passata, campi mancanti, erogatore estraneo, due risposte contemporanee | `AppointmentTests`, `AppointmentAcceptanceFlowTests`, `ProposalConcurrencyTests` (`concurrentAcceptancesKeepOneAppointment`, `concurrentSchedulingKeepsOneAppointment`) |

## 2. Decisioni prese

Le tre domande di Gaggu sulla issue (AB-11, chi decide la data, 404 o 403) sono risolte così. Gaggu le ha confermate nella review della PR #236.

| Tema | Decisione | Alternativa scartata |
| --- | --- | --- |
| Modulo (AB-11) | `requests`: l'appuntamento nasce con l'accettazione e ne condivide la transazione. Nessun arco nuovo tra moduli | Modulo `appointments`: ciclo con `requests` (regola 6) e contratti nuovi per US-37 e US-40 |
| Modello | Entità `Appointment` nell'aggregato `ServiceRequest` (tabella `request_appointments`), come `RequestProposal`. La versione ottimistica della richiesta protegge anche l'appuntamento | Colonne piatte su `ServiceRequest`: US-38 e US-41 dovrebbero cambiarle di nuovo |
| Stati | I quattro `RequestStatus` non cambiano (OQ-19 / C8). L'appuntamento non ha ancora uno stato suo: lo aggiungono US-38 (annullato) e US-41 (svolto) | Stato *Appuntamento fissato* sulla richiesta |
| Chi decide la data | **Superata da US-42:** il Banco, per qualunque erogatore (risposta della referente del 07/12/2026). Prima: l'erogatore, accettando; per il Centro PICUS il Banco | Data proposta dal Banco e confermata dall'erogatore: un passaggio in più per ogni pratica |
| Accettare senza appuntamento | **Superata da US-42:** l'erogatore accetta sempre senza appuntamento. Prima: non si può: AC 1 dice «deve indicare». «Da fissare» vale solo per le pratiche accettate prima di questa storia (e nei dati demo) | «Vuoi fissare un appuntamento? Sì / No» proposto in chat: va scritto nella issue se il gruppo lo preferisce |
| Disponibilità a fasce | No: un appuntamento preciso. Le fasce sono la prenotazione su posti liberi, fuori ambito per l'Epic | Pagina tipo «misure offerte» con fasce tra cui scegliere |
| Estraneo: 404 o 403 | 404 anche per l'accettazione, che prima rispondeva 403: AC 7 lo chiede e il 404 non dice se la pratica esiste | Lasciare 403 sulle risposte del candidato |
| Pagina | Pagina intera, non una finestra: il modulo ha sei campi e va bene da telefono. Scelta la modalità, compare solo il gruppo che serve, «Se in presenza» o «Se a distanza» (`static/js/appuntamento-form.js`, come il form delle comunicazioni); il gruppo nascosto è disabilitato e non si invia. Senza JavaScript si vedono entrambi e il server tiene solo quelli della modalità scelta | Due gruppi sempre visibili: chi sceglie «A distanza» vede campi che non deve compilare |
| Notifica all'OPT | Resta quella dell'esito di US-11. **Con US-42** il Banco che fissa l'appuntamento manda una notifica con data e ora all'OPT richiedente e all'erogatore | Anticipare US-37 |
| Dettaglio dell'OPT richiedente | Non cambia: è US-37. L'appuntamento si vede nelle richieste assegnate dell'erogatore e nel dettaglio del Banco | — |

## 3. Classi

| Classe | Cosa fa |
| --- | --- |
| `RequestService` | Accettazione con appuntamento (candidato e Banco): è la stessa transizione della proposta |
| `AppointmentService` | Appuntamento di una richiesta già accettata («Fissa»). Ci andranno spostamento e annullamento (US-38) ed esito (US-41). Usa le regole di accesso di `RequestService` |
| `DemoRequestHistory` | Solo dati demo: accettazioni con appuntamenti passati o senza appuntamento, che i casi d'uso non permettono |

## 4. Percorsi

| Chi | Pagina | `GET` / `POST` |
| --- | --- | --- |
| OPT erogatrice | Accetta e fissa | `/opt/proposals/{richiesta}/{proposta}/accept` |
| Operatore pagato dal Banco | Accetta e fissa | `/operatore/proposals/{richiesta}/{proposta}/accept` |
| OPT erogatrice | Fissa (già accettata) | `/opt/assigned/{richiesta}/appointment` |
| Operatore pagato dal Banco | Fissa (già accettata) | `/operatore/assigned/{richiesta}/appointment` |
| Banco, per il Centro PICUS | Accetta e fissa | `/banco/requests/{richiesta}/accept?proposalId=` |
| Banco, per il Centro PICUS | Fissa (già accettata) | `/banco/requests/{richiesta}/appointment` |

Il vecchio `POST .../accept` senza appuntamento non esiste più: ora vuole i campi del modulo. Chi chiama i casi d'uso usa `acceptAsCandidate`, `refuseAsCandidate` e `recordAcceptance(…, AppointmentDetails)`.

## 5. Casi limite

| Caso | Comportamento |
| --- | --- |
| Proposta già accettata o rifiutata da un'altra scheda | Torna alle proposte con «La proposta ha già ricevuto una risposta», anche se il modulo inviato era incompleto. Lo stato della proposta si controlla prima della data |
| Due risposte nello stesso momento | Vince la prima; la seconda ha un conflitto di versione e torna alle proposte |
| Data di oggi con ora passata | «Scegliere una data e un'ora future» |
| Ora che non esiste (cambio dell'ora legale, es. 28/03/2027 02:30) | Rifiutata accanto all'ora: «Questo orario non esiste per il passaggio all'ora legale». Le ore doppie di ottobre prendono la prima |
| Collegamento `http://`, `javascript:` o senza host | Rifiutato accanto al campo |
| Codice fiscale in luogo o referente | Rifiutato; nomi e indirizzi della persona non si riconoscono, lo ricorda l'avviso |
| Banco su una proposta di un erogatore con account | «Questo candidato risponde dal proprio account.» |
| Appuntamento già fissato | Pagina «Fissa» non disponibile, messaggio e ritorno all'elenco |

## 6. Dati demo

`DemoAppointments` crea, a rotazione sulle pratiche demo accettate (le scrive `DemoRequestHistory`):
- appuntamenti futuri in presenza e a distanza;
- appuntamenti passati in presenza e a distanza;
- pratiche ancora «Da fissare».

La pratica accettata principale (OPT Beta) ha un appuntamento fra tre giorni alle 10. Luoghi e referenti sono di servizio («Sportello accoglienza»), mai di una persona.

## 7. Fuori ambito e residui

* Notifica con data e ora, dettaglio per l'OPT richiedente: US-37 (#216).
* Spostamento, annullamento e storico: US-38 (#217). Agenda: US-39 (#218). Elenco del Banco: US-40 (#219). Esito: US-41 (#220).
* Le richieste assegnate leggono l'appuntamento riga per riga (caricamento pigro): va bene per le poche richieste di un erogatore. L'agenda di US-39 legge gli appuntamenti con la richiesta, una query per lato ([guida 30](30-us-39-agenda-appuntamenti.md)).
* Chi decide la data: risolto il 07/12/2026, lo fissa il Banco ([guida 31](31-us-42-appuntamento-dal-banco.md)).
