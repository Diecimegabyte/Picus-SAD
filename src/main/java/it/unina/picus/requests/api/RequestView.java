package it.unina.picus.requests.api;

import java.time.Instant;
import java.util.UUID;

/**
 * Vista di sola lettura di una richiesta. Non contiene dati identificativi degli assistiti (QS-03):
 * la richiesta riferisce solo l'organizzazione richiedente e la misura.
 *
 * @param id identificativo della richiesta
 * @param requestingOrganizationId identificativo dell'OPT richiedente
 * @param measureId identificativo della misura richiesta
 * @param state stato della richiesta
 * @param submittedAt istante di invio della richiesta
 */
public record RequestView(UUID id, UUID requestingOrganizationId, UUID measureId, RequestState state, Instant submittedAt) {
}
