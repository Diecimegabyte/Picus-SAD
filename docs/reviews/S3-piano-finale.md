# S3 — Piano finale (MUST / FIX / FINISH) e rischio principale

> **Bozza del 01/12/2026** per la issue [#182](https://github.com/SAD-2026-UNINA-Projects/picus-G04-NotSoSAD/issues/182) (`S3-REV-06`), allineata a `main` (`8b8cc4c`) e alle evidenze preparate nella [PR #201](https://github.com/SAD-2026-UNINA-Projects/picus-G04-NotSoSAD/pull/201) (`6a7cf6b`). Distingue criticità confermate, ipotesi aperte verso il committente e **stime/assegnazioni proposte** da validare con Product Owner e gruppo durante la Sprint Review del 3 dicembre 2026. Le domande aperte al committente e la issue `#182` restano aperte fino a conferma esplicita del team.

---

## 1. Confronto completezza: MVP, backlog, estensioni e rilascio reale

| Livello di perimetro | Stato osservato su `main` (`8b8cc4c`) e GitHub (01/12/2026) | Residui reali / condizioni aperte |
| --- | --- | --- |
| **MVP (6 storie)** (`US-02`, `US-03`, `US-07`, `US-23`, `US-09`, `US-11`; [#70](https://github.com/SAD-2026-UNINA-Projects/picus-G04-NotSoSAD/issues/70) baseline storica già chiusa) | Tutte e 6 le storie MVP sono chiuse e integrate in `main`, inclusi i correttivi della [#133](https://github.com/SAD-2026-UNINA-Projects/picus-G04-NotSoSAD/issues/133) ([PR #177](https://github.com/SAD-2026-UNINA-Projects/picus-G04-NotSoSAD/pull/177): menu account a `390 px` e paginazione storico). | Conferma committente su **C7 / OQ-17** (appuntamenti fuori dal sistema) e **C8 / OQ-19** (4 stati proposta vs stati del PDF 01). |
| **Backlog iniziale completo (22 storie, EPIC-01…EPIC-06)** | Tutte le 22 storie storiche risultano chiuse su GitHub (`0` bug aperti), incluse comunicazioni (`US-12a/b/c/d`, `US-13`, `US-14`, `US-24`), rendicontazione (`US-15`, `US-16`, `US-17`, `US-18`, `US-21`), import CSV (`US-19`, [#2](https://github.com/SAD-2026-UNINA-Projects/picus-G04-NotSoSAD/issues/2)), profilazione operatori (`US-06`, [#8](https://github.com/SAD-2026-UNINA-Projects/picus-G04-NotSoSAD/issues/8)) e ranking candidati (`US-08b`, [#12](https://github.com/SAD-2026-UNINA-Projects/picus-G04-NotSoSAD/issues/12)). Le decisioni ASR della rendicontazione ([#143](https://github.com/SAD-2026-UNINA-Projects/picus-G04-NotSoSAD/issues/143)) sono già concluse e integrate con trimestri/scadenze ([PR #202](https://github.com/SAD-2026-UNINA-Projects/picus-G04-NotSoSAD/pull/202)) e seed demo sui trimestri chiusi ([#200](https://github.com/SAD-2026-UNINA-Projects/picus-G04-NotSoSAD/issues/200) / [PR #203](https://github.com/SAD-2026-UNINA-Projects/picus-G04-NotSoSAD/pull/203)). | **US-17:** conferma aggregati ministeriali ancora aperta in [#166](https://github.com/SAD-2026-UNINA-Projects/picus-G04-NotSoSAD/issues/166). **US-19 (#2):** tracciato SAP provvisorio (`OQ-05`). **US-16 (#21):** minimizzazione (`#174`) e conservazione (`OQ-16` / `#173`) ancora da definire. |
| **Estensioni funzionali proposte (`US-29`…`US-35`)** | Registrate in [04-product-backlog.md](../requirements/04-product-backlog.md) v0.5 il 01/12/2026 e aperte il 30/11 come [#191](https://github.com/SAD-2026-UNINA-Projects/picus-G04-NotSoSAD/issues/191)–[#197](https://github.com/SAD-2026-UNINA-Projects/picus-G04-NotSoSAD/issues/197). | Fuori dal perimetro MVP e dalla demo S3; da validare e pianificare solo dopo la chiusura di MUST / FIX / FINISH. |
| **Preparazione a un eventuale rilascio reale** | Issue tecniche e privacy aperte: [#157](https://github.com/SAD-2026-UNINA-Projects/picus-G04-NotSoSAD/issues/157)–[#159](https://github.com/SAD-2026-UNINA-Projects/picus-G04-NotSoSAD/issues/159), [#169](https://github.com/SAD-2026-UNINA-Projects/picus-G04-NotSoSAD/issues/169), [#170](https://github.com/SAD-2026-UNINA-Projects/picus-G04-NotSoSAD/issues/170)–[#176](https://github.com/SAD-2026-UNINA-Projects/picus-G04-NotSoSAD/issues/176). La baseline locale attuale resta HTTP (`8081`) su H2 in memoria (`K7` in [01-driver-architetturali.md](../architecture/01-driver-architetturali.md)). | **Non sono requisiti automatici della demo locale.** Diventano vincolanti solo se committente e team concordano un primo rilascio reale con dati non fittizi (`AB-04`, `AB-08`). |

---

## 2. Piano finale: MUST / FIX / FINISH

> **Nota su priorità e responsabili:** i responsabili indicati riprendono le assegnazioni già presenti su GitHub dove esistono (`#166`, `#178`–`#185`, `#149`) e propongono i referenti per le attività senza assegnatario; tutti vanno confermati nella review del 3 dicembre.

### MUST — Indispensabile per coerenza di dominio, esito review ed eventuale rilascio concordato

| Issue / Voce | Risultato atteso | Priorità | Responsabile proposto | Dipendenze |
| --- | --- | --- | --- | --- |
| [#166](https://github.com/SAD-2026-UNINA-Projects/picus-G04-NotSoSAD/issues/166) — Aggregati portale ministeriale (`US-17`, `OQ-14`/`OQ-15`) | Risposta formale di PO/committente su categorie, livello di aggregazione (misura vs trimestre) e fonte (Sezione 1 vs schede operatori), con eventuale allineamento di vista e CSV di `US-17` e registrazione in `OQ-15`. | Alta | PO + `Gaggu097`, `Diecimegabyte` | Riscontro PO / committente; riusa decisioni `#143` |
| Allineamento OQ ad alto impatto (`OQ-17`/`C7`, `OQ-19`/`C8`, `OQ-05`, `OQ-06`, `OQ-16`) | Decisioni del gruppo e domande riproposte al committente annotate con esito ed interlocutore in [06-open-questions-log.md](../requirements/06-open-questions-log.md) e [#185](https://github.com/SAD-2026-UNINA-Projects/picus-G04-NotSoSAD/issues/185), senza duplicare issue esistenti. | Alta | PO + gruppo | Review 3 dicembre (`#185`) |
| **Blocco condizionale (solo se concordato un rilascio reale):** [#158](https://github.com/SAD-2026-UNINA-Projects/picus-G04-NotSoSAD/issues/158), [#157](https://github.com/SAD-2026-UNINA-Projects/picus-G04-NotSoSAD/issues/157), [#170](https://github.com/SAD-2026-UNINA-Projects/picus-G04-NotSoSAD/issues/170)–[#172](https://github.com/SAD-2026-UNINA-Projects/picus-G04-NotSoSAD/issues/172), [#176](https://github.com/SAD-2026-UNINA-Projects/picus-G04-NotSoSAD/issues/176) | **Se e solo se** viene deciso un deploy su dati reali: PostgreSQL con Flyway/profilo dedicato ed eliminazione dei seed demo (`#158`), HTTPS + rate limiting (`#157`), analisi GDPR, informativa `/privacy` e hardening sessione/header/log (`#170`–`#172`, `#176`). Per la sola demo locale H2 restano **rinviati** (§4 e §6). | Alta (produzione) / Rinviato (demo) | Da assegnare dopo decisione target rilascio | Decisione deploy reale (`AB-04`, `AB-08`, `OQ-16`) |

### FIX — Difetti, integrazioni e debito tecnico prioritario

Al `01/12/2026` non risultano bug aperti su GitHub (`type: bug` = `0`); gli interventi FIX nascono quindi dal riallineamento su `main` aggiornato (`8b8cc4c`), dai limiti rilevati in `#180` (PR `#201`) e dall'usabilità (`#149`).

| Issue / Voce | Risultato atteso | Priorità | Responsabile proposto | Dipendenze |
| --- | --- | --- | --- | --- |
| Riallineamento copione demo (`#179`) ed evidenze (`#180`) su `main` (`8b8cc4c`) | Dopo il merge di `#177`, `#202` e `#203` (`#200`), aggiornare riferimento del commit presentato e notare che i tre trimestri chiusi precedenti sono ora precaricati da `DemoReportingInitializer` (verificando l'interazione con il passo 0.4 del copione su `2026-Q3`). | Alta | `pbcc2723`, `marcogalasso22`, `Diecimegabyte` | Merge [PR #201](https://github.com/SAD-2026-UNINA-Projects/picus-G04-NotSoSAD/pull/201) |
| Gestione fallimento SMTP (`PasswordResetService.requestReset`) e test caduta dipendenze (`#180` §5, §7) | Intercettare `MailException` quando SMTP è configurato ma irraggiungibile (messaggio controllato/log senza HTTP 500 o perdita dati) e aggiungere test dedicati per SMTP irraggiungibile e DB non disponibile all'avvio. | Media | Referente `identity` + `Diecimegabyte` | Conferma comportamento atteso in review (`#169`, `AB-04`) |
| Round-trip PostgreSQL per `communications` e `reporting` (`#180` §6, §7) | Estendere `AbstractPersistenceSpike` con scrittura/rilettura di una comunicazione con conferma (`US-14`) e di una scheda inviata (`US-15`), includendo le tabelle `communications` nell'asserzione sullo schema. | Media | Referente persistenza | `#180`, prerequisito di `#158` |
| Verifica esplicita scritture parziali in `reporting` (`#180` §4, §7) | Aggiungere asserzioni dirette sul conteggio delle righe a database dopo input rifiutati in `SectionOneFlowTests` / `OperatorQuarterlySheetFlowTests`. | Bassa | Referente `reporting` | `#180` |
| [#149](https://github.com/SAD-2026-UNINA-Projects/picus-G04-NotSoSAD/issues/149) — Grafica e usabilità del sito (`accessibility`, `enhancement`) | Rifiniture UI/accessibilità concordate, verificando di preservare i vincoli mobile a `390 px` e da tastiera già coperti in `#133` (`PR #177`). | Media | `Biagio29` | Nessuna (non blocca la review S3) |

### FINISH — Verifiche, architettura, documentazione, review S3 ed esame

| Issue / Voce | Risultato atteso | Priorità | Responsabile proposto | Dipendenze |
| --- | --- | --- | --- | --- |
| [#178](https://github.com/SAD-2026-UNINA-Projects/picus-G04-NotSoSAD/issues/178) (`S3-REV-01`) — Consuntivo Sprint S3 | Tabella valore/stato/PR/evidenza per tutte le storie S3 (incluse `communications`, `reporting`, `#2`, `#21`), stato board/Project allineato senza chiusure premature e collegamento al `burndown-S3`. | Alta | `Gaggu097` | Project GR-04 + branch `burndown` |
| [#184](https://github.com/SAD-2026-UNINA-Projects/picus-G04-NotSoSAD/issues/184) (`S3-REV-03`) — Verifica viste architetturali S3 | Aggiornamento e verifica di [03-module-view.md](../architecture/03-module-view.md), [04-component-connector-view.md](../architecture/04-component-connector-view.md), [05-deployment-view.md](../architecture/05-deployment-view.md) e [07-architecture-backlog.md](../architecture/07-architecture-backlog.md) su `communications`, `reporting` (`US-18`, arco `reporting → requests.api`), demo H2/8081 vs target produzione e risultati `ProductionArchitectureTests` / `ApiContractsTests`. | Alta | `Diecimegabyte` + referenti moduli | `#179`, `#180` |
| [#179](https://github.com/SAD-2026-UNINA-Projects/picus-G04-NotSoSAD/issues/179), [#180](https://github.com/SAD-2026-UNINA-Projects/picus-G04-NotSoSAD/issues/180), [#181](https://github.com/SAD-2026-UNINA-Projects/picus-G04-NotSoSAD/issues/181) ([PR #201](https://github.com/SAD-2026-UNINA-Projects/picus-G04-NotSoSAD/pull/201)) — Demo, evidenze e README | Merge di PR #201, aggiornamento del commit di riferimento se cambia prima della review e **prova da clone pulito di un compagno** per chiudere `#181`. | Alta | `Diecimegabyte`, `pbcc2723`, `marcogalasso22` + compagno su clone pulito | PR `#201` |
| [#182](https://github.com/SAD-2026-UNINA-Projects/picus-G04-NotSoSAD/issues/182) (`S3-REV-06`) — Piano finale e rischio principale | Validazione del presente piano con PO e gruppo, conferma delle stime in story point e aggiornamento di Project GR-04 e documentazione. | Alta | `Gaggu097`, `Diecimegabyte` | `#178`–`#181`, `#184` |
| [#183](https://github.com/SAD-2026-UNINA-Projects/picus-G04-NotSoSAD/issues/183) (`S3-REV-07`) — Presentazione entro 8 minuti | Scaletta, passaggi di parola, prova generale cronometrata entro 8 min (lasciando 3 min domande + 1 min cambio gruppo) e ripiego demo sullo stesso commit. | Alta | Tutto il team | `#178`–`#182`, `#184` |
| [#185](https://github.com/SAD-2026-UNINA-Projects/picus-G04-NotSoSAD/issues/185) (`S3-REV-08`) — Registro feedback review S3 e retrospettiva | Registrazione data, partecipanti, commit presentato, feedback della docente, decisioni approvate/rinviate in [S3-preparazione-review.md](S3-preparazione-review.md) e aggiornamento backlog/Project. | Media | `Gaggu097` | Svolgimento review del 3 dicembre |

---

## 3. Questioni aperte che possono cambiare il piano e residui reali (`#2`, `#21`, `#166`)

Le domande raccolte in [06-open-questions-log.md](../requirements/06-open-questions-log.md) restano **ipotesi di lavoro** fino alla conferma del committente:

| Questione / Contraddizione | Stato attuale nel software | Perché può cambiare il piano | Issue / Documenti collegati |
| --- | --- | --- | --- |
| **OQ-17 / C7** (Appuntamenti, *Priorità Alta*) | Giorno, ora, luogo/link videochiamata sono fuori da PICUS; l'app registra solo l'accettazione della proposta (`US-09`). | Il PDF 01 (§5.3) prevede la conferma dell'appuntamento con data, luogo e orario verso l'OPT: se il committente insiste, rientrano parti di calendario/notifiche. | [06-open-questions-log.md](../requirements/06-open-questions-log.md), [07-mvp.md](../requirements/07-mvp.md) |
| **OQ-19 / C8** (Stati richiesta, *Priorità Media*) | Quattro stati fissati dal PO l'11/11: `INVIATA`, `IN_LAVORAZIONE`, `ACCETTATA`, `RIFIUTATA` (nessuno stato *Annullata* o *Completata*). | Il PDF 01 (§5.3) suggerisce *In programmazione*, *Completata*, *Annullata*, *Rifiutata*: eventuali nuovi stati impattano macchina a stati, query, badge e storici. | [06-open-questions-log.md](../requirements/06-open-questions-log.md), [07-mvp.md](../requirements/07-mvp.md) |
| **OQ-06** (Campi scheda operatore) | Implementati tutti i campi dell'Appendice B (inclusi codice fiscale, luogo/data di nascita e contratto) con accessibilità riservata a titolare e Banco (`QS-04`). | In attesa di validazione: se alcuni dati anagrafici/contrattuali risultassero superflui, scatta la minimizzazione prevista in `#174`. | [06-open-questions-log.md](../requirements/06-open-questions-log.md), [#174](https://github.com/SAD-2026-UNINA-Projects/picus-G04-NotSoSAD/issues/174) |
| **OQ-14 / OQ-15** (Sezione 1 e Portale Ministero) | Sezione 1 inserita manualmente dalle OPT (`US-21`); riepilogo `US-17` ricalcolato dalle consegne `SUBMITTED` senza snapshot (`ADR-011`) e con 3 CSV senza CF/data di nascita. | Se il portale ministeriale richiedesse aggregati per categoria anche dalle schede operatori, combinazioni con Sezione 1 o snapshot storici, andrebbero adeguati servizio e CSV. | [#166](https://github.com/SAD-2026-UNINA-Projects/picus-G04-NotSoSAD/issues/166), [06-open-questions-log.md](../requirements/06-open-questions-log.md) |
| **OQ-16 / C10** (Conservazione dati) | Nessuna scadenza automatica implementata; il database locale è H2 in memoria ricreato all'avvio. | Prima di un rilascio reale il responsabile privacy del committente deve fissare tempi di conservazione, archiviazione e cancellazione/anonimizzazione. | [#173](https://github.com/SAD-2026-UNINA-Projects/picus-G04-NotSoSAD/issues/173), [06-open-questions-log.md](../requirements/06-open-questions-log.md) |

### Residui reali delle issue storiche `#2` e `#21`

- **Residuo reale di [#2](https://github.com/SAD-2026-UNINA-Projects/picus-G04-NotSoSAD/issues/2) (`US-19` Import CSV, chiusa il 30/11):** come documentato in [26-us-19-import-csv.md](../sviluppo/26-us-19-import-csv.md), il tracciato implementato (`UTF-8`, `;`, 13 intestazioni, stato `ATTIVA`/`CESSATA`) è un'**ipotesi tecnica provvisoria**. Restano aperti in `OQ-05` con il committente:
  1. il tracciato reale esportato da SAP (incluse le colonne esatte per gli operatori);
  2. la presenza di un eventuale `;` finale sulle righe SAP (oggi causa di scarto dell'intero file per numero colonne errato);
  3. la presenza di un identificativo stabile di OPT per gestire aggiornamenti o disattivazioni di account già importati (oggi i duplicati vengono solo scartati e gli account restano attivi).
- **Residuo reale di [#21](https://github.com/SAD-2026-UNINA-Projects/picus-G04-NotSoSAD/issues/21) (`US-16` Protezione dati scheda, chiusa):** l'isolamento applicativo tra operatore titolare, Banco e OPT (`QS-04`, [QS-04-protezione-dati-operatori.md](../quality-scenarios/QS-04-protezione-dati-operatori.md)) è implementato e verificato dai test. Restano esterni all'MVP e dipendenti da `OQ-06` / `OQ-16`:
  1. eventuale minimizzazione dei campi anagrafici/contrattuali ([#174](https://github.com/SAD-2026-UNINA-Projects/picus-G04-NotSoSAD/issues/174));
  2. tempi di conservazione e pulizia automatica ([#173](https://github.com/SAD-2026-UNINA-Projects/picus-G04-NotSoSAD/issues/173));
  3. hardening di sessione, header HTTP e log in ambiente reale ([#176](https://github.com/SAD-2026-UNINA-Projects/picus-G04-NotSoSAD/issues/176)).

---

## 4. Valutazione rispetto a un eventuale rilascio reale vs demo locale

Per decisione `K7` ([01-driver-architetturali.md](../architecture/01-driver-architetturali.md)) e per la baseline descritta in [05-deployment-view.md](../architecture/05-deployment-view.md), la piattaforma di dimostrazione e valutazione dell'incremento usa esecuzione locale HTTP (`8081`) con database H2 in memoria e dati interamente fittizi (`QS-03`). Le proposte di produzione e conformità **non diventano automaticamente requisiti della demo locale**:

| Issue | Tema | Necessaria per demo locale H2? | Necessaria per rilascio reale? | Valutazione nel piano |
| --- | --- | --- | --- | --- |
| [#157](https://github.com/SAD-2026-UNINA-Projects/picus-G04-NotSoSAD/issues/157) | HTTPS e rate limiting in Spring Boot | No (demo locale su `127.0.0.1:8081`) | **Sì** (bloccante, `AB-04` / `ADR-005`) | Rinviata dalla demo; entra nei MUST solo se si concorda un deploy reale |
| [#158](https://github.com/SAD-2026-UNINA-Projects/picus-G04-NotSoSAD/issues/158) | Migrazione a PostgreSQL, Flyway ed eliminazione seed demo | No (H2 in memoria + seed disattivabili da property) | **Sì** (bloccante, `AB-04` / `AB-08`) | Rinviata dalla demo; prerequisito tecnico il round-trip PostgreSQL (`#180`) |
| [#159](https://github.com/SAD-2026-UNINA-Projects/picus-G04-NotSoSAD/issues/159) | Log applicativo per il fault tracking | No (console/log Spring locali) | Sì (consigliata in esercizio) | Rinviata; attenzione a non loggare dati personali o token (`#176`) |
| [#169](https://github.com/SAD-2026-UNINA-Projects/picus-G04-NotSoSAD/issues/169) | Email reale SMTP e account demo con email del team | No (reset password loggato su console; in demo restano account fittizi) | **Sì** (per reset credenziali reale) | Rinviata; collegata alla gestione `MailException` segnalata in `#180` |
| [#170](https://github.com/SAD-2026-UNINA-Projects/picus-G04-NotSoSAD/issues/170)–[#172](https://github.com/SAD-2026-UNINA-Projects/picus-G04-NotSoSAD/issues/172) | Analisi GDPR, ruoli privacy/DPIA e pagina `/privacy` | No (nessun dato personale reale nella demo) | **Sì** (bloccante legale) | Rinviate finché l'uso resta esclusivamente su dati sintetici |
| [#173](https://github.com/SAD-2026-UNINA-Projects/picus-G04-NotSoSAD/issues/173)–[#176](https://github.com/SAD-2026-UNINA-Projects/picus-G04-NotSoSAD/issues/176) | Retention (`OQ-16`), minimizzazione (`OQ-06`), diritti interessati, hardening sessione/header/log | No | **Sì** (bloccanti prima di dati reali) | Rinviate; dipendono in parte da `OQ-06` e `OQ-16` del committente |

---

## 5. Rischio principale, criticità confermate e ipotesi

### Rischio principale: disallineamento tra versione dimostrata / ipotesi implementate e attese di chiusura (review S3 ed esame)

Unisce due aspetti interdipendenti:
1. **Rischio di prodotto / committente (medio-alto):** diverse parti chiave dell'MVP e del reporting poggiano su ipotesi non ancora confermate da committente o PO (`OQ-17`/`C7`, `OQ-19`/`C8`, `OQ-05` tracciato SAP, `OQ-15` / `#166` aggregati portale, confine demo locale vs rilascio reale `#157`/`#158`/`#170`–`#176`).
2. **Rischio operativo immediato per il 3 dicembre (alto se non allineato prima della prova generale):** `main` è avanzato oltre il commit `6a7cf6b` fotografato nella bozza di PR `#201` (con il merge di `#177`, `#202` e `#203` che precarica i trimestri precedenti in `DemoReportingInitializer`), mentre mancano ancora la verifica da clone pulito di un compagno (`#181`), l'allineamento delle tre viste architetturali (`#184`) e la prova generale cronometrata (`#183`).

- **Impatto:** se il commit della demo, le evidenze tecniche e le viste architetturali non coincidono durante la review del 3 dicembre, oppure se il gruppo assume come definitive le ipotesi `OQ-*` o si disperde sulle issue di produzione (`#157`–`#176`) e sulle proposte `US-29`…`US-35`, si rischia di arrivare all'esame con scope incoerente, test mancanti sui punti noti o interventi fuori tempo.
- **Segnale di attivazione:**
  - mismatch tra comportamento osservato in demo su `main` (es. `2026-Q3` già precaricato in bozza da `DemoReportingInitializer` anziché vuoto) e passi del copione `#179` / numeri `#180`;
  - mancato svolgimento della prova da clone pulito (`#181`) o della prova generale (`#183`) entro il **02/12/2026**;
  - mancata risposta del PO/committente su `#166` (`US-17`) e sulle `OQ-*` ad alta priorità subito dopo la review S3.
- **Contromisura:**
  1. Congelare un **commit di rilascio/demo unico su `main`** prima della prova generale (`#183`), verificando con `mvn clean verify` + esecuzione del copione `#179` e aggiornando di conseguenza `#180` e `#184`.
  2. Tenere separata la **baseline demo d'esame** (H2, HTTP locale, fix mirati di §2) dal **pacchetto produzione** (`#157`–`#176`) e dalle **estensioni** (`US-29`…`US-35`), attivando il pacchetto produzione solo dietro decisione esplicita dopo la review.
  3. Portare `#166` e il riepilogo `OQ-17`/`C7`, `OQ-19`/`C8`, `OQ-05`, `OQ-16` come primo punto decisionale della review S3 (`#185`).
- **Responsabile proposto:** `Gaggu097` + `Diecimegabyte` per il coordinamento del piano (`#182`) e freeze del commit; referenti `#179`/`#180`/`#184` per allineamento di demo, evidenze e viste.
- **Alternativa praticabile (piano di ripiego):** se le conferme del committente (`OQ-17`, `OQ-19`, `OQ-15`, `OQ-05`) o la decisione su un deploy reale non arrivano in tempo utile per l'ultima iterazione, consegnare un incremento d'esame **chiuso e coerente in perimetro demo locale** (completando tutti i **FINISH**, la gestione `MailException` SMTP, il round-trip PostgreSQL su `communications`/`reporting`, i controlli di scrittura parziale e `#149`), documentando esplicitamente nei registri le risposte ancora pendenti del committente senza improvvisare implementazioni non validate.

### Distinzione esplicita tra criticità confermate e ipotesi

- **Criticità confermate (osservate nel codice, nei test o in CI):**
  1. `PasswordResetService.requestReset` non intercetta `MailException` quando SMTP è configurato ma irraggiungibile (`#180` §5); manca inoltre un test per DB irraggiungibile all'avvio.
  2. `Persistence spike` su PostgreSQL `18.7` verifica le tabelle di `reporting` solo per esistenza e non verifica tabelle né round-trip per `communications` e `reporting` (`#180` §6–§7); la concorrenza di `US-14` e `US-15` è testata solo su H2.
  3. Mancano asserzioni dirette sul conteggio delle righe a database dopo input rifiutati in `reporting` (`#180` §4, §7).
  4. `main` (`8b8cc4c`) è già avanzato rispetto a `6a7cf6b` usato in PR `#201` (aggiunti `#177`, `#202`, `#203`); restano da chiudere `#181` (prova da clone pulito di un compagno), `#184` (allineamento viste architetturali) e `#183` (prova generale entro 8 min).
  5. L'app usa HTTP locale su `8081`, H2 in memoria e reset password su log; produzione e GDPR (`#157`–`#159`, `#169`–`#176`) non sono implementati.
- **Ipotesi aperte (non confermate da committente o PO):**
  1. `C7` / `OQ-17`: appuntamenti gestiti fuori da PICUS anziché con conferma data/luogo/ora nel sistema.
  2. `C8` / `OQ-19`: 4 stati proposta invece di *In programmazione*, *Completata*, *Annullata*, *Rifiutata*.
  3. `OQ-05`: tracciato CSV SAP da 13 colonne senza `;` finale e senza aggiornamenti su account esistenti (`#2`).
  4. `OQ-14` / `OQ-15` / `#166`: aggregati per categoria del portale ministeriale letti solo da Sezione 1 e ricalcolati senza snapshot.
  5. `OQ-06` / `OQ-16`: perimetro completo dei campi anagrafici nella scheda operatore e tempi di conservazione dei dati (`#21`).

---

## 6. Ordine di lavoro, capacità, stime proposte e rinvii motivati

> Le stime in **story point** (scala `1, 2, 3, 5, 8, 13` usata nel Project secondo [reviews/README.md](README.md)) sono **proposte preliminari** per `#182`: vanno confermate con i rispettivi responsabili prima dell'inserimento nel campo `Estimate` della board.

### Fase A — Chiusura Review S3 (1–3 dicembre 2026)

| Ordine | Issue / Voce | Categoria | Dipende da | Responsabile proposto | Stima proposta (SP) |
| :---: | --- | :---: | --- | --- | :---: |
| 1 | Merge [PR #201](https://github.com/SAD-2026-UNINA-Projects/picus-G04-NotSoSAD/pull/201) + riallineamento `#179`/`#180` su `main` (`8b8cc4c`) + prova clone pulito `#181` | FIX / FINISH | Nessuna | `Diecimegabyte`, `pbcc2723`, `marcogalasso22` + compagno | 2 |
| 2 | [#184](https://github.com/SAD-2026-UNINA-Projects/picus-G04-NotSoSAD/issues/184) (`S3-REV-03`) — Allineamento Module, C&C, Deployment View e `07-architecture-backlog.md` | FINISH | Passo 1 (`#179`, `#180`) | `Diecimegabyte` + referenti moduli | 3 |
| 3 | [#178](https://github.com/SAD-2026-UNINA-Projects/picus-G04-NotSoSAD/issues/178) (`S3-REV-01`) — Consuntivo S3, allineamento board e `burndown-S3` | FINISH | Passo 1 | `Gaggu097` | 2 |
| 4 | [#182](https://github.com/SAD-2026-UNINA-Projects/picus-G04-NotSoSAD/issues/182) (`S3-REV-06`) — Validazione piano finale, stime e rischio principale | FINISH | Passi 1–3 | `Gaggu097`, `Diecimegabyte` | 2 |
| 5 | [#183](https://github.com/SAD-2026-UNINA-Projects/picus-G04-NotSoSAD/issues/183) (`S3-REV-07`) — Prova generale cronometrata (≤ 8 min) e presentazione 3/12 | FINISH | Passi 1–4 | Tutto il team | 3 |
| 6 | [#185](https://github.com/SAD-2026-UNINA-Projects/picus-G04-NotSoSAD/issues/185) (`S3-REV-08`) — Verbale feedback 3/12, conferma `OQ-*` e aggiornamento backlog | MUST / FINISH | Passo 5 (review 3/12) | `Gaggu097` + PO | 2 |

### Fase B — Ultima iterazione post-review (dal 4 dicembre all'esame)

| Ordine | Issue / Voce | Categoria | Dipende da | Responsabile proposto | Stima proposta (SP) |
| :---: | --- | :---: | --- | --- | :---: |
| 7 | [#166](https://github.com/SAD-2026-UNINA-Projects/picus-G04-NotSoSAD/issues/166) — Conferma aggregati portale (`US-17`) ed eventuale adeguamento vista/CSV | MUST | Passo 6 (riscontro PO/committente) | PO + `Gaggu097`, `Diecimegabyte` | 2 |
| 8 | Gestione `MailException` SMTP + test caduta SMTP/DB (`#180` §7) | FIX | Passo 6 | Referente `identity` + `Diecimegabyte` | 2 |
| 9 | Round-trip PostgreSQL `communications`/`reporting` in `AbstractPersistenceSpike` + test scritture parziali (`#180` §7) | FIX | Passo 1 | Referente persistenza / `reporting` | 3 |
| 10 | [#149](https://github.com/SAD-2026-UNINA-Projects/picus-G04-NotSoSAD/issues/149) — Miglioramento grafica e usabilità (preservando test `390 px` / tastiera `#133`) | FIX | Passo 5 | `Biagio29` | 3 |
| 11 | Eventuali correttivi derivati da `OQ-17`, `OQ-19`, `OQ-05` o pacchetto rilascio reale (`#157`, `#158`, `#170`–`#172`, `#176`) | MUST (condizionale) | Passo 6 + decisione target rilascio | Da assegnare su capacità residua | Da stimare su esito review |

### Rinvii motivati

| Gruppo di issue | Motivo del rinvio | Condizione di riattivazione |
| --- | --- | --- |
| **Rilascio reale & infrastruttura** ([#157](https://github.com/SAD-2026-UNINA-Projects/picus-G04-NotSoSAD/issues/157), [#158](https://github.com/SAD-2026-UNINA-Projects/picus-G04-NotSoSAD/issues/158), [#159](https://github.com/SAD-2026-UNINA-Projects/picus-G04-NotSoSAD/issues/159), [#169](https://github.com/SAD-2026-UNINA-Projects/picus-G04-NotSoSAD/issues/169)) | La baseline d'esame concordata è la demo locale H2 (`K7` / `AB-04`) senza dati reali; avviare Flyway, TLS e SMTP prima della chiusura di MUST/FIX/FINISH sottrarrebbe capacità ai deliverable della review e dell'esame. | Decisione esplicita di pubblicare un ambiente persistente/reale post-review (in quel caso `#158` e `#157` diventano MUST). |
| **Pacchetto GDPR / Privacy** ([#170](https://github.com/SAD-2026-UNINA-Projects/picus-G04-NotSoSAD/issues/170)–[#176](https://github.com/SAD-2026-UNINA-Projects/picus-G04-NotSoSAD/issues/176)) | Richiede decisioni del committente e del responsabile privacy (`C10`, `OQ-06`, `OQ-16`) e presuppone trattamenti di dati personali reali assenti nella demo fittizia (`QS-03`). | Conferma di un rilascio reale o richiesta esplicita del committente su retention (`#173`) e minimizzazione (`#174`). |
| **Nuove User Story proposte** (`US-29`…`US-35`, [#191](https://github.com/SAD-2026-UNINA-Projects/picus-G04-NotSoSAD/issues/191)–[#197](https://github.com/SAD-2026-UNINA-Projects/picus-G04-NotSoSAD/issues/197)) | Estensioni post-MVP aperte il 30/11 senza validazione né stima; non toccano criteri mancanti dell'MVP o del backlog iniziale. | Completamento della Fase A e dei punti FIX/MUST della Fase B, con capacità residua confermata dal gruppo. |

### Passi residui per chiudere `#182`

- [ ] Confermare in review con PO e gruppo la classificazione MUST / FIX / FINISH e i rinvii motivati.
- [ ] Approvare le stime proposte e i responsabili effettivi per la Fase B.
- [ ] Allineare il campo `Estimate`, gli assegnatari e lo stato delle issue interessate su Project GR-04.
