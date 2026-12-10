# S3 — Copione della demo integrata reporting–communications

Copione per [#179](https://github.com/SAD-2026-UNINA-Projects/picus-G04-NotSoSAD/issues/179), in vista della Sprint Review S3 del 3 dicembre 2026. Il Banco trova una scheda trimestrale non inviata, prepara e invia il sollecito, l'operatore lo legge e conferma la lettura, poi invia la scheda e il Banco ne verifica la consegna, il riepilogo e il CSV. Lo scenario copre US-18, US-12/US-14, US-15 e US-17.

**Prova registrata:** 02/12/2026, 13:10–13:12 CET, con il codice di `main` al commit `823af4d` (merge della PR #207). Esito positivo per tutti i passi e per il controllo di isolamento, nel browser con login reale, dopo `mvn --batch-mode --no-transfer-progress clean verify` (912 test, 0 fallimenti, soglie JaCoCo rispettate). La prova precedente del 01/12 era su `6a7cf6b`, prima dei seed di rendicontazione (#200) e dello stato Scaduta (#202): non vale più per la preparazione. Se alla review si presenta un commit diverso, va ripetuto il copione e va registrato lo scostamento.

## 0. Preparazione (circa 1 minuto, dopo la build)

1. Avvia l'applicazione da un processo nuovo con il profilo `demo`, come indicato nel [README](../../README.md#avvio-rapido):

   ```bash
   mvn --batch-mode --no-transfer-progress clean verify
   java -jar target/picus-0.0.1-SNAPSHOT.jar --spring.profiles.active=demo
   ```

   Se `java -version` non mostra Java 21, usa `mvn spring-boot:run "-Dspring-boot.run.profiles=demo"` al posto della seconda riga.

2. Apri <http://localhost:8081/login>. La password di tutti gli account demo è `picus-demo`.
3. **Nessun dato da inserire a mano.** `DemoReportingInitializer` (attivo nel profilo `demo`) crea a ogni avvio la bozza della scheda di `operatore-pagato-dal-banco` per l'ultimo trimestre chiuso. A dicembre 2026 è il **3° trimestre 2026** (`2026-Q3`), con scadenza indicativa 07/10/2026 già passata, quindi la scheda è **Scaduta**.
4. **Il database H2 si svuota a ogni riavvio** e i seed del profilo `demo` ricreano la situazione di partenza. Dopo una prova completa la scheda resta inviata: per ripetere lo scenario, ferma l'applicazione con `Ctrl+C` e riavviala.

Dati della bozza creata dal seed (tutti fittizi):

| Campo | Valore |
|---|---|
| Nome, cognome | Giulia, Esposito |
| Luogo e data di nascita | Napoli (NA), 14/05/1988, ricavati dal codice fiscale (#174) |
| Codice fiscale | `SPSGLI88E54F839Z` (fittizio) |
| Tipologia | Operatore interno pagato dal Banco |
| Tipologia contrattuale, livello | Contratto Co.Co.Co., Livello D1 |
| Costo orario lordo, ore prestate | 24.50, 96.00 |
| Nuclei, destinatari, accessi diretti | 11, 19, 4 |
| Categorie | Donne 10, Uomini 9, Età < 18 anni 5, Età 18-29 anni 4, Età 30-64 anni 8, Età > 65 anni 2, Nuclei accompagnati ai servizi pubblici 6, le altre 0 |
| Rete dei servizi | Servizi Sociali comunali |

Il trimestre corrente (`2026-Q4`) consente la bozza ma non l'invio. Per questo lo scenario usa un trimestre chiuso, e l'invio verrà marcato «Oltre scadenza»: è il comportamento previsto.

## 1. Copione

Ogni cambio di account avviene dal menu account in alto a destra → **Esci**, poi un nuovo login nella stessa finestra. In alternativa si possono usare due browser, uno per il Banco e uno per l'operatore.

| # | Account | Dove e azione | Risultato atteso |
|---|---|---|---|
| 1 | `operatore-banco` | Login, poi **Schede operatori** (`/banco/reporting/sheets`), anno **2026**, trimestre **3° trimestre** → **Mostra trimestre** | «Schede inviate: 0 / 1 · In bozza: 0 · Mancanti: 0 · Scadute: 1». L'operatore è in stato **Scaduta**, senza ore né destinatari. I totali aggregati sono a **0**: **la bozza è esclusa dai totali**. Il riquadro mostra **Prepara il sollecito (1)** |
| 2 | `operatore-banco` | **Prepara il sollecito (1)** | Si apre `/banco/communications/prefill` con oggetto «Sollecito: scheda trimestrale del 3° trimestre 2026», tipologia «Promemoria Scadenza Scheda Trimestrale», «Operatori scelti uno per uno» con l'operatore spuntato e «Riceveranno la comunicazione 1 destinatario su 1». Il testo ricorda la scadenza del 07/10/2026. **La sola preparazione non invia nulla**: la scheda **Inviate** conta ancora 9 comunicazioni, quelle del seed |
| 3 | `operatore-banco` | **Invia la comunicazione** → nella finestra «Confermi?» → **Invia** | «Comunicazione «Sollecito: scheda trimestrale del 3° trimestre 2026» inviata.». In **Inviate** (10) il sollecito è in cima: «1 operatore scelto», conferme **0 su 1 (0%)** |
| 4 | `operatore-pagato-dal-banco` | Login: nel menu **Comunicazioni** compare il badge «1». Apri **Comunicazioni** (`/communications`): il sollecito è sotto «Da leggere». Premi **Leggi** | Nel dettaglio: «Aperta 02/12/2026 hh:mm», «Lettura confermata: **Non ancora**» e il pulsante **Confermo di aver letto**. **L'apertura non vale come conferma** |
| 5 | `operatore-pagato-dal-banco` | **Confermo di aver letto** | «Lettura confermata. Il Banco vede la tua conferma.», con data e ora della conferma |
| 6 | `operatore-pagato-dal-banco` | **Scheda trimestrale** (`/operatore/reporting/sheet`), trimestre **3° trimestre 2026**: i dati della bozza sono già presenti. Spunta la dichiarazione, firma «Giulia Esposito», **Firma e invia al Banco** e conferma nella finestra | «Scheda trimestrale per 3° trimestre 2026 firmata e inviata al Banco (oltre la scadenza indicativa).», «Stato: Inviata · Oltre scadenza». Il modulo non ha più «Salva bozza» né «Firma e invia al Banco» (sola lettura) |
| 7 | `operatore-banco` | **Comunicazioni** → **Inviate**, poi apri il sollecito | Conferme **1 su 1 (100%)**. Nel dettaglio: «Aperta da 1 destinatario», «Tutti i destinatari hanno confermato la lettura» e il registro con data di apertura e di conferma di `operatore-pagato-dal-banco` |
| 8 | `operatore-banco` | **Schede operatori**, `2026-Q3` | «Schede inviate: 1 / 1 (di cui 1 oltre scadenza) · Scadute: 0», «non c'è nessuno da sollecitare». Totali: ore **96.00**, costo **€ 2352.00**, nuclei **11**, destinatari **19**, accessi diretti **4**; categorie Donne 10, Uomini 9, Età < 18 anni 5, Età 18-29 anni 4, Età 30-64 anni 8, Età > 65 anni 2, Nuclei accompagnati ai servizi pubblici 6 (le altre 0). La riga ha **Apri scheda** |
| 9 | `operatore-banco` | **Riepilogo per il portale** (`/banco/reporting/summary`), `2026-Q3` | In «Schede degli operatori» la riga Esposito Giulia ha 24.50, 96.00, 2352.00, 11, 19, 4 e la riga «Totale (1 schede)». La sezione OPT mostra i dati quantitativi del seed (OPT Alpha e Parrocchia Santa Lucia) |
| 10 | `operatore-banco` | **Scarica schede operatori (CSV)** | File `picus-operatori-2026-Q3.csv`, `text/csv;charset=UTF-8`, con BOM e separatore `;`: `Esposito;Giulia;Operatore interno pagato dal Banco;Contratto Co.Co.Co.;Livello D1;24,50;96,00;2352,00;11;19;4;10;9;5;4;8;2;0;0;0;0;6;0` e la riga `TOTALE;;;;;;96,00;2352,00;11;19;4;10;9;5;4;8;2;0;0;0;0;6;0` |

Isolamento (facoltativo, 30 secondi): come `operatore-opt`, l'indirizzo della comunicazione dell'operatore (`/communications/<id>`) risponde **404**, mentre `/banco/reporting/summary` e il CSV rispondono **403**. Il log registra «Accesso negato a GET /banco/reporting/summary per l'utente operatore-opt».

## 2. Cosa è reale, cosa è predisposto

- **Funzionamento reale:** login, sollecito preparato dal Banco e inviato solo su conferma esplicita, badge e lettura, conferma distinta dall'apertura, invio definitivo della scheda, aggregati, riepilogo e CSV. Tutto è salvato su H2 e riletto con nuove richieste HTTP.
- **Predisposto dai seed (profilo `demo`):** gli account, l'unico operatore pagato dal Banco, la bozza 2026-Q3 e gli altri trimestri, le nove comunicazioni già inviate e i dati quantitativi delle OPT. Sono creati a ogni avvio nel profilo `demo` da codice (`DemoReportingInitializer`, `DemoManyCommunicationsInitializer`…), non inseriti a mano. Tutti i dati sono fittizi.
- **Non dimostrato qui:** il flusso OPT dei dati quantitativi (US-21) e gli allegati (US-13), che sono approfondimenti facoltativi; l'invio al portale ministeriale, perché il CSV serve alla compilazione manuale; email o SMS, perché le comunicazioni sono solo nella Web App (OQ-04).

## 3. Ripiego

Se la demo dal vivo si blocca (porta occupata, build lenta, rete), si usano le evidenze della prova del 02/12 in questo file, dichiarandole come **registrazione di una prova precedente** e non come esecuzione dal vivo. In alternativa, gli stessi passi sono coperti in automatico da `BancoSheetsReminderFlowTests`, `CommunicationReadReceiptFlowTests`, `OperatorQuarterlySheetFlowTests` e `QuarterlySummaryFlowTests`, lanciabili con:

```bash
mvn "-Dtest=BancoSheetsReminderFlowTests,CommunicationReadReceiptFlowTests,OperatorQuarterlySheetFlowTests,QuarterlySummaryFlowTests" test
```

## 4. Limiti osservati

- Con un solo operatore pagato dal Banco nei seed, il sollecito di gruppo e i totali su più schede non si vedono dal vivo: li coprono `BancoSheetsReminderFlowTests` (due operatori) e `OperatorQuarterlySheetFlowTests`.
- I trimestri dei seed dipendono dalla data di avvio. Da gennaio 2027 la bozza da sollecitare sarà sul 4° trimestre 2026 e i numeri di questa pagina non varranno più per quel trimestre.
- I due limiti del 01/12 sono risolti su `main`: il riepilogo è nel menu principale come **Riepilogo per il portale** e la favicon non dà più 404.
- La prova dell'autore è stata eseguita con il browser integrato e un solo processo applicativo, nella sua copia di lavoro. La ripetizione da parte di un compagno su un clone pulito, richiesta da #181, è registrata qui sotto.

## 5. Prove da clone pulito (#181)

| Data | Chi | Commit | Build | Avvio e scenario | Lacune trovate |
|---|---|---|---|---|---|
| 02/12/2026 | autore del README, copia di lavoro aggiornata (non un clone pulito) | `823af4d` + documentazione | `clean verify` ok, 912 test, 3:46 min | ok, passi 1–10 e isolamento | `java` nel `Path` era Java 8 mentre Maven usava Java 21: `java -jar` non sarebbe partito. Aggiunta la nota nel README |
| 02/12/2026 | compagno verificatore, clone pulito, senza file locali né spiegazioni aggiuntive | `main` a `823af4d`, seguendo README e copione della PR #201 | ok | ok, scenario completato | nessuna segnalata |