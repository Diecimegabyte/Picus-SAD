# S2-14 — Esiti dello spike di persistenza (#43)

**Esecuzione locale del 15/11/2026**, da revisionare col gruppo. La [issue #43](https://github.com/SAD-2026-UNINA-Projects/picus-G04-NotSoSAD/issues/43) chiede confronto delle opzioni, raccomandazione, prototipo di salvataggio/rilettura e prova in CI. Il testo iniziale sul pom senza persistenza è superato: si riusano JPA/H2 e il modello delle PR già preparate.

## Scelta e alternative

| Opzione | Setup e prove | Conseguenze per PICUS |
| --- | --- | --- |
| H2 in memoria nella demo/test ordinari | Già presente, nessun servizio esterno | Avvio semplice e ripetibile; dati persi al riavvio. Non dimostra comportamento PostgreSQL o durabilità |
| PostgreSQL per il primo archivio reale | Server separato, driver JDBC e configurazione | Conserva la scelta proposta in ADR-004; verificare realmente mapping e transazioni, poi deployment/ripristino prima dei dati reali |
| Database per modulo o NoSQL | Setup e coordinamento aggiuntivi | Nessun requisito attuale li giustifica per la demo; proprietà delle tabelle e API restano i confini logici |

| Gestione dello schema | Valutazione |
| --- | --- |
| Hibernate create-drop | Scelta attuale per dati fittizi e usa-e-getta; nessuna storia degli aggiornamenti di un archivio esistente |
| Script SQL applicati manualmente | Revisionabili, ma ordine e stato dell'applicazione vanno gestiti dal team |
| Migrazioni versionate Flyway | Scelta proposta K5 per il primo deploy reale: baseline controllata, installazione vuota e aggiornamento da provare. Nessuna migrazione viene attivata dallo spike |

**Raccomandazione:** mantenere H2 per demo e `mvn verify` ordinario; conservare PostgreSQL come destinazione proposta per l'archivio persistente, con verifica opzionale esplicita anche in CI. Le versioni di Spring/JDBC restano gestite dal parent; non si aggiunge un framework di database incorporato. Il completamento della strategia è nella [PR S2-11 #73](https://github.com/SAD-2026-UNINA-Projects/picus-G04-NotSoSAD/pull/73), integrata in main il 15/11, da validare separatamente.

## Prototipo e prove effettive

Base: commit `514c49a`, PR #71 e relativi prerequisiti. Il modello verificato contiene **otto tabelle**: account, token di reset, erogatori e misure offerte, richieste, proposte, notifiche di esito e consultazioni personali. La base dello spike è la #71, integrata in main il 15/11; la #74 mostra soltanto strumenti, prove ed esiti, anch'essa integrata il 15/11, senza che lo stack sia validato.

Le stesse cinque prove sono eseguite contro H2 e PostgreSQL:

1. Generazione delle tabelle delle entità e delle collezioni reali.
2. Commit di richiesta, due proposte, esito e mappa delle consultazioni; rilettura da un nuovo EntityManager.
3. UUID e offerte multiple dell'erogatore dopo flush/clear.
4. Rollback dopo flush: nessuna richiesta, proposta o notifica residua.
5. Due transazioni sulla stessa pratica: il conflitto ottimistico rifiuta la seconda scrittura e conserva la proposta vincente.

| Ambiente locale | Risultato osservato |
| --- | --- |
| Java | Microsoft OpenJDK 21.0.12.1, macOS arm64 |
| H2 | 2.3.232: **5/5 prove di integrazione superate** |
| PostgreSQL | **18.7**, server locale: **5/5 prove di integrazione superate** |
| JDBC PostgreSQL | 42.7.7, dipendenza di test gestita dal parent |
| Suite ordinaria dello stack | **233 test**, zero fallimenti/errori/skipped |
| Verifica complessiva locale | `clean verify` con profilo Maven `persistence-spike`: **243 test**, build riuscita |
| Copertura | **523/543 linee, 146/166 rami**, soglie esistenti rispettate senza nuove esclusioni |

Il runner ha creato un ruolo senza privilegi amministrativi e un database dal nome casuale, ha eseguito la prova e rimosso entrambi. Password amministrativa richiesta senza echo, mai nel comando, nel repository o nei report. Solo risorse generate dal runner sono oggetto del teardown.

## Riproduzione locale e CI

Prerequisiti: Java 21, Maven, Python 3, server PostgreSQL e client `psql`. Il comando richiede la password interattivamente; in alternativa un ambiente di automazione può fornire `SPIKE_ADMIN_PASSWORD`, che non viene passata al processo Maven.

```sh
python3 tools/spike/run_persistence_spike.py --psql /percorso/di/psql --admin-user postgres
```

Il runner usa solo localhost/127.0.0.1 e crea risorse con prefissi `picus_spike_` e `picus_probe_`. I test PostgreSQL richiedono inoltre `SPIKE_DISPOSABLE_DATABASE=true` e URL di un database locale con tale prefisso: non avviare questo profilo su archivi da conservare. Non occorre cambiare `application.yml` o introdurre profili Spring.

Il comando predefinito in locale è `mvn --batch-mode --no-transfer-progress -Ppersistence-spike clean verify`. Con il flag `--integration-only` (usato in CI, issue #155), il runner aggiunge `-Dtest=none -Dsurefire.failIfNoSpecifiedTests=false -Djacoco.skip=true` per eseguire solo i test Failsafe `*IT` (`H2PersistenceSpikeIT`, `PostgresPersistenceSpikeIT` e `PostgresFifoIT`, coda FIFO con lock, #75), evitando di duplicare i test unitari e JaCoCo già eseguiti da [build.yml](../../.github/workflows/build.yml); il normale `mvn verify` continua a funzionare senza PostgreSQL. Report generati e ignorati da git:

- `target/persistence-spike-summary.json`: versioni, modalità (`full` o `integration-only`), conteggi, esito e teardown; credenziali omesse.
- `target/persistence-spike-run.log`: log della verifica con credenziali oscurate.
- `target/failsafe-reports/`: risultati delle prove di integrazione.

La action **Persistence spike** avvia il servizio ufficiale `postgres:18.7` su runner Ubuntu, si attiva sulle PR solo per i percorsi di persistenza (e manualmente via `workflow_dispatch`) con cancellazione automatica delle run obsolete (`concurrency`), poi esegue il runner Python con `--integration-only` e conserva i riepiloghi come artifact. La CI deve essere verificata sul commit pubblicato: gli esiti locali sopra non sostituiscono quel controllo.

## Limiti e follow-up

Questa è una prova di compatibilità di schema, dati e transazioni, non una migrazione di dati esistenti. Non dimostra riavvio del server senza perdita, backup/ripristino, prestazioni, RLS o prova ministeriale di lettura. Le tabelle US-11 restano distinte dalle future ricevute US-14.

- **S2-11/#40 e S2-12/#41:** usare questi risultati per rivedere persistenza e stack con il gruppo.
- **AB-04/AB-08, prima dei dati reali:** migrazioni versionate, aggiornamento di un archivio esistente, gestione seed e backup/ripristino.
- **US-23/#10:** presa in carico FIFO e concorrenza richiedono proprie prove sui due database; lo spike non dichiara risolto quel vincolo.
- **S2-16/#45:** la verifica di schema non sostituisce il percorso utente e la demo su ambiente pulito.

Nessuna issue è chiusa dalla sola presenza di questo report; l'approvazione del gruppo e la CI della PR sono verifiche distinte.

Fonti tecniche: [driver JDBC](https://jdbc.postgresql.org/), [Maven Failsafe](https://maven.apache.org/surefire/maven-failsafe-plugin/), [servizi PostgreSQL nelle Actions](https://docs.github.com/en/actions/tutorials/use-containerized-services/create-postgresql-service-containers), ADR-004/K5 e codice dello stack citato.
