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
import org.springframework.transaction.annotation.Transactional;
import picus.catalog.api.CatalogQueryService;
import picus.requests.domain.*;

/**
 * Il candidato con account risponde dalla propria area; il Banco vede l'esito ricaricando la pagina.
 * Usa gli account e gli erogatori demo: l'OPT Beta e l'Operatore pagato dal Banco.
 */
@SpringBootTest(properties = {"spring.datasource.url=jdbc:h2:mem:candidate-answer", "picus.demo.offered-measures=true"})
@AutoConfigureMockMvc
@Transactional
class CandidateAnswerFlowTests {
    static final UUID ALPHA = UUID.fromString("11111111-1111-1111-1111-111111111111");
    static final UUID OPT_BETA_PROVIDER = UUID.fromString("55555555-5555-5555-5555-555555555555");
    static final UUID OPERATOR_PROVIDER = UUID.fromString("77777777-7777-7777-7777-777777777777");
    @Autowired MockMvc mvc;
    @Autowired CatalogQueryService catalog;
    @Autowired ServiceRequestRepository requests;
    @Autowired OutcomeNotificationRepository notifications;
    @Autowired EntityManager entityManager;
    UUID requestId;

    // «Altro da definire» è offerta da OPT Beta (dichiarazione demo US-05), Centro PICUS e Operatore demo.
    UUID altro() { return catalog.activeMeasures().stream().filter(m -> m.name().equals("Altro da definire")).findFirst().orElseThrow().id(); }

    @BeforeEach void createRequest() {
        var request = new ServiceRequest(ALPHA, altro(), RecipientType.NUCLEO, "Nota della pratica");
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

    @Test void bancoDetailShowsTheMapOfCandidatesFocusedOnTheSuggestedOne() throws Exception {
        mvc.perform(get("/banco/requests/" + requestId).with(user("operatore-banco").roles("OPERATORE_BANCO")))
            .andExpect(status().isOk())
            .andExpect(content().string(containsString("class=\"offerta-mappa mappa-candidati\"")))
            .andExpect(content().string(containsString("aria-current=\"true\"")))
            .andExpect(content().string(containsString("Comune del candidato scelto: ")))
            .andExpect(content().string(containsString("data-comune=")))
            .andExpect(content().string(containsString("/js/mappa-candidati.js")));
    }

    @Test void mapDoesNotMarkTheSuggestedWhenTheFilterHidesIt() throws Exception {
        // Il suggerito non è il Centro: filtrando per Centro PICUS esce dalla tabella e la mappa non lo indica.
        mvc.perform(get("/banco/requests/" + requestId).param("tipo", "CENTRO_PICUS")
                .with(user("operatore-banco").roles("OPERATORE_BANCO")))
            .andExpect(status().isOk())
            .andExpect(content().string(not(containsString("aria-current=\"true\""))))
            .andExpect(content().string(not(containsString("Comune del candidato scelto: "))));
    }

    @Test void optBetaAnswersFromItsAreaAndTheBancoSeesAcceptance() throws Exception {
        UUID proposal = propose(OPT_BETA_PROVIDER);
        mvc.perform(get("/opt/proposals").with(user("operatore-opt-2").roles("OPERATORE_OPT")))
            .andExpect(status().isOk())
            // Il contatore del menu ora viene da una query di conteggio: deve vedere la proposta aperta.
            .andExpect(content().string(containsString("class=\"badge\"")))
            .andExpect(content().string(containsString(proposal.toString())))
            .andExpect(content().string(containsString("Altro da definire")));

        mvc.perform(post("/opt/proposals/" + requestId + "/" + proposal + "/accept").with(picus.requests.TestAppointments.params())
                .with(user("operatore-opt-2").roles("OPERATORE_OPT")).with(csrf()))
            .andExpect(status().isFound())
            .andExpect(flash().attribute("success", "Proposta accettata. Il Banco fisserà l'appuntamento: riceverai una notifica con data e ora."));
        flushAndClear();

        assertThat(reload().getStatus()).isEqualTo(RequestStatus.ACCETTATA);
        assertThat(notifications.findByOrganizationId(ALPHA)).hasSize(1);
        mvc.perform(get("/banco/requests/" + requestId).with(user("operatore-banco").roles("OPERATORE_BANCO")))
            .andExpect(status().isOk())
            .andExpect(content().string(containsString("Accettata")));
    }

    @Test void otherOptCannotSeeOrAnswerTheProposal() throws Exception {
        UUID proposal = propose(OPT_BETA_PROVIDER);
        mvc.perform(get("/opt/proposals").with(user("operatore-opt").roles("OPERATORE_OPT")))
            .andExpect(status().isOk())
            .andExpect(content().string(not(containsString(proposal.toString()))));
        mvc.perform(post("/opt/proposals/" + requestId + "/" + proposal + "/accept").with(picus.requests.TestAppointments.params())
                .with(user("operatore-opt").roles("OPERATORE_OPT")).with(csrf()))
            .andExpect(status().isNotFound());
        flushAndClear();
        assertThat(reload().getStatus()).isEqualTo(RequestStatus.IN_LAVORAZIONE);
        assertThat(reload().getPendingProposalId()).isEqualTo(proposal);
    }

    @Test void bancoCannotRecordTheAnswerOfACandidateWithAccount() throws Exception {
        UUID proposal = propose(OPT_BETA_PROVIDER);
        mvc.perform(get("/banco/requests/" + requestId).with(user("operatore-banco").roles("OPERATORE_BANCO")))
            .andExpect(status().isOk())
            .andExpect(content().string(containsString("In attesa della risposta di OPT Beta dal suo account.")))
            .andExpect(content().string(not(containsString("Registra accettazione"))))
            .andExpect(content().string(not(containsString("Registra rifiuto del candidato"))));
        mvc.perform(post("/banco/requests/" + requestId + "/accept").with(picus.requests.TestAppointments.params())
                .with(user("operatore-banco").roles("OPERATORE_BANCO")).with(csrf())
                .param("proposalId", proposal.toString()))
            .andExpect(status().is3xxRedirection())
            .andExpect(flash().attribute("error", "Questo candidato risponde dal proprio account."));
        flushAndClear();
        assertThat(reload().getStatus()).isEqualTo(RequestStatus.IN_LAVORAZIONE);
        assertThat(reload().getPendingProposalId()).isEqualTo(proposal);
    }

    @Test void operatorAnswersFromItsAreaAndAreaRulesHold() throws Exception {
        UUID proposal = propose(OPERATOR_PROVIDER);
        mvc.perform(get("/banco/requests/" + requestId).with(user("operatore-banco").roles("OPERATORE_BANCO")))
            .andExpect(content().string(containsString("In attesa della risposta di Operatore demo del Banco dal suo account.")));
        mvc.perform(get("/operatore/proposals").with(user("operatore-pagato-dal-banco").roles("OPERATORE_PAGATO_DAL_BANCO")))
            .andExpect(status().isOk())
            .andExpect(content().string(containsString(proposal.toString())));

        mvc.perform(post("/operatore/proposals/" + requestId + "/" + proposal + "/refuse")
                .with(user("operatore-pagato-dal-banco").roles("OPERATORE_PAGATO_DAL_BANCO")).with(csrf()))
            .andExpect(status().isFound());
        flushAndClear();
        var stored = reload();
        assertThat(stored.getStatus()).isEqualTo(RequestStatus.IN_LAVORAZIONE);
        assertThat(stored.getPendingProposalId()).isNull();
        assertThat(stored.getProposals()).extracting(RequestProposal::getStatus).containsExactly(ProposalStatus.REFUSED);

        mvc.perform(get("/operatore/other").with(user("operatore-pagato-dal-banco").roles("OPERATORE_PAGATO_DAL_BANCO")))
            .andExpect(status().isForbidden());
        mvc.perform(get("/operatore/proposals").with(user("operatore-opt-2").roles("OPERATORE_OPT")))
            .andExpect(status().isForbidden());
    }

    @Test void acceptedRequestAppearsOnlyInTheAcceptingOptAssignedSection() throws Exception {
        UUID proposal = propose(OPT_BETA_PROVIDER);
        mvc.perform(post("/opt/proposals/" + requestId + "/" + proposal + "/accept").with(picus.requests.TestAppointments.params())
                .with(user("operatore-opt-2").roles("OPERATORE_OPT")).with(csrf()))
            .andExpect(status().isFound());
        flushAndClear();

        mvc.perform(get("/opt/requests").with(user("operatore-opt-2").roles("OPERATORE_OPT")))
            .andExpect(status().isOk())
            .andExpect(content().string(containsString("Richieste inviate al Banco")))
            .andExpect(content().string(containsString("Richieste assegnate a me")))
            .andExpect(content().string(containsString("Altro da definire")))
            .andExpect(content().string(containsString("<td>OPT Beta</td>")))
            .andExpect(content().string(not(containsString("Nessuna richiesta assegnata."))))
            // L'erogatore va al suo dettaglio (US-39), mai a quello dell'OPT richiedente.
            .andExpect(content().string(not(containsString("/opt/requests/" + requestId))))
            .andExpect(content().string(containsString("href=\"/opt/assigned/" + requestId + "\"")));
        mvc.perform(get("/opt/requests").with(user("operatore-opt").roles("OPERATORE_OPT")))
            .andExpect(status().isOk())
            .andExpect(content().string(containsString(requestId.toString())))
            .andExpect(content().string(containsString("Nessuna richiesta assegnata.")));
    }

    @Test void operatorSeesAcceptedRequestInItsAssignedSection() throws Exception {
        UUID proposal = propose(OPERATOR_PROVIDER);
        mvc.perform(get("/operatore/proposals").with(user("operatore-pagato-dal-banco").roles("OPERATORE_PAGATO_DAL_BANCO")))
            .andExpect(content().string(containsString("Nessuna richiesta assegnata.")));
        mvc.perform(post("/operatore/proposals/" + requestId + "/" + proposal + "/accept").with(picus.requests.TestAppointments.params())
                .with(user("operatore-pagato-dal-banco").roles("OPERATORE_PAGATO_DAL_BANCO")).with(csrf()))
            .andExpect(status().isFound());
        flushAndClear();

        mvc.perform(get("/operatore/proposals").with(user("operatore-pagato-dal-banco").roles("OPERATORE_PAGATO_DAL_BANCO")))
            .andExpect(status().isOk())
            .andExpect(content().string(containsString("Richieste assegnate a me")))
            .andExpect(content().string(containsString("Altro da definire")))
            .andExpect(content().string(not(containsString("/opt/requests/" + requestId))))
            .andExpect(content().string(containsString("href=\"/operatore/assigned/" + requestId + "\"")));
    }
}
