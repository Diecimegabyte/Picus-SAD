# S2 — Ordine di lavoro delle issue prioritarie

**Proposta operativa del 14/11/2026 per il gruppo.** Ordine costruito sulle priorità indicate da Suman e sugli stati osservati nella [board GR-04-Project](https://github.com/orgs/SAD-2026-UNINA-Projects/projects/13). È una base per il planning e il coordinamento, non il verbale di un impegno già concordato. Capacità, responsabili mancanti, stime e date vanno confermati dal team.

## 1. Perimetro e situazione verificata

Le undici priorità indicate per questa iterazione sono **US-04, US-05, US-07, US-09, US-11, S2-01, S2-02, S2-06, S2-14, S2-15, S2-16**. Si aggiunge **S2-12 / #41**, segnalata come In Progress tra le attività assegnate anche a Suman. Le altre issue della board sono considerate solo quando costituiscono un prerequisito o un collegamento.

Al momento della lettura, le undici priorità sono tutte **Todo (Ready)**; #41 è **In Progress**. US-07, US-09 e US-11 hanno già implementazioni nelle PR aperte: la colonna della board non significa che siano da riscrivere. Gli assegnatari sotto sono quelli esistenti, non nuove assegnazioni.

Il [MVP documentato](../requirements/07-mvp.md) comprende sei storie e rimandava US-04/US-05. La loro inclusione tra le priorità dell'iterazione viene dall'indicazione di Suman del 14/11: in S2-01 va registrata insieme alla capacità del team, senza trasformarla in una modifica implicita dei criteri del MVP. Lo [stack #70](https://github.com/SAD-2026-UNINA-Projects/picus-G04-NotSoSAD/issues/70) continua a coordinare l'integrazione del percorso richiesta/esito.

## 2. Ordine operativo

Il numero indica il momento in cui iniziare o verificare il lavoro. Le attività della stessa fase possono procedere in parallelo. Una verifica di codice esistente può partire prima che il suo prerequisito sia integrato; la chiusura richiede invece tutte le dipendenze soddisfatte.

| Fase | Issue | Chi risulta assegnato / referente da concordare | Azione da svolgere e condizione di uscita |
| --- | --- | --- | --- |
| 1 — Allineamento | [S2-01, #30](https://github.com/SAD-2026-UNINA-Projects/picus-G04-NotSoSAD/issues/30) | Nessun assegnatario; facilitatore Scrum Master, PO e team | Scrivere Sprint Goal, capacità e lavoro selezionato; verificare stime/DoR e registrare il verbale. Usare gli esiti disponibili di #33/#34 e rendere espliciti quelli ancora aperti. Il vecchio elenco di storie e punti nell'issue va riallineato. |
| 2 — Continuativa | [S2-02, #31](https://github.com/SAD-2026-UNINA-Projects/picus-G04-NotSoSAD/issues/31) | Nessun assegnatario; referente Scrum Master da indicare | Verificare campo `Estimate`, dati e workflow burndown già presenti; concordare Daily e gestione impedimenti. Parte subito dopo la selezione e continua durante tutta l'iterazione. Non creare un secondo sistema di stime o grafici. |
| 2 — Chiarimenti | [S2-06, #35](https://github.com/SAD-2026-UNINA-Projects/picus-G04-NotSoSAD/issues/35) | Nessun assegnatario; referente PO da indicare | Preparare domande → storie → ipotesi, partire da OQ-07/OQ-21 per US-05 e dalle questioni del flusso richiesta/esito. Il PO cura invio e recepimento delle risposte; registrare ciò che resta ipotesi, non presupporre risposte già ricevute. |
| 2 — Base tecnica | [S2-14, #43](https://github.com/SAD-2026-UNINA-Projects/picus-G04-NotSoSAD/issues/43) | Gruppo già assegnato, Suman incluso | Riutilizzare persistenza JPA/H2 e prove esistenti; completare confronto delle opzioni, raccomandazione ed evidenza di salvataggio/rilettura in CI. Distinguere la prova su H2 dall'eventuale verifica PostgreSQL e dalle migrazioni non dimostrate. Conservare il time-box dello spike. |
| 2 → 3 — Decisione stack | [S2-12, #41](https://github.com/SAD-2026-UNINA-Projects/picus-G04-NotSoSAD/issues/41) | Gruppo già assegnato, Suman incluso; In Progress | Confrontare `pom.xml`, ADR-002/ADR-004/ADR-005 e risultati di #43: motivare librerie e alternative anche in base alle competenze del team; descrivere livelli/strumenti di test. Chiudere dopo revisione delle decisioni #38/#39/#40 e build coerente. |
| 3 — Verifica della base | [S2-15, #44](https://github.com/SAD-2026-UNINA-Projects/picus-G04-NotSoSAD/issues/44) | Nessun assegnatario; referente tecnico da indicare | Verificare la base già su main: cinque moduli/livelli, configurazione, avvio Java 21, ArchUnit e CI. Collegare PR/evidenze e correggere solo i gap. Chiusura dopo i prerequisiti #39/#41 e review, non semplice creazione di nuovi package. |
| 4A — Catalogo | [US-04, #6](https://github.com/SAD-2026-UNINA-Projects/picus-G04-NotSoSAD/issues/6) | `n0tR3tr0-code` | Implementare gestione Banco delle 11 misure più Altro: elenco, modifica, disattivazione e aggiunta, riusando l’accesso US-02 e le autorizzazioni US-03. Riutilizzare `catalog.api`; la nuova misura deve diventare selezionabile nelle richieste. Concordare con chi segue #9 l'integrazione e l'effetto della disattivazione sulle pratiche esistenti. |
| 4B → 5 — Richiesta | [US-07, #9](https://github.com/SAD-2026-UNINA-Projects/picus-G04-NotSoSAD/issues/9) | `pbcc2723`, `marcogalasso22` | Revisionare la PR #67 e completare il collegamento al catalogo di #6 al posto del riferimento demo. Verificare misura attiva sul server, UUID della pratica, stato Inviata, privacy e isolamento. Richiede accessi US-03; la parte già dimostrabile con dati demo resta distinguibile dall'integrazione completa. |
| 5A — Offerta OPT | [US-05, #7](https://github.com/SAD-2026-UNINA-Projects/picus-G04-NotSoSAD/issues/7) | `Biagio29` | Dopo #6 e chiarimento/ipotesi esplicita su OQ-07/OQ-21: scelta misure della propria OPT, capacità obbligatoria, modifica OPT e consultazione Banco. Ristima nel refinement: issue con vecchia stima 6, board con Estimate 5; il team deve confermare il dato, non dedurlo da questo piano. |
| 5B — Proposte | [US-09, #13](https://github.com/SAD-2026-UNINA-Projects/picus-G04-NotSoSAD/issues/13) | `Diecimegabyte` | Revisionare #68/#69 dopo #67: una proposta aperta, storico, A rifiuta → B accetta, risposte obsolete, rifiuto finale. Nel MVP la scelta è manuale e usa offerte demo; la disponibilità di modifiche alle offerte di #7 richiede una successiva prova di integrazione, senza introdurre ranking o risposte dirette non concordate. |
| 5C — Stato ed esito | [US-11, #14](https://github.com/SAD-2026-UNINA-Projects/picus-G04-NotSoSAD/issues/14) | `Biagio29` | Revisionare #71 e ADR-006 dopo #69: stato della propria OPT, notifica interna atomica, motivazione finale, nessun candidato/rifiuto intermedio. Validare K9, stati, OQ-11 e consultazione personale. Lo stato vista non è la prova ministeriale US-14/QS-09. |
| 6 — Convergenza | [S2-16, #45](https://github.com/SAD-2026-UNINA-Projects/picus-G04-NotSoSAD/issues/45) | Tutti gli assegnatari esistenti, incluso `connectionl0st`; referente demo da indicare | Riprendere test e copione di #71, integrare i prerequisiti, provare su ambiente pulito con due OPT e annotare risultati/limiti. Chiudere i gap della demo e verificare scenari/QS richiesti. Confermare in #30 se la demo include anche gestione catalogo e offerta OPT oltre al flusso MVP. |

## 3. Dipendenze e lavoro in parallelo

```mermaid
flowchart TD
    P["S2-01 · Planning e perimetro"] --> B["S2-02 · Burndown e Daily, continuativi"]
    P --> Q["S2-06 · Chiarimenti e ipotesi"]
    P --> D["S2-14 · Evidenze persistenza"]
    D --> S["S2-12 / #41 · Conferma stack"]
    V["Decisioni #38, #39, #40"] --> S
    S --> T["S2-15 · Base tecnica verificata"]
    T --> C["US-04 · Catalogo"]
    T --> R["US-07 · Ripresa PR #67"]
    C --> O["US-05 · Misure e capacità OPT"]
    Q --> O
    C --> I["US-07 · Integrazione catalogo"]
    R --> I
    R --> A["US-09 · Proposte, PR #68/#69"]
    A --> N["US-11 · Esiti, PR #71"]
    I --> E["S2-16 · Verifica comune e demo"]
    N --> E
    O -. "Integrazione dell'offerta, se inclusa nella demo" .-> E
```

**Oggi la base esiste già:** i nodi S2-12/S2-15 descrivono verifiche e approvazioni ancora da raccogliere. Nel frattempo si possono revisionare le PR e preparare US-04/US-05 usando i contratti pubblici esistenti. Le frecce non richiedono di rifare il codice già presente.

**US-09 non attende tutta US-05 per la demo MVP:** l'elenco manuale con dati precaricati sostituisce le dipendenze più ampie del backlog. La prova con misure/offerte modificabili va eseguita quando #6/#7 sono disponibili. L'ordine di sviluppo delle storie e l'ordine di integrazione delle PR sono quindi distinti.

Per il lavoro in parallelo, ogni issue ha un referente e un revisore concordati nel planning. Per le issue collettive della base tecnica basta un referente operativo, mantenendo la revisione del gruppo. `Biagio29` segue già sia #7 sia #14: conviene iniziare dalla review della #71, già disponibile, e preparare #7 con #6/#35 senza aprire due implementazioni concorrenti. Le attività senza assegnatario rimangono da assegnare dal team.

## 4. Da dove riparte ciascuno

| Assegnatario attuale | Prima azione utile | Passo successivo |
| --- | --- | --- |
| `n0tR3tr0-code` su #6 | Controllare `catalog.api.CatalogQueryService` / `MeasureView` e criteri US-04; preparare gestione e dati iniziali | Condividere con #9/#7 come leggere misure attive e mantenere UUID stabili |
| `pbcc2723`, `marcogalasso22` su #9 | Revisionare #67 con la matrice di accesso, senza duplicare il flusso presente | Integrare il catalogo di #6 e portare nel planning il gap FIFO di #10 |
| `Diecimegabyte` su #13 | Revisionare #68/#69 e confrontare prove con il perimetro MVP dell'issue | Verificare il flusso con #14 e poi con offerte aggiornabili di #7, se incluse |
| `Biagio29` su #14/#7 | Revisionare #71, K9/OQ-11/ADR-006; in parallelo chiarire formato della capacità | Implementare #7 dopo catalogo e scelta esplicita su OQ-07/OQ-21 |
| `Gaggu097` e altri assegnatari di #41 | Preparare tabella libreria → motivo → alternativa → test, confrontando main e PR | Raccogliere gli esiti di #43 e le revisioni #38/#39/#40 prima della chiusura |
| Referenti da scegliere per #30/#31/#35/#44/#45 | Registrare chi facilita planning, monitoraggio, chiarimenti, base e demo | Aggiornare evidenze e stato secondo l'attività realmente svolta |

Sono suggerimenti di coordinamento sulle assegnazioni esistenti. Questo piano non modifica gli assegnatari, i campi del Project o le priorità di prodotto.

## 5. Integrazione delle PR esistenti

| Ordine | PR | Scopo e collegamento |
| --- | --- | --- |
| 1 | [#66](https://github.com/SAD-2026-UNINA-Projects/picus-G04-NotSoSAD/pull/66) | Ruoli US-03, prerequisito esterno all'elenco delle undici priorità |
| 2 | [#67](https://github.com/SAD-2026-UNINA-Projects/picus-G04-NotSoSAD/pull/67) | Richieste OPT/Banco e isolamento, ripresa US-07 |
| 3 | [#68](https://github.com/SAD-2026-UNINA-Projects/picus-G04-NotSoSAD/pull/68) | Storico e identità delle proposte US-09 |
| 4 | [#69](https://github.com/SAD-2026-UNINA-Projects/picus-G04-NotSoSAD/pull/69) | Erogatori per misura US-09 |
| 5 | [#71](https://github.com/SAD-2026-UNINA-Projects/picus-G04-NotSoSAD/pull/71) | Notifiche US-11 e verifiche end-to-end |

Per ogni passo: revisionare il cambiamento, integrare il prerequisito secondo il processo del gruppo, aggiornare branch/destinazione verso main e rieseguire i controlli prima del merge. La PR [#65](https://github.com/SAD-2026-UNINA-Projects/picus-G04-NotSoSAD/pull/65) / ADR-001 è un filone di review indipendente. US-04 e US-05 mantengono PR separate e rispettano le API, evitando di modificare contemporaneamente i file dello stack senza coordinarsi.

Nuove attività partono da main aggiornato, con nomi descrittivi come `feature/us-04-catalogo-misure` e `feature/us-05-misure-capacita-opt`. Se una PR richiede una base ancora aperta, dichiarare la dipendenza e concordare la gestione come nello stack esistente. Titoli in italiano, per esempio **US-04: gestione del catalogo delle misure (#6)**. Commit piccoli e coerenti con riferimento all'issue, template PR compilato secondo [CONTRIBUTING](../../CONTRIBUTING.md). Usare `Closes #…` quando la PR soddisfa davvero la storia; usare `Refs #…` per contributi parziali.

## 6. Verifiche e impedimenti da rendere visibili

| Punto | Effetto sul lavoro | Azione / fonte |
| --- | --- | --- |
| #41 dipende da #38/#39/#40 | Lo stack può essere presente nel codice con decisioni ancora Proposte | Raccogliere validazione; #39 era In Review alla lettura della board, non una nuova attività Ready. [ADR-002](../adr/ADR-002-spring-mvc-thymeleaf.md), [ADR-004](../adr/ADR-004-strategia-di-persistenza.md) e architecture backlog |
| Main e PR hanno livelli diversi di completamento | Gli issue #41/#43 descrivono ancora un pom senza persistenza; oggi JPA/H2 e sicurezza esistono | Confrontare il diff, aggiornare descrizioni/evidenze e completare solo il residuo; distinguere le librerie già su main da JaCoCo aggiunto da #67 |
| #43 e database di produzione | JPA/H2 non dimostra compatibilità PostgreSQL o migrazioni | Registrare ciò che viene effettivamente provato e concordare il follow-up; non dichiarare verificata la produzione |
| US-05, OQ-07/OQ-21 e stima | Ready nella board non risolve formato/custode della capacità o discrepanza 6/5 punti | #35 raccoglie chiarimenti; #34/#30 registrano l'ipotesi e la stima concordata. Nessuna capacità in tempo reale inventata |
| US-07, vecchio stato In coda | L'issue conserva il nome precedente, mentre codice/baseline usano Inviata | Riallineare criterio e prova con OQ-19, mantenendo traccia della validazione |
| US-23 / #10, FIFO | La coda è ordinata, ma `takeCharge` non impone la pratica più vecchia; il test con una sola pratica non prova FIFO | Portare il completamento o la delimitazione della demo in #30/#45/#70. #10 non è aggiunta automaticamente alle undici priorità, ma il vincolo resta un prerequisito del flusso MVP completo |
| #45 dipende anche da #42 | Il walking skeleton richiede coerenza delle viste e decisioni registrate | Riutilizzare le viste e aggiornare gli scostamenti; revisione incrociata prima della chiusura |
| Notifiche e prova di lettura | K9/ADR-006 restano proposte; US-11 non completa US-14/QS-09 | Verificare #71 con il gruppo e conservare la distinzione nei documenti |

Le dipendenze #5, #10, #33/#34, #38/#39/#40 e #42 non cambiano il perimetro prioritario indicato: vanno gestite come prerequisiti o decisioni da riportare nel planning. #46 resta il seguito di preparazione della review e non viene aggiunta alle priorità indicate.

## 7. Completamento e aggiornamento del piano

Per ogni issue: riprendere criteri e lavoro esistente → registrare il gap → concordare l'ipotesi necessaria → produrre modifica/documentazione/test → aprire o aggiornare la PR → ottenere review e controlli → integrare → aggiornare issue e Project. Un test verde o un documento presente non sostituiscono l'approvazione richiesta dai criteri. Una decisione architetturale resta Proposta finché non viene validata.

S2-02 monitora questo percorso per tutta l'iterazione. S2-16 raccoglie le evidenze su ambiente pulito: login, due OPT, invio da catalogo, presa in carico, A rifiuta → B accetta oppure rifiuto finale, stato/notifica alla sola OPT destinataria. Se il planning include lo scenario esteso, aggiungere Banco crea misura → OPT dichiara offerta/capacità → nuova misura selezionabile e candidato coerente.

Questo documento non introduce scadenze o stime nuove e non costituisce una sessione di planning/review già svolta. Aggiornarlo quando cambiano priorità, contratti, basi delle PR o dipendenze.

## Fonti

- Priorità e aggiunta di #41 indicate da Suman nella conversazione di lavoro del 14/11/2026.
- Stati/assegnazioni osservati nella board e criteri letti nelle issue il 14/11/2026; collegamenti nelle tabelle.
- Main `619cf112078b40b5064cecfbf7927343b1a214a0` e PR #65/#66/#67/#68/#69/#71, verificate alla stessa data. La documentazione dello stack non è tutta già integrata in main.
- [MVP](../requirements/07-mvp.md), [domande aperte](../requirements/06-open-questions-log.md), [contratti dei moduli](../architecture/09-api-dei-moduli.md), [architecture backlog](../architecture/07-architecture-backlog.md), [stack #70](https://github.com/SAD-2026-UNINA-Projects/picus-G04-NotSoSAD/issues/70).
