package picus.identity.infrastructure;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.containsString;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.after;
import static org.mockito.Mockito.doAnswer;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.timeout;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.view;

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
    private static final UUID CENTRO_PROVIDER = UUID.fromString("44444444-4444-4444-4444-444444444444");
    private static final UUID BETA_PROVIDER = UUID.fromString("55555555-5555-5555-5555-555555555555");
    private static final UUID OPERATOR_PROVIDER = UUID.fromString("77777777-7777-7777-7777-777777777777");

    @Autowired MockMvc mvc;
    @Autowired CatalogQueryService catalog;
    @Autowired UserAccountRepository accounts;
    @Autowired ServiceRequestRepository requests;
    @Autowired TransactionTemplate transaction;
    @MockitoBean JavaMailSender sender;

    @Test
    void proposalGoesToTheCandidateAfterCommitWithoutTheCaseNote() throws Exception {
        var beta = accounts.findByUsernameOrEmail("operatore-opt-2").orElseThrow();
        String previousEmail = beta.getEmail();
        beta.changeEmail("beta@example.org", "test", Instant.now());
        accounts.save(beta);
        try {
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
        } finally {
            var reload = accounts.findByUsernameOrEmail("operatore-opt-2").orElseThrow();
            reload.changeEmail(previousEmail, "test", Instant.now());
            accounts.save(reload);
        }
    }

    @Test
    void proposalToBancoOperatorUsesOperatorPathAndCentroSendsNothing() throws Exception {
        var operator = accounts.findByUsernameOrEmail("operatore-pagato-dal-banco").orElseThrow();
        String previousEmail = operator.getEmail();
        operator.changeEmail("operatore@example.org", "test", Instant.now());
        accounts.save(operator);
        try {
            UUID measure = catalog.activeMeasures().stream().filter(m -> m.name().equals("Altro da definire"))
                    .findFirst().orElseThrow().id();

            var centroRequest = new ServiceRequest(DemoUsersInitializer.OPT_ALPHA_ID, measure, RecipientType.SINGOLO, "Nota riservata");
            centroRequest.takeCharge();
            var savedCentro = requests.save(centroRequest);
            mvc.perform(post("/banco/requests/" + savedCentro.getId() + "/propose")
                            .with(user("operatore-banco").roles("OPERATORE_BANCO")).with(csrf())
                            .param("providerId", CENTRO_PROVIDER.toString()))
                    .andExpect(status().isFound());
            verify(sender, after(300).never()).send(any(SimpleMailMessage[].class));

            var operatorRequest = new ServiceRequest(DemoUsersInitializer.OPT_ALPHA_ID, measure, RecipientType.SINGOLO, "Nota riservata");
            operatorRequest.takeCharge();
            var savedOperator = requests.save(operatorRequest);
            mvc.perform(post("/banco/requests/" + savedOperator.getId() + "/propose")
                            .with(user("operatore-banco").roles("OPERATORE_BANCO")).with(csrf())
                            .param("providerId", OPERATOR_PROVIDER.toString()))
                    .andExpect(status().isFound());

            SimpleMailMessage mail = receivedMail();
            assertThat(mail.getTo()).containsExactly("operatore@example.org");
            assertThat(mail.getText()).contains("Richiesta ", "Altro da definire", "http://localhost:8081/operatore/proposals")
                    .doesNotContain("Nota riservata");
        } finally {
            var reload = accounts.findByUsernameOrEmail("operatore-pagato-dal-banco").orElseThrow();
            reload.changeEmail(previousEmail, "test", Instant.now());
            accounts.save(reload);
        }
    }

    @Test
    void communicationSendsAllRecipientsInOneBatchAndRespectsExclusionsAndIdenticalRetries() throws Exception {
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
        verify(sender, after(300).times(1)).send(any(SimpleMailMessage[].class));

        var beta = accounts.findByUsernameOrEmail("operatore-opt-2").orElseThrow();
        String previousEmail = beta.getEmail();
        beta.changeEmail("beta@example.org", "test", Instant.now());
        accounts.save(beta);
        try {
            UUID batchId = UUID.randomUUID();
            mvc.perform(post("/banco/communications").with(user("operatore-banco").roles("OPERATORE_BANCO")).with(csrf())
                            .param("communicationId", batchId.toString()).param("audience", "TUTTE_LE_OPT")
                            .param("category", "INSTITUTIONAL")
                            .param("title", "Avviso a tutte le OPT").param("content", "Testo riservato"))
                    .andExpect(status().isFound());

            var captor = ArgumentCaptor.forClass(SimpleMailMessage[].class);
            verify(sender, timeout(5000).times(2)).send(captor.capture());
            SimpleMailMessage[] batch = captor.getAllValues().get(1);
            assertThat(batch).hasSize(2);
            assertThat(batch).extracting(m -> m.getTo()[0])
                    .containsExactlyInAnyOrder("alpha@example.org", "beta@example.org");
        } finally {
            var reload = accounts.findByUsernameOrEmail("operatore-opt-2").orElseThrow();
            reload.changeEmail(previousEmail, "test", Instant.now());
            accounts.save(reload);
        }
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
        verify(sender, after(300).never()).send(any(SimpleMailMessage[].class));

        UUID saved = UUID.randomUUID();
        doThrow(new MailSendException("SMTP non disponibile")).when(sender).send(any(SimpleMailMessage[].class));
        mvc.perform(sendCommunication(saved, "Avviso contatti 333 123 4567")).andExpect(status().isFound());
        assertThat(receivedMail().getText()).doesNotContain("333 123 4567");
        mvc.perform(get("/communications/" + saved).with(user("operatore-opt").roles("OPERATORE_OPT")))
                .andExpect(status().isOk());
    }

    @Test
    void passwordResetRequestReturnsConfirmationPageEvenWhenSmtpFails() throws Exception {
        doThrow(new MailSendException("SMTP non disponibile")).when(sender).send(any(SimpleMailMessage.class));

        mvc.perform(post("/password-reset/request").with(csrf()).param("email", "alpha@example.org"))
                .andExpect(status().isOk())
                .andExpect(view().name("identity/password-reset-request"))
                .andExpect(content().string(containsString("Se l'indirizzo")));

        verify(sender, timeout(5000)).send(any(SimpleMailMessage.class));
    }

    @Test
    void passwordResetResponseDoesNotWaitForSlowSmtp() throws Exception {
        // shortcut: confronta con una soglia fissa, non misura la varianza; basta a escludere l'attesa di SMTP.
        var release = new java.util.concurrent.CountDownLatch(1);
        doAnswer(invocation -> release.await(10, java.util.concurrent.TimeUnit.SECONDS))
                .when(sender).send(any(SimpleMailMessage.class));
        try {
            long start = System.nanoTime();
            mvc.perform(post("/password-reset/request").with(csrf()).param("email", "alpha@example.org"))
                    .andExpect(status().isOk())
                    .andExpect(view().name("identity/password-reset-request"));
            long elapsedMillis = (System.nanoTime() - start) / 1_000_000;

            assertThat(elapsedMillis).isLessThan(2000);
            verify(sender, timeout(5000)).send(any(SimpleMailMessage.class));
        } finally {
            release.countDown();
        }
    }

    private MockHttpServletRequestBuilder sendCommunication(UUID id, String title) {
        return post("/banco/communications").with(user("operatore-banco").roles("OPERATORE_BANCO")).with(csrf())
                .param("communicationId", id.toString()).param("audience", "TUTTE_LE_OPT")
                .param("excludedIds", BETA.toString()).param("category", "INSTITUTIONAL")
                .param("title", title).param("content", "Testo riservato");
    }

    private SimpleMailMessage receivedMail() {
        var captor = ArgumentCaptor.forClass(SimpleMailMessage[].class);
        verify(sender, timeout(5000)).send(captor.capture());
        SimpleMailMessage[] messages = captor.getValue();
        assertThat(messages).hasSize(1);
        return messages[0];
    }
}
