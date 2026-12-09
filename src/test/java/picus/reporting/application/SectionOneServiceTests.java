package picus.reporting.application;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneId;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.springframework.dao.OptimisticLockingFailureException;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.transaction.support.TransactionCallback;
import org.springframework.transaction.support.TransactionOperations;
import picus.catalog.api.CatalogQueryService;
import picus.catalog.api.MeasureView;
import picus.identity.api.CurrentUser;
import picus.identity.api.IdentityQueryService;
import picus.identity.api.UserRole;
import picus.organizations.api.OrganizationQueryService;
import picus.organizations.api.OrganizationType;
import picus.organizations.api.OrganizationView;
import picus.reporting.api.SectionOneAggregateView;
import picus.reporting.domain.ReportingQuarter;
import picus.reporting.domain.RecipientCategory;
import picus.reporting.domain.SectionOneReport;
import picus.reporting.domain.SectionOneReport.MeasureCategoryKey;
import picus.reporting.domain.SectionOneReportRepository;

class SectionOneServiceTests {

    private static final UUID OPT_ALPHA = UUID.fromString("11111111-1111-1111-1111-111111111111");
    private static final UUID OPT_BETA = UUID.fromString("22222222-2222-2222-2222-222222222222");
    private static final UUID OPT_USER = UUID.fromString("aaaaaaaa-0000-0000-0000-000000000001");
    private static final UUID BANCO_USER = UUID.fromString("aaaaaaaa-0000-0000-0000-000000000002");
    private static final UUID MEASURE_A = UUID.fromString("bbbbbbbb-0000-0000-0000-000000000001");
    private static final UUID MEASURE_B = UUID.fromString("bbbbbbbb-0000-0000-0000-000000000002");
    private static final ReportingQuarter Q3 = new ReportingQuarter(2026, 3);
    private static final ReportingQuarter Q4 = new ReportingQuarter(2026, 4);
    private static final ReportingQuarter FUTURE = new ReportingQuarter(2099, 4);
    private static final Clock FIXED_CLOCK =
            Clock.fixed(Instant.parse("2026-11-26T10:00:00Z"), ZoneId.of("Europe/Rome"));

    private SectionOneReportRepository reports;
    private IdentityQueryService identity;
    private OrganizationQueryService organizations;
    private CatalogQueryService catalog;
    private SectionOneService service;
    private SectionOneQueryServiceImpl queryService;

    @BeforeEach
    void setUp() {
        reports = mock(SectionOneReportRepository.class);
        identity = mock(IdentityQueryService.class);
        organizations = mock(OrganizationQueryService.class);
        catalog = mock(CatalogQueryService.class);
        service = new SectionOneService(reports, identity, organizations, catalog, FIXED_CLOCK);
        queryService = new SectionOneQueryServiceImpl(service);

        when(catalog.activeMeasures()).thenReturn(List.of(
                new MeasureView(MEASURE_A, "Accoglienza e ascolto", "Descrizione A"),
                new MeasureView(MEASURE_B, "Sostegno alimentare", "Descrizione B")));
    }

    @Test
    void enforcesRoleAndOrganizationOnOptAndBancoOperations() {
        when(identity.currentUser()).thenReturn(
                new CurrentUser(BANCO_USER, "banco", UserRole.OPERATORE_BANCO, null));
        assertThatThrownBy(() -> service.loadForCurrentOpt(Q4)).isInstanceOf(AccessDeniedException.class);
        assertThatThrownBy(() -> service.saveDraftForCurrentOpt(new SaveSectionOneCommand(Q4, Map.of())))
                .isInstanceOf(AccessDeniedException.class);

        when(identity.currentUser()).thenReturn(
                new CurrentUser(OPT_USER, "opt", UserRole.OPERATORE_OPT, null));
        assertThatThrownBy(() -> service.loadForCurrentOpt(Q4)).isInstanceOf(AccessDeniedException.class);

        when(identity.currentUser()).thenReturn(
                new CurrentUser(OPT_USER, "opt", UserRole.OPERATORE_OPT, OPT_ALPHA));
        assertThatThrownBy(() -> service.overviewForBanco(Q4)).isInstanceOf(AccessDeniedException.class);
    }

    @Test
    void rejectsUnknownOrInactiveMeasureWhenCountIsPositive() {
        when(identity.currentUser()).thenReturn(
                new CurrentUser(OPT_USER, "opt", UserRole.OPERATORE_OPT, OPT_ALPHA));
        UUID unknownMeasure = UUID.randomUUID();

        assertThatThrownBy(() -> service.saveDraftForCurrentOpt(new SaveSectionOneCommand(
                Q4, Map.of(unknownMeasure, Map.of(RecipientCategory.DONNE, 4)))))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("Misura non attiva");
        verify(reports, never()).save(any());
    }

    @Test
    void bancoAggregatesOnlySubmittedReportsAcrossOpts() {
        when(identity.currentUser()).thenReturn(
                new CurrentUser(BANCO_USER, "banco", UserRole.OPERATORE_BANCO, null));
        when(organizations.findAllOpts()).thenReturn(List.of(
                new OrganizationView(OPT_ALPHA, "OPT Alpha", "Napoli", OrganizationType.OPT, "063049"),
                new OrganizationView(OPT_BETA, "OPT Beta", "Pozzuoli", OrganizationType.OPT, "063060")));

        Instant now = Instant.parse("2026-11-25T10:00:00Z");
        SectionOneReport alphaSubmitted = SectionOneReport.draft(
                OPT_ALPHA, Q4, Map.of(), OPT_USER, now);
        alphaSubmitted.submit(Map.of(
                new MeasureCategoryKey(MEASURE_A, RecipientCategory.DONNE), 10,
                new MeasureCategoryKey(MEASURE_A, RecipientCategory.STRANIERI_E_MINORANZE), 4), OPT_USER, now);

        SectionOneReport betaDraft = SectionOneReport.draft(
                OPT_BETA, Q4,
                Map.of(new MeasureCategoryKey(MEASURE_A, RecipientCategory.DONNE), 99),
                OPT_USER, now);

        when(reports.findByQuarter(Q4)).thenReturn(List.of(alphaSubmitted, betaDraft));

        SectionOneBancoOverview overview = service.overviewForBanco(Q4);

        assertThat(overview.submittedCount()).isEqualTo(1);
        assertThat(overview.draftCount()).isEqualTo(1);
        assertThat(overview.missingCount()).isZero();
        assertThat(overview.totalsByCategory().get(RecipientCategory.DONNE)).isEqualTo(10L);
        assertThat(overview.totalsByCategory().get(RecipientCategory.STRANIERI_E_MINORANZE)).isEqualTo(4L);

        SectionOneAggregateView apiView = queryService.aggregateForQuarter(2026, 4);
        assertThat(apiView.submittedOptCount()).isEqualTo(1);
        assertThat(apiView.measures()).hasSize(2);
    }

    @Test
    void optCannotSubmitTwiceAndOriginalReceiptRemainsIntact() {
        when(identity.currentUser()).thenReturn(
                new CurrentUser(OPT_USER, "opt", UserRole.OPERATORE_OPT, OPT_ALPHA));
        Instant firstInstant = Instant.parse("2026-11-25T09:00:00Z");
        SectionOneReport submitted = SectionOneReport.draft(OPT_ALPHA, Q3, Map.of(), OPT_USER, firstInstant);
        submitted.submit(Map.of(new MeasureCategoryKey(MEASURE_A, RecipientCategory.UOMINI), 8), OPT_USER, firstInstant);
        when(reports.findByOrganizationIdAndQuarter(OPT_ALPHA, Q3)).thenReturn(Optional.of(submitted));

        // Retry identico -> idempotente
        SubmitSectionOneResult identicalRetry = service.submitForCurrentOpt(new SaveSectionOneCommand(
                Q3, Map.of(MEASURE_A, Map.of(RecipientCategory.UOMINI, 8))));
        assertThat(identicalRetry.newlySubmitted()).isFalse();
        assertThat(submitted.countFor(MEASURE_A, RecipientCategory.UOMINI)).isEqualTo(8);

        // Tentativo con conteggi diversi -> rifiutato esplicitamente senza sovrascrivere
        assertThatThrownBy(() -> service.submitForCurrentOpt(new SaveSectionOneCommand(
                Q3, Map.of(MEASURE_A, Map.of(RecipientCategory.UOMINI, 25)))))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("già stata inviata e non può essere modificata");
        assertThat(submitted.countFor(MEASURE_A, RecipientCategory.UOMINI)).isEqualTo(8);
        verify(reports, never()).save(any());
    }

    @Test
    void rejectsSubmitOnOpenOrFutureQuarterAndDraftOnFutureQuarter() {
        when(identity.currentUser()).thenReturn(
                new CurrentUser(OPT_USER, "opt", UserRole.OPERATORE_OPT, OPT_ALPHA));
        when(organizations.findById(OPT_ALPHA)).thenReturn(Optional.of(
                new OrganizationView(OPT_ALPHA, "OPT Alpha", "Napoli", OrganizationType.OPT, "063049")));
        when(reports.findByOrganizationIdAndQuarter(OPT_ALPHA, Q3)).thenReturn(Optional.empty());
        when(reports.findByOrganizationIdAndQuarter(OPT_ALPHA, Q4)).thenReturn(Optional.empty());
        when(reports.findByOrganizationIdAndQuarter(OPT_ALPHA, FUTURE)).thenReturn(Optional.empty());
        when(reports.findByOrganizationIdOrderByQuarterDesc(OPT_ALPHA)).thenReturn(List.of());
        when(reports.save(any())).thenAnswer(inv -> inv.getArgument(0));

        // Trimestre in corso: modificabile in bozza, non inviabile definitivamente
        SectionOneReportView openView = service.loadForCurrentOpt(Q4);
        assertThat(openView.editable()).isTrue();
        assertThat(openView.submittable()).isFalse();
        assertThat(openView.futureQuarter()).isFalse();

        service.saveDraftForCurrentOpt(new SaveSectionOneCommand(
                Q4, Map.of(MEASURE_A, Map.of(RecipientCategory.DONNE, 3))));

        assertThatThrownBy(() -> service.submitForCurrentOpt(new SaveSectionOneCommand(
                Q4, Map.of(MEASURE_A, Map.of(RecipientCategory.DONNE, 3)))))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("non è ancora chiuso");

        // Trimestre chiuso: modificabile e inviabile
        SectionOneReportView closedView = service.loadForCurrentOpt(Q3);
        assertThat(closedView.editable()).isTrue();
        assertThat(closedView.submittable()).isTrue();

        // Trimestre futuro: né bozza né invio
        SectionOneReportView futureView = service.loadForCurrentOpt(FUTURE);
        assertThat(futureView.editable()).isFalse();
        assertThat(futureView.submittable()).isFalse();
        assertThat(futureView.futureQuarter()).isTrue();

        assertThatThrownBy(() -> service.saveDraftForCurrentOpt(new SaveSectionOneCommand(FUTURE, Map.of())))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("trimestre futuro");
        assertThatThrownBy(() -> service.submitForCurrentOpt(new SaveSectionOneCommand(FUTURE, Map.of())))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("non è ancora chiuso");
    }

    @ParameterizedTest
    @CsvSource({"2026-Q3, 2026-10-07T22:00:00Z", "2026-Q4, 2027-01-07T23:00:00Z"})
    void notSubmittedReportsBecomeExpiredOnlyAfterTheDeadlineAndLateSubmissionsAreFlagged(
            String quarterCode, String expiredAt) {
        ReportingQuarter quarter = ReportingQuarter.parse(quarterCode);
        Instant afterMidnight = Instant.parse(expiredAt);
        Instant beforeMidnight = afterMidnight.minusSeconds(1);
        // Il Clock dell'app è UTC: la scadenza segue la mezzanotte italiana, sia in ora legale sia in ora solare.
        SectionOneService beforeDeadline = new SectionOneService(reports, identity, organizations, catalog,
                Clock.fixed(beforeMidnight, ZoneOffset.UTC), 7);
        SectionOneService afterDeadline = new SectionOneService(reports, identity, organizations, catalog,
                Clock.fixed(afterMidnight, ZoneOffset.UTC), 7);
        when(identity.currentUser()).thenReturn(
                new CurrentUser(BANCO_USER, "banco", UserRole.OPERATORE_BANCO, null));
        when(organizations.findAllOpts()).thenReturn(List.of(
                new OrganizationView(OPT_ALPHA, "OPT Alpha", "Napoli", OrganizationType.OPT, "063049"),
                new OrganizationView(OPT_BETA, "OPT Beta", "Pozzuoli", OrganizationType.OPT, "063060")));
        SectionOneReport alphaDraft = SectionOneReport.draft(
                OPT_ALPHA, quarter, Map.of(), OPT_USER, beforeMidnight);
        when(reports.findByQuarter(quarter)).thenReturn(List.of(alphaDraft));

        SectionOneBancoOverview before = beforeDeadline.overviewForBanco(quarter);
        assertThat(before.submissionDeadline()).isEqualTo(quarter.submissionDeadline(7));
        assertThat(before.draftCount()).isEqualTo(1);
        assertThat(before.missingCount()).isEqualTo(1);
        assertThat(before.expiredCount()).isZero();

        SectionOneBancoOverview after = afterDeadline.overviewForBanco(quarter);
        assertThat(after.draftCount()).isZero();
        assertThat(after.missingCount()).isZero();
        assertThat(after.expiredCount()).isEqualTo(2);
        assertThat(after.optStatuses()).extracting(SectionOneOptStatusView::status)
                .containsOnly(SectionOneDisplayStatus.EXPIRED);

        // L'invio resta possibile dopo la scadenza: torna «Inviata» ed è marcato oltre scadenza.
        alphaDraft.submit(Map.of(new MeasureCategoryKey(MEASURE_A, RecipientCategory.DONNE), 3),
                OPT_USER, afterMidnight);
        SectionOneBancoOverview submitted = afterDeadline.overviewForBanco(quarter);
        assertThat(submitted.submittedCount()).isEqualTo(1);
        assertThat(submitted.lateSubmittedCount()).isEqualTo(1);
        assertThat(submitted.expiredCount()).isEqualTo(1);
        assertThat(submitted.optStatuses()).filteredOn(o -> o.organizationId().equals(OPT_ALPHA))
                .singleElement().satisfies(o -> assertThat(o.submittedLate()).isTrue());
    }

    @Test
    void currentQuarterUsesRomeDateWhenTheClockIsUtc() {
        SectionOneService service = new SectionOneService(reports, identity, organizations, catalog,
                Clock.fixed(Instant.parse("2026-12-31T23:30:00Z"), ZoneOffset.UTC), 7);

        assertThat(service.currentQuarter()).isEqualTo(new ReportingQuarter(2027, 1));
    }

    @Test
    void submitRejectsMismatchedGenderAndAgeTotalsPerMeasureWhileDraftAllowsThem() {
        when(identity.currentUser()).thenReturn(
                new CurrentUser(OPT_USER, "opt", UserRole.OPERATORE_OPT, OPT_ALPHA));
        when(reports.findByOrganizationIdAndQuarter(OPT_ALPHA, Q3)).thenReturn(Optional.empty());
        when(reports.save(any())).thenAnswer(inv -> inv.getArgument(0));

        Map<UUID, Map<RecipientCategory, Integer>> mismatched = Map.of(
                MEASURE_A, Map.of(
                        RecipientCategory.DONNE, 5,
                        RecipientCategory.UOMINI, 3,
                        RecipientCategory.ETA_UNDER_18, 12,
                        RecipientCategory.ETA_30_64, 8));

        service.saveDraftForCurrentOpt(new SaveSectionOneCommand(Q3, mismatched));
        verify(reports).save(any());

        assertThatThrownBy(() -> service.submitForCurrentOpt(new SaveSectionOneCommand(Q3, mismatched)))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("Accoglienza e ascolto")
                .hasMessageContaining("Genere = 8")
                .hasMessageContaining("Età = 20");
        verify(reports, org.mockito.Mockito.times(1)).save(any());

        Map<UUID, Map<RecipientCategory, Integer>> balanced = Map.of(
                MEASURE_A, Map.of(
                        RecipientCategory.DONNE, 5,
                        RecipientCategory.UOMINI, 3,
                        RecipientCategory.ETA_UNDER_18, 5,
                        RecipientCategory.ETA_30_64, 3,
                        RecipientCategory.NUCLEI_SERVIZI_PUBBLICI, 2));
        SubmitSectionOneResult result = service.submitForCurrentOpt(new SaveSectionOneCommand(Q3, balanced));
        assertThat(result.newlySubmitted()).isTrue();
    }

    @Test
    void loadForCurrentOptKeepsBlanksAbsentAndPreservesExplicitZerosInDraftWhileFillingSubmitted() {
        when(identity.currentUser()).thenReturn(
                new CurrentUser(OPT_USER, "opt", UserRole.OPERATORE_OPT, OPT_ALPHA));
        when(organizations.findById(OPT_ALPHA)).thenReturn(Optional.of(
                new OrganizationView(OPT_ALPHA, "OPT Alpha", "Napoli", OrganizationType.OPT, "063049")));
        when(reports.findByOrganizationIdOrderByQuarterDesc(OPT_ALPHA)).thenReturn(List.of());

        Instant now = Instant.parse("2026-11-26T10:00:00Z");
        SectionOneReport draft = SectionOneReport.draft(
                OPT_ALPHA,
                Q4,
                Map.of(
                        new MeasureCategoryKey(MEASURE_A, RecipientCategory.DONNE), 5,
                        new MeasureCategoryKey(MEASURE_A, RecipientCategory.UOMINI), 0),
                OPT_USER,
                now);
        when(reports.findByOrganizationIdAndQuarter(OPT_ALPHA, Q4)).thenReturn(Optional.of(draft));

        SectionOneReportView draftView = service.loadForCurrentOpt(Q4);
        Map<RecipientCategory, Long> draftRow = draftView.rows().stream()
                .filter(r -> r.measureId().equals(MEASURE_A))
                .findFirst().orElseThrow().countsByCategory();
        assertThat(draftRow).containsEntry(RecipientCategory.DONNE, 5L)
                .containsEntry(RecipientCategory.UOMINI, 0L)
                .doesNotContainKey(RecipientCategory.ETA_18_29);

        SectionOneReport submitted = SectionOneReport.draft(OPT_ALPHA, Q3, Map.of(), OPT_USER, now);
        submitted.submit(Map.of(new MeasureCategoryKey(MEASURE_A, RecipientCategory.DONNE), 5), OPT_USER, now);
        when(reports.findByOrganizationIdAndQuarter(OPT_ALPHA, Q3)).thenReturn(Optional.of(submitted));

        SectionOneReportView submittedView = service.loadForCurrentOpt(Q3);
        Map<RecipientCategory, Long> submittedRow = submittedView.rows().stream()
                .filter(r -> r.measureId().equals(MEASURE_A))
                .findFirst().orElseThrow().countsByCategory();
        assertThat(submittedRow).hasSize(RecipientCategory.values().length)
                .containsEntry(RecipientCategory.DONNE, 5L)
                .containsEntry(RecipientCategory.UOMINI, 0L)
                .containsEntry(RecipientCategory.ETA_18_29, 0L);
    }

    /**
     * Le transazioni del servizio nei test del conflitto (#213): conta le scritture e le riletture, e la rilettura
     * vede la consegna salvata dall'altro solo da quando inizia.
     */
    private static final class CountingTransactions implements TransactionOperations {
        int executions;
        Runnable onStart = () -> { };

        @Override
        public <T> T execute(TransactionCallback<T> action) {
            executions++;
            onStart.run();
            return action.doInTransaction(null);
        }
    }

    private SectionOneService serviceWith(CountingTransactions writes, CountingTransactions rereads) {
        when(identity.currentUser()).thenReturn(new CurrentUser(OPT_USER, "opt", UserRole.OPERATORE_OPT, OPT_ALPHA));
        return new SectionOneService(reports, identity, organizations, catalog, FIXED_CLOCK,
                OperatorQuarterlySheetService.DEFAULT_SUBMISSION_GRACE_DAYS, writes, rereads);
    }

    private static SectionOneReport submittedWithWomen(int count) {
        SectionOneReport report = SectionOneReport.draft(OPT_ALPHA, Q3, Map.of(), BANCO_USER, Instant.parse("2026-11-25T09:00:00Z"));
        report.submit(Map.of(new MeasureCategoryKey(MEASURE_A, RecipientCategory.DONNE), count), BANCO_USER,
                Instant.parse("2026-11-25T09:00:00Z"));
        return report;
    }

    /** Un altro invio salva prima: questo save fallisce e la rilettura, in una transazione nuova, trova {@code other}. */
    private CountingTransactions otherSavesFirst(SectionOneReport other) {
        SectionOneReport draft = SectionOneReport.draft(OPT_ALPHA, Q3, Map.of(), OPT_USER, Instant.parse("2026-11-20T09:00:00Z"));
        when(reports.findByOrganizationIdAndQuarter(OPT_ALPHA, Q3)).thenReturn(Optional.of(draft));
        when(reports.save(any())).thenThrow(new OptimisticLockingFailureException("versione cambiata"));
        CountingTransactions rereads = new CountingTransactions();
        rereads.onStart = () -> when(reports.findByOrganizationIdAndQuarter(OPT_ALPHA, Q3)).thenReturn(Optional.of(other));
        return rereads;
    }

    @Test
    void aConcurrentIdenticalSubmissionIsAlreadySentAfterRereadingInANewTransaction() {
        CountingTransactions writes = new CountingTransactions();
        CountingTransactions rereads = otherSavesFirst(submittedWithWomen(12));

        SubmitSectionOneResult result = serviceWith(writes, rereads).submitForCurrentOpt(
                new SaveSectionOneCommand(Q3, Map.of(MEASURE_A, Map.of(RecipientCategory.DONNE, 12, RecipientCategory.UOMINI, 0))));

        assertThat(result.newlySubmitted()).isFalse();
        assertThat(writes.executions).isEqualTo(1);
        assertThat(rereads.executions).isEqualTo(1);
    }

    @Test
    void aConcurrentSubmissionWithOtherCountsIsRefusedWithoutSaving() {
        CountingTransactions rereads = otherSavesFirst(submittedWithWomen(12));
        SectionOneService conflicting = serviceWith(new CountingTransactions(), rereads);

        assertThatThrownBy(() -> conflicting.submitForCurrentOpt(
                new SaveSectionOneCommand(Q3, Map.of(MEASURE_A, Map.of(RecipientCategory.DONNE, 30)))))
                .isInstanceOf(SectionOneConflictException.class)
                .hasMessage("La consegna dei dati quantitativi del " + Q3.label()
                        + " è già stata inviata e non può essere modificata. I nuovi conteggi non sono stati salvati.")
                .hasCauseInstanceOf(OptimisticLockingFailureException.class);
        assertThat(rereads.executions).isEqualTo(1);
    }

    @Test
    void aConcurrentChangeToTheDraftAsksToCheckAndRetry() {
        SectionOneReport otherDraft = SectionOneReport.draft(OPT_ALPHA, Q3,
                Map.of(new MeasureCategoryKey(MEASURE_A, RecipientCategory.DONNE), 7), BANCO_USER, Instant.parse("2026-11-25T09:00:00Z"));
        CountingTransactions rereads = otherSavesFirst(otherDraft);
        SectionOneService conflicting = serviceWith(new CountingTransactions(), rereads);
        SaveSectionOneCommand command = new SaveSectionOneCommand(Q3, Map.of(MEASURE_A, Map.of(RecipientCategory.DONNE, 9)));

        assertThatThrownBy(() -> conflicting.submitForCurrentOpt(command))
                .isInstanceOf(SectionOneConflictException.class)
                .hasMessage("Aggiornamento simultaneo rilevato. Verifica i dati e riprova.");
        assertThatThrownBy(() -> conflicting.saveDraftForCurrentOpt(command))
                .isInstanceOf(SectionOneConflictException.class)
                .hasMessage("Aggiornamento simultaneo rilevato. Verifica i dati e riprova.");
    }

    @Test
    void theDomainComparesOnlyPositiveCounts() {
        SectionOneReport submitted = submittedWithWomen(12);
        assertThat(submitted.isSubmittedWith(Map.of(
                new MeasureCategoryKey(MEASURE_A, RecipientCategory.DONNE), 12,
                new MeasureCategoryKey(MEASURE_B, RecipientCategory.UOMINI), 0))).isTrue();
        assertThat(submitted.isSubmittedWith(Map.of(new MeasureCategoryKey(MEASURE_A, RecipientCategory.DONNE), 13))).isFalse();
        assertThat(SectionOneReport.draft(OPT_ALPHA, Q3, Map.of(), OPT_USER, Instant.now()).isSubmittedWith(Map.of())).isFalse();
    }
}
