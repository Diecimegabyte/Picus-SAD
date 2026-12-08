package picus.reporting.application;

import java.time.LocalDate;

/**
 * Comando per la rettifica dei dati anagrafici di una scheda trimestrale inviata (art. 16 GDPR, #175).
 */
public record RectifyOperatorSheetCommand(
        String firstName,
        String lastName,
        String birthPlace,
        LocalDate birthDate,
        String taxCode
) {}