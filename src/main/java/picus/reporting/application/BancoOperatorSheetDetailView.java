package picus.reporting.application;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.UUID;
import picus.reporting.domain.OperatorSheetContent;

/**
 * Dettaglio completo di una scheda trimestrale inviata, consultabile dal solo Banco (US-15, US-16, QS-04).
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
        BigDecimal estimatedTotalGrossCost,
        boolean anonymized,
        Instant ministerSubmittedAt) {

    public BancoOperatorSheetDetailView(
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
            BigDecimal estimatedTotalGrossCost) {
        this(
                sheetId,
                operatorAccountId,
                operatorUsername,
                operatorDisplayName,
                operatorEmail,
                operatorPhone,
                quarterCode,
                quarterLabel,
                submissionDeadline,
                submittedLate,
                updatedAt,
                submittedAt,
                signedAt,
                content,
                estimatedTotalGrossCost,
                false,
                null);
    }

    public BancoOperatorSheetDetailView(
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
            BigDecimal estimatedTotalGrossCost,
            boolean anonymized) {
        this(sheetId, operatorAccountId, operatorUsername, operatorDisplayName, operatorEmail, operatorPhone,
                quarterCode, quarterLabel, submissionDeadline, submittedLate, updatedAt, submittedAt, signedAt,
                content, estimatedTotalGrossCost, anonymized, null);
    }
}