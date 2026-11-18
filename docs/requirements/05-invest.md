# Attività 6: Verifica e Raffinamento delle User Story tramite INVEST

> **Versione 0.3 dell'11/11/2026** · Stato: **esiti del Refinement del 4/11 e richieste informali (PDF 01) recepiti** · Fonti: backlog v0.3, Open Questions Log, PDF 01 delle richieste informali del committente.

> **Revisione dell'11 novembre 2026 (v0.3):** MVP a 6 storie; US-15 e US-16 aggiornate con il PDF 01; stati della richiesta e numero di misure riallineati; chiariti i due passaggi della richiesta (l'OPT richiedente la invia al Banco, il Banco la inoltra a un erogatore) e i titoli di US-07 e US-09, senza cambi di perimetro.

La verifica INVEST (**I**ndependent, **N**egotiable, **V**aluable, **E**stimable, **S**mall, **T**estable) analizza il Product Backlog per individuare dipendenze eccessive, storie troppo ampie, requisiti ambigui e criteri di accettazione incompleti, in modo che il backlog sia pronto per la stima e lo sviluppo.

> **Revisione del 4 novembre 2026 (esiti del Refinement):** US-08 è stata divisa in US-08a e US-08b. US-09 non viene divisa. US-10, US-22 e US-25 sono state eliminate (gli erogatori fuori programma sono esclusi dalla baseline). US-11 mostra all'OPT anche lo stato intermedio. Il backlog passa a 22 storie. La stima in Planning Poker del team è riportata nel documento sull'MVP (07).
>
> **Revisione dell'11 novembre 2026:** l'MVP è ridotto a 6 storie (US-02, US-03, US-07, US-23, US-09, US-11, 25 punti), decisione del PO da validare. US-04, US-05, US-08a e US-01 escono dall'MVP e restano nel backlog con le stesse valutazioni. Gli stati della richiesta sono quattro (*Inviata*, *In lavorazione*, *Accettata*, *Rifiutata*). Dettagli in [07-mvp.md](07-mvp.md).
>
> **Revisione del 3 novembre 2026:** la verifica è stata rifatta sul backlog corretto. I tre splitting della prima versione (US-01, US-08, US-15) sono stati in parte superati: US-01 è stata scomposta in US-19 e US-01, e i conteggi di Sezione 1 di US-15 sono diventati US-21. US-08 è stata poi divisa nel Refinement del 4/11.

---

## 6.1 Quadro di Valutazione Generale dei Criteri INVEST

* **Independent:** la storia può essere sviluppata e rilasciata senza blocchi a catena.
* **Negotiable:** descrive il *cosa* e il *perché*, lasciando margine sul *come*.
* **Valuable:** porta un beneficio esplicito per almeno uno stakeholder.
* **Estimable:** il team conosce abbastanza il dominio per stimarla.
* **Small:** rientra in un'iterazione di due settimane.
* **Testable:** ha criteri di accettazione binari e privi di ambiguità.

**Legenda:** ✔️ soddisfatto · ⚠️ soddisfatto con riserva (dipende da una domanda aperta o da un'ipotesi) · ❌ non soddisfatto.

---

## 6.2 Analisi per Epic

### EPIC-01: Account, Ruoli e Catalogo delle Misure
* **US-19 (Import CSV):** *Estimable* ⚠️. Formato e colonne del CSV non sono noti (OQ-05).
* **US-01 (Gestione manuale e revoca):** conforme dopo lo splitting. L'import da CSV è passato a US-19.
* **US-02 (Accesso e recupero credenziali):** conforme.
* **US-03 (RBAC e isolamento dati):** *Estimable* e *Testable* ⚠️. È un requisito trasversale, mantenuto come **Enabler Story** e legato a uno scenario di qualità su sicurezza e privacy.
* **US-04 (Catalogo misure):** conforme. Fuori dall'MVP dall'11/11 (catalogo precaricato). Il numero di misure è 11 più «Altro» (C2 spiegata dal PDF 01, da validare).

### EPIC-02: Disponibilità degli Erogatori
* **US-05** (fuori dall'MVP dall'11/11): *Estimable* ⚠️. Il formato della capacità di erogazione non è definito (OQ-07). Il team l'ha stimata 6, un valore fuori dalla scala di Planning Poker: segnale che la storia è ancora poco chiara.
* **US-06:** *Estimable* ⚠️. Non sappiamo come contattare gli operatori di tipo 3, che non hanno account (OQ-01).
* **US-25 (Erogatori esterni):** eliminata nel Refinement del 4/11: la baseline li esclude per scelta del team (OQ-09, da validare con il committente).

### EPIC-03: Richieste di Servizio
* **US-07:** *Testable* ⚠️. Il blocco dei dati personali nei campi strutturati è verificabile, nel testo libero no. Il criterio resta una misura di minimizzazione e va testato solo sui campi strutturati.
* **US-23 (Coda FIFO):** conforme.
* **US-08a e US-08b (Ordine dei candidati):** US-08 era troppo grande (*Small* ⚠️, sei criteri, stima 8 prima dello split). Il Refinement l'ha divisa. **US-08a** (misura, prossimità, scelta libera del Banco): *Estimable* ⚠️ per il calcolo della distanza tra comuni (OQ-08). **US-08b** (operatori del programma prima delle OPT, minor numero di appuntamenti, Centro PICUS a distanza): dipende da US-08a. Il conteggio degli appuntamenti nasce dalle accettazioni registrate in US-09.
* **US-09 (Inoltro all'erogatore: proposta sequenziale e rifiuti):** *Independent* ⚠️ (dipende da US-08a e dal contatto con gli operatori). *Estimable* ⚠️ e *Small* ⚠️ (stima 8). **Il Refinement ha deciso di non dividerla.** Il passaggio avviene solo per rifiuto esplicito, senza timeout (scelta del team). Il PO ha definito la risposta per gli erogatori con account e il Centro PICUS (PR #109). Restano da chiarire il contatto del tipo 3 (OQ-01) e i dettagli dell’appuntamento (OQ-17).

### EPIC-04: Stato ed Esito delle Richieste
* **US-11 (Stato della richiesta e notifica dell'esito):** conforme. Gli stati visibili all'OPT (*Inviata*, *In lavorazione*, *Accettata*, *Rifiutata*, decisione del PO dell'11/11) sono una proposta nostra da confermare (OQ-19). Il PDF 01 ne suggerisce altri (C8). La verifica copre notifica interna, motivazione finale facoltativa ed erogatore visibile dopo l’accettazione (OQ-04, OQ-11, PR #114).

### EPIC-05: Comunicazioni e Notifiche
* **US-12:** *Estimable* ⚠️. Il canale di notifica è da decidere (OQ-04).
* **US-24 (Gruppi di destinatari):** *Estimable* ⚠️ (gruppi persistenti o di volta in volta, OQ-12).
* **US-13:** conforme.
* **US-14:** *Estimable* e *Testable* ⚠️. Con una Web App la notifica non raggiunge chi non la apre: la prova di lettura dipende dal canale scelto (OQ-04, OQ-13).

### EPIC-06: Monitoraggio Trimestrale e Reporting
* **US-15 (Scheda trimestrale):** *Estimable* ⚠️ e *Small* ⚠️. I campi arrivano dall'Appendice B del PDF 01 ma vanno ancora validati (OQ-06, risposta parziale). Il numero di sezioni (anagrafica, contratto, costo, destinatari, rete dei servizi, firma) rende la storia grande.
* **US-21 (Sezione 1 delle OPT):** *Independent* ⚠️ (dipende da US-05), *Estimable* ⚠️ (OQ-14).
* **US-16 (Protezione dati):** *Estimable* e *Testable* ⚠️. Dipende dai campi della scheda e dal periodo di conservazione (OQ-06, OQ-16). Il "DPO/Responsabile Privacy" non è un attore del dominio: per il PDF 01 (§7) è un interlocutore del committente sui tempi di conservazione (C10), la validazione spetta al committente.
* **US-17 (Export per il portale):** *Independent* ⚠️ (dipende da US-15 e US-21), *Estimable* ⚠️ (formato dell'export, OQ-15).
* **US-18 (Dashboard):** conforme.

---

## 6.3 Tabella Sintetica di Verifica INVEST

| ID | Titolo | I | N | V | E | S | T | Stato / Azione |
| :--- | :--- | :---: | :---: | :---: | :---: | :---: | :---: | :--- |
| **US-19** | Import CSV | ✔️ | ✔️ | ✔️ | ⚠️ | ✔️ | ✔️ | Pronta con ipotesi (OQ-05) |
| **US-01** | Gestione manuale e revoca | ✔️ | ✔️ | ✔️ | ✔️ | ✔️ | ✔️ | **Conforme** |
| **US-02** | Accesso e recupero credenziali | ✔️ | ✔️ | ✔️ | ✔️ | ✔️ | ✔️ | **Conforme** |
| **US-03** | RBAC e isolamento dati | ✔️ | ✔️ | ✔️ | ⚠️ | ✔️ | ⚠️ | Enabler Story |
| **US-04** | Gestione catalogo misure | ✔️ | ✔️ | ✔️ | ✔️ | ✔️ | ✔️ | **Conforme** |
| **US-05** | Misure erogate e capacità | ✔️ | ✔️ | ✔️ | ⚠️ | ✔️ | ✔️ | Pronta con ipotesi (OQ-07) |
| **US-06** | Profilazione operatori | ✔️ | ✔️ | ✔️ | ⚠️ | ✔️ | ✔️ | Da approfondire (OQ-01) |
| **US-07** | Invio richiesta (OPT richiedente → Banco) | ✔️ | ✔️ | ✔️ | ✔️ | ✔️ | ⚠️ | Conforme, test solo sui campi strutturati |
| **US-23** | Coda cronologica FIFO | ✔️ | ✔️ | ✔️ | ✔️ | ✔️ | ✔️ | **Conforme** |
| **US-08a** | Candidati per misura e prossimità | ✔️ | ✔️ | ✔️ | ⚠️ | ✔️ | ✔️ | Pronta con ipotesi (OQ-08) |
| **US-08b** | Affinamento dell'ordine | ⚠️ | ✔️ | ✔️ | ✔️ | ✔️ | ✔️ | Pronta, dopo US-08a |
| **US-09** | Inoltro all'erogatore: proposta sequenziale e rifiuti | ⚠️ | ✔️ | ✔️ | ⚠️ | ⚠️ | ✔️ | Da approfondire (OQ-01) |
| **US-11** | Stato della richiesta e notifica | ✔️ | ✔️ | ✔️ | ✔️ | ✔️ | ✔️ | **Conforme** |
| **US-12** | Invio comunicazioni | ✔️ | ✔️ | ✔️ | ⚠️ | ✔️ | ✔️ | Pronta con ipotesi (OQ-04) |
| **US-24** | Gruppi di destinatari | ✔️ | ✔️ | ✔️ | ⚠️ | ✔️ | ✔️ | Pronta con ipotesi (OQ-12) |
| **US-13** | Allegati | ✔️ | ✔️ | ✔️ | ✔️ | ✔️ | ✔️ | **Conforme** |
| **US-14** | Conferma di lettura | ✔️ | ✔️ | ✔️ | ⚠️ | ✔️ | ⚠️ | Da approfondire (OQ-04, OQ-13) |
| **US-15** | Scheda trimestrale | ✔️ | ✔️ | ✔️ | ⚠️ | ⚠️ | ✔️ | Da approfondire (OQ-06, campi da Appendice B da validare) |
| **US-21** | Dati di Sezione 1 delle OPT | ⚠️ | ✔️ | ✔️ | ⚠️ | ✔️ | ✔️ | Pronta con ipotesi (OQ-14) |
| **US-16** | Protezione dati scheda | ✔️ | ✔️ | ✔️ | ⚠️ | ✔️ | ⚠️ | Da approfondire (OQ-06, OQ-16, C10) |
| **US-17** | Export per il portale | ⚠️ | ✔️ | ✔️ | ⚠️ | ✔️ | ✔️ | Pronta con ipotesi (OQ-15) |
| **US-18** | Dashboard e solleciti | ✔️ | ✔️ | ✔️ | ✔️ | ✔️ | ✔️ | **Conforme** |

---

## 6.4 Risultato del Raffinamento

1. **Storie nel backlog:** 22. Il passaggio da 18 a 22 viene dalla revisione dei requisiti (storie nuove US-19, US-21, US-23, US-24), da tre splitting (US-01, US-15 e US-08, con la nuova US-08b) e dall'eliminazione di US-10, US-22 e US-25.
2. **Conformi:** 7 (US-01, US-02, US-04, US-13, US-18, US-23 e US-11).
3. **Pronte con ipotesi di lavoro:** 9 (US-05, US-07, US-08a, US-08b, US-12, US-17, US-19, US-21, US-24). Possono entrare in Sprint, con l'ipotesi scritta nel backlog.
4. **Da approfondire con il committente:** 6 (US-03, US-06, US-09, US-14, US-15, US-16). Non vanno in Sprint prima di aver chiuso le domande collegate.
5. **Candidate:** nessuna. US-25 è stata eliminata.
6. **Domande che sbloccano più storie:** OQ-01 (US-06, US-09), OQ-04 (US-12, US-14), OQ-05 (US-19), OQ-06 (US-15, US-16). Sono le prime da portare al committente.
