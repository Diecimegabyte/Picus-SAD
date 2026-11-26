package picus.reporting.domain;

import lombok.Getter;
import lombok.RequiredArgsConstructor;

/**
 * Stato di avanzamento persistito di una consegna trimestrale in {@code reporting} (ADR-011).
 * Lo stato {@code Mancante} è calcolato quando non esiste ancora alcuna riga per il trimestre.
 */
@Getter
@RequiredArgsConstructor
public enum SubmissionStatus {

    DRAFT("Bozza"),
    SUBMITTED("Inviata");

    private final String label;
}
