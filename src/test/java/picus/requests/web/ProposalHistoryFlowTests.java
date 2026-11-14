package picus.requests.web;

import static org.assertj.core.api.Assertions.*;
import static org.hamcrest.Matchers.*;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

import jakarta.persistence.EntityManager;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Import;
import org.springframework.context.annotation.Primary;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;
import picus.requests.application.DemoRequestReferences;
import picus.requests.domain.*;

@SpringBootTest(properties = "spring.datasource.url=jdbc:h2:mem:proposal-history")
@AutoConfigureMockMvc
@Transactional
@Import(ProposalHistoryFlowTests.Candidates.class)
class ProposalHistoryFlowTests {
    static final UUID ALPHA = UUID.fromString("11111111-1111-1111-1111-111111111111");
    static final UUID A = DemoRequestReferences.PROVIDER_ID;
    static final UUID B = UUID.fromString("55555555-5555-5555-5555-555555555555");
    @Autowired MockMvc mvc;
    @Autowired ServiceRequestRepository requests;
    @Autowired EntityManager entityManager;
    UUID requestId;

    // Due candidati solo nei dati del test: l'integrazione con providers.api è un passo successivo.
    @TestConfiguration
    static class Candidates {
        @Bean @Primary
        DemoRequestReferences candidates() {
            return new DemoRequestReferences() {
                @Override public List<Option> providers() { return List.of(new Option(A, "Candidato A"), new Option(B, "Candidato B")); }
                @Override public boolean hasProvider(UUID id) { return A.equals(id) || B.equals(id); }
            };
        }
    }

    @BeforeEach void createRequest() {
        var request = new ServiceRequest(ALPHA, DemoRequestReferences.MEASURE_ID, RecipientType.SINGOLO, "Sostegno richiesto");
        request.takeCharge();
        requestId = requests.save(request).getId();
        flushAndClear();
    }

    void flushAndClear() { entityManager.flush(); entityManager.clear(); }
    ServiceRequest reload() { return requests.findByIdForBanco(requestId).orElseThrow(); }
    UUID propose(UUID provider) throws Exception {
        mvc.perform(post("/banco/requests/" + requestId + "/propose")
                .with(user("operatore-banco").roles("OPERATORE_BANCO")).with(csrf())
                .param("providerId", provider.toString()))
            .andExpect(status().isFound());
        flushAndClear();
        return reload().getPendingProposalId();
    }
    void reply(String action, UUID proposal, int expectedStatus) throws Exception {
        mvc.perform(post("/banco/requests/" + requestId + "/" + action)
                .with(user("operatore-banco").roles("OPERATORE_BANCO")).with(csrf())
                .param("proposalId", proposal.toString()))
            .andExpect(status().is(expectedStatus));
        flushAndClear();
    }

    @Test void firstCandidateRefusesSecondAcceptsAndBothAttemptsSurviveReload() throws Exception {
        UUID first = propose(A);
        reply("provider-refusal", first, 302);
        assertThat(reload().getStatus()).isEqualTo(RequestStatus.IN_LAVORAZIONE);
        UUID second = propose(B);
        reply("accept", second, 302);
        var request = reload();
        assertThat(request.getStatus()).isEqualTo(RequestStatus.ACCETTATA);
        assertThat(request.getPendingProposalId()).isNull();
        assertThat(request.getProposals()).extracting(RequestProposal::getId).containsExactly(first, second);
        assertThat(request.getProposals()).extracting(RequestProposal::getProviderId).containsExactly(A, B);
        assertThat(request.getProposals()).extracting(RequestProposal::getStatus)
            .containsExactly(ProposalStatus.REFUSED, ProposalStatus.ACCEPTED);
        assertThat(request.getProposals()).allSatisfy(p -> {
            assertThat(p.getProposedAt()).isNotNull();
            assertThat(p.getResolvedAt()).isAfterOrEqualTo(p.getProposedAt());
        });
        mvc.perform(get("/banco/requests/" + requestId).with(user("operatore-banco").roles("OPERATORE_BANCO")))
            .andExpect(status().isOk()).andExpect(content().string(containsString("Candidato A")))
            .andExpect(content().string(containsString("Candidato B")))
            .andExpect(content().string(containsString("Rifiutata dal candidato")));
        mvc.perform(get("/opt/requests/" + requestId).with(user("operatore-opt").roles("OPERATORE_OPT")))
            .andExpect(status().isOk()).andExpect(model().attributeDoesNotExist("proposals", "pendingProposal"))
            .andExpect(content().string(containsString("ACCETTATA")))
            .andExpect(content().string(not(containsString("Storico delle proposte"))))
            .andExpect(content().string(not(containsString("Candidato A"))))
            .andExpect(content().string(not(containsString(first.toString()))));
    }

    @Test void replayedResponseDoesNotChangeNewAttemptEvenForSameProvider() throws Exception {
        UUID first = propose(A);
        reply("provider-refusal", first, 302);
        UUID second = propose(A);
        assertThat(second).isNotEqualTo(first);
        reply("provider-refusal", first, 409);
        reply("accept", first, 409);
        assertThat(reload().getPendingProposalId()).isEqualTo(second);
        assertThat(reload().getProposals()).extracting(RequestProposal::getStatus)
            .containsExactly(ProposalStatus.REFUSED, ProposalStatus.PENDING);
    }

    @Test void proposalFromAnotherRequestAndProviderOnlyPayloadAreRejected() throws Exception {
        UUID active = propose(A);
        var other = new ServiceRequest(ALPHA, DemoRequestReferences.MEASURE_ID, RecipientType.NUCLEO, "Altro bisogno");
        other.takeCharge();
        UUID foreignProposal = other.proposeToProvider(B);
        requests.save(other);
        flushAndClear();
        reply("accept", foreignProposal, 409);
        mvc.perform(post("/banco/requests/" + requestId + "/accept")
                .with(user("operatore-banco").roles("OPERATORE_BANCO")).with(csrf()).param("providerId", A.toString()))
            .andExpect(status().isBadRequest());
        assertThat(reload().getPendingProposalId()).isEqualTo(active);
        assertThat(reload().getStatus()).isEqualTo(RequestStatus.IN_LAVORAZIONE);
    }

    @Test void bancoPageShowsOnlyActionsAllowedByPendingProposal() throws Exception {
        mvc.perform(get("/banco/requests/" + requestId).with(user("operatore-banco").roles("OPERATORE_BANCO")))
            .andExpect(status().isOk()).andExpect(content().string(containsString("Registra proposta")))
            .andExpect(content().string(not(containsString("Registra accettazione"))));
        UUID active = propose(A);
        mvc.perform(get("/banco/requests/" + requestId).with(user("operatore-banco").roles("OPERATORE_BANCO")))
            .andExpect(status().isOk()).andExpect(content().string(containsString("Candidato A")))
            .andExpect(content().string(containsString(active.toString())))
            .andExpect(content().string(not(containsString("Registra proposta"))))
            .andExpect(content().string(containsString("Registra accettazione")));
    }

    @Test void finalRejectionClosesPendingAttemptAndHistoryRemains() throws Exception {
        UUID active = propose(A);
        mvc.perform(post("/banco/requests/" + requestId + "/reject")
                .with(user("operatore-banco").roles("OPERATORE_BANCO")).with(csrf()).param("reason", "Nessuna soluzione"))
            .andExpect(status().isFound());
        flushAndClear();
        assertThat(reload().getStatus()).isEqualTo(RequestStatus.RIFIUTATA);
        assertThat(reload().getPendingProposalId()).isNull();
        assertThat(reload().getProposals()).extracting(RequestProposal::getId).containsExactly(active);
        assertThat(reload().getProposals().getFirst().getStatus()).isEqualTo(ProposalStatus.CANCELLED);
    }

    @Test void sameAttemptCannotBeAnsweredTwice() throws Exception {
        UUID active = propose(A);
        reply("accept", active, 302);
        reply("provider-refusal", active, 409);
        assertThat(reload().getProposals().getFirst().getStatus()).isEqualTo(ProposalStatus.ACCEPTED);
        assertThat(reload().getStatus()).isEqualTo(RequestStatus.ACCETTATA);
    }
}
