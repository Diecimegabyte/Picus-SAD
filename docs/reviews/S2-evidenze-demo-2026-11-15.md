# S2-16 — Evidenze della prova su ambiente pulito

Prova eseguita il **15/11/2026, 13:36–13:44 CET**, per [#45](https://github.com/SAD-2026-UNINA-Projects/picus-G04-NotSoSAD/issues/45). Esito tecnico positivo per il flusso MVP sotto descritto. È una verifica preparatoria eseguita con il browser; partecipanti, feedback e approvazione della review del gruppo restano da registrare. Non dichiara integrate le PR su main.

## Versione e ambiente

- Codice: `feature/us-23-presa-in-carico-fifo`, commit **`bda1890b3e93410f5e651a0ef22cfd762471ce22`**, PR #75; include #66 → #67 → #68 → #69 → #71 → #74. Il branch documentale della presente evidenza aggiunge solo documentazione e immagini a tale versione.
- Java **21.0.12.1**, Spring Boot **3.5.6**, H2 **2.3.232**, macOS. Nessun profilo Spring attivo; caricamenti demo ordinari.
- Nuovo processo applicativo, nuovo database H2 in memoria `picus_demo_43_45`, porta **18080**, ascolto limitato a `127.0.0.1`. Avvio riuscito alle 13:36:21 CET; arresto ordinato alle 13:44:30. Nessun database preesistente riutilizzato.
- Browser: primo accesso e primo invio in Safari; prosecuzione nel browser integrato isolato per evitare interferenze con le finestre personali. Alpha, Beta e Banco accedono in successione, con logout esplicito a ogni cambio. I test automatici completano la verifica con sessioni distinte e transazioni concorrenti.
- Solo account, organizzazioni, offerte e note fittizi del seed. Nessuna credenziale, dato personale reale, log integrale o artefatto di build allegato al repository.

Comando di avvio, dalla radice del checkout e con Java 21 selezionato:

```sh
mvn --batch-mode --no-transfer-progress spring-boot:run \
  '-Dspring-boot.run.arguments=--server.port=18080 --server.address=127.0.0.1 --spring.datasource.url=jdbc:h2:mem:picus_demo_43_45'
```

Aprire `http://127.0.0.1:18080/login`; usare gli account demo della [guida ambiente](../sviluppo/01-ambiente-e-comandi.md). Il riavvio ricrea i dati: le seguenti pratiche servono a riconoscere l'esecuzione, non sono fixture persistenti.

| Pratica | UUID fittizio | Esito finale osservato |
| --- | --- | --- |
| Prima, Singolo | `6d65d87e-189d-42e1-b830-96d6d63ca2be` | Accettata dopo due candidati |
| Seconda, Nucleo | `6b6dfd0b-1763-43ca-858c-21be8ad8ec31` | Rifiutata con motivazione |
| Nuova dopo il rifiuto | `e4c0a810-959a-4a98-88b9-495faf8a072f` | Inviata |

## Passi eseguiti e risultati osservati

| Passo | Azione nel browser | Risultato |
| --- | --- | --- |
| 1 | Login Alpha e apertura richieste | Nessuna richiesta e zero nuove notifiche: confermata la partenza vuota |
| 2 | Invio delle prime due pratiche, misura Altro, destinatari Singolo/Nucleo, note fittizie | Due UUID distinti, stato `INVIATA`; audit applicativo alle 13:40:34 e 13:41:40 CET |
| 3 | Logout, login Beta, apertura diretta della prima pratica Alpha | «Richiesta non trovata»; elenco Beta vuoto. Audit `LETTURA_NEGATA_O_ASSENTE` alle 13:41:49 |
| 4 | Login Banco, apertura `/banco` e relativo elenco | Prima pratica seguita dalla seconda; entrambe Inviata, indicazione della regola FIFO visibile |
| 5 | Tentativo di prendere in carico la seconda prima della prima | «Operazione non consentita nello stato corrente. Aggiornare la pagina». Nessuna transizione: la seconda risulta ancora Inviata quando viene riaperta. Il codice HTTP 409 è verificato anche da `FifoFlowTests` |
| 6 | Presa in carico della prima | `IN_LAVORAZIONE`, operazione auditata alle 13:42:27 |
| 7 | Centro PICUS proposto, risposta di rifiuto registrata dal Banco | La pratica resta In lavorazione; storico con candidato, data proposta e data risposta |
| 8 | OPT erogatrice demo proposta, risposta di accettazione registrata | `ACCETTATA`, due righe di storico conservate, operazioni di risposta non più disponibili |
| 9 | Nuovo login Alpha, apertura notifiche | Una nuova notifica «Richiesta accettata», collegata alla pratica |
| 10 | «Segna come vista» e apertura dettaglio | Conteggio da 1 a 0, «Già vista»; dettaglio Accettata senza candidati o storico interno |
| 11 | Banco riapre la seconda, la prende in carico, propone Centro PICUS e registra il suo rifiuto | Presa in carico ora consentita, poi stato ancora In lavorazione |
| 12 | Rifiuto definitivo con motivo fittizio | `RIFIUTATA`, motivazione visibile; audit alle 13:43:41 |
| 13 | Alpha apre le notifiche | Una nuova notifica di rifiuto con motivazione; quella precedente resta «Già vista». Nessun dettaglio dei candidati |
| 14 | Alpha invia una nuova richiesta dopo il rifiuto | Nuova pratica distinta in `INVIATA`, senza riaprire quella conclusa |
| 15 | Login Beta dopo entrambi gli esiti, apertura notifiche e dettaglio della seconda Alpha | Zero notifiche, «Nessuna notifica di esito», dettaglio «Richiesta non trovata»; secondo accesso negato auditato alle 13:44:12 |

Le date di proposta/esito mostrate nell'interfaccia sono UTC (suffisso `Z`), mentre il log applicativo usa CET: 12:42:48Z corrisponde a 13:42:48 CET. Il log è stato osservato durante l'esecuzione e non copiato integralmente nel repository; le righe di processo riportano evento/UUID, senza note o motivazioni.

### Immagini della stessa esecuzione

Storico visibile al Banco: primo candidato rifiutato, secondo accettato.

![Storico Banco della pratica accettata](img/S2-demo-2026-11-15-banco.png)

Notifiche di Alpha: rifiuto nuovo con motivo e accettazione già vista; nessun candidato esposto.

![Esiti visibili ad Alpha](img/S2-demo-2026-11-15-opt.png)

Beta, dopo gli esiti di Alpha: nessuna notifica.

![Area notifiche vuota di Beta](img/S2-demo-2026-11-15-beta.png)

Le immagini sono catture originali dell'app locale con soli dati fittizi, prodotte per questa verifica; non contengono materiale esterno.

## Evidenza automatica complementare

La [PR #74](https://github.com/SAD-2026-UNINA-Projects/picus-G04-NotSoSAD/pull/74) contiene lo [spike reale H2/PostgreSQL](../architecture/11-spike-persistenza.md). La [PR #75](https://github.com/SAD-2026-UNINA-Projects/picus-G04-NotSoSAD/pull/75) aggiunge [FIFO e concorrenza](../sviluppo/11-us-23-coda-fifo.md). Alla versione dimostrata, verifica locale con Java 21/PostgreSQL 18.7: **241 test ordinari + 16 di integrazione = 257**, zero fallimenti/errori/skipped; JaCoCo **531/551 linee (96,37%) e 152/172 rami (88,37%)**, senza esclusioni aggiunte. Comprende ArchUnit e i due percorsi di `WalkingMvpFlowTests` con login reale.

Controlli della #75 su `bda1890`: [verify riuscito](https://github.com/SAD-2026-UNINA-Projects/picus-G04-NotSoSAD/actions/runs/43714696844/job/132813565031) e [persistence-spike riuscito](https://github.com/SAD-2026-UNINA-Projects/picus-G04-NotSoSAD/actions/runs/43714696839/job/132813564869). Questi risultati riguardano quel commit; dopo integrazione e aggiornamento delle basi occorre rieseguire i controlli.

## Limiti osservati e seguito

- Dopo il login Banco il browser arriva alla home: per la demo è stato aperto esplicitamente `/banco`. Registrato come limite di navigazione; non è stata aggiunta una nuova funzione alla PR documentale.
- Questa prova riguarda il ramo dello stack, con database ricreato e dati predisposti. Va ripetuta sulla versione integrata in main e presentata al gruppo. Il perimetro finale di #45 e la coerenza delle viste #42/#44 restano da validare.
- Altro è ancora un riferimento demo, le offerte sono precaricate; non sono dimostrati il catalogo completo US-04, la gestione dell'offerta US-05 o tutte le API dei cinque moduli. Le risposte sono registrate manualmente dal Banco, senza inoltro esterno.
- Concorrenza FIFO, risposte obsolete, rollback, CSRF e autorizzazioni sono coperti dai test dedicati; non si attribuiscono alla sessione sequenziale del browser prove simultanee o attacchi che non sono stati eseguiti.
- Nessuna misura di carico/QS-06, certificazione di accessibilità/usabilità, migrazione Flyway, backup/ripristino o durabilità di produzione. La vista personale US-11 non è una ricevuta ministeriale US-14/QS-09.
- Monitoraggio delle pratiche ferme con soglia configurabile: criterio facoltativo nel MVP di US-23, separato dalla FIFO e ancora da implementare/decidere; #10 non viene chiusa integralmente.
- Review umana di ADR-001/#38, ADR-006/#71 e S2-11/#73, verbale/feedback #46, integrazione e aggiornamenti finali della board restano attività del gruppo. Nessuna approvazione o partecipazione inventata.

## Riesecuzione della verifica end-to-end su `main` integrato (18/11/2026)

- **Commit verificato:** da registrare (branch `main` dopo l'integrazione di catalogo `US-04`, offerta OPT `US-05` e redirect diretto post-login per tutti i ruoli). Questa riesecuzione è anteriore alla correzione dei candidati OPT (PR #120, `14c1ac8`): va ripetuta su `main` aggiornato.
- **Build e suite automatica:** `mvn clean verify` completato con successo (**437 test eseguiti** in quella prova; 462 su `main` dopo la PR #120, 0 fallimenti, 0 errori, 0 saltati; regole ArchUnit e soglie di copertura JaCoCo rispettate).
- **Avvio pulito:** `java -jar target/picus-0.0.1-SNAPSHOT.jar` su database H2 in memoria ricreato all'avvio (`ddl-auto: create-drop`), con soli account e dati fittizi precaricati.
- **Flusso verificato nel browser (e registrato nel video dimostrativo condiviso con il team):**
    1. **Redirect diretto post-login (`RoleHomeAuthenticationSuccessHandler`):** accesso verificato per tutti i ruoli (`operatore-opt` → `/opt`, `operatore-banco` → `/banco`, `operatore-pagato-dal-banco` → `/operatore`, `amministratore-account` → `/admin`) senza pagine intermedie; superato il limite di navigazione rilevato nella prova del 15/11.
    2. **Invio richieste e tutela privacy (`US-07`, `QS-03`):** invio di pratiche dal catalogo reale (`US-04`) da parte di `operatore-opt` (OPT Alpha) con verifica del blocco dei codici fiscali nel campo note.
    3. **Coda cronologica FIFO (`US-23`):** presa in carico consentita esclusivamente sulla prima richiesta *Inviata* in ordine di arrivo; richieste successive bloccate finché la precedente non è presa in carico.
    4. **Proposta sequenziale e risposte dei candidati (`US-09`):** proposta inviata al candidato A (`OPT Beta`), rifiuto dal relativo account (`/opt/proposals`) con pratica che resta *In lavorazione*, nuova proposta al candidato B (`Operatore demo del Banco`) e accettazione dal relativo account (`/operatore/proposals`) con passaggio a *Accettata*.
    5. **Rifiuto definitivo e nuova richiesta:** chiusura della seconda pratica da parte del Banco con motivazione sintetica (*Rifiutata*) e possibilità per l'OPT di inviare una nuova richiesta.
    6. **Notifiche esito e isolamento inter-OPT (`US-11`, `QS-01`):** consultazione degli esiti in `/opt/notifications` con aggiornamento del contatore personale (*Segna come vista*) e assenza totale di dati/notifiche di OPT Alpha accedendo come `operatore-opt-2` (OPT Beta).
- **Evidenza video:** video dimostrativo del flusso completo registrato e condiviso con i membri del gruppo in vista della Sprint Review.