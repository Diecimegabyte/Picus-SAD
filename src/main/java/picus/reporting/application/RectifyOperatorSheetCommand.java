package picus.reporting.application;

/**
 * Comando per la rettifica dei dati anagrafici di una scheda trimestrale inviata (art. 16 GDPR, #175).
 * Luogo e data di nascita seguono il codice fiscale (#174).
 */
public record RectifyOperatorSheetCommand(
        String firstName,
        String lastName,
        String taxCode
) {}
