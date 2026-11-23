# ADR-003: Struttura interna dei moduli

> **Versione 1.0 del 20/11/2026** · Stato: **Accettato** · Fonti: slide ADD della docente (Internal organization of a module, Dependency rules), [03-module-view.md](../architecture/03-module-view.md). Validata e accettata all'unanimità nella Sprint Review S2 del 20/11/2026 ([verbale](../reviews/S2-registro-review.md)).

## Contesto

Con cinque moduli e requisiti in evoluzione servono regole uniformi su dove sta il codice e chi può dipendere da chi. Le slide propongono una struttura interna con cinque package e cinque dependency rules (**Fonte**).

## Decisione

**Proposta.** Ogni modulo ha il package radice `picus.<modulo>` e i sotto-package `web`, `application`, `domain`, `infrastructure`, `api`:

* `web`: controller Spring MVC e modelli per l'interfaccia, senza regole di business e senza accesso ai repository;
* `application`: casi d'uso, confini transazionali, integrazione di dominio, repository e API di altri moduli. Implementa le interfacce di `api`;
* `domain`: entità, value object, enumerazioni, regole e interfacce di repository, indipendente da Spring MVC e dalla persistenza;
* `infrastructure`: adattatori tecnici, tra cui l'implementazione JPA dei repository;
* `api`: i contratti esposti agli altri moduli.

Dependency rules: i componenti `web` invocano gli application service, mai i repository; gli application service dipendono da astrazioni del dominio; l'infrastructure implementa i contratti di repository del dominio; gli altri moduli dipendono solo dall'API; un modulo non accede a entità, tabelle o repository interni di un altro.

## Alternative considerate

| Alternativa | Perché non è stata scelta |
| --- | --- |
| Package per livello tecnico a livello globale (tutti i controller insieme, tutti i servizi insieme) | Non rende visibili i confini di dominio e favorisce l'accoppiamento tra aree |
| Package per modulo senza sotto-struttura | Le responsabilità si mescolano e le dependency rules non sono verificabili |
| Architettura esagonale completa (porte e adattatori ovunque) | Più cerimonia di quanta serva a questo MVP. La struttura scelta ne mantiene l'idea essenziale (dominio indipendente, adattatori per la tecnologia) |

## Conseguenze

* Le responsabilità sono esplicite e i moduli sostituibili o separabili, in linea con [ADR-001](ADR-001-monolite-modulare.md).
* Più classi e interfacce da scrivere per i casi semplici. Accettato per l'MVP.
* Le regole non sono imposte dal compilatore: serve revisione del codice e, appena possibile, un test di architettura (AB-07 nell'[architecture backlog](../architecture/07-architecture-backlog.md)).
* Spring Boot collega application service e implementazione del repository con la dependency injection, senza una dipendenza diretta `application` verso `infrastructure` (**Fonte**, slide).
