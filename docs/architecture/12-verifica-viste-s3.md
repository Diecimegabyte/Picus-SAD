# Verifica delle viste sull'incremento S3

> **02/12/2026** · Issue [#184](https://github.com/SAD-2026-UNINA-Projects/picus-G04-NotSoSAD/issues/184) (S3-REV-03) · Commit verificato: `823af4ddf6d7a41cb02581dd649a1dae6bde7ede` (`main`, merge della PR #207) · Stato: **da far rivedere ai referenti dei moduli**.
>
> Confronta le tre viste con il software: package e import, contratti, configurazione e percorso eseguito. Se alla review si presenta un commit diverso, vanno ripetuti i controlli del §3 e del §4.
>
> **Dopo la verifica:** [#211](https://github.com/SAD-2026-UNINA-Projects/picus-G04-NotSoSAD/issues/211) ha cambiato codice (menu del Banco e `reporting`). I numeri del §3 e il percorso del §4 restano quelli di `823af4d`; gli esiti con la modifica sono nella PR di #211.

## 1. Esito in tre righe

- **L'architettura regge.** È ancora un monolite modulare con gli stessi livelli e senza cicli. I moduli sono passati da cinque a sette, dentro lo stesso `picus.jar`.
- **Le viste erano rimaste indietro, non il codice.** C&C e Deployment descrivevano previsioni dell'11/11. Ora descrivono ciò che gira.
- **La verifica ha trovato un solo arco fuori dalle decisioni**, dal menu verso `reporting`. È stato tolto lo stesso giorno ([#211](https://github.com/SAD-2026-UNINA-Projects/picus-G04-NotSoSAD/issues/211)): oggi il codice rispetta le ADR sulle dipendenze.

## 2. Baseline → implementazione → motivo

Solo le differenze significative.

| Vista | Baseline (11/11) | Implementazione (`823af4d`) | Motivo ed evidenza |
| --- | --- | --- | --- |
| Module | Cinque moduli; comunicazioni e reporting rimandati | Sette: aggiunti `communications` e `reporting` | Storie di EPIC-05 ed EPIC-06 entrate nello sprint. ADR-009, ADR-010, ADR-011; [03 §1](03-module-view.md#1-moduli) |
| Module | `requests.api` senza consumatori | `reporting → requests.api`, solo conteggi per OPT | Riepilogo di US-17. Registrato in ADR-011 e in [09 §6](09-api-dei-moduli.md#6-come-si-modifica-un-contratto); `reportingDoesNotReachRequestsInternals` |
| Module | `shell` non usa tipi dei moduli (PDF del 18/11) | `shell` usa `requests.api` e `communications.api` | Contatori del menu: riceve solo numeri. L'elenco è chiuso (`shellDependsOnlyOnAllowedModuleApis`). Quello verso `reporting.api`, entrato con #149, è stato tolto con [#211](https://github.com/SAD-2026-UNINA-Projects/picus-G04-NotSoSAD/issues/211) (AB-16) |
| Module | Nessun codice condiviso | `shared.domain` per il codice fiscale, usato da tre moduli | Una sola regola di QS-03 invece di tre copie; `sharedDomainDoesNotDependOnAnyModule` |
| C&C | Un solo percorso: US-07 | Aggiunto il percorso della demo: sollecito, lettura, scheda, riepilogo | È il flusso presentato (#179); [04 §4](04-component-connector-view.md#4-percorso-della-demo-s3-dal-sollecito-al-riepilogo-179) |
| C&C | US-07 chiama anche `organizations.api`; controller `RequestController` | L'organizzazione arriva da `identity.api`; controller `OptController` | L'utente autenticato porta già la sua OPT (QS-01), quindi la chiamata non serviva |
| C&C | Moduli collegati solo da chiamate Java | `reporting` e `communications` si incontrano **nel browser**, con una POST | Il Banco rilegge prima di inviare e i due moduli restano indipendenti. ADR-010, ADR-011 (OQ-13); limite in AB-15 |
| Deployment | HTTPS tra browser e applicazione | Demo: **HTTP, porta 8081**. HTTPS solo previsto | Demo locale con dati fittizi (K7). Residuo #157 |
| Deployment | «Database relazionale», anche su un altro server | Demo: **H2 in memoria nella stessa JVM**, dati persi al riavvio. PostgreSQL solo previsto | K7, ADR-004. Residuo #158 |
| Deployment | Nessun servizio esterno disegnato | SMTP previsto per il reset password; nella demo è **simulato**: il link va nel log | ADR-005, AB-04. Residuo #169 |

**Confermati senza modifiche:** un solo artefatto e una sola JVM; cinque livelli per modulo; dominio indipendente dagli altri livelli; riferimenti tra moduli solo per identificativo; isolamento per OPT nei repository (K6); nessuna integrazione diretta con SAP o con il portale del Ministero.

## 3. Controlli automatici

Eseguiti il 02/12/2026 con `mvn --batch-mode -o clean verify` sul commit verificato (Windows 11, JDK 21.0.13, Maven 3.9.16): **BUILD SUCCESS, 912 test, 0 falliti, 0 errori, 0 saltati**. Copertura: linee 92,72% (soglia 85%), rami 77,76% (soglia 70%). La CI sullo stesso commit è verde: [run 46766673303](https://github.com/SAD-2026-UNINA-Projects/picus-G04-NotSoSAD/actions/runs/46766673303).

| Classe | Test | Che cosa prova |
| --- | --- | --- |
| `ProductionArchitectureTests` | 9/9 | Le sei regole di [03 §3](03-module-view.md#3-dependency-rules) sul codice di produzione; dipendenze ammesse di `communications` e `reporting`; nessun modulo dipende da `shell`, `communications` o `reporting` |
| `ModuleRulesTests` | 9/9 | Le regole stesse: su esempi sbagliati apposta falliscono davvero |
| `ApiContractsTests` | 14/14 | Nomi di interfacce e metodi dei package `api`; nessun campo con dati identificativi (QS-03) |
| `BancoSheetsReminderFlowTests` | 9/9 | Passaggio dashboard → form: la preparazione non invia, il trimestre è quello chiuso |
| `CommunicationReadReceiptFlowTests`, `ConcurrentReadConfirmationTests` | 6/6, 1/1 | Apertura e conferma distinte, una sola conferma anche in concorrenza (QS-09) |
| `OperatorQuarterlySheetFlowTests`, `QuarterlySummaryFlowTests` | 3/3, 9/9 | Invio definitivo, bozze escluse dai totali, accesso solo a titolare e Banco (QS-04) |
| `RoleAccessMatrixTests` | 87/87 | Accesso per ruolo a ogni area (QS-01, QS-02) |

Le evidenze complete della demo si raccolgono in [#180](https://github.com/SAD-2026-UNINA-Projects/picus-G04-NotSoSAD/issues/180). Al 02/12 quelle della PR #201 sono sul commit `6a7cf6b` (858 test), precedente a questo: i numeri non vanno mescolati.

### Verifiche manuali, non coperte da ArchUnit

| Controllo | Come | Esito |
| --- | --- | --- |
| Archi tra moduli uguali alla matrice | Ricerca di `import picus.<modulo>` per ogni modulo | Coincidono con [03 §4](03-module-view.md#4-uses-view) |
| Nessuna query legge tabelle di altri moduli | Ricerca di SQL nativo (assente) e delle entità nelle query JPQL | Ogni modulo interroga solo le proprie entità |
| Passaggi tra moduli che vivono nei template | Lettura dei form che puntano fuori dal modulo | Uno rilevante per la demo: il sollecito di US-18 (AB-15) |
| Consumatori reali dei contratti | Ricerca degli import di ogni interfaccia `api` | `RequestQueryService` e `SectionOneQueryService` non ne hanno ([09 §7](09-api-dei-moduli.md#7-punti-aperti)) |
| Configurazione effettiva | Lettura di `application.yml` e del log di avvio | Porta 8081, HTTP, `jdbc:h2:mem:picus`, SMTP assente |

## 4. Riscontro a runtime

Scenario di #179 percorso il 02/12/2026, 12:40 CET, con Chrome automatizzato sul jar del commit verificato (`java -jar …`, processo e database nuovi).

| Passo | Richiesta osservata | Risultato |
| --- | --- | --- |
| Schede del trimestre chiuso | `GET /banco/reporting/sheets?quarter=2026-Q3` | 0 inviate su 1, una da sollecitare |
| Prepara il sollecito | `POST /banco/communications/prefill` | Form compilato, un operatore spuntato. **Solleciti inviati: 0 prima e 0 dopo** |
| Invio esplicito | `POST /banco/communications`, poi redirect | Solleciti inviati: 1 |
| L'operatore apre | `POST /communications/{id}/open`, poi redirect | «Aperta» con data e ora, «Lettura confermata: Non ancora» |
| L'operatore conferma | `POST /communications/{id}/confirm`, poi redirect | Conferma registrata con data e ora |
| Invia la scheda | `POST /operatore/reporting/sheet/submit`, poi redirect | Stato *Inviata*, oltre scadenza |
| Il Banco verifica | `GET` della dashboard, del riepilogo e del CSV | 1 inviata su 1; CSV `200 text/csv;charset=UTF-8` |
| Reset password senza SMTP | `POST /password-reset/request` | Nel log: `SMTP non configurato: link di reset per …` |

È un riscontro per le viste, non la prova generale della demo: quella resta in #179.

**Scostamenti dal copione della PR #201**, da riallineare in #179. Il copione è stato scritto prima di #202, #203 e #207:

1. il passo 0.4 (compilare a mano la bozza di `2026-Q3`) non serve più: la bozza arriva dai seed;
2. al passo 1 la scheda risulta **Scaduta**, non *Bozza*: «In bozza: 0 · Scadute: 1». La scadenza indicativa è passata;
3. al passo 3 lo storico non è più nella stessa pagina: è nella scheda **Inviate**. Inoltre i seed creano già altre comunicazioni.

## 5. Approvato, attuato, ancora aperto

| Cosa | Stato |
| --- | --- |
| ADR-001…008 | Accettate nella Sprint Review S2 del 20/11/2026 |
| ADR-009, ADR-010, ADR-011 | Accettate il 02/12/2026, [decisione del gruppo nella PR #210](https://github.com/SAD-2026-UNINA-Projects/picus-G04-NotSoSAD/pull/210#issuecomment-7345821617) |
| ADR-012 | Accettata con la PR #207 da un revisore; conferma collegiale da registrare |
| Arco `shell → reporting.api` e contratto `QuarterlySheetReminderQueryService` | Non accettati dal gruppo e **rimossi** con [#211](https://github.com/SAD-2026-UNINA-Projects/picus-G04-NotSoSAD/issues/211) |

| Residuo | Chi decide | Dove si segue |
| --- | --- | --- |
| Aggregati per categoria del portale (OQ-14, OQ-15) | PO e committente | #166 |
| Campi e firma della scheda operatore (OQ-06) | Committente | #174 |
| Conservazione dei dati (OQ-16) | Committente e responsabile privacy | #173 |
| HTTPS, PostgreSQL e migrazioni, log, SMTP reale | Gruppo, solo se si decide un rilascio reale | #157, #158, #159, #169 |
| Accordo implicito dashboard → form | Gruppo | AB-15 |

Le decisioni di #143 (chiusa il 25/11) sono riusate, non riaperte.

## 6. Da dire alla review (circa 1 minuto e 20)

1. **Module view.** «Siamo passati da cinque a sette moduli senza cambiare architettura: un solo jar, nessun ciclo, controllato a ogni build.»
2. **C&C view.** «Il sollecito parte da `reporting` e finisce in `communications`, ma i due moduli non si conoscono: il dato passa dal browser, e il Banco rilegge prima di inviare.»
3. **Deployment view.** «Quello che vedete gira in locale, in HTTP, con un database in memoria. HTTPS e PostgreSQL sono previsti, non realizzati.»
4. **Decisione cambiata.** «La previsione era un'architettura a cinque moduli con HTTPS; la differenza è motivata riga per riga. La verifica ha trovato una dipendenza di troppo, dal menu verso `reporting`: l'abbiamo tolta e ora un test impedisce che torni.»
