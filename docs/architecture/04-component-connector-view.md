# Component-and-connector view

> **Versione 0.1 dell'11/11/2026** · Stato: **bozza da validare con il gruppo** · Fonti: slide ADD della docente (C&C view, run-time interaction flow, Spring MVC flow), [03-module-view.md](03-module-view.md), [07-mvp.md](../requirements/07-mvp.md).

La vista risponde alla domanda "come si comporta il sistema a runtime?": mostra i componenti principali e come collaborano durante un caso d'uso. La catena di componenti e il flusso sono dalle slide (**Fonte**). Il caso d'uso scelto e i dettagli delle chiamate sono una **Proposta**.

## 1. Componenti e connettori

Catena dalle slide: Browser, Spring MVC Controller, Application Service, Domain Model, JPA Repository, database relazionale.

```mermaid
flowchart LR
  B["Browser<br/>pagine Thymeleaf"] -->|"HTTPS richiesta e risposta"| C["Spring MVC Controller<br/>RequestController"]
  C -->|"chiamata di metodo"| S["Application Service<br/>RequestService"]
  S -->|"chiamata di metodo"| D["Domain Model<br/>ServiceRequest"]
  S -->|"interfaccia di repository"| R["JPA Repository<br/>JpaServiceRequestRepository"]
  R -->|"JDBC"| DB[("Database relazionale")]
```

| Componente | Tipo | Modulo (module view) |
| --- | --- | --- |
| Browser | Client sul dispositivo dell'utente | fuori dal sistema |
| Spring MVC Controller | Componente `web` | `requests.web` |
| Application Service | Componente `application` | `requests.application` |
| Domain Model | Entità e regole | `requests.domain` |
| JPA Repository | Adattatore `infrastructure` che implementa l'interfaccia del dominio | `requests.infrastructure` |
| Database relazionale | Archivio dei dati | fuori dal codice |

L'Application Service di `requests` collabora anche con le API di `identity`, `organizations`, `catalog` e `providers` (stessi cinque moduli della [module view](03-module-view.md)): sono chiamate di metodo dentro la stessa JVM, non chiamate di rete.

| Connettore | Tra | Natura |
| --- | --- | --- |
| HTTPS richiesta e risposta | Browser e controller | Protocollo, vedi [05-deployment-view.md](05-deployment-view.md) |
| Chiamata di metodo | Controller, Application Service, Domain Model | Sincrona, nella stessa JVM |
| Dependency injection | Application Service e implementazione del repository | Spring Boot collega l'interfaccia del dominio all'adattatore JPA (**Fonte**, slide) |
| JDBC | Adattatore JPA e database | Sincrono, transazione locale |

## 2. Flusso a runtime

Dalle slide (**Fonte**): il browser invia una richiesta HTTPS a un controller Spring MVC. Il controller traduce la richiesta web e delega all'application service. L'application service coordina il caso d'uso e invoca il domain model, dove stanno le regole e le transizioni di stato. Per i dati persistenti usa un'interfaccia di repository, che un adattatore JPA implementa e collega al database relazionale. Il risultato torna al controller e poi alla vista.

## 3. Caso d'uso: l'OPT richiedente invia la richiesta al Banco (US-07)

È la storia US-07, "Invio richiesta (OPT richiedente → Banco)". Il caso d'uso è il primo passo del flusso MVP ed è quello del walking skeleton. Il diagramma è una **Proposta**: le chiamate alle API di `identity`, `organizations` e `catalog` sono quelle previste per l'MVP completo. Il walking skeleton le sostituisce con valori fissi (vedi [06-walkthrough-mvp-e-walking-skeleton.md](06-walkthrough-mvp-e-walking-skeleton.md)).

```mermaid
sequenceDiagram
  actor U as Operatore OPT richiedente
  participant B as Browser
  participant C as RequestController
  participant S as RequestService
  participant I as identity.api
  participant O as organizations.api
  participant K as catalog.api
  participant D as ServiceRequest
  participant R as JpaServiceRequestRepository
  participant DB as Database
  U->>B: compila il form (misura, destinatario, nota)
  B->>C: POST form via HTTPS
  C->>C: validazione di base del form
  C->>S: submitRequest(comando)
  S->>I: utente corrente e organizzazione
  S->>O: l'OPT richiedente esiste ed è attiva
  S->>K: la misura è nel catalogo
  S->>D: crea la richiesta (stato Inviata, nota senza codice fiscale)
  S->>R: save(richiesta)
  R->>DB: INSERT
  DB-->>R: ok
  R-->>S: richiesta salvata
  S-->>C: identificativo della pratica
  C-->>B: redirect alla pagina di dettaglio
  B-->>U: stato Inviata e identificativo
```

Punti da notare:

* il controller non accede mai al repository (regola 1);
* l'organizzazione richiedente viene dall'utente autenticato, non dal form (QS-01);
* la regola sul testo libero (nessun codice fiscale) è nel dominio (QS-03): se la nota la viola, la creazione fallisce e il controller mostra un avviso;
* la transazione è locale e copre `save` (decisione di confine transazionale nel livello application, **Fonte** slide).

## 4. Stesso schema per il resto dell'MVP

Gli altri casi d'uso usano la stessa catena di componenti, con altri metodi di `RequestService` (**Proposta**):

| Caso d'uso | Metodo di `RequestService` | Transizione |
| --- | --- | --- |
| US-23: il Banco prende in carico la richiesta più vecchia | `takeCharge` | *Inviata* in *In lavorazione* |
| US-09, "Inoltro all'erogatore: proposta sequenziale e rifiuti": il Banco sceglie l'erogatore (OPT erogatrice, operatore o Centro PICUS) e gli inoltra la richiesta | `proposeToProvider` | nessuna (resta *In lavorazione*) |
| US-09: l'erogatore accetta e il Banco registra | `recordAcceptance` | *In lavorazione* in *Accettata* |
| US-09: il Banco chiude la richiesta con motivazione | `rejectRequest` | *In lavorazione* in *Rifiutata* |
| US-11: l'OPT richiedente vede lo stato | consultazione per organizzazione | nessuna |

## 5. Moduli aggiunti dopo l'MVP (aggiornamento del 01/12/2026)

`communications` (US-24, US-12…US-14) e `reporting` (US-21, US-15…US-18) usano la stessa catena di componenti del paragrafo 1: controller, application service, dominio, repository JPA e database, nella stessa JVM. Collaborano con gli altri moduli solo tramite le api ([uses view](03-module-view.md#4-uses-view)). Anche `shell` legge i contatori del menu tramite `requests.api` e `communications.api`. Non si aggiungono nodi né chiamate di rete tra moduli.
