package picus.requests.domain;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

/**
 * Ogni lettura indica il destinatario: l'OPT dell'utente oppure il suo account di operatore (QS-01). Le letture
 * «Locked» bloccano le righe fino alla fine della transazione: due «segna come vista» dello stesso utente in
 * contemporanea si mettono in fila e il secondo trova la consultazione già salvata.
 */
public interface AppointmentNotificationRepository {
    AppointmentNotification save(AppointmentNotification notification);
    void delete(AppointmentNotification notification);
    List<AppointmentNotification> findByOrganizationId(UUID organizationId);
    List<AppointmentNotification> findByAccountId(UUID accountId);
    List<AppointmentNotification> findLockedByOrganizationId(UUID organizationId);
    List<AppointmentNotification> findLockedByAccountId(UUID accountId);
    Optional<AppointmentNotification> findLockedByIdAndOrganizationId(UUID id, UUID organizationId);
    Optional<AppointmentNotification> findLockedByIdAndAccountId(UUID id, UUID accountId);
    long countUnseenByOrganization(UUID organizationId, UUID userId);
    long countUnseenByAccount(UUID accountId, UUID userId);

    /** Notifiche indirizzate all'account o viste da lui: riservato all'export e all'anonimizzazione GDPR (#175). */
    List<AppointmentNotification> listForAccountData(UUID accountId);
}
