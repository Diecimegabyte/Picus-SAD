package picus.requests.web;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.not;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import jakarta.persistence.EntityManager;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;
import picus.catalog.api.CatalogQueryService;
import picus.requests.domain.RequestStatus;
import picus.requests.domain.ServiceRequestRepository;

/**
 * Regressione: l'OPT Alpha chiede «Sostegno scolastico», l'OPT Beta lo dichiara con fasce (US-05) e deve comparire
 * come candidata e ricevere la proposta nella propria area.
 */
@SpringBootTest(properties = {"spring.datasource.url=jdbc:h2:mem:opt-candidate-flow", "picus.demo.offered-measures=true"})
@AutoConfigureMockMvc
@Transactional
class OptCandidateFlowTests {
    static final UUID OPT_ALPHA_PROFILE = UUID.fromString("66666666-6666-6666-6666-666666666666");
    static final UUID OPT_BETA_PROFILE = UUID.fromString("55555555-5555-5555-5555-555555555555");
    @Autowired MockMvc mvc;
    @Autowired CatalogQueryService catalog;
    @Autowired ServiceRequestRepository requests;
    @Autowired EntityManager entityManager;

    @Test
    void optDeclaringTheMeasureIsSuggestedToTheBancoAndAnswersFromItsArea() throws Exception {
        UUID measure = catalog.activeMeasures().stream().filter(m -> m.name().equals("Sostegno scolastico"))
            .findFirst().orElseThrow().id();
        var submitted = mvc.perform(post("/opt/requests").with(user("operatore-opt").roles("OPERATORE_OPT")).with(csrf())
                .param("measureId", measure.toString()).param("recipientType", "SINGOLO")
                .param("note", "Studente delle superiori, richiesta di sostegno scolastico"))
            .andExpect(status().isFound()).andReturn();
        UUID requestId = UUID.fromString(submitted.getResponse().getRedirectedUrl().substring("/opt/requests/".length()));
        flushAndClear();

        mvc.perform(post("/banco/requests/" + requestId + "/take-charge")
                .with(user("operatore-banco").roles("OPERATORE_BANCO")).with(csrf()))
            .andExpect(status().isFound());
        flushAndClear();
        mvc.perform(get("/banco/requests/" + requestId).with(user("operatore-banco").roles("OPERATORE_BANCO")))
            .andExpect(status().isOk())
            .andExpect(content().string(containsString("OPT Beta")))
            .andExpect(content().string(containsString("value=\"" + OPT_BETA_PROFILE + "\"")))
            .andExpect(content().string(not(containsString("value=\"" + OPT_ALPHA_PROFILE + "\""))));

        mvc.perform(post("/banco/requests/" + requestId + "/propose")
                .with(user("operatore-banco").roles("OPERATORE_BANCO")).with(csrf())
                .param("providerId", OPT_BETA_PROFILE.toString()))
            .andExpect(status().isFound());
        flushAndClear();
        UUID proposal = requests.findByIdForBanco(requestId).orElseThrow().getPendingProposalId();

        mvc.perform(get("/opt/proposals").with(user("operatore-opt-2").roles("OPERATORE_OPT")))
            .andExpect(status().isOk())
            .andExpect(content().string(containsString(proposal.toString())));
        mvc.perform(post("/opt/proposals/" + requestId + "/" + proposal + "/accept").with(picus.requests.TestAppointments.params())
                .with(user("operatore-opt-2").roles("OPERATORE_OPT")).with(csrf()))
            .andExpect(status().isFound());
        flushAndClear();
        assertThat(requests.findByIdForBanco(requestId).orElseThrow().getStatus()).isEqualTo(RequestStatus.ACCETTATA);
    }

    void flushAndClear() { entityManager.flush(); entityManager.clear(); }
}
