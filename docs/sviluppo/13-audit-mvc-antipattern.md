# Audit MVC: anti-pattern rilevati e correzioni

> **Versione 0.3 del 09/12/2026** · Stato: **audit interno, da validare con il gruppo** · Fonti: [03-module-view.md](../architecture/03-module-view.md) §3, [02-dove-mettere-il-codice.md](02-dove-mettere-il-codice.md), [ADR-003](../adr/ADR-003-struttura-interna-dei-moduli.md).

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

**Caso concreto:** la stessa traduzione della fascia oraria era scritta due volte, con confronti diversi: `equals` in Banco, `equalsIgnoreCase` in OPT. Oggi la divergenza non è raggiungibile: `WeeklySlot.timeSlot` è un `@Enumerated(STRING)` di `TimeSlot`, quindi il valore è sempre maiuscolo. Non è quindi un bug osservato, ma una regola duplicata con rischio potenziale: se un giorno il valore arrivasse da una fonte non normalizzata, le due viste mostrerebbero testi diversi. In entrambe le copie, qualsiasi valore diverso da MATTINA diventava "Pomeriggio" in silenzio.

**Perché viola MVC:** la regola di presentazione è duplicata in due controller. Il controller deve chiamare un'unica regola di formattazione, non ricrearla.

**Fix applicato:** commit `4db34c7`, `refactor(providers): unifica la traduzione della fascia oraria`. Il metodo statico `DeclareOfferedMeasureForm.formatTimeSlot(String)` sta accanto a `formatDay`. Il confronto è case-insensitive; `MATTINA` e `POMERIGGIO` vengono tradotti, ogni altro valore torna invariato. Test unitario in `DeclareOfferedMeasureFormTests` (maiuscole e minuscole, valore sconosciuto, `null`).

**Scelta deliberata:** `TimeSlot.label` esiste ma non è usato. Contiene le fasce orarie indicative ("Mattina (8:00–13:00)"), che l'[ipotesi OQ-07](../requirements/09-validazione-capacita-us-05.md) non ha validato: usarlo cambierebbe il testo visibile a OPT e Banco. Quando OQ-07 sarà chiusa, la sostituzione è una riga in `formatTimeSlot`.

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

Un secondo giro di audit ha trovato altri finding. Tutti sono corretti, con un commit ciascuno. Dove un comportamento cambia, il commit include un test.

### A. Misura cambiabile in modifica di una dichiarazione OPT

**File originale:** `src/main/resources/templates/providers/offered-measures-detail.html`, riga 16 (select `measureId` sempre modificabile).

**Caso concreto:** in modifica, cambiare la misura e salvare creava una seconda dichiarazione e lasciava la vecchia.

**Gravità:** alta (dato di capacità duplicato e fuorviante per il Banco).

**Fix:** commit `8507c9f`. In modifica (e nel ritorno con errore di una misura già dichiarata) il nome è mostrato come testo e `measureId` è un campo nascosto. Il nome resta visibile anche se la misura non è più attiva. Test: `OfferedMeasureControllerTests.editFormLocksMeasureAndShowsItsNameEvenIfInactive`.

### B. Errori di dominio del Banco come 400 in testo semplice

**File originali:** `src/main/java/picus/requests/web/BancoController.java`, metodi `propose`, `reject`, `accept` e `refusal`; la risposta arrivava da `RequestErrorHandler`, righe 23-26.

**Caso concreto:** una motivazione di rifiuto con un codice fiscale (`RequestNote`) dava una pagina di testo e la motivazione si perdeva.

**Gravità:** media (perdita di input, contesto perso).

**Fix:** commit `c51b68d` per `propose` e `reject`, commit `d2e0bbf` per `accept` e `refusal`. Un'eccezione di dominio torna al dettaglio con il messaggio, mostrato in `detail.html`. Test: `BancoRejectionErrorTests`; `ProposalHistoryFlowTests` aggiornato dove aspettava 400.

### C. Account revocato modificabile via reset password

**File originali:** `src/main/java/picus/identity/application/PasswordResetService.java`, `requestReset` e `resetPassword`; `UserAccount.changePassword` e `changeEmail`.

**Caso concreto:** il reset non controllava lo stato dell'account: un account revocato riceveva il link e poteva cambiare password.

**Gravità:** alta (accesso di un account revocato).

**Fix:** commit `569d808`. `requestReset` torna in silenzio, come per un utente inesistente; `resetPassword` rifiuta il link; `UserAccount` rifiuta cambi di password e email se revocato. Il commit `bd2199e` gestisce l'eccezione in `ChangePasswordController` come errore del form, non come 500. Test: `UserAccountTests`, `PasswordResetServiceTests.revokedAccountGetsNoResetLink`, `ChangePasswordRevokedTests`.

### D. Regole di transizione duplicate nella View

**File originali:** `src/main/resources/templates/requests/detail.html`, righe 21-27, 43, 65, 79 (prima della correzione): confronti `request.status.name() == 'INVIATA'` e `request.id.equals(nextInQueue)`.

**Caso concreto:** il template ripeteva le regole di `ServiceRequest` e della coda FIFO.

**Gravità:** media (una modifica al dominio poteva non arrivare alla View).

**Fix:** commit `78ee47e`. `RequestService.findForBanco` calcola `BancoActions` (record in `application`) con le stesse regole del dominio e della coda. Il template legge solo i booleani. Test: `RequestServiceTests.bancoActionsFollowQueueAndStatus`.

### E. Enum grezzi mostrati all'utente

**File originali:** `templates/requests/list.html`, riga 10; `templates/requests/detail.html`, righe 14 e 16; `templates/requests/notifications.html`, riga 12 (esito con fallback «rifiutata»).

**Caso concreto:** comparivano `IN_LAVORAZIONE` e `NUCLEO`, mentre l'esito della proposta era già tradotto.

**Gravità:** bassa (leggibilità).

**Fix:** commit `6eeeabe` (enum e template non-detail) e `78ee47e` (`detail.html`, che include anche le modifiche dei punti D). `RequestStatus`, `RecipientType`, `ProposalStatus` e `OperatorType` hanno un campo `label`. `OperatorType` ha ora una sola etichetta in tutte le schermate: "Interno" ed "Esterno sul territorio". L'esito della notifica mostra la sua etichetta, senza il ramo «altrimenti rifiutata».

### F. Stringhe magiche duplicate nel form

**File originali:** `templates/providers/offered-measures-detail.html`, righe 38 e 41 (`day + '_MATTINA'`); `providers/web/DeclareOfferedMeasureForm.java`, `toSlotSet`.

**Caso concreto:** il template costruiva il valore della casella con una concatenazione, che `toSlotSet` rispacchettava con `split`.

**Gravità:** bassa (il formato vive in due posti).

**Fix:** commit `c0ed7ab`. `DeclareOfferedMeasureForm.slotValue(DayOfWeek, String)` è l'unico punto che conosce il formato; il controller passa a ogni giorno i valori già pronti. Test: `DeclareOfferedMeasureFormTests.slotValueIsReadBackByToSlotSet`.

### G. Voci di fascia scartate in silenzio

**File originale:** `providers/web/DeclareOfferedMeasureForm.java`, `toSlotSet` (prima della correzione: `catch` con `// skip invalid`).

**Caso concreto:** con una POST `FUNDAY_MATTINA` la voce spariva e la risposta era un successo.

**Gravità:** media (il salvataggio non corrisponde a quanto scelto).

**Fix:** commit `101baab`. Una voce non valida rifiuta il form con «Fascia oraria non valida». Il messaggio tecnico dell'enum non arriva più all'utente. Test: `DeclareOfferedMeasureFormTests.invalidSlotIsRejectedWithItalianMessage`, `OfferedMeasureControllerTests.invalidSlotIsShownAsFormErrorAndNothingIsSaved`.

### H. Conversioni tra enum per nome

**File originali:** `providers/application/ProviderQueryServiceImpl.java`, riga 64; `identity/application/CurrentUserService.java`, riga 44; `organizations/application/OrganizationQueryServiceImpl.java`, riga 44; `requests/application/RequestQueryServiceImpl.java`, riga 31. Tutti usavano `valueOf(x.name())`.

**Caso concreto:** un valore aggiunto a un solo enum faceva fallire la conversione a runtime.

**Gravità:** media (errore a runtime, non a compile time).

**Fix:** commit `3e78228`. Ogni conversione è uno switch senza `default`: un nuovo valore non compila finché non è mappato. Il comportamento non cambia; la copertura è nei test esistenti di questi moduli e in `ApiContractsTests`.

### I. Unicità del nome misura solo case-sensitive

**File originali:** `catalog/domain/Measure.java`, colonna `name` (vincolo `UniqueConstraint` case-sensitive); `catalog/application/CatalogManagementService.java`, riga 44 (`existsByNameIgnoreCase`).

**Caso concreto:** due inserimenti concorrenti di «Alfa» e «alfa» passavano entrambi il controllo applicativo e il vincolo del database.

**Gravità:** media (catalogo con duplicati).

**Fix:** commit `f82a7de`. Nuova colonna `normalizedName` (minuscolo, senza spazi ai bordi) con vincolo `unique`, popolata dal costruttore. Il nome mostrato non cambia. Lo schema è `ddl-auto` create-drop (ADR-004): nessuna migrazione, e il seed non ha duplicati senza distinzione di maiuscole. Test: `JpaMeasureRepositoryTests.namesDifferingOnlyByCaseAreRejectedByTheDatabase`. Correzione dalla review della PR #91: con un nome di 150 caratteri che si allunga in minuscolo (149 «A» più «İ» diventano 151) il salvataggio falliva per lunghezza della colonna; `normalizedName` è ora lunga 300, perché in `Locale.ROOT` un carattere diventa al massimo due. Test: `maximumLengthNameThatGrowsWhenLowercasedIsSaved`.

### J. Esito degli invii concorrenti della Sezione 1 deciso nel controller

**File originale:** `reporting/web/OptSectionOneController.java`, `handleSaveOrSubmit` e `matchesSavedCounts` (prima della correzione).

**Caso concreto:** quando due invii della stessa consegna si incrociavano, il controller intercettava `OptimisticLockingFailureException` e `DataIntegrityViolationException`, rileggeva la consegna e confrontava da sé i conteggi del form con quelli salvati per decidere fra «già inviati», «consegna non modificabile» e «aggiornamento simultaneo».

**Perché viola MVC:** decidere se un invio ripete quello salvato è una regola del caso d'uso. Il controller conosceva le eccezioni di persistenza e duplicava il confronto che il dominio fa già in `SectionOneReport.submit`.

**Gravità:** bassa (comportamento corretto, regola nel livello sbagliato).

**Fix:** issue #213. Il confronto è `SectionOneReport.isSubmittedWith`, usato anche da `submit`. `SectionOneService` apre la transazione di bozza e invio con un `TransactionTemplate` invece di `@Transactional`: il conflitto può emergere al commit, quindi un `catch` dentro il metodo transazionale non basterebbe. Dopo il conflitto la consegna si rilegge in una transazione nuova (`REQUIRES_NEW`, sola lettura) e il servizio restituisce «già inviata» oppure lancia `SectionOneConflictException` con il messaggio per l'OPT. Il controller legge l'input, chiama il servizio e mostra esito o messaggio; `matchesSavedCounts` non esiste più. I messaggi visibili non cambiano. Test: `SectionOneConflictFlowTests` (conflitti reali al commit su H2: invio ripetuto identico, conteggi diversi dopo la consegna, conflitto su bozza) e i casi di conflitto in `SectionOneServiceTests`.

## Verificato corretto

Queste proprietà sono state controllate con grep sul codice corrente:

- **CSRF:** tutti i 22 form `method="post"` dei template usano `th:action`, quindi Thymeleaf inserisce il token. I form senza `th:action` non esistono.
- **Nessun `T(...)` nei template:** nessuna espressione di tipo statico nelle viste.
- **Attributi del model:** i controller aggiungono al model gli attributi che i template leggono; le verifiche sono nei test MockMvc dei flussi.
- **Entità senza setter pubblici:** nessun `public void set...` né `@Setter` nelle entità JPA; le transizioni passano da metodi di dominio con `requireStatus` (5 occorrenze).
- **`@Version`:** presente su `ServiceRequest`, `RequestProposal` e `OutcomeNotification`.
- **Ordine FIFO coerente:** `findAllForBanco` e `lockSubmittedForBanco` ordinano entrambi per `createdAt, id`; la presa in carico usa `PESSIMISTIC_WRITE`.
- **`organizationId` dall'utente autenticato:** le operazioni OPT ricavano l'organizzazione da `CurrentUser`, non dai parametri della richiesta.

## Residui

- **Bean `dates` nei template.** I template di `identity`, `organizations` e `requests` chiamano il bean `dates` del modulo `shell`. Non è un import Java, quindi ArchUnit non lo vede. Non è stata aggiunta una regola sui template: resta da decidere se il gruppo la vuole.
- **Etichetta di fascia.** Chiuso dalla PR #101 (issue #98): `TimeSlot`, `formatTimeSlot` e `slotValue` non esistono più, le fasce hanno orari precisi impostati dall'OPT.
- **Costo di `listForBanco` e `listForOpt`.** Ogni riga risolve il nome della misura; la cache di primo livello di JPA attenua il costo. Se la coda cresce, serve una query con join sul catalogo.
