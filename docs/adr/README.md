# Architecture Decision Records

> **Versione 1.0 del 20/11/2026** · Stato: **Accettato** · Fonti: slide ADD della docente, [documenti di architettura](../architecture/README.md).

> **Validazione collegiale Sprint Review S2 (20/11/2026):** Tutte le decisioni architetturali della baseline (ADR-001…008) sono state formalmente validate e accettate all'unanimità dal team.

Ogni decisione architetturale importante è in un file `ADR-NNN-titolo.md` con contesto, decisione, alternative considerate e conseguenze. Stati possibili: Proposto, Accettato, Sostituito. Le decisioni della baseline sono state convalidate durante la Sprint Review S2.

| ADR | Titolo | Stato | Collegamenti |
| --- | --- | --- | --- |
| [ADR-001](ADR-001-monolite-modulare.md) | Monolite modulare | Accettato | [Module view](../architecture/03-module-view.md), [deployment view](../architecture/05-deployment-view.md) |
| [ADR-002](ADR-002-spring-mvc-thymeleaf.md) | Spring MVC con Thymeleaf | Accettato | [C&C view](../architecture/04-component-connector-view.md), QS-05 |
| [ADR-003](ADR-003-struttura-interna-dei-moduli.md) | Struttura interna dei moduli | Accettato | [Module view](../architecture/03-module-view.md) |
| [ADR-004](ADR-004-strategia-di-persistenza.md) | Strategia di persistenza | Accettato | [Architecture backlog](../architecture/07-architecture-backlog.md) (AB-06, chiusa l'11/11) |
| [ADR-005](ADR-005-approccio-di-autenticazione.md) | Approccio di autenticazione | Accettato | US-02, US-03, QS-01 |
| [ADR-006](ADR-006-notifiche-esito-in-requests.md) | Notifiche dell’esito possedute da requests | Accettato | US-11, AB-03/AB-13, QS-01, QS-03, QS-05 |

Per una nuova decisione: copiare la struttura di una ADR esistente, usare il numero successivo e aggiungere la riga all'indice.

## Decisione S2-11 su canali e tracciamento

| ADR | Titolo | Stato | Collegamenti |
| --- | --- | --- | --- |
| [ADR-007](ADR-007-comunicazione-e-tracciamento-lettura.md) | Comunicazione interna, canali esterni e prova di lettura | Accettato | S2-11/#40, US-12/US-14, QS-01/QS-03/QS-04/QS-09 |

ADR-006 è stata proposta con la [PR #71](https://github.com/SAD-2026-UNINA-Projects/picus-G04-NotSoSAD/pull/71) per le sole notifiche di esito US-11, integrata in main il 15/11, e accettata nella Sprint Review del 20/11. Il [completamento documentale S2-11](../architecture/10-persistenza-comunicazione-e-dati.md) collega ADR-004/ADR-007 ai quattro deliverable, alle OQ e alle verifiche ancora necessarie.

## Decisione S2-12 su stack e librerie

| ADR | Titolo | Stato | Collegamenti |
| --- | --- | --- | --- |
| [ADR-008](ADR-008-stack-tecnologico.md) | Stack tecnologico e librerie di base | Accettato | S2-12/#41, criteri e alternative, dipendenze del `pom.xml`, [strategia di test](../sviluppo/14-strategia-di-test.md) |

## Decisione US-24 sul modulo delle comunicazioni

| ADR | Titolo | Stato | Collegamenti |
| --- | --- | --- | --- |
| [ADR-009](ADR-009-modulo-communications-per-i-gruppi-di-destinatari.md) | Modulo communications per i gruppi di destinatari | Accettato | US-24/#16, estende ADR-001 e ADR-007, AB-13, OQ-12, [guida US-24](../sviluppo/17-us-24-gruppi-destinatari.md) |
| [ADR-010](ADR-010-struttura-del-modulo-communications.md) | Struttura unica del modulo communications | Accettato | EPIC-05/#28: US-12 (#124, #125, #126), US-13/#17, US-14/#18, US-24/#16; completa ADR-007 e ADR-009 |

## Decisione EPIC-06 sulla rendicontazione trimestrale

| ADR | Titolo | Stato | Collegamenti |
| --- | --- | --- | --- |
| [ADR-011](ADR-011-confine-reporting-e-ciclo-trimestrale.md) | Confine del modulo reporting e ciclo trimestrale | Accettato | EPIC-06/#29, [#143](https://github.com/SAD-2026-UNINA-Projects/picus-G04-NotSoSAD/issues/143), QS-04/QS-06/QS-07, AB-04/05/13 |

## Decisione #149 sul testo delle comunicazioni

| ADR | Titolo | Stato | Collegamenti |
| --- | --- | --- | --- |
| [ADR-012](ADR-012-testo-formattato-nelle-comunicazioni.md) | Testo formattato nelle comunicazioni del Banco | Accettato | [#149](https://github.com/SAD-2026-UNINA-Projects/picus-G04-NotSoSAD/issues/149), US-12/US-13/US-14, US-30/#192, QS-03/QS-05/QS-09; estende ADR-007 e ADR-010, aggiunge una libreria secondo ADR-008 |

## Decisione #157, #158, #176 sugli aspetti trasversali

| ADR | Titolo | Stato | Collegamenti |
| --- | --- | --- | --- |
| [ADR-013](ADR-013-aspetti-trasversali-sicurezza-e-persistenza.md) | Dove vivono gli aspetti trasversali: sicurezza HTTP, persistenza reale e dati demo | Proposto | [#157](https://github.com/SAD-2026-UNINA-Projects/picus-G04-NotSoSAD/issues/157), [#158](https://github.com/SAD-2026-UNINA-Projects/picus-G04-NotSoSAD/issues/158), [#176](https://github.com/SAD-2026-UNINA-Projects/picus-G04-NotSoSAD/issues/176), [#280](https://github.com/SAD-2026-UNINA-Projects/picus-G04-NotSoSAD/issues/280), #170; estende ADR-003, ADR-004 e ADR-005; TLS nel proxy come ADR-014 |

## Decisione AB-04 sull'ambiente di collaudo e produzione

| ADR | Titolo | Stato | Collegamenti |
| --- | --- | --- | --- |
| [ADR-014](ADR-014-ambiente-di-collaudo-e-produzione.md) | Ambiente di collaudo e produzione: immagine Docker, dominio e TLS nel reverse proxy | Proposto | AB-04, [#157](https://github.com/SAD-2026-UNINA-Projects/picus-G04-NotSoSAD/issues/157), [#158](https://github.com/SAD-2026-UNINA-Projects/picus-G04-NotSoSAD/issues/158), [#169](https://github.com/SAD-2026-UNINA-Projects/picus-G04-NotSoSAD/issues/169), QS-07; modifica ADR-013 §6 ([PR #248](https://github.com/SAD-2026-UNINA-Projects/picus-G04-NotSoSAD/pull/248)) |

## Stato delle approvazioni (verifica S3 del 02/12/2026, #184)

| ADR | Nel codice | Approvazione registrata |
| --- | --- | --- |
| 001…008 | Attuate. La produzione di ADR-004 (PostgreSQL, migrazioni) e l'HTTPS di ADR-005 non sono realizzati | Sprint Review S2 del 20/11/2026 |
| 009, 010, 011 | Attuate. La sola deviazione trovata, `shell` verso `reporting.api`, è stata rimossa con [#211](https://github.com/SAD-2026-UNINA-Projects/picus-G04-NotSoSAD/issues/211) | 02/12/2026, [decisione del gruppo nella PR #210](https://github.com/SAD-2026-UNINA-Projects/picus-G04-NotSoSAD/pull/210#issuecomment-7345821617) |
| 012 | Attuata | Un revisore, con la PR #207 del 01/12/2026. Conferma collegiale da registrare |

Le risposte del committente (OQ-06, OQ-14, OQ-15, OQ-16) non si chiudono con un'approvazione del gruppo. Dettagli in [12-verifica-viste-s3.md](../architecture/12-verifica-viste-s3.md).
