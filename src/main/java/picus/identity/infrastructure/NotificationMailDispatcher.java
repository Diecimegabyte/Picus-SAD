package picus.identity.infrastructure;

import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Optional;
import java.util.Set;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.task.TaskExecutor;
import org.springframework.core.task.TaskRejectedException;
import org.springframework.mail.MailException;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.stereotype.Component;
import org.springframework.transaction.event.TransactionPhase;
import org.springframework.transaction.event.TransactionalEventListener;
import picus.identity.api.AccountMailNotice;
import picus.identity.domain.Role;
import picus.identity.domain.UserAccountRepository;

/** Consegna un avviso per indirizzo, fuori dalla transazione e dal thread della richiesta. */
@Slf4j
@Component
class NotificationMailDispatcher {

    private final Optional<JavaMailSender> sender;
    private final UserAccountRepository accounts;
    private final TaskExecutor executor;
    private final String from;
    private final String baseUrl;
    private final boolean localMailbox;

    NotificationMailDispatcher(Optional<JavaMailSender> sender, UserAccountRepository accounts,
            @Qualifier("notificationMailExecutor") TaskExecutor executor,
            @Value("${picus.mail.from}") String from, @Value("${picus.base-url}") String baseUrl,
            @Value("${picus.demo.smtp:false}") boolean localMailbox) {
        this.sender = sender;
        this.accounts = accounts;
        this.executor = executor;
        this.from = from;
        this.baseUrl = baseUrl.endsWith("/") ? baseUrl.substring(0, baseUrl.length() - 1) : baseUrl;
        this.localMailbox = localMailbox;
    }

    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
    public void afterCommit(AccountMailNotice notice) {
        if (sender.isEmpty()) {
            return;
        }
        try {
            executor.execute(() -> deliver(notice));
        } catch (TaskRejectedException e) {
            log.warn("Coda avvisi email indisponibile: evento={}", notice.eventId());
        }
    }

    private void deliver(AccountMailNotice notice) {
        Set<String> emails = new LinkedHashSet<>();
        try {
            if (!notice.optOrganizationIds().isEmpty()) {
                emails.addAll(accounts.findActiveEmailsByOrganizationIds(
                        Role.OPERATORE_OPT, notice.optOrganizationIds()));
            }
            if (!notice.operatorAccountIds().isEmpty()) {
                emails.addAll(accounts.findActiveEmailsByAccountIds(
                        Role.OPERATORE_PAGATO_DAL_BANCO, notice.operatorAccountIds()));
            }
        } catch (RuntimeException e) {
            log.warn("Impossibile risolvere i destinatari dell'avviso email: evento={}, errore={}",
                    notice.eventId(), e.getClass().getSimpleName());
            return;
        }
        List<SimpleMailMessage> messages = new ArrayList<>();
        for (String email : emails) {
            if (email == null || email.isBlank()
                    || (!localMailbox && email.toLowerCase(Locale.ROOT).endsWith(".example"))) {
                continue;
            }
            SimpleMailMessage message = new SimpleMailMessage();
            message.setFrom(from);
            message.setTo(email);
            message.setSubject(notice.subject());
            message.setText(notice.text() + "\n\nApri PICUS: " + baseUrl + notice.path());
            messages.add(message);
        }
        if (messages.isEmpty()) {
            return;
        }
        try {
            sender.orElseThrow().send(messages.toArray(SimpleMailMessage[]::new));
        } catch (MailException e) {
            log.warn("Invio avviso email fallito: evento={}, errore={}",
                    notice.eventId(), e.getClass().getSimpleName());
        }
    }
}
