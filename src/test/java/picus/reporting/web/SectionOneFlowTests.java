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
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.redirectedUrl;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.redirectedUrlPattern;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.view;

import jakarta.persistence.EntityManager;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.UUID;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.security.authentication.TestingAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.RequestPostProcessor;
import org.springframework.transaction.annotation.Transactional;
import picus.catalog.api.CatalogQueryService;
import picus.identity.api.UserRole;
import picus.reporting.api.SectionOneAggregateView;
import picus.reporting.api.SectionOneQueryService;
import picus.reporting.domain.RecipientCategory;
import picus.reporting.domain.ReportingQuarter;
import picus.reporting.domain.SectionOneReport;
import picus.reporting.domain.SectionOneReportRepository;
import picus.reporting.domain.SubmissionStatus;

// Tolleranza ampia: il trimestre precedente resta entro la scadenza in qualunque giorno si eseguano i test,
// così il flusso verifica Mancante e Bozza; lo stato Scaduta è coperto con orologio fisso nei test dei servizi.
@SpringBootTest(properties = {"spring.datasource.url=jdbc:h2:mem:reporting-s1-flow",
        "picus.reporting.submission-grace-days=400"})
@AutoConfigureMockMvc
@Transactional
class SectionOneFlowTests {

    private static final UUID OPT_ALPHA = UUID.fromString("11111111-1111-1111-1111-111111111111");
    private static final UUID OPT_BETA = UUID.fromString("22222222-2222-2222-2222-222222222222");

    @Autowired
    private MockMvc mvc;

    @Autowired
    private CatalogQueryService catalog;

    @Autowired
    private SectionOneReportRepository repository;

    @Autowired
    private SectionOneQueryService sectionOneQueryService;

    @Autowired
    private EntityManager entityManager;

    private RequestPostProcessor optAlpha() {
        return user("operatore-opt").roles(UserRole.OPERATORE_OPT.name());
    }

    private RequestPostProcessor optBeta() {
        return user("operatore-opt-2").roles(UserRole.OPERATORE_OPT.name());
    }

    private RequestPostProcessor banco() {
        return user("operatore-banco").roles(UserRole.OPERATORE_BANCO.name());
    }

    private RequestPostProcessor operator() {
        return user("operatore-pagato-dal-banco").roles(UserRole.OPERATORE_PAGATO_DAL_BANCO.name());
    }

    private RequestPostProcessor admin() {
        return user("amministratore-account").roles(UserRole.AMMINISTRATORE_ACCOUNT.name());
    }

    @Test
    void anonymousUserIsRedirectedToLogin() throws Exception {
        mvc.perform(get("/opt/reporting/section-one"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrlPattern("**/login"));
        mvc.perform(get("/banco/reporting/section-one"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrlPattern("**/login"));
    }

    @Test
    void optSavesDraftSubmitsAndBancoAggregatesMultipleSubmittedOpts() throws Exception {
        UUID measureId = catalog.activeMeasures().get(0).id();
        String quarter = ReportingQuarter.current().previous().code();

        // 1. OPT Alpha salva una bozza: visibile a sé, isolata per OPT Beta, esclusa dai totali del Banco.
        mvc.perform(post("/opt/reporting/section-one/draft")
                        .with(optAlpha())
                        .with(csrf())
                        .param("quarter", quarter)
                        .param("count_" + measureId + "_DONNE", "12")
                        .param("count_" + measureId + "_ETA_UNDER_18", "4"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/opt/reporting/section-one?quarter=" + quarter))
                .andExpect(flash().attribute("success", containsString("Bozza")));

        SectionOneReport alphaDraft = repository
                .findByOrganizationIdAndQuarter(OPT_ALPHA, ReportingQuarter.parse(quarter))
                .orElseThrow();
        assertThat(alphaDraft.getStatus()).isEqualTo(SubmissionStatus.DRAFT);

        mvc.perform(get("/opt/reporting/section-one").param("quarter", quarter).with(optBeta()))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Mancante")))
                .andExpect(content().string(not(containsString("value=\"12\""))));

        mvc.perform(get("/banco/reporting/section-one").param("quarter", quarter).with(banco()))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("0 / ")))
                .andExpect(content().string(containsString("Bozza")));

        // 2. OPT Alpha conferma e invia i dati definitivi: passano in sola lettura e compaiono al Banco.
        mvc.perform(post("/opt/reporting/section-one/submit")
                        .with(optAlpha())
                        .with(csrf())
                        .param("quarter", quarter)
                        .param("count_" + measureId + "_DONNE", "15")
                        .param("count_" + measureId + "_STRANIERI_E_MINORANZE", "5"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/opt/reporting/section-one?quarter=" + quarter))
                .andExpect(flash().attribute("success", containsString("inviati al Banco")));

        mvc.perform(get("/opt/reporting/section-one").param("quarter", quarter).with(optAlpha()))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Inviata")))
                .andExpect(content().string(not(containsString("Salva bozza"))));

        // Un tentativo successivo di invio identico è idempotente; conteggi diversi mostrano errore esplicito.
        mvc.perform(post("/opt/reporting/section-one/submit")
                        .with(optAlpha())
                        .with(csrf())
                        .param("quarter", quarter)
                        .param("count_" + measureId + "_DONNE", "15")
                        .param("count_" + measureId + "_STRANIERI_E_MINORANZE", "5"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/opt/reporting/section-one?quarter=" + quarter))
                .andExpect(flash().attribute("success", containsString("già inviati")));

        mvc.perform(post("/opt/reporting/section-one/submit")
                        .with(optAlpha())
                        .with(csrf())
                        .param("quarter", quarter)
                        .param("count_" + measureId + "_DONNE", "99"))
                .andExpect(status().isOk())
                .andExpect(view().name("reporting/opt-section-one"))
                .andExpect(content().string(containsString("già stata inviata e non può essere modificata")));

        // Un tentativo successivo di salvare in bozza su un trimestre inviato è rifiutato con messaggio pulito.
        mvc.perform(post("/opt/reporting/section-one/draft")
                        .with(optAlpha())
                        .with(csrf())
                        .param("quarter", quarter)
                        .param("count_" + measureId + "_DONNE", "99"))
                .andExpect(status().isOk())
                .andExpect(view().name("reporting/opt-section-one"))
                .andExpect(content().string(containsString("già stati inviati")));

        // 3. OPT Beta invia i propri conteggi sullo stesso trimestre: il Banco vede la somma 15 + 7 = 22.
        mvc.perform(post("/opt/reporting/section-one/submit")
                        .with(optBeta())
                        .with(csrf())
                        .param("quarter", quarter)
                        .param("count_" + measureId + "_DONNE", "7"))
                .andExpect(status().is3xxRedirection());

        mvc.perform(get("/banco/reporting/section-one").param("quarter", quarter).with(banco()))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("22")));

        SectionOneReport betaReport = repository
                .findByOrganizationIdAndQuarter(OPT_BETA, ReportingQuarter.parse(quarter))
                .orElseThrow();
        assertThat(betaReport.isSubmitted()).isTrue();
    }

    @Test
    void publicReportingApiExposesAggregatesWithoutPii() throws Exception {
        UUID measureId = catalog.activeMeasures().get(0).id();
        mvc.perform(post("/opt/reporting/section-one/submit")
                        .with(optAlpha())
                        .with(csrf())
                        .param("quarter", "2026-Q1")
                        .param("count_" + measureId + "_ETA_OVER_65", "9"))
                .andExpect(status().is3xxRedirection());

        SecurityContextHolder.getContext().setAuthentication(
                new TestingAuthenticationToken("operatore-banco", null, "ROLE_OPERATORE_BANCO"));
        try {
            SectionOneAggregateView view = sectionOneQueryService.aggregateForQuarter(2026, 1);
            assertThat(view.quarterCode()).isEqualTo("2026-Q1");
            assertThat(view.submittedOptCount()).isEqualTo(1);
        } finally {
            SecurityContextHolder.clearContext();
        }
    }

    @Test
    void enforcesRolesCsrfAndInputValidationWithoutServerError() throws Exception {
        UUID measureId = catalog.activeMeasures().get(0).id();

        // Ruoli non autorizzati
        mvc.perform(get("/opt/reporting/section-one").with(banco())).andExpect(status().isForbidden());
        mvc.perform(get("/opt/reporting/section-one").with(operator())).andExpect(status().isForbidden());
        mvc.perform(get("/opt/reporting/section-one").with(admin())).andExpect(status().isForbidden());
        mvc.perform(get("/banco/reporting/section-one").with(optAlpha())).andExpect(status().isForbidden());
        mvc.perform(get("/banco/reporting/section-one").with(operator())).andExpect(status().isForbidden());
        mvc.perform(get("/banco/reporting/section-one").with(admin())).andExpect(status().isForbidden());

        // CSRF obbligatorio
        mvc.perform(post("/opt/reporting/section-one/draft").with(optAlpha()).param("quarter", "2026-Q4"))
                .andExpect(status().isForbidden());

        // Trimestre non valido -> 400 controllato
        mvc.perform(get("/opt/reporting/section-one").param("quarter", "invalid").with(optAlpha()))
                .andExpect(status().isBadRequest());

        // Trimestre in corso: bozza abilitata, invio definitivo nascosto e bloccato lato server
        String currentQuarter = ReportingQuarter.current().code();
        mvc.perform(get("/opt/reporting/section-one").param("quarter", currentQuarter).with(optAlpha()))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Salva bozza")))
                .andExpect(content().string(containsString("ancora in corso")))
                .andExpect(content().string(not(containsString("Invia dati al Banco"))));

        mvc.perform(post("/opt/reporting/section-one/submit")
                        .with(optAlpha())
                        .with(csrf())
                        .param("quarter", currentQuarter)
                        .param("count_" + measureId + "_DONNE", "4"))
                .andExpect(status().isOk())
                .andExpect(view().name("reporting/opt-section-one"))
                .andExpect(content().string(containsString("non è ancora chiuso")));

        // Trimestre futuro: bloccato sia su bozza che su invio (mai HTTP 500)
        mvc.perform(post("/opt/reporting/section-one/draft")
                        .with(optAlpha())
                        .with(csrf())
                        .param("quarter", "2099-Q4")
                        .param("count_" + measureId + "_DONNE", "4"))
                .andExpect(status().isOk())
                .andExpect(view().name("reporting/opt-section-one"))
                .andExpect(content().string(containsString("trimestre futuro")));

        mvc.perform(post("/opt/reporting/section-one/submit")
                        .with(optAlpha())
                        .with(csrf())
                        .param("quarter", "2099-Q4")
                        .param("count_" + measureId + "_DONNE", "4"))
                .andExpect(status().isOk())
                .andExpect(view().name("reporting/opt-section-one"))
                .andExpect(content().string(containsString("non è ancora chiuso")));

        // Valori negativi / non numerici -> form ri-renderizzato con errore (mai HTTP 500)
        mvc.perform(post("/opt/reporting/section-one/draft")
                        .with(optAlpha())
                        .with(csrf())
                        .param("quarter", "2026-Q4")
                        .param("count_" + measureId + "_DONNE", "-3"))
                .andExpect(status().isOk())
                .andExpect(view().name("reporting/opt-section-one"))
                .andExpect(content().string(containsString("compreso tra 0 e")));

        mvc.perform(post("/opt/reporting/section-one/draft")
                        .with(optAlpha())
                        .with(csrf())
                        .param("quarter", "2026-Q4")
                        .param("count_" + measureId + "_DONNE", "abc"))
                .andExpect(status().isOk())
                .andExpect(view().name("reporting/opt-section-one"))
                .andExpect(content().string(containsString("numeri interi validi")));
    }

    @Test
    void countsWrittenAsTheBrowserAcceptsThemAreSavedAsWholeNumbers() throws Exception {
        // Con step="1" il browser accetta 5.0 e 1e3 come interi: il server deve salvarli, non rifiutarli (#264).
        UUID measureId = catalog.activeMeasures().get(0).id();
        String quarter = ReportingQuarter.current().previous().code();
        mvc.perform(post("/opt/reporting/section-one/draft")
                        .with(optAlpha())
                        .with(csrf())
                        .param("quarter", quarter)
                        .param("count_" + measureId + "_DONNE", "5.0")
                        .param("count_" + measureId + "_UOMINI", "1e3")
                        .param("count_" + measureId + "_ETA_UNDER_18", "2.50e1")
                        .param("count_" + measureId + "_ETA_18_29", "-0")
                        .param("count_" + measureId + "_ETA_30_64", "0".repeat(64) + "5"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/opt/reporting/section-one?quarter=" + quarter));

        SectionOneReport draft = repository
                .findByOrganizationIdAndQuarter(OPT_ALPHA, ReportingQuarter.parse(quarter))
                .orElseThrow();
        assertThat(draft.countFor(measureId, RecipientCategory.DONNE)).isEqualTo(5);
        assertThat(draft.countFor(measureId, RecipientCategory.UOMINI)).isEqualTo(1000);
        assertThat(draft.countFor(measureId, RecipientCategory.ETA_UNDER_18)).isEqualTo(25);
        assertThat(draft.countFor(measureId, RecipientCategory.ETA_18_29)).isZero();
        assertThat(draft.countFor(measureId, RecipientCategory.ETA_30_64)).isEqualTo(5);

        // I decimali veri restano rifiutati, e un esponente enorme è fuori intervallo senza errori del server.
        mvc.perform(post("/opt/reporting/section-one/draft")
                        .with(optAlpha())
                        .with(csrf())
                        .param("quarter", quarter)
                        .param("count_" + measureId + "_DONNE", "5.5"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("numeri interi validi")));
        mvc.perform(post("/opt/reporting/section-one/draft")
                        .with(optAlpha())
                        .with(csrf())
                        .param("quarter", quarter)
                        .param("count_" + measureId + "_DONNE", "1e999999999"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("compreso tra 0 e")));
    }

    @Test
    void submitRejectsMismatchedGenderAndAgeTotalsWithInlineErrorAndSucceedsOnceBalanced() throws Exception {
        var measure = catalog.activeMeasures().get(0);
        UUID measureId = measure.id();
        String quarter = ReportingQuarter.current().previous().code();

        mvc.perform(post("/opt/reporting/section-one/submit")
                        .with(optAlpha())
                        .with(csrf())
                        .param("quarter", quarter)
                        .param("count_" + measureId + "_DONNE", "5")
                        .param("count_" + measureId + "_UOMINI", "3")
                        .param("count_" + measureId + "_ETA_UNDER_18", "10")
                        .param("count_" + measureId + "_ETA_30_64", "10"))
                .andExpect(status().isOk())
                .andExpect(view().name("reporting/opt-section-one"))
                .andExpect(content().string(containsString(measure.name())))
                .andExpect(content().string(containsString("stesso totale")))
                .andExpect(content().string(containsString("value=\"10\"")));

        assertThat(repository.findByOrganizationIdAndQuarter(OPT_ALPHA, ReportingQuarter.parse(quarter))).isEmpty();

        mvc.perform(post("/opt/reporting/section-one/submit")
                        .with(optAlpha())
                        .with(csrf())
                        .param("quarter", quarter)
                        .param("count_" + measureId + "_DONNE", "5")
                        .param("count_" + measureId + "_UOMINI", "3")
                        .param("count_" + measureId + "_ETA_UNDER_18", "5")
                        .param("count_" + measureId + "_ETA_30_64", "3"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/opt/reporting/section-one?quarter=" + quarter))
                .andExpect(flash().attribute("success", containsString("inviati al Banco")));

        assertThat(repository.findByOrganizationIdAndQuarter(OPT_ALPHA, ReportingQuarter.parse(quarter)))
                .get()
                .satisfies(report -> assertThat(report.isSubmitted()).isTrue());
    }

    @Test
    void submitRejectsExplicitZeroGenderAgainstNonZeroAgeTotals() throws Exception {
        var measure = catalog.activeMeasures().get(0);
        UUID measureId = measure.id();
        String quarter = ReportingQuarter.current().previous().code();

        // Zeri espliciti: il gruppo Genere è compilato (= 0) e non quadra con Età = 5.
        mvc.perform(post("/opt/reporting/section-one/submit")
                        .with(optAlpha())
                        .with(csrf())
                        .param("quarter", quarter)
                        .param("count_" + measureId + "_DONNE", "0")
                        .param("count_" + measureId + "_UOMINI", "0")
                        .param("count_" + measureId + "_ETA_18_29", "5"))
                .andExpect(status().isOk())
                .andExpect(view().name("reporting/opt-section-one"))
                .andExpect(content().string(containsString("stesso totale")));
        assertThat(repository.findByOrganizationIdAndQuarter(OPT_ALPHA, ReportingQuarter.parse(quarter))).isEmpty();

        // Campi vuoti: Genere non è compilato e l'invio passa.
        mvc.perform(post("/opt/reporting/section-one/submit")
                        .with(optAlpha())
                        .with(csrf())
                        .param("quarter", quarter)
                        .param("count_" + measureId + "_DONNE", "")
                        .param("count_" + measureId + "_UOMINI", "")
                        .param("count_" + measureId + "_ETA_18_29", "5"))
                .andExpect(status().is3xxRedirection());
    }

    @Test
    void reloadedDraftPreservesBlankVsExplicitZeroOnSubmit() throws Exception {
        UUID measureId = catalog.activeMeasures().get(0).id();
        String quarter = ReportingQuarter.current().previous().code();
        ReportingQuarter parsedQuarter = ReportingQuarter.parse(quarter);

        // 1. Bozza con solo Età 18-29 = 5 e Genere vuoto: ricaricando il form, i campi vuoti restano "" e l'invio passa.
        mvc.perform(post("/opt/reporting/section-one/draft")
                        .with(optAlpha())
                        .with(csrf())
                        .param("quarter", quarter)
                        .param("count_" + measureId + "_DONNE", "")
                        .param("count_" + measureId + "_UOMINI", "")
                        .param("count_" + measureId + "_ETA_18_29", "5"))
                .andExpect(status().is3xxRedirection());
        entityManager.flush();
        entityManager.clear();

        String alphaHtml = mvc.perform(get("/opt/reporting/section-one").param("quarter", quarter).with(optAlpha()))
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();
        Map<String, String> alphaInputs = extractCountInputs(alphaHtml);
        assertThat(alphaInputs.get("count_" + measureId + "_ETA_18_29")).isEqualTo("5");
        assertThat(alphaInputs.get("count_" + measureId + "_DONNE")).isEmpty();
        assertThat(alphaInputs.get("count_" + measureId + "_UOMINI")).isEmpty();

        var alphaSubmit = post("/opt/reporting/section-one/submit").with(optAlpha()).with(csrf()).param("quarter", quarter);
        alphaInputs.forEach(alphaSubmit::param);
        mvc.perform(alphaSubmit)
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/opt/reporting/section-one?quarter=" + quarter));
        assertThat(repository.findByOrganizationIdAndQuarter(OPT_ALPHA, parsedQuarter))
                .get().satisfies(r -> assertThat(r.isSubmitted()).isTrue());

        // 2. Bozza con zeri espliciti in Genere e Età 18-29 = 5: ricaricando il form, gli zeri restano "0" e l'invio fallisce.
        mvc.perform(post("/opt/reporting/section-one/draft")
                        .with(optBeta())
                        .with(csrf())
                        .param("quarter", quarter)
                        .param("count_" + measureId + "_DONNE", "0")
                        .param("count_" + measureId + "_UOMINI", "0")
                        .param("count_" + measureId + "_ETA_18_29", "5"))
                .andExpect(status().is3xxRedirection());
        entityManager.flush();
        entityManager.clear();

        String betaHtml = mvc.perform(get("/opt/reporting/section-one").param("quarter", quarter).with(optBeta()))
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();
        Map<String, String> betaInputs = extractCountInputs(betaHtml);
        assertThat(betaInputs.get("count_" + measureId + "_DONNE")).isEqualTo("0");
        assertThat(betaInputs.get("count_" + measureId + "_UOMINI")).isEqualTo("0");
        assertThat(betaInputs.get("count_" + measureId + "_ETA_18_29")).isEqualTo("5");
        assertThat(betaInputs.get("count_" + measureId + "_ETA_UNDER_18")).isEmpty();

        var betaSubmit = post("/opt/reporting/section-one/submit").with(optBeta()).with(csrf()).param("quarter", quarter);
        betaInputs.forEach(betaSubmit::param);
        mvc.perform(betaSubmit)
                .andExpect(status().isOk())
                .andExpect(view().name("reporting/opt-section-one"))
                .andExpect(content().string(containsString("stesso totale")))
                .andExpect(content().string(containsString("Genere = 0")))
                .andExpect(content().string(containsString("Età = 5")));
        assertThat(repository.findByOrganizationIdAndQuarter(OPT_BETA, parsedQuarter))
                .get().satisfies(r -> assertThat(r.isSubmitted()).isFalse());

        // Svuotando gli zeri in bozza e ricaricando, le celle tornano "" e l'invio riesce.
        mvc.perform(post("/opt/reporting/section-one/draft")
                        .with(optBeta())
                        .with(csrf())
                        .param("quarter", quarter)
                        .param("count_" + measureId + "_DONNE", "")
                        .param("count_" + measureId + "_UOMINI", "")
                        .param("count_" + measureId + "_ETA_18_29", "5"))
                .andExpect(status().is3xxRedirection());
        entityManager.flush();
        entityManager.clear();

        String clearedHtml = mvc.perform(get("/opt/reporting/section-one").param("quarter", quarter).with(optBeta()))
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();
        Map<String, String> clearedInputs = extractCountInputs(clearedHtml);
        assertThat(clearedInputs.get("count_" + measureId + "_DONNE")).isEmpty();
        assertThat(clearedInputs.get("count_" + measureId + "_UOMINI")).isEmpty();

        var clearedSubmit = post("/opt/reporting/section-one/submit").with(optBeta()).with(csrf()).param("quarter", quarter);
        clearedInputs.forEach(clearedSubmit::param);
        mvc.perform(clearedSubmit).andExpect(status().is3xxRedirection());
        assertThat(repository.findByOrganizationIdAndQuarter(OPT_BETA, parsedQuarter))
                .get().satisfies(r -> assertThat(r.isSubmitted()).isTrue());
    }

    private Map<String, String> extractCountInputs(String html) {
        Map<String, String> inputs = new LinkedHashMap<>();
        Matcher tagMatcher = Pattern.compile("<input\\b[^>]*>").matcher(html);
        Pattern namePattern = Pattern.compile("name=\"(count_[^\"]+)\"");
        Pattern valuePattern = Pattern.compile("value=\"([^\"]*)\"");
        while (tagMatcher.find()) {
            String tag = tagMatcher.group();
            Matcher nameMatcher = namePattern.matcher(tag);
            if (nameMatcher.find()) {
                Matcher valueMatcher = valuePattern.matcher(tag);
                inputs.put(nameMatcher.group(1), valueMatcher.find() ? valueMatcher.group(1) : "");
            }
        }
        assertThat(inputs).hasSize(catalog.activeMeasures().size() * RecipientCategory.values().length);
        return inputs;
    }
}
