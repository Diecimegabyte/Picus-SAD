package picus.reporting.application;

import java.time.Instant;

/**
 * Voce dello storico trimestrale delle dichiarazioni di Sezione 1 della propria OPT (US-21).
 *
 * @param quarterCode codice del trimestre
 * @param quarterLabel etichetta leggibile
 * @param status stato della dichiarazione
 * @param updatedAt data ultimo salvataggio
 * @param submittedAt data invio definitivo, o {@code null} se in bozza
 * @param submittedLate {@code true} se inviata oltre la scadenza indicativa
 */
public record SectionOneHistoryItemView(
        String quarterCode,
        String quarterLabel,
        SectionOneDisplayStatus status,
        Instant updatedAt,
        Instant submittedAt,
        boolean submittedLate) {
}
