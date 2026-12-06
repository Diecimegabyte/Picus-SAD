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

    /**
     * Elenca le notifiche per cui l'utente indicato ha registrato lo stato personale di consultazione
     * ({@code request_outcome_seen}); riservato all'export e alla cancellazione GDPR (#175).
     */
    List<OutcomeNotification> listBySeenUserId(UUID userId);
}