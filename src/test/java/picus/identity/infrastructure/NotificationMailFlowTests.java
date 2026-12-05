package picus.identity.infrastructure;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.after;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.timeout;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.time.Instant;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.mail.MailSendException;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;
import org.springframework.transaction.support.TransactionTemplate;
import picus.catalog.api.CatalogQueryService;
import picus.identity.domain.UserAccountRepository;
import picus.requests.domain.RecipientType;
import picus.requests.domain.ServiceRequest;
import picus.requests.domain.ServiceRequestRepository;

@SpringBootTest(properties = {
    "picus.demo.opt-email=alpha@example.org",
    "picus.demo.offered-measures=true",
    "picus.demo.requests=true"
})
@AutoConfigureMockMvc
class NotificationMailFlowTests {

    private static final UUID BETA = UUID.fromString("22222222-2222-2222-2222-222222222222");
    private static final UUID BETA_PROVIDER = UUID.fromString("55555555-5555-5555-5555-555555555555");

    @Autowired MockMvc mvc;
    @Autowired CatalogQueryService catalog;
    @Autowired UserAccountRepository accounts;
    @Autowired ServiceRequestRepository requests;
    @Autowired TransactionTemplate transaction;
    @MockitoBean JavaMailSender sender;

    @Test
    void proposalGoesToTheCandidateAfterCommitWithoutTheCaseNote() throws Exception {
        var beta = accounts.findByUsernameOrEmail("operatore-opt-2").orElseThrow();
        beta.changeEmail("beta@example.org", "test", Instant.now());
        accounts.save(beta);
        UUID measure = catalog.activeMeasures().stream().filter(m -> m.name().equals("Altro da definire"))
                .findFirst().orElseThrow().id();
        var request = new ServiceRequest(DemoUsersInitializer.OPT_ALPHA_ID, measure, RecipientType.SINGOLO, "Nota riservata");
        request.takeCharge();
        var saved = requests.save(request);

        mvc.perform(post("/banco/requests/" + saved.getId() + "/propose")
                        .with(user("operatore-banco").roles("OPERATORE_BANCO")).with(csrf())
                        .param("providerId", BETA_PROVIDER.toString()))
                .andExpect(status().isFound());

        SimpleMailMessage mail = receivedMail();
        assertThat(mail.getTo()).containsExactly("beta@example.org");
        assertThat(mail.getText()).contains("Richiesta ", "Altro da definire", "http://localhost:8081/opt/proposals")
                .doesNotContain("Nota riservata");
    }

    @Test
    void communicationUsesTheSeedEmailAndRespectsExclusionsAndIdenticalRetries() throws Exception {
        assertThat(accounts.findByUsernameOrEmail("operatore-opt").orElseThrow().getEmail())
                .isEqualTo("alpha@example.org");
        assertThat(accounts.findByUsernameOrEmail("operatore-pagato-dal-banco").orElseThrow().getEmail())
                .isEqualTo("operatore-pagato-dal-banco@picus.example");
        UUID id = UUID.randomUUID();

        mvc.perform(sendCommunication(id, "Incontro di dicembre")).andExpect(status().isFound());
        SimpleMailMessage mail = receivedMail();
        mvc.perform(sendCommunication(id, "Incontro di dicembre")).andExpect(status().isFound());

        assertThat(mail.getTo()).containsExactly("alpha@example.org");
        assertThat(mail.getText()).contains("Incontro di dicembre", "http://localhost:8081/communications/" + id)
                .doesNotContain("Testo riservato");
        verify(sender, after(300).times(1)).send(any(SimpleMailMessage.class));
    }

    @Test
    void rollbackDoesNotSendAndASmtpErrorDoesNotUndoTheCommunication() throws Exception {
        UUID rolledBack = UUID.randomUUID();
        transaction.executeWithoutResult(tx -> {
            try {
                mvc.perform(sendCommunication(rolledBack, "Annullata")).andExpect(status().isFound());
                verifyNoInteractions(sender);
            } catch (Exception e) {
                throw new AssertionError(e);
            }
            tx.setRollbackOnly();
        });
        verify(sender, after(300).never()).send(any(SimpleMailMessage.class));

        UUID saved = UUID.randomUUID();
        doThrow(new MailSendException("SMTP non disponibile")).when(sender).send(any(SimpleMailMessage.class));
        mvc.perform(sendCommunication(saved, "Avviso contatti 333 123 4567")).andExpect(status().isFound());
        assertThat(receivedMail().getText()).doesNotContain("333 123 4567");
        mvc.perform(get("/communications/" + saved).with(user("operatore-opt").roles("OPERATORE_OPT")))
                .andExpect(status().isOk());
    }

    private MockHttpServletRequestBuilder sendCommunication(UUID id, String title) {
        return post("/banco/communications").with(user("operatore-banco").roles("OPERATORE_BANCO")).with(csrf())
                .param("communicationId", id.toString()).param("audience", "TUTTE_LE_OPT")
                .param("excludedIds", BETA.toString()).param("category", "INSTITUTIONAL")
                .param("title", title).param("content", "Testo riservato");
    }

    private SimpleMailMessage receivedMail() {
        var captor = ArgumentCaptor.forClass(SimpleMailMessage.class);
        verify(sender, timeout(5000)).send(captor.capture());
        return captor.getValue();
    }
}
