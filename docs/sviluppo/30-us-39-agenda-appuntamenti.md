# US-39 — Agenda degli appuntamenti per erogatori e OPT

> **Versione 0.1 del 07/12/2026** · Stato: **implementata, da rivedere nella PR** · Issue: [#218](https://github.com/SAD-2026-UNINA-Projects/picus-G04-NotSoSAD/issues/218) · Epic: [#214](https://github.com/SAD-2026-UNINA-Projects/picus-G04-NotSoSAD/issues/214) (EPIC-07) · Branch: `feature/us-39-agenda-appuntamenti` · Dipende da: [29-us-36-appuntamento-accettazione.md](29-us-36-appuntamento-accettazione.md) · Grafica: [DESIGN.md](../../DESIGN.md).

OPT e Operatori pagati dal Banco hanno la pagina «Appuntamenti». Mostra i loro appuntamenti in ordine di data, divisi per giorno, senza dover aprire le richieste una per una.

---

## 1. Criteri di accettazione

| AC | Come è soddisfatto | Prova |
| --- | --- | --- |
| 1. Voce «Appuntamenti» nel menu | OPT: voce del menu, sotto «Altro» sul telefono, perché la barra ha già cinque voci. Operatore: voce anche nella barra in basso («Agenda») | `menuHasTheAppointmentsEntry`, `MobileMenuTests` |
| 2. Prima i futuri, dal più vicino, per giorno; i passati a parte | Due schede, «Prossimi» e «Passati» (`?periodo=passati`). I prossimi vanno dal più vicino, i passati dal più recente. Il giorno è quello italiano | `upcomingComeFirstByTimeGroupedByDayAndPastStayApart` |
| 3. Data e ora, misura, modalità, numero, altra parte; porta al dettaglio | Ogni riga ha ora, misura, numero e modalità, poi l'altra parte: «OPT richiedente» per chi eroga, «Erogatore» per chi ha chiesto. La misura porta al dettaglio | `eachRowShowsMeasureModeOtherPartyAndLeadsToTheDetail` |
| 4. L'OPT distingue erogati e richiesti e filtra | Etichetta «Lo eroghi tu» o «Richiesto dalla tua OPT»; filtro «Tutti / Li eroghi tu / Richiesti dalla tua OPT» (`?vista=erogati` o `richiesti`). L'operatore non ha il filtro: eroga e basta | `optFiltersWhatItProvidesFromWhatItRequested` |
| 5. «Da fissare» in cima a chi deve fissarlo | Sezione «Da fissare» per chi eroga, sopra i prossimi. **Con US-42** non ha più il pulsante «Fissa»: dice che lo fissa il Banco, che le ha nella sua pagina «Appuntamenti da fissare» ([guida 31](31-us-42-appuntamento-dal-banco.md)). L'OPT richiedente non la vede | `toScheduleIsOnTopOnlyForWhoMustScheduleIt` |
| 6. Ognuno vede solo i propri | Una query per lato: richieste della propria OPT, richieste accettate dai propri erogatori. Il dettaglio di una pratica altrui risponde 404 | `everyoneSeesOnlyTheirOwnAppointments`, `RoleAccessMatrixTests` |
| 7. Telefono, tastiera, pagina vuota | Elenco e non tabella: a 390 px niente scroll orizzontale. Schede e filtri sono link con `aria-current`. Pagina vuota: «Nessun appuntamento in programma» o «Nessun appuntamento passato» | `emptyAgendaSaysSo`, prova nel browser |
| 8. Test | Ordine, futuri e passati, filtro dell'OPT, isolamento tra account | `AgendaFlowTests` (7 test) |

## 2. Decisioni prese

| Tema | Decisione | Alternativa scartata |
| --- | --- | --- |
| Dettaglio per chi eroga | Pagina nuova `/opt/assigned/{id}` e `/operatore/assigned/{id}`: dati della pratica e appuntamento completo (luogo e referente, oppure il collegamento). Prima l'erogatore non vedeva da nessuna parte il collegamento che aveva inserito. Ci si arriva anche dalla misura nelle richieste assegnate. `CandidateAnswerFlowTests` ora verifica che quel link porti a `/assigned/{id}` e mai a `/opt/requests/{id}` dell'OPT richiedente | Rimandare alla tabella delle richieste assegnate, che non mostra luogo e collegamento |
| Dettaglio per chi ha chiesto | Il dettaglio della richiesta che l'OPT ha già (`/opt/requests/{id}`). L'appuntamento lì lo aggiunge US-37 (#216) | Duplicare la pagina |
| OPT richiedente visibile all'erogatore | Sì, solo il nome dell'OPT: lo chiede il criterio 3 e serve per sapere chi si incontra. Nessun dato della persona | Nasconderlo come nelle richieste assegnate |
| Stessa richiesta su entrambi i lati | Se una OPT eroga una richiesta che ha fatto lei, la riga compare una volta sola, come «Lo eroghi tu» | Due righe uguali |
| Confine tra futuri e passati | L'ora dell'appuntamento: passate le 10:00, l'appuntamento delle 10:00 è tra i passati | Il giorno: un appuntamento di stamattina resterebbe tra i prossimi |
| Classe | `AgendaService` di sola lettura in `requests.application`. Usa le regole di accesso di `RequestService` (`currentCandidate`, `answerableProviderIds`) e legge il nome dell'OPT da `organizations.api` | Metterla in `AppointmentService`, che cambia gli appuntamenti |
| Query | Due query con `left join fetch r.appointments`, una per lato: niente lettura riga per riga | Una query unica con `or`: con la lista vuota degli erogatori `in ()` non è portabile |
| Annullati (US-38) | Oggi l'appuntamento non ha uno stato. Quando US-38 lo aggiunge, `AgendaService.split` deve togliere gli annullati dai prossimi | — |

## 3. Percorsi

| Chi | Pagina | `GET` |
| --- | --- | --- |
| OPT | Agenda | `/opt/appointments`, `?periodo=passati`, `?vista=erogati` o `richiesti` |
| Operatore pagato dal Banco | Agenda | `/operatore/appointments`, `?periodo=passati` |
| OPT | Dettaglio della richiesta assegnata | `/opt/assigned/{richiesta}` |
| Operatore pagato dal Banco | Dettaglio della richiesta assegnata | `/operatore/assigned/{richiesta}` |

Valori sconosciuti di `periodo` e `vista` mostrano i prossimi e tutti gli appuntamenti; l'operatore ignora `vista`. In `SecurityConfiguration` è stato aggiunto `/operatore/appointments` all'elenco dell'operatore (`/operatore/assigned/**` c'era già).

## 4. File

| File | Cosa contiene |
| --- | --- |
| `requests/application/AgendaService.java` | Le due letture, «Da fissare», divisione tra futuri e passati e per giorno |
| `Agenda`, `AgendaDay`, `AgendaEntry`, `AgendaSide` | Viste per la pagina |
| `requests/web/AgendaController.java` | Agenda e dettaglio della richiesta assegnata |
| `templates/requests/agenda.html`, `assegnata.html` | Le due pagine |
| `templates/requests/appuntamento-dati.html` | Dati dell'appuntamento, usati anche dal dettaglio del Banco |
| `shell/web/DateFormats.java` | `formatDay` («Lunedì 14 dicembre 2026») e `formatTime` («09:30») |
| `static/css/picus.css` | Classi `.agenda-*` |

## 5. Fuori ambito

* Appuntamento nel dettaglio dell'OPT richiedente e notifica con data e ora: US-37 (#216).
* Annullati e spostati: US-38 (#217). Esito dell'appuntamento: US-41 (#220).
* Elenco degli appuntamenti per il Banco, anche quelli del Centro PICUS: US-40 (#219).
* Griglia mensile ed esportazione nel calendario: non richieste dalla storia.
