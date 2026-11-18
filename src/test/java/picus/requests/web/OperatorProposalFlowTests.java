package picus.requests.web;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.not;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestBuilders.formLogin;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

import jakarta.persistence.EntityManager;
import java.time.LocalDate;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;
import picus.catalog.api.CatalogQueryService;
import picus.identity.domain.Role;
import picus.identity.domain.UserAccount;
import picus.identity.domain.UserAccountRepository;
import picus.providers.api.ProviderQueryService;
import picus.requests.domain.*;

/** Login reali, database e template: proposte personali, appuntamento ed esito OPT. */
@SpringBootTest(properties = "spring.datasource.url=jdbc:h2:mem:operator-proposals")
@AutoConfigureMockMvc
@Transactional
class OperatorProposalFlowTests {
    static final UUID ALPHA = UUID.fromString("11111111-1111-1111-1111-111111111111");
    static final UUID EXTERNAL = UUID.fromString("77777777-7777-7777-7777-777777777777");
    static final UUID INTERNAL = UUID.fromString("99999999-9999-9999-9999-999999999999");
    static final UUID NEIGHBOR = UUID.fromString("88888888-8888-8888-8888-888888888888");
    static final String LOCATION = "Sportello PICUS — sala colloqui";
    final String future = LocalDate.now(ZoneId.of("Europe/Rome")).plusDays(7) + "T10:30";
    @Autowired MockMvc mvc;
    @Autowired ServiceRequestRepository requests;
    @Autowired OutcomeNotificationRepository notifications;
    @Autowired CatalogQueryService catalog;
    @Autowired ProviderQueryService providers;
    @Autowired UserAccountRepository accounts;
    @Autowired EntityManager em;

    MockHttpSession login(String username) throws Exception {
        return (MockHttpSession) mvc.perform(formLogin().user(username).password("picus-demo"))
            .andExpect(status().isFound()).andReturn().getRequest().getSession();
    }

    UUID psychology() {
        return catalog.activeMeasures().stream().filter(m -> m.name().equals("Sostegno psicologico"))
            .findFirst().orElseThrow().id();
    }

    UUID submitAndTakeCharge() throws Exception {
        var result = mvc.perform(post("/opt/requests").session(login("operatore-opt")).with(csrf())
                .param("measureId", psychology().toString()).param("recipientType", "SINGOLO")
                .param("note", "Richiesta di colloqui di sostegno"))
            .andExpect(status().isFound()).andReturn();
        UUID id = UUID.fromString(result.getResponse().getRedirectedUrl().substring("/opt/requests/".length()));
        mvc.perform(post("/banco/requests/" + id + "/take-charge")
                .session(login("operatore-banco")).with(csrf())).andExpect(status().isFound());
        reload();
        return id;
    }

    UUID propose(UUID id, UUID provider, boolean appointment) throws Exception {
        var call = post("/banco/requests/" + id + "/propose").session(login("operatore-banco")).with(csrf())
            .param("providerId", provider.toString());
        if (appointment) { call.param("appointmentAt", future).param("appointmentLocation", LOCATION); }
        mvc.perform(call).andExpect(status().isFound()).andExpect(flash().attributeCount(0));
        reload();
        return requests.findByIdForBanco(id).orElseThrow().getPendingProposalId();
    }

    String action(UUID id, UUID proposal, String action) {
        return "/operatore/proposals/" + id + "/" + proposal + "/" + action;
    }
    void reload() { em.flush(); em.clear(); }

    @ParameterizedTest
    @CsvSource({"operatore-pagato-dal-banco,77777777-7777-7777-7777-777777777777,operatore-interno",
        "operatore-interno,99999999-9999-9999-9999-999999999999,operatore-pagato-dal-banco"})
    void bancoToInternalOrExternalOperatorToAcceptedAppointmentAndOptNotification(
            String username, UUID providerId, String otherUsername) throws Exception {
        UUID id = submitAndTakeCharge();
        UUID proposalId = propose(id, providerId, true);
        var operator = login(username);
        mvc.perform(get("/operatore").session(operator)).andExpect(status().isOk())
            .andExpect(content().string(containsString(id.toString())))
            .andExpect(content().string(containsString(LOCATION)))
            .andExpect(content().string(containsString("Accetta e conferma appuntamento")));
        mvc.perform(get("/operatore").session(login(otherUsername))).andExpect(status().isOk())
            .andExpect(content().string(not(containsString(id.toString()))));
        mvc.perform(get("/opt/requests/" + id).session(login("operatore-opt"))).andExpect(status().isOk())
            .andExpect(content().string(not(containsString(LOCATION))));
        mvc.perform(post(action(id, proposalId, "accept")).session(operator).with(csrf()))
            .andExpect(redirectedUrl("/operatore")).andExpect(flash().attributeExists("message"));
        reload();
        var stored = requests.findByIdForBanco(id).orElseThrow();
        assertThat(stored.getStatus()).isEqualTo(RequestStatus.ACCETTATA);
        assertThat(stored.getPendingProposalId()).isNull();
        assertThat(stored.acceptedAppointment().getLocation()).isEqualTo(LOCATION);
        assertThat(stored.acceptedAppointment().getScheduledAt()).isEqualTo(
            java.time.LocalDateTime.parse(future).atZone(ZoneId.of("Europe/Rome")).toInstant());
        assertThat(notifications.findByOrganizationId(ALPHA)).hasSize(1);
        mvc.perform(get("/opt/requests/" + id).session(login("operatore-opt"))).andExpect(status().isOk())
            .andExpect(content().string(containsString("Appuntamento confermato")))
            .andExpect(content().string(containsString(LOCATION)))
            .andExpect(content().string(containsString(LocalDate.parse(future.substring(0,10))
                .format(DateTimeFormatter.ofPattern("dd/MM/yyyy")) + " 10:30")))
            .andExpect(content().string(not(containsString(proposalId.toString()))));
        mvc.perform(get("/opt/requests/" + id).session(login("operatore-opt-2"))).andExpect(status().isNotFound());
        mvc.perform(get("/opt/notifications").session(login("operatore-opt")))
            .andExpect(status().isOk()).andExpect(model().attribute("unseenCount", 1L));
        mvc.perform(get("/operatore").session(operator)).andExpect(status().isOk())
            .andExpect(content().string(not(containsString("Accetta e conferma appuntamento"))));
        mvc.perform(post(action(id, proposalId, "accept")).session(operator).with(csrf())).andExpect(status().isConflict());
        mvc.perform(post("/banco/requests/" + id + "/accept").session(login("operatore-banco"))
                .with(csrf()).param("proposalId", proposalId.toString())).andExpect(status().isConflict());
        assertThat(notifications.findByOrganizationId(ALPHA)).hasSize(1);
    }

    @Test
    void operatorMustCompleteAppointmentIfBancoLeftItToBeAgreed() throws Exception {
        UUID id = submitAndTakeCharge(), proposalId = propose(id, EXTERNAL, false);
        var operator = login("operatore-pagato-dal-banco");
        mvc.perform(post(action(id, proposalId, "accept")).session(operator).with(csrf()))
            .andExpect(status().isFound()).andExpect(flash().attributeExists("error"));
        reload();
        assertThat(requests.findByIdForBanco(id).orElseThrow().getStatus()).isEqualTo(RequestStatus.IN_LAVORAZIONE);
        assertThat(notifications.findByOrganizationId(ALPHA)).isEmpty();
        mvc.perform(post(action(id, proposalId, "accept")).session(operator).with(csrf())
                .param("appointmentAt", future).param("appointmentLocation", "Videochiamata PICUS"))
            .andExpect(status().isFound()).andExpect(flash().attributeExists("message"));
        reload();
        assertThat(requests.findByIdForBanco(id).orElseThrow().acceptedAppointment().getLocation())
            .isEqualTo("Videochiamata PICUS");
    }

    @Test
    void foreignAndUnknownProposalsAreUniformlyHiddenAndCannotBeAnswered() throws Exception {
        UUID id = submitAndTakeCharge(), proposalId = propose(id, EXTERNAL, true);
        var stranger = login("operatore-interno");
        for (String response : new String[]{"accept", "refuse"}) {
            mvc.perform(post(action(id, proposalId, response)).session(stranger).with(csrf())
                    .param("providerId", EXTERNAL.toString()))
                .andExpect(status().isNotFound()).andExpect(content().string("Richiesta non trovata."));
            mvc.perform(post(action(id, UUID.randomUUID(), response)).session(stranger).with(csrf()))
                .andExpect(status().isNotFound()).andExpect(content().string("Richiesta non trovata."));
        }
        var operator = login("operatore-pagato-dal-banco");
        mvc.perform(post(action(UUID.randomUUID(), proposalId, "accept")).session(operator).with(csrf()))
            .andExpect(status().isNotFound());
        reload();
        assertThat(requests.findByIdForBanco(id).orElseThrow().getPendingProposalId()).isEqualTo(proposalId);
    }

    @Test
    void refusalAndReproposalKeepOnlyPersonalHistoryAndRejectObsoleteAnswers() throws Exception {
        UUID id = submitAndTakeCharge(), old = propose(id, EXTERNAL, true);
        var external = login("operatore-pagato-dal-banco");
        mvc.perform(post(action(id, old, "refuse")).session(external).with(csrf())).andExpect(status().isFound());
        reload();
        UUID current = propose(id, INTERNAL, true);
        mvc.perform(post(action(id, old, "accept")).session(external).with(csrf())).andExpect(status().isConflict());
        mvc.perform(get("/operatore").session(external)).andExpect(status().isOk())
            .andExpect(content().string(not(containsString(current.toString()))))
            .andExpect(content().string(not(containsString("Operatore demo interno del Banco"))));
        assertThat(notifications.findByOrganizationId(ALPHA)).isEmpty();
        mvc.perform(post(action(id, current, "accept")).session(login("operatore-interno")).with(csrf()))
            .andExpect(status().isFound());
        reload();
        assertThat(requests.findByIdForBanco(id).orElseThrow().getProposals()).extracting(RequestProposal::getStatus)
            .containsExactly(ProposalStatus.REFUSED, ProposalStatus.ACCEPTED);
    }

    @ParameterizedTest @ValueSource(strings = {"operatore-opt", "operatore-banco", "amministratore-account"})
    void otherRolesCannotRespondThroughOperatorEndpoints(String username) throws Exception {
        mvc.perform(post(action(UUID.randomUUID(), UUID.randomUUID(), "accept"))
                .session(login(username)).with(csrf())).andExpect(status().isForbidden());
    }

    @Test
    void operatorResponseRequiresLoginCsrfAndAnExplicitAccountLink() throws Exception {
        UUID id = submitAndTakeCharge(), proposalId = propose(id, EXTERNAL, true);
        mvc.perform(post(action(id, proposalId, "accept")).session(login("operatore-pagato-dal-banco")))
            .andExpect(status().isForbidden());
        mvc.perform(post(action(id, proposalId, "accept")).with(csrf())).andExpect(status().is3xxRedirection());
        var account = accounts.save(new UserAccount("operatore-senza-profilo", "senza-profilo@picus.example",
            accounts.findByUsernameOrEmail("operatore-interno").orElseThrow().getPasswordHash(),
            Role.OPERATORE_PAGATO_DAL_BANCO, null, false));
        reload();
        var unlinked = login(account.getUsername());
        mvc.perform(get("/operatore").session(unlinked)).andExpect(status().isOk())
            .andExpect(content().string(not(containsString(id.toString()))));
        mvc.perform(post(action(id, proposalId, "accept")).session(unlinked).with(csrf())).andExpect(status().isNotFound());
    }

    @Test
    void whenNoLocalOptOffersMeasureNeighborOptAndOperatorsRemainSelectable() throws Exception {
        var candidates = providers.findProvidersOffering(psychology(), ALPHA);
        assertThat(candidates).noneMatch(p -> p.municipality().equals("Comune demo"));
        assertThat(candidates).extracting(p -> p.id()).contains(NEIGHBOR, EXTERNAL, INTERNAL);
        assertThat(candidates.getFirst().municipality()).isEqualTo("Comune confinante");
        UUID id = submitAndTakeCharge();
        mvc.perform(get("/banco/requests/" + id).session(login("operatore-banco")))
            .andExpect(status().isOk()).andExpect(content().string(containsString("OPT erogatrice confinante demo")))
            .andExpect(content().string(containsString("Operatore demo interno del Banco")));
        propose(id, NEIGHBOR, false);
        reload();
        assertThat(requests.findByIdForBanco(id).orElseThrow().getProposals().getFirst().getProviderId()).isEqualTo(NEIGHBOR);
    }

    @Test
    void pastIncompleteAndOversizedAppointmentsDoNotCreateProposals() throws Exception {
        UUID id = submitAndTakeCharge();
        String past = LocalDate.now(ZoneId.of("Europe/Rome")).minusDays(1) + "T10:30";
        for (String[] invalid : new String[][]{{past, LOCATION}, {future, ""}, {"", LOCATION}, {future, "x".repeat(201)}}) {
            mvc.perform(post("/banco/requests/" + id + "/propose").session(login("operatore-banco")).with(csrf())
                    .param("providerId", EXTERNAL.toString()).param("appointmentAt", invalid[0])
                    .param("appointmentLocation", invalid[1]))
                .andExpect(status().isFound()).andExpect(flash().attributeExists("error"));
            reload();
            assertThat(requests.findByIdForBanco(id).orElseThrow().getProposals()).isEmpty();
        }
    }
}
