# Audit MVC: anti-pattern rilevati e correzioni

> **Versione 0.1 del 16/11/2026** · Stato: **audit interno, da validare con il gruppo** · Fonti: [03-module-view.md](../architecture/03-module-view.md) §3, [02-dove-mettere-il-codice.md](02-dove-mettere-il-codice.md), [ADR-003](../adr/ADR-003-struttura-interna-dei-moduli.md).

## Scopo

L'audit verifica che il codice prodotto rispetti la separazione MVC:

- **Controller** in `web`: riceve la richiesta HTTP, valida l'input, chiama un caso d'uso e sceglie la vista;
- **View** nei template Thymeleaf: solo presentazione, senza regole di business né accessi a dati di altri moduli;
- **Model** in `application` e `domain`: regole, casi d'uso e viste restituite come DTO.

Ogni anti-pattern trovato è descritto con il file originale, il caso concreto, la violazione e la correzione applicata nel commit indicato.

## Cosa era già corretto

Queste proprietà sono state verificate sul codice di `main` prima dell'audit:

- nessun controller usa un repository né `@Transactional`; la grep su `src/main/java` dei package `web` non trova `Repository` né `@Transactional`;
- nessun controller espone entità JPA: i service pubblici restituiscono DTO o viste (`OfferedMeasureView`, `RequestDetails`, `BancoRequestDetails`);
- `spring.jpa.open-in-view` è `false` in `application.yml`, quindi le entità non sono caricate lazy nella View;
- le regole di dipendenza tra livelli e tra moduli sono verificate da test ArchUnit (`ModuleRulesTests`, `ProductionArchitectureTests`) a ogni build.

I limiti di ArchUnit sono indicati nelle sezioni seguenti: analizza solo le classi Java, non i template, e non giudica le responsabilità dei metodi.

## 1. Dipendenza nascosta tra moduli nella View

**Nome:** dipendenza nascosta tra moduli nella View.

**File originale:** `src/main/java/picus/requests/web/DateFormats.java`, righe 9-10 (bean `@Component("dates")`). Usi nei template: `identity/admin.html` righe 36-38, `organizations/opt-edit.html` riga 9, `requests/detail.html` righe 68, 93, 100, `requests/notifications.html` riga 14.

**Caso concreto:** il bean di formattazione delle date sta nel modulo `requests`, ma è usato da template di `identity` e `organizations`. Quei template dipendono da `requests` senza passare dalla sua API e senza che la dipendenza compaia nel codice Java.

**Perché viola MVC e la module view:** la regola 4 e 5 di `03-module-view.md` §3 vieta di usare altri moduli se non tramite il package `api`. ArchUnit non vede i template, quindi la violazione non veniva segnalata. Una utility di presentazione trasversale appartiene al guscio dell'applicazione, non a un modulo di dominio.

**Fix applicato:** commit `54ff41d`, `refactor(shell): sposta DateFormats nel modulo shell`. La classe passa a `picus.shell.web` (`git mv` e cambio package). Il nome del bean resta `dates`, quindi i template non cambiano. Nessuna classe Java di un modulo importava `DateFormats`: la verifica è stata fatta con grep su tutto il progetto, test inclusi.

**Residuo:** i template continuano a chiamare un bean del guscio. È una dipendenza di presentazione dichiarata nel package `shell`, non più nascosta in un modulo di dominio. Se il gruppo vuole vietarla anche nei template, serve una regola che legga i file HTML: oggi non esiste.

## 2. Logica duplicata e regola incoerente

**Nome:** logica duplicata / regola incoerente.

**File originali:**
- `src/main/java/picus/providers/web/OfferedMeasureController.java`, riga 64: `"MATTINA".equalsIgnoreCase(slot.timeSlot()) ? "Mattina" : "Pomeriggio"`;
- `src/main/java/picus/providers/web/BancoOfferedMeasureController.java`, riga 23: `("MATTINA".equals(slot.timeSlot()) ? "Mattina" : "Pomeriggio")`.

**Caso concreto:** la stessa traduzione della fascia oraria era scritta due volte, con due confronti diversi. Con `equals` un valore `mattina` in minuscolo diventava "Pomeriggio" nella vista Banco, mentre nella vista OPT dava "Mattina". Qualsiasi valore diverso da MATTINA diventava "Pomeriggio" in silenzio.

**Perché viola MVC:** la regola di presentazione è duplicata in due controller e le due copie divergono. Il controller deve chiamare un'unica regola di formattazione, non ricrearla.

**Fix applicato:** commit `4db34c7`, `refactor(providers): unifica la traduzione della fascia oraria`. Il metodo statico `DeclareOfferedMeasureForm.formatTimeSlot(String)` sta accanto a `formatDay`. Il confronto è case-insensitive; `MATTINA` e `POMERIGGIO` vengono tradotti, ogni altro valore torna invariato. Test unitario in `DeclareOfferedMeasureFormTests` (maiuscole e minuscole, valore sconosciuto, `null`).

**Effetto sul comportamento:** un valore sconosciuto non viene più mostrato come "Pomeriggio". Per i dati che il servizio salva oggi (solo MATTINA e POMERIGGIO) non cambia nulla.

## 3. Logica di Model nel Controller

**Nome:** logica di Model nel Controller (ricerca nella collezione dentro il controller).

**File originale:** `src/main/java/picus/providers/web/OfferedMeasureController.java`, righe 95-109 (`showEditForm`, prima della correzione).

**Caso concreto:** per aprire il form di modifica il controller caricava tutte le misure dell'OPT con `myOfferedMeasures()`, le filtrava per id in memoria e, se non trovava nulla, usava `orElseGet(DeclareOfferedMeasureForm::new)`. Un id inesistente o di un'altra OPT mostrava quindi un form vuoto, senza errore.

**Perché viola MVC:** la ricerca di una singola misura è un caso d'uso del model e deve stare in `application`. Il controller non deve decidere che cosa significa "non trovato": deve ricevere un'assenza esplicita e tradurla in una risposta HTTP. Il filtro in memoria era anche più costoso del necessario.

**Fix applicato:** commit `32ac977`, `fix(providers): 404 per misura erogata inesistente nel form di modifica`.
- `OfferedMeasureService.findMine(UUID)` restituisce `Optional<OfferedMeasureView>` con la stessa autorizzazione OPT di `myOfferedMeasures` (ruolo e `organizationId` dal contesto di sicurezza), usando `findByOrganizationIdAndMeasureId`.
- Il controller fa `orElseThrow(OfferedMeasureNotFoundException::new)`; un `@ExceptionHandler` nello stesso controller risponde 404, con lo stesso schema di `AdminController` e `RequestErrorHandler`.
- Test: `OfferedMeasureControllerTests` (id inesistente, 404; form precompilato con `findMine`) e `OfferedMeasureServiceTests.findMineSearchesOnlyTheAuthenticatedOptDeclarations`.

## 4. Composizione cross-modulo nel Controller

**Nome:** composizione cross-modulo nel Controller.

**File originali:**
- `src/main/java/picus/requests/web/BancoController.java`, riga 40 (prima della correzione): `catalog.findById(...)` con fallback "Misura non presente nel catalogo";
- `src/main/java/picus/requests/web/OptController.java`, riga 64 (stesso schema).

**Caso concreto:** i due controller della richiesta chiamavano `CatalogQueryService` per ricavare il nome della misura e lo mettevano nel model come attributo `measureName`. Il template `requests/detail.html` leggeva quell'attributo a parte, separato dalla richiesta.

**Perché viola MVC:** il controller assemblava dati di due moduli (`requests` e `catalog`) per costruire la vista. La regola di composizione dovrebbe stare nel livello application, che restituisce una vista già completa. Con due copie del fallback, anche il testo del fallback poteva divergere.

**Fix applicato:** commit `d5cbe78`, `refactor(requests): il nome della misura arriva dal caso d'uso`.
- `RequestDetails` espone `measureName`, valorizzato in `RequestService` (con il fallback unico) per i metodi `listForOpt`, `findForOpt`, `listForBanco`, `findForBanco`.
- `BancoController` non usa più `CatalogQueryService` (campo e import rimossi); `OptController` lo usa ancora per il menu a tendina delle misure attive del form di nuova richiesta.
- Il template `requests/detail.html` legge `request.measureName`.
- `requests.api` non è cambiato: `ApiContractsTests` passa.
- Test: `RequestServiceTests.detailsCarryMeasureNameOrFallback`.

**Nota sulle prestazioni:** ora `listForOpt` e `listForBanco` risolvono il nome per ogni riga. Le letture avvengono nella stessa transazione in sola lettura e le misure si ripetono, quindi la cache di primo livello di JPA evita la maggior parte delle query. Se la coda cresce, conviene una query con join sul catalogo.

## Altri anti-pattern rilevati

In compilazione
