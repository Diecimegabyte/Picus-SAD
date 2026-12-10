package picus.reporting.application;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.UUID;
import picus.reporting.domain.OperatorSheetContent;

/**
 * Dettaglio completo di una scheda trimestrale inviata, consultabile dal solo Banco (US-15, US-16, QS-04).
 * {@code birthData} è ricavato dal codice fiscale con la fine del trimestre come riferimento (#174).
 */
public record BancoOperatorSheetDetailView(
        UUID sheetId,
        UUID operatorAccountId,
        String operatorUsername,
        String operatorDisplayName,
        String operatorEmail,
        String operatorPhone,
        String quarterCode,
        String quarterLabel,
        LocalDate submissionDeadline,
        boolean submittedLate,
        Instant updatedAt,
        Instant submittedAt,
        Instant signedAt,
        OperatorSheetContent content,
        OperatorBirthData birthData,
        BigDecimal estimatedTotalGrossCost,
        boolean anonymized) {
}