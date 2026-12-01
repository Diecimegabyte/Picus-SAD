package picus.reporting.application;

import java.time.Instant;
import java.util.UUID;

/**
 * Stato di consegna di Sezione 1 di una singola OPT visto dal Banco per un trimestre (US-21, ADR-011).
 *
 * @param organizationId identificativo dell'OPT
 * @param organizationName nome dell'OPT
 * @param municipality comune dell'OPT
 * @param status stato nel trimestre ({@code Inviata}, {@code Bozza}, {@code Mancante}, {@code Scaduta})
 * @param updatedAt ultimo salvataggio, o {@code null}
 * @param submittedAt data invio, o {@code null}
 * @param submittedLate {@code true} se inviata oltre la scadenza indicativa
 */
public record SectionOneOptStatusView(
        UUID organizationId,
        String organizationName,
        String municipality,
        SectionOneDisplayStatus status,
        Instant updatedAt,
        Instant submittedAt,
        boolean submittedLate) {
}
