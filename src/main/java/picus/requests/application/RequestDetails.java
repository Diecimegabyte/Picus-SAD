package picus.requests.application;

import java.time.Instant;
import java.util.UUID;
import picus.requests.domain.RecipientType;
import picus.requests.domain.RequestStatus;

/** Vista per l'OPT: non espone proposte o rifiuti intermedi dei candidati. */
public record RequestDetails(UUID id, UUID measureId, String measureName, RecipientType recipientType, String note,
        RequestStatus status, Instant createdAt, String rejectionReason,
        Instant appointmentAt, String appointmentLocation) { }
