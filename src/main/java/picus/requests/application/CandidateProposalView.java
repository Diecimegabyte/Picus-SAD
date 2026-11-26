package picus.requests.application;

import java.time.Instant;
import java.util.UUID;

/**
 * Proposta aperta che il candidato con account deve accettare o rifiutare. Dati minimi: niente OPT richiedente,
 * altri candidati o storico.
 */
public record CandidateProposalView(UUID requestId, UUID proposalId, String measureName, String recipientLabel,
        String note, Instant proposedAt, String providerName) { }
