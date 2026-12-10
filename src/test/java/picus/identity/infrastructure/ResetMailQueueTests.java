package picus.identity.infrastructure;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.timeout;
import static org.mockito.Mockito.verify;

import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.runner.ApplicationContextRunner;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.scheduling.concurrent.ThreadPoolTaskExecutor;

/** Il reset non condivide la coda degli avvisi: con la coda degli avvisi piena il link parte comunque (#229). */
class ResetMailQueueTests {

    private final JavaMailSender mailSender = mock(JavaMailSender.class);

    private final ApplicationContextRunner contextRunner = new ApplicationContextRunner()
        .withUserConfiguration(NotificationMailConfiguration.class, MailResetLinkSender.class)
        .withBean(JavaMailSender.class, () -> mailSender)
        .withPropertyValues("picus.mail.from=noreply@picus.example");

    @Test
    void resetIsDeliveredEvenWhenTheNotificationQueueIsFull() {
        contextRunner.run(context -> {
            ThreadPoolTaskExecutor notifications = context.getBean("notificationMailExecutor",
                ThreadPoolTaskExecutor.class);
            CountDownLatch release = new CountDownLatch(1);
            try {
                Runnable blocked = () -> {
                    try {
                        release.await(10, TimeUnit.SECONDS);
                    } catch (InterruptedException e) {
                        Thread.currentThread().interrupt();
                    }
                };
                int capacity = notifications.getMaxPoolSize() + notifications.getQueueCapacity();
                for (int i = 0; i < capacity; i++) {
                    notifications.execute(blocked);
                }

                context.getBean(MailResetLinkSender.class).send("banco@example.org", "http://localhost/reset?t=x");

                verify(mailSender, timeout(5000)).send(any(SimpleMailMessage.class));
            } finally {
                release.countDown();
            }
        });
    }
}
