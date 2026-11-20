# Documentazione PICUS (GR-04)

Stato all'11 novembre 2026, dopo lo Sprint S1 (preparatorio, chiuso il 5/11). Versione 0.3 dei documenti.

## Come leggere i documenti

Ogni documento ha in testa versione, data, stato e fonti. Nel testo distinguiamo quattro livelli:

| Livello | Significato |
| --- | --- |
| **Fonte** | Detto dal committente (PDF e risposte) o dal docente (appunti della lezione) |
| **Concordato** | Confermato dal committente dopo una domanda del log |
| **Ipotesi** | Scelta provvisoria del team, in attesa di risposta. È scritta come "ipotesi di lavoro" |
| **Proposta** | Idea del team non presente nelle fonti (ad esempio QS-09, QS-02, i quattro stati della richiesta e l'MVP a 6 storie, decisioni del PO dell'11/11 da validare con il gruppo e il committente) |

Nessun dato è ancora **concordato**: le risposte alle domande aperte non sono arrivate. I documenti di `requirements/` descrivono requisiti e analisi. I documenti di `architecture/` e `adr/` descrivono la baseline di architettura (v0.1, bozza da validare con il gruppo): ciò che non viene dalle slide della docente è una **Proposta** del team.

## Requisiti (`requirements/`)

| File | Contenuto | Stato |
| --- | --- | --- |
| [01-contesto-e-stakeholder.md](requirements/01-contesto-e-stakeholder.md) | Contesto, stakeholder, confini del sistema | Aggiornato (v0.3) |
| [02-processo-as-is-to-be.md](requirements/02-processo-as-is-to-be.md) | Processo attuale e proposto | Aggiornato (v0.3) |
| [03-epic.md](requirements/03-epic.md) | 6 Epic | Aggiornato (v0.3) |
| [04-product-backlog.md](requirements/04-product-backlog.md) | 22 User Story | Aggiornato (v0.3) |
| [05-invest.md](requirements/05-invest.md) | Verifica INVEST | Aggiornato (v0.3) |
| [06-open-questions-log.md](requirements/06-open-questions-log.md) | Domande aperte e contraddizioni | Aggiornato (v0.3) |
| [07-mvp.md](requirements/07-mvp.md) | Proposta di MVP (6 storie, 25 punti) | Aggiornato (v0.3) |
| [08-matrice-tracciabilita.md](requirements/08-matrice-tracciabilita.md) | Matrice storie, QS, domande aperte, MVP | Aggiornato (v0.3) |

I diagrammi sono blocchi Mermaid dentro i documenti di `requirements/` (context diagram in 01, processi e stato della richiesta in 02). Il file Lucid e i PNG in `Diagrams/` sono alla versione precedente al Refinement del 4/11: fa fede il Mermaid.

## Ordine di lavoro dell’iterazione

Il [flusso operativo S2](reviews/S2-ordine-di-lavoro.md), proposta del 14/11/2026, collega le issue prioritarie, le dipendenze e le PR esistenti. Indica cosa può procedere in parallelo e da dove ripartono gli assegnatari.

## Altre cartelle

* [quality-scenarios/](quality-scenarios/README.md): catalogo degli scenari di qualità, un file per scenario (v0.3)
* [reviews/](reviews/README.md): review, retrospective, burndown
* [architecture/](architecture/README.md): baseline di architettura del primo round ADD (driver, iterazione ADD, module view, C&C view, deployment view, walkthrough e specifica del walking skeleton, architecture backlog), v0.1, bozza da validare con il gruppo
* [adr/](adr/README.md): cinque ADR iniziali, tutte nello stato Proposto (v0.1)
* [sviluppo/](sviluppo/README.md): guide per gli sviluppatori (ambiente e comandi, dove mettere il codice, walking skeleton; v0.1, bozza da validare con il gruppo)
* [ux/](ux/proposte-ux.md): proposte UX non ancora implementate (v0.1), da validare con il gruppo
