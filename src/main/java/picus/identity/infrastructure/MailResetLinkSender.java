package picus.identity.infrastructure;

import java.util.Optional;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.task.TaskExecutor;
import org.springframework.core.task.TaskRejectedException;
import org.springframework.mail.MailException;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.stereotype.Component;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;
import picus.identity.domain.ResetLinkSender;

/**
 * Invia il link di reset per email (US-02, Fase C).
 *
 * <p>Il {@link JavaMailSender} esiste solo se è configurato {@code spring.mail.host}. Senza SMTP il
 * ripristino via email resta disattivato. Per le prove locali si può usare il profilo demo.
 *
 * <p>L'invio avviene dopo il commit del token, su un executor riservato ai reset e separato da quello degli
 * avvisi: la risposta HTTP non aspetta il server SMTP (#229). Resta il salvataggio del token, che avviene
 * solo per gli account attivi, quindi i tempi non sono del tutto uguali. Se la transazione fallisce,
 * l'email non parte.
 */
@Slf4j
@Component
class MailResetLinkSender implements ResetLinkSender {

    private final Optional<JavaMailSender> mailSender;
    private final TaskExecutor executor;
    private final String from;

    MailResetLinkSender(Optional<JavaMailSender> mailSender,
            @Qualifier("resetMailExecutor") TaskExecutor executor,
            @Value("${picus.mail.from}") String from) {
        this.mailSender = mailSender;
        this.executor = executor;
        this.from = from;
    }

    /**
     * Programma l'invio dell'email con il link se SMTP è configurato. Né un errore di recapito né una coda
     * piena arrivano al chiamante: finiscono nel log senza email né link (QS-02, QS-03).
     *
     * @param email indirizzo del destinatario
     * @param link link di reset
     */
    @Override
    public void send(String email, String link) {
        if (mailSender.isEmpty()) {
            log.warn("SMTP non configurato: invio del link di reset saltato (configurare spring.mail.host)");
            return;
        }
        if (TransactionSynchronizationManager.isSynchronizationActive()) {
            TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
                @Override
                public void afterCommit() {
                    schedule(email, link);
                }
            });
        } else {
            schedule(email, link);
        }
    }

    private void schedule(String email, String link) {
        try {
            executor.execute(() -> deliver(email, link));
        } catch (TaskRejectedException e) {
            log.warn("Coda delle email di reset piena: invio saltato");
        }
    }

    private void deliver(String email, String link) {
        SimpleMailMessage message = new SimpleMailMessage();
        message.setFrom(from);
        message.setTo(email);
        message.setSubject("PICUS: reimposta la password");
        message.setText("Per reimpostare la password apri questo link: " + link
            + "\n\nIl link vale 30 minuti e una sola volta.");
        try {
            mailSender.orElseThrow().send(message);
        } catch (MailException e) {
            log.warn("Invio email di reset fallito: errore={}", e.getClass().getSimpleName());
        }
    }
}
