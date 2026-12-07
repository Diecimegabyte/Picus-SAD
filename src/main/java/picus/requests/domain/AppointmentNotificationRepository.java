package picus.requests.domain;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

/** Ogni lettura indica il destinatario: l'OPT dell'utente oppure il suo account di operatore (QS-01). */
public interface AppointmentNotificationRepository {
    AppointmentNotification save(AppointmentNotification notification);
    List<AppointmentNotification> findByOrganizationId(UUID organizationId);
    List<AppointmentNotification> findByAccountId(UUID accountId);
    Optional<AppointmentNotification> findByIdAndOrganizationId(UUID id, UUID organizationId);
    Optional<AppointmentNotification> findByIdAndAccountId(UUID id, UUID accountId);
    long countUnseenByOrganization(UUID organizationId, UUID userId);
    long countUnseenByAccount(UUID accountId, UUID userId);
}
