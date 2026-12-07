package picus.requests.web;

import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.matchesPattern;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.RequestPostProcessor;
import org.springframework.transaction.annotation.Transactional;
import picus.catalog.api.CatalogQueryService;
import picus.requests.domain.RecipientType;
import picus.requests.domain.ServiceRequest;
import picus.requests.domain.ServiceRequestRepository;

/** US-31: nella tabella dei candidati il Banco vede capacità dichiarata e pratiche in carico, contate dalla query reale. */
@SpringBootTest(properties = {"spring.datasource.url=jdbc:h2:mem:candidate-load", "picus.demo.offered-measures=true"})
@AutoConfigureMockMvc
@Transactional
class CandidateLoadFlowTests {
    static final UUID ALPHA = UUID.fromString("11111111-1111-1111-1111-111111111111");
    static final String CENTRO = "44444444-4444-4444-4444-444444444444";
    static final RequestPostProcessor BANCO = user("operatore-banco").roles("OPERATORE_BANCO");
    @Autowired MockMvc mvc;
    @Autowired CatalogQueryService catalog;
    @Autowired ServiceRequestRepository requests;

    // «Altro da definire» è dichiarata dall'OPT Beta (US-05) e offerta anche dal Centro PICUS.
    UUID requestInProgress() throws Exception {
        UUID altro = catalog.activeMeasures().stream()
            .filter(m -> m.name().equals("Altro da definire")).findFirst().orElseThrow().id();
        UUID id = requests.save(new ServiceRequest(ALPHA, altro, RecipientType.SINGOLO, "Nota di prova")).getId();
        mvc.perform(post("/banco/requests/" + id + "/take-charge").with(BANCO).with(csrf()))
            .andExpect(status().isFound());
        return id;
    }

    /** La riga del Centro PICUS contiene il testo atteso prima della sua chiusura. */
    static String centroRowWith(String text) {
        return "(?s).*value=\"" + CENTRO + "\"(?:(?!</tr>).)*" + text + ".*";
    }

    @Test
    void tableShowsDeclaredSlotsForTheOptAndNoneForTheCentro() throws Exception {
        mvc.perform(get("/banco/requests/" + requestInProgress()).with(BANCO))
            .andExpect(status().isOk())
            .andExpect(content().string(containsString("Capacità")))
            .andExpect(content().string(containsString("<ul class=\"fasce\">")))
            .andExpect(content().string(matchesPattern(centroRowWith("Non dichiarata"))))
            .andExpect(content().string(matchesPattern(centroRowWith("Accettate: 0"))));
    }

    @Test
    void pendingThenAcceptedProposalIsCountedForTheCandidate() throws Exception {
        UUID first = requestInProgress();
        mvc.perform(post("/banco/requests/" + first + "/propose").param("providerId", CENTRO).with(BANCO).with(csrf()))
            .andExpect(status().isFound());

        UUID second = requestInProgress();
        mvc.perform(get("/banco/requests/" + second).with(BANCO))
            .andExpect(status().isOk())
            .andExpect(content().string(matchesPattern(centroRowWith("In attesa: 1"))));

        UUID proposal = requests.findByIdForBanco(first).orElseThrow().getPendingProposalId();
        mvc.perform(post("/banco/requests/" + first + "/accept").param("proposalId", proposal.toString())
                .with(picus.requests.TestAppointments.params())
                .with(BANCO).with(csrf()))
            .andExpect(status().isFound());

        mvc.perform(get("/banco/requests/" + second).with(BANCO))
            .andExpect(status().isOk())
            .andExpect(content().string(matchesPattern(centroRowWith("Accettate: 1"))))
            .andExpect(content().string(matchesPattern(centroRowWith("In attesa: 0"))));
    }
}
