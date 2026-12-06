package picus.requests.application;

import java.time.Instant;
import java.util.UUID;

/**
 * Richiesta accettata da un erogatore che l'utente risponde. Dati minimi: niente OPT richiedente,
 * altri candidati o storico.
 *
 * @param appointment l'appuntamento fissato; {@code null} se è ancora da fissare (US-36, criterio 6)
 */
public record AssignedRequestView(UUID requestId, String reference, String measureName, String recipientLabel,
                                  String note, String providerName, Instant acceptedAt, AppointmentView appointment) { }
