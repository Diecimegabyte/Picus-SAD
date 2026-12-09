package picus.reporting.infrastructure;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneId;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.boot.DefaultApplicationArguments;
import org.springframework.boot.test.context.runner.ApplicationContextRunner;
import org.springframework.security.authentication.AuthenticationCredentialsNotFoundException;
import picus.catalog.api.CatalogQueryService;
import picus.catalog.api.MeasureView;
import picus.identity.api.IdentityQueryService;
import picus.identity.api.OperatorAccountView;
import picus.identity.api.OperatorType;
import picus.organizations.api.OrganizationQueryService;
import picus.reporting.domain.OperatorQuarterlySheet;
import picus.reporting.domain.OperatorQuarterlySheetRepository;
import picus.reporting.domain.SectionOneReport;
import picus.reporting.domain.SectionOneReportRepository;

class DemoReportingInitializerUnitTests {

    private final ApplicationContextRunner contextRunner = new ApplicationContextRunner()
            .withBean(SectionOneReportRepository.class, () -> mock(SectionOneReportRepository.class))
            .withBean(OperatorQuarterlySheetRepository.class, () -> mock(OperatorQuarterlySheetRepository.class))
            .withBean(CatalogQueryService.class, () -> mock(CatalogQueryService.class))
            .withBean(OrganizationQueryService.class, () -> mock(OrganizationQueryService.class))
            .withBean(IdentityQueryService.class, () -> mock(IdentityQueryService.class))
            .withUserConfiguration(DemoReportingInitializer.class);

    @Test
    void disabledByDefaultAndWhenFlagIsFalse() {
        contextRunner.run(ctx -> assertThat(ctx).doesNotHaveBean(DemoReportingInitializer.class));
        contextRunner.withPropertyValues("picus.demo.reporting=true")
                .run(ctx -> assertThat(ctx).doesNotHaveBean(DemoReportingInitializer.class));
        contextRunner.withPropertyValues("spring.profiles.active=demo", "picus.demo.reporting=false")
                .run(ctx -> assertThat(ctx).doesNotHaveBean(DemoReportingInitializer.class));
        contextRunner.withPropertyValues("spring.profiles.active=demo", "picus.demo.reporting=true")
                .run(ctx -> assertThat(ctx).hasSingleBean(DemoReportingInitializer.class));
    }

    @Test
    void skipsGracefullyWhenCatalogOrganizationsOrOperatorAreMissing() {
        SectionOneReportRepository sectionOneReports = mock(SectionOneReportRepository.class);
        OperatorQuarterlySheetRepository operatorSheets = mock(OperatorQuarterlySheetRepository.class);
        CatalogQueryService catalog = mock(CatalogQueryService.class);
        OrganizationQueryService organizations = mock(OrganizationQueryService.class);
        IdentityQueryService identity = mock(IdentityQueryService.class);

        when(catalog.activeMeasures()).thenReturn(List.of());
        when(identity.findActiveOperators()).thenReturn(List.of());

        DemoReportingInitializer initializer = new DemoReportingInitializer(
                sectionOneReports, operatorSheets, catalog, organizations, identity,
                Clock.fixed(Instant.parse("2026-11-15T10:00:00Z"), ZoneId.of("Europe/Rome")));

        initializer.run(new DefaultApplicationArguments());

        verify(sectionOneReports, never()).save(any());
        verify(operatorSheets, never()).save(any());
    }

    @Test
    void clampsTimestampsToNowWhenRunOnFirstDayOfQuarterAndUsesFallbackActor() {
        SectionOneReportRepository sectionOneReports = mock(SectionOneReportRepository.class);
        OperatorQuarterlySheetRepository operatorSheets = mock(OperatorQuarterlySheetRepository.class);
        CatalogQueryService catalog = mock(CatalogQueryService.class);
        OrganizationQueryService organizations = mock(OrganizationQueryService.class);
        IdentityQueryService identity = mock(IdentityQueryService.class);

        UUID accoglienzaId = UUID.randomUUID();
        UUID sostegnoId = UUID.randomUUID();
        UUID operatorId = UUID.randomUUID();

        when(catalog.activeMeasures()).thenReturn(List.of(
                new MeasureView(accoglienzaId, "Accoglienza e ascolto", "Standard"),
                new MeasureView(sostegnoId, "Sostegno scolastico", "Standard")));
        when(organizations.exists(DemoReportingInitializer.OPT_ALPHA_ID)).thenReturn(true);
        when(organizations.exists(DemoReportingInitializer.OPT_BETA_ID)).thenReturn(true);
        when(organizations.exists(DemoReportingInitializer.OPT_SANTA_LUCIA_ID)).thenReturn(false);
        when(organizations.exists(DemoReportingInitializer.OPT_CASALNUOVO_ID)).thenReturn(false);
        when(organizations.exists(DemoReportingInitializer.OPT_POZZUOLI_ID)).thenReturn(false);
        when(sectionOneReports.findByOrganizationIdAndQuarter(any(), any())).thenReturn(Optional.empty());

        when(identity.currentUser()).thenThrow(new AuthenticationCredentialsNotFoundException("nessun utente"));
        when(identity.findActiveOperators()).thenReturn(List.of(
                new OperatorAccountView(
                        operatorId, "operatore-pagato-dal-banco", "Giulia Esposito",
                        "Interno", true, OperatorType.INTERNO)));
        when(operatorSheets.findByOperatorAccountIdAndQuarter(any(), any())).thenReturn(Optional.empty());

        // Primo giorno di 2026-Q4 (q1 = 2026-Q3 chiuso il 2026-09-30): +2/+3 giorni cadrebbe nel futuro senza clamp.
        Instant now = Instant.parse("2026-10-01T08:00:00Z");
        Clock fixedClock = Clock.fixed(now, ZoneId.of("Europe/Rome"));

        DemoReportingInitializer initializer = new DemoReportingInitializer(
                sectionOneReports, operatorSheets, catalog, organizations, identity, fixedClock);

        initializer.run(new DefaultApplicationArguments());

        ArgumentCaptor<SectionOneReport> reportCaptor = ArgumentCaptor.forClass(SectionOneReport.class);
        verify(sectionOneReports, org.mockito.Mockito.atLeastOnce()).save(reportCaptor.capture());
        assertThat(reportCaptor.getAllValues()).allSatisfy(report -> {
            assertThat(report.getUpdatedAt()).isBeforeOrEqualTo(now);
            if (report.getSubmittedAt() != null) {
                assertThat(report.getSubmittedAt()).isBeforeOrEqualTo(now);
            }
        });

        ArgumentCaptor<OperatorQuarterlySheet> sheetCaptor = ArgumentCaptor.forClass(OperatorQuarterlySheet.class);
        verify(operatorSheets, org.mockito.Mockito.times(3)).save(sheetCaptor.capture());
        assertThat(sheetCaptor.getAllValues()).allSatisfy(sheet -> {
            assertThat(sheet.getUpdatedAt()).isBeforeOrEqualTo(now);
            if (sheet.getSubmittedAt() != null) {
                assertThat(sheet.getSubmittedAt()).isBeforeOrEqualTo(now);
            }
        });
    }
}