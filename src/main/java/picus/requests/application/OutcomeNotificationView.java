package picus.requests.application;

import java.time.Instant;
import java.util.UUID;
import picus.requests.domain.RequestStatus;

/** Vista per la sola OPT destinataria: nessuna informazione sul candidato o sulla nota. */
public record OutcomeNotificationView(UUID requestId, RequestStatus outcome, Instant createdAt,
        String rejectionReason, boolean unseen, Long number) {
    public String reference() { return RequestReference.format(number); }
}
