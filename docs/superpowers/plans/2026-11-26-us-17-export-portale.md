# US-17 Riepilogo trimestrale per il portale — Implementation Plan

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development (recommended) or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** il Banco consulta e scarica in CSV un riepilogo del trimestre con schede operatori, attività per OPT e aggregati di Sezione 1.

**Architecture:** nuovo contratto `requests.api.RequestStatisticsQueryService` (conteggi per OPT); in `reporting/application` un `QuarterlySummaryService` compone schede, Sezione 1, statistiche richieste e nomi OPT in record `*View`, e `QuarterlySummaryCsv` li formatta; `reporting/web` espone pagina Thymeleaf e download CSV. MVC come nel resto del progetto.

**Tech Stack:** Java 21, Spring Boot (MVC, Security, Data JPA), Thymeleaf, H2 nei test, JUnit 5, Mockito, AssertJ, ArchUnit.

**Spec:** `docs/sviluppo/24-us-17-export-portale.md`

## Global Constraints

- Branch `feature/us-17-export-portale` (base: `feature/us-15-scheda-trimestrale`, PR #162). Non pushare sul branch di US-15.
- Commit senza righe `Co-Authored-By` (preferenza di Matteo). Messaggi in italiano, prefisso `US-17:` e `(#22)`.
- Solo consegne `SUBMITTED` (schede e Sezione 1). Nessun dato degli assistiti. Dell'operatore solo nome e cognome: **mai** codice fiscale, data o luogo di nascita.
- Controllo del ruolo come nel progetto: `@PreAuthorize("hasRole('OPERATORE_BANCO')")` sul controller, e nel service `identity.currentUser().role() == UserRole.OPERATORE_BANCO` altrimenti `AccessDeniedException("Operazione consentita solo all'Operatore del Banco.")` (vedi `SectionOneService.requireBanco`).
- Intervalli semiaperti `[from, to)`, fuso `Europe/Rome`.
- CSV: UTF-8 con BOM (`﻿`), separatore `;`, fine riga `\r\n`, decimali con la virgola, RFC 4180 per virgolette/`;`/a capo, prefisso `'` per celle che iniziano con `=`, `+`, `-`, `@`, `\t`, `\r`.
- Nessuna nuova dipendenza Maven. Build con il Maven di sistema: `mvn -q verify` (il wrapper non c'è).
- Javadoc in italiano su classi e metodi pubblici, come il codice esistente.

## Review Focus

- Operatore con costo orario o ore nulli in una scheda inviata (`estimatedTotalGrossCost()` restituisce `null`): la riga mostra vuoto e il totale somma solo i valori presenti, senza `NullPointerException` → test in Task 4.
- OPT presente nelle statistiche o nella Sezione 1 ma non più restituita da `organizations.api` (organizzazione rimossa): la riga compare con nome "OPT non trovata" e non fa fallire la pagina → test in Task 4.
- Valore negativo con segno `-` nel CSV (es. un nome che inizia con `-`): neutralizzato; i numeri non sono mai preceduti dall'apice perché non negativi per costruzione → test in Task 5.
- Trimestre futuro valido (`2099-Q4`): 200 con tabelle vuote, non 400 → test in Task 6.
- Doppio separatore decimale: `BigDecimal` va formattato con `toPlainString()` e `.`→`,` (mai notazione scientifica, es. `1E+2`) → test in Task 5.

---

### Task 1: Confini temporali del trimestre

**Files:**
- Modify: `src/main/java/picus/reporting/domain/ReportingQuarter.java`
- Test: `src/test/java/picus/reporting/domain/ReportingQuarterTests.java`

**Interfaces:**
- Produces: `Instant startInstant()`, `Instant endInstant()` su `ReportingQuarter` (inizio del trimestre e del successivo, mezzanotte `Europe/Rome`).

- [ ] **Step 1: Test che falliscono**

```java
@Test
void startAndEndInstantsUseRomeMidnight() {
    ReportingQuarter q1 = new ReportingQuarter(2026, 1);
    assertThat(q1.startInstant()).isEqualTo(Instant.parse("2025-12-31T23:00:00Z")); // CET
    assertThat(q1.endInstant()).isEqualTo(Instant.parse("2026-03-31T22:00:00Z"));   // CEST
    assertThat(new ReportingQuarter(2026, 4).endInstant()).isEqualTo(Instant.parse("2026-12-31T23:00:00Z"));
    assertThat(q1.endInstant()).isEqualTo(new ReportingQuarter(2026, 2).startInstant());
}
```

- [ ] **Step 2:** `mvn -q test -Dtest=ReportingQuarterTests` → FAIL (metodi non definiti).
- [ ] **Step 3:** implementare i due metodi con `LocalDate.of(year, firstMonth, 1).atStartOfDay(ROME_ZONE).toInstant()`; `endInstant()` è lo `startInstant()` del trimestre successivo (Q4 → Q1 dell'anno dopo, anche per `MAX_YEAR` senza passare dal costruttore che validerebbe l'anno).
- [ ] **Step 4:** `mvn -q test -Dtest=ReportingQuarterTests` → PASS.
- [ ] **Step 5:** commit `US-17: confini temporali del trimestre (#22)`.

---

### Task 2: Contratto `requests.api.RequestStatisticsQueryService`

**Files:**
- Create: `src/main/java/picus/requests/api/RequestStatisticsQueryService.java`
- Create: `src/main/java/picus/requests/api/OrganizationRequestCountView.java`
- Create: `src/main/java/picus/requests/application/RequestStatisticsQueryServiceImpl.java` (package-private, `@Service`, `@Transactional(readOnly = true)`)
- Modify: `src/main/java/picus/requests/domain/ServiceRequestRepository.java`
- Modify: `src/main/java/picus/requests/infrastructure/JpaServiceRequestRepository.java`
- Modify: `src/test/java/picus/architecture/ApiContractsTests.java:37-41`
- Modify: `docs/architecture/09-api-dei-moduli.md` (nuova sezione del contratto + "Modifica registrata" da approvare dal gruppo)
- Test: `src/test/java/picus/requests/application/RequestStatisticsQueryServiceImplTests.java`

**Interfaces:**
- Produces:
  - `List<OrganizationRequestCountView> RequestStatisticsQueryService.countByOrganization(Instant from, Instant to)`
  - `record OrganizationRequestCountView(UUID organizationId, long created, long accepted)`
  - In `ServiceRequestRepository`: `Map<UUID, Long> countCreatedByOrganization(Instant from, Instant to)` e `Map<UUID, Long> countAcceptedByOrganization(Instant from, Instant to)`.

- [ ] **Step 1: Test che falliscono** — `@SpringBootTest(properties = "spring.datasource.url=jdbc:h2:mem:request-stats")`, `@Transactional`, `@MockitoBean IdentityQueryService`. Le richieste si salvano con `ServiceRequestRepository.save`; `createdAt` e `resolvedAt` si impostano con `ReflectionTestUtils.setField` prima del salvataggio (il costruttore usa `Instant.now()`); lo stato `ACCETTATA` si ottiene con `takeCharge()`, `proposeToProvider(p)`, `recordAcceptance(id)`. Intervallo di prova: `FROM = 2026-07-01T00:00+02:00`, `TO = 2026-10-01T00:00+02:00`.

```java
@Test void countsCreatedAndAcceptedPerOrganizationInHalfOpenRange()
// OPT_A: 2 create dentro, 1 creata prima di FROM, 1 creata esattamente a TO (esclusa),
//        1 creata dentro e accettata dopo TO; OPT_B: 1 creata prima e accettata dentro,
//        1 creata dentro e rifiutata dentro.
// atteso (ordine indifferente):
//   new OrganizationRequestCountView(OPT_A, 3, 0), new OrganizationRequestCountView(OPT_B, 1, 1)
@Test void organizationWithNoRequestsInRangeIsAbsent()
@Test void deniesNonBancoRoles()   // OPERATORE_OPT e OPERATORE_PAGATO_DAL_BANCO → AccessDeniedException
```

- [ ] **Step 2:** `mvn -q test -Dtest=RequestStatisticsQueryServiceImplTests` → FAIL (tipi mancanti).
- [ ] **Step 3:** implementare. Le due query JPQL in `JpaServiceRequestRepository` seguono `countAcceptedProposalsByProviderId` (query `@Query` raw `Object[]` + metodo `default` che costruisce la mappa): create → `r.createdAt >= :from and r.createdAt < :to`; accettate → `r.status = picus.requests.domain.RequestStatus.ACCETTATA and r.resolvedAt >= :from and r.resolvedAt < :to`; entrambe `group by r.organizationId`. L'impl controlla il ruolo Banco, unisce le due mappe (chiavi dell'una o dell'altra, mancanti = 0) e restituisce `List.copyOf`.
- [ ] **Step 4:** aggiungere in `ApiContractsTests.contracts()` `Arguments.of("requests", "RequestStatisticsQueryService", List.of("countByOrganization"))`; documentare il contratto in `09-api-dei-moduli.md` accanto a §3.7 con la nota "Modifica registrata (US-17/#22, 26/11/2026)".
- [ ] **Step 5:** `mvn -q test -Dtest='RequestStatisticsQueryServiceImplTests,ApiContractsTests'` → PASS.
- [ ] **Step 6:** commit `US-17: conteggi delle richieste per OPT in requests.api (#22)`.

---

### Task 3: Arco `reporting → requests.api`

**Files:**
- Modify: `src/test/java/picus/architecture/ProductionArchitectureTests.java:77-91`
- Modify: `docs/adr/ADR-011-confine-reporting-e-ciclo-trimestrale.md` (riga della tabella dei moduli, §22, e "Modifica registrata" in coda)

- [ ] **Step 1:** in `reportingDependsOnlyOnAllowedModuleApis` aggiungere `ROOT + ".requests.api.."` all'elenco. Aggiungere un test nuovo:

```java
@Test
void reportingDoesNotReachRequestsInternals() {
    noClasses().that().resideInAPackage(ROOT + ".reporting..")
        .should().dependOnClassesThat().resideInAnyPackage(
            ROOT + ".requests.domain..", ROOT + ".requests.application..", ROOT + ".requests.infrastructure..", ROOT + ".requests.web..")
        .allowEmptyShould(true)
        .check(production());
}
```

- [ ] **Step 2:** `mvn -q test -Dtest=ProductionArchitectureTests` → PASS (nessuna classe usa ancora l'arco).
- [ ] **Step 3:** ADR-011: `reporting` usa anche `requests.api` (`RequestStatisticsQueryService`, US-17), con data e rimando a `09-api-dei-moduli.md`.
- [ ] **Step 4:** commit `US-17: reporting può leggere requests.api (#22)`.

---

### Task 4: `QuarterlySummaryService`

**Files:**
- Create in `src/main/java/picus/reporting/application/`: `QuarterlySummaryService.java`, `QuarterlySummaryView.java`, `OperatorSummaryRowView.java`, `OperatorSummaryTotalsView.java`, `OptSummaryRowView.java`
- Test: `src/test/java/picus/reporting/application/QuarterlySummaryServiceTests.java` (unit test con Mockito, stile `SectionOneServiceTests`)

**Interfaces:**
- Consumes: `ReportingQuarter.startInstant()/endInstant()` (Task 1); `RequestStatisticsQueryService.countByOrganization` (Task 2); `OperatorQuarterlySheetRepository.findByQuarter`, `SectionOneReportRepository.findByQuarter`, `SectionOneQueryService.aggregateForQuarter(int, int)`, `OrganizationQueryService.findAllOpts()`, `IdentityQueryService.currentUser()`.
- Produces:
  - `QuarterlySummaryService(OperatorQuarterlySheetRepository, SectionOneReportRepository, SectionOneQueryService, RequestStatisticsQueryService, OrganizationQueryService, IdentityQueryService, Clock)`
  - `QuarterlySummaryView summaryFor(ReportingQuarter quarter)`; `ReportingQuarter currentQuarter()` (da `Clock`, come `OperatorQuarterlySheetService`)
  - `record QuarterlySummaryView(String quarterCode, String quarterLabel, List<OperatorSummaryRowView> operators, OperatorSummaryTotalsView operatorTotals, List<OptSummaryRowView> opts, long totalRequestsCreated, long totalRequestsAccepted, SectionOneAggregateView sectionOne)`
  - `record OperatorSummaryRowView(String lastName, String firstName, String operatorTypeLabel, String contractType, String contractLevel, BigDecimal hourlyGrossCost, BigDecimal hoursWorked, BigDecimal estimatedCost, int assistedHouseholds, int totalBeneficiaries, int directAccesses)`
  - `record OperatorSummaryTotalsView(int sheetCount, BigDecimal hoursWorked, BigDecimal estimatedCost, int assistedHouseholds, int totalBeneficiaries, int directAccesses)`
  - `record OptSummaryRowView(String optName, boolean sectionOneSubmitted, Map<String, Long> assistedByCategory, long assistedTotal, long requestsCreated, long requestsAccepted)` — chiave della mappa = `SectionOneCategory.name()`, ordine dell'enum (`LinkedHashMap`, copiata immutabile).

- [ ] **Step 1: Test che falliscono**

```java
@Test void deniesNonBancoRoles()                       // OPT e operatore → AccessDeniedException
@Test void includesOnlySubmittedSheetsSortedBySurnameWithTotals()
// due schede SUBMITTED (Rossi, Bianchi) e una DRAFT (Verdi): righe = [Bianchi, Rossi];
// operatorTotals.sheetCount() == 2, hoursWorked = somma, estimatedCost = somma di estimatedTotalGrossCost()
@Test void sheetWithMissingCostShowsNullAndIsSkippedInTotal()   // Review Focus
@Test void mergesSectionOneAndRequestStatisticsPerOpt()
// OPT_A: Sezione 1 SUBMITTED (2 categorie) e 3 create / 1 accettata;
// OPT_B: nessuna Sezione 1, 2 create / 0 accettate;
// OPT_C: Sezione 1 DRAFT e nessuna richiesta → assente
// atteso: righe ordinate per nome; OPT_B con sectionOneSubmitted=false, assistedTotal=0, requestsCreated=2;
// totalRequestsCreated == 5, totalRequestsAccepted == 1
@Test void unknownOrganizationIsShownWithPlaceholderName()       // "OPT non trovata", Review Focus
@Test void emptyQuarterYieldsEmptyViewWithZeroTotals()
@Test void passesQuarterBoundariesToRequestStatistics()          // verify(stats).countByOrganization(q.startInstant(), q.endInstant())
```

Le schede di test si costruiscono con `OperatorQuarterlySheet.draft(...)` e `submit(...)` (stesse fixture di `OperatorQuarterlySheetServiceTests` sul branch US-15); la Sezione 1 con `SectionOneReport.draft(...)` e `submit(...)`.

- [ ] **Step 2:** `mvn -q test -Dtest=QuarterlySummaryServiceTests` → FAIL.
- [ ] **Step 3:** implementare `@Service`, `@Transactional(readOnly = true)`, controllo Banco come nei Global Constraints. Ordinamento operatori: `lastName`, poi `firstName`, `String.CASE_INSENSITIVE_ORDER`. Le OPT incluse sono l'unione degli `organizationId` delle Sezioni 1 `SUBMITTED` e delle chiavi delle statistiche; il nome viene da `findAllOpts()` indicizzato per id; ordinamento per nome, case-insensitive.
- [ ] **Step 4:** `mvn -q test -Dtest=QuarterlySummaryServiceTests` → PASS.
- [ ] **Step 5:** commit `US-17: consolidamento trimestrale per il Banco (#22)`.

---

### Task 5: `QuarterlySummaryCsv`

**Files:**
- Create: `src/main/java/picus/reporting/application/QuarterlySummaryCsv.java`
- Create: `src/main/java/picus/reporting/application/SummarySection.java`
- Test: `src/test/java/picus/reporting/application/QuarterlySummaryCsvTests.java` (unit test puro)

**Interfaces:**
- Consumes: `QuarterlySummaryView` e righe (Task 4).
- Produces:
  - `enum SummarySection { OPERATORI("operatori"), OPT("opt"), SEZIONE_1("sezione-1"); String slug(); static Optional<SummarySection> fromSlug(String) }`
  - `final class QuarterlySummaryCsv` con `static byte[] render(QuarterlySummaryView view, SummarySection section)` (UTF-8 con BOM).

Intestazioni esatte:
- `operatori`: `Cognome;Nome;Tipo operatore;Tipo contratto;Livello;Costo orario lordo;Ore lavorate;Costo stimato;Nuclei assistiti;Beneficiari;Accessi diretti`, poi una riga `TOTALE` (colonna Cognome) con i totali e celle vuote dove non ha senso.
- `opt`: `OPT;Sezione 1 inviata;` + una colonna per ogni `SectionOneCategory` (label) + `;Assistiti totali;Richieste fatte;Richieste accettate dall'erogatore`, poi riga `TOTALE`. "Sezione 1 inviata" = `Sì`/`No`.
- `sezione-1`: `Misura;Categoria;Persone`, una riga per ogni coppia di `SectionOneAggregateView.measures()`.

- [ ] **Step 1: Test che falliscono**

```java
@Test void startsWithBomAndUsesSemicolonAndCrLf()
@Test void operatorsCsvHasExactHeaderAndTotalRowAndNoPersonalIdentifiers()
// assertThat(csv).doesNotContain("Codice fiscale", "Data di nascita", "Luogo di nascita")
@Test void formatsDecimalsWithCommaAndNoScientificNotation()     // new BigDecimal("1E+2") → "100"; 12.50 → "12,50"
@Test void quotesFieldsWithSemicolonQuotesOrNewlines()           // a;b → "a;b"; di"x → "di""x"
@Test void neutralizesFormulaInjection()                         // "=HYPERLINK(\"x\")" → '=HYPERLINK... (tra virgolette se serve); idem +, -, @
@Test void emptyViewProducesHeaderOnly()                         // più riga TOTALE a zero per operatori e opt
@Test void optCsvHasOneColumnPerCategoryInEnumOrder()
@Test void slugRoundTripAndUnknownSlugIsEmpty()
```

- [ ] **Step 2:** `mvn -q test -Dtest=QuarterlySummaryCsvTests` → FAIL.
- [ ] **Step 3:** implementare con `StringBuilder`; una funzione privata `cell(String)` applica nell'ordine neutralizzazione della formula e poi quoting RFC 4180; `decimal(BigDecimal)` = `null` → vuoto, altrimenti `stripTrailingZeros` solo se scala negativa, `toPlainString().replace('.', ',')`.
- [ ] **Step 4:** `mvn -q test -Dtest=QuarterlySummaryCsvTests` → PASS.
- [ ] **Step 5:** commit `US-17: export CSV del riepilogo (#22)`.

---

### Task 6: Controller, vista e permessi

**Files:**
- Create: `src/main/java/picus/reporting/web/BancoQuarterlySummaryController.java`
- Create: `src/main/resources/templates/reporting/banco-quarterly-summary.html`
- Modify: `src/main/resources/templates/requests/banco.html:38` (link "Riepilogo trimestrale" dopo "Schede operatori")
- Modify: `src/test/java/picus/identity/infrastructure/RoleAccessMatrixTests.java:45-48`
- Test: `src/test/java/picus/reporting/web/QuarterlySummaryFlowTests.java` (stile `SectionOneFlowTests`: `@SpringBootTest(properties = "spring.datasource.url=jdbc:h2:mem:reporting-summary-flow")`, `@AutoConfigureMockMvc`, `@Transactional`)

**Interfaces:**
- Consumes: `QuarterlySummaryService.summaryFor/currentQuarter` (Task 4), `QuarterlySummaryCsv.render`, `SummarySection.fromSlug` (Task 5), `ReportingQuarterSupport.parseQuarterOr400(String, ReportingQuarter)` e `selectableQuarters(...)`.
- Produces: `GET /banco/reporting/summary?quarter=` → vista `reporting/banco-quarterly-summary` con attributi `summary`, `categories` (`SectionOneCategory.values()`), `quarters`, `selectedQuarter`, `sections` (`SummarySection.values()`); `GET /banco/reporting/summary/export/{section}.csv?quarter=` → `ResponseEntity<Resource>` (`ByteArrayResource`), `Content-Type: text/csv;charset=UTF-8`, `Content-Disposition: attachment; filename="picus-<slug>-<YYYY-Q#>.csv"` costruito con `ContentDisposition.attachment()` come `CommunicationAttachmentController`. Slug sconosciuto → `ResponseStatusException(HttpStatus.NOT_FOUND)`.

- [ ] **Step 1: Test che falliscono**

```java
@Test void bancoSeesSummaryPage()                 // 200, view "reporting/banco-quarterly-summary", model "summary"
@Test void otherRolesAreForbidden()               // OPT, operatore pagato, amministratore → 403 su pagina e CSV
@Test void malformedQuarterIsBadRequest()         // ?quarter=2026-Q9 → 400
@Test void futureQuarterIsEmptyNotError()         // ?quarter=2099-Q4 → 200, Review Focus
@Test void downloadsEachSectionAsCsv()            // per ogni slug: 200, content type text/csv, header Content-Disposition con picus-<slug>-2026-Q4.csv, primo carattere ﻿
@Test void unknownSectionIsNotFound()             // /export/xyz.csv → 404
@Test void draftsNeverAppearInPageOrCsv()         // scheda DRAFT con cognome "Bozzetti" e Sezione 1 DRAFT: assenti da HTML e dai tre CSV
```

In `RoleAccessMatrixTests` aggiungere `Arguments.of(role, "/banco/reporting/summary", role == UserRole.OPERATORE_BANCO)` e `Arguments.of(role, "/banco/reporting/summary/export/opt.csv", role == UserRole.OPERATORE_BANCO)`.

- [ ] **Step 2:** `mvn -q test -Dtest='QuarterlySummaryFlowTests,RoleAccessMatrixTests'` → FAIL.
- [ ] **Step 3:** controller sottile (`@Controller`, `@RequestMapping("/banco/reporting/summary")`, `@PreAuthorize("hasRole('OPERATORE_BANCO')")`, `@RequiredArgsConstructor`): parse del trimestre, chiamata al service, model o `ResponseEntity`. Nessuna logica di calcolo nel controller.
- [ ] **Step 4:** template sul modello di `reporting/banco-section-one.html` (stesso layout, form del trimestre `reporting-quarter-form`): tre tabelle (operatori con riga totale, OPT con riga totale, Sezione 1 per misura e categoria), messaggio "Nessuna consegna inviata per il trimestre." se vuote, tre link di download, nota: "Le richieste fatte contano la data di creazione, le accettate la data di accettazione: una richiesta può comparire in due trimestri diversi." Niente CSS nuovo se le classi esistenti bastano.
- [ ] **Step 5:** `mvn -q test -Dtest='QuarterlySummaryFlowTests,RoleAccessMatrixTests'` → PASS.
- [ ] **Step 6:** commit `US-17: pagina e download del riepilogo trimestrale (#22)`.

---

### Task 7: Documentazione e verifica completa

**Files:**
- Modify: `docs/architecture/03-module-view.md:35,49` (US-17 implementata, arco `requests.api`)
- Modify: `docs/sviluppo/05-matrice-ruolo-funzione.md` (rotte `/banco/reporting/summary/**` solo Banco)
- Modify: `docs/requirements/06-open-questions-log.md:45` (OQ-15: vista ricalcolata + CSV adottati come ipotesi; codice fiscale in sospeso; snapshot rimandato)
- Modify: `docs/sviluppo/24-us-17-export-portale.md` (stato: implementata su ipotesi; correggere §2 "Logica": controllo del ruolo via `IdentityQueryService`, non `@PreAuthorize` sul service)

- [ ] **Step 1:** aggiornare i documenti.
- [ ] **Step 2:** `mvn -q verify` → BUILD SUCCESS, nessun test fallito (base attesa: 737 test del branch US-15 più i nuovi).
- [ ] **Step 3:** avviare l'app, accedere come Banco, aprire `/banco/reporting/summary` e scaricare un CSV; aprirlo e controllare BOM, `;` e decimali.
- [ ] **Step 4:** commit `US-17: documentazione del riepilogo trimestrale (#22)`.
