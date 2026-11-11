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
| [../adr/](../adr/README.md) | Cinque ADR iniziali (Proposte) |
