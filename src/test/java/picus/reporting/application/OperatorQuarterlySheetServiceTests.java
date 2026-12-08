package picus.reporting.application;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.test.util.ReflectionTestUtils;
import picus.identity.api.CurrentUser;
import picus.identity.api.IdentityQueryService;
import picus.identity.api.OperatorAccountView;
import picus.identity.api.OperatorContactView;
import picus.identity.api.OperatorType;
import picus.identity.api.UserRole;
import picus.reporting.domain.OperatorContractLevel;
import picus.reporting.domain.OperatorContractType;
import picus.reporting.domain.OperatorEmploymentType;
import picus.reporting.domain.OperatorQuarterlySheet;
import picus.reporting.domain.OperatorQuarterlySheetRepository;
import picus.reporting.domain.OperatorSheetContent;
import picus.reporting.domain.ReportingQuarter;
import picus.reporting.domain.RecipientCategory;
import picus.reporting.domain.ServiceNetworkNode;

class OperatorQuarterlySheetServiceTests {

    private static final UUID OP_1 = UUID.fromString("aaaaaaaa-0000-0000-0000-000000000001");
    private static final UUID OP_2 = UUID.fromString("aaaaaaaa-0000-0000-0000-000000000002");
    private static final UUID REVOKED_OP = UUID.fromString("aaaaaaaa-0000-0000-0000-000000000003");
    private static final UUID BANCO_USER = UUID.fromString("bbbbbbbb-0000-0000-0000-000000000001");
    private static final UUID OPT_USER = UUID.fromString("cccccccc-0000-0000-0000-000000000001");
    private static final UUID OPT_ORG = UUID.fromString("11111111-1111-1111-1111-111111111111");
    private static final ReportingQuarter Q3 = new ReportingQuarter(2026, 3);
    private static final ReportingQuarter Q4 = new ReportingQuarter(2026, 4);
    private static final ReportingQuarter FUTURE = new ReportingQuarter(2099, 1);
    private static final Clock FIXED_CLOCK =
            Clock.fixed(Instant.parse("2026-11-26T10:00:00Z"), ZoneId.of("Europe/Rome"));
    private static final OperatorBirthDataResolver BIRTH_DATA =
            new OperatorBirthDataResolver(code -> Optional.ofNullable(Map.of("F839", "Napoli (NA)").get(code)));

    private OperatorQuarterlySheetRepository sheets;
    private IdentityQueryService identity;
    private OperatorQuarterlySheetService service;

    @BeforeEach
    void setUp() {
        sheets = mock(OperatorQuarterlySheetRepository.class);
        identity = mock(IdentityQueryService.class);
        service = new OperatorQuarterlySheetService(sheets, identity, BIRTH_DATA, FIXED_CLOCK, 7);
    }

    private static OperatorSheetContent completeContent(String firstName, BigDecimal hours, int women) {
        return completeContent(firstName, hours, women, "RSSMRA85M01F839S");
    }

    private static OperatorSheetContent completeContent(
            String firstName, BigDecimal hours, int women, String taxCode) {
        return new OperatorSheetContent(
                firstName,
                "Rossi",
                taxCode,
                OperatorEmploymentType.INTERNO,
                OperatorContractType.FULL_TIME_INDETERMINATO,
                OperatorContractLevel.D1,
                new BigDecimal("25.00"),
                hours,
                10,
                15,
                4,
                Map.of(
                        RecipientCategory.DONNE, women,
                        RecipientCategory.UOMINI, 15 - women,
                        RecipientCategory.ETA_UNDER_18, 3,
                        RecipientCategory.ETA_18_29, 4,
                        RecipientCategory.ETA_30_64, 5,
                        RecipientCategory.ETA_OVER_65, 3),
                Set.of(ServiceNetworkNode.SERVIZI_SOCIALI_COMUNALI),
                "Collaborazione con ambito comunale.",
                true,
                firstName + " Rossi");
    }

    @Test
    void enforcesRoleChecksOnOperatorAndBancoOperations() {
        when(identity.currentUser()).thenReturn(
                new CurrentUser(OPT_USER, "operatore-opt", UserRole.OPERATORE_OPT, OPT_ORG));
        assertThatThrownBy(() -> service.loadForCurrentOperator(Q4)).isInstanceOf(AccessDeniedException.class);
        assertThatThrownBy(() -> service.saveDraftForCurrentOperator(
                new SaveOperatorQuarterlySheetCommand(Q4, completeContent("A", BigDecimal.TEN, 1))))
                .isInstanceOf(AccessDeniedException.class);
        assertThatThrownBy(() -> service.overviewForBanco(Q4)).isInstanceOf(AccessDeniedException.class);
        assertThatThrownBy(() -> service.detailForBanco(UUID.randomUUID())).isInstanceOf(AccessDeniedException.class);

        when(identity.currentUser()).thenReturn(
                new CurrentUser(BANCO_USER, "banco", UserRole.OPERATORE_BANCO, null));
        assertThatThrownBy(() -> service.loadForCurrentOperator(Q4)).isInstanceOf(AccessDeniedException.class);

        when(identity.currentUser()).thenReturn(
                new CurrentUser(OP_1, "op1", UserRole.OPERATORE_PAGATO_DAL_BANCO, null));
        assertThatThrownBy(() -> service.overviewForBanco(Q4)).isInstanceOf(AccessDeniedException.class);
        assertThatThrownBy(() -> service.detailForBanco(UUID.randomUUID())).isInstanceOf(AccessDeniedException.class);
    }

    @Test
    void enforcesTemporalWindowForDraftAndSubmit() {
        when(identity.currentUser()).thenReturn(
                new CurrentUser(OP_1, "op1", UserRole.OPERATORE_PAGATO_DAL_BANCO, null));
        when(identity.currentOperator()).thenReturn(Optional.of(
                new OperatorAccountView(OP_1, "op1", "Mario Rossi", "Esterno (etichetta personalizzata)", true, OperatorType.ESTERNO)));
        when(sheets.findByOperatorAccountIdAndQuarter(any(), any())).thenReturn(Optional.empty());
        when(sheets.findByOperatorAccountIdOrderByQuarterDesc(OP_1)).thenReturn(List.of());
        when(sheets.save(any())).thenAnswer(inv -> inv.getArgument(0));

        OperatorQuarterlySheetView openView = service.loadForCurrentOperator(Q4);
        assertThat(openView.editable()).isTrue();
        assertThat(openView.submittable()).isFalse();
        assertThat(openView.futureQuarter()).isFalse();
        assertThat(openView.content().operatorType()).isEqualTo(OperatorEmploymentType.ESTERNO_TERRITORIO);
        verify(identity, never()).findActiveOperators();

        service.saveDraftForCurrentOperator(
                new SaveOperatorQuarterlySheetCommand(Q4, completeContent("Mario", new BigDecimal("10.00"), 2)));

        assertThatThrownBy(() -> service.submitForCurrentOperator(
                new SaveOperatorQuarterlySheetCommand(Q4, completeContent("Mario", new BigDecimal("10.00"), 2))))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("non è ancora chiuso");

        OperatorQuarterlySheetView futureView = service.loadForCurrentOperator(FUTURE);
        assertThat(futureView.editable()).isFalse();
        assertThat(futureView.submittable()).isFalse();
        assertThat(futureView.futureQuarter()).isTrue();
        assertThatThrownBy(() -> service.saveDraftForCurrentOperator(
                new SaveOperatorQuarterlySheetCommand(FUTURE, completeContent("Mario", new BigDecimal("10.00"), 2))))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("trimestre futuro");
        verify(sheets, times(1)).save(any());
    }

    @Test
    void bancoOverviewAggregatesOnlySubmittedSheetsAndHidesDraftContent() {
        when(identity.currentUser()).thenReturn(
                new CurrentUser(BANCO_USER, "banco", UserRole.OPERATORE_BANCO, null));
        when(identity.findActiveOperators()).thenReturn(List.of(
                new OperatorAccountView(OP_1, "op1", "Mario Rossi", "Interno", true, OperatorType.INTERNO),
                new OperatorAccountView(OP_2, "op2", "Anna Bianchi", "Esterno sul territorio", true, OperatorType.ESTERNO)));

        Instant tDraft = Instant.parse("2026-10-03T10:00:00Z");
        Instant tOnTime = Instant.parse("2026-10-06T12:00:00Z");
        Instant tLate = Instant.parse("2026-10-12T12:00:00Z");
        LocalDate today = LocalDate.of(2026, 11, 26);

        OperatorQuarterlySheet op1Submitted = OperatorQuarterlySheet.draft(
                OP_1, Q3, completeContent("Mario", new BigDecimal("40.00"), 5), OP_1, tDraft, today);
        op1Submitted.submit(completeContent("Mario", new BigDecimal("40.00"), 5), OP_1, tOnTime, today);

        OperatorQuarterlySheet op2Draft = OperatorQuarterlySheet.draft(
                OP_2, Q3, completeContent("Anna", new BigDecimal("99.00"), 12), OP_2, tDraft, today);

        OperatorQuarterlySheet revokedSubmitted = OperatorQuarterlySheet.draft(
                REVOKED_OP, Q3, completeContent("Luca", new BigDecimal("10.00"), 3), REVOKED_OP, tDraft, today);
        revokedSubmitted.submit(completeContent("Luca", new BigDecimal("10.00"), 3), REVOKED_OP, tLate, today);

        when(sheets.findByQuarter(Q3)).thenReturn(List.of(op1Submitted, op2Draft, revokedSubmitted));
        when(sheets.findById(op2Draft.getId())).thenReturn(Optional.of(op2Draft));
        when(sheets.findById(op1Submitted.getId())).thenReturn(Optional.of(op1Submitted));
        when(sheets.findById(revokedSubmitted.getId())).thenReturn(Optional.of(revokedSubmitted));
        when(identity.findOperatorContact(OP_1)).thenReturn(Optional.of(
                new OperatorContactView(
                        OP_1, "Mario Rossi", "Interno", "op1@picus.example", "081 111",
                        true, "op1", OperatorType.INTERNO)));
        when(identity.findOperatorContact(REVOKED_OP)).thenReturn(Optional.of(
                new OperatorContactView(
                        REVOKED_OP, "Luca Verdi", "Interno", "revoked@picus.example", "081 222",
                        false, "luca.verdi", OperatorType.INTERNO)));

        BancoOperatorSheetsOverview overview = service.overviewForBanco(Q3);

        assertThat(overview.expectedOperatorCount()).isEqualTo(2);
        assertThat(overview.submittedCount()).isEqualTo(1);
        assertThat(overview.submittedCount()).isLessThanOrEqualTo(overview.expectedOperatorCount());
        assertThat(overview.lateSubmittedCount()).isZero();
        // Al 26/11 la scadenza del 3° trimestre (07/10) è passata: la bozza non inviata conta come scaduta.
        assertThat(overview.draftCount()).isZero();
        assertThat(overview.expiredCount()).isEqualTo(1);
        assertThat(overview.missingCount()).isZero();
        assertThat(overview.totalHoursWorked()).isEqualByComparingTo("50.00");
        assertThat(overview.totalEstimatedGrossCost()).isEqualByComparingTo("1250.00");
        assertThat(overview.totalBeneficiariesCount()).isEqualTo(30L);
        assertThat(overview.totalsByCategory().get(RecipientCategory.DONNE)).isEqualTo(8L);
        assertThat(overview.operatorStatuses())
                .anySatisfy(row -> {
                    assertThat(row.operatorUsername()).isEqualTo("account-disattivato");
                    assertThat(row.activeAccount()).isFalse();
                    assertThat(row.status()).isEqualTo(SectionOneDisplayStatus.SUBMITTED);
                    assertThat(row.submittedLate()).isTrue();
                });

        // La bozza di op2 non espone sheetId né ore né destinatari al Banco
        OperatorQuarterlySheetStatusRowView op2Row = overview.operatorStatuses().stream()
                .filter(r -> r.operatorAccountId().equals(OP_2))
                .findFirst().orElseThrow();
        assertThat(op2Row.status()).isEqualTo(SectionOneDisplayStatus.EXPIRED);
        assertThat(op2Row.sheetId()).isNull();
        assertThat(op2Row.hoursWorked()).isNull();
        assertThat(op2Row.totalBeneficiariesCount()).isNull();

        assertThat(service.detailForBanco(op2Draft.getId())).isEmpty();
        assertThat(service.detailForBanco(op1Submitted.getId())).isPresent()
                .get()
                .satisfies(detail -> {
                    assertThat(detail.operatorUsername()).isEqualTo("op1");
                    assertThat(detail.operatorEmail()).isEqualTo("op1@picus.example");
                    assertThat(detail.content().taxCode()).isEqualTo("RSSMRA85M01F839S");
                    // Luogo e data di nascita arrivano già calcolati: il template li formatta soltanto (#174).
                    assertThat(detail.birthData())
                            .isEqualTo(new OperatorBirthData(LocalDate.of(1985, 8, 1), "Napoli (NA)"));
                });
        assertThat(service.detailForBanco(revokedSubmitted.getId())).isPresent()
                .get()
                .satisfies(detail -> {
                    assertThat(detail.operatorUsername()).isEqualTo("account-disattivato");
                    assertThat(detail.operatorDisplayName()).isEqualTo("Luca Verdi");
                });
        // detailForBanco deve risolvere lo username tramite findOperatorContact senza caricare tutti gli operatori attivi
        verify(identity, times(1)).findActiveOperators();
    }

    @Test
    void enforcesPostSubmissionImmutabilityAndOperatorIsolation() {
        Instant tDraft = Instant.parse("2026-10-03T10:00:00Z");
        Instant tSubmitted = Instant.parse("2026-10-06T12:00:00Z");
        LocalDate today = LocalDate.of(2026, 11, 26);

        OperatorQuarterlySheet op1Submitted = OperatorQuarterlySheet.draft(
                OP_1, Q3, completeContent("Mario", new BigDecimal("40.00"), 5), OP_1, tDraft, today);
        op1Submitted.submit(completeContent("Mario", new BigDecimal("40.00"), 5), OP_1, tSubmitted, today);

        when(identity.currentUser()).thenReturn(
                new CurrentUser(OP_1, "op1", UserRole.OPERATORE_PAGATO_DAL_BANCO, null));
        when(sheets.findByOperatorAccountIdAndQuarter(OP_1, Q3)).thenReturn(Optional.of(op1Submitted));

        assertThatThrownBy(() -> service.saveDraftForCurrentOperator(
                new SaveOperatorQuarterlySheetCommand(Q3, completeContent("Mario", new BigDecimal("99.00"), 5))))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("già stata inviata");

        assertThatThrownBy(() -> service.submitForCurrentOperator(
                new SaveOperatorQuarterlySheetCommand(Q3, completeContent("Mario", new BigDecimal("99.00"), 5))))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("già stata inviata");

        SubmitOperatorQuarterlySheetResult idempotentResult = service.submitForCurrentOperator(
                new SaveOperatorQuarterlySheetCommand(Q3, completeContent("Mario", new BigDecimal("40.00"), 5)));
        assertThat(idempotentResult.newlySubmitted()).isFalse();
        verify(sheets, never()).save(any());

        when(identity.currentUser()).thenReturn(
                new CurrentUser(OP_2, "op2", UserRole.OPERATORE_PAGATO_DAL_BANCO, null));
        when(identity.currentOperator()).thenReturn(Optional.of(
                new OperatorAccountView(OP_2, "op2", "Anna Bianchi", "Interno", true, OperatorType.INTERNO)));
        when(sheets.findByOperatorAccountIdAndQuarter(OP_2, Q3)).thenReturn(Optional.empty());
        when(sheets.findByOperatorAccountIdOrderByQuarterDesc(OP_2)).thenReturn(List.of());

        OperatorQuarterlySheetView op2View = service.loadForCurrentOperator(Q3);
        assertThat(op2View.status()).isEqualTo(SectionOneDisplayStatus.EXPIRED);
        assertThat(op2View.content().firstName()).isNull();
        assertThat(op2View.content().taxCode()).isNull();
        assertThat(op2View.content().contractType()).isNull();
        assertThat(op2View.content().hourlyGrossCost()).isNull();
    }

    @ParameterizedTest
    @CsvSource({"2026-Q3, 2026-10-07T22:00:00Z", "2026-Q4, 2027-01-07T23:00:00Z"})
    void notSubmittedSheetsBecomeExpiredOnlyAfterTheDeadlineAndLateSubmissionsAreFlagged(
            String quarterCode, String expiredAt) {
        ReportingQuarter quarter = ReportingQuarter.parse(quarterCode);
        Instant afterMidnight = Instant.parse(expiredAt);
        Instant beforeMidnight = afterMidnight.minusSeconds(1);
        // Il Clock dell'app è UTC: la scadenza segue la mezzanotte italiana, sia in ora legale sia in ora solare.
        OperatorQuarterlySheetService beforeDeadline = new OperatorQuarterlySheetService(sheets, identity, BIRTH_DATA,
                Clock.fixed(beforeMidnight, ZoneOffset.UTC), 7);
        OperatorQuarterlySheetService afterDeadline = new OperatorQuarterlySheetService(sheets, identity, BIRTH_DATA,
                Clock.fixed(afterMidnight, ZoneOffset.UTC), 7);
        LocalDate deadline = quarter.submissionDeadline(7);
        OperatorQuarterlySheet op1Draft = OperatorQuarterlySheet.draft(
                OP_1, quarter, completeContent("Mario", BigDecimal.TEN, 1), OP_1, beforeMidnight, deadline);
        when(identity.currentUser()).thenReturn(new CurrentUser(BANCO_USER, "banco", UserRole.OPERATORE_BANCO, null));
        when(identity.findActiveOperators()).thenReturn(List.of(
                new OperatorAccountView(OP_1, "op1", "Mario Rossi", "Interno", true, OperatorType.INTERNO),
                new OperatorAccountView(OP_2, "op2", "Anna Bianchi", "Interno", true, OperatorType.INTERNO)));
        when(sheets.findByQuarter(quarter)).thenReturn(List.of(op1Draft));

        BancoOperatorSheetsOverview before = beforeDeadline.overviewForBanco(quarter);
        assertThat(before.draftCount()).isEqualTo(1);
        assertThat(before.missingCount()).isEqualTo(1);
        assertThat(before.expiredCount()).isZero();

        BancoOperatorSheetsOverview after = afterDeadline.overviewForBanco(quarter);
        assertThat(after.draftCount()).isZero();
        assertThat(after.missingCount()).isZero();
        assertThat(after.expiredCount()).isEqualTo(2);
        assertThat(after.operatorStatuses()).extracting(OperatorQuarterlySheetStatusRowView::status)
                .containsOnly(SectionOneDisplayStatus.EXPIRED);

        // L'invio resta possibile dopo la scadenza: la scheda torna «Inviata» e viene marcata oltre scadenza.
        op1Draft.submit(completeContent("Mario", BigDecimal.TEN, 1), OP_1, afterMidnight, deadline.plusDays(1));
        BancoOperatorSheetsOverview submitted = afterDeadline.overviewForBanco(quarter);
        assertThat(submitted.submittedCount()).isEqualTo(1);
        assertThat(submitted.lateSubmittedCount()).isEqualTo(1);
        assertThat(submitted.expiredCount()).isEqualTo(1);
    }

    @Test
    void birthDataOfAnUnchangedSheetDoNotDependOnTheDayItIsRead() {
        // Nato l'08/12/2010 (anno "10"): compie 16 anni durante il 4° trimestre 2026. Con la data di oggi come
        // riferimento, una rilettura prima del compleanno darebbe il 1910 e una dopo il 2010.
        when(identity.currentUser()).thenReturn(
                new CurrentUser(BANCO_USER, "banco", UserRole.OPERATORE_BANCO, null));
        Instant tDraft = Instant.parse("2026-11-20T10:00:00Z");
        LocalDate today = LocalDate.of(2026, 11, 20);
        OperatorSheetContent content = completeContent("Mario", BigDecimal.TEN, 1, "RSSMRA10T08F839J");
        OperatorQuarterlySheet sheet = OperatorQuarterlySheet.draft(OP_1, Q4, content, OP_1, tDraft, today);
        sheet.submit(content, OP_1, tDraft, today);
        when(sheets.findById(sheet.getId())).thenReturn(Optional.of(sheet));

        OperatorQuarterlySheetService beforeBirthday = new OperatorQuarterlySheetService(sheets, identity, BIRTH_DATA,
                Clock.fixed(Instant.parse("2026-12-07T10:00:00Z"), ZoneOffset.UTC), 7);
        OperatorQuarterlySheetService afterBirthday = new OperatorQuarterlySheetService(sheets, identity, BIRTH_DATA,
                Clock.fixed(Instant.parse("2027-02-15T10:00:00Z"), ZoneOffset.UTC), 7);

        OperatorBirthData expected = new OperatorBirthData(LocalDate.of(2010, 12, 8), "Napoli (NA)");
        assertThat(beforeBirthday.detailForBanco(sheet.getId()))
                .map(BancoOperatorSheetDetailView::birthData).contains(expected);
        assertThat(afterBirthday.detailForBanco(sheet.getId()))
                .map(BancoOperatorSheetDetailView::birthData).contains(expected);
    }

    @Test
    void aSheetSubmittedWithAWrongCheckCharacterShowsTheTaxCodeToCheckInsteadOfBirthData() {
        // Prima della #174 l'invio non controllava il carattere di controllo: una scheda di allora può avere
        // RSSMRA85M01F839K (quello giusto è S). Dal codice non si ricavano dati forse non veri.
        when(identity.currentUser()).thenReturn(
                new CurrentUser(BANCO_USER, "banco", UserRole.OPERATORE_BANCO, null));
        Instant tDraft = Instant.parse("2026-10-03T10:00:00Z");
        LocalDate today = LocalDate.of(2026, 10, 3);
        OperatorSheetContent content = completeContent("Mario", BigDecimal.TEN, 1);
        OperatorQuarterlySheet sheet = OperatorQuarterlySheet.draft(OP_1, Q3, content, OP_1, tDraft, today);
        sheet.submit(content, OP_1, tDraft, today);
        ReflectionTestUtils.setField(sheet, "taxCode", "RSSMRA85M01F839K");
        when(sheets.findById(sheet.getId())).thenReturn(Optional.of(sheet));

        assertThat(service.detailForBanco(sheet.getId()))
                .map(BancoOperatorSheetDetailView::birthData)
                .contains(OperatorBirthData.TAX_CODE_TO_CHECK);

        // Il reinvio identico della stessa scheda storica resta idempotente: la nuova regola sul carattere di
        // controllo vale solo per il passaggio da bozza a inviata. Un reinvio con dati diversi resta rifiutato.
        when(identity.currentUser()).thenReturn(
                new CurrentUser(OP_1, "op1", UserRole.OPERATORE_PAGATO_DAL_BANCO, null));
        when(sheets.findByOperatorAccountIdAndQuarter(OP_1, Q3)).thenReturn(Optional.of(sheet));
        OperatorSheetContent legacyContent = completeContent("Mario", BigDecimal.TEN, 1, "RSSMRA85M01F839K");

        assertThat(service.submitForCurrentOperator(new SaveOperatorQuarterlySheetCommand(Q3, legacyContent))
                .newlySubmitted()).isFalse();
        assertThatThrownBy(() -> service.submitForCurrentOperator(new SaveOperatorQuarterlySheetCommand(Q3,
                completeContent("Mario", new BigDecimal("12.00"), 1, "RSSMRA85M01F839K"))))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("già stata inviata");
        verify(sheets, never()).save(any());
    }

    @Test
    void currentQuarterUsesRomeDateWhenTheClockIsUtc() {
        OperatorQuarterlySheetService service = new OperatorQuarterlySheetService(sheets, identity, BIRTH_DATA,
                Clock.fixed(Instant.parse("2026-12-31T23:30:00Z"), ZoneOffset.UTC), 7);

        assertThat(service.currentQuarter()).isEqualTo(new ReportingQuarter(2027, 1));
    }
}
