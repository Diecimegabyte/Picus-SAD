# ADR-006 — Notifiche dell'esito possedute da requests

**Stato:** Accettato (validata e approvata all'unanimità nella Sprint Review S2 del 20/11/2026).

**Data:** 14/11/2026.

**Ambito:** US-11 ([issue #14](https://github.com/SAD-2026-UNINA-Projects/picus-G04-NotSoSAD/issues/14)), stack MVP #70.

## Contesto

US-11 richiede che l'OPT consulti lo stato delle proprie richieste e riceva l'esito definitivo. AB-03/K9 propone notifiche interne alla Web App, persistite e con evidenza delle nuove al login. La proposta del PO del 13/11 resta da validare con il gruppo: questa ADR ne registra l'implementazione MVP, non una nuova approvazione.

[ADR-001](ADR-001-monolite-modulare.md) mantiene un monolite con cinque moduli. La module view rimanda comunicazioni e reporting (AB-13). Serve collocare le notifiche specifiche delle richieste senza introdurre implicitamente un sesto modulo o le comunicazioni generali di US-12/US-14.

## Decisione proposta

- `requests` possiede l'esito, la sua notifica e lo stato personale di consultazione. La notifica nasce solo con **Accettata** o **Rifiutata**; presa in carico, nuova proposta e rifiuto intermedio non la generano.
- `RequestService` salva esito e notifica nella **stessa transazione locale**. Se il salvataggio della notifica fallisce, non si confermano né la transizione né la risposta alla proposta. Non serve una coda esterna o un evento asincrono per questo flusso.
- Una notifica per pratica: `request_id` è la chiave primaria di `request_outcome_notifications`. Sono memorizzati organizzazione destinataria, esito, data, sola motivazione del rifiuto finale e copia del numero pubblico della richiesta. Nota libera della richiesta, candidati e tentativi intermedi non vengono copiati.
- L'OPT destinataria deriva dalla pratica. Il lettore e la sua organizzazione derivano da `identity.api.IdentityQueryService`; nessun parametro del client sceglie il destinatario. Le letture del repository di dominio richiedono sempre `organizationId` (K6).
- La notifica è visibile ai membri autenticati dell'OPT destinataria. Ogni account mantiene il proprio stato «vista» nella tabella `request_outcome_seen`, con coppia univoca pratica/utente. L'apertura della pagina non segna automaticamente le notifiche; il comando esplicito è un POST protetto da CSRF. `@Version` impedisce aggiornamenti concorrenti che cancellino lo stato di un altro utente: in conflitto si ricarica e si ripete l'azione.
- Al login senza destinazione salvata, l'OPT arriva nell'area con il conteggio dei nuovi esiti. Un collegamento salvato prima del login mantiene la precedenza.
- Nessuna nuova API tra moduli: controller → application → interfaccia domain → adattatore JPA, secondo ADR-003/ADR-004. `identity` conosce solo ruolo e destinazione di login, non le tabelle o i servizi delle notifiche.

## Chiarimento sulla consultazione del 18/11/2026

Il feedback di Matteo riportato da Suman nella conversazione di lavoro richiede che l'OPT richiedente possa identificare l'erogatore finale. Il dettaglio di una pratica Accettata mostra nome operativo, tipo e comune dell'unica proposta accettata tramite `providers.api`. L'accesso continua a richiedere l'organizzazione proprietaria della richiesta; gli altri candidati, i rifiuti intermedi e i loro identificativi non vengono esposti. La notifica conserva soltanto il numero pubblico per aprire il riepilogo: non copia l'anagrafica dell'erogatore. Stato dell'ADR invariato, revisione della modifica ancora da svolgere.

## Dati e qualità significativi

| Dato | Proprietario | Riferimenti e visibilità |
| --- | --- | --- |
| Stato e motivazione finali della pratica | `requests`, `ServiceRequest` | OPT proprietaria; Banco nei casi d'uso autorizzati |
| Notifica dell'esito, destinatario OPT e data | `requests`, `OutcomeNotification` | Snapshot dell'esito; letture solo con organizzazione dell'OPT corrente |
| Stato personale «vista» | `requests`, `OutcomeNotification` | UUID account come riferimento, senza leggere tabelle `identity` |
| Account, ruolo e appartenenza a OPT | `identity` | Consultati esclusivamente tramite `identity.api` |

- **[QS-01](../quality-scenarios/QS-01-isolamento-dati.md), isolamento tra OPT:** autorizzazione per ruolo anche nell'application, filtro obbligatorio per organizzazione e 404 uniforme per notifica assente o estranea. I tentativi negati vengono registrati senza nota o motivazione; i test HTTP verificano l'assenza di dati dell'altra OPT.
- **[QS-03](../quality-scenarios/QS-03-assenza-dati-assistiti.md), minimizzazione:** la notifica non introduce campi identificativi degli assistiti e non copia nota, candidati o tentativi intermedi. La motivazione finale resta testo libero: l'avviso non dimostra il riconoscimento automatico di nomi o indirizzi e non sostituisce i test del form previsti dal QS.
- **[QS-05](../quality-scenarios/QS-05-usabilita-mobile.md), uso da smartphone:** conteggio e collegamento agli esiti sono visibili nell'area OPT con template dotati di viewport. I test HTTP non dimostrano l'adattamento su schermo reale né le soglie di 90 secondi/6 interazioni dell'invio; serve la prova di usabilità prevista.
- **[QS-09](../quality-scenarios/QS-09-prova-di-lettura.md):** resta fuori da questa decisione. Lo stato personale «vista» non soddisfa il registro ministeriale e l'elenco dei non lettori.

La dipendenza contenuta nel modulo e l'assenza di modifiche ai contratti pubblici sostengono i confini di ADR-001/ADR-003, verificati da ArchUnit. Non si attribuisce a questi test una misura di usabilità. QS-06 riguarda il carico trimestrale di reporting, fuori dall'MVP: non è stata eseguita una prova di carico e la transazione locale non ne dimostra le soglie.

## Alternative considerate

1. **Creare subito un modulo comunicazioni:** anticiperebbe US-12/US-14, destinatari generali e prova di lettura senza contratti concordati. Rimandato ad AB-13.
2. **Ricavare sempre la notifica dal solo stato della pratica:** non rappresenta separatamente la consegna interna e lo stato personale di consultazione.
3. **Inviare email/push o pubblicare eventi asincroni:** fuori da K9 e non necessari alla transazione MVP; introdurrebbero gestione di ritentativi e consegne duplicate.

## Conseguenze e limiti

Lo stato «vista» è una comodità personale: **non è la prova di lettura ministeriale richiesta da US-14/QS-09**, non abilita statistiche Banco sui lettori e non fissa una durata di conservazione. La granularità per account è una proposta da validare col gruppo insieme al canale e alla matrice di accesso.

Il testo libero della motivazione finale è visibile all'OPT: il Banco deve scriverlo in forma sintetica, senza dati personali o dettagli sui candidati. L'obbligatorietà resta l'ipotesi OQ-11 della baseline; non viene presentata come conferma del committente.

Non si recuperano automaticamente notifiche per pratiche già concluse prima di questa modifica. Con la baseline H2 in memoria i dati si ricreano al riavvio; prima di usare dati persistenti reali serviranno migrazioni e una decisione sull'eventuale recupero degli esiti pregressi (ADR-004/AB-08). Nessuna nuova dipendenza o esclusione di copertura.

Un futuro modulo comunicazioni o un'estrazione dovrà avere un proprio contratto e seguire le condizioni di ADR-001, incluse le modifiche ancora in review nell'issue #38. Questa ADR non incorpora quelle proposte come già approvate.

## Verifica e revisione richiesta

Vedi [guida US-11](../sviluppo/09-us-11-stato-notifiche.md) per test HTTP, atomicità, concorrenza e isolamento; [verifica del flusso MVP](../sviluppo/10-verifica-end-to-end-mvp.md) per i percorsi completi.

- [ ] Gruppo: confermare proprietà in `requests` e coerenza con ADR-001/issue #38.
- [ ] PO/gruppo: confermare K9, visibilità ai membri dell'OPT e stato personale «vista».
- [ ] Gruppo: rivedere matrice dei permessi e distinzione da US-14/QS-09.
