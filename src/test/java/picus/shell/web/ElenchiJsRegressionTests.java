package picus.shell.web;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.not;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.redirectedUrl;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;
import picus.identity.api.UserRole;
import picus.identity.domain.Role;
import picus.identity.domain.UserAccount;
import picus.identity.domain.UserAccountRepository;
import picus.reporting.domain.ReportingQuarter;

/**
 * Regressione per il componente elenco unico ({@code static/js/elenchi.js}, #267):
 * - esclusione delle colonne d'azione (pulsanti, intestazioni nascoste, {@code data-action-col} come «Dettaglio» / «Apri scheda»)
 *   mantenendo ricercabili i link di valore (es. oggetto delle comunicazioni);
 * - normalizzazione degli spazi nella ricerca;
 * - ordinamento alfabetico italiano ({@code localeCompare('it')});
 * - ritorno del focus sul campo di ricerca quando «Azzera filtri» scompare;
 * - blocco dell'invio implicito del form alla pressione di Invio nella ricerca.
 */
@SpringBootTest(properties = "spring.datasource.url=jdbc:h2:mem:elenchi-regression")
@AutoConfigureMockMvc
@Transactional
class ElenchiJsRegressionTests {

    @Autowired
    MockMvc mvc;

    @Autowired
    UserAccountRepository userAccounts;

    @Autowired
    PasswordEncoder passwordEncoder;

    @Test
    void quarterlySheetsMarksDetailColumnAsActionWhileSentCommunicationsKeepSubjectSearchable() throws Exception {
        String quarter = ReportingQuarter.current().previous().code();
        UUID op1 = userAccounts.findByUsernameOrEmail("operatore-pagato-dal-banco").orElseThrow().getId();
        userAccounts.save(new UserAccount("operatore-elenco-2", "elenco2@picus.example",
                passwordEncoder.encode("picus-demo"), Role.OPERATORE_PAGATO_DAL_BANCO, null, false));
        userAccounts.save(new UserAccount("operatore-elenco-3", "elenco3@picus.example",
                passwordEncoder.encode("picus-demo"), Role.OPERATORE_PAGATO_DAL_BANCO, null, false));

        // Il primo operatore invia la scheda così nella colonna Dettaglio compare il link «Apri scheda».
        mvc.perform(post("/operatore/reporting/sheet/submit")
                        .with(user("operatore-pagato-dal-banco").roles(UserRole.OPERATORE_PAGATO_DAL_BANCO.name()))
                        .with(csrf())
                        .param("quarter", quarter)
                        .param("firstName", "Mario").param("lastName", "Rossi")
                        .param("taxCode", "RSSMRA85M01F839S")
                        .param("operatorType", "ESTERNO_TERRITORIO")
                        .param("contractType", "CO_CO_CO")
                        .param("contractLevel", "D1")
                        .param("hourlyGrossCost", "25.00").param("hoursWorked", "40.00")
                        .param("assistedHouseholdsCount", "8").param("totalBeneficiariesCount", "12")
                        .param("directAccessCount", "5")
                        .param("count_DONNE", "7").param("count_UOMINI", "5").param("count_STRANIERI_E_MINORANZE", "4")
                        .param("count_ETA_UNDER_18", "3").param("count_ETA_18_29", "3")
                        .param("count_ETA_30_64", "4").param("count_ETA_OVER_65", "2")
                        .param("count_SENZA_DIMORA", "2").param("count_NUCLEI_SERVIZI_PUBBLICI", "6")
                        .param("networkNodes", "SERVIZI_SOCIALI_COMUNALI")
                        .param("serviceNetworkNotes", "Raccordo con servizi sociali.")
                        .param("signatureAccepted", "true").param("signatureName", "Mario Rossi"))
                .andExpect(status().is3xxRedirection());

        // Schede trimestrali: almeno 3 operatori, «Dettaglio» marcata data-action-col con link «Apri scheda».
        mvc.perform(get("/banco/reporting/sheets")
                        .param("quarter", quarter)
                        .with(user("operatore-banco").roles(UserRole.OPERATORE_BANCO.name())))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("<th scope=\"col\" data-action-col>Dettaglio</th>")))
                .andExpect(content().string(containsString(">Apri scheda</a>")));

        // Comunicazioni inviate: «Oggetto» resta una normale colonna dati con link ricercabile.
        mvc.perform(post("/banco/communications")
                        .with(user("operatore-banco").roles(UserRole.OPERATORE_BANCO.name()))
                        .with(csrf())
                        .param("title", "Avviso avvio rendicontazione")
                        .param("content", "Testo della comunicazione.")
                        .param("category", "QUARTERLY_REPORT_REMINDER")
                        .param("audience", "OPERATORI_SCELTI")
                        .param("selectedIds", op1.toString()))
                .andExpect(redirectedUrl("/banco/communications"));

        mvc.perform(get("/banco/communications/sent")
                        .with(user("operatore-banco").roles(UserRole.OPERATORE_BANCO.name())))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("<th scope=\"col\">Oggetto</th>")))
                .andExpect(content().string(not(containsString("data-action-col>Oggetto</th>"))))
                .andExpect(content().string(containsString(">Avviso avvio rendicontazione</a>")));
    }

    @Test
    void elenchiJsContainsAllRegressionGuardsForSearchSortFocusAndEnter() throws IOException {
        String js = Files.readString(Path.of("src/main/resources/static/js/elenchi.js"), StandardCharsets.UTF_8);

        assertThat(js).contains("th.hasAttribute('data-action-col')");
        assertThat(js).contains("cell.querySelector('form, button')");
        assertThat(js).contains("rowSearchText(row)");
        assertThat(js).contains("cell.textContent.replace(/\\s+/g, ' ').trim()");
        assertThat(js).contains("x.v.localeCompare(y.v, 'it')");
        assertThat(js).contains("if (hideReset && document.activeElement === resetBtn) { searchInput.focus(); }");
        assertThat(js).contains("if (e.key === 'Enter') { e.preventDefault(); }");
    }
}
