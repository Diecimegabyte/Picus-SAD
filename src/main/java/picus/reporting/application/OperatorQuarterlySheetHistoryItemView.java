package picus.reporting.application;

import java.time.Instant;

/**
 * Riga dello storico trimestrale della scheda dell'operatore (US-15).
 */
public record OperatorQuarterlySheetHistoryItemView(
        String quarterCode,
        String quarterLabel,
        SectionOneDisplayStatus status,
        Instant updatedAt,
        Instant submittedAt,
        boolean submittedLate) {
}
