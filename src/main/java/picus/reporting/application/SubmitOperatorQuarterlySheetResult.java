package picus.reporting.application;

import java.util.UUID;

/**
 * Esito dell'invio definitivo di una scheda trimestrale dell'operatore (US-15).
 */
public record SubmitOperatorQuarterlySheetResult(
        UUID sheetId,
        boolean newlySubmitted,
        boolean submittedLate) {
}
