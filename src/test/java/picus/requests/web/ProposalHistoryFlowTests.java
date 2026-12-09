package picus.requests.web;

import static org.assertj.core.api.Assertions.*;
import static org.hamcrest.Matchers.*;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

import jakarta.persistence.EntityManager;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.test.web.servlet.request.RequestPostProcessor;
import org.springframework.transaction.annotation.Transactional;
import picus.catalog.api.CatalogQueryService;
import picus.requests.application.ProposalHistoryPage;
import picus.requests.domain.*;

@SpringBootTest(properties = {"spring.datasource.url=jdbc:h2:mem:proposal-history", "picus.demo.offered-measures=true"})
@AutoConfigureMockMvc
@Transactional
class ProposalHistoryFlowTests {
    static final UUID ALPHA = UUID.fromString("11111111-1111-1111-1111-111111111111");
    static final UUID A = UUID.fromString("44444444-4444-4444-4444-444444444444");
    static final UUID B = UUID.fromString("55555555-5555-5555-5555-555555555555");
    static final UUID OPERATOR = UUID.fromString("77777777-7777-7777-7777-777777777777");
    @Autowired MockMvc mvc;
    @Autowired CatalogQueryService catalog;
    @Autowired ServiceRequestRepository requests;
    @Autowired EntityManager entityManager;
    UUID requestId;

    // «Altro da definire» è offerta da OPT Beta (dichiarazione demo US-05), Centro PICUS e Operatore demo.
    UUID altro() { return catalog.activeMeasures().stream().filter(m -> m.name().equals("Altro da definire")).findFirst().orElseThrow().id(); }

    @BeforeEach void createRequest() {
        var request = new ServiceRequest(ALPHA, altro(), RecipientType.SINGOLO, "Sostegno richiesto");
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
                .with(picus.requests.TestAppointments.params())
                .param("proposalId", proposal.toString()))
            .andExpect(status().is(expectedStatus));
        flushAndClear();
    }
    /** Risposta a una proposta già chiusa: si torna al dettaglio con l'avviso e nulla cambia (#262). */
    void staleRefusal(UUID proposal) throws Exception {
        mvc.perform(post("/banco/requests/" + requestId + "/provider-refusal")
                .with(user("operatore-banco").roles("OPERATORE_BANCO")).with(csrf())
                .param("proposalId", proposal.toString()))
            .andExpect(redirectedUrl("/banco/requests/" + requestId))
            .andExpect(flash().attribute("error", endsWith("Aggiornare la pagina.")));
        flushAndClear();
    }

    @Test void firstCandidateRefusesSecondAcceptsAndBothAttemptsSurviveReload() throws Exception {
        UUID first = propose(A);
        reply("provider-refusal", first, 302);
        assertThat(reload().getStatus()).isEqualTo(RequestStatus.IN_LAVORAZIONE);
        UUID second = propose(B);
        // L'OPT Beta risponde dal proprio account: il Banco non registra l'accettazione.
        mvc.perform(post("/opt/proposals/" + requestId + "/" + second + "/accept").with(picus.requests.TestAppointments.params())
                .with(user("operatore-opt-2").roles("OPERATORE_OPT")).with(csrf()))
            .andExpect(status().isFound());
        flushAndClear();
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
            .andExpect(status().isOk()).andExpect(content().string(containsString("Centro PICUS")))
            .andExpect(content().string(containsString("OPT Beta")))
            .andExpect(content().string(containsString("Rifiutata dal candidato")));
        mvc.perform(get("/opt/requests/" + requestId).with(user("operatore-opt").roles("OPERATORE_OPT")))
            .andExpect(status().isOk()).andExpect(model().attributeDoesNotExist("proposals", "pendingProposal"))
            .andExpect(content().string(containsString("Accettata")))
            .andExpect(content().string(not(containsString("Storico delle proposte"))))
            .andExpect(content().string(not(containsString("Centro PICUS"))))
            .andExpect(content().string(not(containsString(first.toString()))));
    }

    @Test void replayedResponseDoesNotChangeNewAttemptEvenForSameProvider() throws Exception {
        UUID first = propose(A);
        reply("provider-refusal", first, 302);
        UUID second = propose(A);
        assertThat(second).isNotEqualTo(first);
        staleRefusal(first);
        reply("accept", first, 409);
        assertThat(reload().getPendingProposalId()).isEqualTo(second);
        assertThat(reload().getProposals()).extracting(RequestProposal::getStatus)
            .containsExactly(ProposalStatus.REFUSED, ProposalStatus.PENDING);
    }

    @Test void proposalFromAnotherRequestAndProviderOnlyPayloadAreRejected() throws Exception {
        UUID active = propose(A);
        var other = new ServiceRequest(ALPHA, altro(), RecipientType.NUCLEO, "Altro bisogno");
        other.takeCharge();
        UUID foreignProposal = other.proposeToProvider(B);
        requests.save(other);
        flushAndClear();
        reply("accept", foreignProposal, 409);
        mvc.perform(post("/banco/requests/" + requestId + "/accept").with(picus.requests.TestAppointments.params())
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
            .andExpect(status().isOk()).andExpect(content().string(containsString("Centro PICUS")))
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

    @Test void bancoHistoryShowsResolvedProposalsAndFiltersByOutcome() throws Exception {
        UUID first = propose(A);
        reply("provider-refusal", first, 302);
        mvc.perform(get("/banco/history").with(user("operatore-banco").roles("OPERATORE_BANCO")))
            .andExpect(status().isOk())
            .andExpect(content().string(containsString("Proposte concluse")))
            .andExpect(content().string(containsString("Rifiutata dal candidato")));
        // Il filtro «accettate» non mostra mai una proposta rifiutata dal candidato, qualunque sia lo storico demo.
        mvc.perform(get("/banco/history").param("esito", "accettate")
                .with(user("operatore-banco").roles("OPERATORE_BANCO")))
            .andExpect(status().isOk())
            .andExpect(content().string(not(containsString("Rifiutata dal candidato"))));
    }

    @Test void historyQueryPagesFiltersAndRestrictsToProvidersInTheDatabase() throws Exception {
        reply("provider-refusal", propose(A), 302);
        // B è l'erogatore di OPT Beta: risponde dal proprio account, non dal Banco.
        mvc.perform(post("/opt/proposals/" + requestId + "/" + propose(B) + "/refuse")
                .with(user("operatore-opt-2").roles("OPERATORE_OPT")).with(csrf()))
            .andExpect(status().isFound());
        flushAndClear();
        reply("provider-refusal", propose(A), 302);
        var refused = java.util.List.of(ProposalStatus.REFUSED);
        // Lo storico demo può contenere altre proposte: si contano solo quelle di questa pratica.
        java.util.function.Function<ResolvedProposalPage, java.util.List<RequestProposal>> ours = page -> page.items().stream()
            .filter(item -> item.request().getId().equals(requestId)).map(ResolvedProposalPage.Item::proposal).toList();

        var toA = requests.findResolvedProposalsTo(java.util.List.of(A), refused, 0, 1);
        assertThat(toA.items()).hasSize(1);
        assertThat(toA.hasNext()).isTrue();
        assertThat(ours.apply(requests.findResolvedProposalsTo(java.util.List.of(A), refused, 0, 50)))
            .hasSize(2).allSatisfy(p -> assertThat(p.getProviderId()).isEqualTo(A));
        assertThat(ours.apply(requests.findResolvedProposalsForBanco(java.util.List.of(ProposalStatus.ACCEPTED), 0, 50))).isEmpty();
        var all = requests.findResolvedProposalsForBanco(refused, 0, 50).items();
        assertThat(all).extracting(item -> item.proposal().getResolvedAt())
            .isSortedAccordingTo(java.util.Comparator.<java.time.Instant>reverseOrder());
        assertThat(ours.apply(new ResolvedProposalPage(all, false))).hasSize(3);
    }

    @Test void outOfRangeHistoryPagesReturnControlledOkAcrossAllThreeRoles() throws Exception {
        UUID first = propose(A);
        reply("provider-refusal", first, 302);
        UUID second = propose(B);
        mvc.perform(post("/opt/proposals/" + requestId + "/" + second + "/accept").with(picus.requests.TestAppointments.params())
                .with(user("operatore-opt-2").roles("OPERATORE_OPT")).with(csrf()))
            .andExpect(status().isFound());

        UUID lavoroId = catalog.activeMeasures().stream()
            .filter(m -> m.name().equals("Orientamento alla ricerca di lavoro"))
            .findFirst().orElseThrow().id();
        var operatorRequest = new ServiceRequest(ALPHA, lavoroId, RecipientType.SINGOLO, "Orientamento richiesto");
        operatorRequest.takeCharge();
        UUID operatorRequestId = requests.save(operatorRequest).getId();
        flushAndClear();
        mvc.perform(post("/banco/requests/" + operatorRequestId + "/propose")
                .with(user("operatore-banco").roles("OPERATORE_BANCO")).with(csrf())
                .param("providerId", OPERATOR.toString()))
            .andExpect(status().isFound());
        flushAndClear();
        UUID third = requests.findByIdForBanco(operatorRequestId).orElseThrow().getPendingProposalId();
        mvc.perform(post("/operatore/proposals/" + operatorRequestId + "/" + third + "/refuse")
                .with(user("operatore-pagato-dal-banco").roles("OPERATORE_PAGATO_DAL_BANCO")).with(csrf()))
            .andExpect(status().isFound());
        flushAndClear();

        String[] endpoints = {"/banco/history", "/opt/history", "/operatore/history"};
        RequestPostProcessor[] users = {
            user("operatore-banco").roles("OPERATORE_BANCO"),
            user("operatore-opt-2").roles("OPERATORE_OPT"),
            user("operatore-pagato-dal-banco").roles("OPERATORE_PAGATO_DAL_BANCO")
        };

        for (int i = 0; i < endpoints.length; i++) {
            String endpoint = endpoints[i];
            RequestPostProcessor actor = users[i];

            MvcResult pageZeroResult = mvc.perform(get(endpoint).param("pagina", "0").with(actor))
                .andExpect(status().isOk())
                .andReturn();
            ProposalHistoryPage pageZero = (ProposalHistoryPage) pageZeroResult.getModelAndView().getModel().get("history");
            assertThat(pageZero.page()).isZero();
            assertThat(pageZero.rows()).isNotEmpty();

            for (String invalidPage : new String[]{"-1", "abc"}) {
                MvcResult invalidResult = mvc.perform(get(endpoint).param("pagina", invalidPage).with(actor))
                    .andExpect(status().isOk())
                    .andReturn();
                ProposalHistoryPage normalized = (ProposalHistoryPage) invalidResult.getModelAndView().getModel().get("history");
                assertThat(normalized.page()).isZero();
                assertThat(normalized.rows()).isEqualTo(pageZero.rows());

                String html = invalidResult.getResponse().getContentAsString();
                if (endpoint.equals("/banco/history")) {
                    assertThat(html)
                        .contains("Altro da definire", "Centro PICUS", "OPT Beta",
                            "Operatore demo del Banco", "Orientamento alla ricerca di lavoro",
                            "Rifiutata dal candidato", "Accettata");
                } else if (endpoint.equals("/opt/history")) {
                    assertThat(html)
                        .contains("Altro da definire", "Accettata")
                        .doesNotContain("Orientamento alla ricerca di lavoro", "Rifiutata dal candidato");
                } else {
                    assertThat(html)
                        .contains("Orientamento alla ricerca di lavoro", "Rifiutata dal candidato")
                        .doesNotContain("Altro da definire", "Accettata");
                }
            }

            for (String hugePage : new String[]{"100000000", "2147483647", "999999999999"}) {
                MvcResult emptyNoFilter = mvc.perform(get(endpoint).param("pagina", hugePage).with(actor))
                    .andExpect(status().isOk())
                    .andExpect(content().string(containsString("Nessuna proposta in questa pagina.")))
                    .andExpect(content().string(containsString("Prima pagina")))
                    .andExpect(content().string(not(containsString("Nessuna proposta conclusa"))))
                    .andExpect(content().string(not(containsString("Nessuna proposta ricevuta è ancora conclusa."))))
                    .andExpect(content().string(not(containsString("Meno recenti"))))
                    .andReturn();
                ProposalHistoryPage emptyPage = (ProposalHistoryPage) emptyNoFilter.getModelAndView().getModel().get("history");
                assertThat(emptyPage.rows()).isEmpty();
                assertThat(emptyPage.hasNext()).isFalse();
                assertThat(emptyPage.page()).isPositive();

                MvcResult emptyFiltered = mvc.perform(get(endpoint)
                        .param("pagina", hugePage)
                        .param("esito", "accettate")
                        .with(actor))
                    .andExpect(status().isOk())
                    .andExpect(content().string(containsString("Nessuna proposta in questa pagina.")))
                    .andExpect(content().string(containsString("Prima pagina")))
                    .andExpect(content().string(containsString("esito=accettate")))
                    .andExpect(content().string(not(containsString("Meno recenti"))))
                    .andReturn();
                ProposalHistoryPage filteredPage = (ProposalHistoryPage) emptyFiltered.getModelAndView().getModel().get("history");
                assertThat(filteredPage.rows()).isEmpty();
                assertThat(filteredPage.hasNext()).isFalse();
                assertThat(filteredPage.page()).isPositive();
            }
        }

        // L'isolamento dell'erogatore resta intatto: OPT Alpha non ha proposte ricevute concluse.
        MvcResult alphaHistory = mvc.perform(get("/opt/history").param("pagina", "0")
                .with(user("operatore-opt").roles("OPERATORE_OPT")))
            .andExpect(status().isOk())
            .andExpect(content().string(containsString("Nessuna proposta ricevuta è ancora conclusa.")))
            .andExpect(content().string(not(containsString("Rifiutata dal candidato"))))
            .andReturn();
        assertThat(((ProposalHistoryPage) alphaHistory.getModelAndView().getModel().get("history")).rows()).isEmpty();

        MvcResult alphaFiltered = mvc.perform(get("/opt/history").param("pagina", "0").param("esito", "rifiutate")
                .with(user("operatore-opt").roles("OPERATORE_OPT")))
            .andExpect(status().isOk())
            .andExpect(content().string(containsString("Nessuna proposta con questo esito.")))
            .andExpect(content().string(not(containsString("Rifiutata dal candidato"))))
            .andReturn();
        assertThat(((ProposalHistoryPage) alphaFiltered.getModelAndView().getModel().get("history")).rows()).isEmpty();
    }

    @Test void sameAttemptCannotBeAnsweredTwice() throws Exception {
        UUID active = propose(A);
        reply("accept", active, 302);
        staleRefusal(active);
        assertThat(reload().getProposals().getFirst().getStatus()).isEqualTo(ProposalStatus.ACCEPTED);
        assertThat(reload().getStatus()).isEqualTo(RequestStatus.ACCETTATA);
    }
    @Test void candidatesComeFromProviderApiAndUnknownCandidateCannotBeSubmitted() throws Exception {
        mvc.perform(get("/banco/requests/" + requestId).with(user("operatore-banco").roles("OPERATORE_BANCO")))
            .andExpect(status().isOk())
            .andExpect(content().string(containsString("Centro PICUS")))
            .andExpect(content().string(containsString("OPT Beta")))
            .andExpect(content().string(containsString("Operatore demo del Banco")));
        mvc.perform(post("/banco/requests/" + requestId + "/propose")
                .with(user("operatore-banco").roles("OPERATORE_BANCO")).with(csrf())
                .param("providerId", UUID.randomUUID().toString()))
            .andExpect(status().is3xxRedirection())
            .andExpect(flash().attribute("error", containsString("erogatore")));
        flushAndClear();
        assertThat(reload().getProposals()).isEmpty();
    }

    @Test void knownProviderIsRejectedWhenItDoesNotOfferTheRequestMeasure() throws Exception {
        var other = new ServiceRequest(ALPHA, UUID.randomUUID(), RecipientType.SINGOLO, "Misura senza erogatori");
        other.takeCharge();
        UUID otherId = requests.save(other).getId();
        flushAndClear();
        mvc.perform(get("/banco/requests/" + otherId).with(user("operatore-banco").roles("OPERATORE_BANCO")))
            .andExpect(status().isOk())
            .andExpect(content().string(containsString("Nessun erogatore disponibile per questa misura.")))
            .andExpect(content().string(not(containsString("Registra proposta"))));
        mvc.perform(post("/banco/requests/" + otherId + "/propose")
                .with(user("operatore-banco").roles("OPERATORE_BANCO")).with(csrf()).param("providerId", A.toString()))
            .andExpect(status().is3xxRedirection())
            .andExpect(flash().attribute("error", containsString("erogatore")));
        flushAndClear();
        assertThat(requests.findByIdForBanco(otherId).orElseThrow().getProposals()).isEmpty();
        assertThat(requests.findByIdForBanco(otherId).orElseThrow().getStatus()).isEqualTo(RequestStatus.IN_LAVORAZIONE);
    }

    @Test void candidateSearchFiltersTheProviderTable() throws Exception {
        mvc.perform(get("/banco/requests/" + requestId).param("q", "opt beta")
                .with(user("operatore-banco").roles("OPERATORE_BANCO")))
            .andExpect(status().isOk())
            .andExpect(content().string(containsString("OPT Beta")))
            // "Centro PICUS" resta tra le opzioni del filtro per tipo: si controlla la riga del candidato.
            .andExpect(content().string(not(containsString(">Centro PICUS</label>"))))
            .andExpect(content().string(not(containsString("Operatore demo del Banco"))))
            .andExpect(content().string(containsString("Registra proposta")));
        mvc.perform(get("/banco/requests/" + requestId).param("q", "zzz-nessuno")
                .with(user("operatore-banco").roles("OPERATORE_BANCO")))
            .andExpect(status().isOk())
            .andExpect(content().string(containsString("Nessun erogatore corrisponde alla ricerca.")))
            .andExpect(content().string(not(containsString("Registra proposta"))));
    }

}
