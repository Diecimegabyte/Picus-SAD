# ADR-001: Monolite modulare

> **Versione 1.0 del 20/11/2026** · Stato: **Accettato** · Fonti: slide ADD della docente (The modular monolith), [01-driver-architetturali.md](../architecture/01-driver-architetturali.md). Validata e accettata all'unanimità nella Sprint Review S2 del 20/11/2026 ([verbale](../reviews/S2-registro-review.md)).

> **Allineamento S2-07 del 18/11/2026:** distinti gli scenari selezionati per il round dai driver futuri e rimossi i riferimenti alle soglie obsolete di QS-07. Revisione collegiale completata con accettazione formale nella Review S2.

> **Verifica S3 del 02/12/2026 (#184):** la decisione regge con sette moduli invece dei cinque iniziali. `communications` (US-24) e `reporting` (US-21) sono entrati nello stesso `picus.jar`, senza nuovi nodi né cicli. Il testo sotto descrive i cinque moduli della baseline.

## Contesto

PICUS parte con iterazioni di due settimane, un team con esperienza limitata e requisiti ancora aperti (**Fonte**: driver delle slide). Il vincolo di partenza è un server monolitico. Il progetto descrive anche una possibile migrazione successiva a microservizi (README di root). Servono confini interni netti per tenere sotto controllo l'evoluzione.

## Decisione

**Proposta.** PICUS è un monolite modulare: un'unica unità di build e deployment (`picus.jar`), organizzata in cinque moduli con confini espliciti: `identity`, `organizations`, `catalog`, `requests`, `providers`. Monolite (deployment), organizzazione modulare (confini), architettura a strati (dipendenze, vedi [ADR-003](ADR-003-struttura-interna-dei-moduli.md)) e MVC ([ADR-002](ADR-002-spring-mvc-thymeleaf.md)) sono quattro concetti distinti e si combinano.

## Alternative considerate

| Alternativa | Perché non è stata scelta |
| --- | --- |
| Monolite non modulare (strati senza moduli) | Con requisiti in evoluzione (C7, C8, OQ-04) l'accoppiamento crescerebbe senza confini da difendere |
| Microservizi fin dall'inizio | Più pipeline, rete tra servizi, transazioni distribuite e osservabilità: troppo per iterazioni di due settimane e per l'esperienza del team |
| Monolite modulare con migrazione futura | È la scelta: i moduli con API esplicite sono i punti dove si potrebbe tagliare in seguito, senza impegnarsi ora |

## Condizioni e candidato ipotetico per l'estrazione futura

**Proposta.** Il futuro sottosistema di **reporting e rendicontazione trimestrale**, previsto tra i [moduli rimandati](../architecture/03-module-view.md), è un candidato ipotetico all'estrazione in un servizio con deployment autonomo. Comprende la raccolta delle schede e dei dati di Sezione 1 e la produzione del riepilogo per il Banco (US-15, US-21, US-17). Non è uno dei cinque moduli della baseline e non ne viene pianificata ora l'estrazione.

Il reporting avviene una volta a trimestre e dispone di una settimana per preparazione e consegna (**fonte: indicazione di Suman nella conversazione di lavoro del 14/11/2026; da confermare con il committente**). Questa finestra permette di valutare elaborazioni pianificate o in background all'interno del monolite. La periodicità, da sola, non giustifica un servizio separato e non esclude picchi di invio vicino alla scadenza, da verificare con [QS-06](../quality-scenarios/QS-06-carico-trimestrale.md).

L'estrazione sarà valutata se misure sul sistema mostreranno che il carico della rendicontazione rallenta le funzioni operative o mette a rischio la consegna nella settimana disponibile, e le ottimizzazioni di query, pianificazione ed elaborazione in background nel monolite risulteranno insufficienti. Un'ulteriore motivazione potrebbe essere una necessità concreta di risorse o rilasci indipendenti, con benefici superiori ai costi operativi aggiunti.

Prima dell'estrazione dovranno essere disponibili:

* confini funzionali stabili e API esplicite, senza accessi diretti alle tabelle o ai repository degli altri moduli;
* proprietà dei dati definita e una strategia esplicita per trasferimento, sincronizzazione e consistenza dei dati necessari al reporting;
* controlli di accesso che preservino l'isolamento tra OPT e la protezione delle schede degli operatori (QS-01 e QS-04);
* capacità del team di gestire deployment, monitoraggio, guasti di rete e ripristino del servizio separato.

## Collegamento agli scenari di qualità significativi

La scelta del monolite modulare contribuisce ai seguenti scenari, ma il loro soddisfacimento richiede anche le regole applicative e le verifiche previste nei singoli QS. La selezione S2-07 comprende QS-01, QS-03, QS-05 e QS-08, con motivazioni e ADR nella [tabella dei driver (§5)](../architecture/01-driver-architetturali.md#5-scenari-architetturalmente-significativi-s2-07). QS-05 condiziona soprattutto l'interfaccia (ADR-002). QS-06 e QS-07, riportati qui per i compromessi del deployment e la possibile estrazione futura, non ampliano la selezione del round.

| Scenario | Contributo della decisione e limiti | Verifica prevista |
| --- | --- | --- |
| [QS-01 — Isolamento dei dati tra OPT](../quality-scenarios/QS-01-isolamento-dati.md) | Le API esplicite e il divieto di accesso agli interni degli altri moduli rendono controllabili i percorsi di accesso ai dati. I confini tra moduli non isolano automaticamente le OPT: servono autorizzazioni e filtri per organizzazione, come nell'[ADR-005](ADR-005-approccio-di-autenticazione.md). | Test di accesso con utenti di OPT diverse: zero accessi inter-OPT riusciti. |
| [QS-03 — Assenza di dati identificativi degli assistiti](../quality-scenarios/QS-03-assenza-dati-assistiti.md) | Il modulo `requests` concentra il modello senza campi identificativi e la regola di dominio sul testo libero. La proprietà del modello entro il modulo aiuta a mantenere queste regole; il deployment monolitico non garantisce da solo la privacy. | Ispezione del modello e test dei codici fiscali validi, come nel [walkthrough](../architecture/06-walkthrough-mvp-e-walking-skeleton.md). |
| [QS-06 — Carico alla scadenza trimestrale](../quality-scenarios/QS-06-carico-trimestrale.md) | Il deployment unico mantiene semplice la gestione iniziale, ma reporting e funzioni operative condividono le risorse. Eventuali interferenze misurate sono un motivo per rivalutare la separazione del reporting. | Prova di carico prevista dal QS: 100 utenti contemporanei, P95 del salvataggio < 2 s ed errori server < 0,1%; verificare anche l'impatto sulle altre funzioni. Le soglie sono ipotesi del team. |
| [QS-07 — Disponibilità](../quality-scenarios/QS-07-disponibilita.md) | Un solo artefatto semplifica rilascio e ripristino, ma un guasto al processo può interrompere tutte le funzioni. Il compromesso è coerente con il fermo occasionale tollerato dal committente (C9); non dimostra il rispetto della misura del QS-07. | Monitoraggio e prova di ripristino nell'ambiente da definire (AB-04): fermo non pianificato risolto entro alcune ore, nessun fermo pianificato nella finestra trimestrale e nessuna perdita di dati confermati, come nel QS-07. La verifica della persistenza richiede un database persistente: H2 in memoria non conserva i dati al riavvio. Percentuali e tempi precisi restano aperti in OQ-20; le precedenti soglie 99,5% / 15 minuti sono state rimosse dal QS. Resta l'eccezione del fermo di un paio di giorni riportata in C9. |
| [QS-08 — Catalogo senza sviluppatori](../quality-scenarios/QS-08-catalogo-misure.md) | Il modulo `catalog` concentra la gestione delle misure dietro un'API stabile. L'aggiornamento senza deployment dipende dal catalogo conservato nel database, deciso nell'[ADR-004](ADR-004-strategia-di-persistenza.md), non dalla sola modularità. | Aggiunta di una misura senza modifiche al codice, riavvii o deployment; completamento < 3 minuti come ipotesi del team. |

## Conseguenze

* Positive (**Fonte**, slide): una repository e una pipeline, deployment semplice, transazioni locali, debug diretto.
* Rischi da controllare (**Fonte**, slide): accoppiamento nascosto, proprietà condivisa dei dati, servizi troppo grandi, erosione dell'architettura. Mitigazioni e verifica automatica nell'[architecture backlog](../architecture/07-architecture-backlog.md).
* Un solo processo è un punto singolo di guasto per QS-07: accettabile con il fermo tollerato dal committente (C9), da rivedere con l'ambiente di deployment (AB-04).
* Modulo = confine di possibile separazione futura, ma la migrazione non è un obiettivo di questa baseline.
