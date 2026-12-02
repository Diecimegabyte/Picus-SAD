# S3 — Preparazione della review e presentazione (3 dicembre 2026)

> **Aggiornata al 02/12/2026 (bozza iniziale del 26/11/2026)**, in preparazione della Sprint Review S3 (Iteration 3: 20 novembre – 3 dicembre 2026). Questo file prepara contenuti, evidenze tecniche e punti di discussione per il gruppo; data finale della riunione, partecipanti, feedback e approvazioni vanno registrati dopo lo svolgimento.

## 1. Perimetro Sprint S3 da presentare

- **Funzionalità applicative (`R2 - Comunicazioni`, `R3 - Rendicontazione`, `Release successive` / UI):**
  - Blocco comunicazioni e conferma di lettura (`US-12a/b/c/d`, `US-13`, `US-14`, `US-24`; `ADR-009`, `ADR-010`, `ADR-012`).
  - Blocco rendicontazione trimestrale completo (`ADR-011`, `#143`, `US-21`, `US-15` con `#164`, `US-16`, `US-17`, `US-18`, integrato da `#200`/`#202`/`#203`/`#205` su scadenze, trimestri precedenti e stato `Scaduta`; resta aperto `#166` per conferma aggregati ministeriali).
  - Profilazione operatori, affinamento ordine candidati con mappe e import CSV (`US-06`, `US-08b`, `US-19` con tracciato SAP provvisorio `OQ-05`).
  - Ridisegno dell'interfaccia, usabilità e fix responsive (`#133`, `#149`).
- **Miglioramento tecnico e sostenibilità CI:**
  - **Ottimizzazione del workflow `Persistence spike` e gestione `concurrency` su GitHub Actions** ([#155](https://github.com/SAD-2026-UNINA-Projects/picus-G04-NotSoSAD/issues/155)).

### Sintesi in 1 minuto (consuntivo S3 rispetto a S2)

In S2 (`dbf39a9`, 462 test) avevamo chiuso l'MVP delle richieste con accesso per ruolo e isolamento tra OPT. In S3 (`dfbe767`, **917 test verdi su `main`** dopo `#208`, `#210`, `#212` e `#201`) non aggiungiamo nuovo perimetro al flusso richieste base, salvo il ranking evoluto (`US-08b`) e le mappe, ma costruiamo sopra quella base i due moduli `communications` (invio mirato con gruppi, allegati, testo formattato, promemoria e conferma di lettura CSV) e `reporting` (Sezione 1, scheda operatore protetta, dashboard scadenze `Scaduta`, riepilogo ed export 3 CSV ministeriali), insieme a `US-06`, `US-19` e al restyling UI (`#149`). Segnaliamo con trasparenza che in planning mancava uno Sprint Goal formale e che restano aperti residui reali su `#166`/`US-17`, `OQ-05`/`US-19` e `OQ-06`/`OQ-16`/`US-16`. Sul burndown automatico al 02/12 risultano `63` punti su `38` issue (`29` senza stima), con `20` punti residui dovuti a `11` task produzione/GDPR rinviati dalla demo, `8` attività della review e `#166`.

Il totale storico **912** è confermato dalla CI della baseline `823af4d` e dalla build pre-merge di `#201` (`e84a5bc`); la PR `#208` (`fa9ffe6`, 02/12 14:03 CET) ha portato la suite a **913 test**, e la PR `#212` (`1052281`, 02/12 17:42 CET, rimozione dipendenza `shell -> reporting.api`) l'ha portata a **917 test**, confermati anche su `dfbe767` dopo il merge di `#201` con zero fallimenti/errori/skipped e soglie JaCoCo superate. I dati del burndown sono stati ricontrollati sullo snapshot `8aeb37d`; le **quattro azioni sul Project #13 restano tutte aperte**, con verifica live e applicazione da parte del team ancora da svolgere. Dettagli ed evidenze nel [consuntivo (§3.1, §4 e §5)](S3-consuntivo.md).

- **Evidenze collegate:** [consuntivo S3 (#178)](S3-consuntivo.md) · [registro S2](S2-registro-review.md) · [piano finale S3 (#182)](S3-piano-finale.md) · [burndown-S3](https://github.com/SAD-2026-UNINA-Projects/picus-G04-NotSoSAD/blob/burndown/burndown-S3.md) · [documentazione tecnica](../sviluppo/README.md).

---

## 2. Ottimizzazione CI e Persistence Spike (budget GitHub Actions e trade-off)

### Problema osservato prima della modifica

Dall'analisi delle run GitHub Actions tra il 24 e il 26 novembre 2026 (`gh run list`) sono emerse tre cause di consumo eccessivo dei minuti Actions sulle Pull Request:

| Aspetto osservato | Situazione precedente | Impatto misurato |
| --- | --- | --- |
| **Trigger troppo ampio** | `.github/workflows/persistence-spike.yml` filtrava su `src/**`, avviando il container `postgres:18.7` anche per PR su UI, Thymeleaf, CSS/JS, controller o test unitari puri | ~3 minuti aggiuntivi su quasi tutte le PR di codice |
| **Duplicazione di Surefire e JaCoCo** | `tools/spike/run_persistence_spike.py` eseguiva `mvn -Ppersistence-spike clean verify`, rilanciando l'intera suite unitaria/MVC/ArchUnit + JaCoCo già eseguita in parallelo da `Build and test` | `Persistence spike`: **2m 50s – 3m 37s** vs `Build and test`: **1m 49s – 2m 44s** (~5–6 min a push PR) |
| **Nessuna cancellazione delle run obsolete** | Né `build.yml` né `persistence-spike.yml` impostavano `concurrency`: push ravvicinati sulla stessa PR completavano tutte le run precedenti | Es. 24/11 ore 15:57 (push a 22s di distanza): 4 job completi eseguiti (~10–12 min) |

### Opzioni valutate e analisi dei trade-off

| Opzione | Meccanismo | Risparmio minuti CI | Trade-off e rischi |
| --- | --- | --- | --- |
| **Opzione A — Solo manuale / schedulato / post-merge** | Rimuove `pull_request` da `persistence-spike.yml`, lasciando solo `workflow_dispatch` (ed eventuale `push` su `main` / `schedule`) | **~100%** sulle PR | Regressioni specifiche di PostgreSQL (dialetto SQL, mapping JPA, lock FIFO) emergono solo **dopo** il merge o su avvio manuale |
| **Opzione B — Opt-in tramite label PR** | Esegue lo spike su `pull_request` solo in presenza di una label dedicata + `workflow_dispatch` | **~85–95%** sulle PR | Dipende dalla disciplina del team nel ricordare la label quando si modificano entity o query |
| **Opzione C — Combinazione mirata *(Scelta adottata)*** | 1) `paths` ristretti ai soli file di persistenza (`pom.xml`, `domain/**`, `infrastructure/**`, `application*`, `db/**`, `geo/*.csv`, `*IT.java`, `picus/spike/**`, `AbstractFifoContract.java`, `tools/spike/**`)<br>2) Modalità `--integration-only` in CI (solo test Failsafe `*IT`, saltando Surefire e JaCoCo già coperti da `build.yml`)<br>3) `concurrency` con `cancel-in-progress: true` sulle PR per entrambi i workflow + `workflow_dispatch` | **~60–75%** complessivo (0 min su PR UI/controller/docs; spike più veloce quando scatta; zero run obsolete) | Mantiene la verifica automatica su PostgreSQL **prima del merge** quando cambia la persistenza; richiede solo di mantenere allineati i `paths` (già predisposto `src/main/resources/db/**` per Flyway / ADR-004 K5). Il ruleset `protect-main` non impone check CI obbligatori, quindi le PR che saltano lo spike non restano bloccate |

```mermaid
flowchart LR
    PR["Push su Pull Request"] --> B["Build and test (sempre)\nSurefire + ArchUnit + JaCoCo"]
    PR --> C{"Tocca file di persistenza?\n(\"domain / infrastructure / pom / *IT / spike\")"}
    C -- "No (UI, CSS, controller, docs, unit test)" --> Skip["Persistence spike saltato\n0 min consumati"]
    C -- "Si" --> S["Persistence spike (--integration-only)\npostgres:18.7 + solo test Failsafe *IT"]
    Manual["workflow_dispatch\n(avvio manuale)"] --> S
```

### Evidenze prima / dopo (con esito CI della PR #156 / #155)

- **Prima ([#154](https://github.com/SAD-2026-UNINA-Projects/picus-G04-NotSoSAD/pull/154) e run 24–26/11):** `Build and test` 1m 49s – 2m 44s; `Persistence spike` 2m 50s – 3m 37s su ogni push con modifiche sotto `src/**`.
- **Dopo ([#156](https://github.com/SAD-2026-UNINA-Projects/picus-G04-NotSoSAD/pull/156), collegata a [#155](https://github.com/SAD-2026-UNINA-Projects/picus-G04-NotSoSAD/issues/155)):** `Persistence spike --integration-only` su `postgres:18.7` completato in **1m 12s** (01:28:08Z → 01:29:20Z, eseguendo `PostgresFifoIT`, `H2PersistenceSpikeIT`, `PostgresPersistenceSpikeIT` con 0 errori); `Build and test` completato in **2m 02s** (01:28:08Z → 01:30:10Z). Verifica del mancato avvio su PR non-persistenza da osservare sulle PR successive al merge.
- **In locale:** invariato il default `python3 tools/spike/run_persistence_spike.py` (esegue la verifica completa `clean verify`), mentre `--integration-only` è disponibile anche per prove rapide mirate ai soli `*IT`.

---

## 3. Punti di verifica e decisioni da raccogliere il 3 dicembre

- Conferma con il team (e reviewer Matteo) della configurazione CI **Opzione C** (incluso `src/main/resources/geo/*.csv` tra i path di persistenza e verificato in review che il ruleset `protect-main` richiede solo una approvazione e nessun check CI obbligatorio).
- Validazione delle storie completate in Iteration 3 (demo su ambiente pulito con dati fittizi e lettura del burndown finale S3 dal branch `burndown`). Copione della demo reporting–communications: [S3-copione-demo.md](S3-copione-demo.md) (#179); build, test, copertura, CI e limiti sullo stesso commit: [S3-evidenze-tecniche-2026-12-01.md](S3-evidenze-tecniche-2026-12-01.md) (#180).
- Revisione aperta su eventuali ADR/decisioni introdotte nello sprint (es. `ADR-011` e `OQ-14` per Sezione 1).
- Conferma del piano finale MUST / FIX / FINISH, delle stime proposte e del rischio principale: [S3-piano-finale.md](S3-piano-finale.md) (#182).
- Validazione del consuntivo S3 (lacuna Sprint Goal di planning, sintesi consuntiva, stato effettivo/residui di `#2`, `#21`, `#22` e allineamento di Project GR-04): [S3-consuntivo.md](S3-consuntivo.md) (#178).

---

## 4. Registro della riunione (da completare il 3 dicembre 2026)

- **Data, orario e canale:** *da registrare (previsto 3 dicembre 2026)*
- **Partecipanti:** *da registrare*
- **Versione / commit presentato:** *da registrare*
- **Feedback raccolto e decisioni approvate:** *da registrare*
- **Link al burndown S3 e note consuntive:** *da registrare*
