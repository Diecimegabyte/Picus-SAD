package picus.requests.domain;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

/** Ogni lettura di notifica richiede l'organizzazione dell'OPT (K6, QS-01). */
public interface OutcomeNotificationRepository {
    OutcomeNotification save(OutcomeNotification notification);
    List<OutcomeNotification> findByOrganizationId(UUID organizationId);
    Optional<OutcomeNotification> findByRequestIdAndOrganizationId(UUID requestId, UUID organizationId);
    long countUnseen(UUID organizationId, UUID userId);
}
