# Dove mettere il codice

> **Versione 0.1 dell'11/11/2026** · Stato: **proposta, da validare con il gruppo** · Fonti: [03-module-view.md](../architecture/03-module-view.md) §2 e §3 (regole dalle slide, **Fonte**), [09-api-dei-moduli.md](../architecture/09-api-dei-moduli.md), [06-walkthrough-mvp-e-walking-skeleton.md](../architecture/06-walkthrough-mvp-e-walking-skeleton.md) §4.4, [ADR-003](../adr/ADR-003-struttura-interna-dei-moduli.md), [ADR-004](../adr/ADR-004-strategia-di-persistenza.md).

Questa guida dice in quale package va ogni classe e che cosa può importare. I test di architettura controllano queste regole a ogni `mvn verify`.

## 1. La struttura in breve

PICUS è un monolite, cioè un solo programma, diviso in **moduli**: i cinque della baseline, `identity`, `organizations`, `catalog`, `requests`, `providers`, più `communications`, attivato con US-24 ([ADR-009](../adr/ADR-009-modulo-communications-per-i-gruppi-di-destinatari.md), da validare), e `reporting`, attivato con US-21 ([ADR-011](../adr/ADR-011-confine-reporting-e-ciclo-trimestrale.md), da validare). Ogni modulo è diviso in cinque **livelli**, che sono package. Il package radice è `picus`, quindi il livello `web` del modulo `requests` è `picus.requests.web`.

| Livello | Che cosa contiene | Esempi in `requests` |
| --- | --- | --- |
| `web` | Controller e form delle pagine. Riceve la richiesta HTTP, valida l'input e chiama l'application. | `RequestController`, `SubmitRequestForm` |
| `application` | Casi d'uso: coordina il flusso, gestisce le transazioni, usa il dominio e le API degli altri moduli. | `RequestService`, `SubmitRequestCommand`, `RequestQueryServiceImpl` |
| `domain` | Entità, value object, enumerazioni e interfacce dei repository. Non dipende dagli altri livelli. | `ServiceRequest`, `RequestStatus`, `RequestNote`, `ServiceRequestRepository` |
| `infrastructure` | Adattatori tecnici, per esempio la persistenza JPA. | `JpaServiceRequestRepository` |
| `api` | Contratti che gli altri moduli possono usare, con i tipi che scambiano. | `RequestQueryService`, `RequestView`, `RequestState` |

Ogni package ha già un file `package-info.java` con la sua responsabilità. Lascialo e aggiornalo se cambi il ruolo del package.

Il package `shell` contiene la pagina iniziale e gli elementi comuni delle pagine (testata, contatori del menu, formato delle date). Non è un modulo: nessun modulo può dipenderne. Il package `shared.domain` contiene solo regole di dominio pure condivise, come il riconoscimento dei codici fiscali: non è un modulo e non può dipendere da nessun modulo.

**Convenzione di nomi:** nomi di classi e metodi in inglese, commenti e Javadoc in italiano, come nelle slide.

## 2. Devo scrivere X: dove va?

| Devo scrivere | Va nel package | Esempio in `requests` |
| --- | --- | --- |
| Il controller di una pagina | `web` | `RequestController` |
| Il form di una pagina, con i suoi campi e la validazione | `web` | `SubmitRequestForm` |
| Un caso d'uso (cosa succede quando si invia una richiesta) | `application` | `RequestService`, metodo `submitRequest` |
| I dati in ingresso di un caso d'uso | `application` | `SubmitRequestCommand` |
| L'implementazione di un contratto API del proprio modulo | `application` | `RequestQueryServiceImpl` |
| Un'entità, cioè un oggetto con identità e stato | `domain` | `ServiceRequest` |
| Un value object, cioè un valore con regole e senza identità | `domain` | `RequestNote` |
| Un'enumerazione | `domain` | `RequestStatus`, `RecipientType` |
| L'interfaccia di un repository | `domain` | `ServiceRequestRepository` |
| L'adattatore JPA che implementa un repository | `infrastructure` | `JpaServiceRequestRepository` |
| Un contratto per gli altri moduli (interfaccia, record, enum) | `api` | `RequestQueryService`, `RequestView`, `RequestState` |
| Una pagina HTML (Thymeleaf) | `src/main/resources/templates/<modulo>/` | `templates/requests/new.html` |
| Un test | stesso package, sotto `src/test/java` | `src/test/java/picus/requests/web/...` |

`RequestStatus` (dominio) e `RequestState` (api) sono due enumerazioni distinte. Il dominio non esce dal modulo: il livello `application` converte l'uno nell'altro.

**Lombok e Mockito** ([ADR-002](../adr/ADR-002-spring-mvc-thymeleaf.md), Conseguenze). Command, form e contratti `api` sono `record` Java, senza Lombok. Su entità e servizi si può usare Lombok, per esempio `@Getter` e `@RequiredArgsConstructor` per l'iniezione via costruttore, ma senza `@Data` o `@Setter`. Nei test dei servizi `application` i repository e le API degli altri moduli si sostituiscono con mock Mockito (`@ExtendWith(MockitoExtension.class)`, `@Mock`): così il test non avvia Spring.

## 3. Le regole di dipendenza

Le regole derivano dalla module view ([03-module-view.md](../architecture/03-module-view.md) §3). Per ciascuna trovi la forma operativa, un esempio corretto e uno sbagliato. Gli esempi mostrano solo gli import. Il primo commento indica il package in cui si trova la classe.

### Regola 1: il controller chiama il servizio, mai il repository

Il componente `web` invoca gli application service e non tocca mai un repository o l'infrastructure. Il test `ProductionArchitectureTests` fallisce se una classe `web` dipende da un tipo nel package `infrastructure` o il cui nome finisce per `Repository`.

Corretto:

```java
// package picus.requests.web
import picus.requests.application.RequestService;
```

Sbagliato:

```java
// package picus.requests.web
import picus.requests.domain.ServiceRequestRepository;
```

### Regola 2: l'application usa il dominio e le API, non web né infrastructure

Il livello `application` coordina i casi d'uso e dipende da astrazioni del dominio: entità, enumerazioni, interfacce dei repository. Non dipende da `web` né da `infrastructure`.

Corretto:

```java
// package picus.requests.application
import picus.requests.domain.ServiceRequestRepository;
```

Sbagliato:

```java
// package picus.requests.application
import picus.requests.infrastructure.JpaServiceRequestRepository;
```

Il dominio segue una regola in più: non dipende da nessun altro livello né da `org.springframework.web`. Le annotazioni JPA sono ammesse (ADR-004).

### Regola 3: l'infrastructure implementa il dominio, non dipende dai livelli superiori

Il livello `infrastructure` contiene gli adattatori: implementa le interfacce di repository definite nel dominio. Non dipende da `web` né da `application`.

Corretto:

```java
// package picus.requests.infrastructure
import picus.requests.domain.ServiceRequestRepository;
```

Sbagliato:

```java
// package picus.requests.infrastructure
import picus.requests.application.RequestService;
```

### Regola 4: gli altri moduli si usano solo tramite il loro package api

Un modulo usa un altro modulo solo tramite il package `api` di quest'ultimo. Non usa mai le classi interne. Il test `ProductionArchitectureTests` fallisce se una classe dipende da una classe di un altro modulo che non sta in `api`.

Corretto:

```java
// package picus.requests.application
import picus.catalog.api.CatalogQueryService;
```

Sbagliato:

```java
// package picus.requests.application
import picus.catalog.domain.Measure; // esempio illustrativo: Measure non esiste nella base
```

### Regola 5: il package api espone contratti, non classi interne

Il package `api` contiene solo interfacce, record ed enumerazioni. Non espone né usa classi di `domain`, `application`, `infrastructure` o `web`. I test `ApiContractsTests` controllano che i tipi in `api` siano solo questi.

Corretto:

```java
// package picus.catalog.api
import java.util.UUID;
public record MeasureView(UUID id, String name, String description) {}
```

Sbagliato:

```java
// package picus.catalog.api
import picus.catalog.domain.Measure; // esempio illustrativo: Measure non esiste nella base
public interface CatalogQueryService { Measure findById(UUID measureId); }
```

## 4. Come usare un altro modulo

Il flusso della richiesta usa altri moduli solo tramite il loro contratto `api`. Per esempio, `requests` riceve `CatalogQueryService` dal contenitore Spring:

```java
// in picus.requests.application.RequestService
private final CatalogQueryService catalogQueryService;

RequestService(ServiceRequestRepository repository, CatalogQueryService catalogQueryService) { ... }
```

Regole pratiche:

- Inietti sempre l'interfaccia del modulo. Non inietti mai la sua implementazione.
- L'implementazione sta nel livello `application` del modulo proprietario. Spring la collega all'interfaccia da solo (03-module-view.md §2).
- Se ti serve un dato che il contratto non espone, non aggirare la regola. Apri un'issue e una PR che cambia il contratto, come descritto in [09-api-dei-moduli.md](../architecture/09-api-dei-moduli.md) §6.
- Finché un contratto non ha un'implementazione, lo skeleton usa valori fissi. Vedi [03-guida-walking-skeleton.md](03-guida-walking-skeleton.md).

## 5. Che cosa non fare

- **Non mettere dati identificativi degli assistiti nel modello.** Niente nome, cognome, codice fiscale o indirizzo in entità, value object o record API (QS-03). `ApiContractsTests` controlla i record in `api` anche per nomi di componenti come `firstname` o `codicefiscale`.
- **Non scrivere SQL nativo.** Si usa JPA con Spring Data (ADR-004).
- **Non far dipendere un modulo da `shell`.** Il test `modulesDoNotDependOnShell` lo impedisce.
- **Non mettere classi di implementazione nei package `api`.** Lì ci sono solo contratti (`ApiContractsTests`).
- **Non modificare un contratto API senza un'issue e una PR.** Altri moduli dipendono da lui (09 §6).
- **Non disattivare o modificare una regola per far passare la build.** La regola va rispettata, non tolta (03 §3).
- **Non modificare le fixture `archfixture`.** Vedi la sezione 6.

## 6. Le fixture `archfixture`

La cartella `src/test/java/picus/archfixture/` contiene classi di prova usate dai test di architettura:

- `good`: codice che rispetta tutte le regole. `ModuleRulesTests` verifica che passi tutti i controlli.
- `bad`: una violazione per ogni regola. `ModuleRulesTests` verifica che ogni regola la trovi.

Servono perché una regola che non trova mai violazioni passerebbe sempre senza dire nulla. Le fixture non fanno parte del codice vero: `ProductionArchitectureTests` le esclude.

**Non modificarle, non spostarle e non copiarle nel codice di produzione.** Se un test sulle fixture fallisce, chiedi al gruppo prima di cambiare qualcosa.

## 7. Un test di architettura fallisce

Se `ProductionArchitectureTests` fallisce, Maven mostra un messaggio come questo. È stato ottenuto sulla base durante una prova: le due classi temporanee create in `requests` e in `catalog` sono state cancellate.

```text
Architecture Violation [Priority: MEDIUM] - Rule 'classes that reside in a package 'picus..' should use other modules only through their api, because regole 4 e 5 di docs/architecture/03-module-view.md §3: gli altri moduli si usano solo tramite api, mai tramite interni' was violated (1 times):
picus.requests.web.TempRequestsController dipende da picus.catalog.domain.TempCatalogEntity, nel modulo 'catalog', fuori dal package api picus.catalog.api
```

Lettura riga per riga:

- `Architecture Violation`: ArchUnit, la libreria che esegue i controlli, ha trovato una violazione. La build fallisce.
- `Rule '...'`: il nome della regola, scritto in inglese da ArchUnit. Dopo `because` c'è il motivo, che in PICUS è scritto in italiano: le regole 4 e 5 di `03-module-view.md` §3.
- `(1 times)`: quante violazioni ci sono.
- `picus.requests.web.TempRequestsController`: la classe che viola la regola. Sta nel modulo `requests`, livello `web`.
- `dipende da picus.catalog.domain.TempCatalogEntity`: la classe usata. Sta nel livello `domain` del modulo `catalog`, cioè un suo interno.
- `nel modulo 'catalog', fuori dal package api picus.catalog.api`: la classe usata sarebbe dovuta stare nel package `api` di `catalog`.

Come si corregge:

1. Chiediti perché il tuo modulo ha bisogno di quella classe.
2. Se ti serve un dato o un'operazione di `catalog`, chiedila tramite il contratto `CatalogQueryService` in `catalog.api`. Se il contratto non c'è, apri un'issue e una PR che lo aggiunge (09 §6).
3. Non esporre entità o classi di dominio: il contratto restituisce record di sola lettura, come `MeasureView`.
4. Se la classe che viola sta nel livello sbagliato (per esempio un controller che usa un repository), spostala nel livello giusto.
5. Esegui di nuovo `mvn verify`.

Gli altri messaggi hanno la stessa struttura: cambia il nome della regola e le classi coinvolte.
