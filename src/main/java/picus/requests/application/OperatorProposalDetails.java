package picus.requests.application;

import java.time.Instant;
import java.util.UUID;
import picus.requests.domain.ProposalStatus;
import picus.requests.domain.RecipientType;

/** Solo la proposta indirizzata all'operatore corrente, senza storico di altri erogatori. */
public record OperatorProposalDetails(UUID requestId, UUID proposalId, String measureName,
        RecipientType recipientType, String note, Instant proposedAt, ProposalStatus status,
        Instant appointmentAt, String appointmentLocation, boolean canRespond) { }
