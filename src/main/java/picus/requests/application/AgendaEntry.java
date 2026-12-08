package picus.requests.application;

import java.util.UUID;

/**
 * Riga dell'agenda (US-39): una richiesta accettata e il suo appuntamento.
 *
 * @param counterpart l'altra parte: l'OPT richiedente per chi eroga, l'erogatore per chi ha chiesto
 * @param appointment {@code null} se l'appuntamento è ancora da fissare
 */
public record AgendaEntry(UUID requestId, String reference, String measureName, AgendaSide side, String counterpart,
                          AppointmentView appointment) { }
