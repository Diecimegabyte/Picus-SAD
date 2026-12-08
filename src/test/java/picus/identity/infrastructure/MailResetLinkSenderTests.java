package picus.identity.infrastructure;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatCode;
import static org.mockito.ArgumentMatchers.any;
import static org.junit.jupiter.api.Assertions.assertTimeoutPreemptively;
import static org.mockito.Mockito.doAnswer;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.timeout;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.verify;

import java.time.Duration;
import java.util.Optional;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.boot.test.system.CapturedOutput;
import org.springframework.boot.test.system.OutputCaptureExtension;
import org.springframework.core.task.SimpleAsyncTaskExecutor;
import org.springframework.core.task.TaskRejectedException;
import org.springframework.mail.MailSendException;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;

@ExtendWith({MockitoExtension.class, OutputCaptureExtension.class})
class MailResetLinkSenderTests {

    private static final String LINK = "http://localhost:8080/password-reset?token=abc";

    @Mock
    JavaMailSender mailSender;

    @Test
    void withoutSmtpSendDoesNotThrow() {
        MailResetLinkSender sender = new MailResetLinkSender(Optional.empty(), Runnable::run, "noreply@picus.example");

        assertThatCode(() -> sender.send("banco@example.org", LINK)).doesNotThrowAnyException();
    }

    @Test
    void withSmtpSendsEmailWithLink() {
        MailResetLinkSender sender = new MailResetLinkSender(Optional.of(mailSender), Runnable::run, "noreply@picus.example");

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
        MailResetLinkSender sender = new MailResetLinkSender(Optional.of(mailSender), Runnable::run, "noreply@picus.example");

        assertThatCode(() -> sender.send("banco@example.org", LINK)).doesNotThrowAnyException();
    }

    @Test
    void insideATransactionTheEmailLeavesOnlyAfterCommit() {
        MailResetLinkSender sender = new MailResetLinkSender(Optional.of(mailSender), Runnable::run, "noreply@picus.example");
        TransactionSynchronizationManager.initSynchronization();
        try {
            sender.send("banco@example.org", LINK);
            verifyNoInteractions(mailSender);

            TransactionSynchronizationManager.getSynchronizations().forEach(TransactionSynchronization::afterCommit);
            verify(mailSender).send(any(SimpleMailMessage.class));
        } finally {
            TransactionSynchronizationManager.clearSynchronization();
        }
    }

    @Test
    void rolledBackTransactionSendsNothing() {
        MailResetLinkSender sender = new MailResetLinkSender(Optional.of(mailSender), Runnable::run, "noreply@picus.example");
        TransactionSynchronizationManager.initSynchronization();
        try {
            sender.send("banco@example.org", LINK);
            TransactionSynchronizationManager.getSynchronizations()
                .forEach(s -> s.afterCompletion(TransactionSynchronization.STATUS_ROLLED_BACK));
        } finally {
            TransactionSynchronizationManager.clearSynchronization();
        }
        verifyNoInteractions(mailSender);
    }

    @Test
    void fullQueueIsLoggedWithoutEmailOrLink(CapturedOutput output) {
        MailResetLinkSender sender = new MailResetLinkSender(Optional.of(mailSender),
            task -> { throw new TaskRejectedException("coda piena"); }, "noreply@picus.example");

        assertThatCode(() -> sender.send("banco@example.org", LINK)).doesNotThrowAnyException();
        verifyNoInteractions(mailSender);
        assertThat(output.getAll()).contains("Coda delle email di reset piena")
            .doesNotContain("banco@example.org").doesNotContain("token=abc");
    }

    @Test
    void slowSmtpDoesNotBlockTheCaller() throws Exception {
        CountDownLatch release = new CountDownLatch(1);
        doAnswer(invocation -> release.await(10, TimeUnit.SECONDS)).when(mailSender).send(any(SimpleMailMessage.class));
        MailResetLinkSender sender = new MailResetLinkSender(Optional.of(mailSender), new SimpleAsyncTaskExecutor(),
            "noreply@picus.example");
        try {
            assertTimeoutPreemptively(Duration.ofSeconds(1), () -> sender.send("banco@example.org", LINK));
            verify(mailSender, timeout(5000)).send(any(SimpleMailMessage.class));
        } finally {
            release.countDown();
        }
    }
}
