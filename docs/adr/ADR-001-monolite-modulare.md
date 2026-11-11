# ADR-001: Monolite modulare

> **Versione 0.1 dell'11/11/2026** · Stato: **Proposto** (bozza da validare con il gruppo) · Fonti: slide ADD della docente (The modular monolith), [01-driver-architetturali.md](../architecture/01-driver-architetturali.md).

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

## Conseguenze

* Positive (**Fonte**, slide): una repository e una pipeline, deployment semplice, transazioni locali, debug diretto.
* Rischi da controllare (**Fonte**, slide): accoppiamento nascosto, proprietà condivisa dei dati, servizi troppo grandi, erosione dell'architettura. Mitigazioni e verifica automatica nell'[architecture backlog](../architecture/07-architecture-backlog.md).
* Un solo processo è un punto singolo di guasto per QS-07: accettabile con il fermo tollerato dal committente (C9), da rivedere con l'ambiente di deployment (AB-04).
* Modulo = confine di possibile separazione futura, ma la migrazione non è un obiettivo di questa baseline.
