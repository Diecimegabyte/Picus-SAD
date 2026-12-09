# US-23 — Presa in carico FIFO verificata sui due database

Implementazione del 15/11/2026 per [issue #10](https://github.com/SAD-2026-UNINA-Projects/picus-G04-NotSoSAD/issues/10), a supporto della demo #45. Parte dal modello della #71 e dagli strumenti di prova della #74; integrazione avvenuta il 15/11 con la #75; resta necessaria la review del gruppo.

## Regola applicata

Il Banco prende in carico **la prima richiesta ancora Inviata**, ordinata per `createdAt` e, a parità di data, UUID nell'ordine del database. Le pratiche già In lavorazione/Accettata/Rifiutata non bloccano la coda. Una chiamata POST a una pratica successiva, o a una già presa in carico da un'altra scheda, non la cambia e riporta alla coda con un avviso («La richiesta è già stata presa in carico.», #262); per un UUID inesistente resta 404. Gli altri ruoli restano negati dalla matrice esistente.

La lista e la selezione della prima pratica usano lo stesso ordine JPA/database. È rimossa la seconda ordinazione Java con `UUID.compareTo`, che a parità di data può differire dall'ordine degli UUID del database. Il test include UUID ai due lati del bit di segno e verifica coda e presa in carico su H2/PostgreSQL.

Il criterio riguarda le richieste confermate e visibili al database al momento della selezione. `createdAt` e UUID non sono modificabili dai normali casi d'uso; non viene introdotta una priorità per urgenza.

L'elenco Banco (`GET /banco/requests`) mostra quattro sezioni, ciascuna in ordine di arrivo: Inviate (in coda), In lavorazione, Accettate, Rifiutate. Solo la prima Inviata è un link; le altre mostrano «In coda, posizione N». Il dettaglio di una Inviata non in testa alla coda reindirizza all'elenco con l'avviso «Si apre solo la prima richiesta in coda.»; il calcolo sta in `RequestService.listGroupedForBanco` (`canOpen`, `queuePosition`).

Accettate e Rifiutate mostrano solo le 50 richieste più recenti, con il totale nel menu. Le precedenti si consultano in `GET /banco/requests/closed?esito=accettate|rifiutate`, 50 per pagina dalla più recente: comprende le rifiutate senza proposte, che lo [storico delle proposte](07-us-09-proposte-e-storico.md) non mostra.

## Transazione e concorrenza

`RequestService.takeCharge` verifica il ruolo Banco, chiede al repository di dominio `findOldestSubmittedForBanco` la prima pratica bloccata, confronta l'UUID richiesto e applica la transizione nella stessa transazione. L'application non usa repository JPA o Pageable; dettagli di query/limite/lock restano nell'adattatore infrastructure.

La query usa `PESSIMISTIC_WRITE` e attende la prima riga; **non usa SKIP LOCKED**, che permetterebbe di scavalcare una pratica occupata. Il lock dura fino a commit/rollback. Dopo il commit della prima transazione, la successiva può lavorare la nuova prima pratica; dopo un rollback, la richiesta originaria resta davanti. Lo stesso UUID non viene preso due volte.

I conflitti di lock gestiti da Spring vengono restituiti come 409 con il messaggio di aggiornare la pagina, coerentemente con gli errori di stato. Le query restano metodi Banco espliciti; nessuna lettura OPT senza `organizationId`, nuova API pubblica, tabella coordinatrice o blocco globale nella JVM.

Fonte tecnica per semantica e limiti delle query bloccanti: [PostgreSQL 18, SELECT/locking](https://www.postgresql.org/docs/18/sql-select.html). La compatibilità viene provata, non dedotta dall'uso di JPA.

## Prove riproducibili

| Prova comune H2/PostgreSQL | Risultato atteso |
| --- | --- |
| Stessa data e UUID con ordinamento significativo | Elenco e prima selezione concordano; il secondo UUID non scavalca il primo |
| Pratiche più vecchie già lavorate/chiuse | La prima ancora Inviata è prendibile |
| UUID assente con coda presente | 404, nessuna transizione |
| Prima richiesta bloccata da un'altra transazione | La seconda attende; non viene presa prima del commit della prima |
| Due transazioni sullo stesso UUID | Una sola presa in carico, secondo tentativo rifiutato |
| Prima transazione annullata | La prima richiesta resta Inviata e il tentativo sulla seconda è rifiutato |

`AbstractFifoContract` è eseguito da `FifoPersistenceTests` (H2, suite ordinaria) e `PostgresFifoIT` (profilo Maven dello spike). Le prove concorrenti usano transazioni indipendenti, latch e un'attesa limitata per dimostrare che la seconda operazione non termina mentre la prima detiene il lock. Il teardown rimuove soltanto le fixture create dalla prova.

`FifoFlowTests` aggiunge due prove HTTP con la sicurezza reale: POST diretto alla seconda richiesta → 409; presa della prima e poi della seconda → entrambe consentite. Restano i test dei ruoli, CSRF, isolamento, proposte e notifiche già presenti; regole/fixture ArchUnit e soglie di copertura non sono alterate.

```sh
mvn --batch-mode --no-transfer-progress clean verify
python3 tools/spike/run_persistence_spike.py --psql /percorso/psql
```

Il secondo comando usa il profilo Maven `persistence-spike`, richiede la password senza echo e crea database/ruolo temporanei. Non è un profilo Spring; l'avvio ordinario resta H2. Dettagli nello [spike S2-14](../architecture/11-spike-persistenza.md).

## Esito locale del 15/11/2026

Java 21, H2 2.3.232 e PostgreSQL 18.7: **241 test ordinari e 16 di integrazione, tutti superati**. Sono comprese le sei prove FIFO su ciascun database e le due prove HTTP. Copertura **531/551 linee (96,37%)**, **152/172 rami (88,37%)**, senza nuove esclusioni. Il runner ha confermato il teardown completo del ruolo/database temporanei. La CI della PR va verificata sul commit pubblicato.

## Perimetro e chiusura

Questa modifica completa tecnicamente l'ordine e la presa in carico FIFO del perimetro MVP. Il criterio dell'issue #10 relativo alle pratiche ferme da più giorni/soglia configurabile non viene implementato qui: il MVP lo considera facoltativo. La storia completa non viene chiusa automaticamente e il gruppo deve validare perimetro ed evidenze.

La demo #45 deve essere provata sul ramo che include questa modifica e ripetuta dopo l'integrazione dei prerequisiti in main. Dati demo, catalogo completo, risposte dirette degli erogatori e comunicazioni ministeriali mantengono i perimetri delle rispettive storie.
