package picus.requests.application;

import java.time.Instant;
import java.util.UUID;
import picus.requests.domain.ProposalStatus;

/** Vista interna al modulo, riservata al Banco; nessun dato della nota o dell'assistito. */
public record ProposalDetails(UUID id, UUID providerId, String providerName, Instant proposedAt, Instant resolvedAt,
        ProposalStatus status, Instant appointmentAt, String appointmentLocation) { }
