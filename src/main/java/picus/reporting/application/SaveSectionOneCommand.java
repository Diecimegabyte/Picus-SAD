package picus.reporting.application;

import java.util.Map;
import java.util.UUID;
import picus.reporting.domain.ReportingQuarter;
import picus.reporting.domain.SectionOneCategory;

/**
 * Comando per salvare in bozza o inviare i conteggi di Sezione 1 per un trimestre (US-21).
 *
 * @param quarter trimestre di riferimento
 * @param countsByMeasure conteggi per identificativo di misura e categoria
 */
public record SaveSectionOneCommand(
        ReportingQuarter quarter,
        Map<UUID, Map<SectionOneCategory, Integer>> countsByMeasure) {
}
