package picus.reporting.application;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;
import picus.reporting.domain.SectionOneCategory;

/**
 * Riepilogo trimestrale delle schede operatori per il Banco (US-15, ADR-011).
 * Tutti i totali economici e sui destinatari includono esclusivamente le schede {@code Inviata}.
 */
public record BancoOperatorSheetsOverview(
        String quarterCode,
        String quarterLabel,
        LocalDate submissionDeadline,
        int expectedOperatorCount,
        int submittedCount,
        int lateSubmittedCount,
        int draftCount,
        int missingCount,
        int expiredCount,
        BigDecimal totalHoursWorked,
        BigDecimal totalEstimatedGrossCost,
        long totalHouseholdsCount,
        long totalBeneficiariesCount,
        long totalDirectAccessCount,
        Map<SectionOneCategory, Long> totalsByCategory,
        List<OperatorQuarterlySheetStatusRowView> operatorStatuses) {
}
