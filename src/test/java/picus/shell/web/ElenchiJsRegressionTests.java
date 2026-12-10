package picus.shell.web;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.security.test.web.servlet.setup.SecurityMockMvcConfigurers.springSecurity;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.redirectedUrl;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import jakarta.persistence.EntityManager;
import java.time.Instant;
import java.util.List;
import java.util.UUID;
import org.htmlunit.WebClient;
import org.htmlunit.html.DomNode;
import org.htmlunit.html.HtmlButton;
import org.htmlunit.html.HtmlInput;
import org.htmlunit.html.HtmlPage;
import org.htmlunit.html.HtmlTable;
import org.htmlunit.html.HtmlTableRow;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.test.context.TestSecurityContextHolder;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.htmlunit.MockMvcWebClientBuilder;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.context.WebApplicationContext;
import picus.identity.api.UserRole;
import picus.identity.domain.Role;
import picus.identity.domain.UserAccount;
import picus.identity.domain.UserAccountRepository;
import picus.reporting.domain.ReportingQuarter;

/**
 * Regressione end-to-end (DOM + esecuzione reale di {@code static/js/elenchi.js}, #267):
 * - esclusione delle colonne d'azione ({@code data-action-col} come «Dettaglio» / «Apri scheda» e «Azioni» / «Export JSON»)
 *   da ordinamento e ricerca, mantenendo ricercabili e ordinabili i link di valore (es. oggetto delle comunicazioni);
 * - normalizzazione degli spazi nella ricerca;
 * - ordinamento alfabetico italiano ({@code localeCompare('it')});
 * - ritorno del focus sul campo di ricerca quando «Azzera filtri» scompare;
 * - blocco dell'invio implicito del form alla pressione di Invio nella ricerca.
 */
@SpringBootTest(properties = {
        "spring.datasource.url=jdbc:h2:mem:elenchi-regression",
        "picus.reporting.submission-grace-days=400"
})
@AutoConfigureMockMvc
@Transactional
class ElenchiJsRegressionTests {

    @Autowired
    WebApplicationContext context;

    @Autowired
    MockMvc mvc;

    @Autowired
    UserAccountRepository userAccounts;

    @Autowired
    PasswordEncoder passwordEncoder;

    @Autowired
    EntityManager entityManager;

    private WebClient buildWebClient() {
        WebClient client = MockMvcWebClientBuilder
                .webAppContextSetup(context, springSecurity())
                .build();
        client.getOptions().setJavaScriptEnabled(true);
        client.getOptions().setCssEnabled(false);
        client.getOptions().setThrowExceptionOnScriptError(true);
        return client;
    }

    private static void authenticate(String username, UserRole role) {
        var auth = new UsernamePasswordAuthenticationToken(
                username, "x", List.of(new SimpleGrantedAuthority("ROLE_" + role.name())));
        TestSecurityContextHolder.setAuthentication(auth);
    }

    private static DomNode query(HtmlPage page, String selector) {
        return page.querySelector(selector);
    }

    private static List<HtmlTableRow> visibleRows(HtmlTable table) {
        return table.getBodies().get(0).getRows().stream()
                .filter(r -> !"1".equals(r.getAttribute("data-list-out")))
                .toList();
    }

    @Test
    void excludesActionColumnsFromSortAndSearchWhileKeepingValueLinksAndSpaceNormalization() throws Exception {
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
                        .param("count_CITTADINI_PAESI_TERZI", "2")
                        .param("count_SENZA_DIMORA", "2").param("count_NUCLEI_SERVIZI_PUBBLICI", "6")
                        .param("count_NUCLEI_SERVIZI_PRIVATI", "2")
                        .param("networkNodes", "SERVIZI_SOCIALI_COMUNALI")
                        .param("networkNodes", "ASL_SERVIZI_SANITARI")
                        .param("serviceNetworkNotes", "Raccordo con servizi sociali e consultorio.")
                        .param("signatureAccepted", "true").param("signatureName", "Mario Rossi"))
                .andExpect(status().is3xxRedirection());

        for (String title : List.of(
                "Avviso avvio rendicontazione",
                "Secondo comunicato operativo",
                "Terzo promemoria mensile")) {
            mvc.perform(post("/banco/communications")
                            .with(user("operatore-banco").roles(UserRole.OPERATORE_BANCO.name()))
                            .with(csrf())
                            .param("title", title)
                            .param("content", "Testo della comunicazione.")
                            .param("category", "QUARTERLY_REPORT_REMINDER")
                            .param("audience", "OPERATORI_SCELTI")
                            .param("selectedIds", op1.toString()))
                    .andExpect(redirectedUrl("/banco/communications"));
        }
        entityManager.flush();

        authenticate("operatore-banco", UserRole.OPERATORE_BANCO);
        try (WebClient client = buildWebClient()) {
            // 1. Schede trimestrali: «Dettaglio» (data-action-col) non ordinabile né ricercabile.
            HtmlPage sheetsPage = client.getPage("http://localhost/banco/reporting/sheets?quarter=" + quarter);
            client.waitForBackgroundJavaScript(500);

            assertThat(query(sheetsPage, "button[aria-label='Ordina per Dettaglio']")).isNull();
            assertThat(query(sheetsPage, "button[aria-label='Ordina per Operatore']")).isNotNull();

            HtmlInput sheetsSearch = sheetsPage.querySelector(".list-tools input[type='search']");
            HtmlButton sheetsReset = sheetsPage.querySelector(".list-tools .list-reset");
            HtmlTable sheetsTable = sheetsPage.querySelector("main table:not(.reporting-grid)");
            assertThat(sheetsSearch).isNotNull();

            assertThat(sheetsTable.getTextContent()).contains("Apri scheda");
            // Cercare il testo del link d'azione «Apri scheda» non deve restituire righe.
            sheetsSearch.type("Apri scheda");
            assertThat(visibleRows(sheetsTable)).isEmpty();
            assertThat(query(sheetsPage, ".list-empty").isDisplayed()).isTrue();

            // Azzerare tramite il pulsante dedicato e cercare con spazi multipli deve trovare l'operatore.
            sheetsReset.click();
            sheetsSearch.type("  operatore-pagato-dal-banco    operatore-pagato-dal-banco  ");
            assertThat(visibleRows(sheetsTable)).hasSize(1);
            assertThat(visibleRows(sheetsTable).get(0).getCell(0).getTextContent()).contains("operatore-pagato-dal-banco");

            // 2. Comunicazioni inviate: «Oggetto» resta colonna dati ordinabile e ricercabile.
            HtmlPage sentPage = client.getPage("http://localhost/banco/communications/sent");
            client.waitForBackgroundJavaScript(500);

            assertThat(query(sentPage, "button[aria-label='Ordina per Oggetto']")).isNotNull();
            HtmlInput sentSearch = sentPage.querySelector(".list-tools input[type='search']");
            HtmlTable sentTable = sentPage.querySelector("main table");
            sentSearch.type("Avviso   avvio   rendicontazione");
            assertThat(visibleRows(sentTable)).hasSize(1);
            assertThat(visibleRows(sentTable).get(0).getTextContent()).contains("Avviso avvio rendicontazione");
        } finally {
            TestSecurityContextHolder.clearContext();
        }
    }

    @Test
    void adminAccountsExcludesActionsColumnSortsItalianAlphabeticallyAndRestoresFocusOnReset() throws Exception {
        // AdminController elenca account OPT e Operatori pagati dal Banco.
        // Usiamo lettere accentate italiane per verificare localeCompare('it')
        // e un account revocato in cui «Azioni» contiene solo link (Modifica / Export JSON) senza <button>.
        userAccounts.save(new UserAccount("zeta-utente", "z@picus.example",
                passwordEncoder.encode("picus-demo"), Role.OPERATORE_PAGATO_DAL_BANCO, null, false));
        userAccounts.save(new UserAccount("àncora-utente", "ancora@picus.example",
                passwordEncoder.encode("picus-demo"), Role.OPERATORE_PAGATO_DAL_BANCO, null, false));
        userAccounts.save(new UserAccount("albero-utente", "albero@picus.example",
                passwordEncoder.encode("picus-demo"), Role.OPERATORE_PAGATO_DAL_BANCO, null, false));
        UserAccount revoked = new UserAccount("élite-revocato", "elite@picus.example",
                passwordEncoder.encode("picus-demo"), Role.OPERATORE_PAGATO_DAL_BANCO, null, false);
        revoked.revoke("amministratore-account", Instant.now());
        userAccounts.save(revoked);
        entityManager.flush();

        authenticate("amministratore-account", UserRole.AMMINISTRATORE_ACCOUNT);
        try (WebClient client = buildWebClient()) {
            HtmlPage adminPage = client.getPage("http://localhost/admin");
            client.waitForBackgroundJavaScript(500);

            // «Azioni» ha data-action-col: nessun bottone di ordinamento e nessun match su «Export JSON».
            assertThat(query(adminPage, "button[aria-label='Ordina per Azioni']")).isNull();
            HtmlInput search = adminPage.querySelector(".list-tools input[type='search']");
            HtmlButton reset = adminPage.querySelector(".list-tools .list-reset");
            HtmlTable table = adminPage.querySelector("main table");

            search.type("Export JSON");
            assertThat(visibleRows(table)).isEmpty();

            // Clic su «Azzera filtri» quando ha focus: scompare e riporta il focus sul campo di ricerca.
            reset.focus();
            assertThat(adminPage.getFocusedElement()).isSameAs(reset);
            reset.click();
            assertThat(reset.isDisplayed()).isFalse();
            assertThat(adminPage.getFocusedElement()).isSameAs(search);

            // Ordinamento alfabetico italiano su Username: «albero-utente» prima di «àncora-utente» e «élite-revocato» prima di «zeta-utente».
            HtmlButton sortByUsername = adminPage.querySelector("th button[aria-label='Ordina per Username']");
            assertThat(sortByUsername).isNotNull();
            sortByUsername.click();

            List<String> usernames = visibleRows(table).stream()
                    .map(r -> r.getCell(0).getTextContent().trim())
                    .filter(u -> List.of("albero-utente", "àncora-utente", "élite-revocato", "zeta-utente").contains(u))
                    .toList();
            assertThat(usernames).containsExactly("albero-utente", "àncora-utente", "élite-revocato", "zeta-utente");
        } finally {
            TestSecurityContextHolder.clearContext();
        }
    }

    @Test
    void enterKeyInSearchInputInsideFormDoesNotSubmitContainerForm() throws Exception {
        for (int i = 1; i <= 3; i++) {
            userAccounts.save(new UserAccount("op-invio-" + i, "opinvio" + i + "@picus.example",
                    passwordEncoder.encode("picus-demo"), Role.OPERATORE_PAGATO_DAL_BANCO, null, false));
        }
        entityManager.flush();

        authenticate("operatore-banco", UserRole.OPERATORE_BANCO);
        try (WebClient client = buildWebClient()) {
            HtmlPage commPage = client.getPage("http://localhost/banco/communications");
            client.waitForBackgroundJavaScript(500);

            HtmlInput search = commPage.querySelector("fieldset[data-choice='OPERATORI_SCELTI'] .list-tools input[type='search']");
            assertThat(search).isNotNull();

            commPage.executeJavaScript("""
                    window.__formSubmitted = false;
                    document.querySelector("fieldset[data-choice='OPERATORI_SCELTI'] .list-tools input[type='search']")
                            .closest('form')
                            .addEventListener('submit', function (e) { window.__formSubmitted = true; e.preventDefault(); });
                    """);

            // Digitando '\n' sull'HtmlInput, HtmlUnit emette il vero evento keydown con key === 'Enter'.
            search.type('\n');
            client.waitForBackgroundJavaScript(200);

            Object submitted = commPage.executeJavaScript("window.__formSubmitted").getJavaScriptResult();
            assertThat(submitted).isEqualTo(Boolean.FALSE);
            assertThat(commPage.getUrl().getPath()).isEqualTo("/banco/communications");
        } finally {
            TestSecurityContextHolder.clearContext();
        }
    }
}
