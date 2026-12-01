# S3 — Evidenze di test, gestione errori, build e integrazione (01/12/2026)

Evidenze per [#180](https://github.com/SAD-2026-UNINA-Projects/picus-G04-NotSoSAD/issues/180), raccolte sullo **stesso commit** della prova del [copione della demo S3](S3-copione-demo.md) (#179). Le misure riguardano solo questo commit. I numeri storici sono riportati a parte e non valgono per la versione della terza review. Partecipanti, feedback e approvazioni della review restano da registrare in [S3-preparazione-review.md](S3-preparazione-review.md).

## 1. Versione e ambiente

| Voce | Valore |
|---|---|
| Commit | `6a7cf6b8c7ab76ea7f4f05bd2663d976b526e120` (`main`, merge della PR #189, 01/12/2026 12:05 CET) |
| Ambiente locale | Windows 11, OpenJDK **21.0.13** (Temurin), Maven **3.9.16**, Spring Boot **3.5.6**, H2 in memoria |
| Comando | `mvn --batch-mode --no-transfer-progress clean verify` |
| Esecuzione | 01/12/2026, 15:49:33–15:51:46 CET |
| Esito | **BUILD SUCCESS** in 2 min 11 s: **858 test** in 113 classi, **0 fallimenti, 0 errori, 0 skipped** |

L'avvio per la prova manuale usa il jar prodotto da questa build (`java -jar target/picus-0.0.1-SNAPSHOT.jar --server.address=127.0.0.1`), con un processo nuovo e un database H2 nuovo. Avvio in 9,0 s alle 15:52:44 CET.

## 2. Copertura e test di architettura

Dal report JaCoCo della stessa build (`target/site/jacoco`, bundle di 262 classi):

| Misura | Coperto / totale | Percentuale | Soglia in `pom.xml` | Esito |
|---|---|---|---|---|
| Linee | 4938 / 5223 | **94,54%** | 85% | rispettata |
| Rami | 1739 / 2183 | **79,66%** | 70% | rispettata |

Maven conferma «All coverage checks have been met». ArchUnit e contratti API sono passati: `ProductionArchitectureTests` (9 test, dependency rule tra moduli e livelli, ADR-011) e `ApiContractsTests` (13 test, firme dei pacchetti `api`). `RoleAccessMatrixTests` ha eseguito 87 casi.

**Misure storiche, da non attribuire a questo commit:** S2 su `bda1890` (15/11) contava 241 test ordinari e 16 di integrazione, con linee al 96,37% e rami all'88,37% ([evidenze S2](S2-evidenze-demo-2026-11-15.md)). La PR #177 dichiarava 810 test sul proprio ramo. Il calo dei rami (dall'88% a meno dell'80%) accompagna la crescita del codice da S2 e resta sopra la soglia del 70%.

## 3. Matrice requisito → test → risultato

Risultati della build del §1. «Errori» indica i casi negativi verificati dentro la classe.

| Requisito, passo della demo | Test | Esito | Cosa verifica, casi d'errore inclusi |
|---|---|---|---|
| US-18: dashboard, sollecito preparato e non inviato (passi 1–3) | `BancoSheetsReminderFlowTests` | 8/8 ✅ | Solo chi non ha inviato viene sollecitato; nessun sollecito per il trimestre corrente; nessuno da sollecitare quando tutti hanno inviato; CSRF obbligatorio su `/prefill`; nessun operatore spuntato → rifiuto; filtro di stato sconosciuto → 400 |
| US-12/US-14: apertura distinta dalla conferma (passi 4–6, 8) | `CommunicationReadReceiptFlowTests` | 6/6 ✅ | La prima conferma resta con data e account; la conferma senza apertura registra anche l'apertura; la percentuale conta solo le conferme; un'altra OPT riceve un 404 uniforme; solo i destinatari confermano; CSRF |
| US-14: conferma ripetuta o concorrente | `ConcurrentReadConfirmationTests` | 1/1 ✅ | Conferme concorrenti dello stesso destinatario conservano una sola conferma |
| US-15: bozza, invio, sola lettura (passi 0.4, 7, 9) | `OperatorQuarterlySheetFlowTests` | 3/3 ✅ | Anonimo → login; isolamento tra due operatori; bozza privata per il Banco; reinvio identico idempotente; reinvio con dati diversi e bozza dopo l'invio rifiutati con messaggio; totali Banco invariati dopo il reinvio rifiutato (60.00 = 40 + 20); ruoli 403, CSRF, trimestre non valido 400; invio nel trimestre corrente o futuro bloccato senza HTTP 500 |
| US-21: Sezione 1 OPT (dati di contorno del riepilogo) | `SectionOneFlowTests` | 4/4 ✅ | Bozza e invio, aggregazione su più OPT (15 + 7 = 22, con il reinvio da 99 rifiutato); API pubblica senza dati personali; ruoli, CSRF, trimestre non valido o futuro senza HTTP 500 |
| US-17: riepilogo e CSV (passi 10–11) | `QuarterlySummaryFlowTests` | 8/8 ✅ | 200 al Banco, 403 agli altri ruoli; trimestre malformato 400; trimestre futuro vuoto e non in errore; tre CSV con `Content-Type` e `Content-Disposition`; sezione sconosciuta 404; bozze e dati personali assenti da pagina e CSV |
| US-17: formato CSV | `QuarterlySummaryCsvTests` | 10/10 ✅ | BOM, `;`, CRLF; decimali con la virgola; quoting; neutralizzazione della formula injection; vista vuota con la sola intestazione |

## 4. Gestione degli errori

**Coperto e verificato.**

- **Dati non validi:** trimestri malformati restituiscono 400. Trimestri correnti o futuri sono bloccati con un messaggio nella pagina, mai con HTTP 500. Un sollecito senza destinatari spuntati viene rifiutato.
- **Accesso negato e isolamento:** i ruoli non autorizzati ricevono 403, una comunicazione di altri risponde 404 uniforme, il CSRF è obbligatorio sulle scritture. Nella prova manuale `operatore-opt` ha ricevuto 404 su `/communications/<id>` dell'operatore e 403 su `/banco/reporting/summary` e sul CSV, con «Accesso negato» nel log.
- **Scheda già inviata e invio ripetuto:** un reinvio identico è idempotente, un reinvio con dati diversi o una bozza dopo l'invio danno un errore esplicito. Nella prova manuale, dopo l'invio, il modulo non offre più azioni di scrittura.
- **Conferma ripetuta:** la prima conferma viene conservata, anche con richieste concorrenti.
- **Scritture parziali:** sono verificate solo in modo indiretto. Dopo un reinvio rifiutato i totali del Banco restano quelli attesi (scheda: 60.00; Sezione 1: 22), quindi il dato rifiutato non è stato salvato. I vincoli univoci e gli invii concorrenti sono provati da `OperatorQuarterlySheetConcurrencyTests` e `SectionOneConcurrencyTests`. **Non c'è** un test che conti le righe a database dopo ogni input non valido.

**Non provato.** Non è stato provato il caricamento di allegati non validi durante la demo: è coperto da `CommunicationAttachment*Tests` ma è fuori da questo scenario. Non sono state provate richieste simultanee dal browser né attacchi oltre CSRF e controllo dei ruoli.

## 5. Indisponibilità delle dipendenze

| Dipendenza | Comportamento | Stato della prova |
|---|---|---|
| **SMTP non configurato** (caso della demo) | `MailResetLinkSender` non invia e scrive nel log `SMTP non configurato: link di reset per …`. Le comunicazioni US-12/US-14 non usano email: sono solo nella Web App | **Testato** da `MailResetLinkSenderTests.withoutSmtpSendDoesNotThrow` (2/2) |
| **SMTP configurato ma irraggiungibile** | `PasswordResetService.requestReset` chiama `send` senza intercettare `MailException`: la richiesta di reset fallirebbe con un errore | **Non provato.** Rilevato solo leggendo il codice, da verificare e decidere nel piano finale (AB-04) |
| **Database non disponibile** | Con H2 in memoria il database vive nel processo: se manca, l'applicazione non parte. Con un URL esterno irraggiungibile (`SPRING_DATASOURCE_URL`) l'avvio fallisce alla creazione dell'`EntityManagerFactory` | **Non provato.** Non ci sono test per una caduta del database a runtime; non lo si dichiara testato sulla base della sola configurazione |

## 6. Integrazione continua

- **Build and test** sul commit `6a7cf6b` (push su `main`): [run 46633008296](https://github.com/SAD-2026-UNINA-Projects/picus-G04-NotSoSAD/actions/runs/46633008296/job/142592164765), **successo**, 01/12/2026 12:05–12:08 CET. Esegue `mvn --batch-mode --no-transfer-progress verify` con Temurin 21 su Ubuntu e conta gli stessi **858 test**, 0 fallimenti, errori o skipped.
- **Persistence spike** sullo stesso commit, avviato a mano (`gh workflow run persistence-spike.yml --ref main`) perché il workflow non parte sui push a `main`: [run 46671920876](https://github.com/SAD-2026-UNINA-Projects/picus-G04-NotSoSAD/actions/runs/46671920876/job/142729194446), **successo**, 15:50–15:51 CET. Esegue `python3 tools/spike/run_persistence_spike.py --integration-only` su `postgres:18.7` (PostgreSQL 18.7 Debian), solo i test Failsafe `*IT`: `PostgresFifoIT` 7, `H2PersistenceSpikeIT` 5 e `PostgresPersistenceSpikeIT` 5, cioè **17 test**, 0 errori, fallimenti o skipped. Il database temporaneo è stato rimosso e le credenziali non compaiono nel riepilogo.
- **Filtro dei path dello spike sulle PR:** `pom.xml`, `domain/**`, `infrastructure/**`, `application*`, `db/**`, `geo/*.csv`, `*IT.java`, `picus/spike/**`, `AbstractFifoContract.java`, `tools/spike/**` e il workflow stesso. Una PR che tocca solo controller, template o `application/**` non lo avvia: per questo la prova su `6a7cf6b` è stata avviata a mano.
- **Limiti della prova PostgreSQL per communications e reporting:** su PostgreSQL vengono create tutte le tabelle, incluse `communications`, `communication_recipients`, `section_one_*` e `operator_quarterly_sheet*`, come registrato nel riepilogo della run. Il test però **verifica solo l'esistenza** delle tabelle di reporting e **non verifica** quelle di communications. Lettura e scrittura su PostgreSQL sono provate solo per richieste, proposte, notifiche ed erogatori. Le conferme di lettura concorrenti e gli invii concorrenti delle schede sono provati solo su H2.
- **Non c'è stato nessun blocco.** Il ruleset `protect-main` non richiede check obbligatori ([preparazione S3](S3-preparazione-review.md)): il verde della CI resta un obbligo della Definition of Done, non un vincolo tecnico.

## 7. Limiti e attività per il piano finale

1. **Test di caduta delle dipendenze:** manca un test per SMTP configurato ma irraggiungibile, per il quale va decisa la gestione dell'errore nel reset. Manca anche un test che documenti il comportamento con il database non raggiungibile all'avvio.
2. **Round-trip PostgreSQL per communications e reporting:** estendere `AbstractPersistenceSpike` con una scrittura e rilettura di una comunicazione con conferma e di una scheda inviata, e aggiungere le tabelle di communications all'asserzione sullo schema.
3. **Scritture parziali:** un'asserzione esplicita sul numero di righe dopo un input rifiutato renderebbe diretta la verifica, oggi indiretta.
4. **Prova da clone pulito di un compagno (#181):** è ancora da registrare, con data, versione ed esito.
5. MockMvc non sostituisce la prova nel browser: per questo scenario la prova nel browser è nel [copione](S3-copione-demo.md). Accessibilità, carico (QS-06) e durabilità restano fuori dal perimetro.
