# Documentazione PICUS (GR-04)

Stato al 3 novembre 2026, Sprint S1 (preparatorio).

## Come leggere i documenti

Ogni documento ha in testa versione, data, stato e fonti. Nel testo distinguiamo quattro livelli:

| Livello | Significato |
| --- | --- |
| **Fonte** | Detto dal committente (PDF e risposte) o dal docente (appunti della lezione) |
| **Concordato** | Confermato dal committente dopo una domanda del log |
| **Ipotesi** | Scelta provvisoria del team, in attesa di risposta. È scritta come "ipotesi di lavoro" |
| **Proposta** | Idea del team non presente nelle fonti (ad esempio QS-09, QS-02 e gli stati della richiesta in US-11) |

Nessun dato è ancora **concordato**: le risposte alle domande aperte non sono arrivate. I documenti descrivono solo requisiti e analisi, non scelte architetturali.

## Requisiti (`requirements/`)

| File | Contenuto | Stato |
| --- | --- | --- |
| [01-contesto-e-stakeholder.md](requirements/01-contesto-e-stakeholder.md) | Contesto, stakeholder, confini del sistema | Corretto |
| [02-processo-as-is-to-be.md](requirements/02-processo-as-is-to-be.md) | Processo attuale e proposto | Corretto |
| [03-epic.md](requirements/03-epic.md) | 6 Epic | Corretto |
| [04-product-backlog.md](requirements/04-product-backlog.md) | 22 User Story | Corretto |
| [05-invest.md](requirements/05-invest.md) | Verifica INVEST | Corretto |
| [06-open-questions-log.md](requirements/06-open-questions-log.md) | Domande aperte e contraddizioni | Aggiornato |
| [07-mvp.md](requirements/07-mvp.md) | Proposta di MVP (6 storie, 25 punti) | Corretto |
| [08-matrice-tracciabilita.md](requirements/08-matrice-tracciabilita.md) | Matrice storie, QS, domande aperte, MVP | Nuovo |

I diagrammi sono blocchi Mermaid dentro i documenti di `requirements/` (context diagram in 01, processi e stato della richiesta in 02). Il file Lucid e i PNG in `Diagrams/` sono alla versione precedente al Refinement del 4/11: fa fede il Mermaid.

## Altre cartelle

* [quality-scenarios/](quality-scenarios/README.md): catalogo degli scenari di qualità, un file per scenario (corretto)
* [reviews/](reviews/README.md): review, retrospective, burndown
* [architecture/](architecture/README.md) e [adr/](adr/README.md): vuote in S1
