package picus.identity.infrastructure;

import java.util.Optional;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.mail.MailException;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.stereotype.Component;
import picus.identity.domain.ResetLinkSender;

/**
 * Invia il link di reset per email (US-02, Fase C).
 *
 * <p>Il {@link JavaMailSender} esiste solo se è configurato {@code spring.mail.host}. Senza SMTP il
 * ripristino via email resta disattivato. Per le prove locali si può usare il profilo demo.
 */
@Slf4j
@Component
class MailResetLinkSender implements ResetLinkSender {

    private final Optional<JavaMailSender> mailSender;
    private final String from;

    MailResetLinkSender(Optional<JavaMailSender> mailSender, @Value("${picus.mail.from}") String from) {
        this.mailSender = mailSender;
        this.from = from;
    }

    /**
     * Invia l'email con il link se SMTP è configurato. Un errore di recapito viene registrato nel log
     * senza propagarsi al chiamante, così la risposta HTTP resta uniforme (QS-02).
     *
     * @param email indirizzo del destinatario
     * @param link link di reset
     */
    @Override
    public void send(String email, String link) {
        if (mailSender.isPresent()) {
            SimpleMailMessage message = new SimpleMailMessage();
            message.setFrom(from);
            message.setTo(email);
            message.setSubject("PICUS: reimposta la password");
            message.setText("Per reimpostare la password apri questo link: " + link
                + "\n\nIl link vale 30 minuti e una sola volta.");
            try {
                mailSender.get().send(message);
            } catch (MailException e) {
                log.warn("Invio email di reset fallito: errore={}", e.getClass().getSimpleName());
            }
        } else {
            log.warn("SMTP non configurato: invio del link di reset saltato (configurare spring.mail.host)");
        }
    }
}
