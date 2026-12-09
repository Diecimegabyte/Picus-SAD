package picus.requests.web;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.containsString;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.flash;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.redirectedUrl;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import jakarta.persistence.EntityManager;
import java.time.Instant;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;
import org.springframework.transaction.annotation.Transactional;
import picus.catalog.api.CatalogQueryService;
import picus.requests.TestAppointments;
import picus.requests.domain.RecipientType;
import picus.requests.domain.RequestStatus;
import picus.requests.domain.ServiceRequest;
import picus.requests.domain.ServiceRequestRepository;

/**
 * Azioni del Banco da una pagina scaduta, cioè dopo che un'altra scheda o un altro operatore ha già cambiato la
 * richiesta (#262). Si torna alla coda o al dettaglio con un avviso, non a una pagina di solo testo con 409.
 */
@SpringBootTest(properties = "spring.datasource.url=jdbc:h2:mem:banco-conflicts")
@AutoConfigureMockMvc
@Transactional
class BancoConflictFlowTests {

    static final UUID ALPHA = UUID.fromString("11111111-1111-1111-1111-111111111111");
    // Centro PICUS: non ha un account, quindi le sue risposte le registra il Banco.
    static final UUID CENTRO = UUID.fromString("44444444-4444-4444-4444-444444444444");

    @Autowired MockMvc mvc;
    @Autowired CatalogQueryService catalog;
    @Autowired ServiceRequestRepository repository;
    @Autowired EntityManager em;

    UUID id;

    /** Prima della coda: le richieste demo sono più recenti. */
    @BeforeEach void oldestInQueue() {
        UUID altro = catalog.activeMeasures().stream().filter(m -> m.name().equals("Altro da definire"))
            .findFirst().orElseThrow().id();
        var request = new ServiceRequest(ALPHA, altro, RecipientType.SINGOLO, "Richiesta del conflitto");
        em.persist(request);
        em.flush();
        id = request.getId();
        em.createNativeQuery("update service_requests set created_at = :date where id = :id")
            .setParameter("date", Instant.parse("2026-01-01T09:00:00Z")).setParameter("id", id).executeUpdate();
        em.clear();
    }

    MockHttpServletRequestBuilder banco(String action) {
        return post("/banco/requests/" + id + "/" + action)
            .with(user("operatore-banco").roles("OPERATORE_BANCO")).with(csrf());
    }

    UUID pendingProposal() {
        return repository.findByIdForBanco(id).orElseThrow().getPendingProposalId();
    }

    /** La pagina di destinazione mostra l'avviso nel riquadro di errore del layout. */
    void showsAlert(String page, MvcResult redirect, String message) throws Exception {
        mvc.perform(get(page).with(user("operatore-banco").roles("OPERATORE_BANCO")).flashAttrs(redirect.getFlashMap()))
            .andExpect(status().isOk())
            .andExpect(content().string(containsString("role=\"alert\"")))
            .andExpect(content().string(containsString(message)));
    }

    @Test void takingChargeFromAStaleQueueReturnsToTheQueueWithAWarning() throws Exception {
        mvc.perform(banco("take-charge")).andExpect(redirectedUrl("/banco/requests/" + id));

        MvcResult stale = mvc.perform(banco("take-charge"))
            .andExpect(status().isFound())
            .andExpect(redirectedUrl("/banco/requests"))
            .andExpect(flash().attribute("error", "La richiesta è già stata presa in carico."))
            .andReturn();

        showsAlert("/banco/requests", stale, "La richiesta è già stata presa in carico.");
        assertThat(repository.findByIdForBanco(id).orElseThrow().getStatus()).isEqualTo(RequestStatus.IN_LAVORAZIONE);
    }

    @Test void aSecondProposalWhileOneIsOpenKeepsTheFirstAndWarns() throws Exception {
        mvc.perform(banco("take-charge"));
        mvc.perform(banco("propose").param("providerId", CENTRO.toString())).andExpect(flash().attributeExists("success"));
        UUID first = pendingProposal();

        MvcResult stale = mvc.perform(banco("propose").param("providerId", CENTRO.toString()))
            .andExpect(redirectedUrl("/banco/requests/" + id))
            .andExpect(flash().attribute("error", "Esiste già una proposta in attesa di risposta."))
            .andReturn();

        showsAlert("/banco/requests/" + id, stale, "Esiste già una proposta in attesa di risposta.");
        assertThat(pendingProposal()).isEqualTo(first);
        assertThat(repository.findByIdForBanco(id).orElseThrow().getProposals()).hasSize(1);
    }

    @Test void recordingARefusalForAClosedProposalWarns() throws Exception {
        mvc.perform(banco("take-charge"));
        mvc.perform(banco("propose").param("providerId", CENTRO.toString()));
        UUID proposal = pendingProposal();
        mvc.perform(banco("provider-refusal").param("proposalId", proposal.toString()))
            .andExpect(flash().attributeExists("success"));

        mvc.perform(banco("provider-refusal").param("proposalId", proposal.toString()))
            .andExpect(redirectedUrl("/banco/requests/" + id))
            .andExpect(flash().attribute("error", "La risposta non corrisponde alla proposta aperta. Aggiornare la pagina."));
    }

    @Test void rejectingARequestAlreadyAcceptedWarnsAndKeepsTheAcceptance() throws Exception {
        mvc.perform(banco("take-charge"));
        mvc.perform(banco("propose").param("providerId", CENTRO.toString()));
        mvc.perform(banco("accept").with(TestAppointments.params()).param("proposalId", pendingProposal().toString()))
            .andExpect(flash().attributeExists("success"));

        MvcResult stale = mvc.perform(banco("reject").param("reason", "Chiusura dalla scheda vecchia"))
            .andExpect(redirectedUrl("/banco/requests/" + id))
            .andExpect(flash().attribute("error", "La richiesta ha cambiato stato nel frattempo. Aggiornare la pagina."))
            .andReturn();

        showsAlert("/banco/requests/" + id, stale, "La richiesta ha cambiato stato nel frattempo.");
        assertThat(repository.findByIdForBanco(id).orElseThrow().getStatus()).isEqualTo(RequestStatus.ACCETTATA);
    }
}
