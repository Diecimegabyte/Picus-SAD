package picus.reporting.application;

import java.util.UUID;

/**
 * Esito dell'invio definitivo dei dati di Sezione 1 (US-21).
 *
 * @param reportId identificativo della dichiarazione
 * @param newlySubmitted {@code true} se questo invio ha confermato la dichiarazione, {@code false} se era già inviata
 */
public record SubmitSectionOneResult(UUID reportId, boolean newlySubmitted) {
}
