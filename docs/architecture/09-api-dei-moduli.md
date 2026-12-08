# API dei moduli

> **Versione 0.5 del 02/12/2026** · Stato: **proposta del PO, da validare con il gruppo** · Fonti: slide ADD della docente "Designing the PICUS Architecture", [03-module-view.md](03-module-view.md), [07-mvp.md](../requirements/07-mvp.md), [QS-03](../quality-scenarios/QS-03-assenza-dati-assistiti.md).

Questo documento elenca le interfacce con cui ogni modulo espone il proprio servizio agli altri, con i tipi che scambiano. Le firme sono una **Proposta** del team. Le regole d'uso riprendono le slide e sono una **Fonte**.

**Stato di implementazione (14/11/2026):** `identity.api` è implementata da US-02. `requests.api` è implementata da `RequestQueryServiceImpl`: i due metodi richiedono un Operatore OPT autenticato e applicano il filtro della sua organizzazione; `findById` restituisce `Optional.empty()` per pratica assente o altrui e `findByRequestingOrganization` nega un identificativo di organizzazione diverso da quello corrente. `providers.api` è implementata da `ProviderQueryServiceImpl`, con erogatori e misure offerte nel database e dati demo precaricati; `requests` usa il filtro per misura sia nella consultazione Banco sia prima di registrare una proposta. `catalog` (`CatalogQueryServiceImpl`) e `organizations` (`OrganizationQueryServiceImpl`, US-01) sono implementate, vedi §5. Le firme API restano invariate. I contratti sono verificati dal test [ApiContractsTests](../../src/test/java/picus/architecture/ApiContractsTests.java).

**Aggiornamento del 22/11/2026 (US-24/#16):** nuovo contratto `communications.api` (§3.6) e due metodi nuovi in `identity.api` e `organizations.api`, registrati al §6 e da approvare con il gruppo prima del merge.

**Verifica S3 del 02/12/2026 (#184), commit `823af4d`:** controllato con una ricerca degli import chi usa ogni contratto. Esito in breve: `RequestStatisticsQueryService` è usato da `reporting` (US-17); `PendingWorkQueryService` e `CommunicationInboxQueryService` solo da `shell`; `RecipientGroupQueryService` solo dentro `communications`; `RequestQueryService` e `SectionOneQueryService` non hanno consumatori. Dopo quella verifica #211 ha tolto `QuarterlySheetReminderQueryService` (§6), quindi `ApiContractsTests` passa da 14 a 13 test.

## 1. Perché le API in un monolite

Il sistema è un monolite, ma i moduli si parlano solo tramite interfacce pubbliche: "Other modules depend only on an exposed module API" (**Fonte**, slide ADD). Chi lavora su un modulo sa cosa può chiamare di un altro senza leggerne le classi interne. Le regole 4 e 5 di [03-module-view.md](03-module-view.md) §3 vietano l'uso degli interni e sono verificate da test ArchUnit a ogni build.

## 2. Regole d'uso

- **Si inietta l'interfaccia, mai una classe interna** (**Fonte**, regole 4 e 5).
- **L'implementazione sta nel livello `application` del modulo proprietario** (**Proposta**, [03-module-view.md](03-module-view.md) §2). Il livello `application` implementa l'interfaccia; `web` e gli altri moduli la usano.
- **I dati scambiati sono identificativi (`UUID`) e viste di sola lettura.** Nessun record API contiene dati identificativi degli assistiti (**Fonte**, QS-03; **Proposta** la verifica automatica in `ApiContractsTests`).
- **Mai `null` per "non trovato".** Un elemento assente produce `Optional` vuoto o lista vuota (**Proposta**).
- **Un contratto usato da altri moduli cambia solo con un'issue e una PR condivisa** (**Proposta**, vedi §6).

## 3. Contratti per modulo

### 3.1 `identity`

Implementazione: livello `application` di `identity` (**Proposta**). Usato nell'MVP da `requests` (**Proposta**, [03-module-view.md](03-module-view.md) §4).
| Interfaccia | Firma | Cosa restituisce | Storia |
| --- | --- | --- | --- |
| `IdentityQueryService` | `CurrentUser currentUser()` | Utente corrente con ruolo e organizzazione. Non restituisce `null` | US-02, US-03 |
| `IdentityQueryService` | `Optional<OperatorAccountView> currentOperator()` | Nome e tipologia (etichetta e valore strutturato `OperatorType`) del solo Operatore pagato dal Banco autenticato, senza email né telefono (`QS-04`); vuoto se ha un altro ruolo | US-15 |
| `IdentityQueryService` | `List<OperatorAccountView> findActiveOperators()` | Account attivi con ruolo Operatore pagato dal Banco, ordinati per username; lista vuota se nessuno | US-24 |
| `IdentityQueryService` | `Optional<OperatorContactView> findOperatorContact(UUID accountId)` | Nome, tipologia, email e telefono di un Operatore pagato dal Banco; vuoto se l'identificativo è nullo, l'account non esiste o ha un altro ruolo. È l'unico metodo di `identity.api` che espone contatti: li usa solo la scheda operatore che vede il Banco (QS-04) | US-06 |
| `IdentityQueryService` | `boolean lockIfActive(UUID accountId)` | Blocca l'account fino alla fine della transazione del chiamante (che deve esistere) e restituisce `true` solo se esiste ed è attivo (non revocato né anonimizzato). Lo usa `requests` prima di creare una notifica indirizzata all'account di un operatore: revoca e anonimizzazione dello stesso account aspettano, quindi un account anonimizzato non torna destinatario (#175) | US-42 |

| Tipo | Forma | Contenuto |
| --- | --- | --- |
| `CurrentUser` | record | `userId`, `username`, `role`, `organizationId` (`null` per gli utenti del Banco) |
| `OperatorAccountView` | record | `id`, `username`, `displayName` (nome del profilo o username), `operatorType` (etichetta della tipologia, «Interno» senza profilo), `active`, `type` (`OperatorType` strutturato). Nessun dato contrattuale o di contatto (QS-04) |
| `OperatorContactView` | record | `id`, `fullName`, `typeLabel`, `email`, `phone` (assente senza profilo), `active`, `username`, `operatorType`. Usata solo dalla scheda operatore del Banco (US-06) |
| `OperatorType` | enum | `INTERNO`, `ESTERNO` |
| `UserRole` | enum | `OPERATORE_BANCO`, `OPERATORE_OPT`, `OPERATORE_PAGATO_DAL_BANCO`, `AMMINISTRATORE_ACCOUNT` |
### 3.2 `organizations`

Implementazione: livello `application` di `organizations` (**Proposta**). Usato da `identity`, `providers`, `communications`, `reporting` e, per l'elenco dei comuni, da `requests` (verificato sul codice il 01/12).

| Interfaccia | Firma | Cosa restituisce | Storia |
| --- | --- | --- | --- |
| `OrganizationQueryService` | `Optional<OrganizationView> findById(UUID organizationId)` | L'organizzazione, o `Optional` vuoto se non esiste | US-07, US-03 |
| `OrganizationQueryService` | `boolean exists(UUID organizationId)` | `true` se l'organizzazione esiste | US-07 |
| `OrganizationQueryService` | `boolean existsOptByTaxCode(String taxCode)` | `true` se esiste una OPT con il codice fiscale indicato | US-19 |
| `OrganizationQueryService` | `List<OrganizationView> findAllOpts()` | Tutte le OPT, senza il Banco e senza ordine garantito; lista vuota se nessuna | US-24 |
| `OrganizationAdministrationService` | `UUID registerOpt(String name, String municipality, String address, String taxCode, String contactPerson)` | Identificativo della nuova OPT. Solo per l'Amministratore Account | US-01 |
| `MunicipalityDirectory` | `List<Municipality> all()`, `Optional<Municipality> find(String code)`, `Optional<Municipality> findByName(String name)` | I comuni della Campania ordinati per nome, o il comune cercato per codice ISTAT o per nome | US-06, mappe |
| `MunicipalityDirectory` | `List<Province> provinces()`, `Map<Province, List<Municipality>> byProvince()`, `boolean areAdjacent(String codeA, String codeB)` | Le province, i comuni per provincia e se due comuni confinano (dati ISTAT 2026) | US-08a, mappe |

| Tipo | Forma | Contenuto |
| --- | --- | --- |
| `OrganizationView` | record | `id`, `name`, `municipality`, `type`, `category` (tipologia dell'OPT per i gruppi di destinatari, `null` se non indicata). Il costruttore a quattro argomenti resta per i chiamanti precedenti |
| `OrganizationType` | enum | `BANCO`, `OPT` |
| `Municipality` | record | `code`, `name`, `provinceCode`, `provinceAcronym` |
| `Province` | record | `code`, `name`, `acronym`, `viewBox` (riquadro SVG della provincia) |

`OrganizationAdministrationService` (**Proposta**, US-01 del 16/11, da validare con il gruppo secondo il §6) è usato da `identity` per creare l'anagrafica di una OPT insieme al suo account. L'anagrafica completa passa come parametri e non come record API, perché `ApiContractsTests` vieta nei record componenti come `address` (QS-03); qui sono dati dell'organizzazione, non degli assistiti. La modifica dell'anagrafica resta interna a `organizations` (pagina `/admin/organizations/{id}/edit`), quindi non serve un record API con indirizzo e codice fiscale.

La consultazione US-05 usa `OrganizationQueryService.findById` per i nomi delle OPT. Con US-01 l'implementazione legge l'anagrafica persistente (`OrganizationQueryServiceImpl`); le due OPT del seed sono create da `DemoOrganizationsInitializer` con gli stessi identificativi e nomi della precedente implementazione demo.

### 3.3 `catalog`

Implementazione: livello `application` di `catalog` (`CatalogQueryServiceImpl`). Usato da `requests` (US-07: `RequestService` valida la misura con `activeMeasures()`; nomi delle misure nelle pagine) e da `providers` (US-05, US-09). `identity` e `organizations` non lo usano; è `catalog` a usare `identity.api` per l'autore dell'ultima modifica (US-04). Verificato sul codice il 17/11 (S2-10/#39, review della PR #89).

| Interfaccia | Firma | Cosa restituisce | Storia |
| --- | --- | --- | --- |
| `CatalogQueryService` | `List<MeasureView> activeMeasures()` | Le misure attive (11 più «Altro»), lista vuota se non ce ne sono | US-07 |
| `CatalogQueryService` | `Optional<MeasureView> findById(UUID measureId)` | La misura, anche se disattivata (serve a mostrare il nome nelle richieste e offerte esistenti), o `Optional` vuoto se non esiste. Per verificare che una misura sia selezionabile si usa `activeMeasures()` | US-07, US-04 |

| Tipo | Forma | Contenuto |
| --- | --- | --- |
| `MeasureView` | record | `id`, `name`, `description` |

### 3.4 `providers`

Implementazione di lettura presente con US-09: filtro JPA per misura e dati demo di tre tipologie. I profili erogatori conservano identificativi, nomi, tipologie e comuni propri; non si sostituiscono con gli UUID delle organizzazioni. Dettagli e limiti in [08-us-09-erogatori-per-misura.md](../sviluppo/08-us-09-erogatori-per-misura.md).

Il livello `application` di `providers` aggiunge con US-05 la consultazione delle dichiarazioni di capacità per organizzazione. Il caso d'uso Banco aggiunge la pagina di sola lettura `/banco/offered-measures`, protetta per ruolo anche in application e alimentata da un repository globale esplicitamente riservato al Banco; usa `identity.api`, `catalog.api` e `organizations.api`. Il contratto è esteso dai metodi sotto. Dal 18/11/2026 (US-09) il profilo erogatore indica l'OPT o l'utente che risponde alle proposte (`organizationId`, `accountUserId`); le dichiarazioni di capacità (US-05) restano legate all'organizzazione e non presumono identificativi intercambiabili con i profili.

| Interfaccia | Firma | Cosa restituisce | Storia |
| --- | --- | --- | --- |
| `ProviderQueryService` | `List<ProviderView> findProvidersOffering(UUID measureId)` | Gli erogatori che offrono la misura, lista vuota se nessuno la offre. Centro PICUS e Operatori dalla griglia; un'OPT erogatrice solo se la sua organizzazione dichiara la misura (US-05) | US-09, US-05 |
| `ProviderQueryService` | `List<ProviderView> findProvidersOffering(UUID measureId, UUID requestingOrganizationId)` | Come sopra, esclusa l'OPT richiedente, ordinati per prossimità all'OPT richiedente: stesso comune, comuni confinanti (adiacenze ISTAT 2026 da `geo/comuni-confinanti.csv` (generato da `tools/mappa/genera-mappa.mjs`), confrontate per codice ISTAT), altri comuni; lista vuota se nessuno la offre | US-08a |
| `ProviderQueryService` | `Optional<ProviderView> findById(UUID providerId)` | L'erogatore, o `Optional` vuoto se non esiste | US-09 |
| `ProviderQueryService` | `List<OfferedMeasureView> findOfferedMeasuresByOrganization(UUID organizationId)` | Misure erogate dall'organizzazione con capacità, lista vuota se nessuna | US-05 |
| `ProviderQueryService` | `Map<UUID, List<WeeklySlotView>> findDeclaredSlotsByOrganization(UUID measureId)` | Fasce settimanali dichiarate per la misura, per OPT, con una sola lettura; mappa vuota se nessuna OPT la dichiara | US-31 |
| `ProviderQueryService` | `List<UUID> findProviderIdsAnsweredBy(UUID userId, UUID organizationId)` | Gli identificativi degli erogatori collegati all'utente (Operatore pagato dal Banco) o all'organizzazione (OPT erogatrice) che risponde alle proposte; lista vuota se nessuno | US-09 |

| Tipo | Forma | Contenuto |
| --- | --- | --- |
| `ProviderView` | record | `id`, `displayName`, `type`, `municipality`, `organizationId`, `accountUserId` (`null` se il profilo non ha un account che risponde), `proximityRank` (0 = stesso comune, 1 = comune confinante, 2 = altro comune; US-08a/US-08b) |
| `ProviderType` | enum | `OPT_EROGATRICE`, `OPERATORE_PAGATO_DAL_BANCO`, `CENTRO_PICUS`, `OPERATORE_OPT` (operatore di tipo 3: risponde l'OPT di appartenenza, US-06) |
| `OfferedMeasureView` | record | `id`, `organizationId`, `measureId`, `measureName`, `slots` (lista ordinata da lunedì a domenica e per orario di inizio; senza dati identificativi, QS-03) |
| `WeeklySlotView` | record | `dayOfWeek`, `startTime`, `endTime` |

### 3.5 `requests`

Implementazione: livello `application` di `requests` (**Proposta**). Nell'MVP nessun altro modulo le chiamava. Oggi `reporting` usa `RequestStatisticsQueryService` per il riepilogo di US-17 e `shell` usa `PendingWorkQueryService`. `RequestQueryService`, l'esempio delle slide (**Fonte**), resta senza consumatori.

| Interfaccia | Firma | Cosa restituisce | Storia |
| --- | --- | --- | --- |
| `RequestQueryService` | `Optional<RequestView> findById(UUID requestId)` | La richiesta, o `Optional` vuoto se non esiste | US-11 |
| `RequestQueryService` | `List<RequestView> findByRequestingOrganization(UUID organizationId)` | Le richieste dell'OPT richiedente, lista vuota se non ne ha | US-11 |
| `RequestStatisticsQueryService` | `List<OrganizationRequestCountView> countByOrganization(Instant from, Instant to)` | Per ogni OPT, richieste create e accettate nell'intervallo `[from, to)`; le OPT senza richieste nel periodo non compaiono. Richiede ruolo `OPERATORE_BANCO` | US-17 |
| `PendingWorkQueryService` | `PendingWork forCurrentUser()` | Contatori del menu per il ruolo dell'utente corrente, zero per i ruoli non interessati; mai `null`. Usato da `shell` | Interfaccia comune |

| Tipo | Forma | Contenuto |
| --- | --- | --- |
| `RequestView` | record | `id`, `requestingOrganizationId`, `measureId`, `state`, `submittedAt` (nessun dato dell'assistito) |
| `RequestState` | enum | `INVIATA`, `IN_LAVORAZIONE`, `ACCETTATA`, `RIFIUTATA` |
| `OrganizationRequestCountView` | record | `organizationId`, `created`, `accepted` (solo conteggi) |
| `PendingWork` | record | `submittedInQueue`, `pendingProposals`, `unseenOutcomes` (solo conteggi) |

`RequestState` esiste accanto all'enum di dominio `RequestStatus`, che resta interno a `requests`: l'API non può esporre classi di `domain` (regola 5). La conversione tra i due enum spetta al livello `application` di `requests` (**Proposta**).

### 3.6 `communications`

Implementazione: `RecipientGroupQueryServiceImpl` nel livello `application` di `communications` (**Proposta**, US-24/#16). La usa solo la pagina di invio dello stesso modulo (`BancoCommunicationController`); `ProductionArchitectureTests` vieta agli altri moduli di dominio di dipendere da `communications`.

| Interfaccia | Firma | Cosa restituisce | Storia |
| --- | --- | --- | --- |
| `RecipientGroupQueryService` | `List<RecipientGroupSummaryView> findAllGroups()` | Tutti i gruppi, lista vuota se nessuno | US-24 |
| `RecipientGroupQueryService` | `Optional<RecipientGroupSummaryView> findGroupById(UUID groupId)` | Il gruppo, o `Optional` vuoto se non esiste | US-24 |
| `RecipientGroupQueryService` | `List<RecipientGroupSummaryView> findGroupsByTargetType(RecipientGroupType targetType)` | I gruppi di OPT o di operatori | US-24, US-12 |
| `RecipientGroupQueryService` | `List<ResolvedRecipientView> resolveRecipients(UUID groupId, Set<UUID> excludedIds)` | I destinatari effettivi del gruppo, tolti gli esclusi (`excludedIds` può essere vuoto o `null`). Lancia un'eccezione se il gruppo non esiste | US-24 AC 3, US-12 |
| `CommunicationInboxQueryService` | `long countUnreadForCurrentUser()` | Quante comunicazioni l'utente autenticato non ha ancora aperto (righe destinatario senza `opened_at`); 0 per i ruoli senza area comunicazioni. Implementato da `CommunicationInboxService`, usato solo da `shell` per il badge del menu (ADR-010 §5) | US-12c, US-12d |

| Tipo | Forma | Contenuto |
| --- | --- | --- |
| `RecipientGroupSummaryView` | record | `id`, `name`, `description`, `targetType`, `compositionType`, `filterTypology` (`null` se a mano), `memberCount` (destinatari risolti oggi) |
| `ResolvedRecipientView` | record | `recipientId` (UUID dell'OPT o dell'account operatore), `displayName`, `recipientType`, `detail` (comune dell'OPT o tipologia dell'operatore) |
| `RecipientGroupType` | enum | `OPT`, `OPERATORE` |
| `GroupCompositionType` | enum | `TIPOLOGIA`, `MANUALE` |

La risoluzione legge ogni volta OPT e operatori da `organizations.api` e `identity.api`: un gruppo per tipologia comprende anche le OPT o gli operatori aggiunti dopo, e un account revocato esce dal gruppo. Le esclusioni non si salvano nel gruppo: le passa chi invia, e il futuro invio US-12 conserverà l'insieme risolto al momento della pubblicazione ([ADR-007](../adr/ADR-007-comunicazione-e-tracciamento-lettura.md) §2, OQ-12).

### 3.7 `reporting`

Implementazione: `SectionOneQueryServiceImpl` nel livello `application` di `reporting` (**Proposta**, US-21/#20, [ADR-011](../adr/ADR-011-confine-reporting-e-ciclo-trimestrale.md)). US-17 è stata realizzata dentro `reporting` e usa direttamente `SectionOneService`, quindi `SectionOneQueryService` non ha consumatori. Nessun modulo di dominio può dipendere da `reporting` (`ProductionArchitectureTests`), e nemmeno `shell` lo usa (#211).

| Interfaccia | Firma | Cosa restituisce | Storia |
| --- | --- | --- | --- |
| `SectionOneQueryService` | `SectionOneAggregateView aggregateForQuarter(int year, int quarter)` | Aggregati per misura e categoria calcolati sulle sole consegne `Inviata` dalle OPT nel trimestre; nessun dato personale degli assistiti (`QS-03`). Richiede ruolo `OPERATORE_BANCO` | US-21, US-17 |

| Tipo | Forma | Contenuto |
| --- | --- | --- |
| `SectionOneAggregateView` | record | `quarterCode`, `quarterLabel`, `submittedOptCount`, `measures` |
| `SectionOneMeasureAggregateView` | record | `measureId`, `measureName`, `categoryTotals` |
| `SectionOneCategoryCountView` | record | `categoryCode`, `categoryLabel`, `peopleCount` |

## 4. Chi usa cosa nell'MVP

Coerente con la uses view di [03-module-view.md](03-module-view.md) §4. Le slide mostrano il primo flusso, in cui solo `requests` usa le API degli altri moduli (**Fonte**). Il grafo sotto è quello reale del codice al 02/12/2026, verificato da ArchUnit (nessun ciclo, regola 6). `shell`, che non è un modulo, non è disegnato: usa `requests.api` e `communications.api`, e nient'altro (`shellDependsOnlyOnAllowedModuleApis`).

```mermaid
flowchart TD
  R["requests"] -->|"uses"| P["providers.api<br/>ProviderQueryService"]
  R -->|"uses"| C["catalog.api<br/>CatalogQueryService"]
  R -->|"uses"| Id["identity.api<br/>IdentityQueryService"]
  R -->|"uses"| O["organizations.api"]
  Pr["providers"] -->|"uses"| C
  Pr -->|"uses"| Id
  Pr -->|"uses"| O
  Cat["catalog"] -->|"uses"| Id
  Idm["identity"] -->|"uses"| O
  Com["communications"] -->|"uses"| Id
  Com -->|"uses"| O
  Rep["reporting"] -->|"uses"| Id
  Rep -->|"uses"| O
  Rep -->|"uses"| C
  Rep -->|"uses"| Req["requests.api<br/>RequestStatisticsQueryService"]
```

Dopo l'MVP, con US-24, `communications` usa `identity.api` (operatori attivi) e `organizations.api` (OPT e loro tipologia); con US-21, `reporting` usa `identity.api`, `organizations.api` e `catalog.api` (`ADR-011`) e, con US-17, `requests.api`.

I dati di `identity`, `organizations` e `providers` sono precaricati e in sola lettura nell'MVP; il catalogo è precaricato e, con US-04, il Banco lo gestisce dall'interfaccia web (**Proposta**, [07-mvp.md](../requirements/07-mvp.md) §9.1).

## 5. Stato delle firme

| Elemento | Stato |
| --- | --- |
| Nomi di interfacce, metodi e tipi | **Proposta** del team, da validare |
| Regole d'uso (§2) | **Fonte** (slide) per le regole 4 e 5, **Proposta** per il resto |
| Chi usa cosa nell'MVP (§4) | **Proposta**, coerente con la uses view |
| Implementazioni | Presenti per tutti i moduli: `identity`, `requests`, `providers`, `catalog` (`CatalogQueryServiceImpl`) e `organizations` (US-01) |

## 6. Come si modifica un contratto

Un contratto è usato da altri moduli, quindi una modifica va discussa prima di essere scritta (**Proposta**):

1. aprire un'issue che descrive il cambiamento e i moduli che lo usano;
2. proporre la firma nuova in una PR che aggiorna questo documento, il codice del contratto e `ApiContractsTests`;
3. ottenere l'approvazione del gruppo prima del merge.

`ApiContractsTests` verifica i nomi delle interfacce e dei metodi e che nessun record API abbia componenti con nomi di dati identificativi. Non verifica i tipi dei parametri: questo controllo resta alla revisione.

**Modifica di semantica (US-05, 18/11/2026):** nessuna firma cambia. `findProvidersOffering` tratta le OPT erogatrici in modo diverso: sono candidate per una misura solo se la loro organizzazione la dichiara (`providers.domain.OfferedMeasureRepository`), non per la griglia `offeredMeasureIds`; la versione con `requestingOrganizationId` esclude l'OPT richiedente. Chi usa il contratto: `requests` (dettaglio Banco e verifica della proposta). Il gruppo deve ancora approvare la modifica.

**Modifica registrata (US-09, 18/11/2026):** `ProviderView` ha i due componenti `organizationId` e `accountUserId` e `ProviderQueryService` ha il metodo `findProviderIdsAnsweredBy(UUID userId, UUID organizationId)`. Chi li usa: il livello `application` di `requests` (risposta del candidato e proposte ricevute). Il gruppo deve ancora approvare la modifica prima del merge. Il controllo degli accessi di `/operatore/proposals` è nella configurazione di sicurezza (`/operatore/proposals` e `/operatore/proposals/**` per il solo ruolo Operatore pagato dal Banco).

**Modifica registrata (US-24/#16, 22/11/2026):** tre cambi, tutti aggiunte che non rompono i chiamanti.

- `IdentityQueryService.findActiveOperators()` e il record `OperatorAccountView` (§3.1).
- `OrganizationQueryService.findAllOpts()` e il componente `category` di `OrganizationView` (§3.2). Il costruttore a quattro argomenti resta, quindi `identity`, `providers` e i test esistenti non cambiano.
- Il nuovo contratto `communications.api.RecipientGroupQueryService` (§3.6).

Chi li usa: il livello `application` di `communications`. `ApiContractsTests` è aggiornato con i metodi nuovi. Manca ancora l'issue dedicata al cambio dei contratti (punto 1): la PR di US-24 la sostituisce solo se il gruppo è d'accordo. Il gruppo deve approvare la modifica prima del merge.

**Modifica registrata (US-12d/#147, 24/11/2026):** nuovo contratto `communications.api.CommunicationInboxQueryService` con il solo metodo `countUnreadForCurrentUser()` (§3.6), previsto da ADR-010 §3 e §5. Chi lo usa: `shell` (`ShellModelAdvice`), per il contatore della voce «Comunicazioni»; nessun modulo di dominio, come prima. Nessuna firma esistente cambia. Issue: #147. `ApiContractsTests` è aggiornato. Il gruppo deve approvare la modifica prima del merge.

**Modifica registrata (US-21/#20, 26/11/2026):** nuovo contratto `reporting.api.SectionOneQueryService` con il metodo `aggregateForQuarter(int year, int quarter)` (§3.7), previsto da ADR-011 per la futura US-17. Nessun modulo lo invoca ancora e nessuna firma esistente cambia. `ApiContractsTests` e `ProductionArchitectureTests` sono aggiornati. Il gruppo deve approvare il nuovo contratto prima del merge.

**Modifica registrata (US-17/#22, 26/11/2026):** nuovo contratto `requests.api.RequestStatisticsQueryService` con il metodo `countByOrganization(Instant from, Instant to)` (§3.5), che restituisce `OrganizationRequestCountView` (conteggi di richieste create e accettate per OPT, intervallo `[from, to)`). Chi lo usa: il futuro modulo `reporting` per il riepilogo trimestrale del portale; nessun modulo lo invoca ancora. Nessuna firma esistente cambia. `ApiContractsTests` è aggiornato. Il gruppo deve approvare il nuovo contratto prima del merge.

**Modifica registrata (US-19, 30/11/2026):** `OrganizationQueryService.existsOptByTaxCode(String)` (§3.2) consente a `identity` di scartare gli account OPT con codice fiscale già presente. `ApiContractsTests` è aggiornato; nessun metodo esistente cambia.

**Modifica registrata (#149, 01/12/2026):** nuovo contratto `reporting.api.QuarterlySheetReminderQueryService` con il solo metodo `operatorsToRemind()` (§3.7). Chi lo usa: `shell` (`ShellModelAdvice`) per il contatore della voce «Schede operatori» del Banco, come già fa con `CommunicationInboxQueryService`; nessun modulo di dominio lo usa. Stessa regola della dashboard di US-18 (account attivo, scheda non inviata, trimestre chiuso). Nessuna firma esistente cambia. `ApiContractsTests` è aggiornato. Issue: #149. Il contratto è arrivato in `main` con la [PR #207](https://github.com/SAD-2026-UNINA-Projects/picus-G04-NotSoSAD/pull/207), approvata da un revisore il 01/12/2026. **Il 02/12/2026 il gruppo ha deciso di rimuovere la dipendenza** di `shell` da `reporting.api` ([decisione del gruppo nella PR #210](https://github.com/SAD-2026-UNINA-Projects/picus-G04-NotSoSAD/pull/210#issuecomment-7345821617)): vedi la modifica qui sotto.

**Contratto rimosso ([#211](https://github.com/SAD-2026-UNINA-Projects/picus-G04-NotSoSAD/issues/211), 02/12/2026):** `reporting.api.QuarterlySheetReminderQueryService` non esiste più. Lo usava solo `shell`. Il conteggio è ora un servizio interno di `reporting` (`QuarterlySheetReminderService`) e arriva al menu con `SheetReminderMenuAdvice`, che lo mette nella pagina. Stessa regola, stesso valore. Nessun altro contratto cambia; `ApiContractsTests` e `ProductionArchitectureTests` sono aggiornati.

## 7. Punti aperti

- `IdentityQueryService.currentUser()` non restituisce `null`. Senza utente autenticato lancia `AuthenticationCredentialsNotFoundException` di Spring Security (**Proposta**, US-02 del 14/11). Nella pratica non succede, perché ogni pagina richiede il login.
- `OrganizationQueryService.exists` verifica solo l'esistenza. La module view parla di OPT "esistente e attiva": lo stato di attività non è ancora nel contratto. Con US-01 la revoca riguarda solo l'account dell'OPT, non la sua anagrafica.
- `OrganizationAdministrationService` introduce una dipendenza `identity → organizations.api`. Per non creare il ciclo inverso, `organizations` controlla il ruolo con `@PreAuthorize` di Spring Security e non tramite `identity.api`.
- `RequestQueryService` e `SectionOneQueryService` non hanno consumatori: il gruppo decide se tenerli come punto di lettura futuro o toglierli.
- `RecipientGroupQueryService` è usata solo dentro `communications`: come contratto tra moduli non serve ancora. Resta da confermare OQ-12.
- Il nome dei valori di `RequestState` e di `RequestStatus` è una **Proposta** da allineare con il committente (C8, OQ-19, vedi [07-mvp.md](../requirements/07-mvp.md)).

**Modifica registrata (US-06, 24/11/2026):** due aggiunte che non rompono i chiamanti. `IdentityQueryService.findOperatorContact(UUID)` con il record `OperatorContactView` (§3.1), usato dal livello `application` di `providers` per la scheda operatore del Banco. Nuovo valore `ProviderType.OPERATORE_OPT` (§3.4): in `requests` il suo rango di ordinamento è quello delle OPT erogatrici (US-08b). Il gruppo deve approvare la modifica prima del merge.

Riferimenti: [03-module-view.md](03-module-view.md) (moduli e dependency rules), [ADR-003](../adr/ADR-003-struttura-interna-dei-moduli.md) (struttura interna dei moduli), [07-architecture-backlog.md](07-architecture-backlog.md) (decisioni aperte).
