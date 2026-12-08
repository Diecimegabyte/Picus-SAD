package picus.reporting.infrastructure;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.tuple;
import static org.hamcrest.Matchers.containsString;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.redirectedUrl;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.time.LocalDate;
import java.time.ZoneId;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.DefaultApplicationArguments;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;
import picus.identity.api.UserRole;
import picus.identity.domain.UserAccountRepository;
import picus.reporting.application.OperatorQuarterlySheetService;
import picus.reporting.application.SectionOneDisplayStatus;
import picus.reporting.domain.OperatorQuarterlySheet;
import picus.reporting.domain.OperatorQuarterlySheetRepository;
import picus.reporting.domain.RecipientCategory;
import picus.reporting.domain.ReportingQuarter;
import picus.reporting.domain.SectionOneReport;
import picus.reporting.domain.SectionOneReportRepository;
import picus.reporting.domain.SubmissionStatus;

/**
 * Verifica il seed demo dei trimestri precedenti ({@code picus.demo.reporting=true}), spento nei test ordinari.
 */
@ActiveProfiles("demo")
@SpringBootTest(properties = {"picus.demo.reporting=true", "spring.datasource.url=jdbc:h2:mem:demo-reporting"})
@AutoConfigureMockMvc
class DemoReportingInitializerTests {

    @Autowired DemoReportingInitializer initializer;
    @Autowired SectionOneReportRepository sectionOneReports;
    @Autowired OperatorQuarterlySheetRepository operatorSheets;
    @Autowired UserAccountRepository userAccounts;
    @Autowired MockMvc mvc;

    @Test
    void seedsPreviousThreeClosedQuartersIdempotently() {
        ReportingQuarter current = ReportingQuarter.current();
        ReportingQuarter q1 = current.previous();
        ReportingQuarter q2 = q1.previous();
        ReportingQuarter q3 = q2.previous();

        List<SectionOneReport> q3Reports = sectionOneReports.findByQuarter(q3);
        assertThat(q3Reports)
                .extracting(SectionOneReport::getOrganizationId, SectionOneReport::getStatus)
                .containsExactlyInAnyOrder(
                        tuple(DemoReportingInitializer.OPT_ALPHA_ID, SubmissionStatus.SUBMITTED),
                        tuple(DemoReportingInitializer.OPT_BETA_ID, SubmissionStatus.SUBMITTED),
                        tuple(DemoReportingInitializer.OPT_SANTA_LUCIA_ID, SubmissionStatus.SUBMITTED),
                        tuple(DemoReportingInitializer.OPT_CASALNUOVO_ID, SubmissionStatus.SUBMITTED));
        assertThat(q3Reports).allSatisfy(report -> assertThat(report.getEntries()).isNotEmpty());

        List<SectionOneReport> q2Reports = sectionOneReports.findByQuarter(q2);
        assertThat(q2Reports)
                .extracting(SectionOneReport::getOrganizationId, SectionOneReport::getStatus)
                .containsExactlyInAnyOrder(
                        tuple(DemoReportingInitializer.OPT_ALPHA_ID, SubmissionStatus.SUBMITTED),
                        tuple(DemoReportingInitializer.OPT_BETA_ID, SubmissionStatus.SUBMITTED),
                        tuple(DemoReportingInitializer.OPT_SANTA_LUCIA_ID, SubmissionStatus.SUBMITTED),
                        tuple(DemoReportingInitializer.OPT_POZZUOLI_ID, SubmissionStatus.SUBMITTED));

        List<SectionOneReport> q1Reports = sectionOneReports.findByQuarter(q1);
        assertThat(q1Reports)
                .extracting(SectionOneReport::getOrganizationId, SectionOneReport::getStatus)
                .containsExactlyInAnyOrder(
                        tuple(DemoReportingInitializer.OPT_ALPHA_ID, SubmissionStatus.SUBMITTED),
                        tuple(DemoReportingInitializer.OPT_SANTA_LUCIA_ID, SubmissionStatus.SUBMITTED),
                        tuple(DemoReportingInitializer.OPT_BETA_ID, SubmissionStatus.DRAFT));

        assertThat(sectionOneReports.findByQuarter(current)).isEmpty();

        UUID operatorId = userAccounts.findByUsernameOrEmail("operatore-pagato-dal-banco")
                .orElseThrow()
                .getId();

        OperatorQuarterlySheet q3Sheet = operatorSheets.findByOperatorAccountIdAndQuarter(operatorId, q3).orElseThrow();
        assertThat(q3Sheet.getStatus()).isEqualTo(SubmissionStatus.SUBMITTED);
        assertThat(q3Sheet.isSubmittedLate(7)).isFalse();

        OperatorQuarterlySheet q2Sheet = operatorSheets.findByOperatorAccountIdAndQuarter(operatorId, q2).orElseThrow();
        assertThat(q2Sheet.getStatus()).isEqualTo(SubmissionStatus.SUBMITTED);
        assertThat(q2Sheet.isSubmittedLate(7)).isTrue();

        OperatorQuarterlySheet q1Sheet = operatorSheets.findByOperatorAccountIdAndQuarter(operatorId, q1).orElseThrow();
        assertThat(q1Sheet.getStatus()).isEqualTo(SubmissionStatus.DRAFT);

        assertThat(operatorSheets.findByOperatorAccountIdAndQuarter(operatorId, current)).isEmpty();

        var q1Snapshot = q1Reports.stream()
                .map(r -> tuple(r.getId(), r.getStatus(), r.getUpdatedAt()))
                .toList();
        var sheetsSnapshot = operatorSheets.findByOperatorAccountIdOrderByQuarterDesc(operatorId).stream()
                .map(s -> tuple(s.getId(), s.getQuarter(), s.getStatus(), s.getUpdatedAt()))
                .toList();

        // Riesecuzione idempotente: nessuna duplicazione né sovrascrittura.
        initializer.run(new DefaultApplicationArguments());

        assertThat(sectionOneReports.findByQuarter(q3)).hasSize(4);
        assertThat(sectionOneReports.findByQuarter(q2)).hasSize(4);
        assertThat(sectionOneReports.findByQuarter(q1))
                .extracting(SectionOneReport::getId, SectionOneReport::getStatus, SectionOneReport::getUpdatedAt)
                .containsExactlyInAnyOrderElementsOf(q1Snapshot);
        assertThat(operatorSheets.findByOperatorAccountIdOrderByQuarterDesc(operatorId))
                .extracting(
                        OperatorQuarterlySheet::getId,
                        OperatorQuarterlySheet::getQuarter,
                        OperatorQuarterlySheet::getStatus,
                        OperatorQuarterlySheet::getUpdatedAt)
                .containsExactlyElementsOf(sheetsSnapshot);
    }

    @Test
    void seededPreviousQuartersRenderAcrossAllReportingViewsAndCsvExports() throws Exception {
        ReportingQuarter current = ReportingQuarter.current();
        ReportingQuarter q1 = current.previous();
        ReportingQuarter q2 = q1.previous();
        ReportingQuarter q3 = q2.previous();
        boolean q1DeadlinePassed = LocalDate.now(ZoneId.of("Europe/Rome"))
                .isAfter(q1.submissionDeadline(OperatorQuarterlySheetService.DEFAULT_SUBMISSION_GRACE_DAYS));
        String expectedDraftLabel = SectionOneDisplayStatus.of(SubmissionStatus.DRAFT, q1DeadlinePassed).getLabel();
        String expectedMissingLabel = SectionOneDisplayStatus.of(null, q1DeadlinePassed).getLabel();

        mvc.perform(get("/opt/reporting/section-one")
                        .param("quarter", q1.code())
                        .with(user("operatore-opt").roles(UserRole.OPERATORE_OPT.name())))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Inviata")));

        mvc.perform(get("/opt/reporting/section-one")
                        .param("quarter", q1.code())
                        .with(user("operatore-opt-2").roles(UserRole.OPERATORE_OPT.name())))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString(expectedDraftLabel)))
                .andExpect(content().string(containsString("Salva bozza")));

        mvc.perform(get("/operatore/reporting/sheet")
                        .param("quarter", q1.code())
                        .with(user("operatore-pagato-dal-banco").roles(UserRole.OPERATORE_PAGATO_DAL_BANCO.name())))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString(expectedDraftLabel)))
                .andExpect(content().string(containsString("Giulia")))
                .andExpect(content().string(containsString(q2.label())))
                .andExpect(content().string(containsString(q3.label())));

        mvc.perform(get("/banco/reporting/section-one")
                        .param("quarter", q1.code())
                        .with(user("operatore-banco").roles(UserRole.OPERATORE_BANCO.name())))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("OPT Alpha")))
                .andExpect(content().string(containsString("OPT Beta")))
                .andExpect(content().string(containsString("Inviata")))
                .andExpect(content().string(containsString(expectedDraftLabel)))
                .andExpect(content().string(containsString(expectedMissingLabel)));

        mvc.perform(get("/banco/reporting/sheets")
                        .param("quarter", q1.code())
                        .with(user("operatore-banco").roles(UserRole.OPERATORE_BANCO.name())))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString(expectedDraftLabel)))
                .andExpect(content().string(containsString("Prepara il sollecito (1)")));

        mvc.perform(get("/banco/reporting/sheets")
                        .param("quarter", q2.code())
                        .with(user("operatore-banco").roles(UserRole.OPERATORE_BANCO.name())))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("operatore-pagato-dal-banco")))
                .andExpect(content().string(containsString("124.50")))
                .andExpect(content().string(containsString("Oltre scadenza")));

        mvc.perform(get("/banco/reporting/sheets")
                        .param("quarter", q3.code())
                        .with(user("operatore-banco").roles(UserRole.OPERATORE_BANCO.name())))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("operatore-pagato-dal-banco")))
                .andExpect(content().string(containsString("110.00")))
                .andExpect(content().string(containsString("non c'è nessuno da sollecitare")));

        mvc.perform(get("/banco/reporting/summary")
                        .param("quarter", q3.code())
                        .with(user("operatore-banco").roles(UserRole.OPERATORE_BANCO.name())))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Esposito")))
                .andExpect(content().string(containsString("OPT Alpha")))
                .andExpect(content().string(containsString("OPT Beta")));

        mvc.perform(get("/banco/reporting/summary/export/operatori.csv")
                        .param("quarter", q3.code())
                        .with(user("operatore-banco").roles(UserRole.OPERATORE_BANCO.name())))
                .andExpect(status().isOk())
                .andExpect(content().contentTypeCompatibleWith("text/csv"))
                .andExpect(content().string(containsString("Esposito")));

        mvc.perform(get("/banco/reporting/summary/export/opt.csv")
                        .param("quarter", q3.code())
                        .with(user("operatore-banco").roles(UserRole.OPERATORE_BANCO.name())))
                .andExpect(status().isOk())
                .andExpect(content().contentTypeCompatibleWith("text/csv"))
                .andExpect(content().string(containsString("OPT Alpha")));

        mvc.perform(get("/banco/reporting/summary/export/sezione-1.csv")
                        .param("quarter", q3.code())
                        .with(user("operatore-banco").roles(UserRole.OPERATORE_BANCO.name())))
                .andExpect(status().isOk())
                .andExpect(content().contentTypeCompatibleWith("text/csv"))
                .andExpect(content().string(containsString("Accoglienza e ascolto")));
    }

    @Test
    @Transactional
    void seededQ1OperatorDraftSubmitsWithoutChangesAndMatchesS3CsvScript() throws Exception {
        ReportingQuarter q1 = ReportingQuarter.current().previous();
        UUID operatorId = userAccounts.findByUsernameOrEmail("operatore-pagato-dal-banco")
                .orElseThrow()
                .getId();
        OperatorQuarterlySheet q1Draft = operatorSheets.findByOperatorAccountIdAndQuarter(operatorId, q1).orElseThrow();
        var content = q1Draft.toContent();

        var submitRequest = post("/operatore/reporting/sheet/submit")
                .with(user("operatore-pagato-dal-banco").roles(UserRole.OPERATORE_PAGATO_DAL_BANCO.name()))
                .with(csrf())
                .param("quarter", q1.code())
                .param("firstName", content.firstName())
                .param("lastName", content.lastName())
                .param("birthPlace", content.birthPlace())
                .param("birthDate", content.birthDate().toString())
                .param("taxCode", content.taxCode())
                .param("operatorType", content.operatorType().name())
                .param("contractType", content.contractType().name())
                .param("contractLevel", content.contractLevel().name())
                .param("hourlyGrossCost", content.hourlyGrossCost().toPlainString())
                .param("hoursWorked", content.hoursWorked().toPlainString())
                .param("assistedHouseholdsCount", Integer.toString(content.assistedHouseholdsCount()))
                .param("totalBeneficiariesCount", Integer.toString(content.totalBeneficiariesCount()))
                .param("directAccessCount", Integer.toString(content.directAccessCount()))
                .param("serviceNetworkNotes", content.serviceNetworkNotes())
                .param("signatureAccepted", "true")
                .param("signatureName", "Giulia Esposito");
        for (RecipientCategory category : RecipientCategory.values()) {
            Integer val = content.categoryCounts().get(category);
            if (val != null) {
                submitRequest.param("count_" + category.name(), Integer.toString(val));
            }
        }
        content.networkNodes().forEach(node -> submitRequest.param("networkNodes", node.name()));

        mvc.perform(submitRequest)
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/operatore/reporting/sheet?quarter=" + q1.code()));

        assertThat(operatorSheets.findByOperatorAccountIdAndQuarter(operatorId, q1))
                .get()
                .satisfies(sheet -> assertThat(sheet.isSubmitted()).isTrue());

        mvc.perform(get("/banco/reporting/summary/export/operatori.csv")
                        .param("quarter", q1.code())
                        .with(user("operatore-banco").roles(UserRole.OPERATORE_BANCO.name())))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString(
                        "Esposito;Giulia;Operatore interno pagato dal Banco;Contratto Co.Co.Co.;Livello D1;"
                                + "24,50;96,00;2352,00;11;19;4;10;9;5;4;8;2;0;0;0;0;6;0")))
                .andExpect(content().string(containsString(
                        "TOTALE;;;;;;96,00;2352,00;11;19;4;10;9;5;4;8;2;0;0;0;0;6;0")));
    }
}