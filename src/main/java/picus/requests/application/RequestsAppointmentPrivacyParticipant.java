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
import picus.requests.domain.AppointmentNotification;
import picus.requests.domain.AppointmentNotificationRepository;

/**
 * Partecipante privacy del modulo {@code requests} per le notifiche degli appuntamenti (US-42, #175). Affianca
 * {@link RequestsAccountPrivacyParticipant}, che resta sugli esiti: ogni partecipante esporta una sola sezione.
 *
 * <p>Dati personali dell'account: le sue consultazioni ({@code request_appointment_notification_seen}) e, per
 * l'operatore erogatore, le notifiche indirizzate al suo account ({@code account_id}). All'anonimizzazione le prime
 * si tolgono e le seconde si cancellano. Pratica, appuntamento e notifiche delle OPT restano: sono dati
 * dell'organizzazione e del servizio, non dell'account.
 */
@Component
@RequiredArgsConstructor
public class RequestsAppointmentPrivacyParticipant implements AccountPrivacyParticipant {
    static final String SECTION = "requests_appointment_notifications";

    private final AppointmentNotificationRepository notifications;

    @Override
    @Transactional(readOnly = true)
    public AccountDataSection exportAccountData(UUID accountId, UUID organizationId) {
        List<Entry> entries = new ArrayList<>();
        for (AppointmentNotification notification : notifications.listForAccountData(accountId)) {
            List<Field> fields = new ArrayList<>();
            fields.add(new Field("notificationId", notification.getId().toString()));
            fields.add(new Field("requestId", notification.getRequestId().toString()));
            if (notification.getRequestNumber() != null) {
                fields.add(new Field("requestNumber", notification.getRequestNumber().toString()));
            }
            fields.add(new Field("recipient", notification.isAddressedTo(accountId) ? "ACCOUNT" : "ORGANIZATION"));
            fields.add(new Field("kind", notification.getKind().name()));
            fields.add(new Field("startsAt", notification.getStartsAt().toString()));
            fields.add(new Field("mode", notification.getMode().name()));
            fields.add(new Field("createdAt", notification.getCreatedAt().toString()));
            notification.seenAtBy(accountId).ifPresent(seenAt -> fields.add(new Field("seenAt", seenAt.toString())));
            entries.add(new Entry(List.copyOf(fields)));
        }
        return new AccountDataSection(SECTION, List.copyOf(entries));
    }

    @Override
    @Transactional
    public void anonymizeAccountData(UUID accountId) {
        for (AppointmentNotification notification : notifications.listForAccountData(accountId)) {
            if (notification.isAddressedTo(accountId)) {
                notifications.delete(notification);
            } else if (notification.clearSeenBy(accountId)) {
                notifications.save(notification);
            }
        }
    }
}
