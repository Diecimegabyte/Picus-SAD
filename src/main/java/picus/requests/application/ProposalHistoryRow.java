package picus.requests.application;

import java.time.Instant;
import java.util.UUID;
import picus.requests.domain.ProposalStatus;

/**
 * Proposta già esitata, per lo storico del Banco e del candidato che risponde. Il nome dell'erogatore compare
 * solo nella vista del Banco; l'identificativo della richiesta serve solo ai link.
 *
 * @param requestId identificativo della richiesta, solo per l'URL
 * @param reference numero pubblico della richiesta
 * @param measureName nome della misura
 * @param providerName nome dell'erogatore a cui era rivolta la proposta
 * @param proposedAt data della proposta
 * @param outcome esito della proposta, mai {@link ProposalStatus#PENDING}
 * @param resolvedAt data dell'esito
 */
public record ProposalHistoryRow(UUID requestId, String reference, String measureName, String providerName,
        Instant proposedAt, ProposalStatus outcome, Instant resolvedAt) { }
