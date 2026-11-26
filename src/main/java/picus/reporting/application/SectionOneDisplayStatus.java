package picus.reporting.application;

import lombok.Getter;
import lombok.RequiredArgsConstructor;

/**
 * Stato visualizzato per una consegna trimestrale di Sezione 1 (ADR-011).
 */
@Getter
@RequiredArgsConstructor
public enum SectionOneDisplayStatus {

    MISSING("Mancante"),
    DRAFT("Bozza"),
    SUBMITTED("Inviata");

    private final String label;
}
