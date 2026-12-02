# Diagrammi esportati

> **Attenzione: i file di questa cartella sono fotografie di una versione passata.** Fanno fede i diagrammi Mermaid dentro i documenti, che si aggiornano insieme al codice. Classificazione del 02/12/2026 ([#184](https://github.com/SAD-2026-UNINA-Projects/picus-G04-NotSoSAD/issues/184)).

## Architettura: baseline storica del 18/11/2026

Mostrano i **cinque moduli** della baseline. Mancano `communications` e `reporting`, entrati dopo.

| File | Cosa non vale più | Versione attuale |
| --- | --- | --- |
| `PICUS – Module view - 1 · Uses view.pdf` | Cinque moduli; `requests.api` senza consumatori; `shell` senza dipendenze | [03 §4](../architecture/03-module-view.md#4-uses-view) |
| `PICUS – Module view - 2 · requests.pdf`, `3 · providers.pdf`, `4 · identity.pdf`, `5 · catalog e organizations.pdf` | Le classi sono quelle del 18/11; la divisione in livelli vale ancora | [03 §2](../architecture/03-module-view.md#2-struttura-interna-di-un-modulo) e il codice |
| `PICUS – Module view - 6 · Regole e matrice.pdf` | Matrice a cinque moduli | [03 §3](../architecture/03-module-view.md#3-dependency-rules) e [§4](../architecture/03-module-view.md#4-uses-view) |
| `PICUS – Component-and-Connector view.pdf` | Classi e seed del 18/11, porta 8080. Non c'è il percorso della demo S3 | [04](../architecture/04-component-connector-view.md) |
| `PICUS — Deployment View.pdf` | Cinque moduli, sei seed, porta 8080/8081. La separazione tra demo e produzione vale ancora | [05](../architecture/05-deployment-view.md) |

Le differenze, con motivo ed evidenza, sono in [12-verifica-viste-s3.md](../architecture/12-verifica-viste-s3.md).

## Requisiti e processi: versione precedente al Refinement del 4/11/2026

| File | Versione attuale |
| --- | --- |
| `PICUS - Context Diagram v2.png` | [01-contesto-e-stakeholder.md](../requirements/01-contesto-e-stakeholder.md) |
| `PICUS - Diagrammi di processo e stato - *.png` | [02-processo-as-is-to-be.md](../requirements/02-processo-as-is-to-be.md) |
| `PICUS - Rendicontazione trimestrale (as-is e to-be) - *.png` | [02-processo-as-is-to-be.md](../requirements/02-processo-as-is-to-be.md) |

Non usarli in presentazione come stato attuale. Se servono per mostrare l'evoluzione, indicare la data.
