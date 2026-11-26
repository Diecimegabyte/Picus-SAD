package picus.reporting.application;

import java.util.Objects;
import picus.reporting.domain.OperatorSheetContent;
import picus.reporting.domain.ReportingQuarter;

/**
 * Comando per il salvataggio in bozza o l'invio definitivo della scheda trimestrale di un operatore (US-15).
 */
public record SaveOperatorQuarterlySheetCommand(
        ReportingQuarter quarter,
        OperatorSheetContent content) {

    public SaveOperatorQuarterlySheetCommand {
        Objects.requireNonNull(quarter, "Il trimestre è obbligatorio");
        Objects.requireNonNull(content, "Il contenuto della scheda è obbligatorio");
    }
}
