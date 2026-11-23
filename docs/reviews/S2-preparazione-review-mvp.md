# S2 — Preparazione della review del flusso MVP

**Bozza del 14/11/2026**, a supporto delle issue #46 e #70. Questo file prepara contenuti e demo; non è il verbale di una riunione svolta. Data della review, partecipanti, feedback e approvazioni vanno registrati dopo conferma del gruppo.

## Valore e perimetro da mostrare

Obiettivo proposto: un'OPT invia una richiesta, il Banco la lavora scegliendo manualmente erogatori compatibili e l'OPT conosce l'esito senza vedere i tentativi interni. Due OPT consentono di dimostrare l'isolamento. Account e dati di erogazione sono fittizi e predisposti.

| Storia / attività | Evidenza preparata nel ramo di sviluppo | Cosa resta |
| --- | --- | --- |
| US-02, accesso | Baseline a database già su main; riuso di BCrypt, CSRF e sicurezza esistente | Avvio e account verificati nella prova pulita del 15/11; ripetere sulla versione integrata |
| US-03, isolamento | PR #66/#67, matrice dei ruoli e HTTP tra due OPT | Review della matrice; integrazione in main fatta il 15/11 |
| US-07, invio | Pratica con organizzazione corrente, misura demo e persistenza | Review e criteri completi della storia |
| US-23, lavorazione | Elenco ordinato e presa in carico | Presa FIFO ora implementata e provata sui due database; integrata in main il 15/11; restano review del gruppo e criterio facoltativo sulle pratiche ferme |
| US-09, proposte | PR #68/#69: UUID e storico, A rifiuta → B accetta, erogatori per misura, risposte obsolete respinte | Validazione del perimetro MVP rispetto ai criteri completi; risposte registrate dal Banco |
| US-11, esito | Notifica interna atomica, area OPT, nuove/vista per account, isolamento | Review di ADR-006, canale K9, stati e ipotesi OQ-11 |
| #45, prova end-to-end | Due percorsi automatici con login reale e controlli di isolamento | Prova browser completata il 15/11; integrate il 15/11 con #75; restano presentazione al gruppo e review delle prove FIFO |

Le PR #66 → #67 → #68 → #69 → #71 → #74 → #75 sono integrate in main il 15/11, con la #76 (evidenze #45) tramite #75; #65 (issue #38) è una PR architetturale distinta, integrata lo stesso giorno. La demo va ripetuta sulla versione integrata prima della presentazione al gruppo.
Il flusso end-to-end è stato eseguito il 15/11 su ambiente pulito e riproducibile, senza bug osservati in quella sessione. Il 18/11 è emerso un bug sull'instradamento delle proposte tra OPT (i candidati non derivavano dalle dichiarazioni US-05), corretto con la PR #120: la demo va quindi ripetuta su `main` aggiornato.
Il flusso MVP è stato presentato in conferenza con la prof, tutto ok.

## Demo e verifiche

Il [copione riproducibile](../sviluppo/10-verifica-end-to-end-mvp.md) descrive avvio, sessioni Alpha/Beta/Banco, accettazione, rifiuto definitivo e tentativo di accesso estraneo. La [prova tecnica del 15/11](S2-evidenze-demo-2026-11-15.md) registra ambiente pulito, versione, azioni, esiti, immagini e limiti. Ripeterla sul ramo integrato prima della presentazione al gruppo.

I test automatici verificano il flusso attraverso MockMvc/database, inclusi rollback e concorrenza. Numeri della verifica, comando e limiti sono nella stessa guida. Non sono prove di carico o di usabilità in browser.

La suite automatica ha riscontrato 437 test verdi al 15/11 (462 su `main` dopo la PR #120), inclusi WalkingMvpFlowTests, RequestFlowTests, OutcomeNotificationFlowTests.
Sono rispettate le dependency rules ArchUnit.

## Decisioni e feedback da raccogliere

- Confermare il perimetro MVP di US-09 rispetto alle risposte dirette degli erogatori e ai criteri completi dell'issue #13.
- Validare stati di US-11, canale interno K9, motivazione OQ-11 e consultazione personale; distinguere lo stato «vista» dalla prova di lettura US-14/QS-09.
- Rivedere ADR-006 e proprietà dei dati coerentemente con i cinque moduli, ADR-001/issue #38 e il lavoro sui confini dell'issue #39.
- Rivedere il vincolo FIFO e le prove concorrenti H2/PostgreSQL della modifica US-23, conservando il perimetro del monitoraggio facoltativo.
- Confermare la prossima priorità dal MVP corrente: #6, #11, #7, #3, #12, verificandone prerequisiti e domande aperte come indicato in #70. Non sono nuove stime o scadenze.

## Burndown e consuntivo

Il burndown S2 proviene dal workflow e dal branch [burndown](https://github.com/SAD-2026-UNINA-Projects/picus-G04-NotSoSAD/tree/burndown), secondo le istruzioni nel [README](README.md). Non è stato rigenerato o interpretato in questa attività; non si inseriscono punti, chiusure o date presunte.

Prima della presentazione verificare il periodo dello Sprint e la disponibilità dell'output S2, poi annotare andamento, cambi di scope e issue senza stima usando i dati effettivi. Se il workflow non produce dati, registrare il motivo senza inventare un grafico.

## Registro da completare dopo la prova e la review

utilizzo esclusivo di dati fittizi;

registrazione video dimostrativa condivisa con il gruppo lasciando evidenziata la sola validazione formale delle ADR Proposto → Accettato da parte del team durante la review.

- Data e partecipanti: da registrare.
- Branch/commit della prova tecnica: `feature/us-23-presa-in-carico-fifo`, `bda1890b3e93410f5e651a0ef22cfd762471ce22`, il 15/11/2026. Versione presentata al gruppo: da registrare.
- Prova browser preparatoria: riuscita; [evidenze e limiti osservati](S2-evidenze-demo-2026-11-15.md). Review collettiva ancora da svolgere.
- Feedback del PO/gruppo e decisioni accettate o rinviate: da registrare.
- Link al burndown finale e lettura dell'andamento: da registrare.
- Aggiornamenti effettivi a backlog/Project e responsabili delle azioni: da registrare.

Le checklist di #45/#46/#70 rimangono aperte finché le rispettive attività non sono state svolte. La bozza non sostituisce la presentazione o il verbale finale.
