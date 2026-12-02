# Module view

> **Versione 1.3 del 02/12/2026** · Stato: **verificata sul codice, da validare con il gruppo** · Fonti: slide ADD della docente (decomposizione iniziale, struttura interna dei moduli, dependency rules, module view), [04-product-backlog.md](../requirements/04-product-backlog.md), [07-mvp.md](../requirements/07-mvp.md).

> **Revisione del 2 dicembre 2026 (v1.3, #184):** verifica S3 sul commit `823af4d`. Aggiunti l'arco `shell → reporting.api` (#149), il ruolo di `shell` e di `shared.domain` (§1), le storie US-06, US-16, US-17 e US-18 nella mappa, la riga di `shell` nella matrice (§4) e i controlli che ArchUnit non fa (§3). Confronto con la baseline ed evidenze in [12-verifica-viste-s3.md](12-verifica-viste-s3.md).
>
> **Revisione del 1 dicembre 2026 (v1.2):** ripristinate le sezioni 3-7 (dependency rules, uses view, coesione), perse nel commit `842ad23` del 23/11, e allineate al codice; aggiornato lo stato di US-16 e US-18.
>
> **Revisione del 26 novembre 2026 (v1.1):** implementata **US-17** nel modulo `reporting`: riepilogo trimestrale per il Banco, a schermo e in CSV, su ipotesi OQ-14 e OQ-15 ([guida US-17](../sviluppo/24-us-17-export-portale.md), [ADR-011](../adr/ADR-011-confine-reporting-e-ciclo-trimestrale.md)).

> **Revisione del 26 novembre 2026 (v1.0):** implementata **US-15** nel modulo `reporting` ([ADR-011](../adr/ADR-011-confine-reporting-e-ciclo-trimestrale.md)): tabelle `operator_quarterly_sheets`, `operator_quarterly_sheet_categories` e `operator_quarterly_sheet_network_nodes`; compilazione in bozza, firma e invio trimestrale dell'Operatore pagato dal Banco e consultazione Banco delle sole schede inviate ([guida US-15](../sviluppo/23-us-15-scheda-trimestrale.md)).
>
> **Revisione del 26 novembre 2026 (v0.9):** attivato il settimo modulo `reporting` per **US-21 (#20)** secondo [ADR-011](../adr/ADR-011-confine-reporting-e-ciclo-trimestrale.md): tabelle `section_one_reports` e `section_one_entries`, compilazione in bozza e invio definitivo delle OPT, consultazione aggregata trimestrale lato Banco e contratto pubblico `reporting.api.SectionOneQueryService` ([guida US-21](../sviluppo/22-us-21-sezione-1-opt.md)).
>
> **Revisione del 24 novembre 2026 (v0.8):** implementata US-06 in `providers` (schede operatore, tabelle `operator_sheets` e `provider_municipalities`, tipo `OPERATORE_OPT` per gli operatori di tipo 3, comuni coperti per la prossimità di US-08a). Il contatto degli operatori del Banco passa da `identity.api` con `IdentityQueryService.findOperatorContact` (QS-04). [Guida US-06](../sviluppo/21-us-06-profilazione-operatori.md).
>
> **Revisione del 24 novembre 2026 (v0.7):** implementata US-14 (#18, passo 7 di [ADR-010](../adr/ADR-010-struttura-del-modulo-communications.md)) in `communications`: conferma di lettura sulla riga destinatario (`confirmed_at`, `confirmed_by_account_id`) e stato di lettura per il Banco. Nessuna tabella e nessun contratto nuovi ([guida US-14](../sviluppo/20-us-14-conferma-lettura.md)).
>
> **Revisione del 23 novembre 2026 (v0.6):** implementata US-13 (#17, passo 5 di [ADR-010](../adr/ADR-010-struttura-del-modulo-communications.md)) in `communications` con tabella `communication_attachments`, validazione formati PDF/DOCX/XLSX (max 10 MB) e download per Banco e destinatari. Resta rimandata US-14.
>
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
| `providers` | Erogatori (OPT erogatrici e operatori), misure erogate e disponibilità | US-05, US-06 | `providers`, `provider_measures`, `provider_municipalities`, `operator_sheets`, `offered_measures`, `offered_measure_slots` | Implementato (US-05: dichiarazione misure e capacità OPT, consultazione erogatori; US-06: schede operatore del Banco su `/banco/operators`, operatori di tipo 3 e comuni coperti, [guida US-06](../sviluppo/21-us-06-profilazione-operatori.md)) |
| `communications` | Comunicazioni istituzionali del Banco, gruppi di destinatari e allegati | US-24, US-12, US-13, US-14 | `recipient_groups`, `recipient_group_members`, `communications`, `communication_recipients`, `communication_target_organizations`, `communication_target_operators`, `communication_attachments` | Dopo l'MVP: gruppi di OPT e di operatori (US-24), invio con esclusioni puntuali e promemoria (US-12), destinatari fissati all'invio, area comunicazioni con apertura e badge (US-12d), allegati PDF/DOCX/XLSX max 10 MB e download destinatari (US-13), conferma di lettura e stato di lettura per il Banco (US-14) ([guida US-14](../sviluppo/20-us-14-conferma-lettura.md), [guida US-12d](../sviluppo/19-us-12d-area-comunicazioni.md), [guida US-13](../sviluppo/18-us-13-allegati-comunicazioni.md), [guida US-24](../sviluppo/17-us-24-gruppi-destinatari.md), [ADR-010](../adr/ADR-010-struttura-del-modulo-communications.md)) |
| `reporting` | Rendicontazione trimestrale: schede operatori e dati quantitativi di Sezione 1 delle OPT | US-21, US-15, US-16, US-17, US-18 (implementate; per US-16 la conservazione dei dati resta aperta, OQ-16) | `section_one_reports`, `section_one_entries`, `operator_quarterly_sheets`, `operator_quarterly_sheet_categories`, `operator_quarterly_sheet_network_nodes` | Dopo l'MVP: US-21 (Sezione 1 OPT), US-15 (scheda trimestrale operatore con firma digitale semplice e consultazione Banco su ipotesi OQ-06/OQ-14), US-16 (schede visibili solo al titolare e al Banco), US-17 (riepilogo trimestrale per il portale, su ipotesi OQ-14 e OQ-15) e US-18 (dashboard delle schede e preparazione del sollecito, senza dipendenze da `communications`) ([guida US-18](../sviluppo/25-us-18-dashboard-scadenze.md), [guida US-21](../sviluppo/22-us-21-sezione-1-opt.md), [guida US-15](../sviluppo/23-us-15-scheda-trimestrale.md), [guida US-17](../sviluppo/24-us-17-export-portale.md), [ADR-011](../adr/ADR-011-confine-reporting-e-ciclo-trimestrale.md)) |

Due package stanno fuori dai sette moduli funzionali, perché non hanno storie né dati propri:

| Package | Ruolo | Cosa usa | Chi lo usa |
| --- | --- | --- | --- |
| `shell` | Guscio dell'interfaccia: menu e contatori per ruolo (`ShellModelAdvice`), pagina di benvenuto e rinvio alla propria area (`HomeController`), formati delle date. Nessuna regola di business, nessuna tabella | Solo contratti di lettura: `requests.api` (`PendingWorkQueryService`), `communications.api` (`CommunicationInboxQueryService`), `reporting.api` (`QuarterlySheetReminderQueryService`; deviazione da ADR-011, si rimuove con [#211](https://github.com/SAD-2026-UNINA-Projects/picus-G04-NotSoSAD/issues/211)). Riceve conteggi, non dati | Nessun modulo (`modulesDoNotDependOnShell`) |
| `shared.domain` | Regole pure comuni, oggi il riconoscimento del codice fiscale (QS-03) | Nessun modulo | `requests`, `reporting` e `communications` |

Nota sull'isolamento: l'isolamento dei dati tra OPT (QS-01) è imposto dai repository, che richiedono `organizationId` obbligatorio (AB-01, decisione K6, in [07-architecture-backlog.md](07-architecture-backlog.md)).

### Aree emerse e modulo che le possiede

Ogni area ha un solo modulo proprietario. Le Epic di [03-epic.md](../requirements/03-epic.md) non sono moduli: raggruppano le storie per obiettivo, non per confine tecnico.

* Account e ruoli → `identity` (US-01, US-02, US-03).
* Anagrafica di Banco e OPT → `organizations`.
* Catalogo delle misure → `catalog` (US-04).
* Erogatori, misure offerte e capacità → `providers` (US-05 implementata; US-06 implementata: schede operatore, operatori di tipo 3 e comuni coperti).
* Richieste, assegnazione, stato ed esito → `requests` (US-07, US-09, US-11, US-23).
* Comunicazioni: le notifiche di esito stanno in `requests` (ADR-006, ADR-007). Gruppi di destinatari (US-24), invio delle comunicazioni (US-12) e gestione allegati (US-13) stanno in `communications`, insieme alla conferma di lettura (US-14) secondo ADR-010. Canali esterni e solleciti automatici restano rimandati (OQ-04, OQ-13).
* Monitoraggio trimestrale → modulo `reporting` ([ADR-011](../adr/ADR-011-confine-reporting-e-ciclo-trimestrale.md)). Implementate **US-21** (#20, Sezione 1 OPT), **US-15** (scheda trimestrale operatori), **US-16** (regole di accesso ai dati dell'operatore), **US-17** (riepilogo trimestrale per il portale, su ipotesi OQ-14 e OQ-15) e **US-18** (dashboard delle schede e sollecito, [guida US-18](../sviluppo/25-us-18-dashboard-scadenze.md)). Resta aperta la conservazione dei dati (OQ-16).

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
| US-13 | `communications` | `identity`, `organizations` | Caricamento allegati (PDF, DOCX, XLSX; max 10 MB) in composizione e download per Banco e destinatari autorizzati |
| US-14 | `communications` | `identity`, `organizations` | Conferma di lettura sulla riga destinatario; percentuale, non lettori e registro di lettura per il Banco |
| US-21 | `reporting` | `identity`, `organizations`, `catalog` | Dati quantitativi di Sezione 1 delle OPT (bozza e invio definitivo), aggregati trimestrali Banco ([guida US-21](../sviluppo/22-us-21-sezione-1-opt.md)) |
| US-06 | `providers` | `identity`, `organizations`, `catalog` | Schede degli operatori gestite dal Banco ([guida US-06](../sviluppo/21-us-06-profilazione-operatori.md)) |
| US-15 | `reporting` | `identity` | Scheda trimestrale degli Operatori pagati dal Banco (bozza, firma, invio e consultazione Banco sulle sole schede inviate, [guida US-15](../sviluppo/23-us-15-scheda-trimestrale.md)) |
| US-16 | `reporting` | `identity` | Accesso alla scheda solo per il titolare e, se inviata, per il Banco (QS-04) |
| US-17 | `reporting` | `identity`, `organizations`, `requests` | Riepilogo e CSV per il portale. L'arco `reporting → requests.api` porta solo i conteggi delle richieste per OPT ([guida US-17](../sviluppo/24-us-17-export-portale.md)) |
| US-18 | `reporting` | `identity` | Dashboard delle schede. Il sollecito apre il form di `communications` **dal browser**, con una POST: nessuna dipendenza Java tra i due moduli ([C&C §4.2](04-component-connector-view.md#42-dalla-dashboard-al-sollecito-inviato)) |


**Moduli rimandati** (**Fonte**, slide: entrano quando le loro storie diventano obiettivo di un'iterazione): canali esterni delle comunicazioni (OQ-04; il modulo `communications` è entrato con US-24, US-12, US-13 e US-14; il modulo `reporting` è entrato con US-21 per la Sezione 1) e appuntamenti. Gli appuntamenti sono fuori dal sistema per decisione del team del 4/11, riaperta da C7 (OQ-17): non è previsto un modulo.

### Dati di dominio principali

* `requests`: `ServiceRequest` con quattro stati, `RequestStatus`: *Inviata*, *In lavorazione*, *Accettata*, *Rifiutata* (decisione del PO dell'11/11, da validare con il gruppo e il committente). Nessun dato identificativo dell'assistito (QS-03).
* Riferimenti tra moduli solo per identificativo (UUID): `ServiceRequest` contiene l'id dell'OPT richiedente e l'id della misura, non le entità di `organizations` e `catalog` (**Proposta**, applica la regola 5).

### API esposte (Proposta)

| Modulo | Package | Interfaccia | Serve a |
| --- | --- | --- | --- |
| `identity` | `picus.identity.api` | `IdentityQueryService` | Utente corrente, ruolo e organizzazione di appartenenza |
| `organizations` | `picus.organizations.api` | `OrganizationQueryService`, `OrganizationAdministrationService`, `MunicipalityDirectory` | Consultare l'anagrafica e verificare l'esistenza (lo stato attiva non è nel contratto corrente), registrare un'OPT, elenco dei comuni della Campania e adiacenze |
| `catalog` | `picus.catalog.api` | `CatalogQueryService` | Elenco delle misure attive, verifica di una misura |
| `providers` | `picus.providers.api` | `ProviderQueryService` | Erogatori per misura e comune |
| `requests` | `picus.requests.api` | `RequestQueryService`, `RequestStatisticsQueryService`, `PendingWorkQueryService` | Consultare le richieste da altri moduli (esempio nelle slide), conteggi per il riepilogo trimestrale (`reporting`), contatori del menu (`shell`) |
| `communications` | `picus.communications.api` | `RecipientGroupQueryService`, `CommunicationInboxQueryService` | Gruppi di destinatari e badge delle comunicazioni non lette (`shell`) |
| `reporting` | `picus.reporting.api` | `SectionOneQueryService`, `QuarterlySheetReminderQueryService` | Aggregati trimestrali di Sezione 1 (solo consegne `Inviata`, senza dati PII; nessun consumatore per ora) e numero di operatori da sollecitare (`shell`) |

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

**Cosa ArchUnit non controlla.** Le regole guardano le dipendenze tra classi Java. Restano alla revisione:

* i collegamenti che passano dal browser (indirizzi e nomi dei campi nei template), come il sollecito di US-18 (AB-15);
* la proprietà delle tabelle. Nessun modulo usa SQL nativo e le query JPQL leggono solo entità del proprio modulo: verificato a mano il 02/12/2026;
* quali contratti usa `shell`: la regola 4 gli impone di passare dalle `api`, ma non c'è un elenco chiuso come per `communications` e `reporting`. Per questo è potuto entrare l'arco verso `reporting.api`, che il gruppo ha deciso di rimuovere (AB-16, [#211](https://github.com/SAD-2026-UNINA-Projects/picus-G04-NotSoSAD/issues/211));
* il significato dei contratti: `ApiContractsTests` verifica nomi e assenza di dati identificativi, non cosa restituiscono.

**Eccezione controllata (`picus.shared.domain`)**: il package `picus.shared.domain` ospita esclusivamente value object e regole di dominio pure condivise da più moduli (come il riconoscimento sintattico prudenziale e la validazione completa dei codici fiscali italiani per `QS-03`). Non può dipendere da alcun modulo applicativo né da infrastruttura o framework web (verificato da `ModuleRules` e `ProductionArchitectureTests`).

## 4. Uses view

Vista del codice di `main` al 02/12/2026, commit `823af4d` (**Fonte**, slide, per la forma del diagramma; archi verificati con ricerca degli `import picus.<modulo>.`). Le frecce sono dipendenze `uses` verso il package `api` del modulo indicato. Il grafo è aciclico.

```mermaid
flowchart TD
  R["requests"] -->|"uses"| CA["catalog.api"]
  R -->|"uses"| IA["identity.api"]
  R -->|"uses"| OA["organizations.api"]
  R -->|"uses"| PA["providers.api"]
  P["providers"] -->|"uses"| CA
  P -->|"uses"| IA
  P -->|"uses"| OA
  C["catalog"] -->|"uses"| IA
  I["identity"] -->|"uses"| OA
  CO["communications"] -->|"uses"| IA
  CO -->|"uses"| OA
  RE["reporting"] -->|"uses"| CA
  RE -->|"uses"| IA
  RE -->|"uses"| OA
  RE -->|"uses"| RA["requests.api"]
  SH["shell (guscio)"] -->|"uses"| RA
  SH -->|"uses"| COA["communications.api"]
  SH -->|"uses"| REA["reporting.api"]
```

`requests`, `reporting` e `communications` usano anche il kernel `shared.domain`, che non è un modulo. `requests` usa `organizations.api` per l'elenco dei comuni (`MunicipalityDirectory`) nella mappa dei candidati.

**Tra `reporting` e `communications` non c'è nessun arco**, in nessuno dei due versi: il sollecito di US-18 passa dal browser.

### Matrice delle dipendenze ammesse e vietate

Ordine a strati, dal più basso al più alto: `organizations` < `identity` < `catalog` < `providers` < `requests` < `reporting`. Ogni modulo può usare solo le api dei moduli più in basso. `communications` (US-24) sta sopra `identity` e `organizations` ed è fuori dalla catena: `ProductionArchitectureTests` gli consente solo le loro api (`communicationsDependsOnlyOnAllowedModuleApis`) e vieta agli altri moduli di usarlo (`noDomainModuleDependsOnCommunications`). Allo stesso modo `reporting` può usare solo `identity.api`, `organizations.api`, `catalog.api`, `requests.api` e `shared.domain` (`reportingDependsOnlyOnAllowedModuleApis`), e nessun modulo di dominio può usarlo (`noDomainModuleDependsOnReporting`). Nessun modulo dipende da `shell` (`modulesDoNotDependOnShell`): per questo `shell` può leggere dai moduli più in alto senza creare cicli. Che un arco non crei cicli non basta ad ammetterlo: `shell → reporting.api` è una deviazione nota, da rimuovere ([#211](https://github.com/SAD-2026-UNINA-Projects/picus-G04-NotSoSAD/issues/211)).

`organizations` non usa `identity.api`: per il controllo dei ruoli usa `@PreAuthorize` (Spring Security, vedi [09-api-dei-moduli.md](09-api-dei-moduli.md)), proprio per evitare un ciclo con `identity`, che usa `organizations`.

Righe: modulo che usa. Colonne: api usata.

| Modulo che usa | `organizations.api` | `identity.api` | `catalog.api` | `providers.api` | `requests.api` | `communications.api` | `reporting.api` |
| --- | --- | --- | --- | --- | --- | --- | --- |
| `organizations` | — | ✗ | ✗ | ✗ | ✗ | ✗ | ✗ |
| `identity` | ✓ | — | ✗ | ✗ | ✗ | ✗ | ✗ |
| `catalog` | – | ✓ | — | ✗ | ✗ | ✗ | ✗ |
| `providers` | ✓ | ✓ | ✓ | — | ✗ | ✗ | ✗ |
| `requests` | ✓ | ✓ | ✓ | ✓ | — | ✗ | ✗ |
| `communications` | ✓ | ✓ | ✗ | ✗ | ✗ | — | ✗ |
| `reporting` | ✓ | ✓ | ✓ | ✗ | ✓ | ✗ | — |
| `shell` (guscio) | – | – | – | – | ✓ | ✓ | ✓ (da rimuovere, #211) |

Legenda: ✓ usata · – ammessa, non usata · ✗ vietata (creerebbe un ciclo, oppure è esclusa dai test di architettura) · — stesso modulo.

## 5. Dipendenze interne di un modulo

Il diagramma nel paragrafo 2 mostra le dipendenze statiche dentro `requests`. Lo stesso schema vale per gli altri moduli.

## 6. Coerenza con le altre viste

Tutti i moduli sono impacchettati insieme in `picus.jar` ([deployment view](05-deployment-view.md)). La [component-and-connector view](04-component-connector-view.md) descrive il flusso dell'MVP e il percorso della demo S3 tra `reporting` e `communications`.

I PDF `docs/Diagrams/PICUS – Module view - 1…6` sono del 18/11/2026 e mostrano cinque moduli: sono una **baseline storica** ([elenco](../Diagrams/README.md)). Fa fede questo documento.

## 7. Coesione e accoppiamento per confine

Ogni modulo tiene insieme dati e regole che cambiano per le stesse ragioni (coesione). Attraverso il confine passano solo tipi del package `api`, con identificativi UUID (regola 5): nessuna entità o tabella è condivisa.

* **`identity`**: account, password e ruoli cambiano insieme, perché riguardano l'accesso. Espone `IdentityQueryService` (utente corrente, ruolo e organizzazione di appartenenza); `UserAccount` non esce dal modulo.
* **`organizations`**: anagrafica del Banco e delle OPT, gestita dall'amministrazione. Espone `OrganizationQueryService` (nome e verifica di esistenza), `OrganizationAdministrationService` (registrazione di un'OPT) e `MunicipalityDirectory` (comuni della Campania); non dipende da altri moduli, e il controllo dei ruoli passa da `@PreAuthorize`.
* **`catalog`**: misure di sostegno e loro attivazione, gestite dal Banco. Espone `CatalogQueryService` (misure attive, verifica di una misura); le misure si disattivano e non si cancellano, così i riferimenti di richieste e offerte restano risolvibili.
* **`providers`**: erogatori, misure offerte e disponibilità, che cambiano insieme con le dichiarazioni delle OPT. Espone `ProviderQueryService` (erogatori per misura e comune); usa `identity`, `catalog` e `organizations` solo tramite le loro api.
* **`requests`**: ciclo di vita della richiesta e notifiche di esito ([ADR-006](../adr/ADR-006-notifiche-esito-in-requests.md)). Espone `RequestQueryService`, `RequestStatisticsQueryService` e `PendingWorkQueryService`; il modulo non contiene dati identificativi dell'assistito (QS-03), e misure e OPT compaiono solo come UUID.
* **`communications`**: gruppi di destinatari e comunicazioni del Banco, che cambiano insieme con le esigenze di comunicazione. Espone `RecipientGroupQueryService` (gruppi e risoluzione dei destinatari con esclusioni puntuali) e `CommunicationInboxQueryService` (comunicazioni non lette, per `shell`). Un solo componente interno, `RecipientResolver`, decide chi riceve un invio (ADR-010 §2). OPT e operatori compaiono solo come UUID, fissati al momento dell'invio; nomi e tipologie si leggono da `organizations.api` e `identity.api`.
* **`reporting`**: schede trimestrali, dati di Sezione 1 e riepilogo per il portale, che cambiano insieme con la rendicontazione ([ADR-011](../adr/ADR-011-confine-reporting-e-ciclo-trimestrale.md)). Espone `SectionOneQueryService` e `QuarterlySheetReminderQueryService` (un solo numero, per il menu); legge le richieste solo tramite `requests.api`.
