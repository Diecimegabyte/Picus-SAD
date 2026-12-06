package picus.requests.application;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;
import picus.identity.api.AccountDataSection;
import picus.identity.api.AccountDataSection.Entry;
import picus.identity.api.AccountDataSection.Field;
import picus.identity.api.AccountPrivacyParticipant;
import picus.requests.domain.OutcomeNotification;
import picus.requests.domain.OutcomeNotificationRepository;

/**
 * Partecipante privacy per il modulo {@code requests} (#175): esporta ed elimina lo stato personale
 * di consultazione degli esiti ({@code request_outcome_seen}, ADR-006).
 */
@Component
@RequiredArgsConstructor
public class RequestsAccountPrivacyParticipant implements AccountPrivacyParticipant {

    private final OutcomeNotificationRepository notifications;

    @Override
    @Transactional(readOnly = true)
    public AccountDataSection exportAccountData(UUID accountId, UUID organizationId) {
        List<OutcomeNotification> list = notifications.listBySeenUserId(accountId);
        List<Entry> entries = new ArrayList<>(list.size());
        for (OutcomeNotification notification : list) {
            notification.seenAtBy(accountId).ifPresent(seenAt -> {
                List<Field> fields = new ArrayList<>();
                fields.add(new Field("requestId", notification.getRequestId().toString()));
                if (notification.getRequestNumber() != null) {
                    fields.add(new Field("requestNumber", notification.getRequestNumber().toString()));
                }
                fields.add(new Field("outcome", notification.getOutcome().name()));
                fields.add(new Field("seenAt", seenAt.toString()));
                entries.add(new Entry(List.copyOf(fields)));
            });
        }
        return new AccountDataSection("requests_outcome_seen", List.copyOf(entries));
    }

    @Override
    @Transactional
    public void anonymizeAccountData(UUID accountId) {
        for (OutcomeNotification notification : notifications.listBySeenUserId(accountId)) {
            if (notification.clearSeenBy(accountId)) {
                notifications.save(notification);
            }
        }
    }
}