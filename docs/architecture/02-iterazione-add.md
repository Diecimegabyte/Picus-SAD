# Round ADD: baseline e primo walking skeleton

> **Versione 0.1 dell'11/11/2026** · Stato: **bozza da validare con il gruppo** · Fonti: slide ADD della docente, [01-driver-architetturali.md](01-driver-architetturali.md), [07-mvp.md](../requirements/07-mvp.md).

Questo documento compila i sette passi del ciclo ADD (slide "The ADD design cycle") per un solo round, con una sola design iteration. Il round si colloca all'inizio dello Sprint S2 (**Proposta**, la sequenza degli Sprint è da confermare in Sprint Planning). Il risultato è provvisorio: l'architettura si raffina a ogni iterazione di costruzione (**Fonte**, slide).

| Passo ADD | Dove è compilato |
| --- | --- |
| 1 Review inputs | sezione 1 |
| 2 Set the goal | sezione 2 |
| 3 Select elements | sezione 3 |
| 4 Choose concepts | sezione 4 |
| 5 Define elements | sezione 5 |
| 6 Sketch and record | sezione 6 |
| 7 Analyse | sezione 7 |

## 1. Review inputs

Input del round, nel dettaglio in [01-driver-architetturali.md](01-driver-architetturali.md): design purpose (baseline e primo walking skeleton), primary functions (le 6 storie dell'MVP), quality scenarios (QS-01, QS-03, QS-05, QS-07, QS-08), constraints (Spring Boot, Spring MVC e monolite dalle slide; Maven e Java 21 dallo stato della repo, V-02, motivati in [ADR-008](../adr/ADR-008-stack-tecnologico.md)) e concerns (esperienza del team, tempo, requisiti aperti). Driver scelti per questa iterazione: i due ASR di sicurezza e privacy (QS-01, QS-03), il ciclo di vita con stati espliciti e la modificabilità dei moduli.

## 2. Set the goal

**Fonte** (slide): definire abbastanza architettura per implementare e dimostrare un flusso end-to-end utile. Per PICUS: rendere possibile il flusso "l'OPT invia, il Banco prende in carico e sceglie un erogatore, l'OPT vede l'esito" con i confini di modulo, le viste e le decisioni principali, e specificare un walking skeleton stretto.

## 3. Select elements to refine

Il sistema è ancora un blocco unico (greenfield), quindi l'elemento da raffinare è **l'intero sistema PICUS**, da scomporre in moduli. Dentro il sistema, il modulo `requests` è quello su cui si scende al livello di struttura interna, perché possiede il ciclo di vita della richiesta ed è l'oggetto del walking skeleton. Gli altri moduli sono definiti solo per responsabilità e per l'API che espongono.

## 4. Choose design concepts

Per ogni driver si è scelto un concetto tra quelli candidati dalle slide. Le alternative sono nelle ADR. La motivazione è una **Proposta**; i concetti sono quelli indicati come esempi nelle slide.

| Driver o concern | Concetto scelto | Motivazione | ADR |
| --- | --- | --- | --- |
| Iterazioni da due settimane, esperienza limitata del team | Monolite modulare: un'unica unità di deployment con confini interni espliciti | Una repository, una pipeline, transazioni locali, debug semplice. Rischi da controllare: accoppiamento nascosto, dati condivisi, servizi troppo grandi, erosione | [ADR-001](../adr/ADR-001-monolite-modulare.md) |
| Interfaccia semplice da rilasciare | Spring MVC con Thymeleaf (UI renderizzata sul server) | Un frontend separato aggiungerebbe decisioni su API, autenticazione e deployment | [ADR-002](../adr/ADR-002-spring-mvc-thymeleaf.md) |
| Requisiti in evoluzione | Struttura interna `web`, `application`, `domain`, `infrastructure`, `api` con regole di dipendenza | Separa le responsabilità e limita l'effetto delle modifiche. Layering e MVC si combinano | [ADR-003](../adr/ADR-003-struttura-interna-dei-moduli.md) |
| Richieste con stati espliciti | Persistenza relazionale con Spring Data JPA | Dati strutturati, transazioni locali, catalogo e stati nei dati. DBMS specifico rimandato | [ADR-004](../adr/ADR-004-strategia-di-persistenza.md) |
| Ruoli, isolamento dei dati (QS-01) | Autenticazione con Spring Security e controllo degli accessi basato sui ruoli, più filtro per organizzazione nel livello application | Sfrutta il framework scelto. Il filtro per organizzazione resta codice nostro | [ADR-005](../adr/ADR-005-approccio-di-autenticazione.md) |
| Nessun dato identificativo (QS-03) | Tattica di minimizzazione: modello dati senza campi identificativi e regola di dominio sul testo libero | Il controllo più affidabile è non avere il dato | vedi [06-walkthrough-mvp-e-walking-skeleton.md](06-walkthrough-mvp-e-walking-skeleton.md) |

## 5. Instantiate architectural elements and define interfaces

Elementi definiti in questo round:

* cinque moduli (`identity`, `organizations`, `catalog`, `requests`, `providers`) con responsabilità, storie coperte e API esposta ([03-module-view.md](03-module-view.md));
* la struttura interna dei moduli e le cinque regole di dipendenza, con `requests` descritto fino alle classi di esempio ([03-module-view.md](03-module-view.md));
* i componenti a runtime e i connettori ([04-component-connector-view.md](04-component-connector-view.md));
* i nodi e gli artefatti di deployment ([05-deployment-view.md](05-deployment-view.md)).

Interfacce: ogni modulo espone una API in `picus.<modulo>.api`. Nel flusso dell'MVP solo `requests` usa le API degli altri moduli (**Fonte**, slide, vista "after first MVP flow").

## 6. Sketch views and record design decisions

Gli schizzi sono le tre viste: [module view](03-module-view.md), [component-and-connector view](04-component-connector-view.md), [deployment view](05-deployment-view.md). Le decisioni sono nelle cinque ADR in [../adr/](../adr/README.md). Le questioni aperte sono in [07-architecture-backlog.md](07-architecture-backlog.md).

## 7. Analyse the current design

L'analisi è in [06-walkthrough-mvp-e-walking-skeleton.md](06-walkthrough-mvp-e-walking-skeleton.md): walkthrough del flusso dell'MVP sugli elementi, analisi di QS-01 e QS-03, specifica del walking skeleton. L'analisi è a tavolino, perché non esiste ancora software eseguibile: la verifica reale arriva con lo skeleton e con i test degli scenari.

Esito del round: i driver scelti sono coperti dagli elementi definiti, con i rischi residui nell'architecture backlog. Una seconda iterazione ADD sarà necessaria quando entreranno le storie rimandate (comunicazioni, scheda trimestrale) o quando arriveranno le risposte su OQ-04, OQ-17 e OQ-19.
