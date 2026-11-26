package picus.reporting.application;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import java.util.UUID;
import picus.reporting.domain.OperatorSheetContent;

/**
 * Vista completa della scheda trimestrale per l'Operatore pagato dal Banco (US-15).
 */
public record OperatorQuarterlySheetView(
        UUID sheetId,
        String operatorUsername,
        String operatorDisplayName,
        String operatorRoleTypeLabel,
        String quarterCode,
        String quarterLabel,
        LocalDate submissionDeadline,
        boolean pastIndicativeDeadline,
        SectionOneDisplayStatus status,
        Instant updatedAt,
        Instant submittedAt,
        Instant signedAt,
        boolean submittedLate,
        OperatorSheetContent content,
        BigDecimal estimatedTotalGrossCost,
        List<OperatorQuarterlySheetHistoryItemView> history,
        boolean editable,
        boolean submittable,
        boolean futureQuarter) {
}
