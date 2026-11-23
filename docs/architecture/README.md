# Architettura

> **Versione 0.1 dell'11/11/2026** · Stato: **bozza da validare con il gruppo** · Fonti: slide ADD della docente "Designing the PICUS Architecture", documenti di [requisiti](../requirements/README.md) e [scenari di qualità](../quality-scenarios/README.md).

Baseline di architettura del primo round ADD: monolite modulare Spring Boot con cinque moduli (`identity`, `organizations`, `catalog`, `requests`, `providers`), progettato per l'MVP di 6 storie. Tutto ciò che non viene dalle slide o dai requisiti è una **Proposta** del team, da validare.

## Indice

| File | Contenuto |
| --- | --- |
| [01-driver-architetturali.md](01-driver-architetturali.md) | Input del round, driver e concern, ASR, utility tree, scenari scelti |
| [02-iterazione-add.md](02-iterazione-add.md) | I sette passi ADD compilati per questo round |
| [03-module-view.md](03-module-view.md) | Moduli, responsabilità, struttura interna, dependency rules, uses view |
| [04-component-connector-view.md](04-component-connector-view.md) | Componenti e connettori a runtime, sequenza "OPT invia una richiesta" |
| [05-deployment-view.md](05-deployment-view.md) | Nodi, artefatti e percorsi di comunicazione |
| [06-walkthrough-mvp-e-walking-skeleton.md](06-walkthrough-mvp-e-walking-skeleton.md) | Walkthrough del flusso MVP, analisi di QS-01 e QS-03, specifica del walking skeleton |
| [07-architecture-backlog.md](07-architecture-backlog.md) | Rischi e decisioni aperte |
| [09-api-dei-moduli.md](09-api-dei-moduli.md) | Interfacce API dei moduli (i cinque della baseline e `communications` di US-24), tipi scambiati, chi usa cosa, stato dei contratti |
| [10-persistenza-comunicazione-e-dati.md](10-persistenza-comunicazione-e-dati.md) | S2-11: quattro deliverable, proprietà/privacy dei dati, OQ e verifiche; ADR-004/ADR-007 proposte |
| [../adr/](../adr/README.md) | Cinque ADR iniziali (Proposte) |

## Definition of Done della baseline (slide)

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
