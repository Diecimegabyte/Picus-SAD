# Consuntivo Sprint S3 e incremento rispetto alla review S2

> **Bozza del 02/12/2026** per la issue [#178](https://github.com/SAD-2026-UNINA-Projects/picus-G04-NotSoSAD/issues/178) (`S3-REV-01`), allineata alla baseline funzionale `823af4d` di `main` (CI `Build and test` [run 46766673303](https://github.com/SAD-2026-UNINA-Projects/picus-G04-NotSoSAD/actions/runs/46766673303) verde; successivo fix `#208` integrato in `fa9ffe6`, con 913 test verdi sul merge di verifica `888393e`) e al burndown automatico S3 del 02/12/2026 ([burndown-S3.md](https://github.com/SAD-2026-UNINA-Projects/picus-G04-NotSoSAD/blob/burndown/burndown-S3.md), commit `8aeb37d`). Distingue l'integrazione tecnica su `main` dall'accettazione formale di PO/committente attesa nella Sprint Review del 3 dicembre 2026; la issue `#178` resta aperta fino alla validazione del PO e all'allineamento di Project GR-04.

---

## 1. Sprint Goal S3: lacuna del planning e sintesi consuntiva proposta

**Lacuna documentale rilevata:** a differenza dello Sprint S2 ([S2-planning.md](S2-planning.md), issue `#30`), né nel repository né sulle issue GitHub è presente un verbale di Sprint Planning S3 con uno **Sprint Goal formale approvato all'avvio** della `Iteration 3` (20 novembre – 3 dicembre 2026). Di conseguenza vanno tenute distinte tre fonti:

1. **Perimetro convalidato all'avvio (20/11/2026)** in [S2-registro-review.md](S2-registro-review.md): al termine della review S2 il PO ha convalidato `Iteration 3` su 9 storie iniziali (`#8` US-06, `#12` US-08b, blocco comunicazioni `#15` US-12, `#124`–`#126` US-12a/b/c, `#16` US-24, `#17` US-13, `#18` US-14), adottando una velocità di riferimento di **70–75 punti** (al netto dei 15 pt anomali di `#80`) e ripianificando per S3 le azioni A1–A3 della [retrospettiva S1](S1-retrospettiva.md) (stima atomica ≤ 5 pt, coordinamento branch, code review obbligatoria).
2. **Proposte iniziali non adottate come Sprint Goal** in [S3-proposte-user-story.md](S3-proposte-user-story.md) (20/11/2026, PR `#129`): proponevano un obiettivo funzionale (`US-12a–c` + `US-14`) e uno di sicurezza/infrastruttura (`US-26` HTTPS, `US-27` blocco tentativi login, `US-28` timeout sessione, Flyway e profilo PostgreSQL). Le voci di sicurezza e infrastruttura non sono entrate come user story `US-26`–`US-28`, ma sono poi confluite nei technical task `#157` (HTTPS/blocco login), `#158` (Flyway/PostgreSQL) e `#176` (timeout sessione), rinviati rispetto alla demo locale ([S3-piano-finale.md](S3-piano-finale.md)).
3. **Sintesi consuntiva proposta a valle *(NON definita in planning — da confermare con PO e gruppo il 3 dicembre)*:**
   > *Completare sopra l'MVP richieste di S2 i due nuovi moduli applicativi (`communications` con prova di lettura e `reporting` trimestrale end-to-end), le evoluzioni su profilazione/ranking operatori (`US-06`, `US-08b`), l'import CSV (`US-19`) e il rinnovamento dell'interfaccia (`#149`), mantenendo la coerenza architetturale e la build automatica verde.*

---

## 2. Consuntivo dettagliato dello Sprint S3

### 2.1 Storie e task applicativi integrati in `Iteration 3` (18 issue)

> La chiusura su GitHub o il merge su `main` attesta il completamento tecnico dell'incremento; la validazione funzionale finale spetta al PO/committente nella review del 3 dicembre. Le storie `#2`, `#21` e `#22` presentano residui reali aperti anche se risultano chiuse su GitHub.

| Storia / Issue | Valore per l'utente | Stato effettivo (02/12) | PR / commit su `main` | Evidenza | Residuo effettivo |
| --- | --- | --- | --- | --- | --- |
| **US-12** ([#15](https://github.com/SAD-2026-UNINA-Projects/picus-G04-NotSoSAD/issues/15), ombrello) | Comunicazioni istituzionali strutturate dal Banco verso OPT e operatori | Integrata su `main` (chiusa 23/11; validazione PO 03/12) | PR `#135`, `#137`, `#138`, `#139` (`472dd41`), `#148`, `#160`, `#163`, `#189`, `#207` (`823af4d`) | [ADR-010](../adr/ADR-010-struttura-del-modulo-communications.md), [ADR-012](../adr/ADR-012-testo-formattato-nelle-comunicazioni.md) | Dipendenza aggiornata dalla PR `#208` integrata su `main`: `owasp-java-html-sanitizer` (`CVE-2025-66021`) |
| **US-12a** ([#124](https://github.com/SAD-2026-UNINA-Projects/picus-G04-NotSoSAD/issues/124)) | Composizione (anche testo formattato e blocco CF) e invio dal Banco | Integrata su `main` (chiusa 23/11; validazione PO 03/12) | PR `#135` (`a705c7e`), PR `#163` (`cb1396c`, idempotenza), PR `#207` (`823af4d`) | Test modulo `communications` + [ADR-010](../adr/ADR-010-struttura-del-modulo-communications.md) | Nessun residuo funzionale; dipendenza sanitizer aggiornata con PR `#208` |
| **US-12b** ([#125](https://github.com/SAD-2026-UNINA-Projects/picus-G04-NotSoSAD/issues/125)) | Area comunicazioni dedicata per OPT e operatori | Integrata su `main` (chiusa 23/11; validazione PO 03/12) | PR `#137` (`49a8d63`), PR `#148` (`9be599d`) | [19-us-12d-area-comunicazioni.md](../sviluppo/19-us-12d-area-comunicazioni.md) | Nessuno |
| **US-12c** ([#126](https://github.com/SAD-2026-UNINA-Projects/picus-G04-NotSoSAD/issues/126)) | Notifica delle nuove comunicazioni nel guscio e promemoria trimestrale | Integrata su `main` (chiusa 23/11; validazione PO 03/12) | PR `#138` (`87df99f`) | Test `communications` + contatori nel guscio | Invio email reale fuori perimetro demo (`#169`, `US-30` `#192`) |
| **US-12d** ([#147](https://github.com/SAD-2026-UNINA-Projects/picus-G04-NotSoSAD/issues/147)) | Snapshot dei destinatari all'invio e controllo accessi all'apertura | Integrata su `main` (chiusa 24/11; validazione PO 03/12) | PR `#148` (`9be599d`) | [19-us-12d-area-comunicazioni.md](../sviluppo/19-us-12d-area-comunicazioni.md) | Nessuno |
| **US-24** ([#16](https://github.com/SAD-2026-UNINA-Projects/picus-G04-NotSoSAD/issues/16)) | Gestione liste/gruppi di destinatari con ricerca ed esclusioni | Integrata su `main` (chiusa 23/11; validazione PO 03/12) | PR `#134` (`643a615`), PR `#145` (`6107cdd`), PR `#142` (`923cb7c`), PR `#189` (`6a7cf6b`) | [17-us-24-gruppi-destinatari.md](../sviluppo/17-us-24-gruppi-destinatari.md), [ADR-009](../adr/ADR-009-modulo-communications-per-i-gruppi-di-destinatari.md) | Nessuno |
| **US-13** ([#17](https://github.com/SAD-2026-UNINA-Projects/picus-G04-NotSoSAD/issues/17)) | Allegati nelle comunicazioni e download autorizzato ai soli destinatari | Integrata su `main` (chiusa 23/11; validazione PO 03/12) | PR `#146` (`55ed730`), PR `#151` (`86e99dd`) | [18-us-13-allegati-comunicazioni.md](../sviluppo/18-us-13-allegati-comunicazioni.md) | Nessuno |
| **US-14** ([#18](https://github.com/SAD-2026-UNINA-Projects/picus-G04-NotSoSAD/issues/18)) | Conferma di lettura esplicita tracciata e registro/CSV per il Banco | Integrata su `main` (chiusa 25/11; validazione PO 03/12) | PR `#150` (`ee72fbb`), PR `#207` (`823af4d`, export CSV registro) | [20-us-14-conferma-lettura.md](../sviluppo/20-us-14-conferma-lettura.md), [QS-09](../quality-scenarios/QS-09-prova-di-lettura.md) | Round-trip e tabelle `communications` su PostgreSQL ([S3-piano-finale.md](S3-piano-finale.md) §2 FIX) |
| **US-21** ([#20](https://github.com/SAD-2026-UNINA-Projects/picus-G04-NotSoSAD/issues/20)) | Inserimento e invio dei dati quantitativi (Sezione 1) da parte delle OPT | Integrata su `main` (chiusa 26/11; validazione PO 03/12) | PR `#154` (`7f70dc0`), PR `#202` (`40d5b41`), PR `#203` (`1713f0a`) | [22-us-21-sezione-1-opt.md](../sviluppo/22-us-21-sezione-1-opt.md), [ADR-011](../adr/ADR-011-confine-reporting-e-ciclo-trimestrale.md) | Conferma committente su fonte Sezione 1 (`OQ-14`) e test diretti scritture parziali (`#180`) |
| **US-15** ([#19](https://github.com/SAD-2026-UNINA-Projects/picus-G04-NotSoSAD/issues/19)) | Compilazione digitale e invio immutabile della scheda trimestrale operatore | Integrata su `main` (chiusa 27/11; validazione PO 03/12) | PR `#162` (`00c3871`), PR `#168` (`26753c4`, `#164`), PR `#202`, `#203`, `#206` | [23-us-15-scheda-trimestrale.md](../sviluppo/23-us-15-scheda-trimestrale.md) | Conferma campi Appendice B (`OQ-06`), round-trip PostgreSQL e test scritture parziali (`#180`) |
| **US-16** ([#21](https://github.com/SAD-2026-UNINA-Projects/picus-G04-NotSoSAD/issues/21)) | Isolamento dei dati personali e contrattuali della scheda (solo titolare e Banco) | **Integrata con residuo aperto** (chiusa su GitHub 01/12; validazione PO 03/12) | PR `#186` (`6220d8e`) | [QS-04](../quality-scenarios/QS-04-protezione-dati-operatori.md), suite isolamento ruoli `reporting` | Esterne all'MVP: minimizzazione campi (`#174` / `OQ-06`), retention (`#173` / `OQ-16`) e hardening produzione (`#176`) |
| **US-17** ([#22](https://github.com/SAD-2026-UNINA-Projects/picus-G04-NotSoSAD/issues/22)) | Riepilogo trimestrale Banco ed export in 3 CSV per il portale ministeriale | **Integrata con residuo aperto** (chiusa su GitHub 27/11; validazione PO 03/12) | PR `#165` (`227f141`), PR `#202`, `#203` | [24-us-17-export-portale.md](../sviluppo/24-us-17-export-portale.md) | **Residuo MUST aperto in [#166](https://github.com/SAD-2026-UNINA-Projects/picus-G04-NotSoSAD/issues/166):** confermare aggregati per categoria e fonte con PO/committente (`OQ-14`/`OQ-15`) |
| **US-18** ([#23](https://github.com/SAD-2026-UNINA-Projects/picus-G04-NotSoSAD/issues/23)) | Dashboard controllo scadenze trimestrali, stato `Scaduta`, filtro trimestre e solleciti | Integrata su `main` (chiusa 27/11; estesa 01/12; validazione PO 03/12) | PR `#167` (`05543f6`), PR `#202` (`40d5b41`), PR `#203` (`1713f0a`), PR `#206` (`94c556d`) | [25-us-18-dashboard-scadenze.md](../sviluppo/25-us-18-dashboard-scadenze.md) | Copione riallineato ai seed dei trimestri chiusi nella PR `#201` ancora aperta; resta da confermare il commit da presentare (`#179`) |
| **US-06** ([#8](https://github.com/SAD-2026-UNINA-Projects/picus-G04-NotSoSAD/issues/8)) | Profilazione e mappatura territoriale degli operatori pagati dal Banco (contatti riservati al Banco) | Integrata su `main` (chiusa 26/11; validazione PO 03/12) | PR `#152` (`1208996`), PR `#161` (`a7553f0`) | [21-us-06-profilazione-operatori.md](../sviluppo/21-us-06-profilazione-operatori.md) | Nessuno |
| **US-08b** ([#12](https://github.com/SAD-2026-UNINA-Projects/picus-G04-NotSoSAD/issues/12)) | Ranking candidati (operatori programma, meno appuntamenti, Centro PICUS a distanza) e mappe Campania | Integrata su `main` (chiusa 23/11; estesa 01/12; validazione PO 03/12) | PR `#128` (`84d0e6b`), PR `#130` (`6d52f27`), PR `#190` (`4cb0677`) | [16-us-08b-affinamento-ordine.md](../sviluppo/16-us-08b-affinamento-ordine.md) | Nessuno |
| **US-19** ([#2](https://github.com/SAD-2026-UNINA-Projects/picus-G04-NotSoSAD/issues/2)) | Import massivo degli account OPT e operatori da file CSV | **Integrata con residuo aperto** (chiusa su GitHub 01/12; validazione PO 03/12) | PR `#188` (`361e79f`) | [26-us-19-import-csv.md](../sviluppo/26-us-19-import-csv.md) | **Residuo reale (`OQ-05`):** tracciato SAP provvisorio (`;`, 13 intestazioni), `;` finale e ID stabile per aggiornamenti/cessazioni da confermare con il committente |
| **#133** (fix UI) | Menu account utilizzabile con username lunghi a `390 px` e limiti paginazione storico | Integrata su `main` (chiusa 01/12) | PR `#177` (`8b8cc4c`) | Test MockMvc / verifica responsive `390 px` | Nessuno |
| **#149** (UI/usabilità) | Nuova interfaccia PICUS: guscio, elenchi con ricerca/filtri, pannello dettaglio, 3 schede comunicazioni, pagina benvenuto, pagine errore | Integrata su `main` (chiusa 02/12, fuso `Europe/Rome`; validazione PO 03/12) | PR `#207` (`823af4d`) | [27-149-nuova-interfaccia.md](../sviluppo/27-149-nuova-interfaccia.md), [ADR-012](../adr/ADR-012-testo-formattato-nelle-comunicazioni.md) | Dipendenza aggiornata dalla PR `#208` integrata su `main`: dipendenza HTML sanitizer (`CVE-2025-66021`) |

### 2.2 Attività integrate in S3 assenti da `Iteration 3` e stato delle PR collegate al 02/12

| Voce / PR | Natura | Stato su GitHub / `main` | Riferimento / Note |
| --- | --- | --- | --- |
| **#143** (`ADR-011`) | Validazione ASR rendicontazione trimestrale | Chiusa 25/11 · Integrata (PR `#144`, `57f2f5b`) | [ADR-011](../adr/ADR-011-confine-reporting-e-ciclo-trimestrale.md) |
| **#155** (`Persistence spike` CI) | Ottimizzazione `paths`, `--integration-only` e `concurrency` CI | Chiusa 26/11 · Integrata (PR `#156`, `99fb7f0`) | [S3-preparazione-review.md](S3-preparazione-review.md) §2 |
| **#164** (rifiniture `US-15`) | Chiusura rilievi non bloccanti di review su `US-15` | Chiusa 28/11 · Integrata (PR `#168`, `26753c4`) | Collegata a `#19` / PR `#162` |
| **#200** (seed trimestri precedenti) | Dati demo precaricati per i tre trimestri chiusi precedenti | Chiusa 01/12 · Integrata (PR `#203`, `1713f0a`) | Da tenere presente nel copione demo `#179` |
| **#205** (fix test `Scaduta`) | Allineamento `DemoReportingInitializerTests` allo stato `Scaduta` | Chiusa 01/12 · Integrata (PR `#206`, `94c556d`) | Risoluzione regressione post PR `#202` |
| PR tecniche/doc senza issue | UI area personale (`#127`), `ADR-010` (`#139`), login Campania (`#141`), driver pgjdbc (`#153`), query/indici (`#187`, `#189`), strategia test/allineamento doc (`#198`, `#199`), stato `Scaduta`/selettore trimestri (`#202`), piano finale S3 (`#204`) | Merge su `main` tra 21/11 e 01/12 | `S3-piano-finale.md` (per `#182`) già su `main` (`92d35c2`) |
| **PR #201** *(aperta)* | Copione demo S3, evidenze tecniche e `README` di avvio, già riallineati al codice di `823af4d`: **912 test** su `e84a5bc` | Aperta al 02/12 (`docs/s3-demo-evidenze`, head verificato `4323461`) | Copre `#179`, `#180`, `#181`; CI build e spike verdi, prova da clone pulito di un compagno già registrata nel [copione (§5)](https://github.com/SAD-2026-UNINA-Projects/picus-G04-NotSoSAD/blob/432346118d0e422cceeb6194bde4d967aa908c9b/docs/reviews/S3-copione-demo.md#5-prove-da-clone-pulito-181). Restano merge/accettazione e conferma del commit da presentare (`#179`) |
| **PR #208** *(integrata)* | Aggiornamento `owasp-java-html-sanitizer` a `20261110.1` (`CVE-2025-66021`) e test di regressione | Merge su `main` il **02/12 alle 14:03 CET**, commit `fa9ffe6` | Risolve Dependabot `#3`; **913 test** verdi anche nella [CI della PR #209](https://github.com/SAD-2026-UNINA-Projects/picus-G04-NotSoSAD/actions/runs/46888288771) sul merge di verifica `888393e` (codice di `fa9ffe6` + sola documentazione della #209) |

### 2.3 Issue aperte in `Iteration 3` e perimetri separati (`#70`, `US-29`–`US-35`)

- **Chiarimento di dominio aperto (`1` issue):** [#166](https://github.com/SAD-2026-UNINA-Projects/picus-G04-NotSoSAD/issues/166) (aggregati portale ministeriale `US-17`, classificata **MUST** in [S3-piano-finale.md](S3-piano-finale.md)).
- **Attività di review S3 (`8` issue):** [#178](https://github.com/SAD-2026-UNINA-Projects/picus-G04-NotSoSAD/issues/178)–[#185](https://github.com/SAD-2026-UNINA-Projects/picus-G04-NotSoSAD/issues/185), tutte aperte nello snapshot del burndown. La prova da clone pulito (`#181`) è già registrata nella PR `#201`, ancora aperta; vanno distinti preparazione delle evidenze, merge/accettazione e chiusura delle issue. Restano da verificare viste (`#184`), prova generale (`#183`) e svolgimento della review del 3 dicembre (`#185`).
- **Task tecnici e GDPR per eventuale rilascio reale (`11` issue):** `#157`–`#159`, `#169`, `#170`–`#176`, ancora presenti in `Iteration 3` ma **rinviati rispetto alla demo locale H2** secondo la decisione `K7` e il piano in [S3-piano-finale.md](S3-piano-finale.md) §4 e §6.
- **Nota su `#70` (*Stack MVP*):** è una baseline storica completata per la Review S2 (18/11) e chiusa formalmente su GitHub solo il 28/11; **non viene contata nell'incremento S3**.
- **Nota su `US-29`…`US-35` (`#191`–`#197`):** proposte di estensione post-MVP aperte il 30/11 senza validazione né stima, correttamente **escluse da `Iteration 3`** (nessun codice su `main`).

---

## 3. Incremento nuovo rispetto alla Review S2 e variazioni di scope

### 3.1 Confronto netto Baseline S2 vs Incremento S3

| Dimensione | Già presentato in S2 (`dbf39a9`, 20/11/2026) | Nuovo incremento S3 (baseline `823af4d` + fix `#208`, 02/12/2026) |
| --- | --- | --- |
| **Flusso core e accessi** | `US-01`–`US-03` (gestione manuale account, auth, RBAC e isolamento OPT), `US-04` (catalogo), `US-05` (offerta OPT), flusso richieste MVP completo `US-07` → `US-23` → `US-08a` → `US-09` → `US-11` | Nessuna duplicazione: il flusso richieste S2 resta la base; S3 aggiunge ranking avanzato (`US-08b`), mappe Campania, zoom sull'erogatore scelto e fix su menu/paginazione (`#133`) |
| **Erogatori e account** | Dichiarazione misure/capacità OPT (`US-05`) e creazione manuale (`US-01`) | Profilazione e contatti operatori pagati dal Banco (`US-06`, solo Banco) e import CSV da tracciato SAP provvisorio (`US-19` / `#2`) |
| **Comunicazioni** | Non presente (`ADR-007` solo accettata come decisione di baseline) | Modulo `communications` completo: invio singolo/massivo idempotente, testo formattato sanificato, gruppi con esclusioni (`US-24`), allegati sicuri (`US-13`), area destinatari (`US-12b/d`), notifiche/promemoria (`US-12c`), conferma e registro lettura CSV (`US-14`) |
| **Rendicontazione** | Non presente | Modulo `reporting` completo: ciclo trimestrale (`ADR-011`) con stato `Scaduta`, Sezione 1 (`US-21`), scheda operatore con isolamento ruoli (`US-15`, `US-16`), riepilogo ed export 3 CSV ministeriali (`US-17`), dashboard scadenze e solleciti (`US-18`), seed demo trimestri precedenti (`#200`) |
| **UI, architettura e qualità** | Interfaccia base S2, `ADR-001`–`ADR-008`, `462` test verdi | Ridisegno completo UI (`#149`), `ADR-009`–`ADR-012`, ottimizzazione CI `Persistence spike` (`#155`), ottimizzazione query/indici (`#187`, `#189`), **`912` test verdi sulla baseline `823af4d`** (`+450` rispetto a S2); **`913` dopo il fix `#208`** (`+451`) |

**Riconciliazione del conteggio test (riscontro del 02/12):** i numeri vanno letti insieme al commit e alla suite eseguita.

| Riferimento | Suite / conteggio | Evidenza e confronto |
| --- | --- | --- |
| `main` a `823af4d` | **912 test**, 0 fallimenti, errori o skipped | [Build and test 46766673303](https://github.com/SAD-2026-UNINA-Projects/picus-G04-NotSoSAD/actions/runs/46766673303/job/143069104309): log Surefire e soglie JaCoCo superate. È la baseline funzionale precedente al merge di `#208` |
| PR `#201`, build su `e84a5bc` | **912 test**, 0 fallimenti, errori o skipped | [Build and test 46882675314](https://github.com/SAD-2026-UNINA-Projects/picus-G04-NotSoSAD/actions/runs/46882675314/job/143465558952) verde; rispetto a `823af4d` cambia solo documentazione. I `858` test su `6a7cf6b` restano un dato storico, non il totale aggiornato |
| PR `#201`, spike su `e84a5bc` | **17 test di integrazione `*IT`**, separati dai 912 | [Persistence spike 46883371006](https://github.com/SAD-2026-UNINA-Projects/picus-G04-NotSoSAD/actions/runs/46883371006/job/143468030055) verde, modalità `--integration-only`; non cambia il conteggio Surefire della baseline |
| `main` dopo la PR `#208`, commit `fa9ffe6` | **913 test**, 0 fallimenti, errori o skipped | [PR #208](https://github.com/SAD-2026-UNINA-Projects/picus-G04-NotSoSAD/pull/208) integrata il 02/12 alle 14:03 CET: aggiunge un `@Test` in `RichTextPolicyTests`. La [CI #209, run 46888288771](https://github.com/SAD-2026-UNINA-Projects/picus-G04-NotSoSAD/actions/runs/46888288771/job/143485169736), verifica il merge `888393e` di #209 in `fa9ffe6`: solo documentazione aggiunta al codice di `main`, 913 test e soglie JaCoCo superate. Il +1 spiega lo scarto dalla baseline a 912 |

### 3.2 Variazioni di scope rilevanti nello Sprint S3

Rispetto alle **9 storie** convalidate il 20 novembre in [S2-registro-review.md](S2-registro-review.md), lo scope di `Iteration 3` è variato lungo quattro direttrici:

1. **Espansione funzionale guidata dal completamento del backlog iniziale (+9 issue integrate):** oltre a `US-06`, `US-08b` e al primo blocco `communications`, il gruppo ha integrato `US-12d` (`#147`), l'intero blocco `reporting` (`US-21`, `US-15`, `US-16`, `US-17`, `US-18`), l'import CSV (`US-19`), il fix UI (`#133`) e il restyling dell'interfaccia (`#149`), chiudendo tecnicamente tutte le 22 user story storiche.
2. **Inserimento e successivo rinvio motivato dei task produzione/GDPR (`+11` issue aperte):** `#157`–`#159`, `#169` e `#170`–`#176` sono state aggiunte a `Iteration 3` durante lo sprint per preparare l'eventuale esercizio reale, ma il [piano finale S3](S3-piano-finale.md) (§4, §6) le ha distinte dalla baseline demo locale H2 (`K7`) rinviandole a valle di una decisione esplicita su deploy e dati reali.
3. **Aggiunta delle attività formali di preparazione review (`+8` issue `#178`–`#185`) e del chiarimento `#166`:** inserite a fine sprint per tracciare esplicitamente evidenze, viste architetturali, copione demo, piano finale e prova generale.
4. **Esclusione delle nuove proposte `US-29`…`US-35` (`#191`–`#197`):** aperte il 30/11 ma tenute fuori da `Iteration 3` e dalla UI (`#149`) in attesa di prioritizzazione post-review.

---

## 4. Burndown S3 e limiti delle stime

I dati ufficiali provengono esclusivamente dal workflow automatico del branch `burndown` (nessun aggiornamento manuale del grafico):

- **Pagina consuntiva automatica (snapshot verificato):** [burndown-S3.md](https://github.com/SAD-2026-UNINA-Projects/picus-G04-NotSoSAD/blob/8aeb37d/burndown-S3.md) (rilevazione del **2 dicembre 2026**, commit `8aeb37d`, workflow [Burndown #46814545200](https://github.com/SAD-2026-UNINA-Projects/picus-G04-NotSoSAD/actions/runs/46814545200))
- **Grafico dello stesso snapshot:** [burndown-S3.png](https://github.com/SAD-2026-UNINA-Projects/picus-G04-NotSoSAD/blob/8aeb37d/burndown-S3.png)
- **Serie giornaliera dello stesso snapshot:** [burndown-S3.csv](https://github.com/SAD-2026-UNINA-Projects/picus-G04-NotSoSAD/blob/8aeb37d/burndown-S3.csv)

### 4.1 Numeri rilevati al 02/12/2026

| Metrica (`Iteration 3`: 20/11 – 03/12/2026) | Valore rilevato | Scomposizione |
| --- | :---: | --- |
| **Totale in `Iteration 3`** | **63 punti** su **38 issue** | `9` issue con `Estimate` (`34` pt totali: `#8`=5, `#12`=5, `#15`=1, `#16`=5, `#17`=5, `#18`=5, `#124`=3, `#125`=2, `#126`=3) + `29` issue senza stima (contate `1` pt ciascuna) |
| **Completate (`Done` al 02/12)** | **43 punti** su **18 issue** | `9` issue con `Estimate` (`34` pt: `#8`, `#12`, `#15`, `#16`, `#17`, `#18`, `#124`, `#125`, `#126`) + `9` issue senza stima (`9` pt: `#2`, `#19`, `#20`, `#21`, `#22`, `#23`, `#133`, `#147`, `#149`) |
| **Lavoro rimasto al 02/12** | **20 punti** su **20 issue** | **`11` pt** task produzione/GDPR rinviati (`#157`–`#159`, `#169`, `#170`–`#176`) + **`8` pt** task review S3 (`#178`–`#185`) + **`1` pt** chiarimento `#166` (`US-17`) · **`0` storie applicative core aperte** |
| **Andamento reale vs ideale** | `63 → 39 → 38 → 33 → 27 → 24 → 21 → 20` | Discese principali il `23/11` (`-24` pt, blocco `communications` + `US-08b`), `25–27/11` (`-14` pt, `US-14` e avvio/export `reporting`), `01–02/12` (`-4` pt, `#2`, `#21`, `#133`, `#149`). Ideale al `02/12`: `4.85` pt |

**Riscontro riga per riga sullo snapshot `8aeb37d`:** le 38 righe della tabella «Issue dello Sprint» confermano `9` issue stimate per `34` pt e `29` senza stima per `29` pt: `34 + 29 = 63`. Le `18` righe `Done` sommano `43` pt; le altre `20` sommano `20` pt (`43 + 20 = 63`). Queste ultime corrispondono esattamente agli `11` task rinviati, alle `8` attività di review e a `#166`. Verificata anche la serie giornaliera e il valore ideale `4.85` al 02/12. La chiusura di `#149` è il **02/12** nel fuso `Europe/Rome`, coerentemente con l'ultima discesa `21 → 20`.

### 4.2 Limiti noti delle stime e del burndown

1. **Stime mancanti su 29 issue su 38 (76%):** poiché il generatore assegna `1` punto di default alle issue prive di `Estimate`, storie ad alta complessità come `US-15`, `US-16`, `US-17`, `US-18`, `US-19`, `US-21` e il rework `#149` pesano quanto un singolo micro-task. L'azione A1 della retrospettiva S1 (stima atomica ≤ 5 pt) è stata applicata solo sul nucleo iniziale di 9 storie.
2. **Non confrontabilità diretta con i 70–75 pt di S2:** i `43` punti completati al 02/12 sottostimano fortemente l'incremento effettivo di S3 (che ha portato la suite da 462 a 912 test sulla baseline funzionale e a 913 dopo il fix `#208`, introducendo due interi moduli e la nuova UI).
3. **Scope attuale e data di chiusura:** come documentato in [reviews/README.md](README.md), il grafico ricostruisce i giorni indietro rispetto allo **scope attuale** sulla board (senza tracciare quando `#157`–`#185` siano state aggiunte a Sprint iniziato) e scala il residuo alla data di chiusura su GitHub (fuso `Europe/Rome`), non al momento dello sviluppo o del merge delle singole PR.

---

## 5. Audit e azioni di allineamento su Project GR-04 (`Project #13`)

**Verifica documentale, non verifica live della board:** il piano è stato ricontrollato rispetto allo [snapshot automatico `8aeb37d`](https://github.com/SAD-2026-UNINA-Projects/picus-G04-NotSoSAD/blob/8aeb37d/burndown-S3.md), al [piano finale S3 (§4 e §6)](S3-piano-finale.md) e ai residui riportati nelle sezioni precedenti. L'export conferma la presenza in `Iteration 3` delle 11 issue rinviate, di `#166` e di `#178`–`#185`, nonché le 29 stime mancanti; le cinque issue tecniche del punto 2 non compaiono nell'elenco. Non certifica eventuali cambiamenti successivi allo snapshot né l'assenza di tali issue dal Project nel suo complesso.

**Tutte e quattro le azioni sotto restano aperte e da eseguire.** In questa sessione non è disponibile l'accesso diretto al Project #13 e non sono stati modificati `Status`, `Iteration` o `Estimate`. Le proposte richiedono validazione esplicita del Product Owner e applicazione da parte di un membro con i permessi necessari; il merge della documentazione non equivale al loro completamento.

| Intervento su Project GR-04 | Elementi coinvolti | Regola da rispettare | Responsabile | Stato |
| --- | --- | --- | --- | --- |
| **1. Pulizia perimetro `Iteration 3`** | `#157`–`#159`, `#169`, `#170`–`#176` (11 task produzione/GDPR) | Rimuovere da `Iteration 3` spostandole in backlog / iterazione futura (coerente con i rinvii di [S3-piano-finale.md](S3-piano-finale.md)) per rappresentare il perimetro concordato dal PO; conservare il riferimento allo snapshot originale da `63` pt, perché la rigenerazione ricostruisce anche il passato sul nuovo scope | PO + SM (`Gaggu097`) | **Aperto — da validare e applicare** |
| **2. Allineamento task tecnici S3 assenti da `Iteration 3`** | `#143`, `#155`, `#164`, `#200`, `#205` (chiuse durante S3) | Decidere con il PO se associarle a `Iteration 3` per completezza storica del consuntivo | PO + SM | **Aperto — da validare e applicare** |
| **3. Stati senza chiusure premature** | `#2` (`US-19`), `#21` (`US-16`), `#22` (`US-17`), `#166`, `#178`–`#185` | Mantenere **aperte** `#166` e `#178`–`#185` fino a verifica e accettazione; in review confermare se `#2`, `#21` e `#22` restano accettate con residuo tracciato in `#166`, `OQ-05`, `#173`/`#174`/`#176` oppure se riaprire follow-up dedicati | PO (`Matteo Navato`) + team | **Aperto — da validare e applicare** |
| **4. Campo `Estimate` e rigenerazione burndown** | 29 issue senza stima (di cui 9 `Done` e 20 `Todo/Ready`) | Concordare con il PO se integrare le stime sulle issue storiche chiuse (`US-15`…`US-21`, `#149`) e applicare le stime proposte in [S3-piano-finale.md](S3-piano-finale.md) §6 per `#178`–`#185`; solo dopo l'aggiornamento sulla board rilanciare il workflow automatico `Burndown` (nessuna modifica manuale su `burndown`) | PO + SM | **Aperto — da validare e applicare** |

### Passi residui per chiudere `#178`

- [ ] Azione 1: approvare e applicare il perimetro di `Iteration 3`.
- [ ] Azione 2: decidere e applicare l'eventuale associazione delle cinque issue tecniche.
- [ ] Azione 3: verificare gli stati e registrare l'accettazione o i follow-up dei residui.
- [ ] Azione 4: concordare e applicare `Estimate`, poi rigenerare il burndown.
- [ ] Confermare con PO e team nella review del 3 dicembre la sintesi consuntiva di Sprint Goal (§1) e i residui reali di `#2`, `#21`, `#22`/`#166`.
- [ ] Applicare e verificare gli allineamenti concordati su [Project GR-04](https://github.com/orgs/SAD-2026-UNINA-Projects/projects/13) (`Status`, `Iteration`, `Estimate`), quindi eseguire una run del workflow automatico `Burndown`.
- [ ] Registrare esito e link finali in [S3-preparazione-review.md](S3-preparazione-review.md) insieme a `#185`.
