package picus.requests.application;

import java.time.Instant;
import java.util.UUID;

/** Richiesta accettata che aspetta l'appuntamento, nell'elenco del Banco (US-42). */
public record AppointmentToSchedule(UUID requestId, String reference, String measureName, String providerName,
                                    Instant acceptedAt) {
}
