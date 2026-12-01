# S3 — Copione della demo integrata reporting–communications

Copione per [#179](https://github.com/SAD-2026-UNINA-Projects/picus-G04-NotSoSAD/issues/179), in vista della Sprint Review S3 del 3 dicembre 2026. Il Banco trova una scheda trimestrale non inviata, prepara e invia il sollecito, l'operatore lo legge e conferma la lettura, poi invia la scheda e il Banco ne verifica la consegna, il riepilogo e il CSV. Lo scenario copre US-18, US-12/US-14, US-15 e US-17.

**Prova registrata:** 01/12/2026, 15:52–15:55 CET, su `main` al commit `6a7cf6b8c7ab76ea7f4f05bd2663d976b526e120`. Esito positivo per tutti i passi, nel browser con login reale. Build, test e CI dello stesso commit sono nelle [evidenze tecniche S3](S3-evidenze-tecniche-2026-12-01.md). Se alla review si presenta un commit diverso, va ripetuto il copione e va registrato lo scostamento.

## 0. Preparazione (circa 2 minuti)

1. Avvia l'applicazione da un processo nuovo, come indicato nel [README](../../README.md#avvio-rapido):

   ```bash
   mvn --batch-mode --no-transfer-progress clean verify
   java -jar target/picus-0.0.1-SNAPSHOT.jar
   ```

2. Apri <http://localhost:8081/login>. La password di tutti gli account demo è `picus-demo`.
3. **Il database H2 si svuota a ogni riavvio.** I seed ricreano account, organizzazioni e catalogo, ma non schede né comunicazioni. Dopo un riavvio va ripetuto il passo 4.
4. **Dati predisposti a mano (passo di preparazione, non fa parte della demo):** accedi come `operatore-pagato-dal-banco`, apri **Scheda trimestrale**, scegli **3° trimestre 2026** (`2026-Q3`, già chiuso) e compila i dati fittizi della tabella. Non spuntare la dichiarazione e premi **Salva bozza**. Il risultato atteso è «Bozza della scheda trimestrale per 3° trimestre 2026 salvata.» e «Stato: Bozza». Poi esci (menu account in alto a destra → **Esci**).

| Campo | Valore fittizio |
|---|---|
| Nome, cognome | Mario, Rossi |
| Luogo e data di nascita | Napoli, 01/08/1985 |
| Codice fiscale | `RSSMRA85M01F839K` (fittizio, lo stesso dei test) |
| Tipologia | Operatore interno pagato dal Banco |
| Tipologia contrattuale, livello | Tempo determinato, Livello D1 |
| Costo orario lordo, ore prestate | 25.00, 40.00 |
| Nuclei, destinatari, accessi diretti | 12, 30, 5 |
| Categorie | Donne 14, Uomini 16, Minori 6, Stranieri 4, le altre 0 |
| Rete dei servizi | Servizi Sociali comunali |

Il trimestre corrente (`2026-Q4`) consente la bozza ma non l'invio. Per questo lo scenario usa un trimestre chiuso, e l'invio verrà marcato «Oltre scadenza» (scadenza indicativa 07/10/2026): è il comportamento previsto.

## 1. Copione

Ogni cambio di account avviene con **Esci** e un nuovo login nella stessa finestra. In alternativa si possono usare due browser, uno per il Banco e uno per l'operatore.

| # | Account | Dove e azione | Risultato atteso |
|---|---|---|---|
| 1 | `operatore-banco` | Login, poi **Schede operatori** (`/banco/reporting/sheets`) e trimestre **3° trimestre 2026** → **Mostra trimestre** | «Schede inviate: 0 / 1 · In bozza: 1 · Mancanti: 0». L'operatore è in stato **Bozza**, senza ore né destinatari. I totali aggregati sono a **0**: **la bozza è esclusa dai totali**. Il riquadro mostra **Prepara il sollecito (1)** |
| 2 | `operatore-banco` | **Prepara il sollecito (1)** | Si apre `/banco/communications/prefill` con oggetto «Sollecito: scheda trimestrale del 3° trimestre 2026», tipologia «Promemoria Scadenza Scheda Trimestrale», «Operatori scelti uno per uno» con l'operatore spuntato e «1 destinatario su 1». In fondo: «Non hai ancora inviato nessuna comunicazione». **La sola preparazione non invia nulla** |
| 3 | `operatore-banco` | **Invia la comunicazione** → nella finestra «Confermi?» → **Invia** | «Comunicazione «Sollecito: …» inviata.». In «Comunicazioni inviate»: «1 operatore scelto», conferme **0 su 1 (0%)** |
| 4 | `operatore-pagato-dal-banco` | Login: nel menu **Comunicazioni** compare il badge «1». Apri **Comunicazioni** (`/communications`) e premi **Leggi** | Nel dettaglio: «Aperta 01/12/2026 hh:mm», «Lettura confermata: **Non ancora**» e il pulsante **Confermo di aver letto**. **L'apertura non vale come conferma** |
| 5 | `operatore-banco` (facoltativo) | **Comunicazioni** → apri il sollecito | «0 destinatari su 1», «Aperta da 1 destinatario», «operatore-pagato-dal-banco · aperta il …, senza conferma» |
| 6 | `operatore-pagato-dal-banco` | Nel dettaglio della comunicazione, **Confermo di aver letto** | «Lettura confermata. Il Banco vede la tua conferma.», con data e ora della conferma |
| 7 | `operatore-pagato-dal-banco` | **Scheda trimestrale** → `2026-Q3`: i dati della bozza sono ancora presenti, quindi sono stati salvati e riletti da una nuova richiesta. Spunta la dichiarazione, firma «Mario Rossi», **Firma e invia al Banco** e conferma nella finestra | «Scheda trimestrale per 3° trimestre 2026 firmata e inviata al Banco (oltre la scadenza indicativa).», «Stato: Inviata · Oltre scadenza». Il modulo non ha più «Salva bozza» né «Firma e invia» (sola lettura) |
| 8 | `operatore-banco` | **Comunicazioni** | Il sollecito ha conferme **1 su 1 (100%)**. Nel dettaglio, il registro mostra la data di apertura e quella di conferma |
| 9 | `operatore-banco` | **Schede operatori**, `2026-Q3` | «Schede inviate: 1 / 1 (di cui 1 oltre scadenza)», nessuno da sollecitare. Totali: ore **40.00**, costo **€ 1000.00**, nuclei **12**, destinatari **30**, accessi diretti **5**; categorie Donne 14, Uomini 16, Minori 6, Stranieri 4. La riga ha **Apri scheda** |
| 10 | `operatore-banco` | Da **La mia area** (`/banco`) → **Riepilogo trimestrale** (`/banco/reporting/summary`), `2026-Q3` | In «Schede degli operatori» la riga Rossi Mario ha 25.00, 40.00, 1000.00, 12, 30, 5 e la riga «TOTALE (1 SCHEDE)». Le sezioni OPT e Sezione 1 sono vuote o a zero, perché in questa demo non ci sono consegne OPT |
| 11 | `operatore-banco` | **Scarica operatori (CSV)** | File `picus-operatori-2026-Q3.csv`, `text/csv;charset=UTF-8`, con BOM e separatore `;`: `Rossi;Mario;Operatore interno pagato dal Banco;Tempo determinato;Livello D1;25,00;40,00;1000,00;12;30;5` e la riga `TOTALE` |

Isolamento (facoltativo, 30 secondi): come `operatore-opt`, l'indirizzo della comunicazione dell'operatore (`/communications/<id>`) risponde **404**, mentre `/banco/reporting/summary` e il CSV rispondono **403**. Il log registra «Accesso negato … per l'utente operatore-opt».

## 2. Cosa è reale, cosa è predisposto

- **Funzionamento reale:** login, sollecito preparato dal Banco e inviato solo su conferma esplicita, badge e lettura, conferma distinta dall'apertura, invio definitivo della scheda, aggregati, riepilogo e CSV. Tutto è salvato su H2 e riletto con nuove richieste HTTP.
- **Predisposto:** la bozza 2026-Q3 del passo 0.4, inserita dall'interfaccia e non da un seed. Gli account e l'unico operatore pagato dal Banco vengono dai seed. Tutti i dati sono fittizi.
- **Non dimostrato qui:** il flusso OPT della Sezione 1 (US-21) e gli allegati (US-13), che sono approfondimenti facoltativi; l'invio al portale ministeriale, perché il CSV serve alla compilazione manuale; email o SMS, perché le comunicazioni sono solo nella Web App (OQ-04).

## 3. Ripiego

Se la demo dal vivo si blocca (porta occupata, build lenta, rete), si usano le evidenze della prova del 01/12 in questo file e nelle [evidenze tecniche](S3-evidenze-tecniche-2026-12-01.md), dichiarandole come **registrazione di una prova precedente** e non come esecuzione dal vivo. In alternativa, gli stessi passi sono coperti in automatico da `BancoSheetsReminderFlowTests`, `CommunicationReadReceiptFlowTests`, `OperatorQuarterlySheetFlowTests` e `QuarterlySummaryFlowTests`, lanciabili con:

```bash
mvn -Dtest=BancoSheetsReminderFlowTests,CommunicationReadReceiptFlowTests,OperatorQuarterlySheetFlowTests,QuarterlySummaryFlowTests test
```

## 4. Limiti osservati nella prova del 01/12

- Il riepilogo trimestrale si raggiunge da un collegamento in **La mia area** del Banco, ma non è nel menu principale, dove invece c'è **Schede operatori**.
- Il browser segnala un 404 su `/favicon.ico`. È solo estetico.
- Con un solo operatore pagato dal Banco nei seed, il sollecito di gruppo e i totali su più schede non si vedono dal vivo: li coprono `BancoSheetsReminderFlowTests` (due operatori) e `OperatorQuarterlySheetFlowTests`.
- La prova è stata eseguita con un browser automatizzato e un solo processo applicativo. La ripetizione da parte di un compagno su un clone pulito è richiesta da #181 e **non è ancora registrata**.
