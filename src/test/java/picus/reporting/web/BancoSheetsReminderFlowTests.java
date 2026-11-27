package picus.reporting.web;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.not;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.flash;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.model;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.redirectedUrl;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.RequestPostProcessor;
import org.springframework.transaction.annotation.Transactional;
import picus.communications.application.CommunicationService;
import picus.communications.application.CommunicationSummaryView;
import picus.identity.api.UserRole;
import picus.identity.domain.Role;
import picus.identity.domain.UserAccount;
import picus.identity.domain.UserAccountRepository;
import picus.reporting.domain.ReportingQuarter;

/**
 * Dashboard delle schede e sollecito a chi non ha inviato (US-18 AC 1 e AC 2).
 *
 * <p>Il sollecito passa dal form di invio delle comunicazioni già compilato: la dashboard costruisce solo il link
 * (ADR-011 OQ-13) e il Banco invia con la scelta «operatori scelti uno per uno».
 */
@SpringBootTest(properties = "spring.datasource.url=jdbc:h2:mem:reporting-reminder-flow")
@AutoConfigureMockMvc
@Transactional
class BancoSheetsReminderFlowTests {

    @Autowired MockMvc mvc;
    @Autowired UserAccountRepository userAccounts;
    @Autowired PasswordEncoder passwordEncoder;
    @Autowired CommunicationService communications;

    private final String quarter = ReportingQuarter.current().previous().code();
    private UUID submitter;
    private UUID late;

    @BeforeEach
    void twoPaidOperators() {
        submitter = userAccounts.findByUsernameOrEmail("operatore-pagato-dal-banco").orElseThrow().getId();
        late = userAccounts.save(new UserAccount("operatore-ritardatario", "ritardatario@picus.example",
                passwordEncoder.encode("picus-demo"), Role.OPERATORE_PAGATO_DAL_BANCO, null, false)).getId();
    }

    private static RequestPostProcessor banco() {
        return user("operatore-banco").roles(UserRole.OPERATORE_BANCO.name());
    }

    private void submitSheetOfFirstOperator() throws Exception {
        mvc.perform(post("/operatore/reporting/sheet/submit")
                        .with(user("operatore-pagato-dal-banco").roles(UserRole.OPERATORE_PAGATO_DAL_BANCO.name()))
                        .with(csrf())
                        .param("quarter", quarter)
                        .param("firstName", "Mario").param("lastName", "Rossi")
                        .param("birthPlace", "Napoli").param("birthDate", "1985-08-01")
                        .param("taxCode", "RSSMRA85M01F839K")
                        .param("operatorType", "ESTERNO_TERRITORIO")
                        .param("contractType", "Collaborazione coordinata e continuativa (Co.co.co.)")
                        .param("contractLevel", "Area sociale / Livello D1")
                        .param("hourlyGrossCost", "25.00").param("hoursWorked", "40.00")
                        .param("assistedHouseholdsCount", "8").param("totalBeneficiariesCount", "12")
                        .param("directAccessCount", "5")
                        .param("count_DONNE", "7").param("count_UOMINI", "5").param("count_STRANIERI", "4")
                        .param("count_SENZA_DIMORA", "2").param("count_ACCOMPAGNATI_AI_SERVIZI", "6")
                        .param("networkNodes", "SERVIZI_SOCIALI_COMUNALI")
                        .param("serviceNetworkNotes", "Raccordo con servizi sociali.")
                        .param("signatureAccepted", "true").param("signatureName", "Mario Rossi"))
                .andExpect(status().is3xxRedirection());
    }

    @Test
    void withNoSheetsEveryActiveOperatorIsToRemind() throws Exception {
        mvc.perform(get("/banco/reporting/sheets").param("quarter", quarter).with(banco()))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Prepara il sollecito (2)")))
                .andExpect(content().string(containsString("audience=OPERATORI_SCELTI")))
                .andExpect(content().string(containsString("category=QUARTERLY_REPORT_REMINDER")))
                .andExpect(content().string(containsString("selectedIds=" + submitter)))
                .andExpect(content().string(containsString("selectedIds=" + late)));
    }

    @Test
    void theReminderGoesOnlyToWhoHasNotSubmitted() throws Exception {
        submitSheetOfFirstOperator();

        // AC 1: stato per operatore e filtro.
        mvc.perform(get("/banco/reporting/sheets").param("quarter", quarter).with(banco()))
                .andExpect(content().string(containsString("Prepara il sollecito (1)")))
                .andExpect(content().string(containsString("selectedIds=" + late)))
                .andExpect(content().string(not(containsString("selectedIds=" + submitter))));
        mvc.perform(get("/banco/reporting/sheets").param("quarter", quarter).param("stato", "DA_SOLLECITARE").with(banco()))
                .andExpect(content().string(containsString("operatore-ritardatario")))
                .andExpect(content().string(not(containsString("<small>operatore-pagato-dal-banco</small>"))))
                .andExpect(content().string(containsString("Azzera filtro")));
        mvc.perform(get("/banco/reporting/sheets").param("quarter", quarter).param("stato", "SUBMITTED").with(banco()))
                .andExpect(content().string(containsString("<small>operatore-pagato-dal-banco</small>")))
                .andExpect(content().string(not(containsString("operatore-ritardatario"))));
        mvc.perform(get("/banco/reporting/sheets").param("quarter", quarter).param("stato", "DRAFT").with(banco()))
                .andExpect(content().string(containsString("Nessun operatore con questo stato.")));

        // Il link apre il form già compilato: il Banco lo rilegge.
        String title = "Sollecito: scheda trimestrale del " + ReportingQuarter.parse(quarter).label();
        mvc.perform(get("/banco/communications").with(banco())
                        .param("audience", "OPERATORI_SCELTI")
                        .param("category", "QUARTERLY_REPORT_REMINDER")
                        .param("title", title)
                        .param("content", "Testo del sollecito.")
                        .param("selectedIds", late.toString()))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("value=\"Sollecito: scheda trimestrale del ")))
                .andExpect(content().string(containsString("Riceveranno la comunicazione 1 destinatario su 2.")));

        // AC 2: inviato, arriva solo a chi non ha consegnato, nel canale delle comunicazioni.
        mvc.perform(post("/banco/communications").with(banco()).with(csrf())
                        .param("title", title)
                        .param("content", "Testo del sollecito.")
                        .param("category", "QUARTERLY_REPORT_REMINDER")
                        .param("audience", "OPERATORI_SCELTI")
                        .param("selectedIds", late.toString()))
                .andExpect(redirectedUrl("/banco/communications"))
                .andExpect(flash().attribute("success", containsString(title)));

        assertThat(titles(communications.listForOperator(late))).contains(title);
        assertThat(titles(communications.listForOperator(submitter))).doesNotContain(title);
        mvc.perform(get("/banco/communications").with(banco()))
                .andExpect(content().string(containsString("1 operatore scelto")));
    }

    @Test
    void whenEveryoneSubmittedThereIsNobodyToRemind() throws Exception {
        userAccounts.findById(late).orElseThrow().revoke("amministratore-account", java.time.Instant.now());
        submitSheetOfFirstOperator();

        mvc.perform(get("/banco/reporting/sheets").param("quarter", quarter).with(banco()))
                .andExpect(content().string(containsString("nessuno da sollecitare")))
                .andExpect(content().string(not(containsString("Prepara il sollecito"))));
    }

    @Test
    void choosingOperatorsWithoutTickingAnyoneIsRefused() throws Exception {
        mvc.perform(post("/banco/communications").with(banco()).with(csrf())
                        .param("title", "Senza destinatari")
                        .param("content", "Testo")
                        .param("category", "QUARTERLY_REPORT_REMINDER")
                        .param("audience", "OPERATORI_SCELTI"))
                .andExpect(status().isOk())
                .andExpect(model().attributeHasFieldErrors("form", "selectedIds"))
                .andExpect(content().string(containsString("Spunta almeno un operatore")));

        assertThat(titles(communications.listAllForBanco())).doesNotContain("Senza destinatari");
    }

    @Test
    void anUnknownStatusFilterIsABadRequest() throws Exception {
        mvc.perform(get("/banco/reporting/sheets").param("stato", "BOH").with(banco()))
                .andExpect(status().isBadRequest());
    }

    private static List<String> titles(List<CommunicationSummaryView> list) {
        return list.stream().map(CommunicationSummaryView::title).toList();
    }
}
