package picus.requests.api;

import java.util.UUID;

/**
 * Conteggio delle richieste di una organizzazione OPT nel periodo. Non contiene dati degli assistiti (QS-03).
 *
 * @param organizationId organizzazione OPT richiedente
 * @param created richieste create nel periodo
 * @param accepted richieste accettate nel periodo
 */
public record OrganizationRequestCountView(UUID organizationId, long created, long accepted) {
}
