package picus.reporting.web;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.containsString;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.nio.charset.StandardCharsets;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.RequestPostProcessor;
import org.springframework.transaction.annotation.Transactional;
import picus.identity.api.UserRole;
import picus.identity.domain.Role;
import picus.identity.domain.UserAccount;
import picus.identity.domain.UserAccountRepository;
import picus.reporting.domain.ReportingQuarter;

/** CSV dello stato delle consegne delle schede con trimestre e filtro della pagina (US-33). */
@SpringBootTest(properties = "spring.datasource.url=jdbc:h2:mem:us33-schede")
@AutoConfigureMockMvc
@Transactional
class OperatorSheetStatusCsvFlowTests {

    private static final String HEADER = "﻿Operatore;Username;Tipologia;Account attivo;Stato;Oltre scadenza;Ore;"
            + "Destinatari;Ultimo salvataggio;Data invio\r\n";

    @Autowired MockMvc mvc;
    @Autowired UserAccountRepository userAccounts;
    @Autowired PasswordEncoder passwordEncoder;

    private final String quarter = ReportingQuarter.current().previous().code();

    private static RequestPostProcessor banco() {
        return user("operatore-banco").roles(UserRole.OPERATORE_BANCO.name());
    }

    private static RequestPostProcessor paid(String username) {
        return user(username).roles(UserRole.OPERATORE_PAGATO_DAL_BANCO.name());
    }

    /** Un operatore invia la scheda (40 ore), un altro salva solo una bozza (33,50 ore). */
    @BeforeEach
    void oneSubmittedOneDraft() throws Exception {
        userAccounts.save(new UserAccount("operatore-in-bozza", "bozza@picus.example",
                passwordEncoder.encode("picus-demo"), Role.OPERATORE_PAGATO_DAL_BANCO, null, false));
        mvc.perform(post("/operatore/reporting/sheet/submit").with(paid("operatore-pagato-dal-banco")).with(csrf())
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
                        .param("count_DONNE", "7").param("count_UOMINI", "5")
                        .param("count_ETA_UNDER_18", "3").param("count_ETA_18_29", "3")
                        .param("count_ETA_30_64", "4").param("count_ETA_OVER_65", "2")
                        .param("count_STRANIERI_E_MINORANZE", "4").param("count_SENZA_DIMORA", "2")
                        .param("count_NUCLEI_SERVIZI_PUBBLICI", "6")
                        .param("networkNodes", "SERVIZI_SOCIALI_COMUNALI")
                        .param("serviceNetworkNotes", "Raccordo con servizi sociali.")
                        .param("signatureAccepted", "true").param("signatureName", "Mario Rossi"))
                .andExpect(status().is3xxRedirection());
        mvc.perform(post("/operatore/reporting/sheet/draft").with(paid("operatore-in-bozza")).with(csrf())
                        .param("quarter", quarter).param("firstName", "Bianca").param("lastName", "Bozza")
                        .param("hoursWorked", "33.50").param("totalBeneficiariesCount", "77"))
                .andExpect(status().is3xxRedirection());
    }

    private String csv(String stato) throws Exception {
        var request = get("/banco/reporting/sheets/export.csv").param("quarter", quarter).with(banco());
        if (stato != null) {
            request = request.param("stato", stato);
        }
        return new String(mvc.perform(request)
                .andExpect(status().isOk())
                .andExpect(header().string("Content-Type", "text/csv;charset=UTF-8"))
                .andReturn().getResponse().getContentAsByteArray(), StandardCharsets.UTF_8);
    }

    @Test
    void submittedSheetsShowTheirNumbersDraftsStayPrivate() throws Exception {
        String out = csv(null);
        assertThat(out).startsWith(HEADER);
        String submitted = out.lines().filter(l -> l.contains("operatore-pagato-dal-banco;")).findFirst().orElseThrow();
        assertThat(submitted).contains(";Inviata;").contains(";40,00;12;");
        String draft = out.lines().filter(l -> l.contains("operatore-in-bozza;")).findFirst().orElseThrow();
        // Il trimestre è chiuso: la bozza risulta «Scaduta», senza ore né destinatari.
        assertThat(draft).contains(";Scaduta;No;;;");
        assertThat(out).doesNotContain("33,50").doesNotContain("33.50").doesNotContain(";77;")
                .doesNotContain("RSSMRA85M01F839K");
    }

    @Test
    void theStatusFilterOfThePageRestrictsTheRows() throws Exception {
        String toRemind = csv("DA_SOLLECITARE");
        assertThat(toRemind).contains("operatore-in-bozza;").doesNotContain("operatore-pagato-dal-banco;");
        assertThat(csv("SUBMITTED").lines().skip(1)).singleElement().asString().contains("operatore-pagato-dal-banco;");

        mvc.perform(get("/banco/reporting/sheets/export.csv").param("quarter", quarter).param("stato", "DA_SOLLECITARE").with(banco()))
                .andExpect(header().string("Content-Disposition", containsString("picus-schede-" + quarter + "-da-sollecitare.csv")));
        mvc.perform(get("/banco/reporting/sheets/export.csv").param("stato", "NESSUNO").with(banco()))
                .andExpect(status().isBadRequest());
        mvc.perform(get("/banco/reporting/sheets/export.csv").param("quarter", "2026-Q9").with(banco()))
                .andExpect(status().isBadRequest());
    }

    @Test
    void thePageLinksTheDownloadWithQuarterAndFilter() throws Exception {
        mvc.perform(get("/banco/reporting/sheets").param("quarter", quarter).param("stato", "DRAFT").with(banco()))
                .andExpect(content().string(containsString(
                        "href=\"/banco/reporting/sheets/export.csv?quarter=" + quarter + "&amp;stato=DRAFT\" download")));
    }

    @Test
    void operatorsCannotDownload() throws Exception {
        mvc.perform(get("/banco/reporting/sheets/export.csv").with(paid("operatore-pagato-dal-banco")))
                .andExpect(status().isForbidden());
    }
}
