# US-09: elenco degli erogatori per misura

> Proposta del 14/11/2026, da rivedere con il gruppo. Riferimenti: [issue #13](https://github.com/SAD-2026-UNINA-Projects/picus-G04-NotSoSAD/issues/13), [perimetro MVP §9.1](../requirements/07-mvp.md), [API dei moduli](../architecture/09-api-dei-moduli.md), [ADR-003](../adr/ADR-003-struttura-interna-dei-moduli.md), [ADR-004](../adr/ADR-004-strategia-di-persistenza.md). Questo passo segue identità e storico delle proposte, descritti in [07-us-09-proposte-e-storico.md](07-us-09-proposte-e-storico.md) e nella [PR #68](https://github.com/SAD-2026-UNINA-Projects/picus-G04-NotSoSAD/pull/68).

## Che cosa fa

Il Banco apre una richiesta già presa in carico e trova un elenco di erogatori che dichiarano di offrire la misura di quella richiesta. Sceglie un candidato manualmente. Dopo un rifiuto può proporre a un altro candidato, conservando lo storico del passo precedente.

Il controllo non si limita al menu: quando riceve l'invio, il sistema rilegge la misura della richiesta salvata e verifica che il candidato appartenga all'elenco restituito da `ProviderQueryService.findProvidersOffering`. Un erogatore inesistente o che offre altre misure viene rifiutato, anche se il client modifica il form. La proposta non viene creata e la richiesta conserva il suo stato.

## Come passa tra i moduli

```mermaid
sequenceDiagram
    participant W as requests.web.BancoController
    participant R as requests.application.RequestService
    participant P as providers.application.ProviderQueryServiceImpl
    participant J as providers.infrastructure.JpaProviderRepository
    W->>R: dettaglio della richiesta / proposta del candidato
    R->>R: verifica ruolo Banco e legge la richiesta
    R->>P: findProvidersOffering tramite providers.api.ProviderQueryService
    P->>J: findOffering tramite providers.domain.ProviderRepository
    J-->>P: erogatori con l'associazione alla misura
    P-->>R: List di ProviderView
    R-->>W: vista Banco / esito della proposta
```

Il diagramma mostra le implementazioni collegate a runtime da Spring. Le dipendenze statiche rimangono sulle interfacce: `requests.application` usa `providers.api.ProviderQueryService`, mentre `providers.application` usa il repository del proprio dominio.

`requests` usa solo `providers.api`: non importa entità, repository o inizializzatori di `providers`. Nessuna firma API viene aggiunta o modificata. Il controller riceve i candidati dal caso d'uso, attraverso `BancoRequestDetails`, senza accedere direttamente a un repository. L'elenco mostrato e la verifica all'invio usano lo stesso contratto.

## Dati posseduti da providers

| Elemento | Responsabilità |
| --- | --- |
| `Provider` (`providers.domain`) | UUID del profilo erogatore, nome visualizzato, tipologia, comune operativo e insieme degli UUID delle misure offerte |
| `ProviderKind` | Tipologia interna: OPT erogatrice, operatore pagato dal Banco o Centro PICUS; convertita in `ProviderType` nell'API |
| `ProviderRepository` | Interfaccia di persistenza del modulo; consultazione per misura e caricamento dei dati demo |
| `JpaProviderRepository` | Query JPA sugli erogatori e sulle loro misure, senza SQL nativo |
| `ProviderQueryServiceImpl` | Conversione delle entità in `ProviderView` di sola lettura |
| `DemoProvidersInitializer` | Caricamento dei profili demo mancanti all'avvio, senza profilo Spring |

Le tabelle `providers` e `provider_measures` appartengono a `providers`. L'associazione contiene UUID delle misure, non entità di `catalog`. Non si leggono tabelle di altri moduli. `requests` conserva gli UUID degli erogatori nei propri tentativi; lo stato della pratica e lo storico restano di sua proprietà.

Il profilo erogatore non sostituisce l'anagrafica di `organizations` e non è un account. Dal 18/11/2026 l'OPT erogatrice porta l'identificativo dell'organizzazione che risponde (`organizationId`) e l'Operatore pagato dal Banco quello dell'utente che risponde (`accountUserId`); il Centro PICUS non ha collegamenti. Gli UUID di profilo, account e organizzazione restano distinti: il collegamento è esplicito e si legge da `providers.api` (`findProviderIdsAnsweredBy`).

## Dati della demo e riproduzione del flusso

Le richieste leggono le misure da `catalog.api` (`CatalogQueryService`). Le offerte degli erogatori demo sono fissate all'avvio (decisione del 15/11) e non coprono tutto il catalogo: alcune misure non hanno candidati, e questo caso si mostra nella demo. La gestione del catalogo non viene implementata in questo passo.

| Erogatore fittizio | UUID del profilo | Tipologia | Misure offerte |
| --- | --- | --- | --- |
| Centro PICUS | `44444444-4444-4444-4444-444444444444` | Centro PICUS | Sostegno psicologico, Altro da definire |
| OPT Alpha | `66666666-6666-6666-6666-666666666666` | OPT erogatrice | Nessuna dalla griglia: le misure sono quelle dichiarate (US-05) |
| OPT Beta | `55555555-5555-5555-5555-555555555555` | OPT erogatrice | Nessuna dalla griglia: le misure sono quelle dichiarate (US-05) |
| Operatore demo del Banco | `77777777-7777-7777-7777-777777777777` | Operatore pagato dal Banco | Sostegno psicologico, Orientamento alla ricerca di lavoro, Altro da definire |

Per un'OPT erogatrice la griglia non conta: è candidata per una misura solo se la sua organizzazione la dichiara con fasce (US-05, dati demo in `DemoOfferedMeasuresInitializer`). Il profilo erogatore di un'OPT che dichiara una misura viene creato automaticamente, se manca, con il nome e il comune dell'organizzazione. Nella consultazione dei candidati l'OPT richiedente non compare mai per la propria richiesta.

I comuni dei profili demo sono reali della Campania: l'OPT Alpha è a Napoli, l'OPT Beta a Pozzuoli, l'Operatore demo del Banco a Casoria, il Centro PICUS a Salerno. Pozzuoli e Casoria confinano con Napoli, Salerno no, così l'ordinamento per prossimità di US-08a è visibile. Sono dati dimostrativi, non persone o organizzazioni reali. Il caricamento è idempotente: ripeterlo non duplica i profili e non sovrascrive quelli già presenti. Si conserva H2 in memoria della baseline: i dati della demo vengono ricreati al riavvio (ADR-004).

Per provare il percorso:

1. Un'OPT demo invia una richiesta con la misura Altro.
2. Il Banco apre la pratica e la prende in carico.
3. Il Banco seleziona Centro PICUS e registra la proposta.
4. Registra il rifiuto del candidato: la pratica resta In lavorazione e il tentativo rimane nello storico.
5. Seleziona OPT Beta e registra una nuova proposta: il Banco non registra l'accettazione, perché OPT Beta risponde dal proprio account (`operatore-opt-2`, sezione «Proposte ricevute»).
6. Il Banco vede entrambi i tentativi e, ricaricando la pagina, lo stato Accettata; l'OPT richiedente vede Accettata senza i candidati o i rifiuti intermedi.

La pratica «Sostegno psicologico» della demo è in attesa della risposta dell'Operatore demo del Banco: la risponde `operatore-pagato-dal-banco` da «Proposte ricevute» (`/operatore/proposals`).

Dopo l'accettazione la richiesta compare nella sezione «Richieste assegnate a me» dell'erogatore che l'ha accettata, in «Le mie richieste» (`/opt/requests`) per l'OPT e in `/operatore/proposals` per l'Operatore pagato dal Banco: solo misura, destinatario, nota e data di accettazione, senza l'OPT richiedente né gli altri candidati.

Nella consultazione l'ordine è alfabetico, con UUID come discriminante a parità di nome, per dare un risultato stabile. Non rappresenta una priorità: vicinanza, carico e Centro PICUS come ultimo candidato restano nel perimetro US-08a/US-08b.

## Mappa dei candidati nel dettaglio Banco

Aggiunta il 30/11/2026 con la [PR #190](https://github.com/SAD-2026-UNINA-Projects/picus-G04-NotSoSAD/pull/190). Sotto il form della proposta, il dettaglio `GET /banco/requests/{id}` mostra i comuni della Campania:

- sono colorati i comuni con almeno un erogatore candidato, calcolati su tutti i candidati, anche se la tabella è filtrata;
- all'apertura è evidenziato il comune del candidato suggerito, con il riquadro sulla sua provincia (sulla regione intera se il comune non è riconosciuto);
- un clic su un comune ricarica il dettaglio con il filtro `comune=<nome del comune>`, che tiene solo i candidati contati in quel comune (comune in cui lavorano, Centro PICUS escluso); la ricerca libera `q` trova anche la sede;
- con JavaScript, scegliendo un candidato la mappa si avvicina al suo comune (`static/js/mappa-candidati.js`).

Lo stato della mappa è preparato da `requests.web.MappaCandidati`, che legge i comuni tramite `organizations.api.MunicipalityDirectory`; il disegno è il fragment generato `fragments/mappa-campania.html` (`tools/mappa/genera-mappa.mjs`, confini ISTAT, licenza CC-BY 4.0). La mappa non cambia l'ordine dei candidati né le autorizzazioni.

## Casi limite e autorizzazioni

- **Nessuna offerta per la misura:** la pagina segnala che non ci sono erogatori e non mostra il modulo di nuova proposta. Il Banco mantiene la possibilità di rifiutare definitivamente la pratica con una motivazione.
- **Candidato inviato manualmente ma non ammesso:** risposta HTTP 400, nessun nuovo tentativo e nessuna transizione di stato. Il controllo riguarda la misura della pratica nel database, non una misura dichiarata dal client.
- **Proposta già aperta:** resta il vincolo del passo precedente; prima di un'altra proposta si registra l'esito di quella corrente.
- **Storico di un erogatore che non offre più la misura:** la sua denominazione si cerca con `findById`, indipendentemente dall'elenco corrente dei candidati. Lo storico non scompare; se il profilo non esiste più, la vista lo segnala.
- **Risposta del candidato:** resta legata a `proposalId`, non al menu degli erogatori; non si rivalida l'offerta per riscrivere una proposta già registrata.
- **Ruoli e privacy:** selezione e consultazione dei candidati restano nell'area Banco. Nessun nuovo endpoint per gli erogatori o accesso ai candidati nella vista OPT. CSRF, filtro tra OPT e protezioni sulle risposte obsolete rimangono attivi.

Il filtro verifica la misura dichiarata nell'offerta; non certifica posti liberi, agende, fasce orarie o disponibilità in tempo reale. US-05/US-06 e i dettagli della capacità di erogazione rimangono separati. La scelta e la registrazione della risposta sono manuali, senza timeout o inoltri automatici.

## Verifiche

- `ProviderTests`: dati obbligatori e insieme delle misure non modificabile attraverso riferimenti esterni.
- `ProviderQueryServiceTests`: mapping delle tre tipologie nel contratto pubblico, risultati vuoti e viste di sola lettura.
- `ProviderPersistenceTests`: query reale dopo flush/clear con offerte diverse e più misure per erogatore; nessun duplicato; caricamento demo idempotente e senza sovrascritture.
- `RequestServiceTests`: verifica del candidato sulla misura della pratica e rifiuto prima del salvataggio.
- `ProposalHistoryFlowTests`: candidati reali di API/database, A rifiuta → B accetta, candidato sconosciuto o incompatibile, caso senza offerte e visibilità Banco/OPT. È stata rimossa l'implementazione simulata dell'elenco dai test precedenti.
- Test di concorrenza, matrice ruoli, ArchUnit e soglie di copertura conservati, senza esclusioni o dipendenze aggiuntive.

Questa implementazione completa il collegamento dell'elenco al flusso MVP, ma non dichiara chiusa l'intera issue #13. Restano la revisione del gruppo sul perimetro MVP rispetto ai criteri completi dell'issue, le risposte dirette degli erogatori, i raffinamenti US-08a/US-08b e il coordinamento con US-11.

Esito locale del 14/11/2026 con Java 21: `mvn --batch-mode --no-transfer-progress clean verify` superato, **208 test**, zero errori/fallimenti. Copertura JaCoCo: **473/493 linee (95,94%)**, **130/150 rami (86,67%)**. Nessuna nuova dipendenza o esclusione di copertura; regole e fixture ArchUnit invariate.
