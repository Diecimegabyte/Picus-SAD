package picus.identity.infrastructure;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.not;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestBuilders.formLogin;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.security.test.web.servlet.response.SecurityMockMvcResultMatchers.authenticated;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.redirectedUrl;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.view;

import java.util.Optional;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.system.CapturedOutput;
import org.springframework.boot.test.system.OutputCaptureExtension;
import org.springframework.mail.MailSendException;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;
import picus.identity.domain.ResetLinkSender;

@SpringBootTest
@AutoConfigureMockMvc
@Transactional
@ExtendWith(OutputCaptureExtension.class)
class PasswordResetFlowTests {

    private static final String EMAIL = "operatore-opt@picus.example";
    private static final String NEW_PASSWORD = "nuova-password-reset";
    private static final String LINK_PREFIX = "http://localhost:8080/password-reset?token=";
    private static final String UNKNOWN_MESSAGE = "non è valido o è scaduto";

    @Autowired
    MockMvc mockMvc;

    @MockitoBean
    ResetLinkSender resetLinkSender;

    @Test
    void loginPageIsPublic() throws Exception {
        mockMvc.perform(get("/login"))
            .andExpect(status().isOk())
            .andExpect(content().string(containsString("Password dimenticata?")))
            // Il footer è nascosto sul login: il link all'informativa deve stare nel modulo (#172).
            .andExpect(content().string(containsString("Informativa privacy e cookie")));
    }

    @Test
    void loginErrorTellsWhatToDoAndIsLinkedToTheFields() throws Exception {
        mockMvc.perform(get("/login").param("error", ""))
            .andExpect(status().isOk())
            .andExpect(content().string(containsString("Controlla maiuscole e spazi")))
            .andExpect(content().string(containsString("id=\"login-error\" tabindex=\"-1\" autofocus")))
            .andExpect(content().string(containsString("aria-invalid=\"true\" aria-describedby=\"login-error\"")));
    }

    @Test
    void loginFieldsCarryNoErrorStateBeforeAFailedAttempt() throws Exception {
        mockMvc.perform(get("/login"))
            .andExpect(content().string(not(containsString("aria-invalid"))))
            .andExpect(content().string(containsString("autocapitalize=\"none\"")));
    }

    @Test
    void requestPageIsPublic() throws Exception {
        mockMvc.perform(get("/password-reset/request"))
            .andExpect(status().isOk());
    }

    @Test
    void resetLinkChangesPasswordOnceWithoutLeakingEmailOrTokenToLogs(CapturedOutput output) throws Exception {
        mockMvc.perform(post("/password-reset/request").with(csrf()).param("email", EMAIL))
            .andExpect(status().isOk())
            .andExpect(content().string(containsString("Se l'indirizzo")));

        ArgumentCaptor<String> linkCaptor = ArgumentCaptor.forClass(String.class);
        verify(resetLinkSender).send(eq(EMAIL), linkCaptor.capture());
        String token = linkCaptor.getValue().substring(LINK_PREFIX.length());

        mockMvc.perform(get("/password-reset").param("token", token))
            .andExpect(status().isOk())
            .andExpect(view().name("identity/password-reset"));

        mockMvc.perform(post("/password-reset").with(csrf())
                .param("token", token)
                .param("newPassword", NEW_PASSWORD)
                .param("confirmPassword", NEW_PASSWORD))
            .andExpect(redirectedUrl("/login?reset"));

        mockMvc.perform(formLogin().user("operatore-opt").password(NEW_PASSWORD))
            .andExpect(authenticated());

        mockMvc.perform(post("/password-reset").with(csrf())
                .param("token", token)
                .param("newPassword", "altra-password-reset")
                .param("confirmPassword", "altra-password-reset"))
            .andExpect(status().isOk())
            .andExpect(view().name("identity/password-reset"))
            .andExpect(content().string(containsString(UNKNOWN_MESSAGE)));

        assertThat(output.getOut()).doesNotContain(EMAIL).doesNotContain(token);
        assertThat(output.getErr()).doesNotContain(EMAIL).doesNotContain(token);
    }

    @Test
    // Fuori dalla transazione del test: dentro, l'invio aspetterebbe un commit che non arriva.
    @Transactional(propagation = Propagation.NOT_SUPPORTED)
    void concreteMailResetLinkSenderNeverLogsEmailLinkOrTokenWhenSmtpIsMissingOrFails(CapturedOutput output) {
        String token = "tok-segreto-mail-sender-987654321";
        String resetLink = LINK_PREFIX + token;

        MailResetLinkSender withoutSmtp = new MailResetLinkSender(Optional.empty(), Runnable::run, "noreply@picus.example");
        withoutSmtp.send(EMAIL, resetLink);

        JavaMailSender failingTransport = mock(JavaMailSender.class);
        doThrow(new MailSendException("Connessione SMTP rifiutata per " + EMAIL + " con link " + resetLink))
                .when(failingTransport).send(any(SimpleMailMessage.class));
        MailResetLinkSender withFailingSmtp = new MailResetLinkSender(
                Optional.of(failingTransport), Runnable::run, "noreply@picus.example");
        withFailingSmtp.send(EMAIL, resetLink);

        JavaMailSender workingTransport = mock(JavaMailSender.class);
        MailResetLinkSender withWorkingSmtp = new MailResetLinkSender(
                Optional.of(workingTransport), Runnable::run, "noreply@picus.example");
        withWorkingSmtp.send(EMAIL, resetLink);
        verify(workingTransport).send(any(SimpleMailMessage.class));

        String combinedLogs = output.getOut() + System.lineSeparator() + output.getErr();
        assertThat(combinedLogs)
                .contains("SMTP non configurato")
                .contains("Invio email di reset fallito: errore=MailSendException")
                .doesNotContain(EMAIL)
                .doesNotContain(resetLink)
                .doesNotContain(token);
    }

    @Test
    void newerResetLinkInvalidatesOlderLink() throws Exception {
        mockMvc.perform(post("/password-reset/request").with(csrf()).param("email", EMAIL))
            .andExpect(status().isOk());
        mockMvc.perform(post("/password-reset/request").with(csrf()).param("email", EMAIL))
            .andExpect(status().isOk());

        ArgumentCaptor<String> linkCaptor = ArgumentCaptor.forClass(String.class);
        verify(resetLinkSender, times(2)).send(eq(EMAIL), linkCaptor.capture());
        String firstToken = linkCaptor.getAllValues().get(0).substring(LINK_PREFIX.length());
        String secondToken = linkCaptor.getAllValues().get(1).substring(LINK_PREFIX.length());

        mockMvc.perform(post("/password-reset").with(csrf())
                .param("token", firstToken)
                .param("newPassword", NEW_PASSWORD)
                .param("confirmPassword", NEW_PASSWORD))
            .andExpect(status().isOk())
            .andExpect(view().name("identity/password-reset"))
            .andExpect(content().string(containsString(UNKNOWN_MESSAGE)));

        mockMvc.perform(post("/password-reset").with(csrf())
                .param("token", secondToken)
                .param("newPassword", NEW_PASSWORD)
                .param("confirmPassword", NEW_PASSWORD))
            .andExpect(redirectedUrl("/login?reset"));
    }

    @Test
    void unknownEmailGetsSameAnswerAndNoLink() throws Exception {
        mockMvc.perform(post("/password-reset/request").with(csrf()).param("email", "nessuno@picus.example"))
            .andExpect(status().isOk())
            .andExpect(content().string(containsString("Se l'indirizzo")));

        verify(resetLinkSender, never()).send(anyString(), anyString());
    }
}