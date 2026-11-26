package picus.providers.web;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.not;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestBuilders.formLogin;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.redirectedUrl;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import jakarta.persistence.EntityManager;
import java.util.Set;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;
import picus.catalog.api.CatalogQueryService;
import picus.providers.api.ProviderQueryService;
import picus.providers.api.ProviderView;
import picus.providers.domain.OperatorSheet;
import picus.providers.domain.OperatorSheetCategory;
import picus.providers.domain.OperatorSheetRepository;
import picus.providers.domain.ProviderRepository;
import picus.requests.domain.ServiceRequestRepository;

/** Schede operatore del Banco (US-06): elenco, creazione, modifica e effetto sulle proposte, senza mock. */
@SpringBootTest(properties = "spring.datasource.url=jdbc:h2:mem:us06-operator-sheets")
@AutoConfigureMockMvc
@Transactional
class OperatorSheetFlowTests {
    private static final UUID ALPHA = UUID.fromString("11111111-1111-1111-1111-111111111111");
    private static final UUID BETA = UUID.fromString("22222222-2222-2222-2222-222222222222");
    private static final String NAPOLI = "063049";
    private static final String POZZUOLI = "063060";
    private static final String MISURA = "Accoglienza e ascolto";
    private static final String NOME_BETA = "Operatrice demo di OPT Beta";

    @Autowired MockMvc mvc;
    @Autowired CatalogQueryService catalog;
    @Autowired OperatorSheetRepository sheets;
    @Autowired ProviderRepository providers;
    @Autowired ProviderQueryService providerQueries;
    @Autowired ServiceRequestRepository requests;
    @Autowired EntityManager em;

    MockHttpSession login(String username) throws Exception {
        return (MockHttpSession) mvc.perform(formLogin().user(username).password("picus-demo"))
            .andExpect(status().isFound()).andReturn().getRequest().getSession();
    }

    void reload() { em.flush(); em.clear(); }

    UUID measure(String name) {
        return catalog.activeMeasures().stream().filter(m -> m.name().equals(name)).findFirst().orElseThrow().id();
    }

    /** Crea la scheda di un operatore di tipo 3 per OPT Beta, con «Accoglienza e ascolto» a Napoli. */
    UUID createOptSheet(MockHttpSession banco, String nome, String misura) throws Exception {
        mvc.perform(post("/banco/operators/new").session(banco).with(csrf())
                .param("tipo", "OPT").param("organizationId", BETA.toString())
                .param("fullName", nome).param("phone", "081 000 0004").param("email", "operatrice.beta@picus.example")
                .param("qualification", "Mediatrice culturale")
                .param("municipalityCode", POZZUOLI).param("coveredMunicipalityCodes", NAPOLI)
                .param("measureIds", misura))
            .andExpect(redirectedUrl("/banco/operators"));
        reload();
        return sheets.findAll().stream().filter(s -> nome.equals(s.getFullName())).findFirst()
            .orElseThrow().getProviderId();
    }

    @Test
    void listShowsTheTypologiesAndTheRemoteCentroPsychologists() throws Exception {
        var banco = login("operatore-banco");
        mvc.perform(get("/banco/operators").session(banco))
            .andExpect(status().isOk())
            .andExpect(content().string(containsString("pagato dal Banco")))
            .andExpect(content().string(containsString("Interno pagato dal Banco · Centro PICUS")))
            .andExpect(content().string(containsString("Psicologa demo del Centro")))
            .andExpect(content().string(containsString("A distanza")));
        mvc.perform(get("/banco/operators/new").param("tipo", "OPT").session(banco))
            .andExpect(status().isOk())
            .andExpect(content().string(containsString("volontari e personale dell")))
            .andExpect(content().string(containsString("non sono operatori")));
    }

    @Test
    void bancoCreatesAnOptOperatorThatIsCandidateOnlyForOtherOpts() throws Exception {
        var banco = login("operatore-banco");
        UUID measure = measure(MISURA);
        UUID providerId = createOptSheet(banco, NOME_BETA, measure.toString());

        mvc.perform(get("/banco/operators").session(banco))
            .andExpect(content().string(containsString(NOME_BETA)))
            .andExpect(content().string(containsString("OPT Beta")));
        assertThat(providerQueries.findProvidersOffering(measure, ALPHA)).extracting(ProviderView::id)
            .contains(providerId);
        assertThat(providerQueries.findProvidersOffering(measure, BETA)).extracting(ProviderView::id)
            .doesNotContain(providerId);
    }

    @Test
    void operatorOfAnOptIsAlwaysInPresenceEvenIfRemoteIsSent() throws Exception {
        var banco = login("operatore-banco");
        String nome = "Operatore prova a distanza";
        mvc.perform(post("/banco/operators/new").session(banco).with(csrf())
                .param("tipo", "OPT").param("organizationId", BETA.toString())
                .param("fullName", nome).param("phone", "081 000 0005").param("email", "prova@picus.example")
                .param("qualification", "Educatore").param("remote", "true")
                .param("municipalityCode", POZZUOLI).param("measureIds", measure(MISURA).toString()))
            .andExpect(redirectedUrl("/banco/operators"));
        reload();
        OperatorSheet sheet = sheets.findAll().stream().filter(s -> nome.equals(s.getFullName())).findFirst().orElseThrow();
        assertThat(sheet.isInPerson()).isTrue();
        assertThat(sheet.isRemote()).isFalse();
    }

    @Test
    void validationErrorsRerenderTheFormWithTheMessage() throws Exception {
        var banco = login("operatore-banco");
        mvc.perform(post("/banco/operators/new").session(banco).with(csrf())
                .param("tipo", "OPT").param("organizationId", BETA.toString())
                .param("fullName", "Senza comune").param("phone", "081 000 0006").param("email", "nc@picus.example")
                .param("qualification", "Educatore").param("measureIds", measure(MISURA).toString()))
            .andExpect(status().isOk())
            .andExpect(content().string(containsString("Scegli il comune principale.")))
            .andExpect(content().string(containsString("Senza comune")));
        mvc.perform(post("/banco/operators/new").session(banco).with(csrf())
                .param("tipo", "OPT").param("organizationId", BETA.toString())
                .param("fullName", "Senza misure").param("phone", "081 000 0007").param("email", "nm@picus.example")
                .param("qualification", "Educatore").param("municipalityCode", POZZUOLI))
            .andExpect(status().isOk())
            .andExpect(content().string(containsString("Scegli almeno una misura del catalogo.")));
        reload();
        assertThat(sheets.findAll().stream().map(OperatorSheet::getFullName)).doesNotContain("Senza comune", "Senza misure");
    }

    @Test
    void tooLongContactsAreAFormErrorNotAServerError() throws Exception {
        var banco = login("operatore-banco");
        mvc.perform(post("/banco/operators/new").session(banco).with(csrf())
                .param("tipo", "OPT").param("organizationId", BETA.toString())
                .param("fullName", "Telefono lungo").param("phone", "0".repeat(41)).param("email", "x".repeat(151))
                .param("qualification", "Educatore")
                .param("municipalityCode", POZZUOLI).param("measureIds", measure(MISURA).toString()))
            .andExpect(status().isOk())
            .andExpect(content().string(containsString("Il telefono non può superare 40 caratteri")))
            .andExpect(content().string(containsString("L’email non può superare 150 caratteri")));
    }

    @Test
    void withEveryBancoOperatorAlreadyProfiledTheFormCannotBeSentAndTheErrorShows() throws Exception {
        var banco = login("operatore-banco");
        mvc.perform(get("/banco/operators/new").param("tipo", "BANCO").session(banco))
            .andExpect(status().isOk())
            .andExpect(content().string(containsString("Ogni operatore del Banco ha già una scheda")))
            .andExpect(content().string(containsString("disabled")));
        mvc.perform(post("/banco/operators/new").session(banco).with(csrf())
                .param("tipo", "BANCO").param("qualification", "Educatore").param("inPerson", "true")
                .param("municipalityCode", POZZUOLI).param("measureIds", measure(MISURA).toString()))
            .andExpect(status().isOk())
            .andExpect(content().string(containsString("Scegli l&#39;operatore del Banco.")));
    }

    @Test
    void editingWithABlankPhoneShowsTheErrorOnThatField() throws Exception {
        var banco = login("operatore-banco");
        OperatorSheet centro = sheets.findAll().stream()
            .filter(s -> s.getCategory() == OperatorSheetCategory.CENTRO_PICUS).findFirst().orElseThrow();
        mvc.perform(post("/banco/operators/" + centro.getId() + "/edit").session(banco).with(csrf())
                .param("qualification", "Psicologa").param("remote", "true")
                .param("fullName", centro.getFullName()).param("phone", " ").param("email", centro.getEmail()))
            .andExpect(status().isOk())
            .andExpect(content().string(containsString("id=\"err-phone\"")))
            .andExpect(content().string(containsString("Inserisci il telefono.")));
    }

    @Test
    void proposalToAnOptOperatorShowsTheOperatorToTheOptThatAnswers() throws Exception {
        var banco = login("operatore-banco");
        var alpha = login("operatore-opt");
        var beta = login("operatore-opt-2");
        UUID providerId = createOptSheet(banco, NOME_BETA, measure(MISURA).toString());

        var submitted = mvc.perform(post("/opt/requests").session(alpha).with(csrf())
                .param("measureId", measure(MISURA).toString()).param("recipientType", "SINGOLO")
                .param("note", "Richiesta di accoglienza per una famiglia"))
            .andExpect(status().isFound()).andReturn();
        UUID requestId = UUID.fromString(submitted.getResponse().getRedirectedUrl().substring("/opt/requests/".length()));
        reload();
        mvc.perform(post("/banco/requests/" + requestId + "/take-charge").session(banco).with(csrf()))
            .andExpect(status().isFound());
        reload();
        mvc.perform(post("/banco/requests/" + requestId + "/propose").session(banco).with(csrf())
                .param("providerId", providerId.toString()))
            .andExpect(status().isFound());
        reload();
        UUID proposal = requests.findByIdForBanco(requestId).orElseThrow().getPendingProposalId();

        mvc.perform(get("/opt/proposals").session(beta))
            .andExpect(status().isOk())
            .andExpect(content().string(containsString("<th scope=\"col\">Erogatore</th>")))
            .andExpect(content().string(containsString(proposal.toString())))
            .andExpect(content().string(containsString(NOME_BETA)));
        mvc.perform(get("/opt/proposals").session(alpha))
            .andExpect(content().string(not(containsString(proposal.toString()))));
    }

    @Test
    void editingACentroSheetChangesQualificationButNotItsMeasures() throws Exception {
        var banco = login("operatore-banco");
        OperatorSheet centro = sheets.findAll().stream()
            .filter(s -> s.getCategory() == OperatorSheetCategory.CENTRO_PICUS).findFirst().orElseThrow();
        UUID sheetId = centro.getId();
        Set<UUID> measuresBefore = providers.findById(centro.getProviderId()).orElseThrow().getOfferedMeasureIds();

        mvc.perform(get("/banco/operators/" + sheetId + "/edit").session(banco))
            .andExpect(status().isOk())
            .andExpect(content().string(containsString("quelli del Centro PICUS")));
        mvc.perform(post("/banco/operators/" + sheetId + "/edit").session(banco).with(csrf())
                .param("qualification", "Psicologa clinica").param("remote", "true")
                .param("fullName", centro.getFullName()).param("phone", centro.getPhone())
                .param("email", centro.getEmail()))
            .andExpect(redirectedUrl("/banco/operators"));
        reload();

        assertThat(sheets.findById(sheetId).orElseThrow().getQualification()).isEqualTo("Psicologa clinica");
        assertThat(providers.findById(centro.getProviderId()).orElseThrow().getOfferedMeasureIds())
            .isEqualTo(measuresBefore);
    }

    @Test
    void editFormRendersForEveryTypologyWithTheRightContactsAndCoverage() throws Exception {
        var banco = login("operatore-banco");
        for (OperatorSheet sheet : sheets.findAll()) {
            mvc.perform(get("/banco/operators/" + sheet.getId() + "/edit").session(banco))
                .andExpect(status().isOk());
        }
        // Operatore del Banco: contatti solo in lettura; operatore dell'OPT: nome dell'OPT e contatti modificabili.
        OperatorSheet banco1 = sheets.findAll().stream()
            .filter(s -> s.getCategory() == OperatorSheetCategory.OPERATORE_DEL_BANCO).findFirst().orElseThrow();
        mvc.perform(get("/banco/operators/" + banco1.getId() + "/edit").session(banco))
            .andExpect(content().string(containsString("si cambiano dall'account")))
            .andExpect(content().string(not(containsString("name=\"email\""))));
        OperatorSheet opt = sheets.findAll().stream()
            .filter(s -> s.getCategory() == OperatorSheetCategory.OPERATORE_OPT).findFirst().orElseThrow();
        mvc.perform(get("/banco/operators/" + opt.getId() + "/edit").session(banco))
            .andExpect(content().string(containsString("OPT di appartenenza:")))
            .andExpect(content().string(containsString("name=\"email\"")))
            .andExpect(content().string(not(containsString("name=\"remote\""))));
    }

    @Test
    void unknownSheetIsNotFound() throws Exception {
        mvc.perform(get("/banco/operators/" + UUID.randomUUID() + "/edit").session(login("operatore-banco")))
            .andExpect(status().isNotFound());
    }

    @ParameterizedTest
    @CsvSource({"operatore-banco,200", "operatore-opt,403", "operatore-pagato-dal-banco,403",
        "amministratore-account,403"})
    void onlyTheBancoManagesTheSheets(String username, int expected) throws Exception {
        mvc.perform(get("/banco/operators").session(login(username)))
            .andExpect(status().is(expected));
    }

    @Test
    void postWithoutCsrfIsRejected() throws Exception {
        mvc.perform(post("/banco/operators/new").session(login("operatore-banco"))
                .param("tipo", "OPT").param("organizationId", BETA.toString()))
            .andExpect(status().isForbidden());
    }
}
