package picus.reporting.application;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

/**
 * Stato di consegna di un singolo operatore pagato dal Banco per un trimestre, visibile al Banco (US-15, ADR-011).
 *
 * <p>Per le bozze non inviate i dati compilati restano privati: {@code sheetId}, {@code hoursWorked}
 * e {@code totalBeneficiariesCount} sono valorizzati solo quando {@code status == SUBMITTED}.
 */
public record OperatorQuarterlySheetStatusRowView(
        UUID operatorAccountId,
        UUID sheetId,
        String operatorUsername,
        String operatorDisplayName,
        String operatorTypeLabel,
        boolean activeAccount,
        SectionOneDisplayStatus status,
        Instant updatedAt,
        Instant submittedAt,
        boolean submittedLate,
        BigDecimal hoursWorked,
        Integer totalBeneficiariesCount) {
}
