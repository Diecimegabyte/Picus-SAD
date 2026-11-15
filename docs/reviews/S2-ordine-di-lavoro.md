# S2 — Ordine di lavoro delle issue prioritarie

**Proposta operativa del 14/11/2026 per il gruppo.** Ordine costruito sulle priorità indicate da Suman e sugli stati osservati nella [board GR-04-Project](https://github.com/orgs/SAD-2026-UNINA-Projects/projects/13). È una base per il planning e il coordinamento, non il verbale di un impegno già concordato. Capacità, responsabili mancanti, stime e date vanno confermati dal team.

**Aggiornamento del 15/11/2026:** incluse tutte le sette attività In Progress, con verifica delle PR dedicate, dei contributi parziali e dei deliverable già integrati. Aggiunte le evidenze #74 (persistenza), #75 (FIFO) e #76 (prova browser), da revisionare e integrare. Gli stati della board riportati sotto restano quelli della lettura indicata, non una nuova assegnazione.

**Aggiornamento del 15/11/2026, sera:** integrate in main le PR #65, #66, #67, #68, #69, #71, #72, #73, #74 e #75; la #76 (evidenze della prova browser) è entrata in main tramite #75. Con questi merge si chiudono le issue #5 (US-03), #13 (US-09), #14 (US-11), #43 (S2-14), #38 (S2-09) e #40 (S2-11). La issue #9 (US-07) è stata riaperta di proposito: resta da integrare il catalogo di US-04 (#6). Restano aperte #10 (US-23: monitoraggio facoltativo delle pratiche ferme, non realizzato), #45 (S2-16: prova da ripetere su main e presentare al gruppo), #39 (S2-10), #44 (S2-15) e #46. La PR #77 (verbale del planning) è ancora aperta.

## 1. Perimetro e situazione verificata

Le undici priorità Ready indicate per questa iterazione sono **US-04, US-05, US-07, US-09, US-11, S2-01, S2-02, S2-06, S2-14, S2-15, S2-16**. Il piano comprende anche le sette attività **In Progress: US-03 (#5), S2-04 (#33), S2-05 (#34), S2-09 (#38), S2-11 (#40), S2-12 (#41), S2-13 (#42)**, indicate da Suman. Il perimetro operativo è quindi di **18 issue**; #41 era già presente nella prima versione. Le altre issue della board rimangono prerequisiti o collegamenti espliciti.

Al momento della lettura, le undici priorità sono **Todo (Ready)**; le sette attività aggiunte sono **In Progress**, coerentemente con l’elenco fornito da Suman. US-07, US-09 e US-11 hanno già implementazioni nelle PR #67, #68, #69 e #71, integrate il 15/11: la colonna della board non significa che siano da riscrivere. Gli assegnatari sotto sono quelli esistenti, non nuove assegnazioni.

Il [MVP documentato](../requirements/07-mvp.md) comprende sei storie e rimandava US-04/US-05. La loro inclusione tra le priorità dell'iterazione viene dall'indicazione di Suman del 14/11: in S2-01 va registrata insieme alla capacità del team, senza trasformarla in una modifica implicita dei criteri del MVP. Lo [stack #70](https://github.com/SAD-2026-UNINA-Projects/picus-G04-NotSoSAD/issues/70) continua a coordinare l'integrazione del percorso richiesta/esito.

### Attività In Progress: PR verificate e lavoro residuo

Verifica aggiornata al 15/11/2026 su elenco delle PR aperte/chiuse, riferimenti nelle timeline delle issue e file modificati nelle PR aperte. Una citazione in un piano, come la PR #72, non equivale a una PR che realizza i deliverable dell'issue. Le PR sostituite #62/#63/#64 sono chiuse senza merge e non sono quelle da revisionare.

| Issue In Progress | Situazione delle PR | Da dove riprendere |
| --- | --- | --- |
| [US-03, #5](https://github.com/SAD-2026-UNINA-Projects/picus-G04-NotSoSAD/issues/5) | **Integrate il 15/11: [#66](https://github.com/SAD-2026-UNINA-Projects/picus-G04-NotSoSAD/pull/66)** per ruoli/matrice e **[#67](https://github.com/SAD-2026-UNINA-Projects/picus-G04-NotSoSAD/pull/67)** per isolamento HTTP sui dati; issue #5 chiusa | Revisionare e integrare nell'ordine #66 → #67; validare matrice e isolamento. Le due PR coprono parti complementari della storia. |
| [S2-04, #33](https://github.com/SAD-2026-UNINA-Projects/picus-G04-NotSoSAD/issues/33) | Nessuna PR dedicata aperta rilevata | Registrare decisione per ogni feedback S1, allineare requisiti/backlog e verificare il campo Ordine. Riprendere gli artefatti esistenti, senza inventare esiti della review. |
| [S2-05, #34](https://github.com/SAD-2026-UNINA-Projects/picus-G04-NotSoSAD/issues/34) | Nessuna PR dedicata aperta rilevata | Dopo #33, completare refinement, criteri osservabili e DoR; registrare le ristime effettive. US-05 ha ancora una discrepanza tra issue e board; i criteri originari sulle ristime US-08a/US-08b restano da concordare col team, senza aggiungerne qui l'implementazione. |
| [S2-09, #38](https://github.com/SAD-2026-UNINA-Projects/picus-G04-NotSoSAD/issues/38) | **Integrata il 15/11: [#65](https://github.com/SAD-2026-UNINA-Projects/picus-G04-NotSoSAD/pull/65)**, dedicata ad ADR-001; issue #38 chiusa | Revisionare candidato/condizioni di estrazione, fonti e collegamento ai QS; registrare la validazione del gruppo. Le citazioni nelle PR #67/#71 non le rendono PR di completamento di #38. |
| [S2-11, #40](https://github.com/SAD-2026-UNINA-Projects/picus-G04-NotSoSAD/issues/40) | **Integrata il 15/11: [#73](https://github.com/SAD-2026-UNINA-Projects/picus-G04-NotSoSAD/pull/73), dedicata a S2-11**, con ADR-004 completata, ADR-007 e matrice dei quattro deliverable. La [#71](https://github.com/SAD-2026-UNINA-Projects/picus-G04-NotSoSAD/pull/71)/ADR-006 è integrata il 15/11 come contributo separato per le notifiche US-11; issue #40 chiusa | Revisionare i quattro deliverable della #73, confermare/correggere le ipotesi e valutare gli esiti #43/#45 collegati nelle #74/#75/#76 e i prerequisiti #35/#38/#39. Documenti preparati e decisioni Proposte non dichiarano implementata la prova US-14 o chiusa l’issue. |
| [S2-12, #41](https://github.com/SAD-2026-UNINA-Projects/picus-G04-NotSoSAD/issues/41) | Nessuna PR dedicata aperta rilevata. ADR-002 e buona parte dello stack sono su main; **[#67](https://github.com/SAD-2026-UNINA-Projects/picus-G04-NotSoSAD/pull/67)** aggiunge/documenta JaCoCo e **[#74](https://github.com/SAD-2026-UNINA-Projects/picus-G04-NotSoSAD/pull/74)** registra il driver PostgreSQL solo test e Failsafe | Confrontare librerie, alternative, competenze e strategia di test con le evidenze già disponibili. La citazione nella #72 riguarda il coordinamento, non l'approvazione dello stack. |
| [S2-13, #42](https://github.com/SAD-2026-UNINA-Projects/picus-G04-NotSoSAD/issues/42) | **[#55](https://github.com/SAD-2026-UNINA-Projects/picus-G04-NotSoSAD/pull/55) integrata il 12/11**, con PNG delle viste e sequenza US-07; nessuna PR dedicata aperta rilevata | Ripartire da PNG/sorgenti Lucid della #55, verificare anche contesto, link Lucid nel README architetturale, sequenza attuale e coerenza con ADR/codice. Il merge dei PNG non prova da solo tutti i criteri dell'issue; serve revisione incrociata. |

## 2. Ordine operativo

Il numero indica il momento in cui iniziare o verificare il lavoro. Le attività della stessa fase possono procedere in parallelo. Una verifica di codice esistente può partire prima che il suo prerequisito sia integrato; la chiusura richiede invece tutte le dipendenze soddisfatte.

| Fase | Issue | Chi risulta assegnato / referente da concordare | Azione da svolgere e condizione di uscita |
| --- | --- | --- | --- |
| 0 — Concludere il feedback | [S2-04, #33](https://github.com/SAD-2026-UNINA-Projects/picus-G04-NotSoSAD/issues/33) | Nessun assegnatario; PO con revisione del team; In Progress | Registrare feedback → decisione → artefatti coinvolti, riallineare requisiti e ordine del backlog. La chiusura richiede evidenze dei criteri, anche se parte dei documenti è già aggiornata. |
| 0 → 1 — Refinement | [S2-05, #34](https://github.com/SAD-2026-UNINA-Projects/picus-G04-NotSoSAD/issues/34) | Nessun assegnatario; PO e team; In Progress | Riprendere #33, chiarire criteri/DoR e ristime, mantenere le OQ con ipotesi esplicite. Fornire al planning #30 dati concordati; nessuna stima viene assegnata da questo piano. |
| 1 — Allineamento | [S2-01, #30](https://github.com/SAD-2026-UNINA-Projects/picus-G04-NotSoSAD/issues/30) | Nessun assegnatario; facilitatore Scrum Master, PO e team | Scrivere Sprint Goal, capacità e lavoro selezionato; verificare stime/DoR e registrare il verbale. Usare gli esiti disponibili di #33/#34 e rendere espliciti quelli ancora aperti. Il vecchio elenco di storie e punti nell'issue va riallineato. |
| 2 — Continuativa | [S2-02, #31](https://github.com/SAD-2026-UNINA-Projects/picus-G04-NotSoSAD/issues/31) | Nessun assegnatario; referente Scrum Master da indicare | Verificare campo `Estimate`, dati e workflow burndown già presenti; concordare Daily e gestione impedimenti. Parte subito dopo la selezione e continua durante tutta l'iterazione. Non creare un secondo sistema di stime o grafici. |
| 2 — Chiarimenti | [S2-06, #35](https://github.com/SAD-2026-UNINA-Projects/picus-G04-NotSoSAD/issues/35) | Nessun assegnatario; referente PO da indicare | Preparare domande → storie → ipotesi, partire da OQ-07/OQ-21 per US-05 e dalle questioni del flusso richiesta/esito. Il PO cura invio e recepimento delle risposte; registrare ciò che resta ipotesi, non presupporre risposte già ricevute. |
| 2 — Base tecnica | [S2-14, #43](https://github.com/SAD-2026-UNINA-Projects/picus-G04-NotSoSAD/issues/43) | Gruppo già assegnato, Suman incluso | Revisionare la PR #74: confronto e raccomandazione, cinque prove comuni H2/PostgreSQL 18.7, runner riproducibile e CI verde (243 test complessivi). Conservare il time-box dello spike; migrazioni, backup/ripristino e produzione restano follow-up distinti. |
| 2 — Stile architetturale | [S2-09, #38](https://github.com/SAD-2026-UNINA-Projects/picus-G04-NotSoSAD/issues/38) | Gruppo già assegnato, Suman incluso; In Progress | Revisionare la PR #65 e validare ADR-001. Coordinare il risultato con i confini di #39, già In Review, prima di concludere le decisioni che dipendono dallo stile. |
| 2 → 3 — Persistenza e comunicazione | [S2-11, #40](https://github.com/SAD-2026-UNINA-Projects/picus-G04-NotSoSAD/issues/40) | Gruppo già assegnato, Suman incluso; In Progress | Revisionare la PR #73, separata verso main: ADR-004, ADR-007 e matrice dei quattro deliverable. Collegare #43/#45 e ipotesi/risposte #35, validare con #38/#39. ADR-006/#71 resta un contributo distinto; le questioni irrisolte rimangono registrate. |
| 2 → 3 — Decisione stack | [S2-12, #41](https://github.com/SAD-2026-UNINA-Projects/picus-G04-NotSoSAD/issues/41) | Gruppo già assegnato, Suman incluso; In Progress | Confrontare `pom.xml`, ADR-002/ADR-004/ADR-005 e risultati di #43: motivare librerie e alternative anche in base alle competenze del team; descrivere livelli/strumenti di test. Chiudere dopo revisione delle decisioni #38/#39/#40 e build coerente. |
| 3 — Verifica della base | [S2-15, #44](https://github.com/SAD-2026-UNINA-Projects/picus-G04-NotSoSAD/issues/44) | Nessun assegnatario; referente tecnico da indicare | Verificare la base già su main: cinque moduli/livelli, configurazione, avvio Java 21, ArchUnit e CI. Collegare PR/evidenze e correggere solo i gap. Chiusura dopo i prerequisiti #39/#41 e review, non semplice creazione di nuovi package. |
| 2 → 4 — Accessi e isolamento | [US-03, #5](https://github.com/SAD-2026-UNINA-Projects/picus-G04-NotSoSAD/issues/5) | `Gaggu097`, `Diecimegabyte`; In Progress | Riprendere #66 per ruoli e #67 per filtro dati/test. Revisionare la matrice e le prove con due OPT, integrare nell'ordine corretto e verificare tutti i criteri US-03 prima di dichiarare la storia completa. Le review possono iniziare subito. |
| 4A — Catalogo | [US-04, #6](https://github.com/SAD-2026-UNINA-Projects/picus-G04-NotSoSAD/issues/6) | `n0tR3tr0-code` | Implementare gestione Banco delle 11 misure più Altro: elenco, modifica, disattivazione e aggiunta, riusando l’accesso US-02 e le autorizzazioni US-03. Riutilizzare `catalog.api`; la nuova misura deve diventare selezionabile nelle richieste. Concordare con chi segue #9 l'integrazione e l'effetto della disattivazione sulle pratiche esistenti. |
| 4B → 5 — Richiesta | [US-07, #9](https://github.com/SAD-2026-UNINA-Projects/picus-G04-NotSoSAD/issues/9) | `pbcc2723`, `marcogalasso22` | Revisionare la PR #67 e completare il collegamento al catalogo di #6 al posto del riferimento demo. Verificare misura attiva sul server, UUID della pratica, stato Inviata, privacy e isolamento. Richiede accessi US-03; la parte già dimostrabile con dati demo resta distinguibile dall'integrazione completa. |
| 5A — Offerta OPT | [US-05, #7](https://github.com/SAD-2026-UNINA-Projects/picus-G04-NotSoSAD/issues/7) | `Biagio29` | Dopo #6 e chiarimento/ipotesi esplicita su OQ-07/OQ-21: scelta misure della propria OPT, capacità obbligatoria, modifica OPT e consultazione Banco. Ristima nel refinement: issue con vecchia stima 6, board con Estimate 5; il team deve confermare il dato, non dedurlo da questo piano. |
| 5B — Proposte | [US-09, #13](https://github.com/SAD-2026-UNINA-Projects/picus-G04-NotSoSAD/issues/13) | `Diecimegabyte` | Revisionare #68/#69 dopo #67: una proposta aperta, storico, A rifiuta → B accetta, risposte obsolete, rifiuto finale. Nel MVP la scelta è manuale e usa offerte demo; la disponibilità di modifiche alle offerte di #7 richiede una successiva prova di integrazione, senza introdurre ranking o risposte dirette non concordate. |
| 5C — Stato ed esito | [US-11, #14](https://github.com/SAD-2026-UNINA-Projects/picus-G04-NotSoSAD/issues/14) | `Biagio29` | Revisionare #71 e ADR-006 dopo #69: stato della propria OPT, notifica interna atomica, motivazione finale, nessun candidato/rifiuto intermedio. Validare K9, stati, OQ-11 e consultazione personale. Lo stato vista non è la prova ministeriale US-14/QS-09. |
| 2 → 6 — Viste e verifica incrociata | [S2-13, #42](https://github.com/SAD-2026-UNINA-Projects/picus-G04-NotSoSAD/issues/42) | Gruppo già assegnato, Suman incluso; In Progress | Riprendere la #55 già integrata; preparare/riallineare contesto, moduli, deployment e sequenza, aggiungere i link Lucid richiesti. Consolidare dopo #38/#39/#40 e prima della chiusura #45, con revisione incrociata sul flusso effettivo. |
| 6 — Convergenza | [S2-16, #45](https://github.com/SAD-2026-UNINA-Projects/picus-G04-NotSoSAD/issues/45) | Tutti gli assegnatari esistenti, incluso `connectionl0st`; referente demo da indicare | Revisionare la prova browser pulita della #76 su codice #75: FIFO, due OPT, A rifiuta → B accetta, rifiuto finale e notifiche. Integrare i prerequisiti e ripetere sulla versione comune; scenari/QS non provati restano espliciti. Confermare in #30 se la demo include anche gestione catalogo e offerta OPT oltre al flusso MVP. |

## 3. Dipendenze e lavoro in parallelo

```mermaid
flowchart TD
    F["S2-04 · Feedback S1"] --> RF["S2-05 · Refinement e DoR"]
    RF --> P["S2-01 · Planning e perimetro"]
    P --> B["S2-02 · Burndown e Daily, continuativi"]
    Q["S2-06 · Chiarimenti e ipotesi"] --> PC["S2-11 · Persistenza e comunicazione, PR #73"]
    D["S2-14 · Persistenza H2/PostgreSQL, PR #74"] --> PC
    ST["S2-09 · ADR-001, PR #65"] --> PC
    M["#39 · Confini, In Review"] --> PC
    PC --> S["S2-12 / #41 · Conferma stack"]
    S --> T["S2-15 · Base tecnica verificata"]
    PC --> V["S2-13 · Viste, ripresa PR #55 integrata"]
    P -. "Selezione e coordinamento" .-> T
    T --> C["US-04 · Catalogo"]
    T --> R["US-07 · Ripresa PR #67"]
    U["US-03 · Ruoli e isolamento, PR #66/#67"] --> R
    C --> O["US-05 · Misure e capacità OPT"]
    Q --> O
    C --> I["US-07 · Integrazione catalogo"]
    R --> I
    R --> A["US-09 · Proposte, PR #68/#69"]
    A --> N["US-11 · Esiti, PR #71"]
    I --> E["S2-16 · Verifica comune e demo"]
    N --> FI["US-23 · FIFO, PR #75"]
    D --> FI
    FI --> E
    V --> E
    O -. "Integrazione dell'offerta, se inclusa nella demo" .-> E
```

**Le attività In Progress proseguono senza ripartire da zero:** #33 → #34 forniscono gli esiti per #30; in parallelo si possono revisionare #65 e #66/#67 e riprendere le viste della #55 già integrata. #40 usa #35/#43 e alimenta #41; #42 consolida la coerenza prima della chiusura #45. #39 resta una dipendenza In Review.

**Oggi la base esiste già:** i nodi S2-12/S2-15 descrivono verifiche e approvazioni ancora da raccogliere. Nel frattempo si possono revisionare le PR e preparare US-04/US-05 usando i contratti pubblici esistenti. Le frecce non richiedono di rifare il codice già presente.

**US-09 non attende tutta US-05 per la demo MVP:** l'elenco manuale con dati precaricati sostituisce le dipendenze più ampie del backlog. La prova con misure/offerte modificabili va eseguita quando #6/#7 sono disponibili. L'ordine di sviluppo delle storie e l'ordine di integrazione delle PR sono quindi distinti.

Per il lavoro in parallelo, ogni issue ha un referente e un revisore concordati nel planning. Per le issue collettive della base tecnica basta un referente operativo, mantenendo la revisione del gruppo. `Biagio29` segue già sia #7 sia #14: conviene iniziare dalla review della #71, già disponibile, e preparare #7 con #6/#35 senza aprire due implementazioni concorrenti. Le attività senza assegnatario rimangono da assegnare dal team.

## 4. Da dove riparte ciascuno

| Assegnatario attuale | Prima azione utile | Passo successivo |
| --- | --- | --- |
| `n0tR3tr0-code` su #6 | Controllare `catalog.api.CatalogQueryService` / `MeasureView` e criteri US-04; preparare gestione e dati iniziali | Condividere con #9/#7 come leggere misure attive e mantenere UUID stabili |
| `pbcc2723`, `marcogalasso22` su #9 | Revisionare #67 con la matrice di accesso, senza duplicare il flusso presente | Integrare il catalogo di #6 e portare nel planning la review della correzione FIFO #75 per #10 |
| `Diecimegabyte` su #13 | Revisionare #68/#69 e confrontare prove con il perimetro MVP dell'issue | Verificare il flusso con #14 e poi con offerte aggiornabili di #7, se incluse |
| `Biagio29` su #14/#7 | Revisionare #71, K9/OQ-11/ADR-006; in parallelo chiarire formato della capacità | Implementare #7 dopo catalogo e scelta esplicita su OQ-07/OQ-21 |
| `Gaggu097`, `Diecimegabyte` su #5 | Revisionare #66 e la prova di isolamento di #67 | Validare matrice e criteri US-03, quindi integrare nell'ordine dello stack |
| Referenti PO/team da indicare per #33/#34 | Completare feedback e refinement già In Progress | Portare decisioni, criteri e ristime effettive nel planning #30 |
| Gruppo già assegnato a #38/#40/#42 | Revisionare #65 e i deliverable S2-11 della #73, riprendere i diagrammi della #55 | Validare ADR e viste coerenti con codice e contratti, prima della verifica comune |
| `Gaggu097` e altri assegnatari di #41 | Preparare tabella libreria → motivo → alternativa → test, confrontando main e PR | Raccogliere gli esiti di #43 e le revisioni #38/#39/#40 prima della chiusura |
| Referenti da scegliere per #30/#31/#35/#44/#45 | Registrare chi facilita planning, monitoraggio, chiarimenti, base e demo | Aggiornare evidenze e stato secondo l'attività realmente svolta |

Sono suggerimenti di coordinamento sulle assegnazioni esistenti. Questo piano non modifica gli assegnatari, i campi del Project o le priorità di prodotto.

## 5. Integrazione delle PR esistenti

| Ordine | PR | Scopo e collegamento |
| --- | --- | --- |
| 1 | [#66](https://github.com/SAD-2026-UNINA-Projects/picus-G04-NotSoSAD/pull/66) | Ruoli US-03, attività In Progress #5 inclusa nel piano. Integrata il 15/11 |
| 2 | [#67](https://github.com/SAD-2026-UNINA-Projects/picus-G04-NotSoSAD/pull/67) | Richieste OPT/Banco e isolamento, ripresa US-07. Integrata il 15/11 |
| 3 | [#68](https://github.com/SAD-2026-UNINA-Projects/picus-G04-NotSoSAD/pull/68) | Storico e identità delle proposte US-09. Integrata il 15/11 |
| 4 | [#69](https://github.com/SAD-2026-UNINA-Projects/picus-G04-NotSoSAD/pull/69) | Erogatori per misura US-09. Integrata il 15/11 |
| 5 | [#71](https://github.com/SAD-2026-UNINA-Projects/picus-G04-NotSoSAD/pull/71) | Notifiche US-11 e verifiche end-to-end. Integrata il 15/11 |
| 6 | [#74](https://github.com/SAD-2026-UNINA-Projects/picus-G04-NotSoSAD/pull/74) | Spike #43: confronto, prove H2/PostgreSQL e CI; dipende da #71. Integrata il 15/11 |
| 7 | [#75](https://github.com/SAD-2026-UNINA-Projects/picus-G04-NotSoSAD/pull/75) | US-23/#10: vincolo FIFO e concorrenza sui due database; dipende da #74. Integrata il 15/11 |
| 8 | [#76](https://github.com/SAD-2026-UNINA-Projects/picus-G04-NotSoSAD/pull/76) | Evidenze #45 della prova browser sul codice #75, comandi/immagini/limiti; solo documentazione. Integrata il 15/11 tramite #75 |

Per ogni passo: revisionare il cambiamento, integrare il prerequisito secondo il processo del gruppo, aggiornare branch/destinazione verso main e rieseguire i controlli prima del merge. Le PR [#65](https://github.com/SAD-2026-UNINA-Projects/picus-G04-NotSoSAD/pull/65) / ADR-001 e [#73](https://github.com/SAD-2026-UNINA-Projects/picus-G04-NotSoSAD/pull/73) / S2-11 sono filoni documentali indipendenti verso main, con decisioni ancora da validare. La [#55](https://github.com/SAD-2026-UNINA-Projects/picus-G04-NotSoSAD/pull/55), già integrata, è il punto di partenza delle viste S2-13/#42. US-04 e US-05 mantengono PR separate e rispettano le API, evitando di modificare contemporaneamente i file dello stack senza coordinarsi.

Nuove attività partono da main aggiornato, con nomi descrittivi come `feature/us-04-catalogo-misure` e `feature/us-05-misure-capacita-opt`. Se una PR richiede una base ancora aperta, dichiarare la dipendenza e concordare la gestione come nello stack esistente. Titoli in italiano, per esempio **US-04: gestione del catalogo delle misure (#6)**. Commit piccoli e coerenti con riferimento all'issue, template PR compilato secondo [CONTRIBUTING](../../CONTRIBUTING.md). Usare `Closes #…` quando la PR soddisfa davvero la storia; usare `Refs #…` per contributi parziali.

## 6. Verifiche e impedimenti da rendere visibili

| Punto | Effetto sul lavoro | Azione / fonte |
| --- | --- | --- |
| #41 dipende da #38/#39/#40 | Lo stack può essere presente nel codice con decisioni ancora Proposte | Raccogliere validazione; #39 era In Review alla lettura della board, non una nuova attività Ready. [ADR-002](../adr/ADR-002-spring-mvc-thymeleaf.md), [ADR-004](../adr/ADR-004-strategia-di-persistenza.md) e architecture backlog |
| Main e PR hanno livelli diversi di completamento | Gli issue #41/#43 descrivono ancora un pom senza persistenza; oggi JPA/H2 e sicurezza esistono | Confrontare il diff e completare solo il residuo; distinguere librerie su main, JaCoCo da #67 e strumenti di prova PostgreSQL/Failsafe da #74 |
| #43 e database di produzione | La #74 dimostra compatibilità del modello su PostgreSQL 18.7; non dimostra migrazioni o ripristino | Revisionare confronto/risultati/CI della #74 e concordare il follow-up prima di dati reali |
| US-05, OQ-07/OQ-21 e stima | Ready nella board non risolve formato/custode della capacità o discrepanza 6/5 punti | #35 raccoglie chiarimenti; #34/#30 registrano l'ipotesi e la stima concordata. Nessuna capacità in tempo reale inventata |
| US-07, vecchio stato In coda | L'issue conserva il nome precedente, mentre codice/baseline usano Inviata | Riallineare criterio e prova con OQ-19, mantenendo traccia della validazione |
| US-23 / #10, FIFO | La #75 impone la prima Inviata nella transazione e prova ordine/UUID, lock, doppia presa e rollback su H2/PostgreSQL; 257 test complessivi e CI verde | Revisionare/integrare #75 e ripetere la demo. Il criterio facoltativo sulle pratiche ferme/soglia configurabile resta fuori: #10 non è chiusa integralmente o aggiunta automaticamente alle undici priorità |
| #45 dipende anche da #42 | Il walking skeleton richiede coerenza delle viste e decisioni registrate | Riutilizzare le viste e aggiornare gli scostamenti; revisione incrociata prima della chiusura |
| Notifiche e prova di lettura | K9/ADR-006 restano proposte; US-11 non completa US-14/QS-09 | Verificare #71 con il gruppo e conservare la distinzione nei documenti |

Le attività #5, #33/#34, #38, #40/#41/#42 fanno ora parte esplicita del piano come In Progress. Restano esterne all’elenco indicato #39 (In Review, confini dei moduli) e #10 (correzione FIFO #75, integrata il 15/11), da gestire come prerequisiti o decisioni nel planning. #46 resta il seguito di preparazione della review e non viene aggiunta alle priorità indicate.

## 7. Completamento e aggiornamento del piano

Per ogni issue: riprendere criteri e lavoro esistente → registrare il gap → concordare l'ipotesi necessaria → produrre modifica/documentazione/test → aprire o aggiornare la PR → ottenere review e controlli → integrare → aggiornare issue e Project. Un test verde o un documento presente non sostituiscono l'approvazione richiesta dai criteri. Una decisione architetturale resta Proposta finché non viene validata.

S2-02 monitora questo percorso per tutta l'iterazione. S2-16 ha una prima prova browser documentata nella #76 sul commit `bda1890` (nuovo H2, 15/11); dopo review e integrazione ripete e presenta al gruppo: login, due OPT, invio da catalogo, presa in carico, A rifiuta → B accetta oppure rifiuto finale, stato/notifica alla sola OPT destinataria. Se il planning include lo scenario esteso, aggiungere Banco crea misura → OPT dichiara offerta/capacità → nuova misura selezionabile e candidato coerente.

Questo documento non introduce scadenze o stime nuove e non costituisce una sessione di planning/review già svolta. Aggiornarlo quando cambiano priorità, contratti, basi delle PR o dipendenze.

## Fonti

- Undici priorità Ready e sette attività In Progress indicate da Suman nella conversazione di lavoro; prima versione del 14/11, estensione pubblicata il 15/11/2026.
- Stati/assegnazioni osservati nella board e criteri letti nelle issue il 14/11/2026; collegamenti nelle tabelle.
- Main `619cf112078b40b5064cecfbf7927343b1a214a0`, PR aperte al momento della verifica #65/#66/#67/#68/#69/#71/#73/#74/#75/#76, poi integrate in main nella sera del 15/11 (vedi l'aggiornamento in testa), e PR #55 integrata; verifica delle PR aggiornata al 15/11/2026 con timeline, file modificati, risultati CI #74/#75 e registro browser #76. La documentazione dello stack è stata integrata in main nella sera del 15/11.
- [MVP](../requirements/07-mvp.md), [domande aperte](../requirements/06-open-questions-log.md), [contratti dei moduli](../architecture/09-api-dei-moduli.md), [architecture backlog](../architecture/07-architecture-backlog.md), [stack #70](https://github.com/SAD-2026-UNINA-Projects/picus-G04-NotSoSAD/issues/70).
