# Retrospettiva di S1 — traccia per la sessione

> **Preparata il 18/11/2026 · Stato: Completata** Task: [S2-03 #32](https://github.com/SAD-2026-UNINA-Projects/picus-G04-NotSoSAD/issues/32).

## Obiettivo e perimetro

Ispezionare il modo di lavorare in S1 (19 ottobre–5 novembre) e scegliere al massimo **due o tre azioni concrete**, ciascuna con un responsabile. La Sprint Review del 5 novembre riguarda il prodotto; non sostituisce questa retrospettiva. La sessione è facilitata dallo Scrum Master e richiede la partecipazione di tutto il team, come previsto dalla #32.

La retrospettiva arriva a fine S2 (6–19 novembre): registrare la data reale, senza retrodatare la sessione né attribuire alle sue azioni risultati già ottenuti. Se un'azione non è più realizzabile in S2, documentare la ripianificazione concordata; il criterio della #32 sull'inserimento nel backlog S2 non diventa soddisfatto automaticamente spostandola a S3.

## Evidenze da leggere prima

| Evidenza | Cosa documenta | Limite da considerare |
| --- | --- | --- |
| [Burndown S1](S1-burndown.md) | Date degli eventi disponibili, documenti del 3 novembre, refinement del 4 e review del 5; stime attribuite al backlog futuro | Ricostruzione a posteriori, in attività e non in punti. Assenza di avanzamento registrato non prova assenza di lavoro |
| [Planning S2](S2-planning.md) | La retrospettiva S1 non era stata svolta prima del planning del 13 novembre; capacità descritta senza confronto con i 72 punti | Non è un verbale della retrospettiva e i problemi di S2 non vanno attribuiti automaticamente a S1 |
| [Accordi Daily e impedimenti](README.md#daily-scrum-e-impedimenti) | Prassi già documentate per S2: aggiornamenti asincroni e impedimenti con label `blocked` | Sono una base per verificare eventuali miglioramenti, non azioni già approvate nella retrospettiva S1 |
| [CONTRIBUTING](../../CONTRIBUTING.md) | Regole attuali su branch, PR, verifiche e Definition of Done | Usarle per rendere verificabili le azioni, senza inventare votazioni o accordi del team |

Ogni membro porta almeno un esempio concreto di cosa ha funzionato, un ostacolo e una proposta. Riportare qui solo la sintesi utile al miglioramento, senza trascrivere conversazioni private o attribuire opinioni non confermate.

## Agenda proposta — 30 minuti

| Tempo | Attività | Risultato atteso |
| --- | --- | --- |
| 0–5 min | Confermare obiettivo e presenze; leggere i limiti delle evidenze | Tutti distinguono fatti, interpretazioni e proposte |
| 5–15 min | Giro del team: cosa funziona, cosa no, cosa cambiare | Esempi concreti e temi condivisi, senza ricerca di colpe |
| 15–25 min | Confrontare e scegliere al massimo 2–3 azioni | Azione, unico responsabile nominativo, scadenza, misura ed evidenza |
| 25–30 min | Collegare le azioni al backlog e rileggere gli accordi | Verbale condiviso e verifica successiva concordata |

## Proposte da discutere, non ancora concordate

Sono **due possibili punti di partenza** dalle evidenze disponibili; il team può modificarli o sostituirli. I ruoli indicati sono suggerimenti per scegliere il responsabile, non assegnazioni. Non creare task duplicati se un'attività esistente copre già l'azione.

| ID | Proposta | Come verificare il miglioramento | Responsabile da nominare | Collegamento possibile, da confermare |
| --- | --- | --- | --- | --- |
| P1 | Scomporre il lavoro attivo in passi brevi e riportare avanzamento e impedimenti ogni giorno | Per ogni issue attiva è rintracciabile il prossimo passo; gli impedimenti hanno motivo e responsabile della rimozione; si confrontano le evidenze a fine periodo concordato | Matteo Navato; coordinamento proposto allo Scrum Master | [S2-02 #31](https://github.com/SAD-2026-UNINA-Projects/picus-G04-NotSoSAD/issues/31), già dedicata ai Daily. Valutare un follow-up per misurarne l'applicazione, senza riaprire automaticamente il lavoro concluso |
| P2 | Verificare criteri, dipendenze e stima prima di iniziare una nuova storia, confrontando il lavoro selezionato con la capacità disponibile | Ogni storia selezionata nel periodo concordato ha criteri comprensibili, dipendenze esplicite e stima; eccezioni e motivazioni sono registrate | Gagandeep Suman; coordinamento proposto al facilitatore del refinement | [S2-05 #34](https://github.com/SAD-2026-UNINA-Projects/picus-G04-NotSoSAD/issues/34), per la parte relativa a Ready e ristime; confronto capacità nel successivo planning |

Le issue collegate erano già nel backlog: **questo non dimostra che le proposte P1/P2 siano state concordate o inserite come azioni della retrospettiva**.

## Verbale — da compilare durante la sessione

- **Data, ora e canale:** 20/11/2026 alle 10:00 su Discord
- **Facilitatore (Scrum Master):** Suman Gagandeep.
- **Partecipanti e verifica di presenza di tutto il team:** Tutto il team: Matteo Navato, Marco Galasso, Giuseppe Boccia, Gagandeep Suman, Mattia Tartaglia, Ciro Circolo, Biagio Landi
- **Cosa ha funzionato:** Pianificazione e assegnazione delle task su github, Gestione delle review di ogni User story, modificazione condivisa della documentazione
- **Cosa non ha funzionato:** Poca comunicazione tra il team, Scarsa coordinazione sullo svolgimento dell task che molto spesso sono state fatte da più membri contemporaneamente e senza pullare prima le ultime modifiche, scarse review delle PR su github
- **Cosa cambiare e perché:** Bisogna cambiare il modo di coordinazione del team andando a stimare meglio le user story e suddividendo il lavoro equamente tra i membri cercando di coordinare il più possibile tutti i membri
- **Esito della condivisione del verbale:** Verbale condiviso e approvato da tutto il team al termine della sessione su Discord il 20/11/2026; azioni concordate ripianificate operativamente per S3 per via della conclusione di S2 il 19/11/2026.

### Azioni effettivamente concordate — massimo tre

Compilare soltanto le azioni scelte; eliminare le righe non utilizzate. Ogni riga deve indicare una persona responsabile, non soltanto «team» o un ruolo. Non copiare le proposte precedenti come se fossero già decisioni.

| ID | Azione concreta concordata | Responsabile nominativo | Scadenza e momento di riesame | Misura del risultato | Issue e prova di inserimento nel backlog S2 | Esito al riesame |
| --- | --- | --- | --- | --- | --- | --- |
| A1 | **Scomposizione e stima atomica delle User Story:** Nel Refinement e prima dello sviluppo, scomporre ogni User Story in task atomici (≤ 5 pt) con criteri di accettazione espliciti (DoR) e bilanciare il carico di lavoro tra i membri del team | Matteo Navato | Sprint Planning S3; riesame a fine Sprint S3 | 100% delle storie selezionate per S3 con stima ≤ 5 pt, criteri DoR definiti e carico punti distribuito equamente (nessun membro con > 25% dei punti complessivi) | Collegata a [S2-05 #34](https://github.com/SAD-2026-UNINA-Projects/picus-G04-NotSoSAD/issues/34); S2 concluso il 19/11, azione ripianificata formalmente per S3 (Iteration 3) | Non verificato (ripianificato per S3) |
| A2 | **Sincronizzazione operativa e prevenzione conflitti Git:** Comunicazione preventiva sul canale Daily Discord/WhatsApp prima di avviare una task, assegnazione univoca (singolo Assignee sulla board) ed esecuzione di `git checkout main && git pull` prima di creare un branch | Gagandeep Suman | In vigore con i Daily di S3; riesame a metà Sprint S3 | 0 conflitti di merge derivanti da modifiche sovrapposte su branch paralleli non coordinati; 100% delle issue "In Progress" con un solo Assignee attivo | Follow-up di [S2-02 #31](https://github.com/SAD-2026-UNINA-Projects/picus-G04-NotSoSAD/issues/31) (Daily Scrum e impedimenti); ripianificata per monitoraggio in S3 (Iteration 3) | Non verificato (ripianificato per S3) |
| A3 | **Code Review formale obbligatoria prima del merge:** Vincolare ogni Pull Request verso `main` all'approvazione formale di almeno un revisore peer (diverso dall'autore), con verifica di conformità a DoD e CONTRIBUTING (test presenti, build verde, nessun conflitto) | Marco Galasso | In vigore con l'avvio di S3; riesame a fine Sprint S3 | 100% delle PR mergiate su `main` con approvazione esplicita su GitHub e controlli di CI verdi superati prima del merge | Collegata a [S2-06 #35](https://github.com/SAD-2026-UNINA-Projects/picus-G04-NotSoSAD/issues/35) e CONTRIBUTING.md; ripianificata per applicazione in S3 (Iteration 3) | Non verificato (ripianificato per S3) |

## Passi per completare la #32

1. Lo Scrum Master concorda la sessione con tutto il team e ne facilita lo svolgimento.
2. Compilare il verbale con dati reali e scegliere al massimo due o tre azioni con responsabile, scadenza e misura.
3. Collegare o creare le attività concordate nel backlog S2; verificare sulla board il campo `Iteration` e registrare nel verbale i riferimenti. Se non più realizzabili in S2, annotare l'accordo sulla ripianificazione e il criterio rimasto scoperto.
4. Far rivedere il documento compilato tramite PR e aggiornare la checklist della #32 soltanto con evidenze verificabili. La pubblicazione di questa traccia non chiude la task.
