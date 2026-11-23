# Module view

> **Versione 0.5 del 23/11/2026** · Stato: **bozza da validare con il gruppo** · Fonti: slide ADD della docente (decomposizione iniziale, struttura interna dei moduli, dependency rules, module view), [04-product-backlog.md](../requirements/04-product-backlog.md), [07-mvp.md](../requirements/07-mvp.md).

> **Revisione del 23 novembre 2026 (v0.5):** in `communications` sono entrate anche le comunicazioni di US-12a/b/c e l'invio a un gruppo con esclusioni (US-24 AC 3, passo 4 di [ADR-010](../adr/ADR-010-struttura-del-modulo-communications.md)). Restano rimandate US-13 e US-14. La struttura del modulo è quella proposta da ADR-010; il suo stato di attuazione è nella sezione omonima dell'ADR.
>
> **Revisione del 22 novembre 2026 (v0.4):** US-24/#16 attiva il sesto modulo `communications`, previsto tra i moduli rimandati, con i soli gruppi di destinatari (§1). Usa `identity.api` e `organizations.api`; nessun modulo lo usa ancora (§4, verificato da `ProductionArchitectureTests`). US-12, US-13 e US-14 restano rimandate. Da validare con il gruppo, come il cambio dei contratti in [09-api-dei-moduli.md](09-api-dei-moduli.md) §6.
>
> **Revisione del 16 novembre 2026 (v0.3):** S2-10/#39: colonna dei dati posseduti e aree emerse con il modulo che le possiede (§1), mappa storie MVP → modulo (§1), regola 6 anti-ciclo come Proposta verificata da `ModuleRules.modulesAreFreeOfCycles` (§3, AB-07), uses view completa con matrice delle dipendenze (§4), coesione per confine (§7). Corretto: `requests` non usa `organizations.api`.
>
> **Revisione dell'11 novembre 2026 (v0.2):** le dependency rules sono verificate da test ArchUnit a ogni build (Proposta, AB-07).

La module view risponde alla domanda "come è organizzato il codice?": mostra moduli, package e dipendenze. I cinque moduli iniziali, il modulo comunicazioni tra quelli rimandati e le regole di dipendenza vengono dalle slide (**Fonte**). L'assegnazione delle storie ai moduli, i nomi delle API degli altri moduli e le classi oltre agli esempi delle slide sono una **Proposta** del team.

## 1. Moduli

L'applicazione è un monolite, ma il codice è scomposto in moduli. Ogni modulo (**Fonte**, slide): gestisce un'area funzionale, ha entità e regole proprie, espone una API controllata agli altri moduli e non può accedere agli interni degli altri.

| Modulo | Responsabilità | Storie coperte (Proposta) | Dati posseduti | Nell'MVP |
| --- | --- | --- | --- | --- |
| `identity` | Utenti, ruoli (quattro), autenticazione e utente corrente | US-01, US-02, US-03, US-19 | `user_accounts`, `operator_profiles`, `password_reset_tokens` | US-02 (solo login) e US-03. Gli account sono dati di prova |
| `organizations` | Anagrafica del Banco e delle OPT | nessuna storia diretta (supporta US-01, US-03, US-07) | `organizations` | Sola lettura su dati di prova |
| `catalog` | Catalogo delle misure di sostegno (11 più «Altro») | US-04 | `catalog_measures` | Implementato (US-04: consultazione, e gestione Banco su `/banco/catalog` con inserimento, modifica, disattivazione e riattivazione (nessuna eliminazione), data e autore dell'ultima modifica) |
| `requests` | Ciclo di vita della richiesta: invio dall'OPT richiedente al Banco (US-07) e inoltro del Banco all'erogatore (US-09) | US-07, US-23, US-08a, US-08b, US-09, US-11 | `service_requests`, `request_proposals`, `request_outcome_notifications`, `request_outcome_seen` | US-07, US-23, US-09, US-11 |
| `providers` | Erogatori (OPT erogatrici e operatori), misure erogate e disponibilità | US-05, US-06 | `providers`, `provider_measures`, `offered_measures`, `offered_measure_slots` | Implementato (US-05: dichiarazione misure e capacità OPT, consultazione erogatori) |
| `communications` | Comunicazioni istituzionali del Banco e gruppi di destinatari | US-24, US-12 (US-13, US-14 dopo) | `recipient_groups`, `recipient_group_members`, `communications`, `communication_target_organizations`, `communication_target_operators` | Dopo l'MVP: gruppi di OPT e di operatori (US-24), invio a tutte le OPT, a tutti gli operatori o a un gruppo con esclusioni puntuali, area destinatari e promemoria (US-12) ([guida US-24](../sviluppo/17-us-24-gruppi-destinatari.md), [ADR-010](../adr/ADR-010-struttura-del-modulo-communications.md)) |

Nota sull'isolamento: l'isolamento dei dati tra OPT (QS-01) è imposto dai repository, che richiedono `organizationId` obbligatorio (AB-01, decisione K6, in [07-architecture-backlog.md](07-architecture-backlog.md)).

### Aree emerse e modulo che le possiede

Ogni area ha un solo modulo proprietario. Le Epic di [03-epic.md](../requirements/03-epic.md) non sono moduli: raggruppano le storie per obiettivo, non per confine tecnico.

* Account e ruoli → `identity` (US-01, US-02, US-03).
* Anagrafica di Banco e OPT → `organizations`.
* Catalogo delle misure → `catalog` (US-04).
* Erogatori, misure offerte e capacità → `providers` (US-05, US-06).
* Richieste, assegnazione, stato ed esito → `requests` (US-07, US-09, US-11, US-23).
* Comunicazioni: le notifiche di esito stanno in `requests` (ADR-006, ADR-007). Gruppi di destinatari (US-24) e invio delle comunicazioni (US-12) stanno in `communications`; allegati e conferma di lettura (US-13, US-14) restano rimandati (AB-03, AB-13) e andranno nello stesso modulo, secondo ADR-010.
* Monitoraggio trimestrale → modulo `reporting`, rimandato (US-15, US-16, US-17, US-18, US-21).

### Mappa storie MVP → modulo

Le colonne «Moduli usati via api» elencano le dipendenze del modulo che realizza la storia (§4), non di una singola classe. Le storie realizzate dopo l'MVP sono in fondo alla tabella.

| Storia | Modulo che la realizza | Moduli usati via api | Nota |
| --- | --- | --- | --- |
| US-02 | `identity` | `organizations` | Login per tutti i ruoli, dipende da US-19 |
| US-03 | `identity` | `organizations` | Quattro ruoli e aree protette per ruolo (matrice in [05-matrice-ruolo-funzione.md](../sviluppo/05-matrice-ruolo-funzione.md)) |
| US-07 | `requests` | `identity`, `catalog`, `providers` | Invio dall'OPT richiedente al Banco; stato «Inviata» |
| US-23 | `requests` | `identity`, `catalog`, `providers` | Stati della richiesta (quattro stati, decisione del PO dell'11/11) |
| US-09 | `requests` | `identity`, `catalog`, `providers` | Inoltro del Banco ai candidati; l'elenco degli erogatori per misura viene da `providers.api` |
| US-11 | `requests` | `identity`, `catalog`, `providers` | Stato ed esito, notifica interna ([ADR-006](../adr/ADR-006-notifiche-esito-in-requests.md)) |
| US-01 | `identity` | `organizations` | Creazione e revoca degli account, pagine `/admin/accounts/...` (`AdminController`); verificata nel codice |
| US-04 | `catalog` | `identity` | Consultazione e gestione Banco (`CatalogManagementService`) |
| US-05 | `providers` | `identity`, `catalog`, `organizations` | Dichiarazione di misure e capacità OPT |
| US-24 | `communications` | `identity`, `organizations` | Gruppi di destinatari del Banco; la tipologia dell'OPT si modifica dalla pagina `/admin/organizations/{id}/edit` di `organizations`. AC 3 nel form di invio di US-12 (`RecipientResolver`, ADR-010 §2) |
| US-12 | `communications` | `identity`, `organizations` | Invio del Banco e area comunicazioni dei destinatari; struttura e passi in ADR-010 |


**Moduli rimandati** (**Fonte**, slide: entrano quando le loro storie diventano obiettivo di un'iterazione): comunicazioni e notifiche (US-13, US-14, canale da decidere in OQ-04; il modulo `communications` è entrato con US-24 e US-12 e accoglierà queste storie), reporting (US-15, US-16, US-17, US-18, US-21) e appuntamenti. Gli appuntamenti sono fuori dal sistema per decisione del team del 4/11, riaperta da C7 (OQ-17): non è previsto un modulo.

### Dati di dominio principali

* `requests`: `ServiceRequest` con quattro stati, `RequestStatus`: *Inviata*, *In lavorazione*, *Accettata*, *Rifiutata* (decisione del PO dell'11/11, da validare con il gruppo e il committente). Nessun dato identificativo dell'assistito (QS-03).
* Riferimenti tra moduli solo per identificativo (UUID): `ServiceRequest` contiene l'id dell'OPT richiedente e l'id della misura, non le entità di `organizations` e `catalog` (**Proposta**, applica la regola 5).

### API esposte (Proposta)

| Modulo | Package | Interfaccia | Serve a |
| --- | --- | --- | --- |
| `identity` | `picus.identity.api` | `IdentityQueryService` | Utente corrente, ruolo e organizzazione di appartenenza |
| `organizations` | `picus.organizations.api` | `OrganizationQueryService` | Consultare l'anagrafica e verificare l'esistenza; lo stato attiva non è nel contratto corrente |
| `catalog` | `picus.catalog.api` | `CatalogQueryService` | Elenco delle misure attive, verifica di una misura |
| `providers` | `picus.providers.api` | `ProviderQueryService` | Erogatori per misura e comune |
| `requests` | `picus.requests.api` | `RequestQueryService`, `RequestView` | Consultare le richieste da altri moduli (esempio nelle slide) |
| `communications` | `picus.communications.api` | `RecipientGroupQueryService` | Gruppi di destinatari e risoluzione con esclusioni; oggi nessun altro modulo lo usa, l'invio di US-12 sta nello stesso modulo |

Firme complete, tipi scambiati, storie servite da ciascuna API e stato dei contratti e delle implementazioni: [09-api-dei-moduli.md](09-api-dei-moduli.md).

## 2. Struttura interna di un modulo

Ogni modulo ha il package `<modulo>` con cinque sotto-package `web`, `application`, `domain`, `infrastructure`, `api` (**Fonte**, slide). Il package radice `picus` è una **Proposta** del gruppo: le slide non lo fissano. Esempi per `requests`: le classi con asterisco sono esempi delle slide, le altre sono una **Proposta**.

| Package | Responsabilità | Classi di `requests` |
| --- | --- | --- |
| `web` | Controller Spring MVC e modelli per l'interfaccia. Riceve le richieste HTTP, valida l'input e chiama il livello application. Niente regole di business e accesso diretto ai repository | `RequestController`*, `SubmitRequestForm` |
| `application` | Implementa i casi d'uso, coordina il flusso, definisce i confini transazionali e integra dominio, repository e API di altri moduli. Implementa le interfacce di `api` | `RequestService`* (`submitRequest`, `takeCharge`, `proposeToProvider`, `recordAcceptance`, `rejectRequest`), `SubmitRequestCommand`, `RequestQueryServiceImpl` |
| `domain` | Concetti e regole di business: entità, value object, enumerazioni, interfacce di repository. Il più possibile indipendente da Spring MVC e dalla persistenza | `ServiceRequest`*, `RequestStatus`*, `RecipientType`, `RequestNote`, `ServiceRequestRepository`* |
| `infrastructure` | Adattatori tecnici: implementazione JPA dei repository e adattatori verso database o sistemi esterni | `JpaServiceRequestRepository`* |
| `api` | Contratti esposti agli altri moduli, senza esporre le classi interne | `RequestQueryService`*, `RequestView` |

Nota sulle slide: `RequestStatus` è indicato come "entity", ma è un'enumerazione. Qui è un'enumerazione del dominio con i quattro valori `INVIATA`, `IN_LAVORAZIONE`, `ACCETTATA`, `RIFIUTATA` (nomi in codice: **Proposta**).

Le slide precisano che non compare una dipendenza diretta `application` verso `infrastructure`: Spring Boot collega l'application service all'implementazione disponibile con la dependency injection.

```mermaid
flowchart LR
  subgraph M["Modulo requests"]
    W["web<br/>RequestController"] --> A["application<br/>RequestService"]
    A --> D["domain<br/>ServiceRequest, RequestStatus,<br/>ServiceRequestRepository"]
    I["infrastructure<br/>JpaServiceRequestRepository"] -->|"implements"| D
    A -->|"implements"| API["api<br/>RequestQueryService"]
  end
```

L'infrastructure dipende dal dominio (implementa l'interfaccia di repository), non il contrario. L'API è implementata dal livello application.

## 3. Dependency rules

Le cinque regole sono dalle slide (**Fonte**).

1. I componenti `web` invocano gli application service, mai i repository direttamente.
2. Gli application service coordinano i casi d'uso e dipendono da astrazioni del dominio.
3. L'infrastructure implementa i contratti di repository definiti dal dominio.
4. Gli altri moduli dipendono solo da un'API esposta del modulo.
5. Un modulo non accede alle entità, alle tabelle o ai repository interni di un altro modulo.
6. **Proposta** (AB-07): nessun ciclo di dipendenze tra moduli. Verificata da `ModuleRules.modulesAreFreeOfCycles` (test ArchUnit a ogni build).

Estensione **Proposta** (decisione del PO dell'11/11, da confermare nella sessione di validazione del gruppo): le regole sono verificate da test ArchUnit eseguiti a ogni build. È la voce AB-07 dell'[architecture backlog](07-architecture-backlog.md).

## 4. Uses view

Vista del codice di `main` (**Fonte**, slide, per la forma del diagramma; archi verificati con ricerca degli `import picus.<modulo>.`). Le frecce sono dipendenze `uses` verso il package `api` del modulo indicato. Il grafo è aciclico.

```mermaid
flowchart TD
  R["requests"] -->|"uses"| CA["catalog.api"]
  R -->|"uses"| IA["identity.api"]
  R -->|"uses"| PA["providers.api"]
  P["providers"] -->|"uses"| CA
  P -->|"uses"| IA
  P -->|"uses"| OA["organizations.api"]
  C["catalog"] -->|"uses"| IA
  I["identity"] -->|"uses"| OA
  CO["communications"] -->|"uses"| IA
  CO -->|"uses"| OA
```

Uso effettivo (archi del grafo): `requests` usa `identity.api` (utente corrente e organizzazione di appartenenza, quindi anche la verifica dell'OPT richiedente), `catalog.api` (nome e verifica della misura) e `providers.api` (erogatori per misura). **Correzione v0.3:** `requests` non usa `organizations.api`. La v0.2 lo indicava come uso previsto per verificare l'OPT richiedente, ma nel codice quella verifica passa da `identity.api`.

### Matrice delle dipendenze ammesse e vietate

Ordine a strati, dal più basso al più alto: `organizations` < `identity` < `catalog` < `providers` < `requests`. Ogni modulo può usare solo le api dei moduli più in basso. `communications` (US-24) sta sopra `identity` e `organizations` ed è fuori dalla catena degli altri: `ProductionArchitectureTests` gli consente solo `identity.api` e `organizations.api` (`communicationsDependsOnlyOnAllowedModuleApis`) e vieta agli altri moduli di usarlo (`noDomainModuleDependsOnCommunications`). L'invio di US-12 sta dentro `communications`, quindi non serve aprire questi archi. Una dipendenza verso l'alto chiuderebbe un ciclo, perché ogni modulo più alto dipende già, direttamente o indirettamente, da tutti quelli più in basso.

`organizations` non usa `identity.api`: per il controllo dei ruoli usa `@PreAuthorize` (Spring Security, vedi [09-api-dei-moduli.md](09-api-dei-moduli.md)), proprio per evitare un ciclo con `identity`, che usa `organizations`.

Righe: modulo che usa. Colonne: api usata.

| Modulo che usa | `organizations.api` | `identity.api` | `catalog.api` | `providers.api` | `requests.api` | `communications.api` |
| --- | --- | --- | --- | --- | --- | --- |
| `organizations` | — | ✗ | ✗ | ✗ | ✗ | ✗ |
| `identity` | ✓ | — | ✗ | ✗ | ✗ | ✗ |
| `catalog` | – | ✓ | — | ✗ | ✗ | ✗ |
| `providers` | ✓ | ✓ | ✓ | — | ✗ | ✗ |
| `requests` | – | ✓ | ✓ | ✓ | — | ✗ |
| `communications` | ✓ | ✓ | ✗ | ✗ | ✗ | — |

Legenda: ✓ usata · – ammessa, non usata · ✗ vietata (creerebbe un ciclo, oppure per `communications` esclusa dai test di architettura) · — stesso modulo.

Con US-05/#79, `providers.application` consulta anche `identity.api` (ruolo/OPT corrente), `catalog.api` (nome misura) e `organizations.api` (nome OPT). La lettura globale Banco resta un caso d'uso di providers, senza accesso diretto alle tabelle degli altri moduli. La relativa [guida](../sviluppo/12-us-05-misure-capacita.md) distingue dichiarazioni modificabili, profili US-09 e anagrafica demo.

## 5. Dipendenze interne di un modulo

Il diagramma nel paragrafo 2 mostra le dipendenze statiche dentro `requests`. Lo stesso schema vale per gli altri cinque moduli, con meno classi: in sola lettura, `web` e `application` espongono consultazione, `domain` contiene l'entità e il repository, `infrastructure` l'adattatore JPA.

## 6. Coerenza con le altre viste

I cinque moduli dell'MVP compaiono nella [component-and-connector view](04-component-connector-view.md), come componenti del runtime, e nella [deployment view](05-deployment-view.md), dove sono impacchettati insieme in `picus.jar`. Anche `communications` (US-24) è nello stesso `picus.jar`; le due viste non lo mostrano ancora come componente.

## 7. Coesione e accoppiamento per confine

Ogni modulo tiene insieme dati e regole che cambiano per le stesse ragioni (coesione). Attraverso il confine passano solo tipi del package `api`, con identificativi UUID (regola 5): nessuna entità o tabella è condivisa.

* **`identity`**: account, password e ruoli cambiano insieme, perché riguardano l'accesso. Espone `IdentityQueryService` (utente corrente, ruolo e organizzazione di appartenenza); `UserAccount` non esce dal modulo.
* **`organizations`**: anagrafica del Banco e delle OPT, gestita dall'amministrazione. Espone `OrganizationQueryService` (nome e verifica di esistenza); non dipende da altri moduli, e il controllo dei ruoli passa da `@PreAuthorize`.
* **`catalog`**: misure di sostegno e loro attivazione, gestite dal Banco. Espone `CatalogQueryService` (misure attive, verifica di una misura); le misure si disattivano e non si cancellano, così i riferimenti di richieste e offerte restano risolvibili.
* **`providers`**: erogatori, misure offerte e disponibilità, che cambiano insieme con le dichiarazioni delle OPT. Espone `ProviderQueryService` (erogatori per misura e comune); usa `identity`, `catalog` e `organizations` solo tramite le loro api.
* **`requests`**: ciclo di vita della richiesta e notifiche di esito ([ADR-006](../adr/ADR-006-notifiche-esito-in-requests.md)). Espone `RequestQueryService` e `RequestView`; il modulo non contiene dati identificativi dell'assistito (QS-03), e misure e OPT compaiono solo come UUID.
* **`communications`**: gruppi di destinatari e comunicazioni del Banco, che cambiano insieme con le esigenze di comunicazione. Espone `RecipientGroupQueryService` (gruppi e risoluzione dei destinatari con esclusioni puntuali). Un solo componente interno, `RecipientResolver`, decide chi riceve un invio (ADR-010 §2). OPT e operatori compaiono solo come UUID, fissati al momento dell'invio; nomi e tipologie si leggono da `organizations.api` e `identity.api`.
