package picus.identity.infrastructure;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatCode;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.verify;

import java.util.Optional;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.mail.MailSendException;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;

@ExtendWith(MockitoExtension.class)
class MailResetLinkSenderTests {

    private static final String LINK = "http://localhost:8080/password-reset?token=abc";

    @Mock
    JavaMailSender mailSender;

    @Test
    void withoutSmtpSendDoesNotThrow() {
        MailResetLinkSender sender = new MailResetLinkSender(Optional.empty(), "noreply@picus.example");

        assertThatCode(() -> sender.send("banco@example.org", LINK)).doesNotThrowAnyException();
    }

    @Test
    void withSmtpSendsEmailWithLink() {
        MailResetLinkSender sender = new MailResetLinkSender(Optional.of(mailSender), "noreply@picus.example");

        sender.send("banco@example.org", LINK);

        ArgumentCaptor<SimpleMailMessage> captor = ArgumentCaptor.forClass(SimpleMailMessage.class);
        verify(mailSender).send(captor.capture());
        SimpleMailMessage message = captor.getValue();
        assertThat(message.getTo()).containsExactly("banco@example.org");
        assertThat(message.getFrom()).isEqualTo("noreply@picus.example");
        assertThat(message.getText()).contains(LINK);
    }

    @Test
    void whenSmtpFailsSendDoesNotThrow() {
        doThrow(new MailSendException("SMTP irraggiungibile")).when(mailSender).send(any(SimpleMailMessage.class));
        MailResetLinkSender sender = new MailResetLinkSender(Optional.of(mailSender), "noreply@picus.example");

        assertThatCode(() -> sender.send("banco@example.org", LINK)).doesNotThrowAnyException();
    }
}
