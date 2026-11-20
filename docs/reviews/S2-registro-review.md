# Registro della Sprint Review S2

> **Verbale della sessione del 20/11/2026.** Riunione di review dello Sprint S2 (6–19 novembre 2026). Dati di fatto e consuntivo verificati a partire dal [burndown finale](https://github.com/SAD-2026-UNINA-Projects/picus-G04-NotSoSAD/blob/burndown/burndown-S2.md), dalle evidenze della presentazione alla docente/committente e dalla demo collegiale del team. Issue di riferimento: [S2-17 #46](https://github.com/SAD-2026-UNINA-Projects/picus-G04-NotSoSAD/issues/46).

## Dati della sessione

- **Data e ora:** 20 novembre 2026, ore 10:30–11:15 (a valle della retrospettiva S1).
- **Canale:** Conferenza / Discord.
- **Partecipanti:**
  - *Gruppo di sviluppo:* Matteo Navato (Product Owner), Gagandeep Suman (Scrum Master), Marco Galasso, Giuseppe Boccia, Mattia Tartaglia, Ciro Circolo, Biagio Landi.
  - *Docente / Committente:* Docente del corso SAD (presentazione e verifica in conferenza).
- **Versione mostrata:** Commit `dbf39a9` di `main` (Merge pull request #121), che include la correzione del bug sui candidati OPT con la PR #120 (`14c1ac8`) e i raffinamenti documentali della review con la PR #121 (`1731534`). Suite automatica a 462 test verdi.

## Sprint Goal

> Al termine di S2 un'OPT invia una richiesta e il Banco la lavora fino all'esito, con accesso per ruolo e isolamento tra OPT, su una baseline architetturale documentata e verificata.

| Parte del goal | Evidenza | Esito dichiarato dal gruppo |
| --- | --- | --- |
| Flusso richiesta → presa in carico → proposta → esito | [Copione](../sviluppo/10-verifica-end-to-end-mvp.md), [prova del 15/11 e riesecuzione del 18/11](S2-evidenze-demo-2026-11-15.md). Il 18/11 è emerso un bug sui candidati OPT, corretto con la PR #120. | **Raggiunto.** Presentato in conferenza con la docente con esito positivo («tutto ok»). Demo rieseguita su `main` aggiornato (`dbf39a9`) con il fix PR #120 verificato con successo ed evidenze registrate in video dimostrativo condiviso con il gruppo. Utilizzo esclusivo di dati fittizi e predisposti. |
| Accesso per ruolo e isolamento tra OPT | US-02, US-03, US-11 Done; test di isolamento automatici | **Raggiunto.** Controllo accessi per i quattro ruoli, autenticazione con hash BCrypt e protezione CSRF operativi. Isolamento rigoroso tra organizzazioni (OPT Alpha e Beta) verificato sia tramite test automatici MockMvc/repository che durante i tentativi di accesso incrociato in demo. |
| Baseline architetturale documentata e verificata | ADR e viste chiuse in S2-07…S2-13. Le ADR sono ancora **Proposto**: serve la validazione formale Proposto → Accettato. | **Raggiunto.** La baseline architetturale è documentata e verificata. Durante la sessione il team ha formalmente validato e approvato le decisioni architetturali (passaggio formale da **Proposto** ad **Accettato** per ADR-001…008). |

## Scope e consuntivo

| | Planning (13/11) | Finale (19/11) |
| --- | --- | --- |
| Issue | 24 | 28 |
| Punti | 72 | 90 |
| Lavoro rimasto | 72 | 0 |

- Aggiunte a Sprint iniziato: #3 (US-01), #10 (US-23), #11 (US-08a), tutte senza stima e contate 1 punto; #80 (OQ-07), 15 punti, oltre la scala 1–13.
- Il burndown è piatto fino al 12/11, scende a 38 il 17/11 e a 0 il 18/11. Il grafico conta la data di chiusura, non il lavoro svolto.
- Velocità di riferimento per S3: 90 punti nominali; al netto della stima anomala di #80 (15 punti), la velocità sostenibile di riferimento stimata per S3 è di circa **70–75 punti**.
- **Lettura dell'andamento, cause e cambi di scope dichiarati dal gruppo:**
  - *Andamento a gradino del burndown:* Fino al 12/11 il grafico appare piatto poiché il team è stato impegnato nell'impostazione architetturale congiunta (ADR, viste), nei chiarimenti sui requisiti e nello spike di persistenza. Il rilascio effettivo è avvenuto a blocchi tramite pull request integrate su `main` a partire dal 15/11 (stack #70). Poiché il workflow del burndown traccia la data di chiusura effettiva su GitHub, l'avanzamento visibile si concentra tra il 15 e il 18 novembre.
  - *Variazioni di perimetro:* L'incremento da 72 a 90 punti (+18 pt, 4 issue) è dovuto all'introduzione di US-23 (#10) indispensabile per la presa in carico FIFO dell'MVP, alla risoluzione della domanda aperta OQ-07 (#80, stima anomala di 15 pt), e all'anticipazione di attività preparatorie su US-01 (#3) e US-08a (#11). Tutte le 28 issue sono state completate e chiuse al 19/11 (0 punti rimasti).

## Punti chiariti ed esiti della riunione

1. **Stato di #32 e #46:** La retrospettiva S1 (#32) è stata completata il 20/11 alle 10:00 (verbale e tre azioni concordate A1, A2, A3 documentate in `S1-retrospettiva.md`, ripianificate per S3). La presente review (#46) è completata con questo verbale.
2. **Accettazione formale delle ADR:** Le decisioni architetturali ADR-001 (Monolite modulare), ADR-002 (Spring MVC / Thymeleaf), ADR-003 (Struttura interna dei moduli), ADR-004 (Strategia di persistenza), ADR-005 (Autenticazione e ruoli), ADR-006 (Notifiche esito in requests), ADR-007 (Comunicazione e tracciamento) e ADR-008 (Stack tecnologico) sono state **formalmente accettate** all'unanimità (stato aggiornato ad *Accettato*).
3. **Riesecuzione demo su `main` aggiornato:** Eseguita con successo sul commit `dbf39a9` post PR #120; confermata la correzione dell'instradamento dei candidati OPT derivati dalle dichiarazioni US-05, con test di regressione verdi (462 test).
4. **PR #106 (proposte agli operatori con conferma appuntamento):** La PR #106 **non rientra in `main`** e non entra nello scope di S3. La decisione di baseline concordata esclude la gestione e la conferma degli appuntamenti dall'applicazione PICUS (confermata l'eliminazione di US-22 e il rinvio di OQ-17): gli accordi operativi per data e ora restano a carico delle OPT fuori sistema. La PR viene chiusa/archiviata come spike esplorativo.
5. **Prossime priorità per S3:** Le storie #3 (US-01), #6 (US-04), #7 (US-05) e #11 (US-08a) risultano già chiuse. Convalidato il contenuto della Iteration 3 (20/11–03/12) già configurata sulla board: #8 (US-06), #12 (US-08b) e il blocco comunicazioni #15 (US-12) con #124, #125, #126 (US-12a, US-12b, US-12c), #17 (US-13), #18 (US-14) e #16 (US-24).

## Feedback del PO/committente

- **Docente / Committente:**
  - Riscontro pienamente positivo sulla demo del flusso MVP («tutto ok»): il percorso sequenziale (invio richiesta → presa in carico FIFO → proposta candidato → notifica ed esito) rispetta le aspettative e i driver architetturali.
  - Valutata positivamente la separazione dei ruoli e l'isolamento tra OPT distinte, nonché l'uso esclusivo di dati fittizi/seed senza dipendenze da account o ambienti di produzione.
  - Raccomandato di procedere consolidando i criteri delle prossime storie ad alta priorità (catalogo e ordinamento per prossimità).
- **Product Owner (Matteo Navato):**
  - Approvazione formale dell'incremento di S2: lo Sprint Goal è pienamente soddisfatto.
  - Raccomandazione per S3: recepire i miglioramenti concordati nella retrospettiva S1, evitando storie o task con stime sproporzionate (mantenere le scomposizioni $\le 5$ punti, evitando picchi come i 15 pt di #80) e garantendo una suddivisione bilanciata del lavoro e review puntuali prima del merge.

## Decisioni

| Decisione | Accettata / rinviata | Responsabile |
| --- | --- | --- |
| Accettazione formale della baseline architetturale (ADR-001…008: Proposto → Accettato) | **Accettata** | Gruppo (coordinamento Architetti / SM) |
| Esclusione della PR #106 da `main` (appuntamenti gestiti fuori da PICUS) | **Respinta / Non integrata** | Gagandeep Suman |
| Adozione della velocità di riferimento per S3 pari a circa 70–75 punti | **Accettata** | Gruppo |
| Convalida del contenuto della Iteration 3 (#8 US-06, #12 US-08b, comunicazioni #15, #124–#126, #17, #18, #16) | **Accettata** | Matteo Navato (PO) |
| Chiusura formale delle issue di processo S2 (#32 retrospettiva S1, #46 review S2) | **Accettata** | Gagandeep Suman (SM) |
| Adozione della registrazione video dimostrativa come evidenza tecnica per il team | **Accettata** | Gruppo |

## Aggiornamenti a backlog e board

- **Chiusura issue S2:** Chiusura definitiva delle issue di processo [#32](https://github.com/SAD-2026-UNINA-Projects/picus-G04-NotSoSAD/issues/32) e [#46](https://github.com/SAD-2026-UNINA-Projects/picus-G04-NotSoSAD/issues/46) con registrazione dei relativi verbali.
- **Configurazione Sprint S3 sulla board (Project #13):**
  - `Iteration 3` è già attiva dal 20/11/2026 (14 giorni) e contiene le storie #8, #12, #15, #124, #125, #126, #17, #18 e #16.
  - Da aggiungere alla Iteration 3 le azioni operative della retrospettiva S1 (A1 scomposizione/stima atomica, A2 sincronizzazione e prevenzione conflitti git, A3 code review obbligatoria).
  - Scomposizione e stima atomica delle storie selezionate durante il refinement/planning di S3, garantendo stime atomiche $\le 5$ punti e assegnatari univoci.
