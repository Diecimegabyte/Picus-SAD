package picus.reporting.application;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.security.access.AccessDeniedException;
import picus.catalog.api.CatalogQueryService;
import picus.catalog.api.MeasureView;
import picus.identity.api.CurrentUser;
import picus.identity.api.IdentityQueryService;
import picus.identity.api.UserRole;
import picus.organizations.api.OrganizationQueryService;
import picus.organizations.api.OrganizationType;
import picus.organizations.api.OrganizationView;
import picus.reporting.api.SectionOneCategoryCountView;
import picus.reporting.domain.OperatorContractLevel;
import picus.reporting.domain.OperatorContractType;
import picus.reporting.domain.OperatorEmploymentType;
import picus.reporting.domain.OperatorQuarterlySheet;
import picus.reporting.domain.OperatorQuarterlySheetRepository;
import picus.reporting.domain.OperatorSheetContent;
import picus.reporting.domain.ReportingQuarter;
import picus.reporting.domain.RecipientCategory;
import picus.reporting.domain.SectionOneReport;
import picus.reporting.domain.SectionOneReport.MeasureCategoryKey;
import picus.reporting.domain.SectionOneReportRepository;
import picus.reporting.domain.ServiceNetworkNode;
import picus.requests.api.OrganizationRequestCountView;
import picus.requests.api.RequestStatisticsQueryService;

class QuarterlySummaryServiceTests {

    private static final UUID OPT_A = UUID.fromString("11111111-1111-1111-1111-111111111111");
    private static final UUID OPT_B = UUID.fromString("22222222-2222-2222-2222-222222222222");
    private static final UUID OPT_C = UUID.fromString("33333333-3333-3333-3333-333333333333");
    private static final UUID UNKNOWN_OPT = UUID.fromString("44444444-4444-4444-4444-444444444444");
    private static final UUID BANCO_USER = UUID.fromString("bbbbbbbb-0000-0000-0000-000000000001");
    private static final UUID OPT_USER = UUID.fromString("cccccccc-0000-0000-0000-000000000001");
    private static final UUID OP_1 = UUID.fromString("aaaaaaaa-0000-0000-0000-000000000001");
    private static final UUID OP_2 = UUID.fromString("aaaaaaaa-0000-0000-0000-000000000002");
    private static final UUID OP_3 = UUID.fromString("aaaaaaaa-0000-0000-0000-000000000003");
    private static final UUID MEASURE_A = UUID.fromString("dddddddd-0000-0000-0000-000000000001");
    private static final UUID MEASURE_B = UUID.fromString("dddddddd-0000-0000-0000-000000000002");
    private static final ReportingQuarter Q4 = new ReportingQuarter(2026, 4);
    private static final Instant NOW = Instant.parse("2026-11-26T10:00:00Z");
    private static final LocalDate TODAY = LocalDate.of(2026, 11, 26);
    private static final Clock FIXED_CLOCK = Clock.fixed(NOW, ZoneId.of("Europe/Rome"));
    private static final OperatorBirthDataResolver BIRTH_DATA =
            new OperatorBirthDataResolver(code -> Optional.of("Napoli (NA)"), FIXED_CLOCK);

    private OperatorQuarterlySheetRepository sheets;
    private SectionOneReportRepository reports;
    private CatalogQueryService catalog;
    private RequestStatisticsQueryService requestStatistics;
    private OrganizationQueryService organizations;
    private IdentityQueryService identity;
    private QuarterlySummaryService service;

    @BeforeEach
    void setUp() {
        sheets = mock(OperatorQuarterlySheetRepository.class);
        reports = mock(SectionOneReportRepository.class);
        catalog = mock(CatalogQueryService.class);
        requestStatistics = mock(RequestStatisticsQueryService.class);
        organizations = mock(OrganizationQueryService.class);
        identity = mock(IdentityQueryService.class);
        service = new QuarterlySummaryService(
                sheets, reports, new SectionOneService(reports, identity, organizations, catalog, FIXED_CLOCK),
                requestStatistics, organizations, identity, BIRTH_DATA, FIXED_CLOCK);

        when(identity.currentUser()).thenReturn(new CurrentUser(BANCO_USER, "banco", UserRole.OPERATORE_BANCO, null));
        when(organizations.findAllOpts()).thenReturn(List.of(
                new OrganizationView(OPT_A, "OPT Alpha", "Napoli", OrganizationType.OPT, "063049"),
                new OrganizationView(OPT_B, "OPT beta", "Pozzuoli", OrganizationType.OPT, "063060"),
                new OrganizationView(OPT_C, "OPT Gamma", "Napoli", OrganizationType.OPT, "063049")));
        when(catalog.activeMeasures()).thenReturn(List.of(new MeasureView(MEASURE_A, "Accoglienza", "Descrizione")));
    }

    private static OperatorSheetContent content(String firstName, String lastName, BigDecimal hourly, BigDecimal hours) {
        return new OperatorSheetContent(
                firstName,
                lastName,
                "RSSMRA85M01F839S",
                OperatorEmploymentType.INTERNO,
                OperatorContractType.FULL_TIME_INDETERMINATO,
                OperatorContractLevel.D1,
                hourly,
                hours,
                10,
                15,
                4,
                Map.of(
                        RecipientCategory.DONNE, 9,
                        RecipientCategory.UOMINI, 6,
                        RecipientCategory.ETA_UNDER_18, 3,
                        RecipientCategory.ETA_18_29, 4,
                        RecipientCategory.ETA_30_64, 5,
                        RecipientCategory.ETA_OVER_65, 3,
                        RecipientCategory.NUCLEI_SERVIZI_PUBBLICI, 4,
                        RecipientCategory.NUCLEI_SERVIZI_PRIVATI, 2),
                Set.of(ServiceNetworkNode.SERVIZI_SOCIALI_COMUNALI),
                "Collaborazione con ambito comunale.",
                true,
                firstName + " " + lastName);
    }

    private static OperatorQuarterlySheet submittedSheet(
            UUID operatorId, String firstName, String lastName, BigDecimal hourly, BigDecimal hours) {
        OperatorSheetContent content = content(firstName, lastName, hourly, hours);
        OperatorQuarterlySheet sheet = OperatorQuarterlySheet.draft(operatorId, Q4, content, operatorId, NOW, TODAY);
        sheet.submit(content, operatorId, NOW, TODAY);
        return sheet;
    }

    private static SectionOneReport submittedSectionOne(UUID organizationId, Map<MeasureCategoryKey, Integer> counts) {
        SectionOneReport report = SectionOneReport.draft(organizationId, Q4, counts, OPT_USER, NOW);
        report.submit(counts, OPT_USER, NOW);
        return report;
    }

    @Test
    void deniesNonBancoRoles() {
        when(identity.currentUser()).thenReturn(new CurrentUser(OPT_USER, "opt", UserRole.OPERATORE_OPT, OPT_A));
        assertThatThrownBy(() -> service.summaryFor(Q4)).isInstanceOf(AccessDeniedException.class);

        when(identity.currentUser()).thenReturn(
                new CurrentUser(OP_1, "op1", UserRole.OPERATORE_PAGATO_DAL_BANCO, null));
        assertThatThrownBy(() -> service.summaryFor(Q4)).isInstanceOf(AccessDeniedException.class);
    }

    @Test
    void includesOnlySubmittedSheetsSortedBySurnameWithTotals() {
        OperatorQuarterlySheet rossi = submittedSheet(OP_1, "Mario", "Rossi", new BigDecimal("20.00"), new BigDecimal("10.00"));
        OperatorQuarterlySheet bianchi = submittedSheet(OP_2, "Anna", "Bianchi", new BigDecimal("25.00"), new BigDecimal("4.50"));
        OperatorQuarterlySheet verdiDraft = OperatorQuarterlySheet.draft(
                OP_3, Q4, content("Luca", "Verdi", new BigDecimal("30.00"), new BigDecimal("8.00")), OP_3, NOW, TODAY);
        when(sheets.findByQuarter(Q4)).thenReturn(List.of(rossi, verdiDraft, bianchi));

        QuarterlySummaryView view = service.summaryFor(Q4);

        assertThat(view.operators()).extracting(OperatorSummaryRowView::lastName).containsExactly("Bianchi", "Rossi");
        OperatorSummaryRowView bianchiRow = view.operators().get(0);
        assertThat(bianchiRow.firstName()).isEqualTo("Anna");
        assertThat(bianchiRow.operatorTypeLabel()).isEqualTo(OperatorEmploymentType.INTERNO.getLabel());
        assertThat(bianchiRow.estimatedCost()).isEqualByComparingTo("112.50");
        assertThat(bianchiRow.assistedHouseholds()).isEqualTo(10);
        assertThat(bianchiRow.countsByCategory().get(RecipientCategory.DONNE.name())).isEqualTo(9);
        assertThat(bianchiRow.countsByCategory().get(RecipientCategory.NUCLEI_SERVIZI_PRIVATI.name())).isEqualTo(2);
        assertThat(view.operatorTotals().sheetCount()).isEqualTo(2);
        assertThat(view.operatorTotals().hoursWorked()).isEqualByComparingTo("14.50");
        assertThat(view.operatorTotals().estimatedCost())
                .isEqualByComparingTo(rossi.estimatedTotalGrossCost().add(bianchi.estimatedTotalGrossCost()));
        assertThat(view.operatorTotals().assistedHouseholds()).isEqualTo(20);
        assertThat(view.operatorTotals().totalBeneficiaries()).isEqualTo(30);
        assertThat(view.operatorTotals().directAccesses()).isEqualTo(8);
        assertThat(view.operatorTotals().totalsByCategory().get(RecipientCategory.DONNE.name())).isEqualTo(18L);
        assertThat(view.operatorTotals().totalsByCategory().get(RecipientCategory.NUCLEI_SERVIZI_PRIVATI.name()))
                .isEqualTo(4L);
    }

    @Test
    void sheetWithMissingCostShowsNullAndIsSkippedInTotal() {
        OperatorQuarterlySheet withCost = submittedSheet(OP_1, "Mario", "Rossi", new BigDecimal("20.00"), new BigDecimal("10.00"));
        // Una scheda inviata non può avere costo nullo (validateForSubmit): il caso si simula con un mock dell'entità.
        OperatorQuarterlySheet withoutCost = mock(OperatorQuarterlySheet.class);
        when(withoutCost.isSubmitted()).thenReturn(true);
        when(withoutCost.getLastName()).thenReturn("Bianchi");
        when(withoutCost.getFirstName()).thenReturn("Anna");
        when(withoutCost.getOperatorType()).thenReturn(OperatorEmploymentType.ESTERNO_TERRITORIO);
        when(withoutCost.getHoursWorked()).thenReturn(new BigDecimal("3.00"));
        when(sheets.findByQuarter(Q4)).thenReturn(List.of(withCost, withoutCost));

        QuarterlySummaryView view = service.summaryFor(Q4);

        OperatorSummaryRowView bianchiRow = view.operators().get(0);
        assertThat(bianchiRow.lastName()).isEqualTo("Bianchi");
        assertThat(bianchiRow.estimatedCost()).isNull();
        assertThat(view.operatorTotals().sheetCount()).isEqualTo(2);
        assertThat(view.operatorTotals().estimatedCost()).isEqualByComparingTo(withCost.estimatedTotalGrossCost());
        assertThat(view.operatorTotals().hoursWorked()).isEqualByComparingTo("13.00");
    }

    @Test
    void mergesSectionOneAndRequestStatisticsPerOpt() {
        when(reports.findByQuarter(Q4)).thenReturn(List.of(
                submittedSectionOne(OPT_A, Map.of(
                        new MeasureCategoryKey(MEASURE_A, RecipientCategory.DONNE), 5,
                        new MeasureCategoryKey(MEASURE_A, RecipientCategory.ETA_UNDER_18), 3,
                        new MeasureCategoryKey(MEASURE_A, RecipientCategory.ETA_30_64), 2)),
                draftSectionOne(OPT_C)));
        when(requestStatistics.countByOrganization(any(), any())).thenReturn(List.of(
                new OrganizationRequestCountView(OPT_A, 3, 1),
                new OrganizationRequestCountView(OPT_B, 2, 0)));

        QuarterlySummaryView view = service.summaryFor(Q4);

        assertThat(view.opts()).extracting(OptSummaryRowView::optName)
                .containsExactly("OPT Alpha", "OPT beta");
        OptSummaryRowView alpha = view.opts().get(0);
        assertThat(alpha.sectionOneSubmitted()).isTrue();
        assertThat(alpha.assistedTotal()).isEqualTo(5L);
        assertThat(alpha.assistedByCategory().get(RecipientCategory.DONNE.name())).isEqualTo(5L);
        assertThat(alpha.assistedByCategory().get(RecipientCategory.ETA_UNDER_18.name())).isEqualTo(3L);
        assertThat(alpha.assistedByCategory().get(RecipientCategory.UOMINI.name())).isEqualTo(0L);
        assertThat(alpha.requestsCreated()).isEqualTo(3L);
        assertThat(alpha.requestsAccepted()).isEqualTo(1L);

        OptSummaryRowView beta = view.opts().get(1);
        assertThat(beta.sectionOneSubmitted()).isFalse();
        assertThat(beta.assistedTotal()).isZero();
        assertThat(beta.requestsCreated()).isEqualTo(2L);
        assertThat(beta.requestsAccepted()).isZero();

        assertThat(view.totalRequestsCreated()).isEqualTo(5L);
        assertThat(view.totalRequestsAccepted()).isEqualTo(1L);

        assertThat(view.optAssistedTotal()).isEqualTo(5L);
        assertThat(view.optAssistedByCategoryTotals().get(RecipientCategory.DONNE.name())).isEqualTo(5L);
        assertThat(view.optAssistedByCategoryTotals().get(RecipientCategory.ETA_UNDER_18.name())).isEqualTo(3L);
        assertThat(view.optAssistedByCategoryTotals().get(RecipientCategory.UOMINI.name())).isZero();
        assertThat(view.optAssistedByCategoryTotals().keySet()).containsExactly(
                Arrays.stream(RecipientCategory.values()).map(Enum::name).toArray(String[]::new));
    }

    @Test
    void assistedTotalSumsOnlyDonneAndUomeniAcrossMeasures() {
        when(reports.findByQuarter(Q4)).thenReturn(List.of(
                submittedSectionOne(OPT_A, Map.of(
                        new MeasureCategoryKey(MEASURE_A, RecipientCategory.DONNE), 5,
                        new MeasureCategoryKey(MEASURE_A, RecipientCategory.UOMINI), 2,
                        new MeasureCategoryKey(MEASURE_A, RecipientCategory.ETA_UNDER_18), 3,
                        new MeasureCategoryKey(MEASURE_A, RecipientCategory.ETA_30_64), 4,
                        new MeasureCategoryKey(MEASURE_B, RecipientCategory.UOMINI), 1,
                        new MeasureCategoryKey(MEASURE_B, RecipientCategory.ETA_OVER_65), 1,
                        new MeasureCategoryKey(MEASURE_B, RecipientCategory.STRANIERI_E_MINORANZE), 4))));

        QuarterlySummaryView view = service.summaryFor(Q4);

        OptSummaryRowView alpha = view.opts().get(0);
        assertThat(alpha.assistedTotal()).isEqualTo(8L);
        assertThat(alpha.assistedByCategory().get(RecipientCategory.ETA_UNDER_18.name())).isEqualTo(3L);
        assertThat(view.optAssistedTotal()).isEqualTo(8L);
    }

    @Test
    void unknownOrganizationIsShownWithPlaceholderName() {
        when(requestStatistics.countByOrganization(any(), any())).thenReturn(List.of(
                new OrganizationRequestCountView(UNKNOWN_OPT, 1, 1)));

        QuarterlySummaryView view = service.summaryFor(Q4);

        assertThat(view.opts()).hasSize(1);
        assertThat(view.opts().get(0).optName()).isEqualTo("OPT non trovata");
        assertThat(view.opts().get(0).requestsCreated()).isEqualTo(1L);
    }

    @Test
    void categoryMapKeepsEveryCategoryInEnumOrder() {
        when(requestStatistics.countByOrganization(any(), any())).thenReturn(List.of(
                new OrganizationRequestCountView(OPT_A, 1, 0)));

        Map<String, Long> byCategory = service.summaryFor(Q4).opts().get(0).assistedByCategory();

        assertThat(byCategory.keySet()).containsExactly(
                Arrays.stream(RecipientCategory.values()).map(Enum::name).toArray(String[]::new));
        assertThat(byCategory.values()).allMatch(value -> value == 0L);
    }

    @Test
    void emptyQuarterYieldsEmptyViewWithZeroTotals() {
        QuarterlySummaryView view = service.summaryFor(Q4);

        assertThat(view.quarterCode()).isEqualTo("2026-Q4");
        assertThat(view.operators()).isEmpty();
        assertThat(view.operatorTotals().sheetCount()).isZero();
        assertThat(view.operatorTotals().hoursWorked()).isEqualByComparingTo(BigDecimal.ZERO);
        assertThat(view.operatorTotals().estimatedCost()).isEqualByComparingTo(BigDecimal.ZERO);
        assertThat(view.opts()).isEmpty();
        assertThat(view.optAssistedTotal()).isZero();
        assertThat(view.optAssistedByCategoryTotals().keySet()).hasSize(RecipientCategory.values().length);
        assertThat(view.optAssistedByCategoryTotals().values()).allMatch(value -> value == 0L);
        assertThat(view.totalRequestsCreated()).isZero();
        assertThat(view.totalRequestsAccepted()).isZero();
    }

    @Test
    void passesQuarterBoundariesToRequestStatistics() {
        service.summaryFor(Q4);

        verify(requestStatistics).countByOrganization(Q4.startInstant(), Q4.endInstant());
    }

    @Test
    void bothSectionOneTablesComeFromTheSameRead() {
        // Un invio tra due letture darebbe una tabella OPT vuota e persone nel dettaglio per misura.
        when(reports.findByQuarter(Q4)).thenReturn(
                List.of(),
                List.of(submittedSectionOne(OPT_A, Map.of(new MeasureCategoryKey(MEASURE_A, RecipientCategory.DONNE), 9))));

        QuarterlySummaryView view = service.summaryFor(Q4);

        verify(reports, times(1)).findByQuarter(Q4);
        assertThat(view.opts()).isEmpty();
        assertThat(view.sectionOne().submittedOptCount()).isZero();
        assertThat(view.sectionOne().measures()).flatExtracting(m -> m.categoryTotals())
                .extracting(SectionOneCategoryCountView::peopleCount).containsOnly(0L);
    }

    @Test
    void sectionOneDetailMatchesOptTable() {
        when(reports.findByQuarter(Q4)).thenReturn(List.of(
                submittedSectionOne(OPT_A, Map.of(new MeasureCategoryKey(MEASURE_A, RecipientCategory.DONNE), 9)),
                draftSectionOne(OPT_C)));

        QuarterlySummaryView view = service.summaryFor(Q4);

        assertThat(view.opts().get(0).assistedByCategory().get(RecipientCategory.DONNE.name())).isEqualTo(9L);
        assertThat(view.sectionOne().submittedOptCount()).isEqualTo(1);
        assertThat(view.sectionOne().measures().get(0).categoryTotals())
                .filteredOn(c -> c.categoryCode().equals(RecipientCategory.DONNE.name()))
                .extracting(SectionOneCategoryCountView::peopleCount).containsExactly(9L);
    }

    @Test
    void currentQuarterFollowsRomeTimeEvenWithUtcClock() {
        // 00:30 del 1º ottobre in Italia è ancora 30 settembre in UTC.
        Clock utcClock = Clock.fixed(Instant.parse("2026-09-30T22:30:00Z"), ZoneId.of("UTC"));
        QuarterlySummaryService utcService = new QuarterlySummaryService(
                sheets, reports, new SectionOneService(reports, identity, organizations, catalog, utcClock),
                requestStatistics, organizations, identity, BIRTH_DATA, utcClock);

        assertThat(utcService.currentQuarter()).isEqualTo(new ReportingQuarter(2026, 4));
    }

    private static SectionOneReport draftSectionOne(UUID organizationId) {
        return SectionOneReport.draft(organizationId, Q4,
                Map.of(new MeasureCategoryKey(MEASURE_A, RecipientCategory.DONNE), 2), OPT_USER, NOW);
    }
}
