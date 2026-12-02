# S3 — Evidenze di test, gestione errori, build e integrazione (aggiornate al 02/12/2026)

Evidenze per [#180](https://github.com/SAD-2026-UNINA-Projects/picus-G04-NotSoSAD/issues/180), raccolte sullo **stesso codice** della prova del [copione della demo S3](S3-copione-demo.md) (#179). Le misure riguardano solo questo commit. Le misure del 01/12 su `6a7cf6b` e quelle di S2 sono riportate a parte come storiche e non valgono per la versione della terza review. Partecipanti, feedback e approvazioni della review restano da registrare in [S3-preparazione-review.md](S3-preparazione-review.md).

## 1. Versione e ambiente

| Voce | Valore |
|---|---|
| Commit | `e84a5bc0b338f6e1502c398924d117f73fc55dd5` (branch `docs/s3-demo-evidenze`, PR #201, 02/12/2026 13:13 CET). Rispetto a `main` al commit `823af4d` (merge della PR #207, 02/12/2026 00:07 CET) cambiano solo `README.md` e `docs/reviews/`: il codice è quello di `823af4d` |
| Ambiente locale | Windows 11, OpenJDK **21.0.13** (Temurin), Maven **3.9.16**, Spring Boot **3.5.6**, H2 in memoria |
| Comando | `mvn --batch-mode --no-transfer-progress clean verify` |
| Esecuzione | 02/12/2026, 13:38:24–13:42:09 CET |
| Esito | **BUILD SUCCESS** in 3 min 45 s: **912 test** in 123 classi, **0 fallimenti, 0 errori, 0 skipped** |

La prova del copione (02/12, 13:10–13:12 CET) usa il jar di una build identica dello stesso codice (merge `bf0c511`, 912 test, BUILD SUCCESS in 3 min 46 s), avviato con `java -jar target/picus-0.0.1-SNAPSHOT.jar` in un processo nuovo con un database H2 nuovo. Avvio in 7,6 s.

**Come leggere i conteggi dopo la baseline.** I **912 test** sopra appartengono al codice di `823af4d` / `e84a5bc`: non sono un conteggio permanente di `main`. Il successivo merge della PR **#208** (`fa9ffe6`) aggiunge un test in `RichTextPolicyTests`; la [CI della #209, run 46888288771](https://github.com/SAD-2026-UNINA-Projects/picus-G04-NotSoSAD/actions/runs/46888288771/job/143485169736), sul merge di verifica `888393e` (codice di `fa9ffe6` più sola documentazione), registra **913 test**, zero fallimenti/errori/skipped e soglie JaCoCo superate. Questo non modifica retroattivamente le misure locali e la copertura del presente rapporto. Per il commit definitivo della demo vanno registrati il suo conteggio e l'eventuale scostamento; **#179 resta aperta** fino alla conferma della versione da presentare.

## 2. Copertura e test di architettura

Dal report JaCoCo della build del §1 (`target/site/jacoco/jacoco.csv`, bundle di 276 classi):

| Misura | Coperto / totale | Percentuale | Soglia in `pom.xml` | Esito |
|---|---|---|---|---|
| Linee | 5327 / 5745 | **92,72%** | 85% | rispettata |
| Rami | 1871 / 2406 | **77,76%** | 70% | rispettata |

Maven conferma «All coverage checks have been met». ArchUnit e contratti API sono passati: `ProductionArchitectureTests` (9 test, dependency rule tra moduli e livelli, ADR-011) e `ApiContractsTests` (14 test, firme dei pacchetti `api`). `RoleAccessMatrixTests` ha eseguito 87 casi.

**Misure storiche, da non attribuire a questo commit:**

| Data | Commit | Test | Linee | Rami | Fonte |
|---|---|---|---|---|---|
| 15/11/2026 | `bda1890` (S2) | 241 ordinari + 16 di integrazione | 96,37% | 88,37% | [evidenze S2](S2-evidenze-demo-2026-11-15.md) |
| 01/12/2026 | `6a7cf6b` | 858 in 113 classi | 94,54% (4938 / 5223) | 79,66% (1739 / 2183) | versione precedente di questo file |

Da `6a7cf6b` a `823af4d` sono entrati la nuova interfaccia (#149), lo stato Scaduta e il selettore anno/trimestre (#202), i seed dei trimestri precedenti (#200) e le correzioni del menu account (#177): 54 test in più. Linee e rami scendono di circa 2 punti e restano sopra la soglia.

## 3. Matrice requisito → test → risultato

Risultati della build del §1. I numeri dei passi sono quelli del [copione](S3-copione-demo.md) aggiornato al 02/12. «Errori» indica i casi negativi verificati dentro la classe.

| Requisito, passo della demo | Test | Esito | Cosa verifica, casi d'errore inclusi |
|---|---|---|---|
| US-18: dashboard, sollecito preparato e non inviato (passi 1–3) | `BancoSheetsReminderFlowTests` | 9/9 ✅ | Solo chi non ha inviato viene sollecitato; nessun sollecito per il trimestre corrente; nessuno da sollecitare quando tutti hanno inviato; il sollecito dalla scrivania apre il trimestre chiuso che conta (nuovo); CSRF obbligatorio su `/prefill`; nessun operatore spuntato → rifiuto; filtro di stato sconosciuto → 400 |
| US-12/US-14: apertura distinta dalla conferma (passi 4, 5, 7) | `CommunicationReadReceiptFlowTests` | 6/6 ✅ | La prima conferma resta con data e account; la conferma senza apertura registra anche l'apertura; la percentuale conta solo le conferme; un'altra OPT riceve un 404 uniforme; solo i destinatari confermano; CSRF |
| US-14: conferma ripetuta o concorrente | `ConcurrentReadConfirmationTests` | 1/1 ✅ | Conferme concorrenti dello stesso destinatario conservano una sola conferma |
| US-15: bozza, invio, sola lettura (passi 6, 8) | `OperatorQuarterlySheetFlowTests` | 3/3 ✅ | Anonimo → login; isolamento tra due operatori; bozza privata per il Banco; reinvio identico idempotente; reinvio con dati diversi e bozza dopo l'invio rifiutati con messaggio; totali Banco invariati dopo il reinvio rifiutato (60.00 = 40 + 20); ruoli 403, CSRF, trimestre non valido 400; invio nel trimestre corrente o futuro bloccato senza HTTP 500 |
| US-21: dati quantitativi OPT (dati di contorno del riepilogo, passo 9) | `SectionOneFlowTests` | 4/4 ✅ | Bozza e invio, aggregazione su più OPT (15 + 7 = 22, con il reinvio da 99 rifiutato); API pubblica senza dati personali; ruoli, CSRF, trimestre non valido o futuro senza HTTP 500 |
| US-17: riepilogo e CSV (passi 9–10) | `QuarterlySummaryFlowTests` | 9/9 ✅ | 200 al Banco, 403 agli altri ruoli; trimestre malformato 400; selettore anno e trimestre, con trimestre 5 → 400 (nuovo); trimestre futuro vuoto e non in errore; tre CSV con `Content-Type` e `Content-Disposition`; sezione sconosciuta 404; bozze e dati personali assenti da pagina e CSV |
| US-17: formato CSV (passo 10) | `QuarterlySummaryCsvTests` | 10/10 ✅ | BOM, `;`, CRLF; decimali con la virgola; quoting; neutralizzazione della formula injection; vista vuota con la sola intestazione |
| Dati della demo | `DemoReportingInitializerTests` | 2/2 ✅ | Il seed crea i tre trimestri chiusi precedenti ed è idempotente; i dati compaiono in tutte le pagine di rendicontazione e nei CSV |

## 4. Gestione degli errori

**Coperto e verificato.**

- **Dati non validi:** trimestri malformati e valori fuori intervallo del selettore restituiscono 400. Trimestri correnti o futuri sono bloccati con un messaggio nella pagina, mai con HTTP 500. Un sollecito senza destinatari spuntati viene rifiutato.
- **Accesso negato e isolamento:** i ruoli non autorizzati ricevono 403, una comunicazione di altri risponde 404 uniforme, il CSRF è obbligatorio sulle scritture. Nella prova manuale del 02/12 `operatore-opt` ha ricevuto 404 su `/communications/<id>` dell'operatore e 403 su `/banco/reporting/summary` e sul CSV, con «Accesso negato a GET /banco/reporting/summary per l'utente operatore-opt» nel log.
- **Scheda già inviata e invio ripetuto:** un reinvio identico è idempotente, un reinvio con dati diversi o una bozza dopo l'invio danno un errore esplicito. Nella prova manuale, dopo l'invio, il modulo non offre più «Salva bozza» né «Firma e invia al Banco».
- **Conferma ripetuta:** la prima conferma viene conservata, anche con richieste concorrenti.
- **Scritture parziali:** sono verificate solo in modo indiretto. Dopo un reinvio rifiutato i totali del Banco restano quelli attesi (scheda: 60.00; dati quantitativi: 22), quindi il dato rifiutato non è stato salvato. I vincoli univoci e gli invii concorrenti sono provati da `OperatorQuarterlySheetConcurrencyTests` (1/1) e `SectionOneConcurrencyTests` (1/1). **Non c'è** un test che conti le righe a database dopo ogni input non valido.

**Non provato.** Non è stato provato il caricamento di allegati non validi durante la demo: è coperto da `CommunicationAttachment*Tests` ma è fuori da questo scenario. Non sono state provate richieste simultanee dal browser né attacchi oltre CSRF e controllo dei ruoli.

## 5. Indisponibilità delle dipendenze

Le due prove manuali sono state eseguite il 02/12 sul jar della build del §1, ciascuna in un processo separato.

| Dipendenza | Comportamento osservato | Stato della prova |
|---|---|---|
| **SMTP non configurato** (caso della demo) | `MailResetLinkSender` non invia e scrive nel log `SMTP non configurato: link di reset per …`. Le comunicazioni US-12/US-14 non usano email: sono solo nella Web App | **Testato** da `MailResetLinkSenderTests.withoutSmtpSendDoesNotThrow` (2/2) |
| **SMTP configurato ma irraggiungibile** | Avvio con `SPRING_MAIL_HOST=127.0.0.1`, `SPRING_MAIL_PORT=9` (nessun server). L'applicazione parte. Una richiesta di reset per un account **esistente** risponde **HTTP 500** in 0,3 s, con `MailSendException: Mail server connection failed … Couldn't connect to host, port: 127.0.0.1, 9; timeout -1` nel log. Per un'email **inesistente** risponde 200 con la pagina di conferma. Dopo l'errore l'applicazione continua a rispondere (`/login` 200). `requestReset` è `@Transactional`, quindi l'eccezione annulla anche il salvataggio del token | **Provato a mano, difetto confermato.** Due problemi: l'utente vede un errore invece di un messaggio controllato, e la differenza 500/200 rivela se un account esiste, contro la regola «la risposta è sempre la stessa» del controller. Con `timeout -1` un server che non risponde (invece di rifiutare la connessione) potrebbe bloccare la richiesta: **non provato** |
| **Database non disponibile all'avvio** | Avvio con `SPRING_DATASOURCE_URL=jdbc:h2:tcp://127.0.0.1:9/./picus-non-esiste`. Dopo circa 10 s il processo termina con **exit code 1**: `Connection refused`, «Failed to initialize JPA EntityManagerFactory», «Application run failed». La porta HTTP non viene mai aperta, quindi non ci sono pagine parziali | **Provato a mano.** Non c'è un test automatico |
| **Database che cade a runtime** | Con H2 in memoria il database vive nel processo e non può cadere da solo | **Non provato.** Riguarda il futuro database esterno (ADR-004); non lo si dichiara testato sulla base della sola configurazione |

## 6. Integrazione continua

- **Build and test** sul commit `e84a5bc` (pull request #201): [run 46882675314](https://github.com/SAD-2026-UNINA-Projects/picus-G04-NotSoSAD/actions/runs/46882675314/job/143465558952), **successo**, 02/12/2026 13:35–13:39 CET. Esegue `mvn --batch-mode --no-transfer-progress verify` con Temurin 21 su Ubuntu e conta gli stessi **912 test**, 0 fallimenti, errori o skipped, con le soglie JaCoCo rispettate.
- **Build and test** sul commit `823af4d` (push su `main`): [run 46766673303](https://github.com/SAD-2026-UNINA-Projects/picus-G04-NotSoSAD/actions/runs/46766673303/job/143069104309), **successo**, 02/12/2026 00:07–00:10 CET, **912 test**.
- **Persistence spike** sul commit `e84a5bc`, avviato a mano (`gh workflow run persistence-spike.yml --ref docs/s3-demo-evidenze`) perché la PR #201 tocca solo documentazione e il filtro dei path non lo avvia: [run 46883371006](https://github.com/SAD-2026-UNINA-Projects/picus-G04-NotSoSAD/actions/runs/46883371006/job/143468030055), **successo**, 13:40–13:41 CET. Esegue `python3 tools/spike/run_persistence_spike.py --integration-only` su `postgres:18.7` (PostgreSQL 18.7 Debian), solo i test Failsafe `*IT`: `PostgresFifoIT` 7, `H2PersistenceSpikeIT` 5 e `PostgresPersistenceSpikeIT` 5, cioè **17 test**, 0 errori, fallimenti o skipped. Le credenziali del database temporaneo derivano dalla run e non compaiono nel riepilogo.
- **Filtro dei path dello spike sulle PR:** `pom.xml`, `domain/**`, `infrastructure/**`, `application*`, `db/**`, `geo/*.csv`, `*IT.java`, `picus/spike/**`, `AbstractFifoContract.java`, `tools/spike/**` e il workflow stesso. Una PR che tocca solo controller, template, `application/**` o documentazione non lo avvia. Le run dello spike delle PR #202, #203 (issue #200) e #207, che toccano questi path, sono tutte riuscite.
- **Limiti della prova PostgreSQL per communications e reporting:** su PostgreSQL vengono create tutte le tabelle, incluse quelle di communications e reporting. `AbstractPersistenceSpike` però **verifica solo l'esistenza** delle tabelle di reporting (`section_one_*`, `operator_quarterly_sheet*`) e **non verifica** quelle di communications. Lettura e scrittura su PostgreSQL sono provate solo per richieste, proposte, notifiche ed erogatori. Le conferme di lettura concorrenti e gli invii concorrenti delle schede sono provati solo su H2. I file dello spike non sono cambiati da `6a7cf6b`.
- **Non c'è stato nessun blocco.** Il ruleset `protect-main` non richiede check obbligatori ([preparazione S3](S3-preparazione-review.md)): il verde della CI resta un obbligo della Definition of Done, non un vincolo tecnico.

## 7. Limiti e attività per il piano finale

1. **SMTP configurato ma irraggiungibile (difetto confermato il 02/12):** `PasswordResetService.requestReset` non intercetta `MailException`. Va restituita la stessa pagina di conferma anche quando l'invio fallisce, scrivendo l'errore nel log, e va impostato un timeout SMTP (`spring.mail.properties.mail.smtp.connectiontimeout`/`timeout`). Serve un test che simuli il fallimento del `JavaMailSender`.
2. **Database non raggiungibile all'avvio:** il comportamento è corretto (l'avvio fallisce senza aprire la porta) ma è provato solo a mano. Un test automatico è facoltativo finché si usa H2 in memoria.
3. **Round-trip PostgreSQL per communications e reporting:** estendere `AbstractPersistenceSpike` con una scrittura e rilettura di una comunicazione con conferma e di una scheda inviata, e aggiungere le tabelle di communications all'asserzione sullo schema.
4. **Scritture parziali:** un'asserzione esplicita sul numero di righe dopo un input rifiutato renderebbe diretta la verifica, oggi indiretta.
5. **Copertura dei rami:** 77,76%, in calo di circa 2 punti rispetto al 01/12. È sopra la soglia del 70%, ma va controllata prima di aggiungere altro codice demo non testato.
6. MockMvc non sostituisce la prova nel browser: per questo scenario la prova nel browser e quella da clone pulito (#181) sono nel [copione](S3-copione-demo.md). Accessibilità, carico (QS-06) e durabilità restano fuori dal perimetro.
