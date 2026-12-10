package picus.reporting.web;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.not;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.model;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.view;

import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.HttpHeaders;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.test.web.servlet.request.RequestPostProcessor;
import org.springframework.transaction.annotation.Transactional;
import picus.catalog.api.CatalogQueryService;
import picus.identity.api.UserRole;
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

@SpringBootTest(properties = "spring.datasource.url=jdbc:h2:mem:reporting-summary-flow")
@AutoConfigureMockMvc
@Transactional
class QuarterlySummaryFlowTests {

    private static final String QUARTER = "2026-Q4";
    private static final ReportingQuarter Q4 = ReportingQuarter.parse(QUARTER);
    private static final String BOM = "﻿";
    private static final Instant NOW = Instant.parse("2026-11-26T10:00:00Z");
    private static final LocalDate TODAY = LocalDate.of(2026, 11, 26);

    @Autowired
    private MockMvc mvc;

    @Autowired
    private CatalogQueryService catalog;

    @Autowired
    private OperatorQuarterlySheetRepository sheets;

    @Autowired
    private SectionOneReportRepository sectionOneReports;

    private RequestPostProcessor banco() {
        return user("operatore-banco").roles(UserRole.OPERATORE_BANCO.name());
    }

    private RequestPostProcessor optAlpha() {
        return user("operatore-opt").roles(UserRole.OPERATORE_OPT.name());
    }

    private RequestPostProcessor operator() {
        return user("operatore-pagato-dal-banco").roles(UserRole.OPERATORE_PAGATO_DAL_BANCO.name());
    }

    private RequestPostProcessor admin() {
        return user("amministratore-account").roles(UserRole.AMMINISTRATORE_ACCOUNT.name());
    }

    @Test
    void bancoSeesSummaryPage() throws Exception {
        mvc.perform(get("/banco/reporting/summary").param("quarter", QUARTER).with(banco()))
                .andExpect(status().isOk())
                .andExpect(view().name("reporting/banco-quarterly-summary"))
                .andExpect(model().attributeExists("summary"))
                // #174: i conteggi esatti sotto soglia sono provvisori e il rischio va detto accanto ai download.
                .andExpect(content().string(containsString("id=\"conteggi-piccoli-privacy\"")))
                .andExpect(content().string(containsString("scelta provvisoria per la demo")));
    }

    @Test
    void otherRolesAreForbidden() throws Exception {
        for (RequestPostProcessor role : List.of(optAlpha(), operator(), admin())) {
            mvc.perform(get("/banco/reporting/summary").with(role)).andExpect(status().isForbidden());
            mvc.perform(get("/banco/reporting/summary/export/opt.csv").with(role)).andExpect(status().isForbidden());
        }
    }

    @Test
    void malformedQuarterIsBadRequest() throws Exception {
        mvc.perform(get("/banco/reporting/summary").param("quarter", "2026-Q9").with(banco()))
                .andExpect(status().isBadRequest());
        mvc.perform(get("/banco/reporting/summary/export/opt.csv").param("quarter", "2026-Q9").with(banco()))
                .andExpect(status().isBadRequest());
    }

    @Test
    void yearAndQuarterPickerSelectsTheQuarterAndRejectsInvalidValues() throws Exception {
        mvc.perform(get("/banco/reporting/summary").param("anno", "2026").param("trimestre", "3").with(banco()))
                .andExpect(status().isOk())
                .andExpect(model().attribute("selectedQuarter", "2026-Q3"))
                .andExpect(content().string(containsString("name=\"anno\"")))
                .andExpect(content().string(containsString("name=\"trimestre\"")))
                .andExpect(content().string(containsString("export/operatori.csv?quarter=2026-Q3")));
        mvc.perform(get("/banco/reporting/summary").param("anno", "2026").param("trimestre", "5").with(banco()))
                .andExpect(status().isBadRequest());
        mvc.perform(get("/banco/reporting/summary").param("anno", "abc").param("trimestre", "1").with(banco()))
                .andExpect(status().isBadRequest());
    }

    @Test
    void futureQuarterIsEmptyNotError() throws Exception {
        mvc.perform(get("/banco/reporting/summary").param("quarter", "2099-Q4").with(banco()))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Nessuna consegna inviata per il trimestre.")));
    }

    @Test
    void downloadsEachSectionAsCsv() throws Exception {
        for (String slug : List.of("operatori", "opt", "sezione-1")) {
            MvcResult result = mvc.perform(get("/banco/reporting/summary/export/" + slug + ".csv")
                            .param("quarter", QUARTER)
                            .with(banco()))
                    .andExpect(status().isOk())
                    .andExpect(header().string(HttpHeaders.CONTENT_TYPE, "text/csv;charset=UTF-8"))
                    .andExpect(header().string(HttpHeaders.CONTENT_DISPOSITION,
                            containsString("picus-" + slug + "-2026-Q4.csv")))
                    .andReturn();
            assertThat(result.getResponse().getContentAsString(StandardCharsets.UTF_8)).startsWith(BOM);
        }
    }

    @Test
    void unknownSectionIsNotFound() throws Exception {
        mvc.perform(get("/banco/reporting/summary/export/xyz.csv").with(banco()))
                .andExpect(status().isNotFound());
    }

    @Test
    void draftsNeverAppearInPageOrCsv() throws Exception {
        UUID measureId = catalog.activeMeasures().get(0).id();
        UUID actor = UUID.randomUUID();

        // Controllo: una scheda e una Sezione 1 inviate devono comparire.
        OperatorSheetContent submittedContent = operatorContent("Rossi");
        OperatorQuarterlySheet submitted = OperatorQuarterlySheet.draft(
                UUID.randomUUID(), Q4, submittedContent, actor, NOW, TODAY);
        submitted.submit(submittedContent, actor, NOW, TODAY);
        sheets.save(submitted);

        Map<MeasureCategoryKey, Integer> submittedCounts =
                Map.of(new MeasureCategoryKey(measureId, RecipientCategory.DONNE), 4711);
        SectionOneReport submittedReport = SectionOneReport.draft(UUID.randomUUID(), Q4, submittedCounts, actor, NOW);
        submittedReport.submit(submittedCounts, actor, NOW);
        sectionOneReports.save(submittedReport);

        // Bozze: nome e conteggio distinti, da non vedere mai.
        OperatorSheetContent draftContent = operatorContent("Bozzetti");
        sheets.save(OperatorQuarterlySheet.draft(UUID.randomUUID(), Q4, draftContent, actor, NOW, TODAY));
        Map<MeasureCategoryKey, Integer> draftCounts =
                Map.of(new MeasureCategoryKey(measureId, RecipientCategory.ETA_OVER_65), 9137);
        sectionOneReports.save(SectionOneReport.draft(UUID.randomUUID(), Q4, draftCounts, actor, NOW));

        String page = mvc.perform(get("/banco/reporting/summary").param("quarter", QUARTER).with(banco()))
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString(StandardCharsets.UTF_8);
        // Positivi: i valori inviati compaiono in pagina e nei CSV pertinenti (altrimenti i negativi sarebbero vuoti).
        assertThat(page).contains("Rossi").contains("4711").doesNotContain("Bozzetti").doesNotContain("9137");

        String operatori = csv("operatori");
        assertThat(operatori)
                .contains("Rossi")
                .contains("Cittadini paesi terzi")
                .contains("Nuclei accompagnati ai servizi pubblici")
                .doesNotContain("Bozzetti");
        assertThat(csv("opt")).contains("4711").doesNotContain("9137");
        assertThat(csv("sezione-1")).contains("Donne;4711\r\n").doesNotContain("9137");
    }

    @Test
    void operatorPersonalDataNeverAppearInPageOrCsv() throws Exception {
        UUID actor = UUID.randomUUID();
        OperatorSheetContent content = operatorContent("Rossi");
        OperatorQuarterlySheet submitted = OperatorQuarterlySheet.draft(
                UUID.randomUUID(), Q4, content, actor, NOW, TODAY);
        submitted.submit(content, actor, NOW, TODAY);
        sheets.save(submitted);

        String page = mvc.perform(get("/banco/reporting/summary").param("quarter", QUARTER).with(banco()))
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString(StandardCharsets.UTF_8);
        // Controllo positivo: il cognome compare, altrimenti i negativi sarebbero vuoti.
        assertThat(page).contains("Rossi");
        for (String personal : List.of("RSSMRA85M01F839S", "Napoli", "1985-08-01", "01/08/1985")) {
            assertThat(page).doesNotContain(personal);
            for (String slug : List.of("operatori", "opt", "sezione-1")) {
                assertThat(csv(slug)).doesNotContain(personal);
            }
        }
        // #174: codice fiscale e dati di nascita restano fuori dal CSV finché OQ-06 non conferma il tracciato
        // del portale ministeriale.
        assertThat(csv("operatori")).contains("Rossi");
    }

    private String csv(String slug) throws Exception {
        return mvc.perform(get("/banco/reporting/summary/export/" + slug + ".csv")
                        .param("quarter", QUARTER)
                        .with(banco()))
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString(StandardCharsets.UTF_8);
    }

    private static OperatorSheetContent operatorContent(String lastName) {
        return new OperatorSheetContent(
                "Mario",
                lastName,
                "RSSMRA85M01F839S",
                OperatorEmploymentType.INTERNO,
                OperatorContractType.FULL_TIME_INDETERMINATO,
                OperatorContractLevel.D1,
                new BigDecimal("20.00"),
                new BigDecimal("10.00"),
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
                "Mario " + lastName);
    }
}
