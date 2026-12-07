# Architettura

> **Versione 0.1 dell'11/11/2026** · Stato: **bozza da validare con il gruppo** · Fonti: slide ADD della docente "Designing the PICUS Architecture", documenti di [requisiti](../requirements/README.md) e [scenari di qualità](../quality-scenarios/README.md).

Architettura di PICUS: monolite modulare Spring Boot. La baseline del primo round ADD aveva cinque moduli (`identity`, `organizations`, `catalog`, `requests`, `providers`) ed era progettata per l'MVP di 6 storie; dopo l'MVP sono entrati `communications` (US-24) e `reporting` (US-21). Il kernel `shared.domain` e il guscio `shell` non sono moduli di dominio. Tutto ciò che non viene dalle slide o dai requisiti è una **Proposta** del team, salvo le decisioni accettate negli [ADR](../adr/README.md).

## Indice

| File | Contenuto |
| --- | --- |
| [01-driver-architetturali.md](01-driver-architetturali.md) | Input del round, driver e concern, ASR, utility tree, scenari scelti |
| [02-iterazione-add.md](02-iterazione-add.md) | I sette passi ADD compilati per questo round |
| [03-module-view.md](03-module-view.md) | Moduli, responsabilità, struttura interna, dependency rules, uses view |
| [04-component-connector-view.md](04-component-connector-view.md) | Componenti e connettori a runtime, sequenza "OPT invia una richiesta" e percorso della demo S3 (sollecito, lettura, scheda, riepilogo) |
| [05-deployment-view.md](05-deployment-view.md) | Nodi, artefatti e percorsi di comunicazione: demo reale e produzione prevista |
| [06-walkthrough-mvp-e-walking-skeleton.md](06-walkthrough-mvp-e-walking-skeleton.md) | Walkthrough del flusso MVP, analisi di QS-01 e QS-03, specifica del walking skeleton |
| [07-architecture-backlog.md](07-architecture-backlog.md) | Rischi e decisioni aperte |
| [08-percorso-baseline.md](08-percorso-baseline.md) | Percorso proposto per stabilire la baseline di architettura |
| [09-api-dei-moduli.md](09-api-dei-moduli.md) | Interfacce API dei moduli, tipi scambiati, chi usa cosa, stato dei contratti |
| [10-persistenza-comunicazione-e-dati.md](10-persistenza-comunicazione-e-dati.md) | S2-11: quattro deliverable, proprietà/privacy dei dati, OQ e verifiche (ADR-004, ADR-007) |
| [11-spike-persistenza.md](11-spike-persistenza.md) | S2-14: esiti dello spike di persistenza su H2 e PostgreSQL |
| [12-verifica-viste-s3.md](12-verifica-viste-s3.md) | Verifica S3 delle tre viste: baseline, implementazione, motivo ed evidenza (#184) |
| [13-protezione-dati.md](13-protezione-dati.md) | Ruoli privacy (Opzione A confermata dal PO), basi giuridiche art. 6, registro art. 30, data breach e decisione motivata DPIA con focus PostgreSQL (#171) |
| [../Diagrams/](../Diagrams/README.md) | Diagrammi esportati, con l'indicazione di quali sono storici |
| [../adr/](../adr/README.md) | Dodici ADR, tutte accettate (001…008 il 20/11/2026, 012 il 01/12, 009…011 il 02/12) |

## Definition of Done della baseline (slide)

**Aggiornamento del 01/12/2026:** la tabella sotto fotografa l'11/11/2026. Da allora il flusso MVP è stato implementato (`WalkingMvpFlowTests`) e gli ADR-001…008 sono stati accettati il 20/11/2026.

Stato all'11/11/2026, verificato sui documenti di questa cartella. Il walking skeleton **non è ancora implementato**: esiste solo la specifica.

| Criterio (slide) | Stato | Dove |
| --- | --- | --- |
| Le tre viste sono coerenti tra loro | Fatto (bozza). Stessi cinque moduli, stessi nomi di package e classi nelle tre viste | [03](03-module-view.md), [04](04-component-connector-view.md), [05](05-deployment-view.md) |
| Ogni modulo ha responsabilità esplicite e dipendenze controllate | Fatto (bozza). Tabella dei moduli, API esposte, cinque dependency rules | [03](03-module-view.md) |
| Le ADR spiegano le scelte principali e i compromessi | Fatto (bozza). Cinque ADR in stato Proposto, da validare | [adr/](../adr/README.md) |
| Il walking skeleton attraversa web, application, domain e persistence | **Non fatto.** Specificato (classi, pagine, criterio di completamento), non implementato: spetta agli sviluppatori | [06](06-walkthrough-mvp-e-walking-skeleton.md) |
| Uno scenario funzionale e almeno due scenari di qualità sono analizzati | Fatto a tavolino. Flusso MVP, QS-01 e QS-03. Nessuna verifica su software in esecuzione | [06](06-walkthrough-mvp-e-walking-skeleton.md) |
| Le decisioni irrisolte sono nell'architecture backlog | Fatto (bozza) | [07](07-architecture-backlog.md) |

Deliverable delle slide: architectural drivers (01), module view (03), C&C view (04), deployment view (05), ADR set (adr/), architecture backlog (07). Il deliverable "Walking skeleton, executable end-to-end path" resta da consegnare.

Prima di considerare la baseline chiusa: validazione di tutte le **Proposte** con il gruppo (rating dell'utility tree, scelta di QS-01 e QS-03, assegnazione delle storie ai moduli, nomi delle API e delle classi, ADR) e implementazione dello skeleton.
