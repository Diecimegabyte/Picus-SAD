# Demo: proposte agli operatori e conferma dell'appuntamento

Estensione richiesta da Suman il **18/11/2026**: risposta diretta dell'operatore interno o esterno pagato dal Banco, con data, ora e luogo dell'appuntamento. Riferimenti verificati su GitHub:

- [US-09, #13](https://github.com/SAD-2026-UNINA-Projects/picus-G04-NotSoSAD/issues/13): proposta a un erogatore per volta e accettazione. La storia completa prevede la risposta del candidato; il precedente MVP la registrava solo tramite il Banco.
- [US-08a, #11](https://github.com/SAD-2026-UNINA-Projects/picus-G04-NotSoSAD/issues/11), integrata con [PR #104](https://github.com/SAD-2026-UNINA-Projects/picus-G04-NotSoSAD/pull/104): prima stesso comune, poi comuni confinanti, infine altri comuni, tra gli erogatori della misura richiesta.
- [US-03, #5](https://github.com/SAD-2026-UNINA-Projects/picus-G04-NotSoSAD/issues/5): l'operatore consulta esclusivamente le proposte indirizzate a lui.
- [US-06, #8](https://github.com/SAD-2026-UNINA-Projects/picus-G04-NotSoSAD/issues/8): distingue interno ed esterno sul territorio pagati dal Banco. Gli esterni messi a disposizione dalle OPT senza account restano in OQ-01.

La richiesta estende la demo rispetto al perimetro precedente di OQ-17/C7: non equivale alla validazione del committente e non introduce un calendario. Il comportamento implementato qui prevale sui copioni precedenti per la risposta diretta dell'operatore e l'appuntamento.

## Percorso completo

1. L'OPT invia al Banco una richiesta senza dati identificativi dell'assistito.
2. Il Banco prende in carico la prima richiesta *Inviata*: diventa *In lavorazione*.
3. Il Banco sceglie un erogatore compatibile. Può proporre data, ora e luogo; i due campi vanno compilati insieme oppure lasciati entrambi vuoti.
4. L'operatore entra nella propria area `/operatore` e vede soltanto le proposte indirizzate al proprio profilo. Se il Banco ha indicato l'appuntamento lo conferma; altrimenti inserisce data, ora e luogo prima di accettare.
5. L'accettazione salva proposta, appuntamento, stato *Accettata* e notifica interna all'OPT nella stessa transazione. Il Banco vede l'esito nello storico; non serve una seconda accettazione manuale.
6. L'OPT richiedente vede la notifica e, nel dettaglio della propria pratica, data, ora e luogo dell'appuntamento confermato. Prima dell'accettazione non vede appuntamenti proposti, candidati né tentativi intermedi.

La data deve essere futura; il luogo o la modalità a distanza è obbligatorio e può contenere al massimo 200 caratteri. Gli orari inseriti e visualizzati sono quelli di `Europe/Rome`; nel database si salva l'istante UTC. Gli orari inesistenti o ambigui al cambio dell'ora vengono rifiutati. Il luogo indica la sede del servizio o la modalità a distanza, mai il domicilio dell'assistito.

L'operatore può anche rifiutare: il tentativo rimane nello storico, la richiesta resta *In lavorazione* e il Banco può inviare una nuova proposta. Non c'è inoltro automatico. La registrazione della risposta da parte del Banco resta disponibile per gli erogatori che non rispondono dall'app.

## Dati pronti per la demo

Password locale di tutti gli account demo: quella configurata in `picus.security.demo-password` (valore predefinito `picus-demo`).

| Account | Ruolo nella dimostrazione |
| --- | --- |
| `operatore-opt` | OPT Alpha richiedente, in Comune demo |
| `operatore-banco` | Prende in carico e invia la proposta |
| `operatore-pagato-dal-banco` | Operatore esterno sul territorio, in Comune confinante |
| `operatore-interno` | Operatore interno, in Altro comune |
| `operatore-opt-2` | OPT Beta, per verificare l'isolamento |

Per **Sostegno psicologico** l'OPT erogatrice nello stesso comune non offre la misura. I candidati sono un'OPT confinante, l'operatore esterno confinante, l'operatore interno e il Centro PICUS in altro comune. Il Banco può scegliere sia l'OPT confinante sia uno degli operatori: l'assenza di OPT locali non esclude gli operatori. Le adiacenze sono dati fittizi della configurazione, non un repertorio geografico reale.

Il seed delle richieste lascia già una pratica di sostegno psicologico *In lavorazione*, proposta all'operatore esterno senza appuntamento: basta accedere come `operatore-pagato-dal-banco`, completare l'appuntamento e accettare. Per mostrare anche la proposta con appuntamento da parte del Banco, creare una nuova richiesta di **Sostegno psicologico**, prenderla in carico rispettando la coda e scegliere un operatore. La richiesta demo *Inviata* di sostegno scolastico precede quelle nuove: va presa in carico per prima.

Per dimostrare la scelta dell'OPT confinante, creare un'altra richiesta di sostegno psicologico e scegliere `OPT erogatrice confinante demo`. La sua risposta viene registrata dal Banco: questa estensione non aggiunge un account per l'OPT erogatrice.

## Autorizzazione e confini

`Provider.operatorAccountId` associa un profilo a un solo account mediante UUID distinti, senza dedurre l'identità dal nome o accettare il destinatario dal browser. `identity.api.OperatorAccountQueryService` fornisce al seed soltanto l'UUID degli account operatori attivi. `providers.api.ProviderQueryService.findForCurrentOperator()` restituisce esclusivamente il profilo dell'utente autenticato.

Le letture delle proposte sono filtrate nel repository per erogatore; le risposte richiedono insieme identificativo di pratica, proposta e destinatario corrente. Un operatore senza profilo vede un elenco vuoto. Proposte altrui o inesistenti producono lo stesso 404. I servizi ripetono il controllo del ruolo; tutte le risposte sono POST protetti da CSRF. Risposte duplicate, obsolete o concorrenti con il Banco non cambiano un esito già registrato; restano i controlli di versione dell'aggregato e della proposta.

L'API delle richieste per l'OPT conserva il contratto precedente; i dettagli dell'appuntamento sono nella vista applicativa autorizzata. Non vengono copiati nella notifica, che rimanda alla pratica. L'audit registra soltanto utente, pratica, proposta ed evento, senza copiarne il contenuto.

Restano fuori da questa estensione: appuntamenti ricorrenti, spostamento o annullamento di un appuntamento accettato, calendario e rilevazione di sovrapposizioni, operatori esterni senza account, profili reali di US-06, precedenza per carico e fallback remoto completo di US-08b (#12). Il precedente percorso di registrazione dell'accettazione da parte del Banco può ancora chiudere una proposta senza appuntamento.

## Verifica

`OperatorProposalFlowTests` esegue il percorso completo con login reali per interno ed esterno, conferma dei dati del Banco o compilazione da parte dell'operatore, visibilità dell'appuntamento solo dopo l'accettazione, isolamento tra operatori e OPT, CSRF e ruoli, risposte duplicate e obsolete, rifiuto seguito da nuova proposta, assenza di profilo, dati di appuntamento non validi e scelta dell'OPT confinante. Le prove di atomicità e concorrenza verificano anche le risposte dirette dell'operatore.

Eseguire `mvn --batch-mode --no-transfer-progress clean verify` con un JDK compatibile con Java 21. I dati demo sono idempotenti e non sovrascrivono profili già presenti. H2 in memoria li ricrea al riavvio.

**Esito locale del 18/11/2026:** `clean verify` completata con JDK 22 e compilazione per Java 21: **438 test, zero fallimenti/errori/skipped**, compresi ArchUnit, rollback della risposta diretta se la notifica fallisce e conflitti tra risposta dell'operatore e del Banco. JaCoCo: **95,37% linee, 81,49% rami**, soglie del progetto rispettate. Database H2; il profilo opzionale PostgreSQL non è stato eseguito.

**Prova nel browser del 18/11/2026:** sul JAR generato, avviato su porta separata, login dell'operatore esterno e accettazione della richiesta precaricata con appuntamento il 25/11 alle 10:30, seguito da login OPT, nuova notifica e dettaglio con data, ora e luogo corretti. Una seconda richiesta creata dall'OPT è stata presa in carico dal Banco rispettando la coda FIFO: verificati quattro candidati (OPT confinante, esterno confinante, interno, Centro PICUS) e proposta all'interno con appuntamento il 26/11 alle 11:00. Stato risultante: proposta in attesa dell'operatore interno, visibile nello storico Banco. Schermate controllate anche nella finestra stretta del browser.
