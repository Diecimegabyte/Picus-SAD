package picus.requests.application;

import java.time.Instant;
import java.util.UUID;
import picus.requests.domain.RecipientType;
import picus.requests.domain.RequestStatus;

/** Vista per l'OPT: espone solo l’erogatore che ha accettato, mai i tentativi intermedi. */
public record RequestDetails(UUID id, UUID measureId, String measureName, RecipientType recipientType, String note,
        RequestStatus status, Instant createdAt, String rejectionReason, AcceptedProviderView acceptedProvider, Long number) {
    public String reference() { return RequestReference.format(number); }
}
